package com.example.ui.reader

import androidx.compose.ui.graphics.compositeOver
import com.example.data.AppColorPalette
import com.example.data.ReadingSurfacePreset
import com.example.ui.home.contrastOf
import com.example.ui.theme.readingSurfaceColors
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies that ephemeral active-word highlighting stays accessible (>= 4.5:1 text contrast,
 * >= 3.0:1 underline bar contrast) across all 11 light/dark palettes and all 4 reading surfaces.
 */
class WordHighlightContrastTest {

    @Test
    fun activeWordHighlightMeetsContrastAcrossAllPalettesAndSurfaces() {
        val surfaces = buildList {
            AppColorPalette.entries.forEach { palette ->
                listOf(false, true).forEach { dark ->
                    val scheme = resolveColorScheme(palette, dark)
                    add("${palette.name} dark=$dark" to readingSurfaceColors(ReadingSurfacePreset.APP_THEME, scheme))
                }
            }
            val anyScheme = resolveColorScheme(AppColorPalette.IKHFA_INDIGO, false)
            ReadingSurfacePreset.entries
                .filter { it != ReadingSurfacePreset.APP_THEME }
                .forEach { preset ->
                    add(preset.name to readingSurfaceColors(preset, anyScheme))
                }
        }

        for ((name, surface) in surfaces) {
            val highlight = activeWordHighlightColors(surface)
            val grounds = listOf(surface.pageBackground, surface.canvasBackground, surface.chromeBackground)
            for (ground in grounds) {
                val pillBg = highlight.background.compositeOver(ground)
                val textContrast = contrastOf(surface.primaryInk, pillBg)
                val underlineOnGround = contrastOf(highlight.underline, ground)
                val underlineOnPill = contrastOf(highlight.underline, pillBg)

                assertTrue(
                    "$name text contrast $textContrast < 4.5 on pill",
                    textContrast >= 4.5f
                )
                assertTrue(
                    "$name underline contrast $underlineOnGround < 3.0 on ground",
                    underlineOnGround >= 3.0f
                )
                assertTrue(
                    "$name underline contrast $underlineOnPill < 3.0 on pill",
                    underlineOnPill >= 3.0f
                )
            }
        }
    }
}
