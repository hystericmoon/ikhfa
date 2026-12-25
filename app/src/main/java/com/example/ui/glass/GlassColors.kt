package com.example.ui.glass

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.ui.art.drawingExtremes
import com.example.ui.home.contrastOf

/** What a piece of glass is. CLEAR holds drawings only, never text. */
enum class GlassRole { CARD, HERO, BUTTON, TRACK, THUMB, MAIN, FLOAT, FLOAT_HERO, CLEAR }

/**
 * How one piece of glass is painted. [tint] carries its alpha, [solid] is the opaque stand-in.
 * [ink] and [muted] are the text colours that read on it. Lengths are in dp.
 */
@Immutable
data class GlassPaint(
    val tint: Color,
    val solid: Color,
    val ink: Color,
    val muted: Color,
    val rim: Float,
    val lensHeight: Float,
    val lensAmount: Float,
    val shadow: Float
)

@Immutable
class GlassColors internal constructor(
    val dark: Boolean,
    val tier: GlassTier,
    private val onPage: Map<GlassRole, GlassPaint>,
    private val onHero: Map<GlassRole, GlassPaint>
) {
    /** [hero] true for a part standing on the main colour. */
    fun paint(role: GlassRole, hero: Boolean = false): GlassPaint =
        (if (hero) onHero[role] else null) ?: onPage.getValue(role)

    operator fun get(role: GlassRole) = paint(role)
}

private const val TextMin = 4.52f

/**
 * Raises the alpha of [tint] from [start] until every ink reads over every colour in [under]; a
 * tint that cannot get there at full strength is moved away from the ink.
 */
internal fun solveTint(tint: Color, start: Float, inks: List<Color>, under: List<Color>, faded: Float = 1f): Color {
    fun reads(glass: Color) = under.all { below ->
        val seen = glass.compositeOver(below)
        inks.all { contrastOf(it, seen) >= TextMin } &&
            (faded >= 1f || contrastOf(lerp(seen, inks.first(), faded), seen) >= TextMin)
    }
    var step = 0
    var glass = tint.copy(alpha = start)
    while (!reads(glass) && glass.alpha < 1f) {
        step++
        glass = tint.copy(alpha = minOf(1f, start + step * 0.01f))
    }
    val away = if (inks.first().luminance() > 0.35f) Color.Black else Color.White
    var moved = 0
    while (!reads(glass) && moved < 40) {
        moved++
        glass = lerp(tint, away, moved / 40f)
    }
    return glass
}

private fun Color.over(under: List<Color>) = under.map { compositeOver(it) }

private val cache = object : LinkedHashMap<Triple<ColorScheme, Boolean, GlassTier>, GlassColors>(8, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<Triple<ColorScheme, Boolean, GlassTier>, GlassColors>) = size > 8
}

/** Every glass colour of a palette. Starts from the mock-up strengths and raises them for contrast. */
fun glassColors(scheme: ColorScheme, dark: Boolean, tier: GlassTier): GlassColors =
    synchronized(cache) { cache.getOrPut(Triple(scheme, dark, tier)) { build(scheme, dark, tier) } }

private fun build(s: ColorScheme, dark: Boolean, tier: GlassTier): GlassColors = with(s) {
    val solid = tier == GlassTier.SOLID
    val page = drawingExtremes(s, dark) + background

    // Text colours.
    val ink = onBackground
    val muted = onSurfaceVariant
    val heroInk = if (dark) lerp(onPrimaryContainer, Color.White, 0.7f) else onPrimary
    val heroMuted = if (dark) onPrimaryContainer else lerp(onPrimary, primaryContainer, 0.6f)
    val mainInk = if (dark) onPrimary else onPrimaryContainer
    val white = if (dark) lerp(onPrimaryContainer, Color.White, 0.85f) else surfaceContainerLowest

    fun glass(
        under: List<Color>, color: Color, alpha: Float, solidColor: Color, ink: Color, muted: Color,
        rim: Float, lensHeight: Float, lensAmount: Float, shadow: Float, faded: Float = 1f
    ): GlassPaint {
        val inks = listOf(ink, muted)
        val opaque = solveTint(solidColor, 1f, inks, listOf(background), faded)
        return GlassPaint(
            tint = if (solid) opaque else solveTint(color, alpha, inks, under, faded),
            solid = opaque,
            ink = ink,
            muted = muted,
            rim = if (solid) 0.25f else rim,
            lensHeight = if (solid) 0f else lensHeight,
            lensAmount = if (solid) 0f else lensAmount,
            shadow = shadow
        )
    }

    val heroColor = if (dark) primaryContainer else lerp(primary, Color.Black, 0.1f)
    val card = glass(
        page,
        if (dark) surfaceContainerLow else lerp(surfaceContainerLowest, background, 0.75f),
        if (dark) 0.70f else 0.72f, surfaceContainerLow, ink, muted, if (dark) 0.9f else 1f, 21f, 26f, 3f
    )
    val hero = glass(
        page, heroColor, if (dark) 0.74f else 0.78f, heroColor, heroInk, heroMuted,
        if (dark) 0.9f else 0.6f, 21f, 26f, 4f,
        // Quiet text on a main-colour ground is also drawn as the ink at 86 percent.
        faded = 0.86f
    )
    val onCard = card.tint.over(page) + page
    val onHeroCard = hero.tint.over(page)

    val track = glass(
        card.tint.over(page),
        if (dark) surfaceContainerLowest else lerp(background, primary, 0.2f),
        if (dark) 0.34f else 0.45f, if (dark) background else surfaceContainerHigh, ink, muted, 0.5f, 12f, 12f, 0f
    )
    val button = glass(
        onCard,
        if (dark) lerp(lerp(primaryContainer, surfaceContainerHighest, 0.4f), primary, 0.08f) else surfaceContainerLowest,
        0.62f, if (dark) surfaceContainerHigh else surfaceContainerLowest, ink, muted, 1f, 9f, 11f, 3f
    )
    val thumb = glass(
        track.tint.over(card.tint.over(page)),
        if (dark) lerp(primaryContainer, primary, 0.23f) else surfaceContainerLowest,
        if (dark) 0.72f else 0.84f,
        if (dark) lerp(primaryContainer, primary, 0.23f) else surfaceContainerLowest, ink, ink, 1f, 8f, 8f, 2f
    )
    val main = glass(onCard + onHeroCard, white, 0.93f, white, mainInk, mainInk, 1f, 8f, 8f, 3f)
    val floatColor = if (dark) lerp(surfaceContainer, primaryContainer, 0.2f) else surfaceContainerLowest
    val floating = glass(
        page + ink, floatColor, if (dark) 0.62f else 0.60f, floatColor, ink, muted, 1f, 21f, 26f, 7f
    )
    val floatHeroColor = if (dark) lerp(primaryContainer, primary, 0.06f) else heroColor
    val floatHero = glass(
        page + ink, floatHeroColor, if (dark) 0.80f else 0.82f, if (dark) floatHeroColor else primary,
        heroInk, heroMuted, if (dark) 0.9f else 0.55f, 21f, 26f, 8f
    )
    // No text lies on clear glass, so its tint stays as drawn.
    val clear = GlassPaint(
        tint = if (solid) surfaceContainerLow else if (dark) lerp(primary, primaryContainer, 0.3f).copy(alpha = 0.07f)
        else surfaceContainerLowest.copy(alpha = 0.34f),
        solid = surfaceContainerLow, ink = ink, muted = muted,
        rim = if (solid) 0.25f else if (dark) 0.8f else 1f,
        lensHeight = if (solid) 0f else 21f, lensAmount = if (solid) 0f else 26f, shadow = 3f
    )

    // Parts standing on a main-colour card: paler or deeper shades of it, under its own ink.
    fun tinted(under: List<Color>, color: Color, alpha: Float, shadow: Float) =
        glass(under, color, alpha, color.compositeOver(hero.solid), heroInk, heroMuted, 0.6f, 8f, 8f, shadow)
    val heroTrack = tinted(onHeroCard, lerp(heroColor, Color.Black, 0.5f), 0.4f, 0f)
    val heroButton = tinted(onHeroCard, lerp(heroColor, Color.White, 0.3f), 0.5f, 3f)
    // A sheet of the main colour lying on a main-colour card, over that card's own drawing.
    val heroSheet = glass(
        drawingExtremes(s, dark, onHero = true) + hero.solid, lerp(heroColor, Color.Black, if (dark) 0.2f else 0.05f),
        if (dark) 0.66f else 0.70f, heroColor, heroInk, heroMuted, if (dark) 0.9f else 0.6f, 21f, 26f, 4f
    )
    val heroThumb = tinted(heroTrack.tint.over(onHeroCard), lerp(heroColor, Color.White, 0.3f), 0.8f, 2f)

    GlassColors(
        dark, tier,
        onPage = mapOf(
            GlassRole.CARD to card, GlassRole.HERO to hero, GlassRole.BUTTON to button, GlassRole.TRACK to track,
            GlassRole.THUMB to thumb, GlassRole.MAIN to main, GlassRole.FLOAT to floating,
            GlassRole.FLOAT_HERO to floatHero, GlassRole.CLEAR to clear
        ),
        onHero = mapOf(
            GlassRole.HERO to heroSheet, GlassRole.TRACK to heroTrack,
            GlassRole.BUTTON to heroButton, GlassRole.THUMB to heroThumb
        )
    )
}

internal fun ColorScheme.isDarkPage() = background.luminance() < 0.5f

@Composable
fun rememberGlassColors(): GlassColors {
    val scheme = MaterialTheme.colorScheme
    val tier = rememberGlassTier()
    return remember(scheme, tier) { glassColors(scheme, scheme.isDarkPage(), tier) }
}
