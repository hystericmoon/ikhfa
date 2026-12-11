package com.example.memorization

import kotlin.math.roundToInt

/**
 * Pure Kotlin spaced-repetition scheduler for Quran muraja'ah (review) based on session accuracy.
 */
object SpacedRepetition {

    data class ReviewSchedule(
        val nextIntervalDays: Int,
        val nextReviewEpochDay: Long,
        val suggestedStatus: MemorizationStatus
    )

    fun computeNextReview(
        currentIntervalDays: Int,
        reviewCount: Int,
        accuracyPercent: Int,
        todayEpochDay: Long,
        currentStatus: MemorizationStatus
    ): ReviewSchedule {
        val nextInterval = when {
            accuracyPercent >= 95 -> when {
                reviewCount <= 0 || currentIntervalDays <= 0 -> 1
                currentIntervalDays == 1 -> 3
                else -> (currentIntervalDays * 2.0).roundToInt().coerceAtMost(60)
            }
            accuracyPercent >= 80 -> when {
                reviewCount <= 0 || currentIntervalDays <= 0 -> 1
                else -> (currentIntervalDays * 1.5).roundToInt().coerceIn(2, 30)
            }
            accuracyPercent >= 60 -> 1
            else -> 0 // Due again today
        }

        val nextStatus = when {
            accuracyPercent >= 90 && reviewCount >= 1 -> MemorizationStatus.MEMORIZED
            currentStatus == MemorizationStatus.NOT_STARTED -> MemorizationStatus.MEMORIZING
            else -> currentStatus
        }

        return ReviewSchedule(
            nextIntervalDays = nextInterval,
            nextReviewEpochDay = todayEpochDay + nextInterval,
            suggestedStatus = nextStatus
        )
    }

    /**
     * Calculates current consecutive-day study streak ending today or yesterday.
     */
    fun calculateStreakDays(activeEpochDays: Set<Long>, todayEpochDay: Long): Int {
        if (activeEpochDays.isEmpty()) return 0
        var checkDay = when {
            todayEpochDay in activeEpochDays -> todayEpochDay
            (todayEpochDay - 1) in activeEpochDays -> todayEpochDay - 1
            else -> return 0
        }
        var streak = 0
        while (checkDay in activeEpochDays) {
            streak++
            checkDay--
        }
        return streak
    }
}
