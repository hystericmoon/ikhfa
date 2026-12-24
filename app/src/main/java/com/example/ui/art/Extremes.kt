package com.example.ui.art

/*
 * Bounds on the colours of a blurred picture, built from the same tone tables as the drawings.
 * The blur evens out ribs and thin rims, so each bound is a fill with their average on top.
 * RoomDrawingTest holds every palette to these.
 */

private fun over(top: Int, bottom: Int): Int {
    val a = (top ushr 24) / 255f
    fun mix(shift: Int) = ((top shr shift and 0xFF) * a + (bottom shr shift and 0xFF) * (1 - a) + .5f).toInt()
    return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
}

/** The deepest level under the average shade and sheen of a rib. */
internal fun darkest(t: Tones): Int {
    val deep = t.levels.last()
    // The pale table is also shaded by the ring in front and the far glow, so it goes lower.
    val fill = t.glass(deep.l - if (t.onHero) .04 else .01, deep.k)
    val shaded = over(t.glass(.22, .7, if (t.dark) .07 else .035), fill)
    return over(t.shine(if (t.dark) .035 else .06), shaded)
}

/** The palest light there is: the gem, the fold of the book, a lit spine. All warm white. */
internal fun lightest(t: Tones): Int = t.light(if (t.dark && !t.onHero) .93 else .96, .4)
