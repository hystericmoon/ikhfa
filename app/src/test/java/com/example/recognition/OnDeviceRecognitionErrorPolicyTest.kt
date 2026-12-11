package com.example.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnDeviceRecognitionErrorPolicyTest {

    @Test
    fun missingOfflineLanguagePack_fallsBackToOnlineOnceInsteadOfLooping() {
        val first = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_LANGUAGE_UNAVAILABLE,
            elapsedMs = 150L,
            sawSpeech = false,
            usingOffline = true,
            consecutiveHardErrors = 0,
            consecutiveRapidFailures = 0,
            consecutiveSilentTimeouts = 0
        )
        assertTrue(first is OnDeviceRecognitionEngine.ErrorAction.FallbackToOnlineAndRetry)

        val second = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_LANGUAGE_UNAVAILABLE,
            elapsedMs = 150L,
            sawSpeech = false,
            usingOffline = false,
            consecutiveHardErrors = 0,
            consecutiveRapidFailures = 0,
            consecutiveSilentTimeouts = 0
        )
        assertTrue(second is OnDeviceRecognitionEngine.ErrorAction.Fail)
        assertEquals(
            RecognitionErrorType.TRANSCRIPTION_FAILED,
            (second as OnDeviceRecognitionEngine.ErrorAction.Fail).errorType
        )
    }

    @Test
    fun rapidNoMatchLoop_breaksCircuitInsteadOfPingingForever() {
        val offlineRapid = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_NO_MATCH,
            elapsedMs = 180L,
            sawSpeech = false,
            usingOffline = true,
            consecutiveHardErrors = 0,
            consecutiveRapidFailures = 0,
            consecutiveSilentTimeouts = 0
        )
        assertTrue(offlineRapid is OnDeviceRecognitionEngine.ErrorAction.FallbackToOnlineAndRetry)

        val firstOnlineRapid = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_NO_MATCH,
            elapsedMs = 200L,
            sawSpeech = false,
            usingOffline = false,
            consecutiveHardErrors = 0,
            consecutiveRapidFailures = 0,
            consecutiveSilentTimeouts = 0
        )
        assertTrue(firstOnlineRapid is OnDeviceRecognitionEngine.ErrorAction.Retry)

        val secondOnlineRapid = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_NO_MATCH,
            elapsedMs = 200L,
            sawSpeech = false,
            usingOffline = false,
            consecutiveHardErrors = 0,
            consecutiveRapidFailures = 1,
            consecutiveSilentTimeouts = 0
        )
        assertTrue(secondOnlineRapid is OnDeviceRecognitionEngine.ErrorAction.Fail)
    }

    @Test
    fun normalSilenceTimeout_reusesRecognizerAndStopsAfterMaxSilentCycles() {
        val gentleResume = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_SPEECH_TIMEOUT,
            elapsedMs = 3_500L,
            sawSpeech = false,
            usingOffline = false,
            consecutiveHardErrors = 0,
            consecutiveRapidFailures = 0,
            consecutiveSilentTimeouts = 0
        )
        assertTrue(gentleResume is OnDeviceRecognitionEngine.ErrorAction.Retry)
        assertFalse((gentleResume as OnDeviceRecognitionEngine.ErrorAction.Retry).recreateRecognizer)

        val stopIdle = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_SPEECH_TIMEOUT,
            elapsedMs = 4_000L,
            sawSpeech = false,
            usingOffline = false,
            consecutiveHardErrors = 0,
            consecutiveRapidFailures = 0,
            consecutiveSilentTimeouts = OnDeviceRecognitionEngine.MAX_CONSECUTIVE_SILENT_TIMEOUTS
        )
        assertEquals(OnDeviceRecognitionEngine.ErrorAction.StopIdle, stopIdle)
    }

    @Test
    fun hardRecognizerErrors_failCleanlyAfterSingleRetry() {
        val retryOnce = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_RECOGNIZER_BUSY,
            elapsedMs = 1_200L,
            sawSpeech = false,
            usingOffline = false,
            consecutiveHardErrors = 0,
            consecutiveRapidFailures = 0,
            consecutiveSilentTimeouts = 0
        )
        assertTrue(retryOnce is OnDeviceRecognitionEngine.ErrorAction.Retry)

        val failAfterRetry = OnDeviceRecognitionEngine.decideErrorAction(
            errorCode = OnDeviceRecognitionEngine.CODE_RECOGNIZER_BUSY,
            elapsedMs = 1_200L,
            sawSpeech = false,
            usingOffline = false,
            consecutiveHardErrors = 1,
            consecutiveRapidFailures = 0,
            consecutiveSilentTimeouts = 0
        )
        assertTrue(failAfterRetry is OnDeviceRecognitionEngine.ErrorAction.Fail)
    }
}
