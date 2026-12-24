package com.example.ui.search

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchHighlightsTest {

    private fun marked(text: String, query: String) =
        SearchHighlights.ranges(text, query).map { text.substring(it.first, it.last + 1) }

    @Test
    fun `english words match from their start, ignoring case`() {
        assertEquals(listOf("Patience", "patience"), marked("Patience is light; have patience.", "PATIENCE"))
        assertEquals(listOf("patient"), marked("Allah is with the patient.", "pati"))
        assertEquals(emptyList<String>(), marked("Allah is with the patient.", "tient"))
    }

    @Test
    fun `indonesian words are matched`() {
        assertEquals(listOf("Kesabaran"), marked("Kesabaran itu indah.", "kesabaran"))
        assertEquals(listOf("sabar"), marked("Mintalah dengan sabar dan shalat.", "sab"))
    }

    @Test
    fun `several words are one phrase with the last as a prefix`() {
        assertEquals(listOf("seek help"), marked("O you who believe, seek help through patience.", "seek hel"))
        assertEquals(emptyList<String>(), marked("seek nothing but help", "seek help"))
        assertEquals("the earlier words must be whole", emptyList<String>(), marked("seeking help", "seek help"))
    }

    @Test
    fun `arabic ignores diacritics and letter forms`() {
        val text = "إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ"
        assertEquals(listOf("ٱللَّهَ"), marked(text, "الله"))
        assertEquals(listOf("إِنَّ"), marked(text, "ان"))
        assertEquals("inside a word, after the article", listOf("ٱلصَّٰبِرِينَ"), marked(text, "صبر"))
        assertEquals(listOf("رَحْمَةً"), marked("رَحْمَةً مِنَّا", "رحمه"))
    }

    @Test
    fun `verse references, blank queries and misses mark nothing`() {
        assertEquals(emptyList<String>(), marked("Verse 2 255 of 2:255", "2:255"))
        assertEquals(emptyList<String>(), marked("2 255", "2 255"))
        assertEquals(emptyList<String>(), marked("patience", "   "))
        assertEquals(emptyList<String>(), marked("patience", "gratitude"))
        assertEquals(emptyList<String>(), marked("patience", "صبر"))
    }

    @Test
    fun `quran matches are carried to the drawn words by position`() {
        // Drawn and searched spellings differ; a pause mark stands on its own.
        val drawn = "وَأَقِيمُوا۟ ٱلصَّلَوٰةَ ۖ وَءَاتُوا۟"
        val searched = listOf("واقيموا", "الصلاه", "واتوا")
        fun words(query: String) =
            SearchHighlights.quranRanges(searched, drawn, query).map { drawn.substring(it.first, it.last + 1) }
        assertEquals(listOf("ٱلصَّلَوٰةَ"), words("الصلاة"))
        assertEquals(listOf("وَأَقِيمُوا۟", "ٱلصَّلَوٰةَ"), words("واقيموا الصلاة"))
        assertEquals(emptyList<String>(), words("prayer"))
        assertEquals(emptyList<String>(), words("2:43"))
    }

    @Test
    fun `nothing is marked when the word counts differ`() {
        assertEquals(emptyList<IntRange>(), SearchHighlights.quranRanges(listOf("الله"), "ٱللَّهُ أَحَدٌ", "الله"))
    }

    @Test
    fun `a long text is cut to start near its first match`() {
        val text = "word ".repeat(60) + "patience at last"
        val (shown, ranges) = SearchHighlights.excerpt(text, SearchHighlights.ranges(text, "patience"))
        assertEquals("patience", shown.substring(ranges.single().first, ranges.single().last + 1))
        assertEquals('…', shown.first())
        assertEquals(true, shown.length < 100)
    }
}
