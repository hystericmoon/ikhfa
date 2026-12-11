package com.example.recognition

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Second [RecognitionEngine] implementation using Android's on-device [SpeechRecognizer]
 * configured for Arabic ("ar-SA") with offline preference for private / flight-mode recitation.
 * Completely independent of GeminiRecognitionEngine.
 */
class OnDeviceRecognitionEngine(
    private val context: Context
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
    private var emittedPartialCount: Int = 0

    override fun start() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_MIC_PERMISSION)
            return
        }

        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _status.value = RecognitionStatus.Error(
                    RecognitionErrorType.TRANSCRIPTION_FAILED,
                    "On-device speech recognition is unavailable on this device."
                )
                return@post
            }

            isActive = true
            emittedPartialCount = 0
            startListeningSession()
        }
    }

    override fun stop() {
        isActive = false
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post {
            runCatching {
                recognizer?.stopListening()
                recognizer?.cancel()
                recognizer?.destroy()
            }
            recognizer = null
            _audioLevel.value = 0f
            _status.value = RecognitionStatus.Idle
        }
    }

    private fun startListeningSession() {
        if (!isActive) return

        runCatching {
            recognizer?.destroy()
        }

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr
        emittedPartialCount = 0

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (isActive) {
                    _status.value = RecognitionStatus.Listening
                }
            }

            override fun onBeginningOfSpeech() {
                if (isActive) {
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
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        // Normal pause while memorizing — gently resume listening
                        mainHandler.postDelayed({ startListeningSession() }, 250L)
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        isActive = false
                        _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_MIC_PERMISSION)
                    }
                    SpeechRecognizer.ERROR_AUDIO -> {
                        isActive = false
                        _status.value = RecognitionStatus.Error(RecognitionErrorType.NO_MICROPHONE)
                    }
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        _status.value = RecognitionStatus.Error(
                            RecognitionErrorType.NO_NETWORK,
                            "Offline Arabic pack not installed; network needed."
                        )
                        isActive = false
                    }
                    else -> {
                        mainHandler.postDelayed({ startListeningSession() }, 400L)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (!isActive) return
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull().orEmpty()
                emitNewTokens(best, isFinal = true)
                emittedPartialCount = 0
                mainHandler.postDelayed({ startListeningSession() }, 180L)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!isActive) return
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull().orEmpty()
                emitNewTokens(best, isFinal = false)
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        _status.value = RecognitionStatus.Listening
        runCatching {
            sr.startListening(intent)
        }.onFailure {
            isActive = false
            _status.value = RecognitionStatus.Error(
                RecognitionErrorType.TRANSCRIPTION_FAILED,
                it.localizedMessage
            )
        }
    }

    private fun emitNewTokens(text: String, isFinal: Boolean) {
        val tokens = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return

        val startIdx = if (isFinal) {
            // Emit any remaining words not yet emitted during partials
            emittedPartialCount.coerceAtMost(tokens.size)
        } else {
            // Emit only newly stabilized tokens (leave the last in-flight token unless final)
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
}
