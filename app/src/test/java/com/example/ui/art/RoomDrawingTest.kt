package com.example.ui.art

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppColorPalette
import com.example.ui.home.JuzStrength
import com.example.ui.theme.resolveColorScheme
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class RoomDrawingTest {
    @get:Rule val rule = createComposeRule()

    private val light = resolveColorScheme(AppColorPalette.IKHFA_INDIGO, false)
    private val juz = List(30) {
        if (it < 3) JuzStrength.COMPLETE else if (it < 7) JuzStrength.STARTED else JuzStrength.UNTOUCHED
    }
    private val state = DrawingState(juz = juz, books = setOf(0))

    @Before fun forget() = PictureCache.clear()

    private fun key(d: RoomDrawing, s: DrawingState = state, scheme: ColorScheme = light, side: Int = 508, onHero: Boolean = false) =
        pictureKey(d, s, onHero, scheme.primary.toArgb(), scheme.background.luminance() < .5f, side)

    /** The pixel at a point of the 500 wide scene. */
    private fun Bitmap.at(x: Float, y: Float): Int {
        val k = width / 508f
        return getPixel((width / 2f + x * k).toInt(), (width - 504 * k + y * k).toInt())
    }

    @Test
    fun everyDrawingIsDrawnAndFadesOutAtTheBottom() {
        RoomDrawing.entries.forEach { d ->
            val started = System.nanoTime()
            val sharp = renderSharp(key(d, side = 1080))
            val drawn = System.nanoTime()
            val soft = soften(sharp)
            val done = System.nanoTime()
            println("render $d 1080px: ${(drawn - started) / 1_000_000} ms, soft ${(done - drawn) / 1_000_000} ms")
            assertEquals(1080, sharp.width)
            assertEquals(SoftSide, soft.width)
            assertTrue(sharp.hasAlpha())
            val pixels = IntArray(1080 * 1080).also { sharp.getPixels(it, 0, 1080, 0, 0, 1080, 1080) }
            assertTrue("$d is nearly empty", pixels.count { it ushr 24 > 200 } > 80_000)
            assertTrue("$d does not fade out", (0 until 1080).all { sharp.getPixel(it, 1079) ushr 24 <= 3 })
            assertEquals("$d corner", 0, sharp.getPixel(1079, 0) ushr 24)
        }
    }

    @Test
    fun petalsFollowTheJuz() {
        val none = DrawingState(juz = List(30) { JuzStrength.UNTOUCHED })
        val bare = renderSharp(key(RoomDrawing.ROSETTE, none))
        val lit = renderSharp(key(RoomDrawing.ROSETTE))
        // The tip of petal i reaches past the outer ring, where nothing else is drawn.
        fun tip(b: Bitmap, i: Int): Int {
            val a = Math.toRadians(i * 12.0 - 90)
            return b.at((236 * Math.cos(a)).toFloat(), (250 + 236 * Math.sin(a)).toFloat())
        }
        fun gold(argb: Int) = (argb shr 16 and 0xFF) - (argb and 0xFF)
        assertTrue("complete", gold(tip(lit, 1)) > 100)
        assertTrue("started is fainter", gold(tip(lit, 4)) in 1 until gold(tip(lit, 1)))
        assertEquals("untouched", tip(bare, 20), tip(lit, 20))
        assertTrue(gold(tip(bare, 1)) < 30)
    }

    @Test
    fun spinesFollowTheBooksAndNoneIsValid() {
        val none = renderSharp(key(RoomDrawing.BOOKS, DrawingState()))
        val second = renderSharp(key(RoomDrawing.BOOKS, DrawingState(books = setOf(3))))
        fun gold(argb: Int) = (argb shr 16 and 0xFF) - (argb and 0xFF)
        assertTrue("fourth spine lit", gold(second.at(31f, 250f)) > 40)
        assertTrue("fourth spine unlit", gold(none.at(31f, 250f)) < 0)
        // With no book lit the gem still hangs, gold, over the first spine.
        assertTrue(gold(none.at(-192f, 46f)) > 80)
        assertTrue(gold(second.at(37f, 46f)) > 80)
    }

    @Test
    fun aReadySpineIsGoldAndItsNeighboursAreNot() {
        fun gold(argb: Int) = (argb shr 16 and 0xFF) - (argb and 0xFF)
        for (ready in 0..5) {
            val shelf = renderSharp(key(RoomDrawing.BOOKS, DrawingState(books = setOf(ready))))
            for (i in 0..5) {
                val seen = gold(shelf.at(-195f + i * 78, 300f))
                if (i == ready) assertTrue("spine $i lit: $seen", seen > 40)
                else assertTrue("spine $i beside lit $ready: $seen", seen < 0)
            }
        }
    }

    @Test
    fun theBarsAndTheBookAreMirrorImages() {
        // The gem is turned, so the light and its halo are left out: centre height and radius.
        listOf(Triple(RoomDrawing.VOICE, 250f, 46f), Triple(RoomDrawing.MUSHAF, 92f, 42f)).forEach { (d, y, r) ->
            val side = 508
            val sharp = renderSharp(key(d, side = side))
            val pixels = IntArray(side * side).also { sharp.getPixels(it, 0, side, 0, 0, side, side) }
            val k = side / 508f
            var wrong = 0
            for (py in 0 until side) for (px in 0 until side / 2) {
                val across = (px + .5f - side / 2f) / k
                val down = (py + .5f - (side - 504 * k)) / k - y
                if (hypot(across, down) < r * 1.42f + 22) continue
                val here = pixels[py * side + px] ushr 24
                val there = pixels[py * side + side - 1 - px] ushr 24
                // Soft edge pixels are left out: the rim lit from the upper left weighs them unevenly.
                if (here in 1..254 || there in 1..254) continue
                if (here != there) wrong++
            }
            assertEquals("$d pixels solid on one side only", 0, wrong)
        }
    }

    /** The ribs bend by these gradients, so each must be the slope of its own field. */
    @Test
    fun fluteGradientsMatchTheirFields() {
        val h = .25f
        RoomDrawing.entries.forEach { d ->
            sceneFor(d, state).levels.forEachIndexed { index, level ->
                val box = RectF().also { level.path.computeBounds(it, true) }
                val inside = Region().apply {
                    setPath(level.path, Region(floor(box.left).toInt(), floor(box.top).toInt(), ceil(box.right).toInt(), ceil(box.bottom).toInt()))
                }
                val flute = level.flute
                fun u(x: Float, y: Float): Float {
                    assertTrue(flute.at(x, y))
                    return flute.u
                }
                // A whole rib more or less is the same place, as where the angle of the rays wraps.
                fun slope(a: Float, b: Float) = (b - a - Math.round(b - a)) / (2 * h)
                var checked = 0
                for (y in box.top.toInt()..box.bottom.toInt() step 7) for (x in box.left.toInt()..box.right.toInt() step 7) {
                    val well = listOf(-3 to 0, 3 to 0, 0 to -3, 0 to 3).all { (i, j) -> inside.contains(x + i, y + j) }
                    // Fields fold on the axis of their shape, and the rays have no middle.
                    if (!well || abs(x - box.centerX()) < 3 || hypot(x.toFloat(), y - 250f) < 25) continue
                    val across = slope(u(x - h, y.toFloat()), u(x + h, y.toFloat()))
                    val down = slope(u(x.toFloat(), y - h), u(x.toFloat(), y + h))
                    assertTrue(flute.at(x.toFloat(), y.toFloat()))
                    val off = hypot(flute.gx - across, flute.gy - down)
                    assertTrue(
                        "$d level $index at $x, $y: (${flute.gx}, ${flute.gy}) but ($across, $down)",
                        off <= .02f * hypot(flute.gx, flute.gy)
                    )
                    checked++
                }
                assertTrue("$d level $index: only $checked points", checked > 40)
            }
        }
    }

    @Test
    fun softeningLeavesNoDarkEdges() {
        val white = Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(white).drawRect(
            163f, 163f, 477f, 477f, android.graphics.Paint().apply { color = 0xFFFFFFFF.toInt() }
        )
        val soft = soften(white)
        var partial = 0
        for (y in 0 until SoftSide) for (x in 0 until SoftSide) {
            val p = soft.getPixel(x, y)
            // Very faint pixels cannot hold an exact colour once alpha is multiplied in.
            if (p ushr 24 > 32) assertTrue(Integer.toHexString(p), (p and 0xFF) > 245)
            if (p ushr 24 in 33..220) partial++
        }
        assertTrue("edges are blurred", partial > 100)
        assertEquals(255, soft.getPixel(80, 80) ushr 24)
    }

    /** Glass trusts these bounds for its contrast, so no blurred pixel may fall outside them. */
    @Test
    fun softPicturesStayInsideTheExtremes() {
        val all = DrawingState(juz = List(30) { JuzStrength.COMPLETE }, books = (0..5).toSet())
        val failures = mutableListOf<String>()
        for (palette in AppColorPalette.entries) for (dark in listOf(false, true)) for (onHero in listOf(false, true)) {
            val scheme = resolveColorScheme(palette, dark)
            val bounds = drawingExtremes(scheme, dark, onHero).map { it.luminance() }
            val behind = scheme.background.luminance()
            val low = minOf(bounds.min(), behind)
            val high = maxOf(bounds.max(), behind)
            var seenLow = 1f
            var seenHigh = 0f
            // Nearly solid glass must be in bounds by itself, whatever the page behind it is.
            var solidLow = 1f
            var solidHigh = 0f
            for (d in RoomDrawing.entries) for (s in listOf(state, all)) {
                if (s == all && d != RoomDrawing.ROSETTE && d != RoomDrawing.BOOKS) continue
                val soft = soften(renderSharp(key(d, s, scheme, 360, onHero)))
                val pixels = IntArray(SoftSide * SoftSide)
                soft.getPixels(pixels, 0, SoftSide, 0, 0, SoftSide, SoftSide)
                for (p in pixels) {
                    if (p ushr 24 < 128) continue
                    val l = Color(p).compositeOver(scheme.background).luminance()
                    seenLow = minOf(seenLow, l)
                    seenHigh = maxOf(seenHigh, l)
                    if (p ushr 24 >= 250) {
                        val own = Color(p or -0x1000000).luminance()
                        solidLow = minOf(solidLow, own)
                        solidHigh = maxOf(solidHigh, own)
                    }
                }
            }
            println("solid $palette dark=$dark onHero=$onHero %.3f..%.3f".format(solidLow, solidHigh))
            if (solidLow < bounds.min() - .001f || solidHigh > bounds.max() + .001f) {
                failures += "$palette dark=$dark onHero=$onHero solid: $solidLow..$solidHigh outside $bounds"
            }
            println(
                "extremes $palette dark=$dark onHero=$onHero bounds=%.3f..%.3f seen=%.3f..%.3f bg=%.3f"
                    .format(bounds.min(), bounds.max(), seenLow, seenHigh, behind)
            )
            // Not padded: the bound on the side that limits the glass stays close to what is drawn.
            if (!onHero && !dark && seenLow - bounds.min() > .035f) failures += "$palette light: dark bound is loose"
            if (!onHero && dark && bounds.max() - seenHigh > .05f) failures += "$palette dark: light bound is loose"
            if (seenLow < low - .001f || seenHigh > high + .001f) {
                failures += "$palette dark=$dark onHero=$onHero: $seenLow..$seenHigh outside $low..$high"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun oneRenderIsSharedAndCached() = runBlocking {
        val key = key(RoomDrawing.VOICE)
        val pictures = List(4) { async(kotlinx.coroutines.Dispatchers.Default) { PictureCache.load(key) } }.awaitAll()
        pictures.forEach { assertSame(pictures[0], it) }
        assertSame(pictures[0], PictureCache.get(key))
        // A drawing that shows nothing about the reader ignores the state.
        assertSame(pictures[0], PictureCache.get(key(RoomDrawing.VOICE, DrawingState())))
        assertEquals(null, PictureCache.get(key(RoomDrawing.ROSETTE, DrawingState())))
    }

    @Test
    fun aPreloadedPictureIsThereOnTheFirstComposition() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking { preloadRoomPictures(context, light, listOf(Triple(RoomDrawing.NUN, DrawingState(), false))) }
        val seen = mutableListOf<RoomPicture?>()
        rule.setContent {
            MaterialTheme(colorScheme = light) {
                val picture = rememberRoomPicture(RoomDrawing.NUN)
                seen += picture.value
            }
        }
        rule.waitForIdle()
        assertNotNull(seen.first())
        assertEquals(1080, seen.first()!!.sharp.width)
    }

    @Test
    fun theOldPictureStaysUntilTheNewOneIsReady() {
        val scheme = mutableStateOf(light)
        var shown: RoomPicture? = null
        var blank = 0
        rule.setContent {
            MaterialTheme(colorScheme = scheme.value) {
                val picture = rememberRoomPicture(RoomDrawing.MUSHAF)
                shown = picture.value
                if (shown == null) blank++
            }
        }
        rule.waitUntil(20_000) { shown != null }
        val first = shown!!
        blank = 0
        scheme.value = resolveColorScheme(AppColorPalette.CEDAR_FOREST, false)
        rule.waitUntil(20_000) { shown !== first }
        assertNotSame(first, shown)
        assertEquals("never blank in between", 0, blank)
    }

    @Test
    fun inlineDrawingIsReadyAtOnce() {
        var first: RoomPicture? = null
        rule.setContent {
            CompositionLocalProvider(LocalDrawInline provides true) {
                MaterialTheme(colorScheme = light) {
                    first = rememberRoomPicture(RoomDrawing.BOOKS).value
                }
            }
        }
        rule.waitForIdle()
        assertNotNull(first)
        assertEquals(160, first!!.soft.asAndroidBitmap().width)
    }
}
