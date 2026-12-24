package com.example.ui.home

import com.example.memorization.AyahMemorizationEntity
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeJuzTest {

    private fun ayat(juz: Int, count: Int, status: MemorizationStatus) =
        (1..count).map { AyahMemorizationEntity(surah = juz, ayah = it, juz = juz, status = status.name) }

    @Test
    fun nothingKeptLeavesAllThirtyUntouched() {
        assertEquals(List(30) { JuzStrength.UNTOUCHED }, juzStrengths(emptyList()))
    }

    @Test
    fun aJuzIsCompleteOnlyWhenEveryAyahIsMemorized() {
        val full = MemorizationRepository.JUZ_AYAH_COUNTS[29]
        val almost = MemorizationRepository.JUZ_AYAH_COUNTS[0] - 1
        val strengths = juzStrengths(
            ayat(30, full, MemorizationStatus.MEMORIZED) +
                ayat(1, almost, MemorizationStatus.MEMORIZED) +
                ayat(2, 3, MemorizationStatus.MEMORIZING) +
                ayat(3, 3, MemorizationStatus.NOT_STARTED)
        )
        assertEquals(30, strengths.size)
        assertEquals(JuzStrength.COMPLETE, strengths[29])
        assertEquals(JuzStrength.STARTED, strengths[0])
        assertEquals(JuzStrength.STARTED, strengths[1])
        assertEquals(JuzStrength.UNTOUCHED, strengths[2])
    }
}
