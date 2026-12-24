package com.example.ui

import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.ScriptStyle
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.quranDrawText
import com.example.ui.components.quranSampleDrawText
import com.example.ui.theme.TajweedColors
import androidx.compose.ui.graphics.Color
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
    private val mappedStyles = listOf(ScriptStyle.UTHMANI, ScriptStyle.SHEMERLY, ScriptStyle.TAJWEED)

    /** Every code point the draw map touches, in one string. */
    private val problem = "\u0628\u0652\u0648\u06DF\u0646\u06EB\u0635\u06E3\u06E1\u06EC"

    @Test
    fun `maps exactly the King Fahd differences, simultaneously and without changing length`() {
        mappedStyles.forEach { style ->
            val drawn = quranDrawText(problem, hafs, style)
            assertEquals("\u0628\u06E1\u0648\u0652\u0646\u06EC\u0635\u06E3\u06E1\u06EC", drawn)
            assertEquals(problem.length, drawn.length)
        }
    }

    @Test
    fun `other fonts and script styles are untouched`() {
        ArabicFontOption.entries.forEach { font ->
            ScriptStyle.entries.forEach { style ->
                if (font != hafs || style !in mappedStyles) {
                    assertEquals("$font $style", problem, quranDrawText(problem, font, style))
                }
            }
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
        assertEquals(quranDrawText(word, hafs, ScriptStyle.UTHMANI), drawn.text)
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
        assertEquals("\u0628\u06E1 \u0661", quranSampleDrawText(sample, hafs, ScriptStyle.UTHMANI))
        assertEquals(sample, quranSampleDrawText(sample, ArabicFontOption.INDOPAK_NASTALIQ, ScriptStyle.INDO_PAK))
    }

    @Test
    fun `whole bundled Uthmani text leaves no placeholder code point except U+06E3`() {
        val json = RuntimeEnvironment.getApplication().assets.open("quran_ayat.json")
            .bufferedReader().use { it.readText() }
        val ayat = JSONArray(json)
        assertEquals(6236, ayat.length())

        val placeholders = setOf('\u06DF', '\u06E3', '\u06EB')
        val leftovers = mutableListOf<String>()
        var silentCircles = 0
        for (i in 0 until ayat.length()) {
            val ayah = ayat.getJSONObject(i)
            val words = ayah.getJSONArray("displayWords")
            for (w in 0 until words.length()) {
                val word = words.getString(w)
                val drawn = quranDrawText(word, hafs, ScriptStyle.UTHMANI)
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
        assertEquals(listOf("52:37 U+06E3"), leftovers)
    }
}
