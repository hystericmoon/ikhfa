package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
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
    val downloadProgress: Pair<Int, Int>? = null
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
    private var playJob: Job? = null
    private var shadowPauseJob: Job? = null
    private var downloadJob: Job? = null
    private var lastAyahDurationMs: Long = 3_500L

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
    }

    fun setRepeatPerAyah(repeatCount: Int) {
        _state.update { it.copy(repeatPerAyah = repeatCount, currentRepeatIteration = 1) }
    }

    fun setLoopRange(loop: Boolean) {
        _state.update { it.copy(loopRange = loop) }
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
    }

    fun togglePlayPause() {
        shadowPauseJob?.cancel()
        _state.update { it.copy(shadowPauseRemainingMs = 0L, shadowPauseTotalMs = 0L) }
        val mp = mediaPlayer
        val cur = _state.value
        if (mp != null) {
            if (cur.isPlaying) {
                runCatching { mp.pause() }
                _state.update { it.copy(isPlaying = false) }
            } else {
                runCatching {
                    mp.playbackParams = mp.playbackParams.setSpeed(cur.playbackSpeed)
                    mp.start()
                }
                _state.update { it.copy(isPlaying = true, errorMessage = null) }
            }
        } else if (cur.surah != null && cur.currentAyah != null) {
            startAyahPlayback(cur.surah, cur.currentAyah)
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
                errorMessage = null
            )
        }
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
                    handleAyahCompleted()
                }
                mp.setOnErrorListener { _, what, extra ->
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
                lastAyahDurationMs = mp.duration.toLong().coerceIn(1_500L, 45_000L)
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                mp.start()
                mediaPlayer = mp
                _state.update { it.copy(isLoading = false, isPlaying = true, errorMessage = null) }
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

    private fun handleAyahCompleted() {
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
                var remaining = pauseMs
                while (remaining > 0L && isActive) {
                    val step = minOf(100L, remaining)
                    delay(step)
                    remaining -= step
                    _state.update { it.copy(shadowPauseRemainingMs = remaining) }
                }
                if (isActive) {
                    _state.update { it.copy(shadowPauseRemainingMs = 0L, shadowPauseTotalMs = 0L) }
                    advanceAfterCompletion()
                }
            }
        } else {
            advanceAfterCompletion()
        }
    }

    private fun advanceAfterCompletion() {
        val cur = _state.value
        val surah = cur.surah ?: return
        val ayah = cur.currentAyah ?: return

        if (cur.repeatPerAyah == 0 || cur.currentRepeatIteration < cur.repeatPerAyah) {
            _state.update { it.copy(currentRepeatIteration = it.currentRepeatIteration + 1) }
            startAyahPlayback(surah, ayah)
            return
        }

        if (ayah < cur.rangeEndAyah) {
            val nextAyah = ayah + 1
            _state.update { it.copy(currentAyah = nextAyah, currentRepeatIteration = 1) }
            startAyahPlayback(surah, nextAyah)
            return
        }

        if (cur.loopRange) {
            _state.update { it.copy(currentAyah = cur.rangeStartAyah, currentRepeatIteration = 1) }
            startAyahPlayback(surah, cur.rangeStartAyah)
        } else {
            releasePlayer()
            _state.update { it.copy(isPlaying = false, isLoading = false, currentRepeatIteration = 1) }
        }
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

    private fun cacheFileFor(reciter: ReciterOption, surah: Int, ayah: Int): File {
        val fileName = String.format(Locale.US, "%03d%03d.mp3", surah, ayah)
        return File(File(context.filesDir, "audio/${reciter.everyAyahFolder}"), fileName)
    }

    private fun releasePlayer() {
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
        fun buildEveryAyahUrl(reciter: ReciterOption, surah: Int, ayah: Int): String {
            val fileName = String.format(Locale.US, "%03d%03d.mp3", surah, ayah)
            return "https://everyayah.com/data/${reciter.everyAyahFolder}/$fileName"
        }
    }
}
