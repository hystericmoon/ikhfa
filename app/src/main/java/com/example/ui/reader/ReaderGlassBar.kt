package com.example.ui.reader

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassTunerState
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSpec
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.components.READER_GLASS_TINT_ALPHA
import com.example.ui.components.rememberOpticalGlassBackdrop
import com.example.ui.components.opticalGlassBackdropSource
import com.example.ui.glass.GlassTier
import com.example.ui.glass.rememberGlassTier
import com.example.ui.room.RoomColors
import com.example.ui.room.atLeast
import com.example.ui.room.atLeastAll
import com.example.ui.room.poleFor
import com.example.ui.room.roomPaper
import com.example.ui.theme.BrandGold
import com.example.ui.theme.ReadingSurfaceColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

internal val ReaderBarRadius = 28.dp
internal val ReaderDockRadius = 32.dp

/** What the reader's bars see behind them: a recorded layer (lens), a Haze source (blur), or neither. */
internal class ReaderGlassSource(
    val backdrop: OpticalGlassBackdrop?,
    val hazeState: HazeState?
) {
    /** Goes on the page's container, never on an ancestor of a bar. */
    val modifier: Modifier = when {
        backdrop != null -> Modifier.opticalGlassBackdropSource(backdrop)
        hazeState != null -> Modifier.hazeSource(hazeState)
        else -> Modifier
    }
}

@Composable
internal fun rememberReaderGlassSource(): ReaderGlassSource {
    val solid = rememberGlassTier() == GlassTier.SOLID
    val layer = rememberOpticalGlassBackdrop()
    val haze = remember { HazeState() }
    return remember(solid, layer, haze) {
        ReaderGlassSource(
            backdrop = layer.takeIf { !solid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU },
            // Android 12 blurs but cannot bend.
            hazeState = haze.takeIf {
                !solid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            }
        )
    }
}

/** Colours for the parts and translations on a reading paper that is not the theme's own page. */
internal fun readerPageRoomColors(surface: ReadingSurfaceColors): RoomColors {
    val ground = surface.canvasBackground
    val lifted = surface.chromeBackground
    val grounds = listOf(ground, lifted)
    val ink = surface.primaryInk
    val accent = atLeastAll(surface.ornamentAccent, grounds, ink, 3f)
    return RoomColors(
        ground = ground,
        ink = ink,
        muted = atLeastAll(surface.secondaryInk, grounds, ink, 4.5f),
        hairline = surface.hairlineBorder,
        lifted = lifted,
        button = lifted,
        accent = accent,
        onAccent = atLeast(lifted, accent, poleFor(accent), 4.5f),
        outline = atLeastAll(lerp(ground, accent, 0.78f), grounds, ink, 3f),
        half = atLeast(lerp(ground, accent, 0.34f), ink, ground, 4.5f),
        gold = BrandGold,
        error = atLeastAll(playerErrorColor(surface.isDark), grounds, ink, 4.5f),
        onError = ground
    )
}

/** Room parts placed on a bar take the reading surface's inks; [wash] fills their resting buttons. */
@Composable
internal fun readerBarRoomColors(colors: ReadingSurfaceColors, wash: Boolean = false): RoomColors {
    val paper = roomPaper()
    return remember(paper, colors, wash) {
        paper.copy(
            ground = colors.chromeBackground,
            ink = colors.primaryInk,
            muted = readerBarSecondaryInk(colors),
            hairline = colors.hairlineBorder,
            button = if (wash) colors.primaryInk.copy(alpha = PLAYER_DISC_FILL_ALPHA) else Color.Transparent,
            accent = colors.ornamentAccent,
            onAccent = colors.chromeBackground
        )
    }
}

/** The calm glass of the reader's floating chrome under the current look preset. */
@Composable
internal fun readerChromeSpec(
    surfaceColors: ReadingSurfaceColors,
    menu: Boolean = false,
    translucent: Boolean = false
): OpticalGlassSpec {
    val tuner = LocalGlassTunerState.current ?: remember { GlassTunerState() }
    return tuner.toReaderChromeSpec(
        isDarkSurface = surfaceColors.isDark,
        chromeColor = surfaceColors.chromeBackground,
        opaque = rememberGlassTier() == GlassTier.SOLID,
        menu = menu,
        translucent = translucent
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
internal fun readerRimColor(isDark: Boolean): Color = Color.White.copy(alpha = if (isDark) 0.18f else 0.9f)

/**
 * A floating rounded pane of the reader's glass. Without a [backdrop] or [hazeState] it is opaque,
 * with a thin edge. [menu] is the slightly denser glass of an open panel.
 */
@Composable
internal fun ReaderGlassBar(
    surfaceColors: ReadingSurfaceColors,
    modifier: Modifier = Modifier,
    radius: Dp = ReaderDockRadius,
    menu: Boolean = false,
    translucent: Boolean = false,
    backdrop: OpticalGlassBackdrop? = null,
    hazeState: HazeState? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val solid = rememberGlassTier() == GlassTier.SOLID
    val live = !solid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (backdrop != null || hazeState != null)
    val shape = RoundedCornerShape(radius)
    OpticalGlassSurface(
        shape = shape,
        cornerRadius = radius,
        preset = OpticalGlassPreset.CRYSTAL,
        backdrop = backdrop.takeIf { live },
        hazeState = hazeState.takeIf { live },
        specOverride = readerChromeSpec(surfaceColors, menu, translucent),
        modifier = modifier
            // Content scrolls behind the bar; taps on its empty parts must not reach it.
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        content()
        if (live) {
            val isDark = surfaceColors.isDark
            val sheenAlpha = if (translucent) 0.10f else 0.14f
            val lightSheenAlpha = if (translucent) 0.22f else 0.30f
            val rimColors = if (translucent) {
                listOf(
                    Color.White.copy(alpha = if (isDark) 0.28f else 0.78f),
                    Color.White.copy(alpha = if (isDark) 0.12f else 0.36f),
                    Color.White.copy(alpha = if (isDark) 0.18f else 0.48f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = if (isDark) 0.42f else 0.95f),
                    Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
                    Color.White.copy(alpha = if (isDark) 0.24f else 0.60f)
                )
            }
            // Specular rim and top inner liquid-glass catchlight sheen matching GlassPainter.lit(),
            // drawn on matchParentSize() so wrap-content bars never stretch to fill their parent.
            Box(
                Modifier
                    .matchParentSize()
                    .clip(shape)
                    .drawBehind {
                        val sheenH = 8.dp.toPx().coerceAtMost(size.height)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) sheenAlpha else lightSheenAlpha),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = sheenH
                            ),
                            size = Size(size.width, sheenH)
                        )
                    }
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(colors = rimColors),
                        shape = shape
                    )
            )
        } else {
            Box(
                Modifier
                    .matchParentSize()
                    .border(1.dp, surfaceColors.hairlineBorder, shape)
            )
        }
    }
}
