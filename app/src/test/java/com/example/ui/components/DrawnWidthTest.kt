package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.example.data.ArabicFontOption
import com.example.ui.theme.TajweedColors
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A tajweed colour must not push part of a Quran word outside the room the word is given. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DrawnWidthTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val colors = TajweedColors(Color.Red, Color.Green, Color.Blue, Color.Magenta, Color.Cyan)
    private val measurer = TextMeasurer(createFontFamilyResolver(context), Density(1f), LayoutDirection.Rtl, 0)
    private val rahman = "\u0671\u0644\u0631\u0651\u064E\u062D\u0652\u0645\u064E\u0670\u0646\u0650"

    private fun quranWords(): Set<String> {
        val ayat = JSONArray(context.assets.open("quran_ayat.json").bufferedReader().readText())
        return buildSet {
            for (i in 0 until ayat.length()) {
                val words = ayat.getJSONObject(i).getJSONArray("displayWords")
                for (j in 0 until words.length()) add(words.getString(j))
            }
        }
    }

    private fun style(font: ArabicFontOption) = TextStyle(
        fontFamily = resolveArabicFontFamily(font), fontSize = SIZE.sp, color = Color.Black, localeList = LocaleList("ar")
    )

    private fun measure(text: AnnotatedString, font: ArabicFontOption): TextLayoutResult =
        measurer.measure(text, style(font), softWrap = false, maxLines = 1)

    private val bitmap = Bitmap.createBitmap(BITMAP_WIDTH, BITMAP_HEIGHT, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap.asImageBitmap())
    private val pixels = IntArray(BITMAP_WIDTH * BITMAP_HEIGHT)

    /** The first and last column with ink, from the left edge of the text's own box. */
    private fun ink(text: TextLayoutResult): IntRange {
        bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
        canvas.save()
        canvas.translate(MARGIN.toFloat(), 20f)
        TextPainter.paint(canvas, text)
        canvas.restore()
        bitmap.getPixels(pixels, 0, BITMAP_WIDTH, 0, 0, BITMAP_WIDTH, BITMAP_HEIGHT)
        var first = BITMAP_WIDTH
        var last = -1
        for (y in 0 until BITMAP_HEIGHT) {
            val row = y * BITMAP_WIDTH
            for (x in 0 until first) if (pixels[row + x] != 0) { first = x; break }
            for (x in BITMAP_WIDTH - 1 downTo last + 1) if (pixels[row + x] != 0) { last = x; break }
        }
        assertTrue("$text does not fit the test's bitmap", first > 0 && last < BITMAP_WIDTH - 1)
        return first - MARGIN..last - MARGIN
    }

    private fun checkEveryWord(font: ArabicFontOption) {
        val problems = mutableListOf<String>()
        var coloured = 0
        quranWords().forEach { word ->
            val marked = buildTajweedAnnotatedString(word, enabled = true, colors = colors, font = font)
            val plain = measure(quranDrawText(word, font), font)
            if (plain.drawnWidth() != plain.size.width) problems += "$word is resized without colours"
            if (marked.spanStyles.none { it.item.color != Color.Unspecified }) return@forEach
            coloured++
            val text = measure(marked, font)
            assertEquals(plain.layoutInput.text.text, text.layoutInput.text.text)
            val right = text.getLineRight(0)
            val left = right - text.drawnWidth()
            // Some letters reach a little past their own width in every font. Colours must not add to that.
            val before = ink(plain)
            val ink = ink(text)
            val leftOver = left - ink.first
            val rightOver = ink.last - right
            if (leftOver > maxOf(0f, plain.getLineLeft(0) - before.first) + TOLERANCE ||
                rightOver > maxOf(0f, before.last - plain.getLineRight(0)) + TOLERANCE
            ) {
                problems += "$word: ink $ink in $left..$right, uncoloured $before in 0..${plain.size.width}"
            }
        }
        assertTrue("only $coloured coloured words", coloured > 5_000)
        assertEquals(emptyList<String>(), problems.take(20))
    }

    @Test
    fun `every word fits its room in KFGQPC Hafs`() = checkEveryWord(ArabicFontOption.KFGQPC_HAFS)

    @Test
    fun `every word fits its room in Amiri Quran`() = checkEveryWord(ArabicFontOption.AMIRI_QURAN)

    @Test
    fun `every word fits its room in Amiri`() = checkEveryWord(ArabicFontOption.AMIRI_CLASSIC)

    @Test
    fun `every word fits its room in Scheherazade New`() = checkEveryWord(ArabicFontOption.SCHEHERAZADE_NEW)

    @Test
    fun `every word fits its room in Noto Naskh Arabic`() = checkEveryWord(ArabicFontOption.NOTO_NASKH_ARABIC)

    @Test
    fun `every word fits its room in IndoPak Nastaliq`() = checkEveryWord(ArabicFontOption.INDOPAK_NASTALIQ)

    @Test
    fun `the room follows the colours when they are switched on and off`() {
        val font = ArabicFontOption.KFGQPC_HAFS
        var on by mutableStateOf(false)
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val room = rememberDrawnWidthRoom()
                Box(Modifier.testTag("word")) {
                    Text(
                        text = buildTajweedAnnotatedString(rahman, on, colors, font = font),
                        style = style(font),
                        onTextLayout = room.onTextLayout,
                        modifier = room.modifier
                    )
                }
            }
        }
        fun width(): Int { rule.waitForIdle(); return rule.onNodeWithTag("word").fetchSemanticsNode().size.width }
        val plain = width()
        on = true
        val coloured = width()
        assertTrue("$coloured should be clearly wider than $plain", coloured > plain * 1.1f)
        on = false
        assertEquals(plain, width())
    }

    private companion object {
        const val SIZE = 30
        const val MARGIN = 60
        const val BITMAP_WIDTH = 420
        const val BITMAP_HEIGHT = 130

        /** A tenth of the text size. The tip of a kaf (IndoPak) or a dal (Amiri) reaches this far when its joined shape is split. */
        const val TOLERANCE = 3f
    }
}
