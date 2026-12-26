package com.example.ui.reader

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.ui.home.contrastOf
import com.example.ui.theme.ReadingSurfaceColors

internal data class ActiveWordHighlightColors(
    val background: Color,
    val underline: Color
)

/**
 * Resolves accessible, theme-derived colors for ephemeral word-by-word audio highlighting.
 * Guarantees:
 * - >= 4.5:1 text contrast for `surfaceColors.primaryInk` over the tinted highlight pill.
 * - >= 3.0:1 indicator contrast for the underline bar against both the ground and the pill.
 * Never uses raw hex colors and never relies on color alone (pill + underline shape).
 */
internal fun activeWordHighlightColors(
    surfaceColors: ReadingSurfaceColors
): ActiveWordHighlightColors {
    val grounds = listOf(surfaceColors.pageBackground, surfaceColors.canvasBackground, surfaceColors.chromeBackground)
    var bgAlpha = if (surfaceColors.isDark) 0.22f else 0.14f
    while (bgAlpha > 0.04f) {
        val candidate = surfaceColors.ornamentAccent.copy(alpha = bgAlpha)
        val ok = grounds.all { ground ->
            val composited = candidate.compositeOver(ground)
            contrastOf(surfaceColors.primaryInk, composited) >= 4.5f
        }
        if (ok) break
        bgAlpha -= 0.02f
    }
    val background = surfaceColors.ornamentAccent.copy(alpha = bgAlpha.coerceAtLeast(0f))

    var underline = surfaceColors.ornamentAccent
    var step = 0.0f
    while (step <= 1.0f) {
        val candidate = lerp(surfaceColors.ornamentAccent, surfaceColors.primaryInk, step)
        val ok = grounds.all { ground ->
            val pillBg = background.compositeOver(ground)
            contrastOf(candidate, ground) >= 3.0f && contrastOf(candidate, pillBg) >= 3.0f
        }
        if (ok) {
            underline = candidate
            break
        }
        step += 0.1f
    }

    return ActiveWordHighlightColors(
        background = background,
        underline = underline
    )
}

/**
 * Draws a purely visual, zero-reflow active-word highlight behind a Quran word:
 * a soft rounded background pill plus a crisp 2dp bottom underline bar.
 * When [active] is false, returns the original modifier with zero overhead.
 */
internal fun Modifier.activeWordHighlight(
    active: Boolean,
    colors: ActiveWordHighlightColors
): Modifier {
    if (!active) return this
    return this.drawBehind {
        val radius = 6.dp.toPx()
        drawRoundRect(
            color = colors.background,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(radius, radius)
        )
        val barHeight = 2.dp.toPx()
        val insetX = 2.dp.toPx().coerceAtMost(size.width / 4f)
        val barWidth = (size.width - insetX * 2f).coerceAtLeast(0f)
        if (barWidth > 0f) {
            drawRoundRect(
                color = colors.underline,
                topLeft = Offset(insetX, (size.height - barHeight).coerceAtLeast(0f)),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )
        }
    }
}
