package com.example.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.data.AppColorPalette
import com.example.ui.art.drawingExtremes
import com.example.ui.glass.GlassPaint
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GlassTier
import com.example.ui.glass.glassColors
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGlassContrastTest {

    @Test
    fun wordsOnEverySheetReadOverAnyDrawingInEveryPalette() {
        val failures = mutableListOf<String>()
        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = resolveColorScheme(palette, dark = dark)
                val tag = "${palette.key} ${if (dark) "dark" else "light"}"
                GlassTier.entries.forEach { tier ->
                    val glass = glassColors(scheme, dark, tier)
                    fun check(name: String, paint: GlassPaint, behind: List<Color>) = behind.forEach { ground ->
                        val sheet = paint.tint.compositeOver(ground)
                        val lowest = minOf(contrastOf(paint.ink, sheet), contrastOf(paint.muted, sheet))
                        if (lowest < 4.5f) failures += "$tag $tier $name $lowest"
                    }
                    val hero = glass[GlassRole.HERO].solid
                    val today = glass.paint(GlassRole.HERO, hero = true)
                    val onToday = drawingExtremes(scheme, dark, onHero = true) + hero
                    check("card", glass[GlassRole.CARD], drawingExtremes(scheme, dark) + scheme.background)
                    check("today", today, onToday)
                    check("search", glass[GlassRole.FLOAT], listOf(scheme.background))
                    check("settings", glass[GlassRole.BUTTON], listOf(scheme.background))
                    check("button", glass[GlassRole.MAIN], onToday.map { today.tint.compositeOver(it) })
                }
            }
        }
        assertEquals(emptyList<String>(), failures)
    }
}
