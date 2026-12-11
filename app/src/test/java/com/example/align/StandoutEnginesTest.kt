package com.example.align

import com.example.memorization.AyahMemorizationEntity
import com.example.memorization.HifzInsightsEngine
import com.example.memorization.HifzPlanEntity
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import com.example.memorization.PageAyahSlot
import com.example.memorization.PageMasteryStatus
import com.example.memorization.RecitationSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StandoutEnginesTest {

    @Test
    fun tajweedAnalyzer_detectsGhunnahQalqalahMaddIkhfaIdgham() {
        // Ghunnah: إِنَّ (noon with shaddah)
        val ghunnah = TajweedAnalyzer.detectRulesInWord("إِنَّ")
        assertTrue("Expected GHUNNAH in إِنَّ", TajweedRule.GHUNNAH in ghunnah)

        // Qalqalah: يَقْطَعُونَ (qaf with sukun)
        val qalqalah = TajweedAnalyzer.detectRulesInWord("يَقْطَعُونَ")
        assertTrue("Expected QALQALAH in يَقْطَعُونَ", TajweedRule.QALQALAH in qalqalah)

        // Madd: الضَّالِّينَ / آمنوا / الرَّحْمَٰنِ (dagger alef / maddah)
        val madd = TajweedAnalyzer.detectRulesInWord("ٱلرَّحْمَٰنِ")
        assertTrue("Expected MADD in ٱلرَّحْمَٰنِ", TajweedRule.MADD in madd)

        // Ikhfa: مِنْ قَبْلِ (noon sakinah followed by qaf)
        val ikhfaSpans = TajweedAnalyzer.analyze("مِنْ قَبْلِ")
        assertTrue("Expected IKHFA in مِنْ قَبْلِ", ikhfaSpans.any { it.rule == TajweedRule.IKHFA })

        // Idgham: مِنْ رَبِّهِمْ (noon sakinah followed by ra)
        val idghamSpans = TajweedAnalyzer.analyze("مِنْ رَبِّهِمْ")
        assertTrue("Expected IDGHAM in مِنْ رَبِّهِمْ", idghamSpans.any { it.rule == TajweedRule.IDGHAM })
    }

    @Test
    fun mutashabihatIndex_findsSimilarVersesAndDiffsWords() {
        val entries = listOf(
            AyahTextEntry(
                surah = 2,
                ayah = 1,
                displayWords = listOf("وَبَشِّرِ", "ٱلَّذِينَ", "ءَامَنُوا", "وَعَمِلُوا", "ٱلصَّٰلِحَٰتِ", "أَنَّ", "لَهُمْ", "جَنَّٰتٍ"),
                matchWords = listOf("وبشر", "الذين", "آمنوا", "وعملوا", "الصالحات", "أن", "لهم", "جنات")
            ),
            AyahTextEntry(
                surah = 10,
                ayah = 9,
                displayWords = listOf("إِنَّ", "ٱلَّذِينَ", "ءَامَنُوا", "وَعَمِلُوا", "ٱلصَّٰلِحَٰتِ", "يَهْدِيهِمْ", "رَبُّهُم"),
                matchWords = listOf("إن", "الذين", "آمنوا", "وعملوا", "الصالحات", "يهديهم", "ربهم")
            ),
            AyahTextEntry(
                surah = 112,
                ayah = 1,
                displayWords = listOf("قُلْ", "هُوَ", "ٱللَّهُ", "أَحَدٌ"),
                matchWords = listOf("قل", "هو", "الله", "أحد")
            )
        )
        val index = MutashabihatIndex(entries)
        val matches = index.findSimilarAyat(surah = 2, ayah = 1, minSimilarityPercent = 30)
        assertEquals(1, matches.size)
        val match = matches.first()
        assertEquals(10, match.targetSurah)
        assertEquals(9, match.targetAyah)
        // Words 1..4 ("الذين آمنوا وعملوا الصالحات") match; word 0 and trailing words differ
        assertTrue(0 in match.differingIndicesInSource)
        assertFalse(1 in match.differingIndicesInSource)
        assertTrue(0 in match.differingIndicesInTarget)
        assertFalse(1 in match.differingIndicesInTarget)
    }

    @Test
    fun smartFadePlanner_respectsFiveLevelsAndFragileWordProtection() {
        val fragile = setOf(2, 5)
        // Level 1: all visible
        for (i in 0 until 20) {
            assertEquals(
                WordVisibilityState.VISIBLE,
                SmartFadePlanner.visibilityForWord(i, 1, fragile, false)
            )
        }
        // Level 2..4: fragile words MUST remain visible
        for (level in 2..4) {
            assertEquals(
                WordVisibilityState.VISIBLE,
                SmartFadePlanner.visibilityForWord(2, level, fragile, false)
            )
            assertEquals(
                WordVisibilityState.VISIBLE,
                SmartFadePlanner.visibilityForWord(5, level, fragile, false)
            )
        }
        // Level 4: non-fragile words show first letter
        assertEquals(
            WordVisibilityState.FIRST_LETTER,
            SmartFadePlanner.visibilityForWord(0, 4, fragile, false)
        )
        // Level 5: all pending words hidden (even fragile)
        assertEquals(
            WordVisibilityState.HIDDEN,
            SmartFadePlanner.visibilityForWord(2, 5, fragile, false)
        )
        // Already evaluated/peeked always visible
        assertEquals(
            WordVisibilityState.VISIBLE,
            SmartFadePlanner.visibilityForWord(2, 5, fragile, true)
        )
        // Level 3 hides strictly more or equal words than Level 2 across 100 indices
        val hiddenL2 = (0 until 100).count {
            SmartFadePlanner.visibilityForWord(it, 2, emptySet(), false) == WordVisibilityState.HIDDEN
        }
        val hiddenL3 = (0 until 100).count {
            SmartFadePlanner.visibilityForWord(it, 3, emptySet(), false) == WordVisibilityState.HIDDEN
        }
        assertTrue("Level 3 ($hiddenL3) should hide more than Level 2 ($hiddenL2)", hiddenL3 > hiddenL2)
    }

    @Test
    fun smartFadePlanner_computesAyahTransitionBridgeIndices() {
        val words = listOf(
            ExpectedWord(surah = 1, ayah = 1, wordIndexInAyah = 0, globalIndex = 0, displayWord = "w0", matchWord = "w0"),
            ExpectedWord(surah = 1, ayah = 1, wordIndexInAyah = 1, globalIndex = 1, displayWord = "w1", matchWord = "w1"),
            ExpectedWord(surah = 1, ayah = 1, wordIndexInAyah = 2, globalIndex = 2, displayWord = "w2", matchWord = "w2"),
            ExpectedWord(surah = 1, ayah = 1, wordIndexInAyah = 3, globalIndex = 3, displayWord = "w3", matchWord = "w3"),
            ExpectedWord(surah = 1, ayah = 2, wordIndexInAyah = 0, globalIndex = 4, displayWord = "w4", matchWord = "w4"),
            ExpectedWord(surah = 1, ayah = 2, wordIndexInAyah = 1, globalIndex = 5, displayWord = "w5", matchWord = "w5"),
            ExpectedWord(surah = 1, ayah = 2, wordIndexInAyah = 2, globalIndex = 6, displayWord = "w6", matchWord = "w6"),
            ExpectedWord(surah = 1, ayah = 2, wordIndexInAyah = 3, globalIndex = 7, displayWord = "w7", matchWord = "w7")
        )
        val bridge = SmartFadePlanner.computeTransitionBridgeIndices(words, bridgeSize = 2)
        // Last 2 of Ayah 1 (2, 3) + First 2 of Ayah 2 (4, 5)
        assertEquals(setOf(2, 3, 4, 5), bridge)
    }

    @Test
    fun aligner_respectsConfigurableStrictnessThreshold() {
        val expected = listOf(
            ExpectedWord(surah = 1, ayah = 1, wordIndexInAyah = 0, globalIndex = 0, displayWord = "الرحمن", matchWord = "الرحمن")
        )
        // "الرحم" vs "الرحمن": distance 1 / maxLen 6 => similarity 0.833
        // Passes balanced (0.80) and lenient (0.72), fails strict (0.88)
        val balanced = RecitationAligner(expected, matchThreshold = 0.80)
        balanced.processSpokenText("الرحم")
        assertEquals(WordStatus.CORRECT, balanced.snapshot().words[0].status)

        val strict = RecitationAligner(expected, matchThreshold = 0.88)
        strict.processSpokenText("الرحم")
        assertEquals(WordStatus.PENDING, strict.snapshot().words[0].status)
    }

    @Test
    fun adaptivePacePlanner_rebalancesMissedDaysWithoutGuilt() {
        val plan = HifzPlanEntity(
            id = 1L,
            title = "Juz 30",
            planType = "MEMORIZE_JUZ",
            targetJuz = 30,
            targetSurah = null,
            totalAyat = 100,
            startEpochDay = 1000L,
            targetDays = 10
        )
        // Day 0: 0 memorized, 10 days left => 10 ayat/day
        val day0 = MemorizationRepository.computeAdaptivePlanProgress(plan, completedAyat = 0, todayEpochDay = 1000L)
        assertEquals(10, day0.todayQuotaAyat)
        assertEquals(10, day0.remainingDays)

        // Missed 5 days, still 0 memorized, 5 days left => gently rebalances to 20 ayat/day
        val day5 = MemorizationRepository.computeAdaptivePlanProgress(plan, completedAyat = 0, todayEpochDay = 1005L)
        assertEquals(20, day5.todayQuotaAyat)
        assertEquals(5, day5.remainingDays)

        // Past target date: remainingDays stays >= 1 (never divides by zero or negative)
        val pastEnd = MemorizationRepository.computeAdaptivePlanProgress(plan, completedAyat = 90, todayEpochDay = 1020L)
        assertEquals(1, pastEnd.remainingDays)
        assertEquals(10, pastEnd.todayQuotaAyat)

        // Completed plan => 0 quota
        val done = MemorizationRepository.computeAdaptivePlanProgress(plan, completedAyat = 100, todayEpochDay = 1005L)
        assertEquals(0, done.todayQuotaAyat)
        assertEquals(1.0f, done.progressFraction, 0.001f)
    }

    @Test
    fun pageAnchorAnalyzer_identifiesTopMiddleBottomAndRecallVisibility() {
        val anchors = PageAnchorAnalyzer.computeAnchors(totalWordsOnPage = 30, anchorWidth = 3)
        assertEquals(setOf(0, 1, 2), anchors.topIndices)
        assertEquals(setOf(27, 28, 29), anchors.bottomIndices)
        assertEquals(3, anchors.middleIndices.size)
        assertEquals(PageAnchorZone.TOP, anchors.zoneOf(0))
        assertEquals(PageAnchorZone.BOTTOM, anchors.zoneOf(29))
        assertEquals(PageAnchorZone.MIDDLE, anchors.zoneOf(anchors.middleIndices.first()))
        assertEquals(null, anchors.zoneOf(5))

        // In Anchor Recall mode, anchor words and peeked words are visible, others hidden
        assertTrue(PageAnchorAnalyzer.isWordVisibleInAnchorDrill(0, anchors, emptySet()))
        assertFalse(PageAnchorAnalyzer.isWordVisibleInAnchorDrill(5, anchors, emptySet()))
        assertTrue(PageAnchorAnalyzer.isWordVisibleInAnchorDrill(5, anchors, setOf(5)))

        // Short page (< 9 words) has top + bottom anchors, empty middle
        val shortAnchors = PageAnchorAnalyzer.computeAnchors(totalWordsOnPage = 6, anchorWidth = 3)
        assertEquals(setOf(0, 1, 2), shortAnchors.topIndices)
        assertEquals(setOf(3, 4, 5), shortAnchors.bottomIndices)
        assertTrue(shortAnchors.middleIndices.isEmpty())
    }

    @Test
    fun wordOccurrenceIndex_findsNormalizedMatchesAndExcludesSelfFromHits() {
        val corpus = listOf(
            AyahTextEntry(1, 1, listOf("بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَٰنِ", "ٱلرَّحِيمِ"), listOf("بسم", "الله", "الرحمن", "الرحيم")),
            AyahTextEntry(1, 3, listOf("ٱلرَّحْمَٰنِ", "ٱلرَّحِيمِ"), listOf("الرحمن", "الرحيم")),
            AyahTextEntry(2, 163, listOf("هُوَ", "ٱلرَّحْمَٰنُ", "ٱلرَّحِيمُ"), listOf("هو", "الرحمن", "الرحيم"))
        )
        val res = WordOccurrenceIndex.findOccurrences(
            rawArabicWord = "الرَّحْمَٰنِ",
            corpus = corpus,
            excludeSurah = 1,
            excludeAyah = 1
        )
        assertEquals(3, res.totalOccurrences)
        assertEquals(2, res.hits.size)
        assertEquals(1 to 3, res.hits[0].surah to res.hits[0].ayah)
        assertEquals(2 to 163, res.hits[1].surah to res.hits[1].ayah)
    }

    @Test
    fun hifzInsightsEngine_classifiesSabaqSabqiManzilTiers() {
        val today = 20_000L
        val nowMs = today * 24L * 60L * 60L * 1000L
        val tenDaysAgoMs = nowMs - (10L * 24L * 60L * 60L * 1000L)
        val entities = listOf(
            // Sabaq: actively memorizing
            AyahMemorizationEntity(67, 1, 29, MemorizationStatus.MEMORIZING.name, lastAccuracy = 75, reviewCount = 1, intervalDays = 0, nextReviewEpochDay = today, updatedAtMillis = nowMs),
            AyahMemorizationEntity(67, 2, 29, MemorizationStatus.MEMORIZING.name, lastAccuracy = 80, reviewCount = 0, intervalDays = 0, nextReviewEpochDay = today, updatedAtMillis = nowMs),
            // Sabqi: memorized recently (interval <= 7)
            AyahMemorizationEntity(112, 1, 30, MemorizationStatus.MEMORIZED.name, lastAccuracy = 96, reviewCount = 2, intervalDays = 3, nextReviewEpochDay = today + 2, updatedAtMillis = nowMs),
            // Manzil: established memorization older than 7 days & interval > 7, now due
            AyahMemorizationEntity(1, 1, 1, MemorizationStatus.MEMORIZED.name, lastAccuracy = 95, reviewCount = 5, intervalDays = 14, nextReviewEpochDay = today - 1, updatedAtMillis = tenDaysAgoMs)
        )
        val plan = HifzInsightsEngine.buildSabaqSabqiManzilPlan(entities, today, nowMs)
        assertEquals(2, plan.sabaqAyatCount)
        assertEquals(1, plan.sabaqReviewedToday)
        assertEquals(1, plan.sabqiAyatCount)
        assertEquals(1, plan.sabqiReviewedRecently)
        assertEquals(1, plan.manzilAyatCount)
        assertEquals(1, plan.manzilDueCount)
        assertEquals(67, plan.sabaqPassages.first().surah)
        assertEquals(112, plan.sabqiPassages.first().surah)
        assertEquals(1, plan.manzilPassages.first().surah)
    }

    @Test
    fun hifzInsightsEngine_computesPageMasteryAndConsistencyHeatmap() {
        val today = 20_000L
        val slots = listOf(
            PageAyahSlot(1, 1, 1, page = 1),
            PageAyahSlot(1, 2, 1, page = 1),
            PageAyahSlot(2, 1, 1, page = 2),
            PageAyahSlot(2, 2, 1, page = 2),
            PageAyahSlot(2, 6, 1, page = 3)
        )
        val entities = listOf(
            // Page 1: all memorized, not due -> SOLID
            AyahMemorizationEntity(1, 1, 1, MemorizationStatus.MEMORIZED.name, nextReviewEpochDay = today + 5),
            AyahMemorizationEntity(1, 2, 1, MemorizationStatus.MEMORIZED.name, nextReviewEpochDay = today + 5),
            // Page 2: one memorized & due -> DUE
            AyahMemorizationEntity(2, 1, 1, MemorizationStatus.MEMORIZED.name, nextReviewEpochDay = today - 1)
            // Page 3: untouched -> UNSTARTED
        )
        val tiles = HifzInsightsEngine.buildPageMasteryTiles(slots, entities, today)
        assertEquals(3, tiles.size)
        assertEquals(PageMasteryStatus.SOLID, tiles[0].status)
        assertEquals(PageMasteryStatus.DUE, tiles[1].status)
        assertEquals(PageMasteryStatus.UNSTARTED, tiles[2].status)

        val sessions = listOf(
            RecitationSessionEntity(1, 1, 1, 7, "hide_upcoming", 98, 29, 0, 0, 0, 120, 0L, today),
            RecitationSessionEntity(2, 112, 1, 4, "hide_upcoming", 100, 15, 0, 0, 0, 60, 0L, today),
            RecitationSessionEntity(3, 67, 1, 5, "hide_upcoming", 90, 40, 1, 1, 2, 240, 0L, today - 3)
        )
        val heatmap = HifzInsightsEngine.buildConsistencyHeatmap(sessions, today, weeks = 4)
        assertEquals(28, heatmap.cells.size)
        assertEquals(2, heatmap.activeDaysCount)
        assertEquals(3, heatmap.totalSessionsInWindow)
        assertTrue(heatmap.cells.last().intensityLevel >= 2)
    }
}
