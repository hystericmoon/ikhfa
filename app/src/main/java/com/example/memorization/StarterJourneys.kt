package com.example.memorization

import androidx.annotation.StringRes
import com.example.R

/** One-tap starter Hifz journey that creates a gentle pace plan and daily target immediately. */
data class StarterJourney(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val isJuz: Boolean,
    val targetNumber: Int,
    val targetDays: Int,
    val dailyAyatGoal: Int,
    val firstSurah: Int,
    val firstStartAyah: Int,
    val firstEndAyah: Int
)

object StarterJourneys {
    val all: List<StarterJourney> = listOf(
        StarterJourney(
            id = "al_mulk",
            titleRes = R.string.journey_al_mulk_title,
            subtitleRes = R.string.journey_al_mulk_sub,
            isJuz = false,
            targetNumber = 67,
            targetDays = 10,
            dailyAyatGoal = 3,
            firstSurah = 67,
            firstStartAyah = 1,
            firstEndAyah = 5
        ),
        StarterJourney(
            id = "juz_30",
            titleRes = R.string.journey_juz_30_title,
            subtitleRes = R.string.journey_juz_30_sub,
            isJuz = true,
            targetNumber = 30,
            targetDays = 60,
            dailyAyatGoal = 10,
            firstSurah = 78,
            firstStartAyah = 1,
            firstEndAyah = 10
        ),
        StarterJourney(
            id = "al_kahf_opening",
            titleRes = R.string.journey_al_kahf_title,
            subtitleRes = R.string.journey_al_kahf_sub,
            isJuz = false,
            targetNumber = 18,
            targetDays = 30,
            dailyAyatGoal = 5,
            firstSurah = 18,
            firstStartAyah = 1,
            firstEndAyah = 10
        ),
        StarterJourney(
            id = "yaseen",
            titleRes = R.string.journey_yaseen_title,
            subtitleRes = R.string.journey_yaseen_sub,
            isJuz = false,
            targetNumber = 36,
            targetDays = 21,
            dailyAyatGoal = 5,
            firstSurah = 36,
            firstStartAyah = 1,
            firstEndAyah = 12
        )
    )
}
