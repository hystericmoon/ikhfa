package com.example.ui.art

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

/*
 * The fields that bend each shape's ribs to follow it, in scene coordinates. The gradients are
 * worked out by hand, so the painter evaluates a field once a pixel and allocates nothing.
 */

/** Where a point lies among the ribs of one level. */
internal abstract class Flute {
    /** The rib coordinate: its whole part counts the rib, the rest is the place across it. */
    var u = 0f
    /** How fast [u] changes per scene unit, rightwards and downwards. */
    var gx = 0f
    var gy = 0f

    /** Fills [u], [gx] and [gy]. False where there is no rib. */
    abstract fun at(x: Float, y: Float): Boolean
}

/** [n] ribs to a turn, fanning out from the middle of the flower and turned by [offset] degrees. */
internal class Rays(private val n: Int, offset: Float) : Flute() {
    private val perRadian = n / (2 * PI.toFloat())
    private val turn = (90 - offset) * PI.toFloat() / 180

    override fun at(x: Float, y: Float): Boolean {
        val dy = y - 250
        val r2 = x * x + dy * dy
        if (r2 < 1e-4f) return false
        // The jump where the angle wraps is n whole ribs, so it does not show.
        u = (atan2(dy, x) + turn) * perRadian + 400.5f
        gx = -dy * perRadian / r2
        gy = x * perRadian / r2
        return true
    }
}

/**
 * Five ribs that run from the nun's outer circle to its inner one and narrow with the stroke.
 * [k] is the size of the logo in the scene, whose own space has the outer circle at 50, 50.
 */
internal class Stroke(private val k: Float) : Flute() {
    // Outer circle of radius 46; the inner one is off centre by this much and this much smaller.
    private val dx = 48.9f - 50
    private val dy = 45.6f - 50
    private val dr = 31.8f - 46
    private val a = dx * dx + dy * dy - dr * dr

    override fun at(x: Float, y: Float): Boolean {
        val vx = x / k
        val vy = (y - 250) / k
        // The circle part of the way s from outer to inner that passes through the point.
        val b = -2 * (vx * dx + vy * dy + 46 * dr)
        val d = b * b - 4 * a * (vx * vx + vy * vy - 46 * 46)
        if (d < 0) return false
        val root = sqrt(d)
        val s1 = (-b + root) / (2 * a)
        val s2 = (-b - root) / (2 * a)
        val s = if (abs(s1 - .5f) < abs(s2 - .5f)) s1 else s2
        val wx = vx - s * dx
        val wy = vy - s * dy
        val down = wx * dx + wy * dy + (46 + s * dr) * dr
        if (down == 0f) return false
        u = s * 5 + 20
        gx = 5 * wx / (down * k)
        gy = 5 * wy / (down * k)
        return true
    }
}

private const val CurveSteps = 512

private fun bezier(t: Float, p1: Float, p2: Float, p3: Float) =
    3 * (1 - t) * (1 - t) * t * p1 + 3 * (1 - t) * t * t * p2 + t * t * t * p3

private fun bezierSlope(t: Float, p1: Float, p2: Float, p3: Float) =
    3 * (1 - t) * (1 - t) * p1 + 6 * (1 - t) * t * (p2 - p1) + 3 * t * t * (p3 - p2)

/**
 * [lines] ribs between the top and bottom edge of an open page, each following their curve.
 * The curve runs from the fold at [s0] out to [c] across and [s] up, bowed by [b].
 */
internal class PageCurve(
    private val c: Float,
    s: Float,
    b: Float,
    private val s0: Float,
    s1: Float,
    lines: Int
) : Flute() {
    private val perUnit = lines / (s1 - s0)
    private val step = c / CurveSteps
    /** Height and slope of the curve at even steps across the page. */
    private val height = FloatArray(CurveSteps + 1)
    private val slope = FloatArray(CurveSteps + 1)

    init {
        val x1 = c * .22f
        val x2 = c * .62f
        val y1 = -s * .1f - b
        val y2 = -s * .55f - b
        for (i in 0..CurveSteps) {
            var low = 0f
            var high = 1f
            repeat(24) {
                val t = (low + high) / 2
                if (bezier(t, x1, x2, c) < i * step) low = t else high = t
            }
            val t = (low + high) / 2
            height[i] = bezier(t, y1, y2, -s)
            slope[i] = bezierSlope(t, y1, y2, -s) / bezierSlope(t, x1, x2, c)
        }
    }

    override fun at(x: Float, y: Float): Boolean {
        val across = abs(x) / step
        val i = across.toInt().coerceAtMost(CurveSteps - 1)
        val part = (across - i).coerceAtMost(1f)
        val edge = height[i] + (height[i + 1] - height[i]) * part
        val tilt = if (abs(x) > c) 0f else slope[i] + (slope[i + 1] - slope[i]) * part
        u = (y - s0 - edge) * perUnit + 40
        gx = if (x < 0) tilt * perUnit else -tilt * perUnit
        gy = perUnit
        return true
    }
}

/** Rings inside a bar with round ends: two and a half ribs from its edge to its axis. */
internal class Capsule(private val cx: Float, width: Float, length: Float) : Flute() {
    private val half = width / 2
    private val straight = length / 2 - half

    override fun at(x: Float, y: Float): Boolean {
        val dx = x - cx
        val beyond = (abs(y - 250) - straight).coerceAtLeast(0f)
        val d = sqrt(dx * dx + beyond * beyond)
        u = 20 + (half - d) / half * 2.5f
        val inward = if (d > 0) -2.5f / (half * d) else 0f
        gx = dx * inward
        gy = (if (y < 250) -beyond else beyond) * inward
        return true
    }
}

private val Bend = asin(.96f)

/** Upright ribs round a spine, narrower towards its sides as on something curved. */
internal class Barrel(private val cx: Float, private val half: Float) : Flute() {
    override fun at(x: Float, y: Float): Boolean {
        val v = ((x - cx) / half).coerceIn(-1f, 1f) * .96f
        u = (asin(v) / Bend + 1) * 2.5f + 20
        gx = 2.5f / Bend * .96f / (sqrt(1 - v * v) * half)
        gy = 0f
        return true
    }
}
