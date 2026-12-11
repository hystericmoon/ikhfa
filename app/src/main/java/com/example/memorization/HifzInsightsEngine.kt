package com.example.memorization

/**
 * Pure Kotlin engines for:
 * 1. Traditional 3-tier Hifz planner (Sabaq / Sabqi / Manzil)
 * 2. Visual 604-Page Madani Mushaf Mastery Grid
 * 3. Daily Recitation Consistency Heatmap
 */

enum class HifzTier {
    SABAQ,
    SABQI,
    MANZIL
}

data class HifzTierPassage(
    val tier: HifzTier,
    val surah: Int,
    val startAyah: Int,
    val endAyah: Int,
    val juz: Int,
    val ayahCount: Int,
    val dueCount: Int,
    val averageAccuracy: Int
)

data class SabaqSabqiManzilPlan(
    val sabaqAyatCount: Int,
    val sabaqReviewedToday: Int,
    val sabaqPassages: List<HifzTierPassage>,
    val sabqiAyatCount: Int,
    val sabqiReviewedRecently: Int,
    val sabqiPassages: List<HifzTierPassage>,
    val manzilAyatCount: Int,
    val manzilDueCount: Int,
    val manzilPassages: List<HifzTierPassage>
) {
    val sabaqProgress: Float
        get() = if (sabaqAyatCount <= 0) 0f else (sabaqReviewedToday.toFloat() / sabaqAyatCount).coerceIn(0f, 1f)

    val sabqiProgress: Float
        get() = if (sabqiAyatCount <= 0) 0f else (sabqiReviewedRecently.toFloat() / sabqiAyatCount).coerceIn(0f, 1f)

    val manzilProgress: Float
        get() = if (manzilAyatCount <= 0) 0f else ((manzilAyatCount - manzilDueCount).toFloat() / manzilAyatCount).coerceIn(0f, 1f)
}

enum class PageMasteryStatus {
    UNSTARTED,
    LEARNING,
    DUE,
    SOLID
}

data class PageMasteryTile(
    val pageNumber: Int,
    val juz: Int,
    val startSurah: Int,
    val startAyah: Int,
    val endSurah: Int,
    val endAyah: Int,
    val totalAyat: Int,
    val memorizedAyat: Int,
    val memorizingAyat: Int,
    val dueAyat: Int,
    val status: PageMasteryStatus
)

data class DailyActivityCell(
    val epochDay: Long,
    val sessionCount: Int,
    val totalMinutes: Int,
    val intensityLevel: Int // 0 = none, 1 = light, 2 = medium, 3 = strong, 4 = peak
)

data class ConsistencyHeatmapData(
    val cells: List<DailyActivityCell>, // chronological oldest..today (weeks * 7)
    val activeDaysCount: Int,
    val totalSessionsInWindow: Int,
    val totalMinutesInWindow: Int
)

/**
 * Lightweight descriptor of a Quran verse's page placement so pure JVM tests can run without Android.
 */
data class PageAyahSlot(
    val surah: Int,
    val ayah: Int,
    val juz: Int,
    val page: Int
)

object HifzInsightsEngine {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    /**
     * Classifies memorization records into the classical 3-tier Hifz structure:
     * - Sabaq: Active new memorization (MEMORIZING status, or freshly marked today with reviewCount <= 1)
     * - Sabqi: Recent memorization (MEMORIZED within the last 7 days or intervalDays <= 7)
     * - Manzil: Established long-term memorization (MEMORIZED older than 7 days & intervalDays > 7)
     */
    fun buildSabaqSabqiManzilPlan(
        entities: List<AyahMemorizationEntity>,
        todayEpochDay: Long,
        nowMillis: Long
    ): SabaqSabqiManzilPlan {
        val sevenDaysAgoMillis = nowMillis - (7L * DAY_MS)
        val startOfTodayMillis = nowMillis - DAY_MS

        val sabaqList = mutableListOf<AyahMemorizationEntity>()
        val sabqiList = mutableListOf<AyahMemorizationEntity>()
        val manzilList = mutableListOf<AyahMemorizationEntity>()

        for (e in entities) {
            when (e.status) {
                MemorizationStatus.MEMORIZING.name -> sabaqList.add(e)
                MemorizationStatus.MEMORIZED.name -> {
                    if (e.intervalDays <= 7 || e.updatedAtMillis >= sevenDaysAgoMillis) {
                        sabqiList.add(e)
                    } else {
                        manzilList.add(e)
                    }
                }
            }
        }

        val sabaqReviewedToday = sabaqList.count { it.updatedAtMillis >= startOfTodayMillis && it.reviewCount > 0 }
        val sabqiReviewedRecently = sabqiList.count { it.nextReviewEpochDay > todayEpochDay }
        val manzilDueCount = manzilList.count { it.nextReviewEpochDay <= todayEpochDay }

        val sabaqPassages = groupTierPassages(sabaqList, HifzTier.SABAQ, todayEpochDay, maxSpan = 10)
        val sabqiPassages = groupTierPassages(sabqiList, HifzTier.SABQI, todayEpochDay, maxSpan = 15)
        val manzilPassages = groupTierPassages(manzilList, HifzTier.MANZIL, todayEpochDay, maxSpan = 20)
            .sortedWith(compareByDescending<HifzTierPassage> { it.dueCount }.thenBy { it.surah }.thenBy { it.startAyah })

        return SabaqSabqiManzilPlan(
            sabaqAyatCount = sabaqList.size,
            sabaqReviewedToday = sabaqReviewedToday,
            sabaqPassages = sabaqPassages,
            sabqiAyatCount = sabqiList.size,
            sabqiReviewedRecently = sabqiReviewedRecently,
            sabqiPassages = sabqiPassages,
            manzilAyatCount = manzilList.size,
            manzilDueCount = manzilDueCount,
            manzilPassages = manzilPassages
        )
    }

    private fun groupTierPassages(
        list: List<AyahMemorizationEntity>,
        tier: HifzTier,
        todayEpochDay: Long,
        maxSpan: Int
    ): List<HifzTierPassage> {
        if (list.isEmpty()) return emptyList()
        val sorted = list.sortedWith(compareBy({ it.surah }, { it.ayah }))
        val out = mutableListOf<HifzTierPassage>()

        var runSurah = sorted[0].surah
        var runStart = sorted[0].ayah
        var runEnd = sorted[0].ayah
        var runJuz = sorted[0].juz
        var accSum = sorted[0].lastAccuracy
        var count = 1
        var dueCount = if (sorted[0].nextReviewEpochDay <= todayEpochDay) 1 else 0

        for (i in 1 until sorted.size) {
            val item = sorted[i]
            if (item.surah == runSurah && item.ayah == runEnd + 1 && count < maxSpan) {
                runEnd = item.ayah
                accSum += item.lastAccuracy
                count++
                if (item.nextReviewEpochDay <= todayEpochDay) dueCount++
            } else {
                out.add(
                    HifzTierPassage(
                        tier = tier,
                        surah = runSurah,
                        startAyah = runStart,
                        endAyah = runEnd,
                        juz = runJuz,
                        ayahCount = count,
                        dueCount = dueCount,
                        averageAccuracy = accSum / count
                    )
                )
                runSurah = item.surah
                runStart = item.ayah
                runEnd = item.ayah
                runJuz = item.juz
                accSum = item.lastAccuracy
                count = 1
                dueCount = if (item.nextReviewEpochDay <= todayEpochDay) 1 else 0
            }
        }
        out.add(
            HifzTierPassage(
                tier = tier,
                surah = runSurah,
                startAyah = runStart,
                endAyah = runEnd,
                juz = runJuz,
                ayahCount = count,
                dueCount = dueCount,
                averageAccuracy = accSum / count
            )
        )
        return out
    }

    /**
     * Computes mastery tile status for each of the 604 Madani Mushaf pages.
     */
    fun buildPageMasteryTiles(
        pageSlots: List<PageAyahSlot>,
        entities: List<AyahMemorizationEntity>,
        todayEpochDay: Long
    ): List<PageMasteryTile> {
        if (pageSlots.isEmpty()) return emptyList()
        val entityMap = entities.associateBy { it.surah to it.ayah }
        val byPage = pageSlots.groupBy { it.page }

        return byPage.keys.sorted().map { pageNum ->
            val slots = byPage[pageNum].orEmpty()
            val first = slots.first()
            val last = slots.last()
            var memorized = 0
            var memorizing = 0
            var due = 0

            for (slot in slots) {
                val e = entityMap[slot.surah to slot.ayah] ?: continue
                when (e.status) {
                    MemorizationStatus.MEMORIZED.name -> {
                        memorized++
                        if (e.nextReviewEpochDay <= todayEpochDay) due++
                    }
                    MemorizationStatus.MEMORIZING.name -> {
                        memorizing++
                    }
                }
            }

            val total = slots.size.coerceAtLeast(1)
            val status = when {
                memorized == 0 && memorizing == 0 -> PageMasteryStatus.UNSTARTED
                memorized >= total && due == 0 -> PageMasteryStatus.SOLID
                due > 0 -> PageMasteryStatus.DUE
                memorized > 0 && memorized.toFloat() / total >= 0.8f && due == 0 -> PageMasteryStatus.SOLID
                else -> PageMasteryStatus.LEARNING
            }

            PageMasteryTile(
                pageNumber = pageNum,
                juz = first.juz,
                startSurah = first.surah,
                startAyah = first.ayah,
                endSurah = last.surah,
                endAyah = last.ayah,
                totalAyat = slots.size,
                memorizedAyat = memorized,
                memorizingAyat = memorizing,
                dueAyat = due,
                status = status
            )
        }
    }

    /**
     * Builds a daily recitation consistency heatmap over the last [weeks] weeks (default 16 weeks = 112 days).
     */
    fun buildConsistencyHeatmap(
        sessions: List<RecitationSessionEntity>,
        todayEpochDay: Long,
        weeks: Int = 16
    ): ConsistencyHeatmapData {
        val totalDays = (weeks.coerceIn(4, 52)) * 7
        val startDay = todayEpochDay - (totalDays - 1)
        val byDay = sessions
            .filter { it.epochDay in startDay..todayEpochDay }
            .groupBy { it.epochDay }

        val cells = ArrayList<DailyActivityCell>(totalDays)
        var activeDays = 0
        var totalSessions = 0
        var totalSeconds = 0L

        for (day in startDay..todayEpochDay) {
            val daySessions = byDay[day].orEmpty()
            val count = daySessions.size
            val secs = daySessions.sumOf { it.durationSeconds }
            val mins = ((secs + 59L) / 60L).toInt()
            if (count > 0) activeDays++
            totalSessions += count
            totalSeconds += secs

            val level = when {
                count == 0 -> 0
                count == 1 && mins < 5 -> 1
                count <= 2 -> 2
                count <= 4 -> 3
                else -> 4
            }
            cells.add(
                DailyActivityCell(
                    epochDay = day,
                    sessionCount = count,
                    totalMinutes = mins,
                    intensityLevel = level
                )
            )
        }

        return ConsistencyHeatmapData(
            cells = cells,
            activeDaysCount = activeDays,
            totalSessionsInWindow = totalSessions,
            totalMinutesInWindow = (totalSeconds / 60L).toInt()
        )
    }
}
