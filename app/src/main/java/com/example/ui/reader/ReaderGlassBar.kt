package com.example.ui.reader

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassTunerState
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.LocalPaperGlassBackdrop
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.components.READER_GLASS_TINT_ALPHA
import com.example.ui.components.OpticalGlassSpec
import com.example.ui.theme.ReadingSurfaceColors
import dev.chrisbanes.haze.HazeState

/** The screen edge a [ReaderGlassBar] is flush with. */
internal enum class ReaderBarEdge { TOP, BOTTOM }

private val BarContentMaxWidth = 680.dp

/** The calm glass of the reader's floating chrome under the current look preset. */
@Composable
internal fun readerChromeSpec(surfaceColors: ReadingSurfaceColors, opaque: Boolean = false): OpticalGlassSpec {
    val tuner = LocalGlassTunerState.current ?: remember { GlassTunerState() }
    return tuner.toReaderChromeSpec(
        isDarkSurface = surfaceColors.isDark,
        chromeColor = surfaceColors.chromeBackground,
        opaque = opaque
    )
}

/**
 * The secondary ink for text on a bar. Normally the surface's own; where that cannot reach 4.5:1 over
 * solid ink behind the glass (Aged Parchment), it is deepened towards the primary ink until it does.
 */
internal fun readerBarSecondaryInk(
    colors: ReadingSurfaceColors,
    tintAlpha: Float = READER_GLASS_TINT_ALPHA
): Color {
    val worstBars = listOf(colors.pageBackground, colors.primaryInk).map {
        colors.chromeBackground.copy(alpha = tintAlpha).compositeOver(it)
    }
    fun legible(ink: Color) = worstBars.all { bar ->
        val a = ink.luminance() + 0.05f
        val b = bar.luminance() + 0.05f
        maxOf(a, b) / minOf(a, b) >= 4.5f
    }
    return (0..10).asSequence()
        .map { lerp(colors.secondaryInk, colors.primaryInk, it / 10f) }
        .firstOrNull(::legible) ?: colors.primaryInk
}

/** Light catching the edge of the glass. */
internal fun readerRimColor(isDark: Boolean): Color = Color.White.copy(alpha = if (isDark) 0.14f else 0.5f)

/**
 * Full-width, square-cornered glass bar flush with the top or bottom of the screen. The glass runs
 * under the system bar and side cut-outs while the content is padded clear of them. Only the edge
 * facing the reading area has a rim. [expanded] (open settings) makes it opaque.
 */
@Composable
internal fun ReaderGlassBar(
    edge: ReaderBarEdge,
    surfaceColors: ReadingSurfaceColors,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    backdrop: OpticalGlassBackdrop? = LocalPaperGlassBackdrop.current,
    hazeState: HazeState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    OpticalGlassSurface(
        shape = RectangleShape,
        cornerRadius = 0.dp,
        preset = OpticalGlassPreset.CRYSTAL,
        backdrop = backdrop.takeUnless { expanded },
        hazeState = hazeState.takeUnless { expanded },
        specOverride = readerChromeSpec(surfaceColors, opaque = expanded),
        modifier = modifier
            .fillMaxWidth()
            // Content scrolls behind the bar; taps on its empty parts must not reach it.
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val line = 1.dp.toPx()
                    fun edgeLine(inset: Float, color: Color) {
                        val y = if (edge == ReaderBarEdge.BOTTOM) inset else size.height - inset - line
                        drawRect(color, topLeft = Offset(0f, y), size = Size(size.width, line))
                    }
                    if (surfaceColors.isDark) {
                        edgeLine(0f, readerRimColor(true))
                    } else {
                        // White alone vanishes on paper, so a hairline marks the boundary.
                        edgeLine(0f, surfaceColors.hairlineBorder)
                        edgeLine(line, readerRimColor(false))
                    }
                }
        )
        val vertical = if (edge == ReaderBarEdge.BOTTOM) {
            WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
        } else {
            WindowInsets.statusBars.only(WindowInsetsSides.Top)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(vertical)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = BarContentMaxWidth)
                    .fillMaxWidth(),
                content = content
            )
        }
    }
}
