package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.example.ui.components.GlassTintTone
import com.example.ui.components.GlassTunerState
import com.example.ui.components.fallbackGlassTint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The search pill and field below Android 13, over the worst backdrop for each theme. */
class FallbackGlassContrastTest {

    private fun contrast(fg: Color, bg: Color): Float {
        val a = fg.compositeOver(bg).luminance()
        val b = bg.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    private fun assertSearchInkReadable(isDark: Boolean) {
        val spec = GlassTunerState().toSearchSpec(isDark)
        // Same inks as FloatingLiquidGlassSearchPill and the GlassSearchBar tokens.
        val primary = if (isDark) Color.White else Color(0xFF141619)
        val muted = primary.copy(alpha = if (isDark) 0.78f else 0.68f)
        val worstBackdrop = if (isDark) Color.White else Color.Black

        listOf(true, false).forEach { blurred ->
            val surface = fallbackGlassTint(
                tint = spec.tintColorOverride!!,
                isDarkGlass = spec.isDarkGlass,
                isDarkBg = isDark,
                blurred = blurred
            ).compositeOver(worstBackdrop)
            listOf("primary" to primary, "muted" to muted).forEach { (name, ink) ->
                val ratio = contrast(ink, surface)
                println("search dark=$isDark blurred=$blurred $name contrast=$ratio")
                assertTrue("$name dark=$isDark blurred=$blurred was $ratio", ratio >= 4.5f)
            }
        }
    }

    @Test
    fun `search ink reaches 4_5 to 1 on the light fallback`() = assertSearchInkReadable(false)

    @Test
    fun `search ink reaches 4_5 to 1 on the dark fallback`() = assertSearchInkReadable(true)

    @Test
    fun `custom tints are kept`() {
        val chrome = Color(0xFFF6EFE0)
        assertEquals(chrome.copy(alpha = 0.74f), fallbackGlassTint(chrome, false, false, true))
        assertEquals(
            GlassTintTone.WHITE.color.copy(alpha = 0.76f),
            fallbackGlassTint(GlassTintTone.WHITE.color, false, false, false)
        )
    }
}
