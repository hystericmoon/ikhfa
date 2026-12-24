package com.example.ui.art

import kotlin.math.abs
import kotlin.math.min

/** Lightness of a level and how much of the palette's chroma it takes. */
internal class Step(val l: Double, val k: Double)

private fun steps(vararg v: Double) = List(v.size / 2) { Step(v[2 * it], v[2 * it + 1]) }

private val OnHeroSteps = steps(.9, .3, .8, .55, .72, .7, .64, .8, .56, .85)
private val DarkSteps = steps(.42, .5, .48, .8, .43, .85, .34, .72, .25, .55)
private val LightSteps = steps(.86, .34, .67, .72, .5, .88, .375, .78, .29, .55)

private const val MaxChroma = .13
/** A dark palette's accent is pale and so weaker in chroma; this brings it back to full strength. */
private const val PaleAccentBoost = 1.45
/** Lamp light: BrandGold turned slightly to amber, so it glows and does not go lemon when pale. */
private const val GoldHue = 78.0

/** Gold is only ever the light. A palette whose accent is gold gets slate glass in its place. */
private const val SlateHue = 264.0
private const val SlateChroma = .035
private fun Oklch.isGold() = c > .06 && abs(h - 88) < 14

/** Every colour of a drawing, for one palette. [dark] is the theme, [onHero] the pale version. */
internal class Tones(primaryArgb: Int, dark: Boolean, val onHero: Boolean) {
    private val hue: Double
    private val chroma: Double
    val dark = dark || onHero
    val levels = if (onHero) OnHeroSteps else if (this.dark) DarkSteps else LightSteps
    /** Strength of white light and of the glow. */
    val sf = if (this.dark) .78 else 1.0
    val gf = if (this.dark) .85 else 1.0

    init {
        val p = argbToOklch(primaryArgb)
        val gold = p.isGold()
        hue = if (gold) SlateHue else p.h
        chroma = if (gold) SlateChroma else min(MaxChroma, if (p.l > .6) p.c * PaleAccentBoost else p.c)
    }

    fun glass(l: Double, k: Double, a: Double = 1.0) = oklchToArgb(min(1.0, l), chroma * k, hue, a)
    fun light(l: Double, k: Double, a: Double = 1.0) =
        oklchToArgb(if (dark) l - .06 else l, .14 * k, GoldHue, a)
    fun shine(a: Double) = glass(.99, .12, a)
}
