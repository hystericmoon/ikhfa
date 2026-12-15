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
import okhttp3.Request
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

    private var activeJob: Job? = null

    init {
        AudioServiceBridge.downloadManager = this
        refreshStorageStats()
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        wifiOnlyFlag = wifiOnly
    }

    fun enqueueWholeQuran(reciter: ReciterOption, wifiOnly: Boolean) {
        wifiOnlyFlag = wifiOnly
        scope.launch {
            val allAyat = runCatching { quranRepository.getAllAyat() }.getOrDefault(emptyList())
            val pairs = allAyat.map { it.surah to it.ayah }
            startBatch(reciter = reciter, scopeLabel = "Whole Quran (114 Surahs)", ayatPairs = pairs)
        }
    }

    fun enqueueJuz(reciter: ReciterOption, juzNumber: Int, wifiOnly: Boolean) {
        wifiOnlyFlag = wifiOnly
        val safeJuz = juzNumber.coerceIn(1, 30)
        scope.launch {
            val juzAyat = runCatching {
                quranRepository.getAllAyat().filter { it.juz == safeJuz }
            }.getOrDefault(emptyList())
            val pairs = juzAyat.map { it.surah to it.ayah }
            startBatch(reciter = reciter, scopeLabel = "Juz $safeJuz", ayatPairs = pairs)
        }
    }

    fun enqueueSurah(reciter: ReciterOption, surahNumber: Int, ayahCount: Int, wifiOnly: Boolean) {
        wifiOnlyFlag = wifiOnly
        val safeSurah = surahNumber.coerceIn(1, 114)
        val pairs = (1..ayahCount.coerceAtLeast(1)).map { safeSurah to it }
        startBatch(reciter = reciter, scopeLabel = "Surah $safeSurah", ayatPairs = pairs)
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
    }

    fun cancel() {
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
        stopDownloadService()
        refreshStorageStats()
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
        ayatPairs: List<Pair<Int, Int>>
    ) {
        if (ayatPairs.isEmpty()) return
        activeJob?.cancel()
        pausedFlag = false

        _state.update {
            it.copy(
                isRunning = true,
                isPaused = false,
                isWaitingForWifi = false,
                reciter = reciter,
                scopeLabel = scopeLabel,
                completedAyat = 0,
                totalAyat = ayatPairs.size,
                currentSurah = ayatPairs.first().first,
                errorMessage = null
            )
        }
        startDownloadService()

        activeJob = scope.launch {
            var completed = 0
            var consecutiveErrors = 0
            try {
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
                            _state.update {
                                it.copy(completedAyat = completed, currentSurah = surah, isWaitingForWifi = false)
                            }
                        }
                        continue
                    }

                    // Enforce Wi-Fi-only preference cleanly
                    while (wifiOnlyFlag && !isOnUnmeteredWifi() && isActive) {
                        _state.update { it.copy(isWaitingForWifi = true) }
                        delay(1_500L)
                        while (pausedFlag && isActive) {
                            delay(250L)
                        }
                    }
                    if (!isActive) break
                    if (_state.value.isWaitingForWifi) {
                        _state.update { it.copy(isWaitingForWifi = false) }
                    }

                    try {
                        downloadFileAtomic(reciter, surah, ayah, target)
                        consecutiveErrors = 0
                        completed++
                        _state.update {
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
                            _state.update {
                                it.copy(
                                    isPaused = true,
                                    errorMessage = e.localizedMessage ?: "Network interrupted"
                                )
                            }
                            pausedFlag = true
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
                _state.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        isWaitingForWifi = false,
                        completedAyat = completed,
                        currentSurah = if (finishedCleanly) null else it.currentSurah
                    )
                }
                stopDownloadService()
                refreshStorageStats()
            }
        }
    }

    private fun downloadFileAtomic(
        reciter: ReciterOption,
        surah: Int,
        ayah: Int,
        target: File
    ) {
        val url = EveryAyahAudioPlayer.buildEveryAyahUrl(reciter, surah, ayah)
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "IkhfaApp/1.0")
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("Empty body")
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, "${target.name}.tmp")
            try {
                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (temp.length() <= 1024L) {
                    throw IllegalStateException("Truncated audio file")
                }
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            } catch (e: CancellationException) {
                runCatching { temp.delete() }
                throw e
            } catch (e: Exception) {
                runCatching { temp.delete() }
                throw e
            }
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

    private fun stopDownloadService() {
        runCatching {
            context.stopService(Intent(context, AudioDownloadService::class.java))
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
