package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "EveryAyahPlayer"

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val surah: Int? = null,
    val currentAyah: Int? = null,
    val rangeStartAyah: Int = 1,
    val rangeEndAyah: Int = 1,
    val repeatPerAyah: Int = 1, // 1, 2, 3, 5, 10, or 0 for infinite single-ayah repeat
    val currentRepeatIteration: Int = 1,
    val loopRange: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val pauseToRepeatFactor: Float = 0f, // 0f = off, 0.5f, 1.0f, 1.5f
    val shadowPauseRemainingMs: Long = 0L,
    val shadowPauseTotalMs: Long = 0L,
    val reciter: ReciterOption = ReciterOption.ALAFASY,
    val errorMessage: String? = null,
    val downloadProgress: Pair<Int, Int>? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val positionUpdatedAtMs: Long = 0L
) {
    val isInShadowPause: Boolean
        get() = shadowPauseTotalMs > 0L && shadowPauseRemainingMs > 0L
}

/**
 * EveryAyah per-ayah MP3 player with local offline caching, per-ayah repeat N times,
 * range looping, variable playback speed (0.75x-1.5x), shadow-recite "Pause to Repeat" gap,
 * and hands-free whisper cue support.
 */
class EveryAyahAudioPlayer(
    private val context: Context,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var nextMediaPlayer: MediaPlayer? = null
    private var nextPreparedAyah: Int? = null
    private var playJob: Job? = null
    private var preloadJob: Job? = null
    private var shadowPauseJob: Job? = null
    private var downloadJob: Job? = null
    private var lastAyahDurationMs: Long = 3_500L

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var noisyReceiverRegistered: Boolean = false

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_state.value.isPlaying || _state.value.isInShadowPause) {
                    pausePlayback()
                }
            }
        }
    }

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                if (_state.value.isPlaying || _state.value.isInShadowPause) {
                    pausePlayback()
                }
            }
        }
    }

    init {
        AudioServiceBridge.audioPlayer = this
    }

    fun setReciter(reciter: ReciterOption) {
        if (_state.value.reciter == reciter) return
        val wasPlaying = _state.value.isPlaying
        val surah = _state.value.surah
        val ayah = _state.value.currentAyah
        val start = _state.value.rangeStartAyah
        val end = _state.value.rangeEndAyah
        _state.update { it.copy(reciter = reciter, errorMessage = null) }
        if (wasPlaying && surah != null && ayah != null) {
            playRange(surah, start, end, startFromAyah = ayah)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        _state.update { it.copy(playbackSpeed = clamped) }
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) {
                    mp.playbackParams = mp.playbackParams.setSpeed(clamped)
                }
            }
        }
    }

    fun setPauseToRepeatFactor(factor: Float) {
        _state.update { it.copy(pauseToRepeatFactor = factor.coerceIn(0f, 1.5f)) }
        refreshNextPreload()
    }

    fun setRepeatPerAyah(repeatCount: Int) {
        _state.update { it.copy(repeatPerAyah = repeatCount, currentRepeatIteration = 1) }
        refreshNextPreload()
    }

    fun setLoopRange(loop: Boolean) {
        _state.update { it.copy(loopRange = loop) }
        refreshNextPreload()
    }

    fun playSingleAyah(surah: Int, ayah: Int, totalAyatInSurah: Int) {
        playRange(
            surah = surah,
            startAyah = ayah,
            endAyah = totalAyatInSurah,
            startFromAyah = ayah
        )
    }

    /**
     * Plays a brief reciter whisper cue for a single ayah (used in Hands-Free Commute / Prayer-Prep mode
     * and Word Inspector pronunciation preview) without looping.
     */
    fun playSingleAyahOnce(surah: Int, ayah: Int, maxDurationMs: Long? = null) {
        shadowPauseJob?.cancel()
        playJob?.cancel()
        releasePlayer()

        val reciter = _state.value.reciter
        val speed = _state.value.playbackSpeed
        _state.update {
            it.copy(
                surah = surah,
                currentAyah = ayah,
                rangeStartAyah = ayah,
                rangeEndAyah = ayah,
                isLoading = true,
                isPlaying = false,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null
            )
        }

        playJob = scope.launch {
            var preparedMp: MediaPlayer? = null
            var cachedFile: File? = null
            try {
                val file = ensureCachedAudioFile(reciter, surah, ayah)
                cachedFile = file
                if (!isActive) return@launch

                val mp = withContext(Dispatchers.IO) {
                    MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build()
                        )
                        setDataSource(file.absolutePath)
                        prepare()
                    }
                }
                if (!isActive) {
                    runCatching { mp.release() }
                    return@launch
                }
                preparedMp = mp
                mp.setOnCompletionListener {
                    releasePlayer()
                    _state.update { it.copy(isPlaying = false, isLoading = false) }
                }
                requestAudioFocusAndNoisy()
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                mp.start()
                mediaPlayer = mp
                _state.update { it.copy(isLoading = false, isPlaying = true) }

                if (maxDurationMs != null && maxDurationMs > 0L) {
                    delay(maxDurationMs)
                    if (isActive) {
                        releasePlayer()
                        _state.update { it.copy(isPlaying = false, isLoading = false) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (preparedMp == null && cachedFile != null) {
                    // Remove potentially corrupt cached audio so next attempt re-downloads cleanly
                    runCatching { cachedFile.delete() }
                }
                Log.e(TAG, "Unable to play single ayah cue $surah:$ayah", e)
                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = false,
                        errorMessage = e.localizedMessage ?: "Audio unavailable offline"
                    )
                }
            }
        }
    }

    fun playRange(
        surah: Int,
        startAyah: Int,
        endAyah: Int,
        startFromAyah: Int = startAyah
    ) {
        shadowPauseJob?.cancel()
        val safeStart = minOf(startAyah, endAyah).coerceAtLeast(1)
        val safeEnd = maxOf(startAyah, endAyah).coerceAtLeast(safeStart)
        val safeCurrent = startFromAyah.coerceIn(safeStart, safeEnd)

        _state.update {
            it.copy(
                surah = surah,
                currentAyah = safeCurrent,
                rangeStartAyah = safeStart,
                rangeEndAyah = safeEnd,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null
            )
        }
        startAyahPlayback(surah, safeCurrent)
        startMediaService()
    }

    fun pausePlayback() {
        shadowPauseJob?.cancel()
        val pos = runCatching { mediaPlayer?.currentPosition?.toLong() }.getOrNull() ?: _state.value.positionMs
        _state.update {
            it.copy(
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                isPlaying = false,
                positionMs = pos.coerceAtLeast(0L),
                positionUpdatedAtMs = SystemClock.elapsedRealtime()
            )
        }
        mediaPlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.pause() }
        }
        abandonAudioFocusAndNoisy()
    }

    fun togglePlayPause() {
        shadowPauseJob?.cancel()
        _state.update { it.copy(shadowPauseRemainingMs = 0L, shadowPauseTotalMs = 0L) }
        val mp = mediaPlayer
        val cur = _state.value
        if (mp != null) {
            if (cur.isPlaying) {
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(cur.positionMs)
                runCatching { mp.pause() }
                abandonAudioFocusAndNoisy()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        positionMs = pos.coerceAtLeast(0L),
                        positionUpdatedAtMs = SystemClock.elapsedRealtime()
                    )
                }
            } else {
                requestAudioFocusAndNoisy()
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(cur.positionMs)
                runCatching {
                    mp.playbackParams = mp.playbackParams.setSpeed(cur.playbackSpeed)
                    mp.start()
                }
                _state.update {
                    it.copy(
                        isPlaying = true,
                        errorMessage = null,
                        positionMs = pos.coerceAtLeast(0L),
                        positionUpdatedAtMs = SystemClock.elapsedRealtime()
                    )
                }
            }
        } else if (cur.surah != null && cur.currentAyah != null) {
            startAyahPlayback(cur.surah, cur.currentAyah)
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        val duration = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
        val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        runCatching { mp.seekTo(clamped.toInt()) }
        _state.update {
            it.copy(
                positionMs = clamped,
                positionUpdatedAtMs = SystemClock.elapsedRealtime()
            )
        }
    }

    fun nextAyah() {
        shadowPauseJob?.cancel()
        val cur = _state.value
        val surah = cur.surah ?: return
        val currentAyah = cur.currentAyah ?: return
        val next = if (currentAyah < cur.rangeEndAyah) currentAyah + 1 else cur.rangeStartAyah
        _state.update {
            it.copy(
                currentAyah = next,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null
            )
        }
        startAyahPlayback(surah, next)
    }

    fun previousAyah() {
        shadowPauseJob?.cancel()
        val cur = _state.value
        val surah = cur.surah ?: return
        val currentAyah = cur.currentAyah ?: return
        val prev = if (currentAyah > cur.rangeStartAyah) currentAyah - 1 else cur.rangeEndAyah
        _state.update {
            it.copy(
                currentAyah = prev,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null
            )
        }
        startAyahPlayback(surah, prev)
    }

    fun stop() {
        shadowPauseJob?.cancel()
        shadowPauseJob = null
        playJob?.cancel()
        playJob = null
        releasePlayer()
        _state.update {
            it.copy(
                isPlaying = false,
                isLoading = false,
                surah = null,
                currentAyah = null,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null,
                durationMs = 0L,
                positionMs = 0L,
                positionUpdatedAtMs = 0L
            )
        }
        stopMediaService()
    }

    fun downloadSurahForOffline(surah: Int, ayahCount: Int, reciter: ReciterOption = _state.value.reciter) {
        downloadJob?.cancel()
        downloadJob = scope.launch {
            _state.update { it.copy(downloadProgress = 0 to ayahCount, errorMessage = null) }
            var completed = 0
            try {
                for (ayah in 1..ayahCount) {
                    if (!isActive) break
                    ensureCachedAudioFile(reciter, surah, ayah)
                    completed++
                    _state.update { it.copy(downloadProgress = completed to ayahCount) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed caching surah $surah", e)
                _state.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Download failed")
                }
            } finally {
                _state.update { it.copy(downloadProgress = null) }
            }
        }
    }

    fun isAyahCached(reciter: ReciterOption, surah: Int, ayah: Int): Boolean {
        val file = cacheFileFor(reciter, surah, ayah)
        return file.exists() && file.length() > 1024
    }

    fun countCachedAyat(reciter: ReciterOption, surah: Int, ayahCount: Int): Int {
        var count = 0
        for (a in 1..ayahCount) {
            if (isAyahCached(reciter, surah, a)) count++
        }
        return count
    }

    private fun startAyahPlayback(surah: Int, ayah: Int) {
        shadowPauseJob?.cancel()
        playJob?.cancel()
        releasePlayer()

        val reciter = _state.value.reciter
        val speed = _state.value.playbackSpeed
        _state.update {
            it.copy(
                isLoading = true,
                isPlaying = false,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null
            )
        }

        playJob = scope.launch {
            var preparedMp: MediaPlayer? = null
            var cachedFile: File? = null
            try {
                val file = ensureCachedAudioFile(reciter, surah, ayah)
                cachedFile = file
                if (!isActive) return@launch

                val mp = createPreparedPlayer(file)
                if (!isActive) {
                    runCatching { mp.release() }
                    return@launch
                }
                preparedMp = mp
                attachActiveListeners(mp)
                val rawDurationMs = runCatching { mp.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                lastAyahDurationMs = rawDurationMs.coerceIn(1_500L, 45_000L)
                requestAudioFocusAndNoisy()
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                mp.start()
                mediaPlayer = mp
                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = true,
                        errorMessage = null,
                        durationMs = rawDurationMs,
                        positionMs = 0L,
                        positionUpdatedAtMs = SystemClock.elapsedRealtime()
                    )
                }
                scheduleNextAyahPreload()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (preparedMp == null && cachedFile != null) {
                    runCatching { cachedFile.delete() }
                }
                Log.e(TAG, "Unable to load/play EveryAyah $surah:$ayah", e)
                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = false,
                        errorMessage = e.localizedMessage ?: "Audio unavailable offline"
                    )
                }
            }
        }
    }

    private suspend fun createPreparedPlayer(file: File): MediaPlayer = withContext(Dispatchers.IO) {
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(file.absolutePath)
            prepare()
        }
    }

    private fun attachActiveListeners(mp: MediaPlayer) {
        mp.setOnCompletionListener { completed ->
            handleAyahCompleted(completed)
        }
        mp.setOnErrorListener { errored, what, extra ->
            if (errored === nextMediaPlayer) {
                Log.w(TAG, "Preloaded MediaPlayer error what=$what extra=$extra")
                clearNextPreload()
                return@setOnErrorListener true
            }
            if (errored !== mediaPlayer) return@setOnErrorListener true
            Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
            _state.update {
                it.copy(
                    isPlaying = false,
                    isLoading = false,
                    errorMessage = "Audio playback error ($what)"
                )
            }
            true
        }
    }

    private fun computeNextAyahStep(cur: AudioPlaybackState): Pair<Int, Int>? {
        val ayah = cur.currentAyah ?: return null
        if (cur.repeatPerAyah == 0 || cur.currentRepeatIteration < cur.repeatPerAyah) {
            return ayah to (cur.currentRepeatIteration + 1)
        }
        if (ayah < cur.rangeEndAyah) {
            return (ayah + 1) to 1
        }
        if (cur.loopRange) {
            return cur.rangeStartAyah to 1
        }
        return null
    }

    private fun refreshNextPreload() {
        if (mediaPlayer != null && _state.value.surah != null && _state.value.currentAyah != null) {
            scheduleNextAyahPreload()
        }
    }

    private fun scheduleNextAyahPreload() {
        clearNextPreload()
        val cur = _state.value
        val surah = cur.surah ?: return
        val currentAyah = cur.currentAyah ?: return
        val nextStep = computeNextAyahStep(cur) ?: return
        val targetAyah = nextStep.first
        val reciter = cur.reciter

        preloadJob = scope.launch {
            try {
                val file = ensureCachedAudioFile(reciter, surah, targetAyah)
                if (!isActive || _state.value.pauseToRepeatFactor > 0f) return@launch

                val nextMp = createPreparedPlayer(file)
                val latest = _state.value
                val activeMp = mediaPlayer
                if (
                    !isActive ||
                    activeMp == null ||
                    latest.surah != surah ||
                    latest.currentAyah != currentAyah ||
                    latest.reciter != reciter ||
                    latest.pauseToRepeatFactor > 0f
                ) {
                    runCatching { nextMp.release() }
                    return@launch
                }
                attachActiveListeners(nextMp)
                val attached = runCatching { activeMp.setNextMediaPlayer(nextMp) }.isSuccess
                if (attached) {
                    nextMediaPlayer = nextMp
                    nextPreparedAyah = targetAyah
                } else {
                    runCatching { nextMp.release() }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "Next ayah preload skipped for $surah:$targetAyah: ${e.message}")
            }
        }
    }

    private fun clearNextPreload() {
        preloadJob?.cancel()
        preloadJob = null
        nextPreparedAyah = null
        mediaPlayer?.let { active ->
            runCatching { active.setNextMediaPlayer(null) }
        }
        nextMediaPlayer?.let { nextMp ->
            scope.launch(Dispatchers.IO) {
                runCatching { nextMp.release() }
            }
        }
        nextMediaPlayer = null
    }

    private fun handleAyahCompleted(completedMp: MediaPlayer) {
        if (completedMp !== mediaPlayer) return
        val cur = _state.value
        val pauseFactor = cur.pauseToRepeatFactor
        if (pauseFactor > 0f) {
            // Pause silently for shadow-recitation before advancing/repeating
            val pauseMs = ((lastAyahDurationMs / cur.playbackSpeed) * pauseFactor)
                .toLong()
                .coerceIn(1_500L, 25_000L)
            releasePlayer()
            _state.update {
                it.copy(
                    isPlaying = false,
                    shadowPauseTotalMs = pauseMs,
                    shadowPauseRemainingMs = pauseMs
                )
            }
            shadowPauseJob?.cancel()
            shadowPauseJob = scope.launch {
                val nextStep = computeNextAyahStep(_state.value)
                if (nextStep != null && _state.value.surah != null) {
                    launch {
                        runCatching {
                            ensureCachedAudioFile(_state.value.reciter, _state.value.surah!!, nextStep.first)
                        }
                    }
                }
                var remaining = pauseMs
                while (remaining > 0L && isActive) {
                    val step = minOf(100L, remaining)
                    delay(step)
                    remaining -= step
                    _state.update { it.copy(shadowPauseRemainingMs = remaining) }
                }
                if (isActive) {
                    _state.update { it.copy(shadowPauseRemainingMs = 0L, shadowPauseTotalMs = 0L) }
                    advanceAfterCompletion(completedMp = null)
                }
            }
        } else {
            advanceAfterCompletion(completedMp = completedMp)
        }
    }

    private fun advanceAfterCompletion(completedMp: MediaPlayer?) {
        val cur = _state.value
        val surah = cur.surah ?: return
        val nextStep = computeNextAyahStep(cur)
        if (nextStep == null) {
            releasePlayer()
            _state.update { it.copy(isPlaying = false, isLoading = false, currentRepeatIteration = 1) }
            return
        }

        val (nextAyah, nextRepeatIter) = nextStep
        val preloaded = nextMediaPlayer
        if (preloaded != null && nextPreparedAyah == nextAyah && completedMp != null) {
            // Android already started `preloaded` seamlessly via setNextMediaPlayer
            nextMediaPlayer = null
            nextPreparedAyah = null
            mediaPlayer = preloaded
            scope.launch(Dispatchers.IO) {
                runCatching { completedMp.release() }
            }
            if (kotlin.math.abs(cur.playbackSpeed - 1.0f) > 0.04f) {
                runCatching { preloaded.playbackParams = preloaded.playbackParams.setSpeed(cur.playbackSpeed) }
            }
            val rawNextDurationMs = runCatching { preloaded.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
            lastAyahDurationMs = rawNextDurationMs.coerceIn(1_500L, 45_000L)
            _state.update {
                it.copy(
                    currentAyah = nextAyah,
                    currentRepeatIteration = nextRepeatIter,
                    isPlaying = true,
                    isLoading = false,
                    errorMessage = null,
                    durationMs = rawNextDurationMs,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            scheduleNextAyahPreload()
            return
        }

        _state.update { it.copy(currentAyah = nextAyah, currentRepeatIteration = nextRepeatIter) }
        startAyahPlayback(surah, nextAyah)
    }

    private suspend fun ensureCachedAudioFile(
        reciter: ReciterOption,
        surah: Int,
        ayah: Int
    ): File = withContext(Dispatchers.IO) {
        val target = cacheFileFor(reciter, surah, ayah)
        if (target.exists() && target.length() > 1024) {
            return@withContext target
        }

        val url = buildEveryAyahUrl(reciter, surah, ayah)
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "IkhfaApp/1.0")
            .build()

        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Audio server returned HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("Empty audio response")
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, "${target.name}.tmp")
            try {
                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (temp.length() <= 1024L) {
                    throw IllegalStateException("Audio download was empty or truncated")
                }
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            } catch (e: Exception) {
                runCatching { temp.delete() }
                throw e
            }
        }
        target
    }

    private fun cacheFileFor(reciter: ReciterOption, surah: Int, ayah: Int): File =
        Companion.cacheFileFor(context, reciter, surah, ayah)

    private fun startMediaService() {
        runCatching {
            val intent = Intent(context, AudioPlaybackService::class.java).apply {
                action = AudioPlaybackService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }.onFailure { e ->
            Log.w(TAG, "Unable to start AudioPlaybackService: ${e.message}")
        }
    }

    private fun stopMediaService() {
        runCatching {
            context.stopService(Intent(context, AudioPlaybackService::class.java))
        }
    }

    private fun requestAudioFocusAndNoisy() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()
                    .also { audioFocusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        }
        if (!noisyReceiverRegistered) {
            runCatching {
                val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                ContextCompat.registerReceiver(
                    context,
                    becomingNoisyReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                noisyReceiverRegistered = true
            }
        }
    }

    private fun abandonAudioFocusAndNoisy() {
        val am = audioManager
        if (am != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                } else {
                    @Suppress("DEPRECATION")
                    am.abandonAudioFocus(audioFocusChangeListener)
                }
            }
        }
        if (noisyReceiverRegistered) {
            runCatching { context.unregisterReceiver(becomingNoisyReceiver) }
            noisyReceiverRegistered = false
        }
    }

    private fun releasePlayer() {
        clearNextPreload()
        abandonAudioFocusAndNoisy()
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    fun release() {
        shadowPauseJob?.cancel()
        downloadJob?.cancel()
        stop()
        scope.cancel()
    }

    companion object {
        fun reciterCacheDir(context: Context, reciter: ReciterOption): File =
            File(context.filesDir, "audio/${reciter.everyAyahFolder}")

        fun cacheFileFor(context: Context, reciter: ReciterOption, surah: Int, ayah: Int): File {
            val fileName = String.format(Locale.US, "%03d%03d.mp3", surah, ayah)
            return File(reciterCacheDir(context, reciter), fileName)
        }

        fun buildEveryAyahUrl(reciter: ReciterOption, surah: Int, ayah: Int): String {
            val fileName = String.format(Locale.US, "%03d%03d.mp3", surah, ayah)
            return "https://everyayah.com/data/${reciter.everyAyahFolder}/$fileName"
        }
    }
}
