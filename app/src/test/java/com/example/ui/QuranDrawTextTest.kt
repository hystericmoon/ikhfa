package com.example.ui

import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.QuranScriptFormatter
import com.example.data.ScriptStyle
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.quranDrawText
import com.example.ui.components.quranSampleDrawText
import com.example.ui.theme.TajweedColors
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmiriQuranFontFamily
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranDrawTextTest {

    private val hafs = ArabicFontOption.KFGQPC_HAFS

    /** Every code point the draw map touches, in one string. */
    private val problem = "\u0628\u0652\u0648\u06DF\u0646\u06EB\u06E1\u06EC"

    @Test
    fun `maps exactly the King Fahd differences, simultaneously and without changing length`() {
        val drawn = quranDrawText(problem, hafs).text
        assertEquals("\u0628\u06E1\u0648\u0652\u0646\u06EC\u06E1\u06EC", drawn)
        assertEquals(problem.length, drawn.length)
    }

    @Test
    fun `tanween becomes a single vowel mark only before the small iqlab meem`() {
        val iqlab = "\u062F\u064B\u06E2 \u0645\u064C\u06E2 \u0631\u064D\u06ED"
        assertEquals("\u062F\u064E\u06E2 \u0645\u064F\u06E2 \u0631\u0650\u06ED", quranDrawText(iqlab, hafs).text)
        val plain = "\u062F\u064B\u0645\u064C\u0631\u064D"
        assertEquals(plain, quranDrawText(plain, hafs).text)
    }

    @Test
    fun `other fonts are untouched`() {
        val indopak = ArabicFontOption.INDOPAK_NASTALIQ
        ArabicFontOption.entries.filter { it != hafs && it != indopak }.forEach { font ->
            val drawn = quranDrawText("$problem \u0635\u06E3", font)
            assertEquals("$font", "$problem \u0635\u06E3", drawn.text)
            assertTrue(drawn.spanStyles.isEmpty())
        }
    }

    @Test
    fun `a word with the small low seen keeps its text and is drawn in a font that has it`() {
        val drawn = quranDrawText("\u0628\u0652 \u0635\u06E3\u0652 \u0628\u0652", hafs)
        assertEquals("\u0628\u06E1 \u0635\u06E3\u0652 \u0628\u06E1", drawn.text)
        val span = drawn.spanStyles.single()
        assertEquals(3 to 6, span.start to span.end)
        assertEquals(AmiriQuranFontFamily, span.item.fontFamily)
    }

    @Test
    fun `no script style draws a silent letter's circle as a sukun`() {
        val word = "\u0643\u064E\u0641\u064E\u0631\u064F\u0648\u0627\u06DF"
        ScriptStyle.entries.forEach { style ->
            assertTrue("$style", '\u0652' !in QuranScriptFormatter.formatWord(word, style))
        }
    }

    @Test
    fun `tajweed spans are analysed on the original text and keep their offsets`() {
        val colors = TajweedColors(Color.Red, Color.Green, Color.Blue, Color.Cyan, Color.Magenta)
        val word = "\u064A\u064E\u0642\u0652\u0637\u064E\u0639\u064F\u0648\u0646\u064E"
        val original = buildTajweedAnnotatedString(word, enabled = true, colors = colors)
        val drawn = buildTajweedAnnotatedString(word, enabled = true, colors = colors, font = hafs)

        assertTrue(original.spanStyles.isNotEmpty())
        assertEquals(original.spanStyles, drawn.spanStyles)
        assertEquals(quranDrawText(word, hafs).text, drawn.text)
    }

    @Test
    fun `ayah marker drops the ornament only for the font whose digits carry it`() {
        assertEquals("\u0662\u0668\u0666", formatArabicAyahMarker(286, font = hafs))
        ArabicFontOption.entries.filter { it != hafs }.forEach { font ->
            assertEquals("\u06DD\u0662\u0668\u0666", formatArabicAyahMarker(286, font = font))
        }
        assertEquals("\u06DD\u0662\u0668\u0666", formatArabicAyahMarker(286))
        assertEquals("(286)", formatArabicAyahMarker(286, AyahNumberStyle.WESTERN, hafs))
    }

    @Test
    fun `sample lines lose their inline ornament with the Hafs font only`() {
        val sample = "\u0628\u0652 \u06DD\u0661"
        assertEquals("\u0628\u06E1 \u0661", quranSampleDrawText(sample, hafs).text)
        assertEquals(sample, quranSampleDrawText(sample, ArabicFontOption.INDOPAK_NASTALIQ).text)
    }

    @Test
    fun `IndoPak Nastaliq swaps small waw and small yeh without changing length`() {
        val indopak = ArabicFontOption.INDOPAK_NASTALIQ
        val rabbi = "\u0631\u0651\u064E\u0628\u0651\u0650\u0647\u0650\u06E6" // رَّبِّهِۦ (2:37)
        val innahu = "\u0625\u0650\u0646\u0651\u064E\u0647\u064F\u06E5" // إِنَّهُۥ (2:37)

        val drawnRabbi = quranDrawText(rabbi, indopak).text
        val drawnInnahu = quranDrawText(innahu, indopak).text

        assertEquals("\u0631\u0651\u064E\u0628\u0651\u0650\u0647\u0650\u0656", drawnRabbi)
        assertEquals("\u0625\u0650\u0646\u0651\u064E\u0647\u064F\u0657", drawnInnahu)
        assertEquals(rabbi.length, drawnRabbi.length)
        assertEquals(innahu.length, drawnInnahu.length)

        val colors = TajweedColors(Color.Red, Color.Green, Color.Blue, Color.Cyan, Color.Magenta)
        val originalSpans = buildTajweedAnnotatedString(innahu, enabled = true, colors = colors)
        val drawnSpans = buildTajweedAnnotatedString(innahu, enabled = true, colors = colors, font = indopak)
        assertEquals(originalSpans.spanStyles, drawnSpans.spanStyles)
        assertEquals(drawnInnahu, drawnSpans.text)

        ArabicFontOption.entries.filter { it != indopak }.forEach { font ->
            assertEquals("$font", rabbi, quranDrawText(rabbi, font).text)
            assertEquals("$font", innahu, quranDrawText(innahu, font).text)
        }
    }

    @Test
    fun `IndoPak Nastaliq hides U+06E0 via U+06DF and falls back to Amiri Quran for the four rare marks`() {
        val indopak = ArabicFontOption.INDOPAK_NASTALIQ
        val ana = "\u0623\u064E\u0646\u064E\u0627\u06E0" // أَنَا۠ (2:258)
        val majreha = "\u0645\u064E\u062C\u0652\u0631\u06EA\u0649\u0670\u0647\u064E\u0627" // 11:41
        val tamanna = "\u062A\u064E\u0623\u0652\u0645\u064E\u06EB\u0646\u0651\u064E\u0627" // 12:11
        val aajami = "\u0621\u064E\u0627\u06EC\u0639\u0652\u062C\u064E\u0645\u0650\u0649\u0651\u064C" // 41:44
        val musaytirun = "\u0671\u0644\u0652\u0645\u064F\u0635\u06E3\u064E\u064A\u0652\u0637\u0650\u0631\u064F\u0648\u0646\u064E" // 52:37

        val drawnAna = quranDrawText(ana, indopak)
        assertEquals("\u0623\u064E\u0646\u064E\u0627\u06DF", drawnAna.text)
        assertEquals(ana.length, drawnAna.text.length)
        assertTrue(drawnAna.spanStyles.isEmpty())

        listOf(majreha, tamanna, aajami, musaytirun).forEach { word ->
            val drawn = quranDrawText(word, indopak)
            assertEquals(word, drawn.text)
            val span = drawn.spanStyles.single()
            assertEquals(0 to word.length, span.start to span.end)
            assertEquals(AmiriQuranFontFamily, span.item.fontFamily)
        }

        val mixed = "$ana $musaytirun"
        val drawnMixed = quranDrawText(mixed, indopak)
        assertEquals("\u0623\u064E\u0646\u064E\u0627\u06DF $musaytirun", drawnMixed.text)
        val mixedSpan = drawnMixed.spanStyles.single()
        assertEquals(ana.length + 1 to mixed.length, mixedSpan.start to mixedSpan.end)
        assertEquals(AmiriQuranFontFamily, mixedSpan.item.fontFamily)

        ArabicFontOption.entries.filter { it != hafs && it != indopak }.forEach { font ->
            listOf(ana, majreha, tamanna, aajami, musaytirun).forEach { word ->
                val drawn = quranDrawText(word, font)
                assertEquals("$font", word, drawn.text)
                assertTrue("$font", drawn.spanStyles.isEmpty())
            }
        }
    }

    @Test
    fun `whole bundled Uthmani text leaves no small waw or small yeh in IndoPak Nastaliq`() {
        val indopak = ArabicFontOption.INDOPAK_NASTALIQ
        val json = RuntimeEnvironment.getApplication().assets.open("quran_ayat.json")
            .bufferedReader().use { it.readText() }
        val ayat = JSONArray(json)
        assertEquals(6236, ayat.length())

        var smallWaw = 0
        var smallYeh = 0
        var rectZero = 0
        val leftovers = mutableListOf<String>()
        val fallbackRefs = mutableListOf<String>()
        for (i in 0 until ayat.length()) {
            val ayah = ayat.getJSONObject(i)
            val words = ayah.getJSONArray("displayWords")
            for (w in 0 until words.length()) {
                val word = words.getString(w)
                val drawn = quranDrawText(word, indopak)
                assertEquals(word.length, drawn.text.length)
                smallWaw += word.count { it == '\u06E5' }
                smallYeh += word.count { it == '\u06E6' }
                rectZero += word.count { it == '\u06E0' }
                if ('\u06E5' in drawn.text || '\u06E6' in drawn.text || '\u06E0' in drawn.text) {
                    leftovers += "${ayah.getInt("surah")}:${ayah.getInt("ayah")} $word"
                }
                if (drawn.spanStyles.any { it.item.fontFamily == AmiriQuranFontFamily }) {
                    fallbackRefs += "${ayah.getInt("surah")}:${ayah.getInt("ayah")}"
                }
            }
        }
        assertTrue(smallWaw > 0)
        assertTrue(smallYeh > 0)
        assertTrue(rectZero > 0)
        assertEquals(emptyList<String>(), leftovers)
        assertEquals(listOf("11:41", "12:11", "41:44", "52:37"), fallbackRefs)
    }

    @Test
    fun `whole bundled Uthmani text leaves no placeholder code point`() {
        val json = RuntimeEnvironment.getApplication().assets.open("quran_ayat.json")
            .bufferedReader().use { it.readText() }
        val ayat = JSONArray(json)
        assertEquals(6236, ayat.length())

        val placeholders = setOf('\u06DF', '\u06E3', '\u06EB')
        val leftovers = mutableListOf<String>()
        val lowSeen = mutableListOf<String>()
        var silentCircles = 0
        for (i in 0 until ayat.length()) {
            val ayah = ayat.getJSONObject(i)
            val words = ayah.getJSONArray("displayWords")
            for (w in 0 until words.length()) {
                val word = words.getString(w)
                val drawn = quranDrawText(word, hafs).text
                if ('\u06E3' in word) {
                    lowSeen += "${ayah.getInt("surah")}:${ayah.getInt("ayah")}"
                    continue
                }
                assertEquals(word.length, drawn.length)
                silentCircles += word.count { it == '\u06DF' }
                // A circle may only be drawn where the source marks a silent letter.
                word.indices.forEach { c -> assertEquals(word[c] == '\u06DF', drawn[c] == '\u0652') }
                drawn.filter { it in placeholders }.forEach { ch ->
                    leftovers += "${ayah.getInt("surah")}:${ayah.getInt("ayah")} U+%04X".format(ch.code)
                }
            }
        }
        assertTrue(silentCircles > 0)
        assertEquals(emptyList<String>(), leftovers)
        assertEquals(listOf("52:37"), lowSeen)
    }
}
