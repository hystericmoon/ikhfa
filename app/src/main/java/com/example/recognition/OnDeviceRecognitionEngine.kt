package com.example.recognition

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "OnDeviceRecogEngine"

private val WHITESPACE_REGEX = Regex("\\s+")

/**
 * Second [RecognitionEngine] implementation using Android's [SpeechRecognizer]
 * configured for Arabic ("ar-SA").
 *
 * Includes resilient offline-to-online fallback and strict failure/silence circuit breakers
 * so missing offline language packs or recognizer errors never cause an infinite start/ping loop.
 */
class OnDeviceRecognitionEngine(
    private val context: Context,
    private val preferOffline: Boolean = false
) : StatusAwareRecognitionEngine {

    private val mainHandler = Handler(Looper.getMainLooper())

    private val _words = MutableSharedFlow<RecognizedWord>(extraBufferCapacity = 128)
    override val words: Flow<RecognizedWord> = _words.asSharedFlow()

    private val _status = MutableStateFlow<RecognitionStatus>(RecognitionStatus.Idle)
    override val status: StateFlow<RecognitionStatus> = _status.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    override val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var isActive: Boolean = false
    private var currentUseOffline: Boolean = preferOffline
    private var emittedPartialCount: Int = 0
    private var sessionStartElapsedMs: Long = 0L
    private var sawSpeechInSession: Boolean = false
    private var consecutiveHardErrors: Int = 0
    private var consecutiveRapidFailures: Int = 0
    private var consecutiveSilentTimeouts: Int = 0

    override fun start() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_MIC_PERMISSION)
            return
        }

        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _status.value = RecognitionStatus.Error(
                    RecognitionErrorType.TRANSCRIPTION_FAILED,
                    "Speech recognition service is unavailable on this device."
                )
                return@post
            }

            isActive = true
            currentUseOffline = preferOffline
            emittedPartialCount = 0
            consecutiveHardErrors = 0
            consecutiveRapidFailures = 0
            consecutiveSilentTimeouts = 0
            startListeningSession(recreateRecognizer = true)
        }
    }

    override fun stop() {
        isActive = false
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post {
            destroyRecognizerLocked()
            _audioLevel.value = 0f
            _status.value = RecognitionStatus.Idle
        }
    }

    private fun destroyRecognizerLocked() {
        runCatching {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
    }

    private fun ensureRecognizerLocked(recreate: Boolean): SpeechRecognizer {
        if (recreate || recognizer == null) {
            destroyRecognizerLocked()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            sr.setRecognitionListener(recognitionListener)
            recognizer = sr
        }
        return recognizer!!
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (isActive) {
                _status.value = RecognitionStatus.Listening
            }
        }

        override fun onBeginningOfSpeech() {
            if (isActive) {
                sawSpeechInSession = true
                consecutiveHardErrors = 0
                consecutiveRapidFailures = 0
                consecutiveSilentTimeouts = 0
                _status.value = RecognitionStatus.Listening
            }
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (isActive) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                _audioLevel.value = normalized
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            if (isActive) {
                _status.value = RecognitionStatus.Transcribing
            }
        }

        override fun onError(error: Int) {
            if (!isActive) return
            val elapsedMs = (SystemClock.elapsedRealtime() - sessionStartElapsedMs).coerceAtLeast(0L)
            Log.w(
                TAG,
                "SpeechRecognizer onError=$error elapsedMs=$elapsedMs offline=$currentUseOffline sawSpeech=$sawSpeechInSession"
            )

            val decision = decideErrorAction(
                errorCode = error,
                elapsedMs = elapsedMs,
                sawSpeech = sawSpeechInSession,
                usingOffline = currentUseOffline,
                consecutiveHardErrors = consecutiveHardErrors,
                consecutiveRapidFailures = consecutiveRapidFailures,
                consecutiveSilentTimeouts = consecutiveSilentTimeouts
            )

            when (decision) {
                is ErrorAction.FallbackToOnlineAndRetry -> {
                    currentUseOffline = false
                    consecutiveHardErrors = 0
                    consecutiveRapidFailures = 0
                    consecutiveSilentTimeouts = 0
                    scheduleRestart(delayMs = decision.delayMs, recreate = true)
                }

                is ErrorAction.Retry -> {
                    consecutiveHardErrors = decision.nextHardErrors
                    consecutiveRapidFailures = decision.nextRapidFailures
                    consecutiveSilentTimeouts = decision.nextSilentTimeouts
                    scheduleRestart(delayMs = decision.delayMs, recreate = decision.recreateRecognizer)
                }

                is ErrorAction.StopIdle -> {
                    isActive = false
                    mainHandler.removeCallbacksAndMessages(null)
                    destroyRecognizerLocked()
                    _audioLevel.value = 0f
                    _status.value = RecognitionStatus.Idle
                }

                is ErrorAction.Fail -> {
                    isActive = false
                    mainHandler.removeCallbacksAndMessages(null)
                    destroyRecognizerLocked()
                    _audioLevel.value = 0f
                    _status.value = RecognitionStatus.Error(decision.errorType, decision.detail)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            if (!isActive) return
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull().orEmpty()
            if (best.isNotBlank()) {
                consecutiveHardErrors = 0
                consecutiveRapidFailures = 0
                consecutiveSilentTimeouts = 0
            }
            emitNewTokens(best, isFinal = true)
            emittedPartialCount = 0
            scheduleRestart(delayMs = 250L, recreate = false)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!isActive) return
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull().orEmpty()
            if (best.isNotBlank()) {
                sawSpeechInSession = true
                consecutiveHardErrors = 0
                consecutiveRapidFailures = 0
                consecutiveSilentTimeouts = 0
            }
            emitNewTokens(best, isFinal = false)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun scheduleRestart(delayMs: Long, recreate: Boolean) {
        if (!isActive) return
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            if (isActive) {
                startListeningSession(recreateRecognizer = recreate)
            }
        }, delayMs)
    }

    private fun startListeningSession(recreateRecognizer: Boolean) {
        if (!isActive) return

        val sr = ensureRecognizerLocked(recreate = recreateRecognizer)
        emittedPartialCount = 0
        sawSpeechInSession = false
        sessionStartElapsedMs = SystemClock.elapsedRealtime()

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 10_000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4_000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3_000L)
            if (currentUseOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }

        _status.value = RecognitionStatus.Listening
        runCatching {
            sr.startListening(intent)
        }.onFailure { err ->
            isActive = false
            destroyRecognizerLocked()
            _audioLevel.value = 0f
            _status.value = RecognitionStatus.Error(
                RecognitionErrorType.TRANSCRIPTION_FAILED,
                err.localizedMessage
            )
        }
    }

    private fun emitNewTokens(text: String, isFinal: Boolean) {
        val tokens = text.trim().split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return

        val startIdx = if (isFinal) {
            emittedPartialCount.coerceAtMost(tokens.size)
        } else {
            val stableCount = (tokens.size - 1).coerceAtLeast(0)
            if (stableCount <= emittedPartialCount) return
            val from = emittedPartialCount
            emittedPartialCount = stableCount
            val now = System.currentTimeMillis()
            for (i in from until stableCount) {
                _words.tryEmit(RecognizedWord(text = tokens[i], timestampMs = now, isFinal = false))
            }
            return
        }

        val now = System.currentTimeMillis()
        for (i in startIdx until tokens.size) {
            _words.tryEmit(RecognizedWord(text = tokens[i], timestampMs = now, isFinal = true))
        }
    }

    internal sealed interface ErrorAction {
        data class FallbackToOnlineAndRetry(val delayMs: Long) : ErrorAction
        data class Retry(
            val delayMs: Long,
            val recreateRecognizer: Boolean,
            val nextHardErrors: Int,
            val nextRapidFailures: Int,
            val nextSilentTimeouts: Int
        ) : ErrorAction
        data object StopIdle : ErrorAction
        data class Fail(val errorType: RecognitionErrorType, val detail: String? = null) : ErrorAction
    }

    internal companion object {
        const val RAPID_FAILURE_MS = 700L
        const val MAX_CONSECUTIVE_HARD_ERRORS = 1
        const val MAX_CONSECUTIVE_RAPID_FAILURES = 1
        const val MAX_CONSECUTIVE_SILENT_TIMEOUTS = 6

        // Raw Android SpeechRecognizer error codes kept as constants for pure-JVM unit testing
        const val CODE_NETWORK_TIMEOUT = 1
        const val CODE_NETWORK = 2
        const val CODE_AUDIO = 3
        const val CODE_SERVER = 4
        const val CODE_CLIENT = 5
        const val CODE_SPEECH_TIMEOUT = 6
        const val CODE_NO_MATCH = 7
        const val CODE_RECOGNIZER_BUSY = 8
        const val CODE_INSUFFICIENT_PERMISSIONS = 9
        const val CODE_TOO_MANY_REQUESTS = 10
        const val CODE_SERVER_DISCONNECTED = 11
        const val CODE_LANGUAGE_NOT_SUPPORTED = 12
        const val CODE_LANGUAGE_UNAVAILABLE = 13

        internal fun decideErrorAction(
            errorCode: Int,
            elapsedMs: Long,
            sawSpeech: Boolean,
            usingOffline: Boolean,
            consecutiveHardErrors: Int,
            consecutiveRapidFailures: Int,
            consecutiveSilentTimeouts: Int
        ): ErrorAction {
            return when (errorCode) {
                CODE_INSUFFICIENT_PERMISSIONS ->
                    ErrorAction.Fail(RecognitionErrorType.NO_MIC_PERMISSION)

                CODE_AUDIO ->
                    ErrorAction.Fail(RecognitionErrorType.NO_MICROPHONE)

                CODE_LANGUAGE_NOT_SUPPORTED,
                CODE_LANGUAGE_UNAVAILABLE -> {
                    if (usingOffline) {
                        ErrorAction.FallbackToOnlineAndRetry(delayMs = 450L)
                    } else {
                        ErrorAction.Fail(
                            RecognitionErrorType.TRANSCRIPTION_FAILED,
                            "Arabic (ar-SA) voice recognition is not available on this device. Install Google Speech Services or switch to Gemini Cloud in Settings."
                        )
                    }
                }

                CODE_NETWORK,
                CODE_NETWORK_TIMEOUT ->
                    ErrorAction.Fail(
                        RecognitionErrorType.NO_NETWORK,
                        if (usingOffline) {
                            "Offline Arabic speech pack is not installed; an internet connection is required."
                        } else {
                            "No internet connection for speech recognition."
                        }
                    )

                CODE_NO_MATCH,
                CODE_SPEECH_TIMEOUT -> {
                    val isRapidImmediateFailure = !sawSpeech && elapsedMs < RAPID_FAILURE_MS
                    if (isRapidImmediateFailure) {
                        when {
                            usingOffline -> ErrorAction.FallbackToOnlineAndRetry(delayMs = 500L)
                            consecutiveRapidFailures < MAX_CONSECUTIVE_RAPID_FAILURES -> ErrorAction.Retry(
                                delayMs = 900L,
                                recreateRecognizer = true,
                                nextHardErrors = consecutiveHardErrors,
                                nextRapidFailures = consecutiveRapidFailures + 1,
                                nextSilentTimeouts = consecutiveSilentTimeouts
                            )
                            else -> ErrorAction.Fail(
                                RecognitionErrorType.TRANSCRIPTION_FAILED,
                                "Device speech recognition stopped immediately. Check Arabic voice input settings or switch to Gemini Cloud in Settings."
                            )
                        }
                    } else if (consecutiveSilentTimeouts >= MAX_CONSECUTIVE_SILENT_TIMEOUTS) {
                        ErrorAction.StopIdle
                    } else {
                        ErrorAction.Retry(
                            delayMs = 350L,
                            recreateRecognizer = false,
                            nextHardErrors = 0,
                            nextRapidFailures = 0,
                            nextSilentTimeouts = consecutiveSilentTimeouts + 1
                        )
                    }
                }

                else -> {
                    // Hard errors: CLIENT, SERVER, RECOGNIZER_BUSY, TOO_MANY_REQUESTS, SERVER_DISCONNECTED, etc.
                    when {
                        usingOffline && elapsedMs < 1_000L ->
                            ErrorAction.FallbackToOnlineAndRetry(delayMs = 600L)
                        consecutiveHardErrors < MAX_CONSECUTIVE_HARD_ERRORS ->
                            ErrorAction.Retry(
                                delayMs = 900L,
                                recreateRecognizer = true,
                                nextHardErrors = consecutiveHardErrors + 1,
                                nextRapidFailures = consecutiveRapidFailures,
                                nextSilentTimeouts = consecutiveSilentTimeouts
                            )
                        else ->
                            ErrorAction.Fail(
                                RecognitionErrorType.TRANSCRIPTION_FAILED,
                                "Device speech service failed (code $errorCode). Please try again or switch to Gemini Cloud in Settings."
                            )
                    }
                }
            }
        }
    }
}
