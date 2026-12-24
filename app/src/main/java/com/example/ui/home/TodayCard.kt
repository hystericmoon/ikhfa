package com.example.ui.home

import com.example.memorization.ReviewQueueItem

/** The one thing Home asks the user to do today. */
sealed interface TodayCardState {
    data class Review(
        /** Null when the queue has no range to open; the count still shows. */
        val item: ReviewQueueItem?,
        val surahName: String?,
        val dueCount: Int,
        val streakDays: Int
    ) : TodayCardState

    data class Continue(
        val surahNumber: Int,
        val surahName: String?,
        val ayah: Int,
        val streakDays: Int
    ) : TodayCardState

    data object Start : TodayCardState
}

/** Due reviews come first, then the last read place, then a first step. */
internal fun chooseTodayCard(state: BentoHomeUiState): TodayCardState {
    val surah = state.lastReadSurahNumber
    val ayah = state.lastReadAyah
    return when {
        state.dueReviewCount > 0 -> TodayCardState.Review(
            item = state.firstDueReview,
            surahName = state.firstDueSurahName,
            dueCount = state.dueReviewCount,
            streakDays = state.streakDays
        )
        surah != null && ayah != null -> TodayCardState.Continue(
            surahNumber = surah,
            surahName = state.lastReadSurahName,
            ayah = ayah,
            streakDays = state.streakDays
        )
        else -> TodayCardState.Start
    }
}
