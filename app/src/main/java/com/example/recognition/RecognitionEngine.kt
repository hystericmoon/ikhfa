package com.example.recognition

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * A single recognized Arabic word emitted by a [RecognitionEngine].
 */
data class RecognizedWord(
    val text: String,
    val timestampMs: Long = 0L,
    val isFinal: Boolean = true
)

sealed interface RecognitionStatus {
    data object Idle : RecognitionStatus
    data object Listening : RecognitionStatus
    data object Transcribing : RecognitionStatus
    data class Error(val errorType: RecognitionErrorType, val detail: String? = null) : RecognitionStatus
}

enum class RecognitionErrorType {
    NO_MIC_PERMISSION,
    NO_MICROPHONE,
    NO_NETWORK,
    TIMEOUT,
    TRANSCRIPTION_FAILED
}

/**
 * Engine-agnostic speech recognition contract for Arabic Quran recitation.
 * Concrete implementations (GeminiRecognitionEngine now, on-device engine later)
 * live exclusively inside the recognition package.
 */
interface RecognitionEngine {
    fun start()

    /** Stops listening. Words for audio already captured may still arrive, see [awaitDrain]. */
    fun stop()

    /** Stops immediately, discarding audio that has not been transcribed yet. */
    fun cancel() = stop()

    /** Suspends until no more words can arrive after [stop]. */
    suspend fun awaitDrain() {}
    val words: Flow<RecognizedWord>
}

/**
 * Optional observable lifecycle status for UI error/listening banners.
 */
interface StatusAwareRecognitionEngine : RecognitionEngine {
    val status: StateFlow<RecognitionStatus>
    val audioLevel: StateFlow<Float>
}

/**
 * Optional capability for cloud recognition engines that seamlessly switch
 * to on-device speech recognition mid-session if cloud quota/rate limits are hit.
 */
interface FallbackAwareRecognitionEngine : StatusAwareRecognitionEngine {
    val switchedToOnDeviceFallback: StateFlow<Boolean>
}
