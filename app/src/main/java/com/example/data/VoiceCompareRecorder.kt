package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

enum class VoicePlaybackTarget {
    NONE,
    MY_VOICE,
    QARI,
    AB_SEQUENCE_QARI,
    AB_SEQUENCE_USER
}

data class VoiceCompareState(
    val isRecording: Boolean = false,
    val hasRecording: Boolean = false,
    val amplitudeHistory: List<Float> = emptyList(),
    val recordingDurationMs: Long = 0L,
    val playbackTarget: VoicePlaybackTarget = VoicePlaybackTarget.NONE,
    val error: String? = null
)

/**
 * Self-Recording & Reciter A/B Comparison controller.
 * Captures real 16 kHz mono PCM microphone audio to a local WAV file and lets the user
 * toggle or play back-to-back against the EveryAyah Qari recitation.
 */
class VoiceCompareRecorder(
    private val context: Context,
    private val audioPlayer: EveryAyahAudioPlayer
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val dir: File
        get() = File(context.cacheDir, "voice_compare")

    private val _state = MutableStateFlow(VoiceCompareState())
    val state: StateFlow<VoiceCompareState> = _state.asStateFlow()

    private var recordJob: Job? = null
    private var abJob: Job? = null
    private var localPlayJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentSurah: Int = 1
    private var currentAyah: Int = 1

    fun bindAyah(surah: Int, ayah: Int) {
        stopAll()
        currentSurah = surah
        currentAyah = ayah
        _state.value = VoiceCompareState(hasRecording = false)
        scope.launch {
            val exists = withContext(Dispatchers.IO) {
                val file = recordingFile(surah, ayah)
                file.exists() && file.length() > 44L
            }
            if (currentSurah == surah && currentAyah == ayah) {
                _state.update { it.copy(hasRecording = exists) }
            }
        }
    }

    fun getCurrentRecordingFile(): File? {
        val file = recordingFile(currentSurah, currentAyah)
        return if (file.exists() && file.length() > 44L) file else null
    }

    @SuppressLint("MissingPermission")
    fun startRecording() {
        stopAll()
        val sampleRate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            _state.update { it.copy(error = "Microphone unavailable") }
            return
        }

        _state.update {
            it.copy(
                isRecording = true,
                amplitudeHistory = emptyList(),
                recordingDurationMs = 0L,
                error = null
            )
        }

        val targetFile = recordingFile(currentSurah, currentAyah)
        recordJob = scope.launch(Dispatchers.IO) {
            val pcmOut = ByteArrayOutputStream()
            val shortBuf = ShortArray(1600) // 100ms frames at 16 kHz
            val byteBuf = ByteArray(shortBuf.size * 2)
            val startMs = System.currentTimeMillis()
            try {
                recorder.startRecording()
                while (isActive) {
                    val read = recorder.read(shortBuf, 0, shortBuf.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val s = shortBuf[i]
                            val v = s.toInt()
                            byteBuf[i * 2] = (v and 0xFF).toByte()
                            byteBuf[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
                            sumSq += (s.toDouble() * s.toDouble())
                        }
                        pcmOut.write(byteBuf, 0, read * 2)
                        val rms = sqrt(sumSq / read.toDouble()) / 32768.0
                        val level = (rms * 4.5).coerceIn(0.05, 1.0).toFloat()
                        val elapsed = System.currentTimeMillis() - startMs
                        _state.update { prev ->
                            prev.copy(
                                amplitudeHistory = (prev.amplitudeHistory + level).takeLast(36),
                                recordingDurationMs = elapsed
                            )
                        }
                        if (elapsed >= 60_000L) break // 60s safety cap per single ayah
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                val pcmBytes = pcmOut.toByteArray()
                if (pcmBytes.isNotEmpty()) {
                    writeWavFile(targetFile, pcmBytes, sampleRate)
                }
                _state.update {
                    it.copy(
                        isRecording = false,
                        hasRecording = targetFile.exists() && targetFile.length() > 44L
                    )
                }
            }
        }
    }

    fun stopRecording() {
        recordJob?.cancel()
        recordJob = null
    }

    fun playMyVoice() {
        val file = recordingFile(currentSurah, currentAyah)
        if (!file.exists()) return
        stopPlaybackOnly()
        playLocalWav(file, VoicePlaybackTarget.MY_VOICE) {
            _state.update { it.copy(playbackTarget = VoicePlaybackTarget.NONE) }
        }
    }

    fun playQari() {
        stopPlaybackOnly()
        _state.update { it.copy(playbackTarget = VoicePlaybackTarget.QARI) }
        audioPlayer.playSingleAyahOnce(currentSurah, currentAyah, maxDurationMs = 45_000L)
        abJob = scope.launch {
            delay(500L)
            while (isActive && (audioPlayer.state.value.isPlaying || audioPlayer.state.value.isLoading)) {
                delay(250L)
            }
            _state.update {
                if (it.playbackTarget == VoicePlaybackTarget.QARI) {
                    it.copy(playbackTarget = VoicePlaybackTarget.NONE)
                } else it
            }
        }
    }

    fun playABBackToBack() {
        val file = recordingFile(currentSurah, currentAyah)
        if (!file.exists()) {
            playQari()
            return
        }
        stopPlaybackOnly()
        _state.update { it.copy(playbackTarget = VoicePlaybackTarget.AB_SEQUENCE_QARI) }
        audioPlayer.playSingleAyahOnce(currentSurah, currentAyah, maxDurationMs = 45_000L)
        abJob = scope.launch {
            // Wait for Qari ayah to start and finish
            delay(600L)
            while (isActive && (audioPlayer.state.value.isPlaying || audioPlayer.state.value.isLoading)) {
                delay(250L)
            }
            if (!isActive) return@launch
            delay(450L)
            playLocalWav(file, VoicePlaybackTarget.AB_SEQUENCE_USER) {
                _state.update { it.copy(playbackTarget = VoicePlaybackTarget.NONE) }
            }
        }
    }

    fun stopAll() {
        stopRecording()
        stopPlaybackOnly()
    }

    fun release() {
        stopAll()
        scope.cancel()
    }

    private fun stopPlaybackOnly() {
        abJob?.cancel()
        abJob = null
        localPlayJob?.cancel()
        localPlayJob = null
        audioPlayer.stop()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _state.update { it.copy(playbackTarget = VoicePlaybackTarget.NONE) }
    }

    private fun playLocalWav(file: File, target: VoicePlaybackTarget, onDone: () -> Unit) {
        _state.update { it.copy(playbackTarget = target, error = null) }
        localPlayJob?.cancel()
        localPlayJob = scope.launch {
            try {
                val mp = withContext(Dispatchers.IO) {
                    MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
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
                mp.setOnCompletionListener {
                    runCatching { it.release() }
                    mediaPlayer = null
                    onDone()
                }
                mp.setOnErrorListener { player, _, _ ->
                    runCatching { player.release() }
                    mediaPlayer = null
                    onDone()
                    true
                }
                mediaPlayer = mp
                mp.start()
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                _state.update { it.copy(playbackTarget = VoicePlaybackTarget.NONE, error = err.message) }
            }
        }
    }

    private fun recordingFile(surah: Int, ayah: Int): File =
        File(dir, "rec_${surah}_$ayah.wav")

    private fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int) {
        file.parentFile?.let { if (!it.exists()) it.mkdirs() }
        val totalDataLen = pcmData.size + 36
        val byteRate = sampleRate * 2 // 16-bit mono
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcmData)
        }
    }
}
