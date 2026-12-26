package com.example.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.util.Locale

private const val TAG = "AudioDownloadMgr"

data class ReciterStorageStat(
    val reciter: ReciterOption,
    val cachedAyahCount: Int = 0,
    val totalBytes: Long = 0L
)

data class BatchAudioDownloadState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isWaitingForWifi: Boolean = false,
    val reciter: ReciterOption? = null,
    val scopeLabel: String = "",
    val completedAyat: Int = 0,
    val totalAyat: Int = 0,
    val currentSurah: Int? = null,
    val errorMessage: String? = null,
    val storageStats: Map<ReciterOption, ReciterStorageStat> = emptyMap(),
    val isScanningStorage: Boolean = false
) {
    val progressFraction: Float
        get() = if (totalAyat > 0) (completedAyat.toFloat() / totalAyat.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Shared process-wide bridge so foreground services ([AudioDownloadService] and
 * [AudioPlaybackService]) stay synchronized with the active app repositories cleanly.
 */
object AudioServiceBridge {
    @Volatile
    var audioPlayer: EveryAyahAudioPlayer? = null

    @Volatile
    var downloadManager: AudioDownloadManager? = null

    @Volatile
    var surahNameProvider: ((Int) -> String)? = null

    @Volatile
    var surahArabicNameProvider: ((Int) -> String)? = null
}

/**
 * Whole-Quran, per-Juz, and per-Surah offline audio download manager with pause/resume/cancel,
 * Wi-Fi-only guard, isolated per-reciter storage tracking, and foreground service integration.
 */
class AudioDownloadManager(
    private val context: Context,
    private val quranRepository: QuranRepository,
    private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(BatchAudioDownloadState())
    val state: StateFlow<BatchAudioDownloadState> = _state.asStateFlow()

    @Volatile
    private var pausedFlag: Boolean = false

    @Volatile
    private var wifiOnlyFlag: Boolean = true

    private val batchLock = Any()
    private var activeJob: Job? = null
    private var batchGeneration: Long = 0L
    // Bumped by every enqueue/cancel so a batch still resolving its ayah list can be dropped.
    private var latestRequest: Long = 0L

    init {
        AudioServiceBridge.downloadManager = this
        refreshStorageStats()
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        wifiOnlyFlag = wifiOnly
    }

    fun enqueueWholeQuran(reciter: ReciterOption, wifiOnly: Boolean) {
        wifiOnlyFlag = wifiOnly
        val request = nextRequest()
        scope.launch {
            val allAyat = runCatching { quranRepository.getAllAyat() }.getOrDefault(emptyList())
            val pairs = allAyat.map { it.surah to it.ayah }
            startBatch(reciter, "Whole Quran (114 surahs)", pairs, request)
        }
    }

    fun enqueueJuz(reciter: ReciterOption, juzNumber: Int, wifiOnly: Boolean) {
        wifiOnlyFlag = wifiOnly
        val safeJuz = juzNumber.coerceIn(1, 30)
        val request = nextRequest()
        scope.launch {
            val juzAyat = runCatching {
                quranRepository.getAllAyat().filter { it.juz == safeJuz }
            }.getOrDefault(emptyList())
            val pairs = juzAyat.map { it.surah to it.ayah }
            startBatch(reciter, "Juz $safeJuz", pairs, request)
        }
    }

    fun enqueueSurah(reciter: ReciterOption, surahNumber: Int, ayahCount: Int, wifiOnly: Boolean) {
        wifiOnlyFlag = wifiOnly
        val safeSurah = surahNumber.coerceIn(1, 114)
        val pairs = (1..ayahCount.coerceAtLeast(1)).map { safeSurah to it }
        startBatch(reciter, "Surah $safeSurah", pairs, nextRequest())
    }

    fun pause() {
        if (!_state.value.isRunning) return
        pausedFlag = true
        _state.update { it.copy(isPaused = true, isWaitingForWifi = false) }
    }

    fun resume() {
        if (!_state.value.isRunning) return
        pausedFlag = false
        _state.update { it.copy(isPaused = false, errorMessage = null) }
        // The service may be gone (for example after a dataSync timeout).
        startDownloadService()
    }

    fun cancel() {
        synchronized(batchLock) {
            latestRequest++
            batchGeneration++
            pausedFlag = false
            activeJob?.cancel()
            activeJob = null
            _state.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    isWaitingForWifi = false,
                    currentSurah = null,
                    errorMessage = null
                )
            }
        }
        refreshStorageStats()
    }

    private fun nextRequest(): Long = synchronized(batchLock) { ++latestRequest }

    /** Applies [transform] only while [generation] is still the current batch. */
    private fun updateBatch(generation: Long, transform: (BatchAudioDownloadState) -> BatchAudioDownloadState) {
        synchronized(batchLock) {
            if (generation == batchGeneration) _state.update(transform)
        }
    }

    fun refreshStorageStats() {
        scope.launch {
            _state.update { it.copy(isScanningStorage = true) }
            val stats = ReciterOption.entries.associateWith { reciter ->
                val dir = EveryAyahAudioPlayer.reciterCacheDir(context, reciter)
                var count = 0
                var bytes = 0L
                if (dir.exists() && dir.isDirectory) {
                    dir.listFiles()?.forEach { f ->
                        if (f.isFile && f.name.endsWith(".mp3") && f.length() > 1024L) {
                            count++
                            bytes += f.length()
                        }
                    }
                }
                ReciterStorageStat(
                    reciter = reciter,
                    cachedAyahCount = count,
                    totalBytes = bytes
                )
            }
            _state.update { it.copy(storageStats = stats, isScanningStorage = false) }
        }
    }

    suspend fun getSurahStorageBytes(reciter: ReciterOption, surah: Int): Pair<Int, Long> =
        withContext(Dispatchers.IO) {
            if (reciter.isMp3QuranSource) {
                val file = EveryAyahAudioPlayer.surahCacheFileFor(context, reciter, surah)
                if (file.exists() && file.length() > 1024L) {
                    val count = runCatching {
                        quranRepository.getSurah(surah)?.ayahCount
                    }.getOrNull() ?: 1
                    return@withContext count to file.length()
                }
                return@withContext (0 to 0L)
            }
            val dir = EveryAyahAudioPlayer.reciterCacheDir(context, reciter)
            if (!dir.exists() || !dir.isDirectory) return@withContext (0 to 0L)
            val prefix = String.format(Locale.US, "%03d", surah)
            var count = 0
            var bytes = 0L
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.name.startsWith(prefix) && f.name.endsWith(".mp3") && f.length() > 1024L) {
                    count++
                    bytes += f.length()
                }
            }
            count to bytes
        }

    fun clearReciterCache(reciter: ReciterOption) {
        scope.launch {
            if (_state.value.isRunning && _state.value.reciter == reciter) {
                cancel()
            }
            val dir = EveryAyahAudioPlayer.reciterCacheDir(context, reciter)
            if (dir.exists()) {
                runCatching { dir.deleteRecursively() }
            }
            refreshStorageStats()
        }
    }

    fun clearSurahCache(reciter: ReciterOption, surah: Int) {
        scope.launch {
            val dir = EveryAyahAudioPlayer.reciterCacheDir(context, reciter)
            if (dir.exists() && dir.isDirectory) {
                val prefix = String.format(Locale.US, "%03d", surah)
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.startsWith(prefix)) {
                        runCatching { f.delete() }
                    }
                }
            }
            refreshStorageStats()
        }
    }

    private fun startBatch(
        reciter: ReciterOption,
        scopeLabel: String,
        ayatPairs: List<Pair<Int, Int>>,
        request: Long
    ) {
        if (ayatPairs.isEmpty()) return
        val allCached = ayatPairs.all { (surah, ayah) -> isCached(reciter, surah, ayah) }
        synchronized(batchLock) {
            if (request != latestRequest) return
            activeJob?.cancel()
            activeJob = null
            pausedFlag = false
            val generation = ++batchGeneration

            updateBatch(generation) {
                it.copy(
                    isRunning = !allCached,
                    isPaused = false,
                    isWaitingForWifi = false,
                    reciter = reciter,
                    scopeLabel = scopeLabel,
                    completedAyat = if (allCached) ayatPairs.size else 0,
                    totalAyat = ayatPairs.size,
                    currentSurah = if (allCached) null else ayatPairs.first().first,
                    errorMessage = null
                )
            }
            if (!allCached) {
                startDownloadService()
                activeJob = launchBatch(generation, reciter, ayatPairs)
            }
        }
        if (allCached) refreshStorageStats()
    }

    private fun isCached(reciter: ReciterOption, surah: Int, ayah: Int): Boolean {
        val file = if (reciter.isMp3QuranSource) {
            EveryAyahAudioPlayer.surahCacheFileFor(context, reciter, surah)
        } else {
            EveryAyahAudioPlayer.cacheFileFor(context, reciter, surah, ayah)
        }
        return file.exists() && file.length() > 1024L
    }

    private fun launchBatch(
        generation: Long,
        reciter: ReciterOption,
        ayatPairs: List<Pair<Int, Int>>
    ): Job = scope.launch {
        var completed = 0
        var consecutiveErrors = 0
        try {
            if (reciter.isMp3QuranSource) {
                val bySurah = ayatPairs.groupBy { it.first }
                for ((surah, pairs) in bySurah) {
                    if (!isActive) break
                    while (pausedFlag && isActive) delay(250L)
                    if (!isActive) break

                    val target = EveryAyahAudioPlayer.surahCacheFileFor(context, reciter, surah)
                    val timingTarget = EveryAyahAudioPlayer.surahTimingFileFor(context, reciter, surah)
                    if (target.exists() && target.length() > 1024L) {
                        if (!timingTarget.exists() || timingTarget.length() < 10L) {
                            runCatching {
                                downloadTextFile(okHttpClient, EveryAyahAudioPlayer.buildMp3QuranTimingUrl(reciter, surah), timingTarget)
                            }
                        }
                        completed += pairs.size
                        updateBatch(generation) {
                            it.copy(completedAyat = completed, currentSurah = surah, isWaitingForWifi = false)
                        }
                        continue
                    }

                    while (wifiOnlyFlag && !isOnUnmeteredWifi() && isActive) {
                        updateBatch(generation) { it.copy(isWaitingForWifi = true) }
                        delay(1_500L)
                        while (pausedFlag && isActive) delay(250L)
                    }
                    if (!isActive) break
                    if (_state.value.isWaitingForWifi) {
                        updateBatch(generation) { it.copy(isWaitingForWifi = false) }
                    }

                    try {
                        downloadAudioFile(
                            okHttpClient,
                            EveryAyahAudioPlayer.buildMp3QuranSurahUrl(reciter, surah),
                            target
                        )
                        runCatching {
                            downloadTextFile(
                                okHttpClient,
                                EveryAyahAudioPlayer.buildMp3QuranTimingUrl(reciter, surah),
                                timingTarget
                            )
                        }
                        consecutiveErrors = 0
                        completed += pairs.size
                        updateBatch(generation) {
                            it.copy(completedAyat = completed, currentSurah = surah, errorMessage = null)
                        }
                        refreshStorageStats()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        consecutiveErrors++
                        Log.w(TAG, "Error downloading MP3Quran ${reciter.id} surah $surah (${consecutiveErrors}x)", e)
                        if (consecutiveErrors >= 5) {
                            updateBatch(generation) {
                                it.copy(isPaused = true, errorMessage = e.localizedMessage ?: "Network interrupted")
                            }
                            synchronized(batchLock) {
                                if (generation == batchGeneration) pausedFlag = true
                            }
                            while (pausedFlag && isActive) delay(300L)
                            consecutiveErrors = 0
                        } else {
                            delay(600L)
                        }
                    }
                }
                return@launch
            }
            for ((surah, ayah) in ayatPairs) {
                if (!isActive) break

                // Pause loop
                while (pausedFlag && isActive) {
                    delay(250L)
                }
                if (!isActive) break

                // Skip network if already cached locally
                val target = EveryAyahAudioPlayer.cacheFileFor(context, reciter, surah, ayah)
                if (target.exists() && target.length() > 1024L) {
                    completed++
                    if (completed % 5 == 0 || completed == ayatPairs.size) {
                        updateBatch(generation) {
                            it.copy(completedAyat = completed, currentSurah = surah, isWaitingForWifi = false)
                        }
                    }
                    continue
                }

                // Enforce Wi-Fi-only preference cleanly
                while (wifiOnlyFlag && !isOnUnmeteredWifi() && isActive) {
                    updateBatch(generation) { it.copy(isWaitingForWifi = true) }
                    delay(1_500L)
                    while (pausedFlag && isActive) {
                        delay(250L)
                    }
                }
                if (!isActive) break
                if (_state.value.isWaitingForWifi) {
                    updateBatch(generation) { it.copy(isWaitingForWifi = false) }
                }

                try {
                    downloadAudioFile(
                        okHttpClient,
                        EveryAyahAudioPlayer.buildEveryAyahUrl(reciter, surah, ayah),
                        target
                    )
                    consecutiveErrors = 0
                    completed++
                    updateBatch(generation) {
                        it.copy(
                            completedAyat = completed,
                            currentSurah = surah,
                            errorMessage = null
                        )
                    }
                    if (completed % 10 == 0) {
                        refreshStorageStats()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    consecutiveErrors++
                    Log.w(TAG, "Error downloading ${reciter.id} $surah:$ayah (${consecutiveErrors}x)", e)
                    if (consecutiveErrors >= 5) {
                        updateBatch(generation) {
                            it.copy(
                                isPaused = true,
                                errorMessage = e.localizedMessage ?: "Network interrupted"
                            )
                        }
                        synchronized(batchLock) {
                            if (generation == batchGeneration) pausedFlag = true
                        }
                        // Wait for user to resume or cancel
                        while (pausedFlag && isActive) {
                            delay(300L)
                        }
                        consecutiveErrors = 0
                    } else {
                        delay(600L)
                    }
                }
            }
        } finally {
            val finishedCleanly = completed >= ayatPairs.size
            updateBatch(generation) {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    isWaitingForWifi = false,
                    completedAyat = completed,
                    currentSurah = if (finishedCleanly) null else it.currentSurah
                )
            }
            refreshStorageStats()
        }
    }

    private fun isOnUnmeteredWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private fun startDownloadService() {
        runCatching {
            val intent = Intent(context, AudioDownloadService::class.java).apply {
                action = AudioDownloadService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }.onFailure { e ->
            Log.w(TAG, "Unable to start AudioDownloadService foreground: ${e.message}")
        }
    }

    companion object {
        fun formatByteSize(bytes: Long): String {
            val safe = bytes.coerceAtLeast(0L)
            val kb = 1024.0
            val mb = kb * 1024.0
            val gb = mb * 1024.0
            return when {
                safe >= gb -> String.format(Locale.US, "%.2f GB", safe / gb)
                safe >= mb -> String.format(Locale.US, "%.1f MB", safe / mb)
                safe >= kb -> String.format(Locale.US, "%.0f KB", safe / kb)
                else -> "0 MB"
            }
        }
    }
}
