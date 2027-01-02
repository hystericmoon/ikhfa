package com.example.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.example.data.AppColorPalette
import com.example.data.ReadingSurfacePreset
import com.example.ui.components.GlassLookPreset
import com.example.ui.components.GlassTunerState
import com.example.ui.components.READER_COLLAPSED_BUTTON_TINT_ALPHA
import com.example.ui.components.READER_FROSTED_TINT_ALPHA
import com.example.ui.components.READER_GLASS_TINT_ALPHA
import com.example.ui.components.READER_MENU_TINT_ALPHA
import com.example.ui.theme.ReadingSurfaceColors
import com.example.ui.theme.readingSurfaceColors
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/** Legibility of the reader's glass bars, with solid page or solid ink scrolled behind them. */
class ReaderGlassContrastTest {

    private fun ratio(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }

    private val surfaces: List<Pair<String, ReadingSurfaceColors>> = buildList {
        AppColorPalette.values().forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = resolveColorScheme(palette, dark)
                add("$palette dark=$dark" to readingSurfaceColors(ReadingSurfacePreset.APP_THEME, scheme))
            }
        }
        val anyScheme = resolveColorScheme(AppColorPalette.CEDAR_FOREST, false)
        ReadingSurfacePreset.values().filter { it != ReadingSurfacePreset.APP_THEME }.forEach {
            add(it.name to readingSurfaceColors(it, anyScheme))
        }
    }

    /** Ratios of each foreground role on one surface at [alpha]. */
    private fun ratios(s: ReadingSurfaceColors, alpha: Float, secondary: Color): List<Pair<String, Float>> =
        listOf(s.pageBackground, s.primaryInk).flatMap { behind ->
            val bar = s.chromeBackground.copy(alpha = alpha).compositeOver(behind)
            // Disc buttons lay a faint wash over the bar.
            val disc = s.primaryInk.copy(alpha = PLAYER_DISC_FILL_ALPHA).compositeOver(bar)
            val selected = s.ornamentAccent.copy(alpha = PLAYER_SELECTED_FILL_ALPHA).compositeOver(bar)
            listOf(
                "primaryInk" to ratio(s.primaryInk, bar),
                "secondaryInk" to ratio(secondary, bar),
                "accentIcon" to ratio(s.ornamentAccent, bar),
                "discInk" to ratio(s.primaryInk, disc),
                "selectedDiscInk" to ratio(s.primaryInk, selected),
                "errorText" to ratio(playerErrorColor(s.isDark), bar),
                // Solid accent disc of play/pause with the bar's tone as its icon.
                "playIcon" to ratio(s.chromeBackground, s.ornamentAccent)
            )
        }

    private val minimums = mapOf(
        "primaryInk" to 4.5f,
        "secondaryInk" to 4.5f,
        "accentIcon" to 3f,
        "discInk" to 4.5f,
        "selectedDiscInk" to 4.5f,
        "errorText" to 4.5f,
        "playIcon" to 3f
    )

    /** Surfaces where something fails at [alpha] with their own inks. */
    private fun failing(alpha: Float): List<String> = surfaces.filter { (_, s) ->
        ratios(s, alpha, s.secondaryInk).any { (role, r) -> r < minimums.getValue(role) }
    }.map { it.first }

    private fun assertLegible(alpha: Float) {
        val worst = mutableMapOf<String, Pair<Float, String>>()
        surfaces.forEach { (name, s) ->
            ratios(s, alpha, readerBarSecondaryInk(s, alpha)).forEach { (role, r) ->
                if (r < (worst[role]?.first ?: Float.MAX_VALUE)) worst[role] = r to name
            }
        }
        worst.forEach { (role, v) ->
            println("alpha $alpha $role worst=${v.first} on ${v.second}")
            assertTrue("$role ${v.first} on ${v.second} at $alpha", v.first >= minimums.getValue(role))
        }
    }

    @Test
    fun glassAlphaKeepsEveryReadingSurfaceLegible() = assertLegible(READER_GLASS_TINT_ALPHA)

    /** Open player settings are the menu glass. */
    @Test
    fun menuAlphaKeepsEveryReadingSurfaceLegible() {
        assertLegible(READER_MENU_TINT_ALPHA)
        assertTrue(READER_MENU_TINT_ALPHA >= READER_GLASS_TINT_ALPHA)
    }

    @Test
    fun glassAlphaIsTheLowestStepThatPasses() {
        // Aged Parchment's secondary ink would force an opaque bar, so only it gets a deeper ink.
        val exempt = ReadingSurfacePreset.AGED_PARCHMENT.name
        assertEquals(listOf(exempt), failing(READER_GLASS_TINT_ALPHA))
        assertTrue((failing(READER_GLASS_TINT_ALPHA - 0.05f) - exempt).isNotEmpty())
        surfaces.filter { it.first != exempt }.forEach { (name, s) ->
            assertEquals(name, s.secondaryInk, readerBarSecondaryInk(s))
        }
    }

    /** Collapsed floating chevron button is more translucent yet keeps its icon >= 3:1 over page and ink. */
    @Test
    fun collapsedButtonAlphaIsMoreTranslucentAndKeepsIconLegible() {
        assertTrue(READER_COLLAPSED_BUTTON_TINT_ALPHA < READER_GLASS_TINT_ALPHA)
        surfaces.forEach { (name, s) ->
            listOf(s.pageBackground, s.primaryInk).forEach { behind ->
                val bar = s.chromeBackground.copy(alpha = READER_COLLAPSED_BUTTON_TINT_ALPHA).compositeOver(behind)
                val r = ratio(s.primaryInk, bar)
                assertTrue("$name icon ratio $r at $READER_COLLAPSED_BUTTON_TINT_ALPHA", r >= 3f)
            }
        }
        val state = GlassTunerState()
        assertEquals(
            READER_COLLAPSED_BUTTON_TINT_ALPHA,
            state.toReaderChromeSpec(false, Color.White, translucent = true).tintAlpha,
            0f
        )
        assertEquals(
            1f,
            state.toReaderChromeSpec(false, Color.White, opaque = true, translucent = true).tintAlpha,
            0f
        )
    }

    /** Open settings make the bar solid; its chips carry a wash when switched on. */
    @Test
    fun solidBarChipsAreLegible() = surfaces.forEach { (name, s) ->
        val chip = s.ornamentAccent.copy(alpha = PLAYER_SELECTED_FILL_ALPHA).compositeOver(s.chromeBackground)
        assertTrue(name, ratio(s.primaryInk, chip) >= 4.5f)
        assertTrue(name, ratio(s.ornamentAccent, chip) >= 3f)
    }

    @Test
    fun frostedIsMoreOpaqueAndSettingsAreSolid() {
        assertLegible(READER_FROSTED_TINT_ALPHA)
        assertTrue(READER_FROSTED_TINT_ALPHA > READER_GLASS_TINT_ALPHA)
        val state = GlassTunerState()
        fun alpha(opaque: Boolean = false, menu: Boolean = false) =
            state.toReaderChromeSpec(false, Color.White, opaque, menu).tintAlpha
        assertEquals(READER_GLASS_TINT_ALPHA, alpha(), 0f)
        assertEquals(READER_MENU_TINT_ALPHA, alpha(menu = true), 0f)
        assertEquals(1f, alpha(opaque = true, menu = true), 0f)
        assertEquals(1f, alpha(opaque = true), 0f)
        state.applyLookPreset(GlassLookPreset.FROSTED_GLASS)
        assertEquals(READER_FROSTED_TINT_ALPHA, alpha(), 0f)
        val spec = state.toReaderChromeSpec(false, Color.White)
        // A very slight lens, only in the outer 10dp.
        assertEquals(4f, spec.refractionDp.value, 0f)
        assertEquals(10f, spec.bevelDp.value, 0f)
        // At 0.35 or more the shader does not magnify.
        assertTrue(spec.frost >= 0.35f)
        assertEquals(0f, spec.dispersion, 0f)
        assertEquals(0f, spec.sheen, 0f)
    }

    /** Translations, gems and buttons on a paper of its own, whatever the app theme. */
    @Test
    fun partsOnEveryReadingPaperAreLegible() =
        surfaces.filter { (name, _) -> ReadingSurfacePreset.values().any { it.name == name } }.forEach { (name, s) ->
            val c = readerPageRoomColors(s)
            listOf(s.canvasBackground, s.chromeBackground).forEach { ground ->
                assertTrue("$name ink", ratio(c.ink, ground) >= 4.5f)
                assertTrue("$name muted", ratio(c.muted, ground) >= 4.5f)
                assertTrue("$name error", ratio(c.error, ground) >= 4.5f)
                assertTrue("$name accent", ratio(c.accent, ground) >= 3f)
                assertTrue("$name outline", ratio(c.outline, ground) >= 3f)
            }
            assertTrue("$name onAccent", ratio(c.onAccent, c.accent) >= 4.5f)
            assertTrue("$name half", ratio(c.ink, c.half) >= 4.5f)
        }
}
