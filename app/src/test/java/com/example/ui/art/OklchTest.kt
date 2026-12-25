package com.example.ui.art

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class OklchTest {
    private fun assertNear(expected: Int, actual: Int, by: Int = 1) {
        for (shift in intArrayOf(24, 16, 8, 0)) {
            val a = expected ushr shift and 0xFF
            val b = actual ushr shift and 0xFF
            assertTrue("${Integer.toHexString(expected)} vs ${Integer.toHexString(actual)}", abs(a - b) <= by)
        }
    }

    @Test
    fun coloursSurviveTheRoundTrip() {
        val steps = intArrayOf(0, 1, 17, 64, 127, 128, 200, 254, 255)
        for (r in steps) for (g in steps) for (b in steps) {
            val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            val o = argbToOklch(argb)
            assertNear(argb, oklchToArgb(o.l, o.c, o.h))
        }
    }

    @Test
    fun knownValues() {
        val white = argbToOklch(0xFFFFFFFF.toInt())
        assertEquals(1.0, white.l, .001)
        assertEquals(0.0, white.c, .001)
        val red = argbToOklch(0xFFFF0000.toInt())
        assertEquals(.628, red.l, .001)
        assertEquals(.2577, red.c, .001)
        assertEquals(29.23, red.h, .05)
    }

    @Test
    fun coloursOutsideTheGamutAreClipped() {
        assertEquals(0xFFFFFFFF.toInt(), oklchToArgb(1.2, 0.0, 0.0))
        assertEquals(0xFF000000.toInt(), oklchToArgb(-0.1, 0.0, 0.0))
        // Far more chroma than sRGB holds: each channel stops at its end.
        val strong = oklchToArgb(.6, .5, 29.0)
        assertEquals(0xFF, strong shr 16 and 0xFF)
        assertEquals(0, strong shr 8 and 0xFF)
        assertEquals(0x80, oklchToArgb(.5, .1, 200.0, .5) ushr 24)
    }

    @Test
    fun nearGreyAccentsStayGrey() {
        for (dark in listOf(false, true)) {
            val t = Tones(0xFF77787A.toInt(), dark, false)
            assertTrue(argbToOklch(t.glass(.6, 1.0)).c < .012)
        }
        assertTrue(argbToOklch(Tones(0xFF0000FF.toInt(), false, false).glass(.5, 1.0)).c <= .132)
    }
}
