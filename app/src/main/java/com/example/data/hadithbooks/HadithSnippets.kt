package com.example.data.hadithbooks

import com.example.data.hadithbooks.HadithTextNormalizer.Column

/** A window of the original text with the ranges to emphasise. */
data class HadithSnippet(
    val column: Column,
    val text: String,
    val highlights: List<IntRange>,
    /** True when it is not in the language of the UI, so it needs a label. */
    val otherLanguage: Boolean
)

object HadithSnippets {
    private const val BEFORE = 60
    private const val LENGTH = 200

    private class Hit(val column: Column, val text: String, val ranges: List<IntRange>, val words: Int)

    private fun hit(column: Column, text: String, words: List<String>): Hit {
        val ranges = ArrayList<IntRange>()
        val found = HashSet<Int>()
        val tokens = HadithTextNormalizer.tokens(text).map {
            it to listOf(it.word) + HadithTextNormalizer.alternatives(it.word, column)
        }
        // Where the last word occurs whole, words that merely start with it are not marked.
        val last = words.last()
        val wholeLast = HadithTextNormalizer.PARTICLES.mapTo(hashSetOf(last)) { last + it }
        val hasWholeLast = tokens.any { (_, forms) -> forms.any { it in wholeLast } }
        for ((token, forms) in tokens) {
            var matched = false
            words.forEachIndexed { i, word ->
                val prefix = i == words.lastIndex
                val matches: (String) -> Boolean = when {
                    !prefix -> { form -> form == word }
                    hasWholeLast -> { form -> form in wholeLast }
                    else -> { form -> form.startsWith(word) }
                }
                if (forms.any(matches)) {
                    found += i
                    matched = true
                }
            }
            if (matched) ranges += token.start until token.end
        }
        return Hit(column, text, ranges, found.size)
    }

    /**
     * The UI language when it matches as much as any other, else the language where the words are.
     * With nothing to highlight it is the start of the UI language, or English where that is missing.
     */
    fun of(entry: HadithEntry, words: List<String>, indonesianUi: Boolean): HadithSnippet? {
        val ui = if (indonesianUi) Column.INDONESIAN else Column.ENGLISH
        val order = listOf(ui, Column.ENGLISH, Column.INDONESIAN, Column.ARABIC).distinct()
        val texts = order.mapNotNull { column ->
            val text = when (column) {
                Column.ARABIC -> entry.arabic
                Column.ENGLISH -> entry.english
                Column.INDONESIAN -> entry.indonesian
            }
            text?.let { column to it }
        }
        if (texts.isEmpty()) return null
        var best: Hit? = null
        if (words.isNotEmpty()) {
            for ((column, text) in texts) {
                val hit = hit(column, text, words)
                if (hit.words > (best?.words ?: 0)) best = hit
                if (best?.words == words.size) break
            }
        }
        val chosen = best ?: Hit(texts.first().first, texts.first().second, emptyList(), 0)
        return window(chosen, ui)
    }

    private fun window(hit: Hit, ui: Column): HadithSnippet {
        val text = hit.text
        val first = hit.ranges.firstOrNull()?.first ?: 0
        var start = (first - BEFORE).coerceAtLeast(0)
        if (start > 0) start = text.indexOf(' ', start).takeIf { it in start until first }?.plus(1) ?: start
        var end = (start + LENGTH).coerceAtMost(text.length)
        if (end < text.length) end = text.lastIndexOf(' ', end).takeIf { it > first + 10 } ?: end
        val lead = if (start > 0) "…" else ""
        val tail = if (end < text.length) "…" else ""
        val shift = lead.length - start
        return HadithSnippet(
            column = hit.column,
            text = lead + text.substring(start, end) + tail,
            highlights = hit.ranges.filter { it.first >= start && it.last < end }
                .map { (it.first + shift)..(it.last + shift) },
            otherLanguage = hit.column != ui
        )
    }
}
