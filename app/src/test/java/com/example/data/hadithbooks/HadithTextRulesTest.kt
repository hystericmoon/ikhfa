package com.example.data.hadithbooks

import com.example.data.hadithbooks.HadithTextNormalizer.Column
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HadithTextRulesTest {

    private fun fold(s: String) = HadithTextNormalizer.fold(s)

    @Test
    fun `arabic loses marks and unifies letter forms but keeps word boundaries`() {
        assertEquals("نمونه اولي", fold("نَمُوْنَةٌ\u200F أُولَىٰ"))
        assertEquals("ا ا ا ا", fold("أ إ آ ٱ"))
        assertEquals("كلمه ثانيه", fold("كلمـــة،ثانية"))
        assertEquals("كلمه ثانيه", fold("كلمة\nثانية"))
    }

    @Test
    fun `latin drops apostrophes brackets and diacritics`() {
        assertEquals("quran", fold("Qur'an"))
        assertEquals("quran", fold("Qur\u2019an"))
        assertEquals("umar said", fold("[Umar] said:"))
        assertEquals("salah hadith", fold("Ṣalāh ḥadīth"))
        assertEquals("an nasai 12", fold("an-Nasa'i ١٢"))
    }

    @Test
    fun `every variant group member finds the others`() {
        for (group in HadithTextNormalizer.VARIANT_GROUPS) {
            for (word in group) {
                val indexed = HadithTextNormalizer.indexText(word, Column.ENGLISH).split(' ')
                assertTrue("$word -> $indexed", indexed.containsAll(group))
            }
        }
    }

    @Test
    fun `variants are whole words, with or without an attached particle`() {
        assertEquals("shalatan", HadithTextNormalizer.indexText("shalatan", Column.ENGLISH))
        val indexed = HadithTextNormalizer.indexText("shalatnya doanya salahnya", Column.INDONESIAN).split(' ')
        assertTrue(indexed.containsAll(listOf("sholatnya", "solatnya")))
        assertFalse("duanya means both", "duanya" in indexed)
        assertFalse("salahnya means its fault", "shalatan" in indexed || indexed.count { it == "shalatnya" } > 1)
    }

    @Test
    fun `every occurrence counts for every spelling`() {
        val indexed = HadithTextNormalizer.indexText("zakat zakat", Column.ENGLISH).split(' ')
        assertEquals(2, indexed.count { it == "zakah" })
    }

    @Test
    fun `indonesian salah and dua are ordinary words`() {
        assertEquals("salah satu dari dua", HadithTextNormalizer.indexText("Salah satu dari dua", Column.INDONESIAN))
        val prayer = HadithTextNormalizer.indexText("shalat dan doa", Column.INDONESIAN).split(' ')
        assertTrue(prayer.containsAll(listOf("sholat", "solat", "salat")))
        assertFalse("salah" in prayer)
        assertFalse("dua" in prayer)
    }

    @Test
    fun `arabic index adds the word without its proclitic`() {
        assertEquals("النمونه", HadithTextNormalizer.withoutProclitic("بالنمونه"))
        assertEquals("النمونه", HadithTextNormalizer.withoutProclitic("والنمونه"))
        assertEquals("النمونه", HadithTextNormalizer.withoutProclitic("للنمونه"))
        assertNull(HadithTextNormalizer.withoutProclitic("نمونه"))
        assertEquals("بالنمونه النمونه", HadithTextNormalizer.indexText("بِالنَّمُونَةِ", Column.ARABIC))
    }

    @Test
    fun `tokens point back into the original text`() {
        val original = "The [Qur'an], بِالنَّمُ"
        val ranges = HadithTextNormalizer.tokens(original).map { original.substring(it.start, it.end) }
        assertEquals(listOf("The", "Qur'an", "بِالنَّمُ"), ranges)
    }

    @Test
    fun `citations and aliases are recognised`() {
        fun number(input: String) = HadithQueryParser.parse(input) as HadithQuery.Number
        val expected = mapOf(
            "bukhari 52" to ("bukhari" to "52"), "Bukhori 52" to ("bukhari" to "52"),
            "muslim 1599" to ("muslim" to "1599"), "HR. Muslim no. 1599" to ("muslim" to "1599"),
            "H.R. Muslim No 1599" to ("muslim" to "1599"), "tirmizi 2516" to ("tirmidhi" to "2516"),
            "HR. Tirmidzi no. 2516" to ("tirmidhi" to "2516"), "turmudzi 1" to ("tirmidhi" to "1"),
            "ibnu majah 224" to ("ibnmajah" to "224"), "Ibn Majah 224" to ("ibnmajah" to "224"),
            "abu daud 1" to ("abudawud" to "1"), "abu dawud hadith 1" to ("abudawud" to "1"),
            "abudawud1" to ("abudawud" to "1"), "an-Nasa'i 5711" to ("nasai" to "5711"),
            "nasai 5711" to ("nasai" to "5711"), "muslim 1599a" to ("muslim" to "1599a"),
            "bukhari 402.2" to ("bukhari" to "402.2")
        )
        expected.forEach { (input, result) ->
            assertEquals(input, HadithQuery.Number(result.first, result.second), number(input))
        }
        assertEquals(HadithQuery.Number(null, "52"), number("52"))
        assertEquals(HadithQuery.Number(null, "52"), number("no. 52"))
        assertEquals(HadithQuery.Number(null, "7"), number("٧"))
    }

    @Test
    fun `hostile input cannot reach fts as syntax`() {
        val hostile = listOf(
            "\"one\" OR two", "a* -b : (c) NEAR/3", "col:word", "x'; DROP TABLE hadith; --", "((((", "\"\"\"", "* - :"
        )
        for (input in hostile) {
            val query = HadithQueryParser.parse(input)
            if (query is HadithQuery.Text) {
                assertTrue(input, query.words.all { w -> w.all(Char::isLetterOrDigit) && w == w.lowercase() })
                assertTrue(input, query.match.matches(Regex("[^\"():*\\-]+\\*")))
            }
        }
        assertEquals(HadithQuery.None, HadithQueryParser.parse("* - : ("))
        assertEquals(HadithQuery.None, HadithQueryParser.parse("a"))
        assertEquals(HadithQuery.None, HadithQueryParser.parse("   "))
        assertEquals(HadithQuery.Text(listOf("2", "255")), HadithQueryParser.parse("2:255"))
        assertEquals(12, (HadithQueryParser.parse("word ".repeat(500)) as HadithQuery.Text).words.size)
    }

    @Test
    fun `citation numbers are formatted as cited`() {
        assertEquals("52", HadithCitations.number("52.0"))
        assertEquals("402.2", HadithCitations.number("402.2"))
        assertEquals("100", HadithCitations.number("100"))
        assertEquals("1599", HadithCitations.muslim("1599"))
        assertEquals("8a", HadithCitations.muslim("8.01"))
        assertEquals("1599b", HadithCitations.muslim("1599.02"))
        assertEquals("8z", HadithCitations.muslim("8.26"))
        assertEquals("8aa", HadithCitations.muslim("8.27"))
        assertEquals("8j", HadithCitations.muslim("8.1"))
        assertEquals(1599, HadithCitations.integerPart("1599b"))
    }

    @Test
    fun `shown grade prefers al-albani and weakness is detected`() {
        val grades = listOf(HadithGrade("Sample One", "Sahih"), HadithGrade("Al-Albani", "Daif"))
        assertEquals("Daif", grades.shownGrade()?.grade)
        assertEquals("Sahih", grades.take(1).shownGrade()?.grade)
        assertNull(listOf(HadithGrade("Al-Albani", "-")).shownGrade())
        listOf("Daif", "Da'if", "Very Daif Isnaad", "Maudu", "Mawdu", "Munkar").forEach {
            assertTrue(it, HadithGrade("x", it).isWeak)
        }
        listOf("Sahih", "Hasan Sahih", "Sahih Isnaad Mursal").forEach { assertFalse(it, HadithGrade("x", it).isWeak) }
    }

    @Test
    fun `catalog carries the pinned manifest`() {
        assertEquals(6, HadithBooksCatalog.books.size)
        HadithBooksCatalog.books.forEach { book ->
            assertEquals(listOf("ara", "eng", "ind"), book.files.map { it.language })
            assertTrue(book.files.all { it.sha256.matches(Regex("[0-9a-f]{64}")) && it.bytes > 0 })
        }
        assertTrue(HadithBooksCatalog.url(HadithBooksCatalog.books[0], HadithBooksCatalog.books[0].files[0])
            .endsWith("@${HadithBooksCatalog.VERSION}/editions/ara-bukhari.min.json"))
    }
}
