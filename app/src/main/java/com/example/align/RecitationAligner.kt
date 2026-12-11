package com.example.align

/**
 * A single target word within a recitation passage.
 */
data class ExpectedWord(
    val surah: Int,
    val ayah: Int,
    val wordIndexInAyah: Int,
    val globalIndex: Int,
    val displayWord: String,
    val matchWord: String
)

data class AlignedWord(
    val expected: ExpectedWord,
    val status: WordStatus = WordStatus.PENDING,
    val peeked: Boolean = false
)

data class RecitationMistake(
    val surah: Int,
    val ayah: Int,
    val wordIndexInAyah: Int,
    val displayWord: String,
    val status: WordStatus
)

data class AlignmentSnapshot(
    val words: List<AlignedWord>,
    val cursor: Int,
    val isComplete: Boolean,
    val correctCount: Int,
    val skippedCount: Int,
    val wrongCount: Int,
    val hintsUsed: Int
) {
    val totalWords: Int get() = words.size
    val evaluatedWords: Int get() = correctCount + skippedCount + wrongCount
    val accuracyPercent: Int
        get() {
            val denom = evaluatedWords.takeIf { it > 0 } ?: return 0
            return ((correctCount.toDouble() / denom.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }

    val mistakes: List<RecitationMistake>
        get() = words.filter { it.status == WordStatus.WRONG || it.status == WordStatus.SKIPPED }
            .map {
                RecitationMistake(
                    surah = it.expected.surah,
                    ayah = it.expected.ayah,
                    wordIndexInAyah = it.expected.wordIndexInAyah,
                    displayWord = it.expected.displayWord,
                    status = it.status
                )
            }
}

/**
 * Pure Kotlin windowed recitation aligner.
 *
 * Rules:
 * - Maintains a monotonic forward-only [cursor] on the next expected word (never moves backward automatically).
 * - Matches each spoken word against a lookahead window of the next [WINDOW_SIZE] (6) expected words
 *   using normalized Levenshtein similarity:
 *   - >= 0.8 -> CORRECT (if matched ahead of cursor, words in between are marked SKIPPED).
 *   - Supports 1-spoken <-> 2-expected merges and 2-spoken <-> 1-expected splits (tajweed elongation).
 *   - Harmless immediate repetition of the just-recited word does not move cursor backward or penalize.
 *   - No match >= 0.5 for 2 consecutive words -> marks current expected word WRONG and advances cursor.
 */
class RecitationAligner(
    expectedWords: List<ExpectedWord>,
    private val matchThreshold: Double = MATCH_THRESHOLD
) {

    private val items: MutableList<AlignedWord> = expectedWords
        .map { AlignedWord(expected = it) }
        .toMutableList()

    private val normalizedExpected: List<String> = expectedWords
        .map { ArabicNormalizer.normalize(it.matchWord).replace(" ", "") }

    private var cursor: Int = 0
    private var consecutiveMissCount: Int = 0
    private var bufferedMissedSpoken: String? = null
    private var lastMatchedSpokenNorm: String? = null
    private var hintsUsed: Int = 0

    fun snapshot(): AlignmentSnapshot {
        var correct = 0
        var skipped = 0
        var wrong = 0
        for (item in items) {
            when (item.status) {
                WordStatus.CORRECT -> correct++
                WordStatus.SKIPPED -> skipped++
                WordStatus.WRONG -> wrong++
                WordStatus.PENDING -> Unit
            }
        }
        return AlignmentSnapshot(
            words = items.toList(),
            cursor = cursor,
            isComplete = cursor >= items.size,
            correctCount = correct,
            skippedCount = skipped,
            wrongCount = wrong,
            hintsUsed = hintsUsed
        )
    }

    fun peekWord(globalIndex: Int): AlignmentSnapshot {
        if (globalIndex in items.indices && !items[globalIndex].peeked) {
            items[globalIndex] = items[globalIndex].copy(peeked = true)
            hintsUsed++
        }
        return snapshot()
    }

    fun reset(): AlignmentSnapshot {
        for (i in items.indices) {
            items[i] = items[i].copy(status = WordStatus.PENDING, peeked = false)
        }
        cursor = 0
        consecutiveMissCount = 0
        bufferedMissedSpoken = null
        lastMatchedSpokenNorm = null
        hintsUsed = 0
        return snapshot()
    }

    /**
     * Feeds a single recognized Arabic word (or whitespace-separated phrase) into the aligner.
     */
    fun processSpokenText(rawText: String): AlignmentSnapshot {
        val tokens = rawText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        for (token in tokens) {
            processWord(token)
        }
        return snapshot()
    }

    fun processWord(rawWord: String): AlignmentSnapshot {
        if (cursor >= items.size) return snapshot()

        val spokenNorm = ArabicNormalizer.normalize(rawWord).replace(" ", "")
        if (spokenNorm.isEmpty()) return snapshot()

        val windowEnd = minOf(cursor + WINDOW_SIZE, items.size)

        // 1. Check 2-spoken -> 1-expected split merge (previous unmatched spoken chunk + current spoken chunk)
        val prevMissed = bufferedMissedSpoken
        if (prevMissed != null) {
            val combinedSpoken = prevMissed + spokenNorm
            val splitMatch = findBestSingleMatch(combinedSpoken, cursor, windowEnd)
            if (splitMatch != null && splitMatch.similarity >= matchThreshold) {
                markSkippedBefore(splitMatch.startIndex)
                items[splitMatch.startIndex] = items[splitMatch.startIndex].copy(status = WordStatus.CORRECT)
                cursor = splitMatch.startIndex + 1
                lastMatchedSpokenNorm = normalizedExpected[splitMatch.startIndex]
                consecutiveMissCount = 0
                bufferedMissedSpoken = null
                return snapshot()
            }
        }

        // 2. Find best single-word match and best 1-spoken -> 2-expected merge match in window [cursor, windowEnd)
        val singleMatch = findBestSingleMatch(spokenNorm, cursor, windowEnd)
        val mergeMatch = findBestTwoExpectedMerge(spokenNorm, cursor, windowEnd)

        val chosenMatch = chooseBestMatch(singleMatch, mergeMatch)

        if (chosenMatch != null && chosenMatch.similarity >= matchThreshold) {
            markSkippedBefore(chosenMatch.startIndex)
            for (idx in chosenMatch.startIndex until chosenMatch.startIndex + chosenMatch.span) {
                items[idx] = items[idx].copy(status = WordStatus.CORRECT)
            }
            cursor = chosenMatch.startIndex + chosenMatch.span
            lastMatchedSpokenNorm = spokenNorm
            consecutiveMissCount = 0
            bufferedMissedSpoken = null
            return snapshot()
        }

        // 3. Check if user repeated the immediately preceding matched word (ignore without regressing or penalizing)
        val bestAnySim = maxOf(singleMatch?.similarity ?: 0.0, mergeMatch?.similarity ?: 0.0)
        if (bestAnySim < MISS_THRESHOLD && isImmediateRepeat(spokenNorm)) {
            return snapshot()
        }

        // 4. Partial / ambiguous match [0.5, 0.8): keep waiting without penalizing immediately
        if (bestAnySim >= MISS_THRESHOLD) {
            bufferedMissedSpoken = spokenNorm
            return snapshot()
        }

        // 5. No match >= 0.5: increment consecutive miss counter; mark WRONG on 2nd consecutive miss
        consecutiveMissCount++
        if (consecutiveMissCount >= CONSECUTIVE_MISSES_FOR_WRONG) {
            items[cursor] = items[cursor].copy(status = WordStatus.WRONG)
            cursor++
            consecutiveMissCount = 0
            bufferedMissedSpoken = null
        } else {
            bufferedMissedSpoken = spokenNorm
        }

        return snapshot()
    }

    private fun isImmediateRepeat(spokenNorm: String): Boolean {
        val last = lastMatchedSpokenNorm
        if (last != null && similarityRaw(spokenNorm, last) >= matchThreshold) {
            return true
        }
        if (cursor > 0 && items[cursor - 1].status == WordStatus.CORRECT) {
            if (similarityRaw(spokenNorm, normalizedExpected[cursor - 1]) >= matchThreshold) {
                return true
            }
        }
        return false
    }

    private fun markSkippedBefore(targetIndex: Int) {
        for (i in cursor until targetIndex) {
            if (items[i].status == WordStatus.PENDING) {
                items[i] = items[i].copy(status = WordStatus.SKIPPED)
            }
        }
    }

    private fun findBestSingleMatch(
        spokenNorm: String,
        start: Int,
        endExclusive: Int
    ): MatchCandidate? {
        var best: MatchCandidate? = null
        for (i in start until endExclusive) {
            val sim = similarityRaw(spokenNorm, normalizedExpected[i])
            if (best == null || sim > best.similarity + 1e-6) {
                best = MatchCandidate(startIndex = i, span = 1, similarity = sim)
            }
        }
        return best
    }

    private fun findBestTwoExpectedMerge(
        spokenNorm: String,
        start: Int,
        endExclusive: Int
    ): MatchCandidate? {
        var best: MatchCandidate? = null
        for (i in start until endExclusive - 1) {
            val merged = normalizedExpected[i] + normalizedExpected[i + 1]
            val sim = similarityRaw(spokenNorm, merged)
            if (best == null || sim > best.similarity + 1e-6) {
                best = MatchCandidate(startIndex = i, span = 2, similarity = sim)
            }
        }
        return best
    }

    private fun chooseBestMatch(
        single: MatchCandidate?,
        merge: MatchCandidate?
    ): MatchCandidate? {
        if (single == null) return merge
        if (merge == null) return single
        // Prefer earlier cursor alignment when both qualify strongly, otherwise higher similarity
        val singlePasses = single.similarity >= matchThreshold
        val mergePasses = merge.similarity >= matchThreshold
        return when {
            mergePasses && !singlePasses -> merge
            singlePasses && !mergePasses -> single
            mergePasses && singlePasses -> {
                if (merge.startIndex < single.startIndex) merge
                else if (single.startIndex < merge.startIndex) single
                else if (merge.similarity > single.similarity) merge else single
            }
            else -> if (merge.similarity > single.similarity) merge else single
        }
    }

    private fun similarityRaw(normA: String, normB: String): Double {
        if (normA.isEmpty() && normB.isEmpty()) return 1.0
        val maxLen = maxOf(normA.length, normB.length)
        if (maxLen == 0) return 1.0
        val dist = ArabicNormalizer.levenshteinDistance(normA, normB)
        return (1.0 - dist.toDouble() / maxLen.toDouble()).coerceIn(0.0, 1.0)
    }

    private data class MatchCandidate(
        val startIndex: Int,
        val span: Int,
        val similarity: Double
    )

    companion object {
        const val WINDOW_SIZE = 6
        const val MATCH_THRESHOLD = 0.8
        const val MISS_THRESHOLD = 0.5
        const val CONSECUTIVE_MISSES_FOR_WRONG = 2
    }
}
