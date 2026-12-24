package com.example.ui.home

import androidx.compose.ui.graphics.compositeOver
import com.example.data.AppColorPalette
import com.example.ui.art.drawingExtremes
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
                val hero = if (dark) scheme.primaryContainer else scheme.primary
                fun check(name: String, role: GlassRole, overArt: Boolean, behind: List<androidx.compose.ui.graphics.Color>) {
                    val glass = glassColors(role, scheme, dark, overArt)
                    behind.forEach { ground ->
                        val sheet = glass.fill.compositeOver(ground)
                        val lowest = minOf(contrastOf(glass.ink, sheet), contrastOf(glass.sub, sheet))
                        if (lowest < 4.5f) failures += "$tag $name $lowest"
                    }
                }
                check("card", GlassRole.CARD, true, drawingExtremes(scheme, dark) + scheme.background)
                check("today", GlassRole.HERO, true, drawingExtremes(scheme, dark, onHero = true) + hero)
                check("search", GlassRole.FLOAT, false, listOf(scheme.background))
                check("settings", GlassRole.BUTTON, false, listOf(scheme.background))
                check("button", GlassRole.MAIN, false, listOf(hero))
            }
        }
        assertEquals(emptyList<String>(), failures)
    }
}
