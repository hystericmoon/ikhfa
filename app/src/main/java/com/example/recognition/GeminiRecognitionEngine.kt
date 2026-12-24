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
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

private const val TAG = "GeminiRecogEngine"
private const val SAMPLE_RATE_HZ = 16_000
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val DRAIN_TIMEOUT_MS = 8_000L
private val WHITESPACE_REGEX = Regex("\\s+")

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
    private val context: Context,
    private val httpClient: OkHttpClient? = null
) : FallbackAwareRecognitionEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _words = MutableSharedFlow<RecognizedWord>(extraBufferCapacity = 128)
    override val words: Flow<RecognizedWord> = _words.asSharedFlow()

    private val _status = MutableStateFlow<RecognitionStatus>(RecognitionStatus.Idle)
    override val status: StateFlow<RecognitionStatus> = _status.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    override val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _switchedToOnDeviceFallback = MutableStateFlow(false)
    override val switchedToOnDeviceFallback: StateFlow<Boolean> = _switchedToOnDeviceFallback.asStateFlow()

    @Volatile
    private var captureJob: Job? = null // null once stopped, including while draining
    private var transcribeJob: Job? = null
    private var drainingJob: Job? = null
    private var drainWatchdog: Job? = null
    private var chunkChannel: Channel<ByteArray>? = null
    private var fallbackOnDeviceEngine: OnDeviceRecognitionEngine? = null
    private var fallbackForwardJobs: List<Job> = emptyList()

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
                text(SYSTEM_PROMPT)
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
        cancel()
        _switchedToOnDeviceFallback.value = false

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
                if (!isActive || _status.value is RecognitionStatus.Error) break
                transcribePcmChunk(pcmChunk)
                if (_status.value is RecognitionStatus.Error) break
            }
        }

        captureJob = scope.launch {
            val readShorts = ShortArray(1600) // 100ms at 16kHz
            val pcmFrameBytes = ByteArray(readShorts.size * 2)
            val preRollBytes = ByteArray(pcmFrameBytes.size)
            var hasPreRoll = false
            val utteranceBuffer = ByteArrayOutputStream()
            var hasVoice = false
            var voicedFrames = 0
            var silenceFrames = 0
            var totalFrames = 0
            var peakRms = 0f

            try {
                audioRecord.startRecording()
                while (isActive) {
                    val read = audioRecord.read(readShorts, 0, readShorts.size)
                    if (read <= 0) continue

                    val rms = computeRms(readShorts, read)
                    _audioLevel.value = (rms / 6000f).coerceIn(0f, 1f)

                    val isSpeechFrame = rms >= SPEECH_RMS_THRESHOLD
                    val frameByteLen = read * 2
                    if (isSpeechFrame) {
                        if (!hasVoice && hasPreRoll) {
                            utteranceBuffer.write(preRollBytes, 0, preRollBytes.size)
                            totalFrames++
                        }
                        hasVoice = true
                        voicedFrames++
                        silenceFrames = 0
                        if (rms > peakRms) peakRms = rms
                    } else if (hasVoice) {
                        silenceFrames++
                    }

                    if (hasVoice) {
                        writeShortsLittleEndian(utteranceBuffer, readShorts, read, pcmFrameBytes)
                        totalFrames++
                    } else if (frameByteLen == preRollBytes.size) {
                        writeBytesOnly(readShorts, read, preRollBytes)
                        hasPreRoll = true
                    }

                    // Flush on a natural pause (~600ms) or gentle dip after 4.5s (hard cap 6.5s)
                    val shouldFlush = hasVoice && (
                        silenceFrames >= 6 ||
                            (totalFrames >= SOFT_MAX_FRAMES && !isSpeechFrame && silenceFrames >= 2) ||
                            totalFrames >= HARD_MAX_FRAMES
                        )
                    if (shouldFlush) {
                        val validSpeech = voicedFrames >= MIN_VOICED_FRAMES && peakRms >= MIN_PEAK_RMS
                        val bytes = if (validSpeech) utteranceBuffer.toByteArray() else ByteArray(0)
                        utteranceBuffer.reset()
                        hasVoice = false
                        hasPreRoll = false
                        voicedFrames = 0
                        silenceFrames = 0
                        totalFrames = 0
                        peakRms = 0f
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
                if (_status.value !is RecognitionStatus.Error &&
                    hasVoice &&
                    voicedFrames >= MIN_VOICED_FRAMES &&
                    peakRms >= MIN_PEAK_RMS &&
                    utteranceBuffer.size() >= MIN_PCM_CHUNK_BYTES
                ) {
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
        fallbackForwardJobs.forEach { it.cancel() }
        fallbackForwardJobs = emptyList()
        fallbackOnDeviceEngine?.stop()
        fallbackOnDeviceEngine = null
        val capture = captureJob
        val transcribe = transcribeJob
        val channel = chunkChannel
        captureJob = null
        transcribeJob = null
        chunkChannel = null
        if (capture != null && transcribe != null && _status.value !is RecognitionStatus.Error) {
            // Cancelling capture flushes the trailing chunk and closes the channel; the
            // transcriber then finishes what is queued, within a time limit.
            capture.invokeOnCompletion { channel?.close() }
            capture.cancel()
            drainingJob = transcribe
            drainWatchdog = scope.launch {
                if (withTimeoutOrNull(DRAIN_TIMEOUT_MS) { transcribe.join() } == null) {
                    transcribe.cancel()
                }
            }
        } else {
            capture?.cancel()
            transcribe?.cancel()
            channel?.close()
        }
        _audioLevel.value = 0f
        if (_status.value !is RecognitionStatus.Error) {
            _status.value = RecognitionStatus.Idle
        }
    }

    override fun cancel() {
        drainWatchdog?.cancel()
        drainWatchdog = null
        drainingJob?.cancel()
        drainingJob = null
        transcribeJob?.cancel()
        transcribeJob = null
        stop()
    }

    override suspend fun awaitDrain() {
        drainingJob?.join()
    }

    fun clearError() {
        if (_status.value is RecognitionStatus.Error) {
            _status.value = RecognitionStatus.Idle
        }
    }

    private fun failRecognition(errorType: RecognitionErrorType, detail: String? = null) {
        _status.value = RecognitionStatus.Error(errorType, detail)
        captureJob?.cancel()
        captureJob = null
        chunkChannel?.close()
        chunkChannel = null
        _audioLevel.value = 0f
    }

    private suspend fun switchToOnDeviceFallback() {
        // Never reopen the mic for a session the user already stopped.
        if (_switchedToOnDeviceFallback.value || captureJob == null) return
        _switchedToOnDeviceFallback.value = true

        // Stop and release AudioRecord cleanly before starting SpeechRecognizer
        val jobToRelease = captureJob
        captureJob = null
        chunkChannel?.close()
        chunkChannel = null
        jobToRelease?.cancel()
        runCatching { jobToRelease?.join() }
        _audioLevel.value = 0f

        val fallback = OnDeviceRecognitionEngine(context, preferOffline = false)
        fallbackOnDeviceEngine = fallback
        fallbackForwardJobs = listOf(
            scope.launch {
                fallback.words.collect { word -> _words.tryEmit(word) }
            },
            scope.launch {
                fallback.status.collect { st -> _status.value = st }
            },
            scope.launch {
                fallback.audioLevel.collect { lvl -> _audioLevel.value = lvl }
            }
        )
        _status.value = RecognitionStatus.Listening
        fallback.start()
    }

    private suspend fun transcribePcmChunk(pcmBytes: ByteArray) {
        if (!isNetworkAvailable()) {
            failRecognition(RecognitionErrorType.NO_NETWORK)
            return
        }

        val wavBytes = wrapPcmAsWav(pcmBytes, SAMPLE_RATE_HZ, channels = 1, bitsPerSample = 16)
        if (captureJob != null) _status.value = RecognitionStatus.Transcribing

        try {
            val transcript = if (GeminiBackend.isFirebaseInitialized(context)) {
                val prompt = content {
                    inlineData(wavBytes, "audio/wav")
                    text(USER_PROMPT)
                }
                try {
                    runWithFallback { model ->
                        val sb = StringBuilder()
                        model.generateContentStream(prompt).collect { chunk ->
                            val text = chunk.text
                            if (!text.isNullOrEmpty()) {
                                sb.append(text)
                            }
                        }
                        sb.toString()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (firebaseErr: Exception) {
                    if (GeminiBackend.configuredApiKey().isNotBlank()) {
                        Log.w(TAG, "Firebase AI Logic failed; falling back to configured Gemini REST backend", firebaseErr)
                        transcribeViaRest(wavBytes)
                    } else {
                        throw firebaseErr
                    }
                }
            } else {
                transcribeViaRest(wavBytes)
            }

            val now = System.currentTimeMillis()
            val cleanTokens = parseTranscriptTokens(transcript)

            for (token in cleanTokens) {
                _words.tryEmit(RecognizedWord(text = token, timestampMs = now, isFinal = true))
            }

            if (captureJob?.isActive == true && _status.value !is RecognitionStatus.Error) {
                _status.value = RecognitionStatus.Listening
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini audio transcription timed out", e)
            failRecognition(RecognitionErrorType.TIMEOUT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isQuotaOrRateLimitFailure(e)) {
                Log.w(TAG, "Gemini Cloud quota/rate limit reached; switching seamlessly to On-Device speech engine", e)
                switchToOnDeviceFallback()
                return
            }
            Log.e(TAG, "Gemini audio transcription failed", e)
            failRecognition(
                RecognitionErrorType.TRANSCRIPTION_FAILED,
                e.localizedMessage
            )
        }
    }

    private suspend fun transcribeViaRest(wavBytes: ByteArray): String =
        withTimeout(FALLBACK_TIMEOUT_MS) {
            if (httpClient != null) {
                GeminiBackend.generateAudioPromptWithRest(
                    httpClient = httpClient,
                    systemInstruction = SYSTEM_PROMPT,
                    wavBytes = wavBytes,
                    userPrompt = USER_PROMPT,
                    temperature = 0.0
                )
            } else {
                GeminiBackend.generateAudioPromptWithRest(
                    systemInstruction = SYSTEM_PROMPT,
                    wavBytes = wavBytes,
                    userPrompt = USER_PROMPT,
                    temperature = 0.0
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

    private fun writeBytesOnly(data: ShortArray, count: Int, outBuf: ByteArray) {
        for (i in 0 until count) {
            val v = data[i].toInt()
            outBuf[i * 2] = (v and 0xFF).toByte()
            outBuf[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
        }
    }

    private fun writeShortsLittleEndian(
        out: ByteArrayOutputStream,
        data: ShortArray,
        count: Int,
        scratch: ByteArray
    ) {
        val buf = if (scratch.size >= count * 2) scratch else ByteArray(count * 2)
        writeBytesOnly(data, count, buf)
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

    internal companion object {
        const val SPEECH_RMS_THRESHOLD = 550f
        const val MIN_PEAK_RMS = 750f
        const val MIN_VOICED_FRAMES = 3 // >= 300ms of actual speech energy (blocks breath/click triggers)
        const val SOFT_MAX_FRAMES = 45 // ~4.5s: flush on brief inter-word dip
        const val HARD_MAX_FRAMES = 65 // ~6.5s max continuous chunk
        const val MIN_PCM_CHUNK_BYTES = 16_000 // >= 0.5 second of 16kHz mono 16-bit PCM
        const val NO_SPEECH_SENTINEL = "NO_SPEECH"
        const val SYSTEM_PROMPT =
            "You are a verbatim Arabic Quran speech transcriber. " +
                "If the audio contains NO intelligible spoken Arabic words (only silence, breathing, " +
                "static, hiss, clicks, or background noise), output ONLY the exact token NO_SPEECH and nothing else. " +
                "Otherwise output ONLY the plain Arabic script words clearly and actually spoken, " +
                "separated by single spaces, with NO English, NO punctuation, NO explanations, and NO commentary. " +
                "Never guess or invent words."
        const val USER_PROMPT = "Transcribe the spoken Arabic Quran recitation verbatim."

        internal fun parseTranscriptTokens(transcript: String): List<String> {
            val trimmed = transcript.trim()
            if (trimmed.isEmpty() || trimmed.contains(NO_SPEECH_SENTINEL, ignoreCase = true)) {
                return emptyList()
            }
            return trimmed
                .split(WHITESPACE_REGEX)
                .filter { tok -> tok.any { it.code in 0x0600..0x06FF } }
        }

        private val QUOTA_HTTP_429_REGEX = Regex("\\b429\\b")
        private val QUOTA_ERROR_PHRASES = listOf(
            "resource_exhausted",
            "resource exhausted",
            "quota",
            "rate limit",
            "rate_limit",
            "too many requests"
        )

        internal fun isQuotaOrRateLimitFailure(error: Throwable): Boolean {
            var current: Throwable? = error
            var depth = 0
            while (current != null && depth < 4) {
                if (current is QuotaExceededException) return true
                val message = current.message.orEmpty().lowercase()
                if (QUOTA_HTTP_429_REGEX.containsMatchIn(message) ||
                    QUOTA_ERROR_PHRASES.any { phrase -> phrase in message }
                ) {
                    return true
                }
                current = current.cause
                depth++
            }
            return false
        }
    }
}
