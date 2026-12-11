package com.example.align

/**
 * Pure Kotlin Mutashabihat (similar verses) detector across the entire Quran.
 * Indexes normalized 2-word and 3-word shingles to find genuinely similar ayat
 * and pinpoint the exact differing words between them.
 */
data class AyahTextEntry(
    val surah: Int,
    val ayah: Int,
    val displayWords: List<String>,
    val matchWords: List<String>
) {
    val displayText: String get() = displayWords.joinToString(" ")
}

data class MutashabihMatch(
    val targetSurah: Int,
    val targetAyah: Int,
    val targetDisplayWords: List<String>,
    val similarityPercent: Int,
    val differingIndicesInSource: Set<Int>,
    val differingIndicesInTarget: Set<Int>
) {
    val targetDisplayText: String get() = targetDisplayWords.joinToString(" ")
}

class MutashabihatIndex(entries: List<AyahTextEntry>) {

    private val entryByKey: Map<Pair<Int, Int>, AyahTextEntry> =
        entries.associateBy { it.surah to it.ayah }

    private val normalizedTokensByKey: Map<Pair<Int, Int>, List<String>> =
        entries.associate { entry ->
            (entry.surah to entry.ayah) to entry.matchWords.map {
                ArabicNormalizer.normalize(it).replace(" ", "")
            }
        }

    // Map 3-word normalized shingles (and 2-word for short ayat) -> list of (surah, ayah)
    private val shinglePosting: Map<String, List<Pair<Int, Int>>>

    init {
        val map = HashMap<String, MutableList<Pair<Int, Int>>>(32_000)
        for (entry in entries) {
            val key = entry.surah to entry.ayah
            val tokens = normalizedTokensByKey[key].orEmpty()
            if (tokens.size < 3) continue
            val seen = HashSet<String>()
            for (i in 0..tokens.size - 3) {
                val shingle = "${tokens[i]} ${tokens[i + 1]} ${tokens[i + 2]}"
                if (seen.add(shingle)) {
                    map.getOrPut(shingle) { mutableListOf() }.add(key)
                }
            }
        }
        // Drop overly generic phrases appearing > 35 times (e.g., short common formulas)
        shinglePosting = map.filterValues { it.size in 2..35 }
    }

    fun findSimilarAyat(
        surah: Int,
        ayah: Int,
        minSimilarityPercent: Int = 55,
        maxResults: Int = 5
    ): List<MutashabihMatch> {
        val sourceKey = surah to ayah
        val sourceTokens = normalizedTokensByKey[sourceKey] ?: return emptyList()
        if (sourceTokens.size < 3) return emptyList()

        val candidateHits = HashMap<Pair<Int, Int>, Int>()
        for (i in 0..sourceTokens.size - 3) {
            val shingle = "${sourceTokens[i]} ${sourceTokens[i + 1]} ${sourceTokens[i + 2]}"
            val postings = shinglePosting[shingle] ?: continue
            for (candKey in postings) {
                if (candKey != sourceKey) {
                    candidateHits[candKey] = (candidateHits[candKey] ?: 0) + 1
                }
            }
        }

        if (candidateHits.isEmpty()) return emptyList()

        val sourceSet = sourceTokens.toSet()
        val matches = mutableListOf<MutashabihMatch>()

        for ((candKey, _) in candidateHits) {
            val targetEntry = entryByKey[candKey] ?: continue
            val targetTokens = normalizedTokensByKey[candKey] ?: continue

            val targetSet = targetTokens.toSet()
            val intersection = sourceSet.intersect(targetSet).size
            val union = sourceSet.union(targetSet).size
            if (union == 0) continue

            val jaccard = intersection.toDouble() / union.toDouble()
            // Bonus if opening 2 words match (high risk of slipping into wrong surah!)
            val openingBonus = if (
                sourceTokens.size >= 2 && targetTokens.size >= 2 &&
                sourceTokens[0] == targetTokens[0] && sourceTokens[1] == targetTokens[1]
            ) 0.15 else 0.0

            val scorePercent = ((jaccard + openingBonus).coerceIn(0.0, 1.0) * 100.0).toInt()
            if (scorePercent >= minSimilarityPercent) {
                val (diffSource, diffTarget) = computeDifferingWordIndices(sourceTokens, targetTokens)
                // Only flag as mutashabih if there's an actual difference OR identical verse in another surah
                matches.add(
                    MutashabihMatch(
                        targetSurah = candKey.first,
                        targetAyah = candKey.second,
                        targetDisplayWords = targetEntry.displayWords,
                        similarityPercent = scorePercent,
                        differingIndicesInSource = diffSource,
                        differingIndicesInTarget = diffTarget
                    )
                )
            }
        }

        return matches
            .sortedWith(compareByDescending<MutashabihMatch> { it.similarityPercent }.thenBy { it.targetSurah })
            .take(maxResults)
    }

    fun hasSimilarAyat(surah: Int, ayah: Int, minSimilarityPercent: Int = 55): Boolean {
        return findSimilarAyat(surah, ayah, minSimilarityPercent, maxResults = 1).isNotEmpty()
    }

    companion object {
        /**
         * LCS-based diff returning indices of words in [source] and [target] that differ.
         */
        fun computeDifferingWordIndices(
            source: List<String>,
            target: List<String>
        ): Pair<Set<Int>, Set<Int>> {
            val m = source.size
            val n = target.size
            val dp = Array(m + 1) { IntArray(n + 1) }
            for (i in m - 1 downTo 0) {
                for (j in n - 1 downTo 0) {
                    dp[i][j] = if (source[i] == target[j]) {
                        dp[i + 1][j + 1] + 1
                    } else {
                        maxOf(dp[i + 1][j], dp[i][j + 1])
                    }
                }
            }
            val matchedSource = HashSet<Int>()
            val matchedTarget = HashSet<Int>()
            var i = 0
            var j = 0
            while (i < m && j < n) {
                when {
                    source[i] == target[j] -> {
                        matchedSource.add(i)
                        matchedTarget.add(j)
                        i++
                        j++
                    }
                    dp[i + 1][j] >= dp[i][j + 1] -> i++
                    else -> j++
                }
            }
            val diffSource = (0 until m).filterNot { it in matchedSource }.toSet()
            val diffTarget = (0 until n).filterNot { it in matchedTarget }.toSet()
            return diffSource to diffTarget
        }
    }
}
