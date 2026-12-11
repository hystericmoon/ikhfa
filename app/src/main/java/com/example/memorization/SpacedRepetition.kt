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
    fun calculateStreakDays(activeEpochDays: Set<Long>, todayEpochDay: Long): Int =
        calculateStreakDaysWithShield(activeEpochDays, todayEpochDay, shieldEpochDay = 0L)

    /**
     * Calculates current study streak while honoring an optional 1-day Streak Shield
     * rest freeze ([shieldEpochDay]). A shield preserves continuity across that single day
     * without artificially inflating the count of actual study days.
     */
    fun calculateStreakDaysWithShield(
        activeEpochDays: Set<Long>,
        todayEpochDay: Long,
        shieldEpochDay: Long
    ): Int {
        if (activeEpochDays.isEmpty()) return 0
        val effectiveDays = if (shieldEpochDay > 0L) activeEpochDays + shieldEpochDay else activeEpochDays
        var checkDay = when {
            todayEpochDay in effectiveDays -> todayEpochDay
            (todayEpochDay - 1) in effectiveDays -> todayEpochDay - 1
            else -> return 0
        }
        var streak = 0
        while (checkDay in effectiveDays) {
            if (checkDay in activeEpochDays) {
                streak++
            }
            checkDay--
        }
        return streak
    }

    /**
     * A 1-day Streak Shield is available once every 7 days.
     */
    fun isStreakShieldReady(shieldUsedEpochDay: Long, todayEpochDay: Long): Boolean {
        if (shieldUsedEpochDay <= 0L) return true
        return (todayEpochDay - shieldUsedEpochDay) >= 7L
    }

    fun isStreakShieldActiveToday(shieldUsedEpochDay: Long, todayEpochDay: Long): Boolean {
        return shieldUsedEpochDay > 0L && (shieldUsedEpochDay == todayEpochDay || shieldUsedEpochDay == todayEpochDay - 1L)
    }
}
