package com.example.align

/**
 * Pure Kotlin planner for:
 * 1. Progressive Concealment ("Smart Fade" / Ikhfa Ladder):
 *    Level 1 = 0% hidden (full warm-up)
 *    Level 2 = 25% hidden (keeps fragile words visible)
 *    Level 3 = 60% hidden (keeps fragile words visible)
 *    Level 4 = First-letter-only (keeps fragile words visible)
 *    Level 5 = 100% hidden (blank recitation)
 *
 * 2. Ayah-Transition Bridge Drills:
 *    Selects the last [bridgeSize] words of Ayah N and first [bridgeSize] words of Ayah N+1.
 */
enum class WordVisibilityState {
    VISIBLE,
    FIRST_LETTER,
    HIDDEN
}

object SmartFadePlanner {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 5

    fun visibilityForWord(
        globalIndex: Int,
        fadeLevel: Int,
        fragileWordIndices: Set<Int>,
        alreadyEvaluatedOrPeeked: Boolean
    ): WordVisibilityState {
        if (alreadyEvaluatedOrPeeked) return WordVisibilityState.VISIBLE
        val level = fadeLevel.coerceIn(MIN_LEVEL, MAX_LEVEL)
        if (level == 1) return WordVisibilityState.VISIBLE

        // Fragile words (slipped or peeked on prior pass) remain visible during intermediate passes
        if (globalIndex in fragileWordIndices && level in 2..4) {
            return WordVisibilityState.VISIBLE
        }

        return when (level) {
            2 -> if (deterministicBucket(globalIndex) < 25) WordVisibilityState.HIDDEN else WordVisibilityState.VISIBLE
            3 -> if (deterministicBucket(globalIndex) < 60) WordVisibilityState.HIDDEN else WordVisibilityState.VISIBLE
            4 -> WordVisibilityState.FIRST_LETTER
            else -> WordVisibilityState.HIDDEN
        }
    }

    /**
     * Computes global word indices belonging to transitions between consecutive ayat:
     * last [bridgeSize] words of Ayah N + first [bridgeSize] words of Ayah N+1.
     */
    fun computeTransitionBridgeIndices(
        words: List<ExpectedWord>,
        bridgeSize: Int = 2
    ): Set<Int> {
        if (words.isEmpty()) return emptySet()
        val grouped = words.groupBy { it.surah to it.ayah }.values.toList()
        if (grouped.size <= 1) {
            // Single ayah: drill opening and closing words
            return words.map { it.globalIndex }.toSet()
        }

        val indices = LinkedHashSet<Int>()
        for (i in 0 until grouped.size - 1) {
            val currentAyah = grouped[i]
            val nextAyah = grouped[i + 1]
            currentAyah.takeLast(bridgeSize).forEach { indices.add(it.globalIndex) }
            nextAyah.take(bridgeSize).forEach { indices.add(it.globalIndex) }
        }
        return indices
    }

    private fun deterministicBucket(index: Int): Int {
        // Golden-ratio multiplicative hash for even spatial distribution across ayat
        val mixed = ((index + 1) * 2654435761L) and 0xFFFFFFFFL
        return (mixed % 100L).toInt()
    }
}
