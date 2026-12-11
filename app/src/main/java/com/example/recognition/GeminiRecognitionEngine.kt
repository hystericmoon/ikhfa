package com.example.recognition

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

private const val TAG = "GeminiRecogEngine"
private const val SAMPLE_RATE_HZ = 16_000
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Gemini-backed [RecognitionEngine] implementation using Firebase AI Logic.
 * Captures 16 kHz mono PCM microphone audio, segments live speech utterances,
 * and streams verbatim Arabic Quran transcription via Gemini.
 *
 * Gemini is strictly isolated to this class so an on-device engine can be
 * plugged in later as a second [RecognitionEngine] implementation.
 */
class GeminiRecognitionEngine(
    private val context: Context
) : StatusAwareRecognitionEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _words = MutableSharedFlow<RecognizedWord>(extraBufferCapacity = 128)
    override val words: Flow<RecognizedWord> = _words.asSharedFlow()

    private val _status = MutableStateFlow<RecognitionStatus>(RecognitionStatus.Idle)
    override val status: StateFlow<RecognitionStatus> = _status.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    override val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private var captureJob: Job? = null
    private var transcribeJob: Job? = null
    private var chunkChannel: Channel<ByteArray>? = null

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.0f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a verbatim Arabic Quran speech transcriber. " +
                        "Transcribe ONLY the Arabic words actually spoken in the audio. " +
                        "Output plain Arabic script words separated by single spaces, with NO English, " +
                        "NO punctuation, NO explanations, and NO commentary. " +
                        "If the audio contains only silence or noise with no Arabic speech, output an empty string."
                )
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    @SuppressLint("MissingPermission")
    override fun start() {
        stop()

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_MIC_PERMISSION)
            return
        }

        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) {
            _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_MICROPHONE)
            return
        }

        if (!isNetworkAvailable()) {
            _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_NETWORK)
            return
        }

        val minBufBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes <= 0) {
            _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_MICROPHONE)
            return
        }

        val bufferSize = maxOf(minBufBytes * 2, SAMPLE_RATE_HZ * 2) // >= 1s buffer
        val audioRecord = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AudioRecord", e)
            _status.value = RecognitionStatus.Error(
                RecognitionErrorType.NO_MICROPHONE,
                e.localizedMessage
            )
            return
        }

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_MICROPHONE)
            return
        }

        val channel = Channel<ByteArray>(capacity = 4)
        chunkChannel = channel
        _status.value = RecognitionStatus.Listening

        transcribeJob = scope.launch {
            for (pcmChunk in channel) {
                if (!isActive) break
                transcribePcmChunk(pcmChunk)
            }
        }

        captureJob = scope.launch {
            val readShorts = ShortArray(1600) // 100ms at 16kHz
            val pcmFrameBytes = ByteArray(readShorts.size * 2)
            val utteranceBuffer = ByteArrayOutputStream()
            var hasVoice = false
            var silenceFrames = 0
            var totalFrames = 0

            try {
                audioRecord.startRecording()
                while (isActive) {
                    val read = audioRecord.read(readShorts, 0, readShorts.size)
                    if (read <= 0) continue

                    val rms = computeRms(readShorts, read)
                    _audioLevel.value = (rms / 6000f).coerceIn(0f, 1f)

                    val isSpeechFrame = rms >= SPEECH_RMS_THRESHOLD
                    if (isSpeechFrame) {
                        hasVoice = true
                        silenceFrames = 0
                    } else if (hasVoice) {
                        silenceFrames++
                    }

                    if (hasVoice) {
                        writeShortsLittleEndian(utteranceBuffer, readShorts, read, pcmFrameBytes)
                        totalFrames++
                    }

                    // Flush utterance on 600ms pause or max 2.8s chunk while reciting continuously
                    val shouldFlush = hasVoice && (
                        (silenceFrames >= 6 && totalFrames >= 5) ||
                            totalFrames >= 28
                        )
                    if (shouldFlush) {
                        val bytes = utteranceBuffer.toByteArray()
                        utteranceBuffer.reset()
                        hasVoice = false
                        silenceFrames = 0
                        totalFrames = 0
                        if (bytes.size >= MIN_PCM_CHUNK_BYTES) {
                            channel.trySend(bytes)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio capture error", e)
                _status.value = RecognitionStatus.Error(
                    RecognitionErrorType.NO_MICROPHONE,
                    e.localizedMessage
                )
            } finally {
                // Flush trailing spoken audio if user tapped Stop right after speaking
                if (hasVoice && utteranceBuffer.size() >= MIN_PCM_CHUNK_BYTES) {
                    channel.trySend(utteranceBuffer.toByteArray())
                }
                _audioLevel.value = 0f
                try {
                    if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        audioRecord.stop()
                    }
                } catch (_: Exception) {
                }
                audioRecord.release()
                channel.close()
            }
        }
    }

    override fun stop() {
        captureJob?.cancel()
        captureJob = null
        transcribeJob?.cancel()
        transcribeJob = null
        chunkChannel?.close()
        chunkChannel = null
        _audioLevel.value = 0f
        if (_status.value !is RecognitionStatus.Error) {
            _status.value = RecognitionStatus.Idle
        }
    }

    fun clearError() {
        if (_status.value is RecognitionStatus.Error) {
            _status.value = RecognitionStatus.Idle
        }
    }

    private suspend fun transcribePcmChunk(pcmBytes: ByteArray) {
        if (!isNetworkAvailable()) {
            _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_NETWORK)
            return
        }

        val wavBytes = wrapPcmAsWav(pcmBytes, SAMPLE_RATE_HZ, channels = 1, bitsPerSample = 16)
        _status.value = RecognitionStatus.Transcribing

        try {
            val prompt = content {
                inlineData(wavBytes, "audio/wav")
                text("Transcribe the spoken Arabic Quran recitation verbatim.")
            }

            val transcript = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text
                    if (!text.isNullOrEmpty()) {
                        sb.append(text)
                    }
                }
                sb.toString()
            }

            val now = System.currentTimeMillis()
            val cleanTokens = transcript
                .trim()
                .split(Regex("\\s+"))
                .filter { tok -> tok.any { it.code in 0x0600..0x06FF } }

            for (token in cleanTokens) {
                _words.tryEmit(RecognizedWord(text = token, timestampMs = now, isFinal = true))
            }

            if (captureJob?.isActive == true) {
                _status.value = RecognitionStatus.Listening
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini audio transcription timed out", e)
            _status.value = RecognitionStatus.Error(RecognitionErrorType.TIMEOUT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini audio transcription failed", e)
            _status.value = RecognitionStatus.Error(
                RecognitionErrorType.TRANSCRIPTION_FAILED,
                e.localizedMessage
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun computeRms(samples: ShortArray, count: Int): Float {
        if (count <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until count) {
            val s = samples[i].toDouble()
            sumSq += s * s
        }
        return sqrt(sumSq / count).toFloat()
    }

    private fun writeShortsLittleEndian(
        out: ByteArrayOutputStream,
        data: ShortArray,
        count: Int,
        scratch: ByteArray
    ) {
        val buf = if (scratch.size >= count * 2) scratch else ByteArray(count * 2)
        for (i in 0 until count) {
            val v = data[i].toInt()
            buf[i * 2] = (v and 0xFF).toByte()
            buf[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
        }
        out.write(buf, 0, count * 2)
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val totalDataLen = pcmData.size + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // AudioFormat = PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()

        return ByteArray(header.size + pcmData.size).apply {
            System.arraycopy(header, 0, this, 0, header.size)
            System.arraycopy(pcmData, 0, this, header.size, pcmData.size)
        }
    }

    private companion object {
        const val SPEECH_RMS_THRESHOLD = 450f
        const val MIN_PCM_CHUNK_BYTES = 16_000 // >= 0.5 second of 16kHz mono 16-bit PCM
    }
}
