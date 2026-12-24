package com.example.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.art.DrawingState
import com.example.ui.art.RoomDrawing
import com.example.ui.art.RoomPicture
import com.example.ui.art.drawingExtremes
import com.example.ui.art.rememberRoomPicture
import kotlin.math.roundToInt

// Stand-in for ui/glass, with the names that package is expected to use. Delete once it is merged.

enum class GlassRole { CARD, HERO, BUTTON, TRACK, THUMB, MAIN, FLOAT, FLOAT_HERO, CLEAR }

/** The blurred picture behind a sheet. [rect] is in root pixels and may move while scrolling. */
@Immutable
class GlassScene(val picture: RoomPicture?, val rect: () -> Rect, val alpha: () -> Float = { 1f })

val LocalGlassScene = compositionLocalOf<GlassScene?> { null }

/** Where Home gets its drawings, so tests and screenshots can hand in their own. */
internal interface HomePictures {
    @Composable
    fun picture(drawing: RoomDrawing, state: DrawingState, onHero: Boolean): State<RoomPicture?>
}

internal val LocalHomePictures = staticCompositionLocalOf<HomePictures> {
    object : HomePictures {
        @Composable
        override fun picture(drawing: RoomDrawing, state: DrawingState, onHero: Boolean) =
            rememberRoomPicture(drawing, state, onHero)
    }
}

/** [fill] is the tint, [ink] and [sub] the text on it. */
@Immutable
internal data class GlassColors(val fill: Color, val ink: Color, val sub: Color)

private fun contrast(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}

/** The first of [choices] that reads on [ground], or black or white. */
private fun readable(ground: Color, first: Color, second: Color = first): Color =
    listOf(first, second).firstOrNull { contrast(it, ground) >= 4.5f }
        ?: if (contrast(Color.Black, ground) > contrast(Color.White, ground)) Color.Black else Color.White

/**
 * Tint and text colours of one role. [overArt] is a sheet lying across a drawing: its tint is
 * raised until the text on it reads over anything the drawing can put behind it.
 */
internal fun glassColors(role: GlassRole, scheme: ColorScheme, dark: Boolean, overArt: Boolean = false): GlassColors {
    val page = scheme.background
    val hero = if (dark) scheme.primaryContainer else scheme.primary
    val heroInk = if (dark) scheme.onPrimaryContainer else scheme.onPrimary
    val white = if (dark) scheme.onBackground else Color.White
    var tint: Color
    var alpha: Float
    var ink = scheme.onSurface
    var sub = scheme.onSurfaceVariant
    when (role) {
        GlassRole.CLEAR -> { tint = white; alpha = if (dark) 0.07f else 0.34f }
        GlassRole.HERO -> {
            tint = if (overArt) lerp(hero, Color.Black, if (dark) 0.2f else 0.05f) else hero
            alpha = if (overArt) { if (dark) 0.66f else 0.70f } else { if (dark) 0.74f else 0.78f }
            ink = readable(tint.copy(alpha = alpha).compositeOver(page), heroInk, Color.White)
            sub = ink
        }
        GlassRole.FLOAT_HERO -> {
            tint = hero; alpha = 0.82f
            ink = readable(hero, heroInk, Color.White); sub = ink
        }
        GlassRole.MAIN -> {
            tint = if (dark) lerp(scheme.onPrimaryContainer, Color.White, 0.7f) else scheme.onPrimary
            alpha = 0.95f
            val ground = tint.copy(alpha = alpha).compositeOver(hero)
            ink = readable(ground, if (dark) scheme.primaryContainer else scheme.primary, scheme.onPrimary)
            sub = ink
        }
        GlassRole.BUTTON -> { tint = if (dark) scheme.surfaceContainerHighest else Color.White; alpha = 0.62f }
        GlassRole.FLOAT -> { tint = if (dark) scheme.surfaceContainerHigh else Color.White; alpha = 0.60f }
        else -> {
            tint = if (dark) scheme.surfaceContainerLow
            else lerp(scheme.surfaceContainerLowest, page, 0.6f)
            alpha = 0.72f
        }
    }
    if (overArt) {
        val base = (if (role == GlassRole.HERO) hero else page)
        val behind = drawingExtremes(scheme, dark, onHero = role == GlassRole.HERO) + base
        fun reads(a: Float) = behind.all { contrast(sub, tint.copy(alpha = a).compositeOver(it)) >= 4.5f }
        while (alpha < 1f && !reads(alpha)) alpha = (alpha + 0.02f).coerceAtMost(1f)
        // A sheet that cannot reach it even opaque takes a darker or lighter text instead.
        if (!reads(alpha)) {
            ink = readable(tint, ink)
            sub = ink
        }
    }
    return GlassColors(tint.copy(alpha = alpha), ink, sub)
}

@Composable
internal fun glassColors(role: GlassRole): GlassColors {
    val scheme = MaterialTheme.colorScheme
    val overArt = LocalGlassScene.current != null
    return remember(role, scheme, overArt) {
        glassColors(role, scheme, scheme.background.luminance() < 0.5f, overArt)
    }
}

/** Tint and rim, over the blurred part of the scene's picture when there is one. */
@Composable
fun Modifier.glass(role: GlassRole, radius: Dp, joinTop: Boolean = false, joinBottom: Boolean = false): Modifier {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val scene = LocalGlassScene.current
    val colors = glassColors(role)
    var position by remember { mutableStateOf(Offset.Zero) }
    val top = if (joinTop) 0.dp else radius
    val bottom = if (joinBottom) 0.dp else radius
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(top, top, bottom, bottom)
    // What is opaque under a sheet, so the sharp drawing never shows through it.
    val base = if (scene == null) null else {
        if (role == GlassRole.HERO) (if (dark) scheme.primaryContainer else scheme.primary)
        else scheme.background
    }
    val rim = if (dark) scheme.onBackground else Color.White
    val rimStrength = when {
        dark -> 0.30f
        role == GlassRole.HERO -> 0.45f
        else -> 1f
    }
    val edge = if (dark) Color.Transparent else scheme.primary.copy(alpha = 0.10f)
    val raised = role == GlassRole.FLOAT || role == GlassRole.BUTTON || role == GlassRole.CLEAR
    val shade = if (dark) Color.Black else scheme.primary
    return this
        .drawBehind {
            if (!raised) return@drawBehind
            // A soft shadow below, in a few faint rings.
            for (step in 1..4) {
                val grow = (step * 2).dp.toPx()
                drawRoundRect(
                    color = shade.copy(alpha = 0.018f),
                    topLeft = Offset(-grow / 2, 2.dp.toPx()),
                    size = Size(size.width + grow, size.height + grow / 2),
                    cornerRadius = CornerRadius(radius.toPx() + grow / 2)
                )
            }
        }
        .then(if (scene == null) Modifier else Modifier.onGloballyPositioned { position = it.positionInRoot() })
        .clip(shape)
        .drawWithContent {
            if (base != null) drawRect(base)
            val picture = scene?.picture
            if (picture != null) {
                val rect = scene.rect()
                drawImage(
                    image = picture.soft,
                    dstOffset = IntOffset((rect.left - position.x).roundToInt(), (rect.top - position.y).roundToInt()),
                    dstSize = IntSize(rect.width.roundToInt(), rect.height.roundToInt()),
                    alpha = scene.alpha(),
                    filterQuality = FilterQuality.Low
                )
            }
            drawRect(colors.fill)
            drawContent()
            val line = 1.dp.toPx()
            val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithContent)) }
            drawPath(outline, edge, style = Stroke(line * 3))
            drawPath(
                outline,
                Brush.linearGradient(
                    0f to rim.copy(alpha = rimStrength),
                    0.5f to rim.copy(alpha = rimStrength * 0.3f),
                    1f to rim.copy(alpha = rimStrength * 0.7f),
                    end = Offset(size.width, size.height)
                ),
                style = Stroke(line * 2)
            )
        }
}

@Composable
fun GlassCard(
    role: GlassRole,
    modifier: Modifier = Modifier,
    radius: Dp = 28.dp,
    padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.glass(role, radius).padding(padding), content = content)
}

/** The page: its colour and two soft glows of the primary. */
@Composable
fun Modifier.pageGlow(): Modifier {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val glow = if (dark) scheme.primaryContainer else scheme.primary
    val topAlpha = if (dark) 0.34f else 0.20f
    val bottomAlpha = if (dark) 0.22f else 0.14f
    return drawBehind {
        drawRect(scheme.background)
        fun spot(centre: Offset, halfWidth: Float, halfHeight: Float, alpha: Float) {
            scale(1f, halfHeight / halfWidth, pivot = centre) {
                drawCircle(
                    Brush.radialGradient(
                        0f to glow.copy(alpha = alpha),
                        0.35f to glow.copy(alpha = alpha * 0.5f),
                        0.65f to glow.copy(alpha = alpha * 0.18f),
                        1f to glow.copy(alpha = 0f),
                        center = centre,
                        radius = halfWidth
                    ),
                    radius = halfWidth,
                    center = centre
                )
            }
        }
        spot(Offset(size.width * 0.3f, 0f), size.width * 0.95f, size.height * 0.5f, topAlpha)
        spot(Offset(size.width * 0.75f, size.height), size.width * 0.8f, size.height * 0.3f, bottomAlpha)
    }
}
