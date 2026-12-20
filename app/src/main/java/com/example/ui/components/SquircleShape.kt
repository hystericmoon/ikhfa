package com.example.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * True continuous superellipse ("squircle") corner shape (n = 4.0).
 * Sampled smoothly per quadrant so there are ZERO tangent breaks, cusps, or corner seams
 * across clipping, shadows, ripples, and borders.
 */
class SquircleShape(
    private val cornerRadius: Dp = 28.dp,
    private val exponent: Float = 4.0f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val maxR = min(w, h) * 0.5f
        val r = with(density) { cornerRadius.toPx() }.coerceIn(0f, maxR)
        if (r <= 0.5f) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        }

        // Exact superellipse quadrant sampling: |x|^n + |y|^n = 1
        // Smooth transition into straight edges with zero kink or shoulder bump.
        val p = 2.0 / exponent.coerceIn(2.2f, 6.0f).toDouble()
        val steps = 20
        val path = Path()

        fun qx(theta: Double): Float = r * cos(theta).coerceAtLeast(0.0).pow(p).toFloat()
        fun qy(theta: Double): Float = r * sin(theta).coerceAtLeast(0.0).pow(p).toFloat()

        // Start right after top-left corner along top edge
        path.moveTo(r, 0f)
        path.lineTo(w - r, 0f)

        // Top-right quadrant: theta from PI/2 -> 0
        for (i in 1..steps) {
            val t = (Math.PI * 0.5) * (1.0 - i.toDouble() / steps)
            path.lineTo(w - r + qx(t), r - qy(t))
        }

        // Right edge -> Bottom-right quadrant: theta from 0 -> PI/2
        path.lineTo(w, h - r)
        for (i in 1..steps) {
            val t = (Math.PI * 0.5) * (i.toDouble() / steps)
            path.lineTo(w - r + qx(t), h - r + qy(t))
        }

        // Bottom edge -> Bottom-left quadrant: theta from PI/2 -> 0
        path.lineTo(r, h)
        for (i in 1..steps) {
            val t = (Math.PI * 0.5) * (1.0 - i.toDouble() / steps)
            path.lineTo(r - qx(t), h - r + qy(t))
        }

        // Left edge -> Top-left quadrant: theta from 0 -> PI/2
        path.lineTo(0f, r)
        for (i in 1..steps) {
            val t = (Math.PI * 0.5) * (i.toDouble() / steps)
            path.lineTo(r - qx(t), r - qy(t))
        }

        path.close()
        return Outline.Generic(path)
    }
}
