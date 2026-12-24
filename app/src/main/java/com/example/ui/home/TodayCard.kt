package com.example.ui.home

import com.example.memorization.ReviewQueueItem

data class ReadingPlace(val surahNumber: Int, val surahName: String?, val ayah: Int) {
    /** "Al-Baqarah 2:255", or just "2:255" until the name is loaded. */
    val label: String
        get() = listOfNotNull(surahName, "$surahNumber:$ayah").joinToString(" ")
}

/** The one thing Home asks the user to do today. */
sealed interface TodayCardState {
    data class Review(
        /** Null when the queue has no range to open; the count still shows. */
        val item: ReviewQueueItem?,
        val surahName: String?,
        val dueCount: Int,
        val streakDays: Int,
        /** The last read place, offered as a second action. */
        val resume: ReadingPlace?
    ) : TodayCardState

    data class Continue(
        val place: ReadingPlace,
        val streakDays: Int
    ) : TodayCardState

    data object Start : TodayCardState
}

/** Due reviews come first, then the last read place, then a first step. */
internal fun chooseTodayCard(state: BentoHomeUiState): TodayCardState {
    val surah = state.lastReadSurahNumber
    val ayah = state.lastReadAyah
    val lastRead = if (surah != null && ayah != null) {
        ReadingPlace(surah, state.lastReadSurahName, ayah)
    } else {
        null
    }
    return when {
        state.dueReviewCount > 0 -> TodayCardState.Review(
            item = state.firstDueReview,
            surahName = state.firstDueSurahName,
            dueCount = state.dueReviewCount,
            streakDays = state.streakDays,
            resume = lastRead
        )
        lastRead != null -> TodayCardState.Continue(lastRead, state.streakDays)
        else -> TodayCardState.Start
    }
}
