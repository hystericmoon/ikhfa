package com.example.ui.home

import com.example.memorization.ReviewQueueItem
import org.junit.Assert.assertEquals
import org.junit.Test

class TodayCardTest {

    private val due = ReviewQueueItem(
        surah = 67, startAyah = 1, endAyah = 5, juz = 29, averageAccuracy = 80, dueSinceEpochDay = 1L
    )

    private val empty = BentoHomeUiState(
        lastReadSurahNumber = null,
        lastReadSurahName = null,
        lastReadAyah = null,
        dueReviewCount = 0,
        firstDueReview = null,
        firstDueSurahName = null,
        streakDays = 0,
        savedHadithCount = 0,
        offlineHadithCount = 0
    )

    private val read = empty.copy(lastReadSurahNumber = 2, lastReadSurahName = "Al-Baqarah", lastReadAyah = 255)

    private val place = ReadingPlace(2, "Al-Baqarah", 255)

    @Test
    fun aPlaceIsLabelledWithoutItsNameUntilThatLoads() {
        assertEquals("Al-Baqarah 2:255", place.label)
        assertEquals("2:255", place.copy(surahName = null).label)
    }

    @Test
    fun dueReviewsComeBeforeTheBookmark() {
        val state = read.copy(dueReviewCount = 3, firstDueReview = due, firstDueSurahName = "Al-Mulk", streakDays = 4)
        assertEquals(TodayCardState.Review(due, "Al-Mulk", 3, 4, place), chooseTodayCard(state))
    }

    @Test
    fun aDueCountWithoutARangeStillAsksForReview() {
        assertEquals(
            TodayCardState.Review(null, null, 2, 0, null),
            chooseTodayCard(empty.copy(dueReviewCount = 2))
        )
    }

    @Test
    fun nothingDueContinuesFromTheLastReadPlace() {
        assertEquals(
            TodayCardState.Continue(place, 7),
            chooseTodayCard(read.copy(streakDays = 7))
        )
    }

    @Test
    fun aNewReaderStartsWithAlFatihah() {
        assertEquals(TodayCardState.Start, chooseTodayCard(empty))
    }
}
