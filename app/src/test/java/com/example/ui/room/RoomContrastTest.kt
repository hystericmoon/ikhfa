package com.example.ui.room

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.example.data.AppColorPalette
import com.example.ui.art.drawingExtremes
import com.example.ui.glass.GlassPaint
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GlassTier
import com.example.ui.glass.glassColors
import com.example.ui.glass.schemeGlow
import com.example.ui.home.contrastOf
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every pair of colours the room parts draw, in every palette, light and dark. */
class RoomContrastTest {

    private val failures = mutableListOf<String>()

    private fun check(where: String, pair: String, fg: Color, bg: Color, min: Float) {
        val ratio = contrastOf(fg, bg)
        if (ratio < min) failures += "$where $pair ${"%.2f".format(ratio)} < $min"
    }

    private fun common(where: String, c: RoomColors) {
        check(where, "ink/ground", c.ink, c.ground, 4.5f)
        check(where, "muted/ground", c.muted, c.ground, 4.5f)
        check(where, "ink/lifted", c.ink, c.lifted, 4.5f)
        check(where, "muted/lifted", c.muted, c.lifted, 4.5f)
        check(where, "ink/button", c.ink, c.button, 4.5f)
        check(where, "muted/button (disabled)", c.muted, c.button, 4.5f)
        check(where, "unselected tab", c.ink.copy(alpha = 0.86f).compositeOver(c.ground), c.ground, 4.5f)
        check(where, "accent/ground", c.accent, c.ground, 3f)
        check(where, "onAccent/accent", c.onAccent, c.accent, 4.5f)
        check(where, "outline/ground", c.outline, c.ground, 3f)
        check(where, "ink/half gem", c.ink, c.half, 4.5f)
        check(where, "error/ground", c.error, c.ground, 4.5f)
        check(where, "onError/error", c.onError, c.error, 4.5f)
        val juz = juzColors(c)
        check(where, "juz complete", juz.complete, c.ground, 3f)
        check(where, "juz started", juz.started, c.ground, 3f)
        check(where, "juz untouched", juz.untouched, c.ground, 3f)
        check(where, "juz current outline", juz.ring, c.ground, 3f)
    }

    private fun flower(where: String, c: RoomColors, tone: RoomTone?) {
        val f = juzFlowerColors(c, tone)
        check(where, "flower ink/disc", c.ink, f.disc, 4.5f)
        check(where, "flower ring", f.ring, c.ground, 3f)
        check(where, "flower complete", f.complete, c.ground, 3f)
        check(where, "flower started", f.started, c.ground, 3f)
        check(where, "flower untouched", f.untouched, c.ground, 3f)
    }

    @Test
    fun everyToneAndPairReads() {
        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = resolveColorScheme(palette, dark)
                val mode = "${palette.name} ${if (dark) "dark" else "light"}"
                val paper = paperColors(scheme)
                common("$mode paper", paper)
                flower("$mode paper", paper, null)
                Room.entries.forEach { room ->
                    val tone = roomTone(room, scheme, dark)
                    val where = "$mode $room"
                    val onRoom = toneColors(tone, scheme)
                    common(where, onRoom)
                    flower(where, onRoom, tone)
                    // The Practice sentence's blanks and the header buttons.
                    check(where, "ink/disc", tone.ink, tone.disc, 4.5f)
                    check(where, "ink/headerButton", tone.ink, tone.headerButton, 4.5f)
                }
            }
        }
        assertTrue(failures.joinToString("\n", prefix = "${failures.size} pairs too faint:\n"), failures.isEmpty())
    }

    /** Text of every kind of glass over everything that can lie behind it. */
    @Test
    fun everyGlassReads() {
        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = resolveColorScheme(palette, dark)
                GlassTier.entries.forEach { tier ->
                    val glass = glassColors(scheme, dark, tier)
                    val where = "${palette.name} ${if (dark) "dark" else "light"} $tier"
                    val page = drawingExtremes(scheme, dark) + scheme.background
                    fun over(paint: GlassPaint, under: List<Color>) = under.map { paint.tint.compositeOver(it) }
                    val card = over(glass[GlassRole.CARD], page)
                    val hero = over(glass[GlassRole.HERO], page)
                    val onCard = card + page
                    fun reads(name: String, paint: GlassPaint, under: List<Color>) {
                        over(paint, under).forEach {
                            check(where, "$name ink", paint.ink, it, 4.5f)
                            check(where, "$name muted", paint.muted, it, 4.5f)
                        }
                    }
                    reads("card", glass[GlassRole.CARD], page)
                    reads("hero", glass[GlassRole.HERO], page)
                    reads("track", glass[GlassRole.TRACK], card)
                    reads("button", glass[GlassRole.BUTTON], onCard)
                    reads("thumb", glass[GlassRole.THUMB], over(glass[GlassRole.TRACK], card))
                    reads("main", glass[GlassRole.MAIN], onCard + hero)
                    reads("float", glass[GlassRole.FLOAT], page + scheme.onBackground)
                    reads("float hero", glass[GlassRole.FLOAT_HERO], page + scheme.onBackground)
                    val heroTrack = glass.paint(GlassRole.TRACK, hero = true)
                    reads("hero track", heroTrack, hero)
                    reads("hero button", glass.paint(GlassRole.BUTTON, hero = true), hero)
                    reads("hero thumb", glass.paint(GlassRole.THUMB, hero = true), over(heroTrack, hero))

                    val onSheet = cardColors(scheme, glass)
                    common("$where card", onSheet)
                    flower("$where card", onSheet, null)
                    val onMain = heroColors(scheme, glass)
                    common("$where hero", onMain)
                    flower("$where hero", onMain, null)
                    // A field's outline on its own glass.
                    listOf(paperColors(scheme), onSheet).forEach { c ->
                        val field = glass[GlassRole.FLOAT].tint.compositeOver(c.ground)
                        check(where, "field outline", atLeast(c.outline, field, c.ink), field, 3f)
                    }
                }
                val glow = schemeGlow(scheme, dark)
                listOf(glow.top, glow.bottom).forEach {
                    check("${palette.name} $dark", "muted on the page glow", scheme.onSurfaceVariant, lerp(glow.base, glow.glow, it), 4.5f)
                }
            }
        }
        assertTrue(failures.joinToString("\n", prefix = "${failures.size} pairs too faint:\n"), failures.isEmpty())
    }
}
