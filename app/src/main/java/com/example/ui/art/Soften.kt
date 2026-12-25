package com.example.ui.art

import android.graphics.Bitmap
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

internal const val SoftSide = 160

/** Weight of the outer pixels of the box, chosen so three passes blur with a sigma of 1.6. */
private const val Edge = .0889f

/**
 * A small blurred copy. Everything is averaged with alpha multiplied in, so see-through edges
 * take no dark colour from the empty pixels around them.
 */
internal fun soften(sharp: Bitmap, side: Int = SoftSide): Bitmap {
    var data = shrink(sharp, side)
    var spare = FloatArray(data.size)
    repeat(3) {
        blur(data, spare, side, step = 4, line = side * 4)
        blur(spare, data, side, step = side * 4, line = 4)
    }
    val pixels = IntArray(side * side) { i ->
        val a = data[i * 4]
        if (a < .5f) 0 else {
            val back = 255f / a
            fun c(n: Int) = (data[i * 4 + n] * back + .5f).toInt().coerceIn(0, 255)
            ((a + .5f).toInt().coerceAtMost(255) shl 24) or (c(1) shl 16) or (c(2) shl 8) or c(3)
        }
    }
    return Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
}

/** Area average down to [side], as alpha then premultiplied red, green, blue. */
private fun shrink(source: Bitmap, side: Int): FloatArray {
    val from = source.width
    val scale = from.toFloat() / side
    val out = FloatArray(side * side * 4)
    val row = IntArray(from)
    val narrow = FloatArray(side * 4)
    for (y in 0 until from) {
        source.getPixels(row, 0, from, 0, y, from, 1)
        narrow.fill(0f)
        for (x in 0 until side) {
            val left = x * scale
            val right = left + scale
            for (i in floor(left).toInt() until min(from, ceil(right).toInt())) {
                val w = (min(right, i + 1f) - maxOf(left, i.toFloat())) / scale
                val p = row[i]
                val a = (p ushr 24) * w
                narrow[x * 4] += a
                narrow[x * 4 + 1] += (p shr 16 and 0xFF) * a / 255
                narrow[x * 4 + 2] += (p shr 8 and 0xFF) * a / 255
                narrow[x * 4 + 3] += (p and 0xFF) * a / 255
            }
        }
        val top = y / scale
        val bottom = (y + 1) / scale
        for (to in floor(top).toInt() until min(side, ceil(bottom).toInt())) {
            val w = min(bottom, to + 1f) - maxOf(top, to.toFloat())
            val at = to * side * 4
            for (i in narrow.indices) out[at + i] += narrow[i] * w
        }
    }
    return out
}

/** One box pass along lines of [side] pixels. Outside the picture counts as empty. */
private fun blur(from: FloatArray, to: FloatArray, side: Int, step: Int, line: Int) {
    for (l in 0 until side) for (c in 0 until 4) {
        val start = l * line + c
        fun at(i: Int) = if (i < 0 || i >= side) 0f else from[start + i * step]
        for (i in 0 until side) {
            to[start + i * step] =
                (at(i - 1) + at(i) + at(i + 1) + Edge * (at(i - 2) + at(i + 2))) / (3 + 2 * Edge)
        }
    }
}
