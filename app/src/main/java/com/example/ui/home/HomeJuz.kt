package com.example.ui.home

import com.example.memorization.AyahMemorizationEntity
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus

/** How far one juz has come, as the Memorize card's rosette draws it. */
enum class JuzStrength { UNTOUCHED, STARTED, COMPLETE }

/** Thirty entries, juz 1 first, counted the way the memorization map counts them. */
internal fun juzStrengths(entities: List<AyahMemorizationEntity>): List<JuzStrength> {
    val memorized = IntArray(30)
    val memorizing = IntArray(30)
    for (entity in entities) {
        val index = entity.juz.coerceIn(1, 30) - 1
        when (entity.status) {
            MemorizationStatus.MEMORIZED.name -> memorized[index]++
            MemorizationStatus.MEMORIZING.name -> memorizing[index]++
        }
    }
    return List(30) { index ->
        when {
            memorized[index] >= MemorizationRepository.JUZ_AYAH_COUNTS[index] -> JuzStrength.COMPLETE
            memorized[index] + memorizing[index] > 0 -> JuzStrength.STARTED
            else -> JuzStrength.UNTOUCHED
        }
    }
}
