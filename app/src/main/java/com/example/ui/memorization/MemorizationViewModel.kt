package com.example.ui.memorization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.QuranRepository
import com.example.data.SurahInfo
import com.example.memorization.AdaptivePlanProgress
import com.example.memorization.AyahMemorizationEntity
import com.example.memorization.ConsistencyHeatmapData
import com.example.memorization.HifzInsightsEngine
import com.example.memorization.HifzPlanEntity
import com.example.memorization.JuzProgress
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import com.example.memorization.PageAyahSlot
import com.example.memorization.PageMasteryTile
import com.example.memorization.RecitationSessionEntity
import com.example.memorization.ReviewQueueItem
import com.example.memorization.SabaqSabqiManzilPlan
import com.example.memorization.SalahPresetEntity
import com.example.memorization.WeakSpotAyah
import com.example.ui.home.JuzStrength
import com.example.ui.home.juzStrengths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlanPracticeRange(val surah: Int, val startAyah: Int, val endAyah: Int)

/**
 * The passage to practise for a plan: [quota] ayat from the first non-memorized ayah of its target,
 * staying inside one surah and inside the target. [slots] must be in mushaf order.
 */
internal fun nextPlanPracticeRange(
    plan: HifzPlanEntity,
    slots: List<PageAyahSlot>,
    memorized: Set<Pair<Int, Int>>,
    quota: Int
): PlanPracticeRange? {
    val target = slots.filter {
        when (plan.planType) {
            "MEMORIZE_JUZ" -> it.juz == plan.targetJuz
            "MEMORIZE_SURAH" -> it.surah == plan.targetSurah
            else -> true
        }
    }
    val start = target.firstOrNull { (it.surah to it.ayah) !in memorized }
        ?: target.firstOrNull()
        ?: return null
    val lastWanted = start.ayah + quota.coerceAtLeast(1) - 1
    val end = target.last { it.surah == start.surah && it.ayah <= lastWanted }
    return PlanPracticeRange(start.surah, start.ayah, end.ayah)
}

data class MemorizationUiState(
    val streakDays: Int = 0,
    val totalMemorizedAyat: Int = 0,
    val totalMemorizingAyat: Int = 0,
    val memorizedPairs: Set<Pair<Int, Int>> = emptySet(),
    val dueQueue: List<ReviewQueueItem> = emptyList(),
    val weakSpots: List<WeakSpotAyah> = emptyList(),
    val planProgressList: List<AdaptivePlanProgress> = emptyList(),
    val planPracticeRanges: Map<Long, PlanPracticeRange> = emptyMap(),
    val salahPresets: List<SalahPresetEntity> = emptyList(),
    val juzProgress: List<JuzProgress> = emptyList(),
    val recentSessions: List<RecitationSessionEntity> = emptyList(),
    val surahMap: Map<Int, SurahInfo> = emptyMap(),
    val sabaqSabqiManzil: SabaqSabqiManzilPlan = SabaqSabqiManzilPlan(
        sabaqAyatCount = 0,
        sabaqReviewedToday = 0,
        sabaqPassages = emptyList(),
        sabqiAyatCount = 0,
        sabqiReviewedRecently = 0,
        sabqiPassages = emptyList(),
        manzilAyatCount = 0,
        manzilDueCount = 0,
        manzilPassages = emptyList()
    ),
    val pageMasteryTiles: List<PageMasteryTile> = emptyList(),
    val activityHeatmap: ConsistencyHeatmapData = ConsistencyHeatmapData(
        cells = emptyList(),
        activeDaysCount = 0,
        totalSessionsInWindow = 0,
        totalMinutesInWindow = 0
    ),
    val todayEpochDay: Long = 0L,
    val todayAyatCount: Int = 0,
    val todayDurationSeconds: Long = 0L,
    val activeSessionDays: Set<Long> = emptySet(),
    val juzStrengths: List<JuzStrength> = List(30) { JuzStrength.UNTOUCHED },
    val completedJuzCount: Int = 0,
    val firstActiveEpochDay: Long? = null
)

class MemorizationViewModel(
    private val quranRepository: QuranRepository,
    private val memorizationRepository: MemorizationRepository
) : ViewModel() {

    private val surahMapFlow = MutableStateFlow<Map<Int, SurahInfo>>(emptyMap())
    private val pageSlotsFlow = MutableStateFlow<List<PageAyahSlot>>(emptyList())

    private val extrasFlow = combine(
        memorizationRepository.weakSpotAyat,
        memorizationRepository.hifzPlans,
        memorizationRepository.salahPresets,
        memorizationRepository.allSessions
    ) { weakSpots, plans, presets, allSessions ->
        ExtrasBundle(weakSpots, plans, presets, allSessions)
    }

    val uiState: StateFlow<MemorizationUiState> = combine(
        memorizationRepository.streakDays,
        memorizationRepository.allEntities,
        memorizationRepository.observeDueReviewQueue(),
        memorizationRepository.recentSessions,
        extrasFlow,
        surahMapFlow,
        pageSlotsFlow
    ) { values ->
        val streak = values[0] as Int
        @Suppress("UNCHECKED_CAST")
        val entities = values[1] as List<AyahMemorizationEntity>
        @Suppress("UNCHECKED_CAST")
        val dueQueue = values[2] as List<ReviewQueueItem>
        @Suppress("UNCHECKED_CAST")
        val sessions = values[3] as List<RecitationSessionEntity>
        val extras = values[4] as ExtrasBundle
        @Suppress("UNCHECKED_CAST")
        val surahs = values[5] as Map<Int, SurahInfo>
        @Suppress("UNCHECKED_CAST")
        val pageSlots = values[6] as List<PageAyahSlot>

        var memorizedTotal = 0
        var memorizingTotal = 0
        val memorizedByJuz = IntArray(31)
        val memorizingByJuz = IntArray(31)
        val memorizedBySurah = IntArray(115)
        val memorizedPairs = HashSet<Pair<Int, Int>>()

        for (e in entities) {
            val j = e.juz.coerceIn(1, 30)
            val s = e.surah.coerceIn(1, 114)
            when (e.status) {
                MemorizationStatus.MEMORIZED.name -> {
                    memorizedTotal++
                    memorizedByJuz[j]++
                    memorizedBySurah[s]++
                    memorizedPairs.add(e.surah to e.ayah)
                }
                MemorizationStatus.MEMORIZING.name -> {
                    memorizingTotal++
                    memorizingByJuz[j]++
                }
            }
        }

        val juzProgress = (1..30).map { j ->
            JuzProgress(
                juzNumber = j,
                totalAyat = MemorizationRepository.JUZ_AYAH_COUNTS[j - 1],
                memorizedAyat = memorizedByJuz[j],
                memorizingAyat = memorizingByJuz[j]
            )
        }

        val today = memorizationRepository.currentEpochDay()
        val nowMillis = System.currentTimeMillis()
        val planProgressList = extras.plans.map { plan ->
            val completed = when (plan.planType) {
                "MEMORIZE_JUZ" -> plan.targetJuz?.let { memorizedByJuz[it.coerceIn(1, 30)] } ?: 0
                "MEMORIZE_SURAH" -> plan.targetSurah?.let { memorizedBySurah[it.coerceIn(1, 114)] } ?: 0
                else -> memorizedTotal
            }
            MemorizationRepository.computeAdaptivePlanProgress(plan, completed, today)
        }
        val planPracticeRanges = planProgressList.mapNotNull { progress ->
            nextPlanPracticeRange(progress.plan, pageSlots, memorizedPairs, progress.todayQuotaAyat)
                ?.let { progress.plan.id to it }
        }.toMap()

        val sabaqPlan = HifzInsightsEngine.buildSabaqSabqiManzilPlan(
            entities = entities,
            todayEpochDay = today,
            nowMillis = nowMillis
        )
        val pageTiles = HifzInsightsEngine.buildPageMasteryTiles(
            pageSlots = pageSlots,
            entities = entities,
            todayEpochDay = today
        )
        val heatmap = HifzInsightsEngine.buildConsistencyHeatmap(
            sessions = extras.allSessions,
            todayEpochDay = today,
            weeks = 16
        )
        val todaySessions = extras.allSessions.filter { it.epochDay == today }
        val todayAyatCount = todaySessions.sumOf { (it.endAyah - it.startAyah + 1).coerceAtLeast(0) }
        val todayDurationSeconds = todaySessions.sumOf { it.durationSeconds.coerceAtLeast(0L) }
        val activeSessionDays = extras.allSessions.mapTo(HashSet()) { it.epochDay }
        val strengths = juzStrengths(entities)
        val completedJuz = strengths.count { it == JuzStrength.COMPLETE }
        val firstActiveDay = activeSessionDays.minOrNull()

        MemorizationUiState(
            streakDays = streak,
            totalMemorizedAyat = memorizedTotal,
            totalMemorizingAyat = memorizingTotal,
            memorizedPairs = memorizedPairs,
            dueQueue = dueQueue,
            weakSpots = extras.weakSpots,
            planProgressList = planProgressList,
            planPracticeRanges = planPracticeRanges,
            salahPresets = extras.presets,
            juzProgress = juzProgress,
            recentSessions = sessions,
            surahMap = surahs,
            sabaqSabqiManzil = sabaqPlan,
            pageMasteryTiles = pageTiles,
            activityHeatmap = heatmap,
            todayEpochDay = today,
            todayAyatCount = todayAyatCount,
            todayDurationSeconds = todayDurationSeconds,
            activeSessionDays = activeSessionDays,
            juzStrengths = strengths,
            completedJuzCount = completedJuz,
            firstActiveEpochDay = firstActiveDay
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MemorizationUiState()
    )

    init {
        viewModelScope.launch {
            runCatching {
                surahMapFlow.value = quranRepository.getSurahs().associateBy { it.number }
            }
            runCatching {
                val slots = withContext(Dispatchers.Default) {
                    val allAyat = quranRepository.getAllAyat()
                    val pageStarts = quranRepository.getPageStarts()
                    if (allAyat.isEmpty() || pageStarts.isEmpty()) {
                        emptyList()
                    } else {
                        var pageIdx = 0
                        allAyat.map { ayah ->
                            while (pageIdx + 1 < pageStarts.size) {
                                val next = pageStarts[pageIdx + 1]
                                val atOrPastNext = ayah.surah > next.surah ||
                                    (ayah.surah == next.surah && ayah.ayah >= next.ayah)
                                if (atOrPastNext) pageIdx++ else break
                            }
                            PageAyahSlot(
                                surah = ayah.surah,
                                ayah = ayah.ayah,
                                juz = ayah.juz,
                                page = pageStarts[pageIdx].page
                            )
                        }
                    }
                }
                pageSlotsFlow.value = slots
            }
        }
    }

    fun createJuzPlan(juzNumber: Int, targetDays: Int, customTitle: String) {
        val safeJuz = juzNumber.coerceIn(1, 30)
        val totalAyat = MemorizationRepository.JUZ_AYAH_COUNTS[safeJuz - 1]
        viewModelScope.launch {
            memorizationRepository.createHifzPlan(
                title = customTitle.ifBlank { "Juz $safeJuz" },
                planType = "MEMORIZE_JUZ",
                targetJuz = safeJuz,
                targetSurah = null,
                totalAyat = totalAyat,
                targetDays = targetDays.coerceIn(1, 365)
            )
        }
    }

    fun createSurahPlan(surahNumber: Int, targetDays: Int, customTitle: String) {
        val surah = surahMapFlow.value[surahNumber] ?: return
        viewModelScope.launch {
            memorizationRepository.createHifzPlan(
                title = customTitle.ifBlank { surah.transliteration },
                planType = "MEMORIZE_SURAH",
                targetJuz = null,
                targetSurah = surah.number,
                totalAyat = surah.ayahCount,
                targetDays = targetDays.coerceIn(1, 365)
            )
        }
    }

    fun deletePlan(planId: Long) {
        viewModelScope.launch {
            memorizationRepository.deleteHifzPlan(planId)
        }
    }

    fun saveSalahPreset(
        title: String,
        r1Surah: Int,
        r1Start: Int,
        r1End: Int,
        r2Surah: Int,
        r2Start: Int,
        r2End: Int
    ) {
        viewModelScope.launch {
            memorizationRepository.saveSalahPreset(
                title = title.ifBlank { "Salah Preset" },
                rakah1Surah = r1Surah.coerceIn(1, 114),
                rakah1StartAyah = r1Start.coerceAtLeast(1),
                rakah1EndAyah = r1End.coerceAtLeast(r1Start.coerceAtLeast(1)),
                rakah2Surah = r2Surah.coerceIn(1, 114),
                rakah2StartAyah = r2Start.coerceAtLeast(1),
                rakah2EndAyah = r2End.coerceAtLeast(r2Start.coerceAtLeast(1))
            )
        }
    }

    fun deleteSalahPreset(presetId: Long) {
        viewModelScope.launch {
            memorizationRepository.deleteSalahPreset(presetId)
        }
    }

    private data class ExtrasBundle(
        val weakSpots: List<WeakSpotAyah>,
        val plans: List<HifzPlanEntity>,
        val presets: List<SalahPresetEntity>,
        val allSessions: List<RecitationSessionEntity>
    )

    class Factory(
        private val quranRepository: QuranRepository,
        private val memorizationRepository: MemorizationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MemorizationViewModel(quranRepository, memorizationRepository) as T
        }
    }
}
