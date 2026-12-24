package com.example.ui.art

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** A colour as lightness, chroma and hue in degrees. */
internal data class Oklch(val l: Double, val c: Double, val h: Double)

private fun linear(v: Double) = if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
private fun encoded(v: Double) = if (v <= 0.0031308) v * 12.92 else 1.055 * v.pow(1 / 2.4) - 0.055
private fun channel(v: Double) = (encoded(v.coerceIn(0.0, 1.0)) * 255).roundToInt().coerceIn(0, 255)

/** OKLCH to packed ARGB. Colours outside sRGB are clipped channel by channel, as a browser does. */
internal fun oklchToArgb(l: Double, c: Double, h: Double, alpha: Double = 1.0): Int {
    val a = c * cos(h * PI / 180)
    val b = c * sin(h * PI / 180)
    val long = (l + 0.3963377774 * a + 0.2158037573 * b).pow(3)
    val medium = (l - 0.1055613458 * a - 0.0638541728 * b).pow(3)
    val short = (l - 0.0894841775 * a - 1.2914855480 * b).pow(3)
    val r = channel(4.0767416621 * long - 3.3077115913 * medium + 0.2309699292 * short)
    val g = channel(-1.2684380046 * long + 2.6097574011 * medium - 0.3413193965 * short)
    val bl = channel(-0.0041960863 * long - 0.7034186147 * medium + 1.7076147010 * short)
    val al = (alpha.coerceIn(0.0, 1.0) * 255).roundToInt()
    return (al shl 24) or (r shl 16) or (g shl 8) or bl
}

/** Packed ARGB to OKLCH. Alpha is ignored. */
internal fun argbToOklch(argb: Int): Oklch {
    val r = linear((argb shr 16 and 0xFF) / 255.0)
    val g = linear((argb shr 8 and 0xFF) / 255.0)
    val b = linear((argb and 0xFF) / 255.0)
    val long = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val medium = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val short = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    val l = 0.2104542553 * long + 0.7936177850 * medium - 0.0040720468 * short
    val a = 1.9779984951 * long - 2.4285922050 * medium + 0.4505937099 * short
    val bb = 0.0259040371 * long + 0.7827717662 * medium - 0.8086757660 * short
    return Oklch(l, hypot(a, bb), (atan2(bb, a) * 180 / PI + 360) % 360)
}
