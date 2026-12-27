package com.example.ui.recite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.align.AlignmentSnapshot
import com.example.align.ExpectedWord
import com.example.align.RecitationAligner
import com.example.align.SmartFadePlanner
import com.example.align.WordStatus
import com.example.data.AlignerStrictness
import com.example.data.Ayah
import com.example.data.AyahTranslation
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HideMode
import com.example.data.QuranRepository
import com.example.data.SurahInfo
import com.example.data.TranslationMeta
import com.example.data.TranslationRepository
import com.example.data.WordTimingRepository
import com.example.memorization.MemorizationRepository
import com.example.recognition.FallbackAwareRecognitionEngine
import com.example.recognition.RecognitionEngine
import com.example.recognition.RecognitionStatus
import com.example.recognition.StatusAwareRecognitionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReciteUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val surah: SurahInfo? = null,
    val allSurahAyat: List<Ayah> = emptyList(),
    val startAyah: Int = 1,
    val endAyah: Int = 1,
    val hideMode: HideMode = HideMode.HIDE_UPCOMING,
    val smartFadeLevel: Int = 2, // 1..5 for Smart Fade ladder
    val fragileWordGlobalIndices: Set<Int> = emptySet(),
    val transitionBridgeIndices: Set<Int> = emptySet(),
    val hesitatedWordGlobalIndices: Set<Int> = emptySet(),
    val lastMistakeEventTick: Int = 0, // triggers subtle haptic feedback in UI
    val handsFreeWhisperMode: Boolean = false,
    val snapshot: AlignmentSnapshot? = null,
    val recognitionStatus: RecognitionStatus = RecognitionStatus.Idle,
    val switchedToOnDeviceFallback: Boolean = false,
    val audioLevel: Float = 0f,
    val elapsedSeconds: Long = 0L,
    val isFinishing: Boolean = false, // waiting for the last audio to be transcribed
    val showSummary: Boolean = false,
    val summaryTranslations: Map<Int, AyahTranslation> = emptyMap(),
    val summaryTranslationMeta: TranslationMeta? = null
)

class ReciteViewModel(
    private val surahNumber: Int,
    initialStartAyah: Int,
    initialEndAyah: Int,
    initialHideMode: HideMode,
    private var alignerStrictness: AlignerStrictness,
    private var hesitationThresholdSeconds: Int,
    initialHandsFreeWhisper: Boolean,
    private var activeTranslationKey: String,
    private val quranRepository: QuranRepository,
    private val translationRepository: TranslationRepository,
    private val memorizationRepository: MemorizationRepository,
    private val audioPlayer: EveryAyahAudioPlayer,
    private val recognitionEngine: RecognitionEngine,
    private val wordTimingRepository: WordTimingRepository? = null
) : ViewModel() {

    private var lastSyncedHideMode: HideMode = initialHideMode
    private var lastSyncedWhisper: Boolean = initialHandsFreeWhisper

    private val _uiState = MutableStateFlow(
        ReciteUiState(
            hideMode = initialHideMode,
            handsFreeWhisperMode = initialHandsFreeWhisper
        )
    )
    val uiState: StateFlow<ReciteUiState> = _uiState.asStateFlow()

    private var aligner: RecitationAligner? = null
    private var timerJob: Job? = null
    private var finishJob: Job? = null
    private var settleJob: Job? = null
    private var timerPausedByEngine: Boolean = false

    // What has already been saved, so a paused and resumed recitation is never counted twice
    private var recordedWords: Set<Int> = emptySet()
    private var recordedHints: Int = 0
    private var recordedSeconds: Long = 0L

    // Outlives viewModelScope: progress is also saved while the screen is being torn down
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastCursorAdvanceMillis: Long = 0L
    private var lastWhisperedCursor: Int = -1
    private val requestedRange = initialStartAyah to initialEndAyah

    init {
        observeEngine()
        loadSurah(initialStartAyah, initialEndAyah)
        wordTimingRepository?.let { repo ->
            viewModelScope.launch {
                repo.loadReciter(audioPlayer.state.value.reciter.id)
            }
        }
    }

    private fun observeEngine() {
        viewModelScope.launch {
            recognitionEngine.words.collect { recognized ->
                val currentAligner = aligner ?: return@collect
                val prevSnap = _uiState.value.snapshot
                val prevCursor = prevSnap?.cursor ?: 0
                val prevWrong = prevSnap?.wrongCount ?: 0

                val updated = currentAligner.processSpokenText(recognized.text)
                val now = System.currentTimeMillis()
                val newHesitations = _uiState.value.hesitatedWordGlobalIndices.toMutableSet()

                if (updated.cursor > prevCursor) {
                    if (lastCursorAdvanceMillis > 0L) {
                        val gapSec = (now - lastCursorAdvanceMillis) / 1000L
                        if (gapSec >= hesitationThresholdSeconds) {
                            newHesitations.add(prevCursor)
                        }
                    }
                    lastCursorAdvanceMillis = now
                }

                val mistakeTriggered = updated.wrongCount > prevWrong
                _uiState.update {
                    it.copy(
                        snapshot = updated,
                        hesitatedWordGlobalIndices = newHesitations,
                        lastMistakeEventTick = if (mistakeTriggered) it.lastMistakeEventTick + 1 else it.lastMistakeEventTick
                    )
                }

                // Words still draining after Stop must not start audio.
                if (mistakeTriggered && timerJob != null && _uiState.value.handsFreeWhisperMode) {
                    triggerWhisperForCurrentCursor(updated)
                }

                if (updated.isComplete) {
                    finishSession()
                }
            }
        }

        if (recognitionEngine is StatusAwareRecognitionEngine) {
            viewModelScope.launch {
                recognitionEngine.status.collect { status ->
                    _uiState.update { it.copy(recognitionStatus = status) }
                    when (status) {
                        is RecognitionStatus.Error -> {
                            timerJob?.cancel()
                            timerJob = null
                        }
                        // The engine gave up on its own (silence)
                        RecognitionStatus.Idle -> {
                            if (timerJob != null) {
                                timerJob?.cancel()
                                timerJob = null
                                timerPausedByEngine = true
                                settleAfterStop()
                            }
                        }
                        RecognitionStatus.Listening,
                        RecognitionStatus.Transcribing -> {
                            if (timerPausedByEngine) startTimer()
                        }
                    }
                }
            }
            viewModelScope.launch {
                recognitionEngine.audioLevel.collect { level ->
                    _uiState.update { it.copy(audioLevel = level) }
                }
            }
        }

        if (recognitionEngine is FallbackAwareRecognitionEngine) {
            viewModelScope.launch {
                recognitionEngine.switchedToOnDeviceFallback.collect { fellBack ->
                    _uiState.update { it.copy(switchedToOnDeviceFallback = fellBack) }
                }
            }
        }
    }

    fun retryLoad() {
        loadSurah(requestedRange.first, requestedRange.second)
    }

    private fun loadSurah(reqStart: Int, reqEnd: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val surah = quranRepository.getSurah(surahNumber)
                    ?: throw IllegalArgumentException("Surah $surahNumber not found")
                val ayat = quranRepository.getAyatForSurah(surahNumber)
                val (safeStart, defaultEnd) = resolveInitialRange(reqStart, reqEnd, surah.ayahCount)

                _uiState.update {
                    it.copy(
                        surah = surah,
                        allSurahAyat = ayat
                    )
                }
                configureRange(safeStart, defaultEnd)
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Load failed")
                }
            }
        }
    }

    fun configureRange(startAyah: Int, endAyah: Int) {
        discardRecognition()
        val ayat = _uiState.value.allSurahAyat
        if (ayat.isEmpty()) return

        val maxAyah = ayat.size
        val safeStart = minOf(startAyah, endAyah).coerceIn(1, maxAyah)
        val safeEnd = maxOf(startAyah, endAyah).coerceIn(safeStart, maxAyah)

        val expected = mutableListOf<ExpectedWord>()
        var globalIdx = 0
        for (ayah in ayat) {
            if (ayah.ayah in safeStart..safeEnd) {
                val count = minOf(ayah.displayWords.size, ayah.matchWords.size)
                for (w in 0 until count) {
                    expected.add(
                        ExpectedWord(
                            surah = ayah.surah,
                            ayah = ayah.ayah,
                            wordIndexInAyah = w,
                            globalIndex = globalIdx++,
                            displayWord = ayah.displayWords[w],
                            matchWord = ayah.matchWords[w]
                        )
                    )
                }
            }
        }

        val newAligner = RecitationAligner(
            expectedWords = expected,
            matchThreshold = alignerStrictness.matchThreshold
        )
        aligner = newAligner
        clearRecordedProgress()
        lastCursorAdvanceMillis = 0L
        lastWhisperedCursor = -1

        val transitionIndices = SmartFadePlanner.computeTransitionBridgeIndices(expected, bridgeSize = 2)

        _uiState.update {
            it.copy(
                startAyah = safeStart,
                endAyah = safeEnd,
                transitionBridgeIndices = transitionIndices,
                hesitatedWordGlobalIndices = emptySet(),
                snapshot = newAligner.snapshot(),
                elapsedSeconds = 0L,
                showSummary = false
            )
        }

        // Load fragile word keys from Room heatmap so Smart Fade keeps weak spots visible
        viewModelScope.launch {
            val fragileKeys = runCatching {
                memorizationRepository.getFragileWordKeysInRange(surahNumber, safeStart, safeEnd)
            }.getOrDefault(emptySet())
            val fragileGlobals = expected
                .filter { (it.ayah to it.wordIndexInAyah) in fragileKeys }
                .map { it.globalIndex }
                .toSet()
            _uiState.update { it.copy(fragileWordGlobalIndices = fragileGlobals) }
        }
    }

    fun setHideMode(mode: HideMode) {
        _uiState.update { it.copy(hideMode = mode) }
    }

    fun setSmartFadeLevel(level: Int) {
        _uiState.update {
            it.copy(smartFadeLevel = level.coerceIn(SmartFadePlanner.MIN_LEVEL, SmartFadePlanner.MAX_LEVEL))
        }
    }

    fun toggleHandsFreeWhisper() {
        _uiState.update { it.copy(handsFreeWhisperMode = !it.handsFreeWhisperMode) }
    }

    /**
     * Applies Settings changes live when the user returns from Settings without losing
     * in-progress recitation state.
     */
    fun syncLivePreferences(
        defaultHideMode: HideMode,
        strictness: AlignerStrictness,
        hesitationSeconds: Int,
        handsFreeWhisper: Boolean,
        translationKey: String
    ) {
        hesitationThresholdSeconds = hesitationSeconds.coerceIn(2, 6)
        activeTranslationKey = translationKey

        val hideChanged = defaultHideMode != lastSyncedHideMode
        val whisperChanged = handsFreeWhisper != lastSyncedWhisper
        lastSyncedHideMode = defaultHideMode
        lastSyncedWhisper = handsFreeWhisper

        if (hideChanged || whisperChanged) {
            _uiState.update { state ->
                state.copy(
                    hideMode = if (hideChanged) defaultHideMode else state.hideMode,
                    handsFreeWhisperMode = if (whisperChanged) handsFreeWhisper else state.handsFreeWhisperMode
                )
            }
        }

        if (strictness != alignerStrictness) {
            alignerStrictness = strictness
            val state = _uiState.value
            val isActivelyReciting = state.recognitionStatus is RecognitionStatus.Listening ||
                state.recognitionStatus is RecognitionStatus.Transcribing
            val hasProgress = (state.snapshot?.cursor ?: 0) > 0
            if (!isActivelyReciting && !hasProgress && state.allSurahAyat.isNotEmpty()) {
                configureRange(state.startAyah, state.endAyah)
            }
        }
    }

    fun startReciting() {
        if (_uiState.value.showSummary) {
            resetSession()
        }
        abandonFinish()
        settleJob?.cancel()
        lastCursorAdvanceMillis = System.currentTimeMillis()
        lastWhisperedCursor = -1
        startTimer()
        recognitionEngine.start()
    }

    fun stopReciting() {
        stopCapture()
        settleAfterStop()
    }

    private fun stopCapture() {
        stopTimer()
        recognitionEngine.stop()
        audioPlayer.stop()
    }

    /** Once the trailing audio is in, the aligner can decide about a held-back last word. */
    private fun settleAfterStop() {
        settleJob?.cancel()
        settleJob = viewModelScope.launch {
            recognitionEngine.awaitDrain()
            if (completeHeldWord()) finishSession()
        }
    }

    /** True when stopping is what completed the passage. */
    private fun completeHeldWord(): Boolean {
        val before = _uiState.value.snapshot ?: return false
        val after = aligner?.finish() ?: return false
        if (before.isComplete || !after.isComplete) return false
        _uiState.update { it.copy(snapshot = after) }
        return true
    }

    /** Stops and saves once the trailing audio has been transcribed. */
    fun stopAndRecord() {
        stopReciting()
        viewModelScope.launch {
            recognitionEngine.awaitDrain()
            recordProgress()
        }
    }

    /** Saves whatever has been recited and not yet saved. Safe to call repeatedly. */
    fun recordProgress() {
        persistScope.launch { persistProgress() }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        timerPausedByEngine = false
    }

    private fun discardRecognition() {
        abandonFinish()
        settleJob?.cancel()
        stopTimer()
        recognitionEngine.cancel()
        audioPlayer.stop()
    }

    private fun abandonFinish() {
        if (finishJob?.isActive != true) return
        recordProgress()
        finishJob?.cancel()
        _uiState.update { it.copy(isFinishing = false) }
    }

    private fun clearRecordedProgress() {
        recordedWords = emptySet()
        recordedHints = 0
        recordedSeconds = 0L
    }

    private suspend fun persistProgress() {
        val state = _uiState.value
        val snap = state.snapshot ?: return
        val surah = state.surah ?: return
        val previous = recordedWords
        val fresh = snap.words.filter {
            it.status != WordStatus.PENDING && it.expected.globalIndex !in previous
        }
        if (fresh.isEmpty()) return

        // Claimed before the first suspension so a concurrent call cannot save them again
        val correct = fresh.count { it.status == WordStatus.CORRECT }
        val hints = (snap.hintsUsed - recordedHints).coerceAtLeast(0)
        val seconds = (state.elapsedSeconds - recordedSeconds).coerceAtLeast(0L)
        recordedWords = previous + fresh.map { it.expected.globalIndex }
        recordedHints = snap.hintsUsed
        recordedSeconds = state.elapsedSeconds

        memorizationRepository.recordSessionAndScheduleReview(
            surah = surah.number,
            startAyah = state.startAyah,
            endAyah = state.endAyah,
            juzByAyah = state.allSurahAyat.associate { it.ayah to it.juz },
            hideMode = state.hideMode.key,
            accuracyPercent = ((correct.toDouble() / fresh.size) * 100.0).toInt(),
            correctCount = correct,
            skippedCount = fresh.count { it.status == WordStatus.SKIPPED },
            wrongCount = fresh.count { it.status == WordStatus.WRONG },
            hintsUsed = hints,
            durationSeconds = seconds,
            alignedWords = snap.words,
            hesitatedWordGlobalIndices = state.hesitatedWordGlobalIndices,
            previouslyRecorded = previous
        )
    }

    fun peekWord(globalIndex: Int) {
        val currentAligner = aligner ?: return
        val updated = currentAligner.peekWord(globalIndex)
        _uiState.update { it.copy(snapshot = updated) }
    }

    fun advanceSmartFadePass() {
        val nextLevel = (_uiState.value.smartFadeLevel + 1).coerceAtMost(SmartFadePlanner.MAX_LEVEL)
        _uiState.update {
            it.copy(
                hideMode = HideMode.SMART_FADE,
                smartFadeLevel = nextLevel
            )
        }
        resetSession()
    }

    fun resetSession() {
        discardRecognition()
        val currentAligner = aligner ?: return
        clearRecordedProgress()
        lastCursorAdvanceMillis = 0L
        lastWhisperedCursor = -1
        _uiState.update {
            it.copy(
                snapshot = currentAligner.reset(),
                hesitatedWordGlobalIndices = emptySet(),
                elapsedSeconds = 0L,
                showSummary = false
            )
        }
    }

    fun continueNextRange() {
        val state = _uiState.value
        val surah = state.surah ?: return
        val next = computeNextRange(state.endAyah, surah.ayahCount) ?: return
        configureRange(next.first, next.second)
    }

    fun finishSession() {
        // Late words from the drain can complete the range and re-enter here
        if (finishJob?.isActive == true) return
        stopCapture()
        if (_uiState.value.snapshot == null) return
        val surah = _uiState.value.surah ?: return

        finishJob = viewModelScope.launch {
            _uiState.update { it.copy(isFinishing = true) }
            try {
                recognitionEngine.awaitDrain()
                completeHeldWord()
            } finally {
                // Also runs if the screen is left while still waiting
                withContext(NonCancellable) { persistProgress() }
            }

            val meta = if (activeTranslationKey.isNotBlank()) {
                runCatching { translationRepository.getTranslationMeta(activeTranslationKey) }.getOrNull()
            } else {
                null
            }
            val transMap = if (activeTranslationKey.isNotBlank()) {
                runCatching { translationRepository.getSurahTranslations(activeTranslationKey, surah.number) }
                    .getOrDefault(emptyMap())
            } else {
                emptyMap()
            }

            // Refresh fragile words for immediate next Smart Fade pass
            val state = _uiState.value
            val fragileKeys = runCatching {
                memorizationRepository.getFragileWordKeysInRange(surah.number, state.startAyah, state.endAyah)
            }.getOrDefault(emptySet())
            val fragileGlobals = state.snapshot?.words.orEmpty()
                .filter { (it.expected.ayah to it.expected.wordIndexInAyah) in fragileKeys }
                .map { it.expected.globalIndex }
                .toSet()

            _uiState.update {
                it.copy(
                    fragileWordGlobalIndices = fragileGlobals,
                    isFinishing = false,
                    showSummary = true,
                    summaryTranslations = transMap,
                    summaryTranslationMeta = meta
                )
            }
        }
    }

    private fun startTimer() {
        timerPausedByEngine = false
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }

                // Hands-free whisper nudge if user pauses beyond hesitation threshold
                val st = _uiState.value
                val snap = st.snapshot
                if (st.handsFreeWhisperMode && snap != null && !snap.isComplete && lastCursorAdvanceMillis > 0L) {
                    val pausedSec = (System.currentTimeMillis() - lastCursorAdvanceMillis) / 1000L
                    if (pausedSec >= hesitationThresholdSeconds && snap.cursor != lastWhisperedCursor) {
                        lastWhisperedCursor = snap.cursor
                        triggerWhisperForCurrentCursor(snap)
                    }
                }
            }
        }
    }

    fun whisperWord(
        surah: Int,
        ayah: Int,
        wordIndexInAyah: Int,
        fallbackMaxDurationMs: Long = 2_600L
    ) {
        val reciterId = audioPlayer.state.value.reciter.id
        val clip = wordTimingRepository?.getWhisperWindow(reciterId, surah, ayah, wordIndexInAyah)
        if (clip != null) {
            audioPlayer.playAyahSegmentOnce(
                surah = surah,
                ayah = ayah,
                startMs = clip.startMs,
                endMs = clip.endMs,
                fallbackMaxDurationMs = 3_200L
            )
        } else {
            audioPlayer.playSingleAyahOnce(
                surah = surah,
                ayah = ayah,
                maxDurationMs = fallbackMaxDurationMs
            )
        }
    }

    private fun triggerWhisperForCurrentCursor(snap: AlignmentSnapshot) {
        val targetWord = snap.words.getOrNull(snap.cursor)?.expected ?: return
        whisperWord(
            surah = targetWord.surah,
            ayah = targetWord.ayah,
            wordIndexInAyah = targetWord.wordIndexInAyah
        )
    }

    override fun onCleared() {
        stopTimer()
        recognitionEngine.cancel()
        audioPlayer.stop()
        super.onCleared()
    }

    class Factory(
        private val surahNumber: Int,
        private val initialStartAyah: Int,
        private val initialEndAyah: Int,
        private val initialHideMode: HideMode,
        private val alignerStrictness: AlignerStrictness,
        private val hesitationThresholdSeconds: Int,
        private val initialHandsFreeWhisper: Boolean,
        private val activeTranslationKey: String,
        private val quranRepository: QuranRepository,
        private val translationRepository: TranslationRepository,
        private val memorizationRepository: MemorizationRepository,
        private val audioPlayer: EveryAyahAudioPlayer,
        private val recognitionEngine: RecognitionEngine,
        private val wordTimingRepository: WordTimingRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReciteViewModel(
                surahNumber = surahNumber,
                initialStartAyah = initialStartAyah,
                initialEndAyah = initialEndAyah,
                initialHideMode = initialHideMode,
                alignerStrictness = alignerStrictness,
                hesitationThresholdSeconds = hesitationThresholdSeconds,
                initialHandsFreeWhisper = initialHandsFreeWhisper,
                activeTranslationKey = activeTranslationKey,
                quranRepository = quranRepository,
                translationRepository = translationRepository,
                memorizationRepository = memorizationRepository,
                audioPlayer = audioPlayer,
                recognitionEngine = recognitionEngine,
                wordTimingRepository = wordTimingRepository
            ) as T
        }
    }

    companion object {
        fun resolveInitialRange(reqStart: Int, reqEnd: Int, ayahCount: Int): Pair<Int, Int> {
            val maxAyah = ayahCount.coerceAtLeast(1)
            val safeStart = reqStart.coerceIn(1, maxAyah)
            val safeEnd = if (reqEnd <= 0) {
                maxAyah
            } else {
                reqEnd.coerceIn(safeStart, maxAyah)
            }
            return safeStart to safeEnd
        }

        fun computeNextRange(currentEnd: Int, ayahCount: Int): Pair<Int, Int>? {
            if (currentEnd >= ayahCount) return null
            return (currentEnd + 1) to ayahCount
        }
    }
}
