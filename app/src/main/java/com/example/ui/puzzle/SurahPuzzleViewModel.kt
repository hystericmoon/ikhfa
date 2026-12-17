package com.example.ui.puzzle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Ayah
import com.example.data.EveryAyahAudioPlayer
import com.example.data.LatinTransliterationRepository
import com.example.data.QuranRepository
import com.example.data.SurahInfo
import com.example.data.TranslationKeys
import com.example.data.TranslationRepository
import com.example.puzzle.PuzzleProgressRepository
import com.example.puzzle.PuzzleProgressSnapshot
import com.example.puzzle.PuzzleQuestion
import com.example.puzzle.PuzzleRound
import com.example.puzzle.PuzzleSortOrder
import com.example.puzzle.SurahPuzzleEngine
import com.example.puzzle.SurahPuzzleStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Juz30SurahMapItem(
    val surah: SurahInfo,
    val stages: List<SurahPuzzleStage>,
    val earnedStars: Int,
    val completedStages: Int
)

enum class QuestionFeedbackState {
    IDLE,
    WRONG,
    CORRECT
}

data class ActivePuzzleSession(
    val round: PuzzleRound,
    val currentQuestionIndex: Int = 0,
    val filledSlotTileIds: List<String?> = emptyList(),
    val selectedChoiceId: String? = null,
    val feedbackState: QuestionFeedbackState = QuestionFeedbackState.IDLE,
    val wrongShakeTick: Int = 0,
    val hintVisible: Boolean = false,
    val mistakesCount: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val isFinished: Boolean = false,
    val earnedStars: Int = 0
) {
    val currentQuestion: PuzzleQuestion?
        get() = round.questions.getOrNull(currentQuestionIndex)

    val totalQuestions: Int
        get() = round.questions.size

    val progressFraction: Float
        get() {
            if (totalQuestions == 0) return 0f
            val completed = if (isFinished) totalQuestions else currentQuestionIndex +
                if (feedbackState == QuestionFeedbackState.CORRECT) 1 else 0
            return (completed.toFloat() / totalQuestions.toFloat()).coerceIn(0f, 1f)
        }
}

data class SurahPuzzleUiState(
    val isLoading: Boolean = true,
    val sortOrder: PuzzleSortOrder = PuzzleSortOrder.SHORTEST_FIRST,
    val mapItems: List<Juz30SurahMapItem> = emptyList(),
    val progress: PuzzleProgressSnapshot = PuzzleProgressSnapshot(),
    val totalEarnedStars: Int = 0,
    val maxPossibleStars: Int = 37 * 3,
    val masteredSurahsCount: Int = 0,
    val stagePickerSurah: Juz30SurahMapItem? = null,
    val activeSession: ActivePuzzleSession? = null
)

class SurahPuzzleViewModel(
    private val quranRepository: QuranRepository,
    private val translationRepository: TranslationRepository,
    private val latinTransliterationRepository: LatinTransliterationRepository,
    private val puzzleProgressRepository: PuzzleProgressRepository,
    private val audioPlayer: EveryAyahAudioPlayer,
    private val activeTranslationKeyProvider: () -> String
) : ViewModel() {

    private val _uiState = MutableStateFlow(SurahPuzzleUiState())
    val uiState: StateFlow<SurahPuzzleUiState> = _uiState.asStateFlow()

    private var juz30Surahs: List<SurahInfo> = emptyList()
    private var juz30AyatBySurah: Map<Int, List<Ayah>> = emptyMap()
    private var juz30AllAyat: List<Ayah> = emptyList()
    private var latestProgress = PuzzleProgressSnapshot()

    init {
        loadJuz30Data()
        observeProgress()
    }

    private fun observeProgress() {
        viewModelScope.launch {
            puzzleProgressRepository.progress.collect { snapshot ->
                latestProgress = snapshot
                rebuildMapItems()
            }
        }
    }

    private fun loadJuz30Data() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                val allSurahs = quranRepository.getSurahs()
                juz30Surahs = allSurahs.filter { it.number in SurahPuzzleEngine.JUZ_30_SURAH_RANGE }
                val bySurah = LinkedHashMap<Int, List<Ayah>>(37)
                val allPool = mutableListOf<Ayah>()
                for (surah in juz30Surahs) {
                    val ayat = quranRepository.getAyatForSurah(surah.number)
                    bySurah[surah.number] = ayat
                    allPool.addAll(ayat)
                }
                juz30AyatBySurah = bySurah
                juz30AllAyat = allPool
            }
            rebuildMapItems()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun setSortOrder(order: PuzzleSortOrder) {
        if (_uiState.value.sortOrder == order) return
        _uiState.update { it.copy(sortOrder = order) }
        rebuildMapItems()
    }

    private fun rebuildMapItems() {
        val sorted = SurahPuzzleEngine.filterAndSortJuz30Surahs(
            allSurahs = juz30Surahs,
            sortOrder = _uiState.value.sortOrder
        )
        val items = sorted.map { surah ->
            val stages = SurahPuzzleEngine.computeStages(surah.number, surah.ayahCount)
            val earned = latestProgress.starsForSurah(surah.number, stages.size)
            val completedStages = latestProgress.completedStagesForSurah(surah.number, stages.size)
            Juz30SurahMapItem(
                surah = surah,
                stages = stages,
                earnedStars = earned,
                completedStages = completedStages
            )
        }
        val totalStars = items.sumOf { it.earnedStars }
        val masteredCount = items.count { it.earnedStars == 3 }
        val pickerSurahNum = _uiState.value.stagePickerSurah?.surah?.number
        val refreshedPicker = pickerSurahNum?.let { num -> items.firstOrNull { it.surah.number == num } }

        _uiState.update {
            it.copy(
                mapItems = items,
                progress = latestProgress,
                totalEarnedStars = totalStars,
                maxPossibleStars = (items.size.coerceAtLeast(37)) * 3,
                masteredSurahsCount = masteredCount,
                stagePickerSurah = refreshedPicker
            )
        }
    }

    fun onSurahCardClick(item: Juz30SurahMapItem) {
        if (item.stages.size == 1) {
            startStage(item.surah, item.stages.first())
        } else {
            _uiState.update { it.copy(stagePickerSurah = item) }
        }
    }

    fun dismissStagePicker() {
        _uiState.update { it.copy(stagePickerSurah = null) }
    }

    fun startStage(surah: SurahInfo, stage: SurahPuzzleStage) {
        audioPlayer.stop()
        _uiState.update { it.copy(stagePickerSurah = null) }

        viewModelScope.launch {
            val surahAyat = juz30AyatBySurah[surah.number]
                ?: quranRepository.getAyatForSurah(surah.number)
            val latinMap = runCatching {
                latinTransliterationRepository.getSurahTransliterations(surah.number)
            }.getOrDefault(emptyMap())
            val transKey = activeTranslationKeyProvider().ifBlank { TranslationKeys.INDONESIAN_KEMENAG }
            val transMap = runCatching {
                translationRepository.getSurahTranslations(transKey, surah.number)
            }.getOrDefault(emptyMap())

            val round = SurahPuzzleEngine.generateRound(
                surah = surah,
                stage = stage,
                surahAyat = surahAyat,
                juz30AyatPool = juz30AllAyat,
                latinByAyah = latinMap,
                translationsByAyah = transMap
            )
            val firstSlots = initialSlotsForQuestion(round.questions.firstOrNull())
            _uiState.update {
                it.copy(
                    activeSession = ActivePuzzleSession(
                        round = round,
                        currentQuestionIndex = 0,
                        filledSlotTileIds = firstSlots
                    )
                )
            }
        }
    }

    fun exitGameplay() {
        audioPlayer.stop()
        _uiState.update { it.copy(activeSession = null) }
    }

    fun playCurrentAyahAudio() {
        val q = _uiState.value.activeSession?.currentQuestion ?: return
        audioPlayer.playSingleAyahOnce(q.surah, q.targetAyahNumber)
    }

    fun toggleHint() {
        _uiState.update { state ->
            val session = state.activeSession ?: return@update state
            state.copy(activeSession = session.copy(hintVisible = !session.hintVisible))
        }
    }

    /**
     * Handles tapping a word tile in `FillMissingWords`.
     * Places the tile in the next empty blank slot; when all blanks are filled, validates immediately.
     */
    fun onTapWordTile(tileId: String) {
        val session = _uiState.value.activeSession ?: return
        if (session.feedbackState == QuestionFeedbackState.CORRECT || session.isFinished) return
        val q = session.currentQuestion as? PuzzleQuestion.FillMissingWords ?: return
        if (tileId in session.filledSlotTileIds) return

        val emptyIndex = session.filledSlotTileIds.indexOfFirst { it == null }
        if (emptyIndex == -1) return

        val updatedSlots = session.filledSlotTileIds.toMutableList()
        updatedSlots[emptyIndex] = tileId

        val allFilled = updatedSlots.none { it == null }
        if (!allFilled) {
            _uiState.update {
                it.copy(
                    activeSession = session.copy(
                        filledSlotTileIds = updatedSlots,
                        feedbackState = QuestionFeedbackState.IDLE
                    )
                )
            }
            return
        }

        // Validate filled words in order
        val tileMap = q.wordChoices.associateBy { it.id }
        val chosenWords = updatedSlots.map { id -> tileMap[id]?.text.orEmpty() }
        val isCorrect = chosenWords == q.correctWords

        if (isCorrect) {
            val nextStreak = session.currentStreak + 1
            _uiState.update {
                it.copy(
                    activeSession = session.copy(
                        filledSlotTileIds = updatedSlots,
                        feedbackState = QuestionFeedbackState.CORRECT,
                        currentStreak = nextStreak,
                        bestStreak = maxOf(session.bestStreak, nextStreak)
                    )
                )
            }
        } else {
            // Soft shake + clear slots so kids can try again cleanly!
            _uiState.update {
                it.copy(
                    activeSession = session.copy(
                        filledSlotTileIds = List(q.blankIndices.size) { null },
                        feedbackState = QuestionFeedbackState.WRONG,
                        wrongShakeTick = session.wrongShakeTick + 1,
                        mistakesCount = session.mistakesCount + 1,
                        currentStreak = 0
                    )
                )
            }
        }
    }

    /**
     * Allows kids to tap a filled blank slot to remove the tile before all blanks are filled.
     */
    fun onClearFilledSlot(slotPosition: Int) {
        val session = _uiState.value.activeSession ?: return
        if (session.feedbackState == QuestionFeedbackState.CORRECT || session.isFinished) return
        if (slotPosition !in session.filledSlotTileIds.indices) return
        val updated = session.filledSlotTileIds.toMutableList()
        updated[slotPosition] = null
        _uiState.update {
            it.copy(
                activeSession = session.copy(
                    filledSlotTileIds = updated,
                    feedbackState = QuestionFeedbackState.IDLE
                )
            )
        }
    }

    /**
     * Handles selecting a choice card in `ContinueAyah` or `FillMissingAyah`.
     */
    fun onSelectTextChoice(choiceId: String) {
        val session = _uiState.value.activeSession ?: return
        if (session.feedbackState == QuestionFeedbackState.CORRECT || session.isFinished) return

        val choices = when (val q = session.currentQuestion) {
            is PuzzleQuestion.ContinueAyah -> q.choices
            is PuzzleQuestion.FillMissingAyah -> q.choices
            else -> return
        }
        val picked = choices.firstOrNull { it.id == choiceId } ?: return

        if (picked.isCorrect) {
            val nextStreak = session.currentStreak + 1
            _uiState.update {
                it.copy(
                    activeSession = session.copy(
                        selectedChoiceId = choiceId,
                        feedbackState = QuestionFeedbackState.CORRECT,
                        currentStreak = nextStreak,
                        bestStreak = maxOf(session.bestStreak, nextStreak)
                    )
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    activeSession = session.copy(
                        selectedChoiceId = choiceId,
                        feedbackState = QuestionFeedbackState.WRONG,
                        wrongShakeTick = session.wrongShakeTick + 1,
                        mistakesCount = session.mistakesCount + 1,
                        currentStreak = 0
                    )
                )
            }
        }
    }

    fun onContinueNextQuestion() {
        val session = _uiState.value.activeSession ?: return
        audioPlayer.stop()

        val nextIndex = session.currentQuestionIndex + 1
        if (nextIndex >= session.totalQuestions) {
            val stars = SurahPuzzleEngine.calculateStars(session.totalQuestions, session.mistakesCount)
            _uiState.update {
                it.copy(
                    activeSession = session.copy(
                        isFinished = true,
                        earnedStars = stars
                    )
                )
            }
            viewModelScope.launch {
                puzzleProgressRepository.recordStageStars(
                    surahNumber = session.round.stage.surahNumber,
                    stageIndex = session.round.stage.stageIndex,
                    stars = stars
                )
            }
        } else {
            val nextQ = session.round.questions[nextIndex]
            _uiState.update {
                it.copy(
                    activeSession = session.copy(
                        currentQuestionIndex = nextIndex,
                        filledSlotTileIds = initialSlotsForQuestion(nextQ),
                        selectedChoiceId = null,
                        feedbackState = QuestionFeedbackState.IDLE,
                        hintVisible = false
                    )
                )
            }
        }
    }

    fun playAgain() {
        val session = _uiState.value.activeSession ?: return
        startStage(session.round.surah, session.round.stage)
    }

    /**
     * Advances to the next stage of the same Surah, or the next Surah in the Juz 30 map order.
     */
    fun playNextTarget() {
        val session = _uiState.value.activeSession ?: return
        val currentSurah = session.round.surah
        val currentStage = session.round.stage
        val allStages = SurahPuzzleEngine.computeStages(currentSurah.number, currentSurah.ayahCount)

        if (currentStage.stageIndex + 1 < allStages.size) {
            startStage(currentSurah, allStages[currentStage.stageIndex + 1])
            return
        }

        val mapItems = _uiState.value.mapItems
        val currentMapIdx = mapItems.indexOfFirst { it.surah.number == currentSurah.number }
        val nextItem = if (currentMapIdx >= 0 && currentMapIdx + 1 < mapItems.size) {
            mapItems[currentMapIdx + 1]
        } else {
            mapItems.firstOrNull()
        }
        if (nextItem != null) {
            startStage(nextItem.surah, nextItem.stages.first())
        } else {
            exitGameplay()
        }
    }

    fun hasNextStageInSameSurah(): Boolean {
        val session = _uiState.value.activeSession ?: return false
        return session.round.stage.stageIndex + 1 < session.round.stage.totalStages
    }

    private fun initialSlotsForQuestion(question: PuzzleQuestion?): List<String?> {
        return when (question) {
            is PuzzleQuestion.FillMissingWords -> List(question.blankIndices.size) { null }
            else -> emptyList()
        }
    }

    class Factory(
        private val quranRepository: QuranRepository,
        private val translationRepository: TranslationRepository,
        private val latinTransliterationRepository: LatinTransliterationRepository,
        private val puzzleProgressRepository: PuzzleProgressRepository,
        private val audioPlayer: EveryAyahAudioPlayer,
        private val activeTranslationKeyProvider: () -> String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SurahPuzzleViewModel(
                quranRepository = quranRepository,
                translationRepository = translationRepository,
                latinTransliterationRepository = latinTransliterationRepository,
                puzzleProgressRepository = puzzleProgressRepository,
                audioPlayer = audioPlayer,
                activeTranslationKeyProvider = activeTranslationKeyProvider
            ) as T
        }
    }
}
