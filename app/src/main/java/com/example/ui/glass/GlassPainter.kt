package com.example.ui.glass

import android.graphics.BlurMaskFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect as AndroidRect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Paints one sheet: shadow outside, then page and picture, tint and the lit edge inside. */
internal class GlassSurfacePainter {
    /** Draws the page behind, when the glass lies over the picture. */
    var page: (DrawScope.() -> Unit)? = null

    private val shape = ShapePath()
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG)
    private var litFor = Rect.Zero
    private var litRadius = -1f
    private var litStrength = -1f

    fun DrawScope.paint(
        paint: GlassPaint, radius: Float, joinTop: Boolean, joinBottom: Boolean,
        tier: GlassTier, dark: Boolean, shadowed: Boolean, picture: PicturePainter?
    ) {
        if (size.width <= 0f || size.height <= 0f) return
        // A joined side runs on past the bounds, so there is no edge, corner or bend at the join.
        val extra = maxOf(radius, paint.lensHeight.dp.toPx()) + 12.dp.toPx()
        val rect = Rect(0f, if (joinTop) -extra else 0f, size.width, size.height + if (joinBottom) extra else 0f)
        val round = minOf(radius, rect.width / 2f, rect.height / 2f)

        if (shadowed && paint.shadow > 0f) {
            val spread = paint.shadow.dp.toPx() * 3f
            clipRect(
                -spread, if (joinTop) 0f else -spread,
                size.width + spread, if (joinBottom) size.height else size.height + spread
            ) {
                drawGlassShadow(rect, round, paint.shadow.dp.toPx(), dark)
            }
        }
        clipRect {
            val path = shape.of(rect, round)
            val behind = page
            if (tier == GlassTier.SOLID) {
                drawRoundRect(paint.solid, rect.topLeft, rect.size, CornerRadius(round))
            } else {
                if (behind != null || picture != null) {
                    clipPath(path) {
                        behind?.invoke(this)
                        picture?.draw(
                            this@paint, rect, round, paint.lensHeight.dp.toPx(), paint.lensAmount.dp.toPx(), tier
                        )
                    }
                }
                drawRoundRect(paint.tint, rect.topLeft, rect.size, CornerRadius(round))
            }
            lit(rect, round, paint.rim * if (dark) 0.42f else 1f, tier == GlassTier.SOLID, paint)
        }
    }

    /** A 1dp edge, bright at the top, faint down the sides, and a soft glow under the top. */
    private fun DrawScope.lit(rect: Rect, radius: Float, strength: Float, solid: Boolean, paint: GlassPaint) {
        val line = 1.dp.toPx()
        if (rect != litFor || radius != litRadius || strength != litStrength) {
            litFor = rect
            litRadius = radius
            litStrength = strength
            val corner = (maxOf(radius, 8.dp.toPx()) / rect.height).coerceAtMost(0.5f)
            fun white(a: Float) = Color.White.copy(alpha = (a * strength).coerceIn(0f, 1f)).toArgb()
            edge.strokeWidth = line
            edge.shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(white(0.95f), white(0.42f), white(0.42f), white(0.6f)),
                floatArrayOf(0f, corner, 1f - corner, 1f), Shader.TileMode.CLAMP
            )
            shine.shader = LinearGradient(
                0f, rect.top, 0f, rect.top + 8.dp.toPx(), white(0.28f), white(0f), Shader.TileMode.CLAMP
            )
        }
        drawIntoCanvas {
            val canvas = it.nativeCanvas
            if (solid) {
                // A thin dark edge marks the sheet where nothing shows through it.
                val hair = paint.ink.copy(alpha = 0.14f)
                drawRoundRect(
                    hair, Offset(rect.left + line / 2, rect.top + line / 2),
                    Size(rect.width - line, rect.height - line), CornerRadius(radius - line / 2),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(line)
                )
            } else {
                canvas.drawRoundRect(rect.left, rect.top, rect.right, rect.bottom, radius, radius, shine)
                canvas.drawRoundRect(
                    rect.left + line / 2, rect.top + line / 2, rect.right - line / 2, rect.bottom - line / 2,
                    radius - line / 2, radius - line / 2, edge
                )
            }
        }
    }
}

private data class ShadowKey(val width: Int, val height: Int, val radius: Int, val blur: Int, val dark: Boolean)

private val shadows = LruCache<ShadowKey, Bitmap>(32)
private val shadowPaint = Paint(Paint.FILTER_BITMAP_FLAG)

/** A soft shadow with the shape itself cut out, small enough to stretch. */
private fun shadowBitmap(key: ShadowKey): Bitmap = shadows.get(key) ?: run {
    val margin = key.blur * 3
    val bitmap = Bitmap.createBitmap(key.width + margin * 2, key.height + margin * 2, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val r = key.radius.toFloat()
    val body = RectF(margin.toFloat(), margin.toFloat(), (margin + key.width).toFloat(), (margin + key.height).toFloat())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color.Black.copy(alpha = if (key.dark) 0.36f else 0.13f).toArgb()
    paint.maskFilter = BlurMaskFilter(key.blur.toFloat(), BlurMaskFilter.Blur.NORMAL)
    canvas.drawRoundRect(RectF(body).apply { offset(0f, key.blur * 0.5f) }, r, r, paint)
    paint.maskFilter = null
    paint.color = Color.Black.toArgb()
    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    canvas.drawRoundRect(body, r, r, paint)
    shadows.put(key, bitmap)
    bitmap
}

private val from = AndroidRect()
private val to = RectF()

/** The drop shadow of a rounded rectangle, outside it only. */
internal fun DrawScope.drawGlassShadow(rect: Rect, radius: Float, blur: Float, dark: Boolean) {
    val b = ceil(blur).toInt().coerceAtLeast(1)
    val w = rect.width.roundToInt()
    val h = rect.height.roundToInt()
    if (w <= 0 || h <= 0) return
    val r = radius.roundToInt()
    val slot = 2 * (r + b) + 1
    val key = ShadowKey(minOf(w, slot), minOf(h, slot), r, b, dark)
    val bitmap = shadowBitmap(key)
    val margin = b * 3
    // Nine pieces: the corners as drawn, the middle column and row stretched.
    val srcX = slices(key.width, margin)
    val srcY = slices(key.height, margin)
    val dstX = targets(rect.left, w, key.width, margin)
    val dstY = targets(rect.top, h, key.height, margin)
    drawIntoCanvas {
        for (i in 0..2) for (j in 0..2) {
            from.set(srcX[i], srcY[j], srcX[i + 1], srcY[j + 1])
            to.set(dstX[i], dstY[j], dstX[i + 1], dstY[j + 1])
            if (!from.isEmpty && !to.isEmpty) it.nativeCanvas.drawBitmap(bitmap, from, to, shadowPaint)
        }
    }
}

private fun slices(body: Int, margin: Int): IntArray {
    val half = margin + body / 2
    return intArrayOf(0, half, half + 1, body + margin * 2)
}

private fun targets(start: Float, length: Int, body: Int, margin: Int): FloatArray {
    val first = start - margin
    val end = start + length + margin
    val lead = margin + body / 2
    val tail = body + margin * 2 - lead - 1
    return floatArrayOf(first, first + lead, end - tail, end)
}
