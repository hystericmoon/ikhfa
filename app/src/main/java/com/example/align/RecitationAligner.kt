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
 *   - A just-recited word that also appears ahead is read as a repeat, unless the next word confirms the jump.
 *     No word follows the last one, so a jump onto it stands if it is heard again or on [finish].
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

    private val canonicalExpected: List<String> = expectedWords
        .map { ArabicNormalizer.canonicalUthmani(it.matchWord).replace(" ", "") }

    private var cursor: Int = 0
    private var consecutiveMissCount: Int = 0
    private var bufferedMissedSpoken: SpokenForm? = null
    private var lastMatchedSpoken: SpokenForm? = null
    private var pendingJump: MatchCandidate? = null
    private var hintsUsed: Int = 0
    private var openingBismillahStep: Int = 0
    private var openingTaawwudhStep: Int = 0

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
        lastMatchedSpoken = null
        pendingJump = null
        hintsUsed = 0
        openingBismillahStep = 0
        openingTaawwudhStep = 0
        return snapshot()
    }

    /**
     * Feeds a single recognized Arabic word (or whitespace-separated phrase) into the aligner.
     */
    fun processSpokenText(rawText: String): AlignmentSnapshot {
        val rawTokens = rawText.trim().split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        val startOffset = if (cursor == 0) leadingClippedRitualCount(rawTokens) else 0
        for (i in startOffset until rawTokens.size) {
            processWord(rawTokens[i])
        }
        return snapshot()
    }

    /**
     * Call when the reciter has stopped. A held-back jump onto the last word was then the end of
     * the passage, not a repeat.
     */
    fun finish(): AlignmentSnapshot {
        pendingJump?.takeIf { it.startIndex + it.span == items.size }?.let {
            pendingJump = null
            applyJump(it)
        }
        return snapshot()
    }

    fun processWord(rawWord: String): AlignmentSnapshot {
        if (cursor >= items.size) return snapshot()

        val spokenNorm = ArabicNormalizer.normalize(rawWord).replace(" ", "")
        if (spokenNorm.isEmpty()) return snapshot()
        val spokenCanon = ArabicNormalizer.canonicalUthmani(rawWord).replace(" ", "")
        val spoken = SpokenForm(norm = spokenNorm, canon = spokenCanon)

        if (consumeOpeningRitualWord(spokenNorm)) {
            return snapshot()
        }

        confirmPendingJump(spoken)
        if (cursor >= items.size) return snapshot()

        val windowEnd = minOf(cursor + WINDOW_SIZE, items.size)

        // 1. Check 2-spoken -> 1-expected split merge (previous unmatched spoken chunk + current spoken chunk)
        val prevMissed = bufferedMissedSpoken
        if (prevMissed != null) {
            val combined = SpokenForm(
                norm = prevMissed.norm + spoken.norm,
                canon = prevMissed.canon + spoken.canon
            )
            val splitMatch = findBestSingleMatch(combined, cursor, windowEnd)
            if (splitMatch != null && splitMatch.similarity >= matchThreshold) {
                markSkippedBefore(splitMatch.startIndex)
                items[splitMatch.startIndex] = items[splitMatch.startIndex].copy(status = WordStatus.CORRECT)
                cursor = splitMatch.startIndex + 1
                lastMatchedSpoken = SpokenForm(
                    norm = normalizedExpected[splitMatch.startIndex],
                    canon = canonicalExpected[splitMatch.startIndex]
                )
                consecutiveMissCount = 0
                bufferedMissedSpoken = null
                return snapshot()
            }
            val splitCorrectionIdx = findRecentWrongMatch(combined)
            if (splitCorrectionIdx != null) {
                applySelfCorrection(
                    splitCorrectionIdx,
                    SpokenForm(
                        norm = normalizedExpected[splitCorrectionIdx],
                        canon = canonicalExpected[splitCorrectionIdx]
                    )
                )
                return snapshot()
            }
        }

        // 2. Find best single-word match and best 1-spoken -> 2-expected merge match in window [cursor, windowEnd)
        val singleMatch = findBestSingleMatch(spoken, cursor, windowEnd)
        val mergeMatch = findBestTwoExpectedMerge(spoken, cursor, windowEnd)

        val chosenMatch = chooseBestMatch(singleMatch, mergeMatch)

        if (chosenMatch != null && chosenMatch.similarity >= matchThreshold) {
            // Prefer self-correcting a recent WRONG word over jumping further ahead past cursor.
            if (chosenMatch.startIndex > cursor) {
                val correctionIdx = findRecentWrongMatch(spoken)
                if (correctionIdx != null) {
                    applySelfCorrection(correctionIdx, spoken)
                    return snapshot()
                }
            }
            // e.g. An-Nas: repeating "برب الناس" must not jump to the "الناس" of the next ayah
            if (chosenMatch.startIndex > cursor && isRecentCorrectRepeat(spoken)) {
                pendingJump = chosenMatch
                return snapshot()
            }
            markSkippedBefore(chosenMatch.startIndex)
            for (idx in chosenMatch.startIndex until chosenMatch.startIndex + chosenMatch.span) {
                items[idx] = items[idx].copy(status = WordStatus.CORRECT)
            }
            cursor = chosenMatch.startIndex + chosenMatch.span
            lastMatchedSpoken = spoken
            consecutiveMissCount = 0
            bufferedMissedSpoken = null
            return snapshot()
        }

        // 2b. Self-correction: if the user re-recites a recently marked WRONG word, clear the error
        //     and resume from the word immediately after it.
        val correctionIdx = findRecentWrongMatch(spoken)
        if (correctionIdx != null) {
            applySelfCorrection(correctionIdx, spoken)
            return snapshot()
        }

        // 3. Check if user repeated recently recited words (e.g. end of previous ayah)
        val bestAnySim = maxOf(singleMatch?.similarity ?: 0.0, mergeMatch?.similarity ?: 0.0)
        if (bestAnySim < MISS_THRESHOLD && isRecentCorrectRepeat(spoken)) {
            return snapshot()
        }

        // 4. Partial / ambiguous match [0.5, 0.8): keep waiting without penalizing immediately
        if (bestAnySim >= MISS_THRESHOLD) {
            bufferedMissedSpoken = spoken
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
            bufferedMissedSpoken = spoken
        }

        return snapshot()
    }

    /** Applies a held-back jump when [spoken] continues from its target rather than from the cursor. */
    private fun confirmPendingJump(spoken: SpokenForm) {
        val jump = pendingJump ?: return
        pendingJump = null
        val next = jump.startIndex + jump.span
        // Past the last word there is nothing to continue with, so that word again confirms it.
        val confirming = minOf(next, items.lastIndex)
        if (similarityExpectedAt(spoken, confirming) < matchThreshold ||
            similarityExpectedAt(spoken, cursor) >= matchThreshold
        ) return
        applyJump(jump)
    }

    private fun applyJump(jump: MatchCandidate) {
        val next = jump.startIndex + jump.span
        markSkippedBefore(jump.startIndex)
        for (idx in jump.startIndex until next) {
            items[idx] = items[idx].copy(status = WordStatus.CORRECT)
        }
        cursor = next
        consecutiveMissCount = 0
        bufferedMissedSpoken = null
    }

    private fun findRecentWrongMatch(spoken: SpokenForm): Int? {
        val start = maxOf(0, cursor - SELF_CORRECTION_WINDOW)
        for (i in start until cursor) {
            if (items[i].status == WordStatus.WRONG &&
                similarityExpectedAt(spoken, i) >= matchThreshold
            ) {
                return i
            }
        }
        return null
    }

    private fun applySelfCorrection(index: Int, spoken: SpokenForm) {
        items[index] = items[index].copy(status = WordStatus.CORRECT)
        cursor = index + 1
        lastMatchedSpoken = spoken
        consecutiveMissCount = 0
        bufferedMissedSpoken = null
        pendingJump = null
    }

    private fun isRecentCorrectRepeat(spoken: SpokenForm): Boolean {
        val last = lastMatchedSpoken
        if (last != null && similarityForms(spoken, last) >= matchThreshold) {
            return true
        }
        val trailStart = maxOf(0, cursor - RECENT_REPEAT_WINDOW)
        for (i in (cursor - 1) downTo trailStart) {
            if (items[i].status == WordStatus.CORRECT &&
                similarityExpectedAt(spoken, i) >= matchThreshold
            ) {
                return true
            }
        }
        return false
    }

    private fun leadingClippedRitualCount(rawTokens: List<String>): Int {
        val normTokens = rawTokens.map { ArabicNormalizer.normalize(it).replace(" ", "") }
        var offset = 0
        repeat(2) {
            val remaining = normTokens.size - offset
            val matchedLen = CLIPPED_RITUAL_PREFIXES.firstOrNull { (requiresNotBismillahStart, prefix) ->
                remaining >= prefix.size &&
                    (!requiresNotBismillahStart || normalizedExpected.firstOrNull() != BISMILLAH_SEQUENCE.first()) &&
                    !expectedStartsWith(prefix) &&
                    prefix.indices.all { j -> similarityRaw(normTokens[offset + j], prefix[j]) >= matchThreshold }
            }?.second?.size ?: 0
            if (matchedLen == 0) return offset
            offset += matchedLen
        }
        return offset
    }

    private fun expectedStartsWith(prefix: List<String>): Boolean {
        if (normalizedExpected.size < prefix.size) return false
        return prefix.indices.all { i -> similarityRaw(normalizedExpected[i], prefix[i]) >= matchThreshold }
    }

    private fun consumeOpeningRitualWord(spokenNorm: String): Boolean {
        if (cursor != 0) return false
        val firstExpected = normalizedExpected.firstOrNull()
        if (firstExpected != BISMILLAH_SEQUENCE.first() &&
            openingBismillahStep in BISMILLAH_SEQUENCE.indices &&
            similarityRaw(spokenNorm, BISMILLAH_SEQUENCE[openingBismillahStep]) >= matchThreshold
        ) {
            openingBismillahStep++
            if (openingBismillahStep >= BISMILLAH_SEQUENCE.size) openingBismillahStep = 0
            return true
        }
        openingBismillahStep = 0

        if (firstExpected != TAAWWUDH_SEQUENCE.first() &&
            firstExpected != TAAWWUDH_SEQUENCE[1] &&
            firstExpected != BISMILLAH_SEQUENCE[1]
        ) {
            val step = if (openingTaawwudhStep == 0 && spokenNorm == TAAWWUDH_SEQUENCE[1]) {
                1
            } else {
                openingTaawwudhStep
            }
            if (step in TAAWWUDH_SEQUENCE.indices &&
                similarityRaw(spokenNorm, TAAWWUDH_SEQUENCE[step]) >= matchThreshold
            ) {
                openingTaawwudhStep = step + 1
                if (openingTaawwudhStep >= TAAWWUDH_SEQUENCE.size) openingTaawwudhStep = 0
                return true
            }
        }
        openingTaawwudhStep = 0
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
        spoken: SpokenForm,
        start: Int,
        endExclusive: Int
    ): MatchCandidate? {
        var best: MatchCandidate? = null
        for (i in start until endExclusive) {
            val sim = similarityExpectedAt(spoken, i)
            if (best == null || sim > best.similarity + 1e-6) {
                best = MatchCandidate(startIndex = i, span = 1, similarity = sim)
            }
        }
        return best
    }

    private fun findBestTwoExpectedMerge(
        spoken: SpokenForm,
        start: Int,
        endExclusive: Int
    ): MatchCandidate? {
        var best: MatchCandidate? = null
        for (i in start until endExclusive - 1) {
            val merged = SpokenForm(
                norm = normalizedExpected[i] + normalizedExpected[i + 1],
                canon = canonicalExpected[i] + canonicalExpected[i + 1]
            )
            val sim = similarityForms(spoken, merged)
            if (best == null || sim > best.similarity + 1e-6) {
                best = MatchCandidate(startIndex = i, span = 2, similarity = sim)
            }
        }
        return best
    }

    private fun similarityExpectedAt(spoken: SpokenForm, index: Int): Double =
        maxOf(
            similarityRaw(spoken.norm, normalizedExpected[index]),
            similarityRaw(spoken.canon, canonicalExpected[index])
        )

    private fun similarityForms(a: SpokenForm, b: SpokenForm): Double =
        maxOf(
            similarityRaw(a.norm, b.norm),
            similarityRaw(a.canon, b.canon)
        )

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

    private data class SpokenForm(
        val norm: String,
        val canon: String
    )

    private data class MatchCandidate(
        val startIndex: Int,
        val span: Int,
        val similarity: Double
    )

    companion object {
        const val WINDOW_SIZE = 6
        const val RECENT_REPEAT_WINDOW = 4
        const val SELF_CORRECTION_WINDOW = 4
        const val MATCH_THRESHOLD = 0.8
        const val MISS_THRESHOLD = 0.5
        const val CONSECUTIVE_MISSES_FOR_WRONG = 2

        private val WHITESPACE_REGEX = Regex("\\s+")
        private val TAAWWUDH_SEQUENCE = listOf(
            "اعوذ", "بالله", "من", "الشيطان", "الرجيم"
        )
        private val BISMILLAH_SEQUENCE = listOf(
            "بسم", "الله", "الرحمن", "الرحيم"
        )
        private val CLIPPED_RITUAL_PREFIXES = listOf(
            false to TAAWWUDH_SEQUENCE,
            false to listOf("بالله", "من", "الشيطان", "الرجيم"),
            false to listOf("من", "الشيطان", "الرجيم"),
            false to listOf("الشيطان", "الرجيم"),
            true to BISMILLAH_SEQUENCE,
            true to listOf("الله", "الرحمن", "الرحيم"),
            true to listOf("الرحمن", "الرحيم")
        )
    }
}
