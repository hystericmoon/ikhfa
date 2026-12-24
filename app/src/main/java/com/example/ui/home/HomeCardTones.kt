package com.example.ui.home

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.BrandGold

/** The five Home cards, in row order. */
internal enum class HomeCard { TODAY, QURAN, MEMORIZE, PRACTICE, HADITH }

/** One card's colours, all taken from the palette so every theme can fill them. */
internal data class HomeCardTone(
    val card: Color,
    /** Text. */
    val ink: Color,
    /** The art's main shape. */
    val main: Color,
    /** The soft disc behind the art. */
    val disc: Color,
    val shade: Color,
    /** Highlights and pages. */
    val paper: Color
) {
    /** Brand gold, unless it would be lost on the shape under it. */
    fun goldOn(shape: Color): Color = if (contrastOf(BrandGold, shape) < 1.5f) paper else BrandGold
}

internal fun contrastOf(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}

internal fun homeCardTone(which: HomeCard, scheme: ColorScheme, isDark: Boolean): HomeCardTone = with(scheme) {
    val card: Color
    val ink: Color
    var main: Color
    if (!isDark) {
        when (which) {
            HomeCard.TODAY -> { card = primary; ink = onPrimary; main = onPrimary }
            HomeCard.QURAN -> { card = primaryContainer; ink = onPrimaryContainer; main = primary }
            HomeCard.MEMORIZE -> {
                card = onPrimaryContainer
                ink = primaryContainer
                main = lerp(primaryContainer, primary, 0.25f)
            }
            HomeCard.PRACTICE -> { card = tertiaryContainer; ink = onTertiaryContainer; main = primary }
            HomeCard.HADITH -> {
                card = lerp(primaryContainer, primary, 0.22f)
                ink = onPrimaryContainer
                main = primary
            }
        }
    } else {
        when (which) {
            HomeCard.TODAY -> { card = primaryContainer; ink = onPrimaryContainer; main = onPrimaryContainer }
            HomeCard.QURAN -> { card = surfaceContainer; ink = onBackground; main = primary }
            HomeCard.MEMORIZE -> {
                card = lerp(onPrimary, background, 0.35f)
                ink = onPrimaryContainer
                main = primary
            }
            HomeCard.PRACTICE -> {
                card = lerp(surfaceContainerHigh, tertiaryContainer, 0.18f)
                ink = onTertiaryContainer
                main = primary
            }
            HomeCard.HADITH -> { card = secondaryContainer; ink = onSecondaryContainer; main = primary }
        }
    }
    val supporting = which == HomeCard.QURAN || which == HomeCard.PRACTICE || which == HomeCard.HADITH
    if (isDark && supporting) {
        // Softer than the accent, so the pages and the dot stand apart from it.
        val softer = lerp(primary, card, 0.3f)
        if (contrastOf(softer, card) >= 3f) main = softer
    }
    HomeCardTone(
        card = card,
        ink = ink,
        main = main,
        disc = lerp(card, main, 0.14f),
        shade = if (!isDark && supporting) onPrimaryContainer else lerp(main, card, 0.45f),
        paper = if (isDark) onPrimaryContainer else surfaceContainerLowest
    )
}
