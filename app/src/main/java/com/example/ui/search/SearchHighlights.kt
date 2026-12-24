package com.example.ui.search

import com.example.align.ArabicNormalizer
import com.example.data.hadithbooks.HadithTextNormalizer

/**
 * Where a search query shows in a result's text. Pure, and built to under-mark rather than mark
 * something the search did not count: several words are one phrase, as in the search itself.
 */
object SearchHighlights {

    private val VERSE_REFERENCE = Regex("^(\\d{1,3})[:\\s](\\d{1,3})$")
    private val WORD = Regex("\\S+")
    private const val EXCERPT_LEAD = 60

    fun isVerseReference(query: String): Boolean = VERSE_REFERENCE.matches(query.trim())

    /**
     * Ranges of [text] to mark. Latin words match from the start of a word, the last one as a
     * prefix. Arabic ignores diacritics and letter forms, and may sit inside a word (after an
     * attached article or preposition), which is how the search counts it.
     */
    fun ranges(text: String, query: String): List<IntRange> {
        if (text.isEmpty() || isVerseReference(query)) return emptyList()
        val words = HadithTextNormalizer.words(query)
        if (words.isEmpty()) return emptyList()
        val tokens = HadithTextNormalizer.tokens(text)
        val found = ArrayList<IntRange>()
        if (words.any { word -> word.any { it in '\u0621'..'\u064A' } }) {
            substringTokens(tokens.map { it.word }, words.joinToString(" "))
                .forEach { found += tokens[it.first].start until tokens[it.last].end }
        } else {
            for (i in 0..tokens.size - words.size) {
                val matches = words.indices.all { j ->
                    val word = tokens[i + j].word
                    if (j == words.lastIndex) word.startsWith(words[j]) else word == words[j]
                }
                if (matches) found += tokens[i].start until tokens[i + words.size - 1].end
            }
        }
        return merged(found)
    }

    /**
     * Ranges in [drawn] Quran text. The drawn spelling differs from the searched one, so the match
     * is found in [matchWords] and carried across by word position. Empty if the counts differ.
     */
    fun quranRanges(matchWords: List<String>, drawn: String, query: String): List<IntRange> {
        if (isVerseReference(query)) return emptyList()
        val needle = ArabicNormalizer.normalize(query.trim())
        if (needle.isEmpty()) return emptyList()
        // Pause and section marks standing alone are not words.
        val shown = WORD.findAll(drawn)
            .filter { match -> match.value.any { it in '\u0621'..'\u064A' || it == '\u0671' } }
            .map { it.range }
            .toList()
        if (shown.size != matchWords.size) return emptyList()
        return substringTokens(matchWords.map { ArabicNormalizer.normalize(it) }, needle)
            .flatMap { it.toList() }
            .distinct()
            .map { shown[it] }
    }

    /** The first and last index of the words each occurrence of [needle] touches. */
    private fun substringTokens(words: List<String>, needle: String): List<IntRange> {
        val joined = StringBuilder()
        val owner = ArrayList<Int>()
        words.forEachIndexed { index, word ->
            if (word.isEmpty()) return@forEachIndexed
            if (joined.isNotEmpty()) {
                joined.append(' ')
                owner.add(index)
            }
            joined.append(word)
            repeat(word.length) { owner.add(index) }
        }
        val out = ArrayList<IntRange>()
        var at = joined.indexOf(needle)
        while (at >= 0) {
            out += owner[at]..owner[at + needle.length - 1]
            at = joined.indexOf(needle, at + 1)
        }
        return out
    }

    private fun merged(ranges: List<IntRange>): List<IntRange> {
        val out = ArrayList<IntRange>()
        for (range in ranges.sortedBy { it.first }) {
            val last = out.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                out[out.lastIndex] = last.first..maxOf(last.last, range.last)
            } else {
                out += range
            }
        }
        return out
    }

    /**
     * A long text starting shortly before its first match, so a clipped preview still shows it.
     * Returns the text and the ranges moved to fit.
     */
    fun excerpt(text: String, ranges: List<IntRange>): Pair<String, List<IntRange>> {
        val first = ranges.firstOrNull()?.first ?: return text to ranges
        if (first <= EXCERPT_LEAD * 2) return text to ranges
        val from = first - EXCERPT_LEAD
        val start = text.indexOf(' ', from).takeIf { it in from until first }?.plus(1) ?: from
        val shift = 1 - start
        return ("…" + text.substring(start)) to ranges.filter { it.first >= start }
            .map { (it.first + shift)..(it.last + shift) }
    }
}
