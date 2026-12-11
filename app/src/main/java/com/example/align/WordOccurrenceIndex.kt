package com.example.align

/**
 * Pure Kotlin cross-verse Quranic word occurrence finder.
 * Zero android.* imports — fully testable on the JVM.
 */
data class WordOccurrenceHit(
    val surah: Int,
    val ayah: Int,
    val wordIndex: Int,
    val displayWords: List<String>
)

data class WordOccurrenceResult(
    val normalizedTarget: String,
    val totalOccurrences: Int,
    val hits: List<WordOccurrenceHit>
)

object WordOccurrenceIndex {

    /**
     * Finds every occurrence of [rawArabicWord] across the provided [corpus] of ayat
     * using diacritic-insensitive [ArabicNormalizer.normalize] matching.
     *
     * @param excludeSurah Optional current surah to exclude the exact tapped ayah (or keep in total count).
     * @param excludeAyah Optional current ayah to exclude from [hits] while still counting in [totalOccurrences].
     * @param maxHits Maximum number of verse hits to return for snappy UI rendering.
     */
    fun findOccurrences(
        rawArabicWord: String,
        corpus: List<AyahTextEntry>,
        excludeSurah: Int? = null,
        excludeAyah: Int? = null,
        maxHits: Int = 40
    ): WordOccurrenceResult {
        val target = ArabicNormalizer.normalize(rawArabicWord)
        if (target.isEmpty()) {
            return WordOccurrenceResult(normalizedTarget = "", totalOccurrences = 0, hits = emptyList())
        }

        var totalCount = 0
        val hits = mutableListOf<WordOccurrenceHit>()

        for (entry in corpus) {
            var matchedIndexInAyah = -1
            for (idx in entry.matchWords.indices) {
                val normalizedWord = ArabicNormalizer.normalize(entry.matchWords[idx])
                if (normalizedWord == target) {
                    totalCount++
                    if (matchedIndexInAyah < 0) {
                        matchedIndexInAyah = idx
                    }
                }
            }
            if (matchedIndexInAyah >= 0) {
                val isSelf = excludeSurah != null && excludeAyah != null &&
                    entry.surah == excludeSurah && entry.ayah == excludeAyah
                if (!isSelf && hits.size < maxHits) {
                    hits.add(
                        WordOccurrenceHit(
                            surah = entry.surah,
                            ayah = entry.ayah,
                            wordIndex = matchedIndexInAyah,
                            displayWords = entry.displayWords
                        )
                    )
                }
            }
        }

        return WordOccurrenceResult(
            normalizedTarget = target,
            totalOccurrences = totalCount,
            hits = hits
        )
    }
}
