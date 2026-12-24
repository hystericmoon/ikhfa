package com.example.memorization

import com.example.align.AlignedWord
import com.example.align.ExpectedWord
import com.example.align.RecitationAligner
import com.example.align.WordStatus
import com.example.puzzle.SurahPuzzleEngine
import com.example.ui.memorization.PlanPracticeRange
import com.example.ui.memorization.nextPlanPracticeRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class HifzTrackingFixesTest {

    @Test
    fun `epoch day rolls at local midnight`() {
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta")
        val hour = 3_600_000L
        val midnightLocal = 100 * 24 * hour - 7 * hour
        assertEquals(99L, localEpochDay(midnightLocal - 1, jakarta))
        assertEquals(100L, localEpochDay(midnightLocal, jakarta))
        assertEquals(-1L, localEpochDay(-1L, TimeZone.getTimeZone("UTC")))
    }

    @Test
    fun `sessions stored with a UTC day keep the streak after the local-day change`() {
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta")
        val hour = 3_600_000L
        // Recited at 05:00 in Jakarta on local days 98..100, i.e. 22:00 UTC the day before.
        val sessions = (98L..100L).map { day ->
            val at = (day * 24 + 5 - 7) * hour
            RecitationSessionEntity(
                surah = 1, startAyah = 1, endAyah = 7, hideMode = "NONE", accuracyPercent = 100,
                correctCount = 1, skippedCount = 0, wrongCount = 0, hintsUsed = 0, durationSeconds = 1,
                completedAtMillis = at, epochDay = Math.floorDiv(at, 24 * hour)
            )
        }
        assertEquals(listOf(97L, 98L, 99L), sessions.map { it.epochDay })
        val days = sessions.withLocalDays(jakarta).mapTo(HashSet()) { it.epochDay }
        assertEquals(3, SpacedRepetition.calculateStreakDays(days, 100L))
    }

    private fun word(ayah: Int, index: Int, status: WordStatus) =
        AlignedWord(ExpectedWord(2, ayah, 0, index, "w", "w"), status)

    @Test
    fun `only fully recited ayat are scheduled with their own accuracy`() {
        val words = listOf(
            word(1, 0, WordStatus.CORRECT),
            word(1, 1, WordStatus.SKIPPED),
            word(2, 2, WordStatus.CORRECT),
            word(2, 3, WordStatus.PENDING),
            word(3, 4, WordStatus.PENDING)
        )
        assertEquals(mapOf(1 to 50), fullyRecitedAyahAccuracy(words))
        assertEquals(emptyMap<Int, Int>(), fullyRecitedAyahAccuracy(words, previouslyRecorded = setOf(0, 1)))
    }

    @Test
    fun `backup dedupe skips existing and repeated items`() {
        assertEquals(listOf("c"), newByKey(listOf("a"), listOf("a", "c", "c")) { it })
    }

    private fun annas(): List<ExpectedWord> =
        listOf("قل أعوذ برب الناس", "ملك الناس", "إله الناس")
            .flatMapIndexed { ayah, text -> text.split(" ").mapIndexed { i, w -> Triple(ayah + 1, i, w) } }
            .mapIndexed { global, (ayah, i, w) -> ExpectedWord(114, ayah, i, global, w, w) }

    @Test
    fun `repeating the end of an ayah does not jump to the same word in the next ayah`() {
        val aligner = RecitationAligner(annas())
        aligner.processSpokenText("قل أعوذ برب الناس")
        val repeated = aligner.processSpokenText("برب الناس")
        assertEquals(4, repeated.cursor)
        assertEquals(0, repeated.skippedCount)

        val end = aligner.processSpokenText("ملك الناس إله الناس")
        assertEquals(8, end.correctCount)
        assertEquals(0, end.skippedCount)
    }

    @Test
    fun `skip onto a recently recited word is applied once the next word confirms it`() {
        val aligner = RecitationAligner(annas())
        aligner.processSpokenText("قل أعوذ برب الناس")
        val snap = aligner.processSpokenText("الناس إله")
        assertEquals(WordStatus.SKIPPED, snap.words[4].status)
        assertEquals(WordStatus.CORRECT, snap.words[5].status)
        assertEquals(WordStatus.CORRECT, snap.words[6].status)
        assertEquals(7, snap.cursor)
    }

    @Test
    fun `three stars need every stage`() {
        val fiveOfSix = (0..4).associate { "2_$it" to 3 }
        assertEquals(2, SurahPuzzleEngine.computeSurahStars(2, 6, fiveOfSix))
        assertEquals(3, SurahPuzzleEngine.computeSurahStars(2, 6, fiveOfSix + ("2_5" to 3)))
    }

    private val slots = (1..5).map { PageAyahSlot(2, it, 1, 1) } +
        (6..10).map { PageAyahSlot(2, it, 2, 1) } +
        (1..3).map { PageAyahSlot(3, it, 2, 2) }

    private fun juzPlan(juz: Int) = HifzPlanEntity(
        title = "p", planType = "MEMORIZE_JUZ", targetJuz = juz,
        totalAyat = 8, startEpochDay = 0, targetDays = 4
    )

    @Test
    fun `plan practice starts at first unmemorized ayah inside the target`() {
        assertEquals(
            PlanPracticeRange(2, 8, 10),
            nextPlanPracticeRange(juzPlan(2), slots, setOf(2 to 6, 2 to 7), quota = 5)
        )
        assertEquals(
            PlanPracticeRange(2, 3, 4),
            nextPlanPracticeRange(juzPlan(1), slots, setOf(2 to 1, 2 to 2), quota = 2)
        )
    }
}
