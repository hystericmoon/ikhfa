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
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "EveryAyahPlayer"

enum class AudioLoopMode {
    OFF,
    LOOP_CURRENT_SURAH,
    LOOP_ALL_QUEUE
}

data class SurahQueueItem(
    val surah: Int,
    val ayahCount: Int
)

data class AyahTimingWindow(
    val ayah: Int,
    val startMs: Long,
    val endMs: Long
)

data class NextPlaybackStep(
    val surah: Int,
    val ayah: Int,
    val repeatIteration: Int,
    val queueIndex: Int,
    val rangeStartAyah: Int,
    val rangeEndAyah: Int
)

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
    val loopMode: AudioLoopMode = AudioLoopMode.OFF,
    val surahQueue: List<SurahQueueItem> = emptyList(),
    val surahQueueIndex: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val pauseToRepeatFactor: Float = 0f, // 0f = off, 0.5f, 1.0f, 1.5f
    val shadowPauseRemainingMs: Long = 0L,
    val shadowPauseTotalMs: Long = 0L,
    val reciter: ReciterOption = ReciterOption.ALAFASY,
    val errorMessage: String? = null,
    val downloadProgress: Pair<Int, Int>? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val positionUpdatedAtMs: Long = 0L,
    val phraseModeEnabled: Boolean = false,
    val activePhraseIndex: Int? = null,
    val totalPhrases: Int = 0
) {
    val isInShadowPause: Boolean
        get() = shadowPauseTotalMs > 0L && shadowPauseRemainingMs > 0L

    val isMultiSurahQueue: Boolean
        get() = surahQueue.size > 1
}

private const val MIN_VALID_AUDIO_BYTES = 1024L
private const val SHADOW_PAUSE_TICK_MS = 500L

private fun isValidAudioFile(file: File): Boolean = file.exists() && file.length() > MIN_VALID_AUDIO_BYTES

/**
 * Cancellable download of one ayah into [target]. Cancelling the coroutine also aborts the
 * blocking OkHttp call.
 */
internal suspend fun downloadAudioFile(client: OkHttpClient, url: String, target: File) {
    val call = client.newCall(
        Request.Builder()
            .url(url)
            .header("User-Agent", "IkhfaApp/1.0")
            .build()
    )
    suspendCancellableCoroutine<Unit> { continuation ->
        continuation.invokeOnCancellation { call.cancel() }
        Dispatchers.IO.asExecutor().execute {
            continuation.resumeWith(runCatching { writeAudioFile(call, target) })
        }
    }
}

// The player and the batch downloader can fetch the same ayah at once, so each writes its own temp file.
private fun writeAudioFile(call: Call, target: File) {
    call.execute().use { resp ->
        if (!resp.isSuccessful) {
            throw IllegalStateException("Audio server returned HTTP ${resp.code}")
        }
        val body = resp.body ?: throw IllegalStateException("Empty audio response")
        target.parentFile?.mkdirs()
        val temp = File.createTempFile("${target.name}.", ".tmp", target.parentFile)
        try {
            body.byteStream().use { input ->
                temp.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            val expected = body.contentLength()
            if (!isValidAudioFile(temp) || (expected > 0L && temp.length() < expected)) {
                throw IllegalStateException("Audio download was empty or truncated")
            }
            if (!temp.renameTo(target) && !isValidAudioFile(target)) {
                temp.copyTo(target, overwrite = true)
            }
        } finally {
            runCatching { temp.delete() }
        }
    }
}

/**
 * Cancellable download of a small JSON/text sidecar (such as MP3Quran ayah timing data).
 */
internal suspend fun downloadTextFile(client: OkHttpClient, url: String, target: File) {
    val call = client.newCall(
        Request.Builder()
            .url(url)
            .header("User-Agent", "IkhfaApp/1.0")
            .build()
    )
    suspendCancellableCoroutine<Unit> { continuation ->
        continuation.invokeOnCancellation { call.cancel() }
        Dispatchers.IO.asExecutor().execute {
            continuation.resumeWith(
                runCatching {
                    call.execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw IllegalStateException("Timing server returned HTTP ${resp.code}")
                        }
                        val body = resp.body?.string() ?: throw IllegalStateException("Empty timing response")
                        if (body.isBlank()) throw IllegalStateException("Blank timing response")
                        target.parentFile?.mkdirs()
                        val temp = File.createTempFile("${target.name}.", ".tmp", target.parentFile)
                        try {
                            temp.writeText(body, Charsets.UTF_8)
                            if (!temp.renameTo(target)) {
                                temp.copyTo(target, overwrite = true)
                            }
                        } finally {
                            runCatching { temp.delete() }
                        }
                    }
                }
            )
        }
    }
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
    private var nextPreparedTarget: Pair<Int, Int>? = null
    private var playJob: Job? = null
    private var preloadJob: Job? = null
    private var shadowPauseJob: Job? = null
    private var downloadJob: Job? = null
    private var segmentWatcherJob: Job? = null
    private var loadedMp3QuranKey: Pair<ReciterOption, Int>? = null
    private val cachedTimings: MutableMap<Pair<ReciterOption, Int>, Map<Int, AyahTimingWindow>> = mutableMapOf()
    private var activeTimingWindow: AyahTimingWindow? = null
    private var activeAyahPhrases: List<AyahPhraseSpan> = emptyList()
    private var loadedEveryAyahKey: Triple<ReciterOption, Int, Int>? = null
    private var lastAyahDurationMs: Long = 3_500L

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var noisyReceiverRegistered: Boolean = false

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (isActivePlayback()) {
                    pausePlayback()
                }
            }
        }
    }

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                if (isActivePlayback()) {
                    pausePlayback()
                }
            }
        }
    }

    init {
        AudioServiceBridge.audioPlayer = this
    }

    private fun isActivePlayback(): Boolean =
        _state.value.let { it.isPlaying || it.isLoading || it.isInShadowPause }

    fun setReciter(reciter: ReciterOption) {
        if (_state.value.reciter == reciter) return
        val cur = _state.value
        val wasPlaying = cur.isPlaying || cur.isLoading
        val surah = cur.surah
        val ayah = cur.currentAyah
        val start = cur.rangeStartAyah
        val end = cur.rangeEndAyah
        _state.update {
            it.copy(
                reciter = reciter,
                errorMessage = null,
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0
            )
        }
        activeAyahPhrases = emptyList()
        loadedEveryAyahKey = null
        if (wasPlaying && surah != null && ayah != null) {
            if (cur.surahQueue.isNotEmpty()) {
                startAyahPlayback(surah, ayah)
            } else {
                playRange(surah, start, end, startFromAyah = ayah)
            }
        } else if (mediaPlayer != null) {
            // Paused: the loaded player still has the old voice.
            releasePlayer()
            _state.update {
                it.copy(durationMs = 0L, positionMs = 0L, positionUpdatedAtMs = SystemClock.elapsedRealtime())
            }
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
        _state.update {
            it.copy(
                loopRange = loop,
                loopMode = if (loop) AudioLoopMode.LOOP_CURRENT_SURAH else AudioLoopMode.OFF
            )
        }
        refreshNextPreload()
    }

    fun setLoopMode(mode: AudioLoopMode) {
        _state.update {
            it.copy(
                loopMode = mode,
                loopRange = mode == AudioLoopMode.LOOP_CURRENT_SURAH
            )
        }
        refreshNextPreload()
    }

    fun cycleLoopMode() {
        val cur = _state.value
        val nextMode = if (cur.surahQueue.size > 1) {
            when (cur.loopMode) {
                AudioLoopMode.OFF -> AudioLoopMode.LOOP_CURRENT_SURAH
                AudioLoopMode.LOOP_CURRENT_SURAH -> AudioLoopMode.LOOP_ALL_QUEUE
                AudioLoopMode.LOOP_ALL_QUEUE -> AudioLoopMode.OFF
            }
        } else {
            when (cur.loopMode) {
                AudioLoopMode.OFF -> AudioLoopMode.LOOP_CURRENT_SURAH
                AudioLoopMode.LOOP_CURRENT_SURAH,
                AudioLoopMode.LOOP_ALL_QUEUE -> AudioLoopMode.OFF
            }
        }
        setLoopMode(nextMode)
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
     * Points a paused or idle player at a newly selected surah/ayah without starting playback,
     * so pressing Play next recites the ayah the reader switched to.
     */
    fun syncTargetAyah(
        surah: Int,
        ayah: Int,
        rangeStartAyah: Int = 1,
        rangeEndAyah: Int = ayah
    ) {
        val safeStart = minOf(rangeStartAyah, rangeEndAyah).coerceAtLeast(1)
        val safeEnd = maxOf(rangeStartAyah, rangeEndAyah).coerceAtLeast(safeStart)
        val safeAyah = ayah.coerceIn(safeStart, safeEnd)
        val cur = _state.value
        if (cur.surah == surah &&
            cur.currentAyah == safeAyah &&
            cur.rangeStartAyah == safeStart &&
            cur.rangeEndAyah == safeEnd &&
            !cur.isPlaying &&
            !cur.isLoading &&
            !cur.isInShadowPause
        ) {
            return
        }
        shadowPauseJob?.cancel()
        playJob?.cancel()
        segmentWatcherJob?.cancel()
        activeAyahPhrases = emptyList()
        loadedEveryAyahKey = null
        clearNextPreload()
        releasePlayer()
        _state.update {
            it.copy(
                surah = surah,
                currentAyah = safeAyah,
                rangeStartAyah = safeStart,
                rangeEndAyah = safeEnd,
                surahQueue = emptyList(),
                surahQueueIndex = 0,
                currentRepeatIteration = 1,
                isPlaying = false,
                isLoading = false,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0,
                errorMessage = null,
                durationMs = 0L,
                positionMs = 0L,
                positionUpdatedAtMs = SystemClock.elapsedRealtime()
            )
        }
    }

    /**
     * Plays a brief reciter whisper cue for a single ayah (used in Hands-Free Commute / Prayer-Prep mode
     * and Word Inspector pronunciation preview) without looping.
     */
    fun playSingleAyahOnce(surah: Int, ayah: Int, maxDurationMs: Long? = null) {
        if (_state.value.reciter.isMp3QuranSource) {
            playAyahSegmentOnce(
                surah = surah,
                ayah = ayah,
                startMs = 0L,
                endMs = null,
                fallbackMaxDurationMs = maxDurationMs
            )
            return
        }
        shadowPauseJob?.cancel()
        playJob?.cancel()
        segmentWatcherJob?.cancel()
        activeAyahPhrases = emptyList()
        loadedEveryAyahKey = null
        releasePlayer(keepFocus = true)

        val reciter = _state.value.reciter
        val speed = _state.value.playbackSpeed
        _state.update {
            it.copy(
                surah = surah,
                currentAyah = ayah,
                rangeStartAyah = ayah,
                rangeEndAyah = ayah,
                surahQueue = emptyList(),
                surahQueueIndex = 0,
                currentRepeatIteration = 1,
                isLoading = true,
                isPlaying = false,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0,
                errorMessage = null
            )
        }

        if (!requestAudioFocusAndNoisy()) {
            settleWithoutFocus()
            return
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
                mp.setOnCompletionListener {
                    releasePlayer()
                    _state.update { it.copy(isPlaying = false, isLoading = false) }
                }
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                mp.start()
                mediaPlayer = mp
                loadedEveryAyahKey = Triple(reciter, surah, ayah)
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
                releaseUnadopted(preparedMp)
                abandonAudioFocusAndNoisy()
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

    /**
     * Plays a single word or whisper segment within either an EveryAyah ayah clip or an
     * MP3Quran surah stream without looping.
     */
    fun playAyahSegmentOnce(
        surah: Int,
        ayah: Int,
        startMs: Long,
        endMs: Long?,
        fallbackMaxDurationMs: Long? = null
    ) {
        val reciter = _state.value.reciter
        if (startMs < 0L) {
            playSingleAyahOnce(surah, ayah, maxDurationMs = fallbackMaxDurationMs)
            return
        }

        shadowPauseJob?.cancel()
        segmentWatcherJob?.cancel()
        playJob?.cancel()
        activeAyahPhrases = emptyList()
        loadedEveryAyahKey = null
        val isMp3Quran = reciter.isMp3QuranSource
        val mp3Key = reciter to surah
        val canReuseMp3 = isMp3Quran && mediaPlayer != null && loadedMp3QuranKey == mp3Key
        if (!canReuseMp3) {
            releasePlayer(keepFocus = true)
        } else {
            clearNextPreload()
        }

        val speed = _state.value.playbackSpeed
        _state.update {
            it.copy(
                surah = surah,
                currentAyah = ayah,
                rangeStartAyah = ayah,
                rangeEndAyah = ayah,
                surahQueue = emptyList(),
                surahQueueIndex = 0,
                currentRepeatIteration = 1,
                isLoading = !canReuseMp3,
                isPlaying = false,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0,
                errorMessage = null
            )
        }

        if (!requestAudioFocusAndNoisy()) {
            settleWithoutFocus()
            return
        }

        playJob = scope.launch {
            var preparedMp: MediaPlayer? = mediaPlayer.takeIf { canReuseMp3 }
            var cachedFile: File? = null
            try {
                val window: AyahTimingWindow?
                val mp: MediaPlayer
                if (isMp3Quran) {
                    val timingMap = if (canReuseMp3 && cachedTimings.containsKey(mp3Key)) {
                        cachedTimings[mp3Key].orEmpty()
                    } else {
                        val (file, map) = ensureCachedMp3QuranSurah(reciter, surah)
                        cachedFile = file
                        map
                    }
                    if (!isActive) return@launch
                    mp = preparedMp ?: createPreparedPlayer(cachedFile!!).also { created ->
                        if (!isActive) {
                            runCatching { created.release() }
                            return@launch
                        }
                        preparedMp = created
                        loadedMp3QuranKey = mp3Key
                    }
                    window = timingMap[ayah]
                    activeTimingWindow = window
                } else {
                    val file = ensureCachedAudioFile(reciter, surah, ayah)
                    cachedFile = file
                    if (!isActive) return@launch
                    mp = createPreparedPlayer(file)
                    if (!isActive) {
                        runCatching { mp.release() }
                        return@launch
                    }
                    preparedMp = mp
                    window = null
                }

                val rawDuration = runCatching { mp.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                val baseOffsetMs = if (isMp3Quran) window?.startMs ?: 0L else 0L
                val ayahEndCapMs = if (isMp3Quran) window?.endMs?.takeIf { it > baseOffsetMs } else null
                val targetStartMs = baseOffsetMs + startMs.coerceAtLeast(0L)
                val targetEndMs = when {
                    endMs != null && ayahEndCapMs != null -> minOf(baseOffsetMs + endMs, ayahEndCapMs)
                    endMs != null -> baseOffsetMs + endMs
                    else -> ayahEndCapMs
                }
                val safeSeek = if (rawDuration > 0L) {
                    targetStartMs.coerceIn(0L, (rawDuration - 50L).coerceAtLeast(0L))
                } else {
                    targetStartMs.coerceAtLeast(0L)
                }
                val stateDurationMs = if (isMp3Quran && ayahEndCapMs != null) {
                    (ayahEndCapMs - baseOffsetMs).coerceAtLeast(0L)
                } else {
                    rawDuration
                }

                runCatching { mp.seekTo(safeSeek.toInt()) }
                mp.setOnCompletionListener {
                    releasePlayer()
                    _state.update { it.copy(isPlaying = false, isLoading = false) }
                }
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                mp.start()
                mediaPlayer = mp
                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = true,
                        durationMs = stateDurationMs,
                        positionMs = startMs.coerceAtLeast(0L),
                        positionUpdatedAtMs = SystemClock.elapsedRealtime()
                    )
                }

                if (targetEndMs != null) {
                    val startedWallMs = SystemClock.elapsedRealtime()
                    segmentWatcherJob = scope.launch {
                        while (isActive && mp === mediaPlayer) {
                            val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                            val elapsedWall = SystemClock.elapsedRealtime() - startedWallMs
                            val timedOut = fallbackMaxDurationMs != null && elapsedWall >= fallbackMaxDurationMs
                            if (pos >= targetEndMs - 25L || timedOut) {
                                if (isMp3Quran) {
                                    runCatching { mp.pause() }
                                } else {
                                    releasePlayer()
                                }
                                _state.update { it.copy(isPlaying = false, isLoading = false) }
                                return@launch
                            }
                            delay(35L)
                        }
                    }
                } else if (fallbackMaxDurationMs != null && fallbackMaxDurationMs > 0L) {
                    delay(fallbackMaxDurationMs)
                    if (isActive && mp === mediaPlayer) {
                        if (isMp3Quran) {
                            runCatching { mp.pause() }
                        } else {
                            releasePlayer()
                        }
                        _state.update { it.copy(isPlaying = false, isLoading = false) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!canReuseMp3) {
                    if (preparedMp == null && cachedFile != null) {
                        runCatching { cachedFile.delete() }
                    }
                    releaseUnadopted(preparedMp)
                }
                abandonAudioFocusAndNoisy()
                Log.e(TAG, "Unable to play segment $surah:$ayah@$startMs", e)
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

    /**
     * Enables phrase-by-phrase looping within the active EveryAyah or MP3Quran ayah.
     */
    fun enablePhraseMode(phrases: List<AyahPhraseSpan>, startPhraseIndex: Int = 0) {
        val cur = _state.value
        val surah = cur.surah ?: return
        val ayah = cur.currentAyah ?: return
        if (phrases.size < 2) return

        val idx = startPhraseIndex.coerceIn(0, phrases.lastIndex)
        activeAyahPhrases = phrases
        clearNextPreload()
        _state.update {
            it.copy(
                phraseModeEnabled = true,
                activePhraseIndex = idx,
                totalPhrases = phrases.size,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null
            )
        }
        startPhrasePlayback(surah, ayah, idx)
    }

    /** Disables phrase mode and lets the active ayah play through naturally. */
    fun disablePhraseMode() {
        segmentWatcherJob?.cancel()
        activeAyahPhrases = emptyList()
        val cur = _state.value
        _state.update {
            it.copy(
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0
            )
        }
        val mp = mediaPlayer
        if (cur.isPlaying && mp != null) {
            attachActiveListeners(mp)
            if (cur.reciter.isMp3QuranSource) {
                activeTimingWindow?.let { startSegmentWatcher(mp, it) }
            } else {
                scheduleNextAyahPreload()
            }
        }
    }

    fun nextPhrase() {
        val cur = _state.value
        if (!cur.phraseModeEnabled || activeAyahPhrases.size < 2) {
            nextAyah()
            return
        }
        val surah = cur.surah ?: return
        val ayah = cur.currentAyah ?: return
        val idx = cur.activePhraseIndex ?: 0
        if (idx < activeAyahPhrases.lastIndex) {
            val nextIdx = idx + 1
            _state.update {
                it.copy(
                    activePhraseIndex = nextIdx,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null
                )
            }
            startPhrasePlayback(surah, ayah, nextIdx)
        } else {
            nextAyah()
        }
    }

    fun previousPhrase() {
        val cur = _state.value
        if (!cur.phraseModeEnabled || activeAyahPhrases.size < 2) {
            previousAyah()
            return
        }
        val surah = cur.surah ?: return
        val ayah = cur.currentAyah ?: return
        val idx = cur.activePhraseIndex ?: 0
        if (idx > 0) {
            val prevIdx = idx - 1
            _state.update {
                it.copy(
                    activePhraseIndex = prevIdx,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null
                )
            }
            startPhrasePlayback(surah, ayah, prevIdx)
        } else {
            previousAyah()
        }
    }

    private fun startPhrasePlayback(surah: Int, ayah: Int, phraseIdx: Int) {
        val phrase = activeAyahPhrases.getOrNull(phraseIdx) ?: return
        shadowPauseJob?.cancel()
        segmentWatcherJob?.cancel()
        playJob?.cancel()

        val reciter = _state.value.reciter
        val speed = _state.value.playbackSpeed
        val isMp3Quran = reciter.isMp3QuranSource
        val key = Triple(reciter, surah, ayah)
        val mp3Key = reciter to surah
        val existingMp = mediaPlayer
        val canReuse = if (isMp3Quran) {
            existingMp != null && loadedMp3QuranKey == mp3Key
        } else {
            existingMp != null && loadedEveryAyahKey == key
        }

        if (!canReuse) {
            releasePlayer(keepFocus = true)
            _state.update {
                it.copy(
                    isLoading = true,
                    isPlaying = false,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null
                )
            }
        }

        if (!requestAudioFocusAndNoisy()) {
            settleWithoutFocus()
            return
        }

        playJob = scope.launch {
            var preparedMp: MediaPlayer? = existingMp.takeIf { canReuse }
            var cachedFile: File? = null
            try {
                val window: AyahTimingWindow?
                val mp: MediaPlayer
                if (isMp3Quran) {
                    val timingMap = if (canReuse && cachedTimings.containsKey(mp3Key)) {
                        cachedTimings[mp3Key].orEmpty()
                    } else {
                        val (file, map) = ensureCachedMp3QuranSurah(reciter, surah)
                        cachedFile = file
                        map
                    }
                    if (!isActive) return@launch
                    mp = preparedMp ?: createPreparedPlayer(cachedFile!!).also { created ->
                        if (!isActive) {
                            runCatching { created.release() }
                            return@launch
                        }
                        preparedMp = created
                        loadedMp3QuranKey = mp3Key
                    }
                    window = timingMap[ayah] ?: activeTimingWindow
                    activeTimingWindow = window
                } else {
                    mp = if (canReuse && existingMp != null) {
                        existingMp
                    } else {
                        val file = ensureCachedAudioFile(reciter, surah, ayah)
                        cachedFile = file
                        if (!isActive) return@launch
                        val created = createPreparedPlayer(file)
                        if (!isActive) {
                            runCatching { created.release() }
                            return@launch
                        }
                        preparedMp = created
                        created
                    }
                    window = null
                }

                val rawDuration = runCatching { mp.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                val baseOffset = if (isMp3Quran) window?.startMs ?: 0L else 0L
                val ayahEndCap = if (isMp3Quran) window?.endMs?.takeIf { it > baseOffset } else null
                val targetSeek = (baseOffset + phrase.startMs).let { raw ->
                    if (rawDuration > 0L) raw.coerceIn(0L, (rawDuration - 50L).coerceAtLeast(0L)) else raw.coerceAtLeast(0L)
                }
                val targetEnd = when {
                    phrase.endMs != null && ayahEndCap != null -> minOf(baseOffset + phrase.endMs, ayahEndCap)
                    phrase.endMs != null -> baseOffset + phrase.endMs
                    ayahEndCap != null -> ayahEndCap
                    else -> null
                }
                val effectiveEnd = targetEnd ?: rawDuration.takeIf { it > 0L } ?: (targetSeek + 3_500L)
                lastAyahDurationMs = (effectiveEnd - targetSeek).coerceIn(1_000L, 30_000L)
                val stateDurationMs = if (isMp3Quran && ayahEndCap != null) {
                    (ayahEndCap - baseOffset).coerceAtLeast(0L)
                } else {
                    rawDuration
                }

                mp.setOnCompletionListener { completed -> handlePhraseCompleted(completed) }
                mp.setOnErrorListener { failed, what, extra ->
                    if (failed === mediaPlayer) {
                        Log.e(TAG, "MediaPlayer phrase error ($what, $extra)")
                        releasePlayer()
                        _state.update {
                            it.copy(isPlaying = false, isLoading = false, errorMessage = "Audio playback error")
                        }
                    }
                    true
                }
                runCatching { mp.seekTo(targetSeek.toInt()) }
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                mp.start()
                mediaPlayer = mp
                if (isMp3Quran) {
                    loadedMp3QuranKey = mp3Key
                } else {
                    loadedEveryAyahKey = key
                }

                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = true,
                        errorMessage = null,
                        durationMs = stateDurationMs,
                        positionMs = phrase.startMs,
                        positionUpdatedAtMs = SystemClock.elapsedRealtime()
                    )
                }

                if (targetEnd != null) {
                    segmentWatcherJob = scope.launch {
                        while (isActive && mp === mediaPlayer) {
                            val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                            if (playing) {
                                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                                if (pos >= targetEnd - 25L) {
                                    runCatching { mp.pause() }
                                    handlePhraseCompleted(mp)
                                    return@launch
                                }
                            }
                            delay(35L)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!canReuse) {
                    if (preparedMp == null && cachedFile != null) {
                        runCatching { cachedFile.delete() }
                    }
                    releaseUnadopted(preparedMp)
                }
                abandonAudioFocusAndNoisy()
                Log.e(TAG, "Unable to play phrase $phraseIdx of $surah:$ayah", e)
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

    private fun handlePhraseCompleted(completedMp: MediaPlayer) {
        if (completedMp !== mediaPlayer) return
        val cur = _state.value
        val pauseFactor = cur.pauseToRepeatFactor
        if (pauseFactor > 0f) {
            val pauseMs = ((lastAyahDurationMs / cur.playbackSpeed) * pauseFactor)
                .toLong()
                .coerceIn(1_500L, 25_000L)
            _state.update {
                it.copy(
                    isPlaying = false,
                    shadowPauseTotalMs = pauseMs,
                    shadowPauseRemainingMs = pauseMs
                )
            }
            shadowPauseJob?.cancel()
            shadowPauseJob = scope.launch {
                var remaining = pauseMs
                while (remaining > 0L && isActive) {
                    val step = minOf(SHADOW_PAUSE_TICK_MS, remaining)
                    delay(step)
                    remaining -= step
                    _state.update { it.copy(shadowPauseRemainingMs = remaining) }
                }
                if (isActive) {
                    _state.update { it.copy(shadowPauseRemainingMs = 0L, shadowPauseTotalMs = 0L) }
                    advanceAfterPhraseCompletion(completedMp)
                }
            }
        } else {
            advanceAfterPhraseCompletion(completedMp)
        }
    }

    private fun advanceAfterPhraseCompletion(completedMp: MediaPlayer) {
        val cur = _state.value
        val surah = cur.surah ?: return
        val ayah = cur.currentAyah ?: return
        val phrases = activeAyahPhrases
        val idx = cur.activePhraseIndex ?: 0

        if (phrases.size < 2 || !cur.phraseModeEnabled) {
            advanceAfterCompletion(completedMp)
            return
        }

        // Repeat current phrase if configured (0 = infinite)
        if (cur.repeatPerAyah == 0 || cur.currentRepeatIteration < cur.repeatPerAyah) {
            _state.update {
                it.copy(currentRepeatIteration = it.currentRepeatIteration + 1)
            }
            startPhrasePlayback(surah, ayah, idx)
            return
        }

        // Advance to next phrase inside the same ayah
        if (idx < phrases.lastIndex) {
            val nextIdx = idx + 1
            _state.update {
                it.copy(
                    activePhraseIndex = nextIdx,
                    currentRepeatIteration = 1
                )
            }
            startPhrasePlayback(surah, ayah, nextIdx)
            return
        }

        // Final phrase finished: loop phrase 0 if looping a single ayah, else exit phrase mode and advance
        if (cur.loopRange && cur.rangeStartAyah == cur.rangeEndAyah) {
            _state.update {
                it.copy(
                    activePhraseIndex = 0,
                    currentRepeatIteration = 1
                )
            }
            startPhrasePlayback(surah, ayah, 0)
            return
        }

        activeAyahPhrases = emptyList()
        _state.update {
            it.copy(
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0,
                currentRepeatIteration = 1
            )
        }
        advanceAfterCompletion(completedMp)
    }

    fun playRange(
        surah: Int,
        startAyah: Int,
        endAyah: Int,
        startFromAyah: Int = startAyah
    ) {
        shadowPauseJob?.cancel()
        activeAyahPhrases = emptyList()
        val safeStart = minOf(startAyah, endAyah).coerceAtLeast(1)
        val safeEnd = maxOf(startAyah, endAyah).coerceAtLeast(safeStart)
        val safeCurrent = startFromAyah.coerceIn(safeStart, safeEnd)

        _state.update {
            val normalizedLoopMode = if (it.loopMode == AudioLoopMode.LOOP_ALL_QUEUE) {
                if (it.loopRange) AudioLoopMode.LOOP_CURRENT_SURAH else AudioLoopMode.OFF
            } else {
                it.loopMode
            }
            it.copy(
                surah = surah,
                currentAyah = safeCurrent,
                rangeStartAyah = safeStart,
                rangeEndAyah = safeEnd,
                surahQueue = emptyList(),
                surahQueueIndex = 0,
                loopMode = normalizedLoopMode,
                loopRange = normalizedLoopMode == AudioLoopMode.LOOP_CURRENT_SURAH,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0,
                errorMessage = null
            )
        }
        startAyahPlayback(surah, safeCurrent)
        startMediaService()
    }

    fun playSurahQueue(
        queue: List<SurahQueueItem>,
        loopMode: AudioLoopMode = AudioLoopMode.LOOP_ALL_QUEUE,
        startIndex: Int = 0
    ) {
        val validQueue = queue.filter { it.surah in 1..114 && it.ayahCount > 0 }
        if (validQueue.isEmpty()) return
        shadowPauseJob?.cancel()
        activeAyahPhrases = emptyList()
        val safeIndex = startIndex.coerceIn(0, validQueue.lastIndex)
        val first = validQueue[safeIndex]
        val effectiveLoopMode = if (validQueue.size == 1 && loopMode == AudioLoopMode.LOOP_ALL_QUEUE) {
            AudioLoopMode.LOOP_CURRENT_SURAH
        } else {
            loopMode
        }

        _state.update {
            it.copy(
                surah = first.surah,
                currentAyah = 1,
                rangeStartAyah = 1,
                rangeEndAyah = first.ayahCount,
                surahQueue = validQueue,
                surahQueueIndex = safeIndex,
                loopMode = effectiveLoopMode,
                loopRange = effectiveLoopMode == AudioLoopMode.LOOP_CURRENT_SURAH,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0,
                errorMessage = null,
                durationMs = 0L,
                positionMs = 0L,
                positionUpdatedAtMs = SystemClock.elapsedRealtime()
            )
        }
        startAyahPlayback(first.surah, 1)
        startMediaService()
    }

    fun pausePlayback() {
        shadowPauseJob?.cancel()
        segmentWatcherJob?.cancel()
        if (_state.value.isLoading) {
            playJob?.cancel()
        }
        val pos = runCatching { mediaPlayer?.currentPosition?.toLong() }.getOrNull() ?: _state.value.positionMs
        _state.update {
            it.copy(
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                isPlaying = false,
                isLoading = false,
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
        if (_state.value.isInShadowPause || _state.value.isLoading) {
            pausePlayback()
            return
        }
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
                if (!requestAudioFocusAndNoisy()) return
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(cur.positionMs)
                runCatching {
                    mp.playbackParams = mp.playbackParams.setSpeed(cur.playbackSpeed)
                    mp.start()
                }
                if (cur.reciter.isMp3QuranSource) {
                    activeTimingWindow?.let { startSegmentWatcher(mp, it) }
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
            startMediaService()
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

    /**
     * Current playback position in milliseconds within the active ayah.
     * Reads directly from MediaPlayer when active (adjusted for MP3Quran ayah offset),
     * falling back to elapsed-time interpolation or exact state positionMs in tests.
     */
    fun currentAyahPositionMs(): Long {
        val s = _state.value
        val mp = mediaPlayer
        if (mp != null && s.isPlaying) {
            val raw = runCatching { mp.currentPosition.toLong() }.getOrNull()
            if (raw != null && raw >= 0L) {
                val offset = if (s.reciter.isMp3QuranSource) activeTimingWindow?.startMs ?: 0L else 0L
                return (raw - offset).coerceAtLeast(0L)
            }
        }
        if (!s.isPlaying) return s.positionMs.coerceAtLeast(0L)
        val updatedAt = s.positionUpdatedAtMs
        if (updatedAt <= 0L) return s.positionMs.coerceAtLeast(0L)
        val elapsed = (SystemClock.elapsedRealtime() - updatedAt).coerceAtLeast(0L)
        val estimated = s.positionMs + (elapsed * s.playbackSpeed).toLong()
        val cap = s.durationMs
        return if (cap > 0L) estimated.coerceIn(0L, cap) else estimated.coerceAtLeast(0L)
    }

    fun nextAyah() {
        shadowPauseJob?.cancel()
        activeAyahPhrases = emptyList()
        val cur = _state.value
        val surah = cur.surah ?: return
        val currentAyah = cur.currentAyah ?: return
        if (currentAyah < cur.rangeEndAyah) {
            val next = currentAyah + 1
            _state.update {
                it.copy(
                    currentAyah = next,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    phraseModeEnabled = false,
                    activePhraseIndex = null,
                    totalPhrases = 0,
                    errorMessage = null,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            startAyahPlayback(surah, next)
            return
        }
        if (cur.surahQueue.size > 1) {
            val nextIdx = (cur.surahQueueIndex + 1) % cur.surahQueue.size
            val nextItem = cur.surahQueue[nextIdx]
            _state.update {
                it.copy(
                    surah = nextItem.surah,
                    currentAyah = 1,
                    rangeStartAyah = 1,
                    rangeEndAyah = nextItem.ayahCount,
                    surahQueueIndex = nextIdx,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null,
                    durationMs = 0L,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            startAyahPlayback(nextItem.surah, 1)
            return
        }
        val wrapped = cur.rangeStartAyah
        _state.update {
            it.copy(
                currentAyah = wrapped,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null,
                positionMs = 0L,
                positionUpdatedAtMs = SystemClock.elapsedRealtime()
            )
        }
        startAyahPlayback(surah, wrapped)
    }

    fun previousAyah() {
        shadowPauseJob?.cancel()
        activeAyahPhrases = emptyList()
        val cur = _state.value
        val surah = cur.surah ?: return
        val currentAyah = cur.currentAyah ?: return
        if (currentAyah > cur.rangeStartAyah) {
            val prev = currentAyah - 1
            _state.update {
                it.copy(
                    currentAyah = prev,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    phraseModeEnabled = false,
                    activePhraseIndex = null,
                    totalPhrases = 0,
                    errorMessage = null,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            startAyahPlayback(surah, prev)
            return
        }
        if (cur.surahQueue.size > 1) {
            val prevIdx = if (cur.surahQueueIndex > 0) cur.surahQueueIndex - 1 else cur.surahQueue.lastIndex
            val prevItem = cur.surahQueue[prevIdx]
            _state.update {
                it.copy(
                    surah = prevItem.surah,
                    currentAyah = prevItem.ayahCount,
                    rangeStartAyah = 1,
                    rangeEndAyah = prevItem.ayahCount,
                    surahQueueIndex = prevIdx,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null,
                    durationMs = 0L,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            startAyahPlayback(prevItem.surah, prevItem.ayahCount)
            return
        }
        val wrapped = cur.rangeEndAyah
        _state.update {
            it.copy(
                currentAyah = wrapped,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null,
                positionMs = 0L,
                positionUpdatedAtMs = SystemClock.elapsedRealtime()
            )
        }
        startAyahPlayback(surah, wrapped)
    }

    fun nextSurah() {
        shadowPauseJob?.cancel()
        val cur = _state.value
        if (cur.surahQueue.size > 1) {
            val nextIdx = (cur.surahQueueIndex + 1) % cur.surahQueue.size
            val nextItem = cur.surahQueue[nextIdx]
            _state.update {
                it.copy(
                    surah = nextItem.surah,
                    currentAyah = 1,
                    rangeStartAyah = 1,
                    rangeEndAyah = nextItem.ayahCount,
                    surahQueueIndex = nextIdx,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null,
                    durationMs = 0L,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            startAyahPlayback(nextItem.surah, 1)
        } else {
            val surah = cur.surah ?: return
            _state.update {
                it.copy(
                    currentAyah = cur.rangeStartAyah,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            startAyahPlayback(surah, cur.rangeStartAyah)
        }
    }

    fun previousSurah() {
        shadowPauseJob?.cancel()
        val cur = _state.value
        if (cur.surahQueue.size > 1) {
            val prevIdx = if (cur.surahQueueIndex > 0) cur.surahQueueIndex - 1 else cur.surahQueue.lastIndex
            val prevItem = cur.surahQueue[prevIdx]
            _state.update {
                it.copy(
                    surah = prevItem.surah,
                    currentAyah = 1,
                    rangeStartAyah = 1,
                    rangeEndAyah = prevItem.ayahCount,
                    surahQueueIndex = prevIdx,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null,
                    durationMs = 0L,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            startAyahPlayback(prevItem.surah, 1)
        } else {
            val surah = cur.surah ?: return
            _state.update {
                it.copy(
                    currentAyah = cur.rangeStartAyah,
                    currentRepeatIteration = 1,
                    shadowPauseRemainingMs = 0L,
                    shadowPauseTotalMs = 0L,
                    errorMessage = null,
                    positionMs = 0L,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            startAyahPlayback(surah, cur.rangeStartAyah)
        }
    }

    fun stop() {
        shadowPauseJob?.cancel()
        shadowPauseJob = null
        playJob?.cancel()
        playJob = null
        activeAyahPhrases = emptyList()
        loadedEveryAyahKey = null
        releasePlayer()
        _state.update {
            it.copy(
                isPlaying = false,
                isLoading = false,
                surah = null,
                currentAyah = null,
                surahQueue = emptyList(),
                surahQueueIndex = 0,
                currentRepeatIteration = 1,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                phraseModeEnabled = false,
                activePhraseIndex = null,
                totalPhrases = 0,
                errorMessage = null,
                durationMs = 0L,
                positionMs = 0L,
                positionUpdatedAtMs = 0L
            )
        }
        // AudioPlaybackService stops itself on surah == null. Calling stopService() before it
        // reached startForeground() would crash the app.
    }

    fun downloadSurahForOffline(surah: Int, ayahCount: Int, reciter: ReciterOption = _state.value.reciter) {
        downloadJob?.cancel()
        downloadJob = scope.launch {
            _state.update { it.copy(downloadProgress = 0 to ayahCount, errorMessage = null) }
            try {
                if (reciter.isMp3QuranSource) {
                    ensureCachedMp3QuranSurah(reciter, surah)
                    _state.update { it.copy(downloadProgress = ayahCount to ayahCount) }
                } else {
                    var completed = 0
                    for (ayah in 1..ayahCount) {
                        if (!isActive) break
                        ensureCachedAudioFile(reciter, surah, ayah)
                        completed++
                        _state.update { it.copy(downloadProgress = completed to ayahCount) }
                    }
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
        val file = if (reciter.isMp3QuranSource) {
            surahCacheFileFor(context, reciter, surah)
        } else {
            cacheFileFor(reciter, surah, ayah)
        }
        return file.exists() && file.length() > 1024
    }

    fun countCachedAyat(reciter: ReciterOption, surah: Int, ayahCount: Int): Int {
        if (reciter.isMp3QuranSource) {
            return if (isAyahCached(reciter, surah, 1)) ayahCount else 0
        }
        var count = 0
        for (a in 1..ayahCount) {
            if (isAyahCached(reciter, surah, a)) count++
        }
        return count
    }

    private fun startAyahPlayback(surah: Int, ayah: Int) {
        shadowPauseJob?.cancel()
        segmentWatcherJob?.cancel()
        playJob?.cancel()

        val reciter = _state.value.reciter
        val speed = _state.value.playbackSpeed
        if (reciter.isMp3QuranSource) {
            startMp3QuranAyahPlayback(reciter, surah, ayah, speed)
            return
        }
        releasePlayer(keepFocus = true)
        _state.update {
            it.copy(
                isLoading = true,
                isPlaying = false,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null
            )
        }

        // Requested before loading so that noisy/focus-loss events can also cancel a pending load.
        if (!requestAudioFocusAndNoisy()) {
            settleWithoutFocus()
            return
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
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                mp.start()
                mediaPlayer = mp
                loadedEveryAyahKey = Triple(reciter, surah, ayah)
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
                releaseUnadopted(preparedMp)
                abandonAudioFocusAndNoisy()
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

    private fun releaseUnadopted(player: MediaPlayer?) {
        if (player != null && player !== mediaPlayer) {
            runCatching { player.release() }
        }
    }

    private fun settleWithoutFocus() {
        abandonAudioFocusAndNoisy()
        _state.update { it.copy(isLoading = false, isPlaying = false) }
    }

    private suspend fun createPreparedPlayer(file: File): MediaPlayer {
        var created: MediaPlayer? = null
        var delivered = false
        try {
            val prepared = withContext(Dispatchers.IO) {
                MediaPlayer().also { created = it }.apply {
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
            delivered = true
            return prepared
        } finally {
            // Covers prepare() failures and cancellation while returning from the IO dispatcher.
            if (!delivered) runCatching { created?.release() }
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
            abandonAudioFocusAndNoisy()
            true
        }
    }

    private fun refreshNextPreload() {
        if (mediaPlayer != null && _state.value.surah != null && _state.value.currentAyah != null) {
            scheduleNextAyahPreload()
        }
    }

    private fun startMp3QuranAyahPlayback(
        reciter: ReciterOption,
        surah: Int,
        ayah: Int,
        speed: Float
    ) {
        val key = reciter to surah
        val existingMp = mediaPlayer
        val canReuse = existingMp != null && loadedMp3QuranKey == key

        _state.update {
            it.copy(
                isLoading = !canReuse,
                isPlaying = false,
                shadowPauseRemainingMs = 0L,
                shadowPauseTotalMs = 0L,
                errorMessage = null
            )
        }

        if (!canReuse) {
            releasePlayer(keepFocus = true)
        } else {
            clearNextPreload()
        }

        if (!requestAudioFocusAndNoisy()) {
            settleWithoutFocus()
            return
        }

        playJob = scope.launch {
            var preparedMp: MediaPlayer? = existingMp.takeIf { canReuse }
            var cachedFile: File? = null
            try {
                val timings = if (canReuse && cachedTimings.containsKey(key)) {
                    cachedTimings[key].orEmpty()
                } else {
                    val (file, map) = ensureCachedMp3QuranSurah(reciter, surah)
                    cachedFile = file
                    map
                }
                if (!isActive) return@launch

                val mp = preparedMp ?: createPreparedPlayer(cachedFile!!).also { created ->
                    if (!isActive) {
                        runCatching { created.release() }
                        return@launch
                    }
                    preparedMp = created
                    attachActiveListeners(created)
                    mediaPlayer = created
                    loadedMp3QuranKey = key
                }

                val totalMs = runCatching { mp.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                val window = timings[ayah]
                activeTimingWindow = window
                val startMs = window?.startMs?.coerceIn(0L, totalMs.coerceAtLeast(1L)) ?: 0L
                val ayahDurationMs = if (window != null && window.endMs > window.startMs) {
                    window.endMs - window.startMs
                } else {
                    totalMs
                }
                lastAyahDurationMs = ayahDurationMs.coerceIn(1_500L, 45_000L)

                runCatching { mp.seekTo(startMs.toInt()) }
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                mp.start()

                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = true,
                        errorMessage = null,
                        durationMs = ayahDurationMs,
                        positionMs = 0L,
                        positionUpdatedAtMs = SystemClock.elapsedRealtime()
                    )
                }
                if (window != null && window.endMs > 0L) {
                    startSegmentWatcher(mp, window)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!canReuse) {
                    if (preparedMp == null && cachedFile != null) {
                        runCatching { cachedFile.delete() }
                    }
                    releaseUnadopted(preparedMp)
                }
                abandonAudioFocusAndNoisy()
                Log.e(TAG, "Unable to load/play MP3Quran ${reciter.id} $surah:$ayah", e)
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

    private fun startSegmentWatcher(mp: MediaPlayer, window: AyahTimingWindow) {
        segmentWatcherJob?.cancel()
        segmentWatcherJob = scope.launch {
            while (isActive && mp === mediaPlayer) {
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (playing) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    if (pos >= window.endMs - 40L) {
                        runCatching { mp.pause() }
                        handleAyahCompleted(mp)
                        return@launch
                    }
                }
                delay(60L)
            }
        }
    }

    private suspend fun ensureCachedMp3QuranSurah(
        reciter: ReciterOption,
        surah: Int
    ): Pair<File, Map<Int, AyahTimingWindow>> = withContext(Dispatchers.IO) {
        val mp3File = surahCacheFileFor(context, reciter, surah)
        if (!isValidAudioFile(mp3File)) {
            downloadAudioFile(okHttpClient, buildMp3QuranSurahUrl(reciter, surah), mp3File)
        }
        val timingFile = surahTimingFileFor(context, reciter, surah)
        if (!timingFile.exists() || timingFile.length() < 10L) {
            runCatching {
                downloadTextFile(okHttpClient, buildMp3QuranTimingUrl(reciter, surah), timingFile)
            }
        }
        val parsed = runCatching {
            if (timingFile.exists()) parseMp3QuranTimingJson(timingFile.readText(Charsets.UTF_8))
            else emptyMap()
        }.getOrDefault(emptyMap())
        if (parsed.isNotEmpty()) {
            cachedTimings[reciter to surah] = parsed
        }
        mp3File to parsed
    }

    private fun scheduleNextAyahPreload() {
        clearNextPreload()
        val cur = _state.value
        if (cur.reciter.isMp3QuranSource) return
        if (cur.phraseModeEnabled) return
        val surah = cur.surah ?: return
        val currentAyah = cur.currentAyah ?: return
        val nextStep = computeNextStep(cur) ?: return
        val targetSurah = nextStep.surah
        val targetAyah = nextStep.ayah
        val reciter = cur.reciter

        preloadJob = scope.launch {
            try {
                val file = ensureCachedAudioFile(reciter, targetSurah, targetAyah)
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
                    nextPreparedTarget = targetSurah to targetAyah
                } else {
                    runCatching { nextMp.release() }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "Next ayah preload skipped for $targetSurah:$targetAyah: ${e.message}")
            }
        }
    }

    private fun clearNextPreload() {
        preloadJob?.cancel()
        preloadJob = null
        nextPreparedTarget = null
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
            releasePlayer(keepFocus = true)
            _state.update {
                it.copy(
                    isPlaying = false,
                    shadowPauseTotalMs = pauseMs,
                    shadowPauseRemainingMs = pauseMs
                )
            }
            shadowPauseJob?.cancel()
            shadowPauseJob = scope.launch {
                val nextStep = computeNextStep(_state.value)
                if (nextStep != null) {
                    launch {
                        runCatching {
                            ensureCachedAudioFile(_state.value.reciter, nextStep.surah, nextStep.ayah)
                        }
                    }
                }
                var remaining = pauseMs
                while (remaining > 0L && isActive) {
                    val step = minOf(SHADOW_PAUSE_TICK_MS, remaining)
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
        val nextStep = computeNextStep(cur)
        if (nextStep == null) {
            releasePlayer()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isLoading = false,
                    currentRepeatIteration = 1,
                    positionMs = it.durationMs,
                    positionUpdatedAtMs = SystemClock.elapsedRealtime()
                )
            }
            return
        }

        val preloaded = nextMediaPlayer
        val expectedTarget = nextStep.surah to nextStep.ayah
        if (preloaded != null && nextPreparedTarget == expectedTarget && completedMp != null) {
            // Android already started `preloaded` seamlessly via setNextMediaPlayer
            nextMediaPlayer = null
            nextPreparedTarget = null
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
                    surah = nextStep.surah,
                    currentAyah = nextStep.ayah,
                    rangeStartAyah = nextStep.rangeStartAyah,
                    rangeEndAyah = nextStep.rangeEndAyah,
                    surahQueueIndex = nextStep.queueIndex,
                    currentRepeatIteration = nextStep.repeatIteration,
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

        _state.update {
            it.copy(
                surah = nextStep.surah,
                currentAyah = nextStep.ayah,
                rangeStartAyah = nextStep.rangeStartAyah,
                rangeEndAyah = nextStep.rangeEndAyah,
                surahQueueIndex = nextStep.queueIndex,
                currentRepeatIteration = nextStep.repeatIteration,
                durationMs = 0L,
                positionMs = 0L,
                positionUpdatedAtMs = SystemClock.elapsedRealtime()
            )
        }
        startAyahPlayback(nextStep.surah, nextStep.ayah)
    }

    private suspend fun ensureCachedAudioFile(
        reciter: ReciterOption,
        surah: Int,
        ayah: Int
    ): File = withContext(Dispatchers.IO) {
        val target = cacheFileFor(reciter, surah, ayah)
        if (!isValidAudioFile(target)) {
            downloadAudioFile(okHttpClient, buildEveryAyahUrl(reciter, surah, ayah), target)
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

    /** Returns false only when the system refused audio focus. */
    private fun requestAudioFocusAndNoisy(): Boolean {
        val am = audioManager ?: return true
        val result = runCatching {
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
        }.getOrNull()
        if (result == AudioManager.AUDIOFOCUS_REQUEST_FAILED) return false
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
        return true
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

    private fun releasePlayer(keepFocus: Boolean = false) {
        segmentWatcherJob?.cancel()
        segmentWatcherJob = null
        activeTimingWindow = null
        loadedMp3QuranKey = null
        clearNextPreload()
        if (!keepFocus) abandonAudioFocusAndNoisy()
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
        /**
         * Pure transition resolver for ayah repeats, single-Surah loops, and multi-Surah queues.
         */
        fun computeNextStep(cur: AudioPlaybackState): NextPlaybackStep? {
            val surah = cur.surah ?: return null
            val ayah = cur.currentAyah ?: return null
            if (cur.repeatPerAyah == 0 || cur.currentRepeatIteration < cur.repeatPerAyah) {
                return NextPlaybackStep(
                    surah = surah,
                    ayah = ayah,
                    repeatIteration = cur.currentRepeatIteration + 1,
                    queueIndex = cur.surahQueueIndex,
                    rangeStartAyah = cur.rangeStartAyah,
                    rangeEndAyah = cur.rangeEndAyah
                )
            }
            if (ayah < cur.rangeEndAyah) {
                return NextPlaybackStep(
                    surah = surah,
                    ayah = ayah + 1,
                    repeatIteration = 1,
                    queueIndex = cur.surahQueueIndex,
                    rangeStartAyah = cur.rangeStartAyah,
                    rangeEndAyah = cur.rangeEndAyah
                )
            }
            val shouldLoopCurrentSurah = cur.loopMode == AudioLoopMode.LOOP_CURRENT_SURAH ||
                (cur.surahQueue.isEmpty() && cur.loopRange)
            if (shouldLoopCurrentSurah) {
                return NextPlaybackStep(
                    surah = surah,
                    ayah = cur.rangeStartAyah,
                    repeatIteration = 1,
                    queueIndex = cur.surahQueueIndex,
                    rangeStartAyah = cur.rangeStartAyah,
                    rangeEndAyah = cur.rangeEndAyah
                )
            }
            if (cur.surahQueue.isNotEmpty()) {
                val nextIndex = cur.surahQueueIndex + 1
                if (nextIndex < cur.surahQueue.size) {
                    val nextItem = cur.surahQueue[nextIndex]
                    return NextPlaybackStep(
                        surah = nextItem.surah,
                        ayah = 1,
                        repeatIteration = 1,
                        queueIndex = nextIndex,
                        rangeStartAyah = 1,
                        rangeEndAyah = nextItem.ayahCount
                    )
                }
                if (cur.loopMode == AudioLoopMode.LOOP_ALL_QUEUE) {
                    val firstItem = cur.surahQueue.first()
                    return NextPlaybackStep(
                        surah = firstItem.surah,
                        ayah = 1,
                        repeatIteration = 1,
                        queueIndex = 0,
                        rangeStartAyah = 1,
                        rangeEndAyah = firstItem.ayahCount
                    )
                }
            }
            return null
        }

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

        fun surahCacheFileFor(context: Context, reciter: ReciterOption, surah: Int): File {
            val fileName = String.format(Locale.US, "%03d.mp3", surah)
            return File(reciterCacheDir(context, reciter), fileName)
        }

        fun surahTimingFileFor(context: Context, reciter: ReciterOption, surah: Int): File {
            val fileName = String.format(Locale.US, "%03d.timing.json", surah)
            return File(reciterCacheDir(context, reciter), fileName)
        }

        fun buildMp3QuranSurahUrl(reciter: ReciterOption, surah: Int): String {
            val base = reciter.mp3QuranServerUrl.orEmpty()
            val fileName = String.format(Locale.US, "%03d.mp3", surah)
            return "$base$fileName"
        }

        fun buildMp3QuranTimingUrl(reciter: ReciterOption, surah: Int): String {
            return "https://www.mp3quran.net/api/v3/ayat_timing?surah=$surah&read=${reciter.mp3QuranReadId}"
        }

        private val TIMING_OBJ_REGEX = Regex("""\{[^{}]*\}""")
        private val TIMING_AYAH_REGEX = Regex(""""ayah"\s*:\s*(\d+)""")
        private val TIMING_START_REGEX = Regex(""""start_time"\s*:\s*(\d+)""")
        private val TIMING_END_REGEX = Regex(""""end_time"\s*:\s*(\d+)""")

        fun parseMp3QuranTimingJson(rawJson: String): Map<Int, AyahTimingWindow> {
            if (rawJson.isBlank()) return emptyMap()
            val trimmed = rawJson.trim()
            if (!trimmed.startsWith("[")) return emptyMap()
            val map = HashMap<Int, AyahTimingWindow>()
            for (match in TIMING_OBJ_REGEX.findAll(trimmed)) {
                val obj = match.value
                val ayah = TIMING_AYAH_REGEX.find(obj)?.groupValues?.get(1)?.toIntOrNull() ?: continue
                val startMs = TIMING_START_REGEX.find(obj)?.groupValues?.get(1)?.toLongOrNull() ?: continue
                val endMs = TIMING_END_REGEX.find(obj)?.groupValues?.get(1)?.toLongOrNull() ?: continue
                if (ayah > 0 && startMs >= 0L && endMs > startMs) {
                    map[ayah] = AyahTimingWindow(ayah, startMs, endMs)
                }
            }
            return map
        }
    }
}
