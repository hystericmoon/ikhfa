package com.example.ui.glass

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.art.RoomDrawing
import com.example.ui.art.RoomPicture
import com.example.ui.home.contrastOf
import kotlin.math.pow

/** The page: a base colour and two soft glows, near the top and the bottom. */
class PageGlow(val base: Color, val glow: Color, val top: Float, val bottom: Float) {
    private val upper = Spot()
    private val lower = Spot()

    private inner class Spot {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var width = 0f
        var height = 0f

        fun draw(scope: DrawScope, w: Float, h: Float, cx: Float, cy: Float, halfW: Float, halfH: Float, alpha: Float) {
            if (w != width || h != height) {
                width = w
                height = h
                val stops = FloatArray(9) { it / 8f }
                val colors = IntArray(9) { glow.copy(alpha = alpha * (1f - stops[it]).pow(1.6f)).toArgb() }
                paint.shader = RadialGradient(cx, cy, halfW, colors, stops, Shader.TileMode.CLAMP).apply {
                    setLocalMatrix(Matrix().apply { setScale(1f, halfH / halfW, cx, cy) })
                }
            }
            scope.drawIntoCanvas { it.nativeCanvas.drawRect(cx - halfW, cy - halfH, cx + halfW, cy + halfH, paint) }
        }
    }

    /** Draws the page of [size] with its top left corner at the origin of [scope]. */
    fun draw(scope: DrawScope, size: Size, foot: Boolean = true) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return
        scope.drawRect(base, Offset.Zero, size)
        upper.draw(scope, w, h, 0.3f * w, 0f, 0.95f * w, 0.5f * h, top)
        if (foot) lower.draw(scope, w, h, 0.75f * w, h, 0.8f * w, 0.3f * h, bottom)
    }
}

/** The glows, weakened if need be so quiet text still reads on their strongest point. */
internal fun pageGlow(base: Color, glow: Color, inks: List<Color>, top: Float, bottom: Float): PageGlow {
    fun fit(wanted: Float): Float {
        var alpha = wanted
        while (alpha > 0f && inks.any { contrastOf(it, lerp(base, glow, alpha)) < 4.5f }) alpha -= 0.01f
        return alpha.coerceAtLeast(0f)
    }
    return PageGlow(base, glow, fit(top), fit(bottom))
}

internal fun schemeGlow(scheme: ColorScheme, dark: Boolean): PageGlow = pageGlow(
    // A deep primary greys a light page, so light pages glow in the paler container colour.
    scheme.background, if (dark) scheme.primary else scheme.primaryContainer,
    listOf(scheme.onBackground, scheme.onSurfaceVariant),
    if (dark) 0.34f else 1f, if (dark) 0.22f else 0.7f
)

@Composable
internal fun rememberPageGlow(): PageGlow {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { schemeGlow(scheme, scheme.isDarkPage()) }
}

/**
 * The page with its top glow, for sheets and dialogs. [above] is how much of the sheet lies over
 * this element, so its parts share one glow.
 */
fun Modifier.pageGlow(page: PageGlow, above: Dp = 0.dp): Modifier = drawBehind {
    drawRect(page.base)
    clipRect {
        translate(top = -above.toPx()) { page.draw(this, Size(size.width, GlowDepth.toPx()), foot = false) }
    }
}

private val GlowDepth = 600.dp

/**
 * What lies behind a room's glass: the page and the drawing. Positions are root pixels. [home] is
 * where the drawing rests; [shift] is how far it has moved up, [alpha] how much it shows.
 */
@Stable
class GlassScene(
    /** How far the drawing is drawn to the side of [home], and how much of it has faded in. */
    val slide: () -> Float = { 0f },
    val fade: () -> Float = { 1f }
) {
    var picture by mutableStateOf<RoomPicture?>(null)
    var page by mutableStateOf<PageGlow?>(null)
    var home by mutableStateOf(Rect.Zero)
    var origin by mutableStateOf(Offset.Zero)
    var pageSize by mutableStateOf(Size.Zero)
    val shift = mutableFloatStateOf(0f)
    val alpha = mutableFloatStateOf(1f)
}

val LocalGlassScene = compositionLocalOf<GlassScene?> { null }

/** Stands in for the drawn pictures in tests and screenshots. */
internal val LocalPictureOverride = compositionLocalOf<((RoomDrawing) -> RoomPicture?)?> { null }
