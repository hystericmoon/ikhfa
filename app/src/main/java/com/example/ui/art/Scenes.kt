package com.example.ui.art

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import com.example.ui.home.JuzStrength
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The five objects, in a scene 500 wide and about 500 tall with x centred on 0.
 */

internal class Level(val path: Path, val top: Float, val bottom: Float, val tone: Int, val flute: Flute)

/** A light behind the glass, of strength [a]. [clip] keeps it to a rectangle, never to a shape. */
internal class Glow(
    val x: Float,
    val y: Float,
    val r: Float,
    val sx: Float = 1f,
    val core: Float = .62f,
    val a: Float = 1f,
    val clip: RectF? = null
)
internal class Gem(val x: Float, val y: Float, val r: Float)

internal class Scene(
    val levels: List<Level>,
    val glows: List<Glow>,
    val gem: Gem,
    val rim: Float = 4f,
    val flat: Boolean = false,
    val over: (Painter.() -> Unit)? = null
)

private const val NunData = "M56.50 8.57L56.91 8.45L57.11 8.08L57.46 4.81L57.37 4.49L57.12 4.28L54.76 4.07L51.98 4.00L49.21 4.08L46.45 4.33L43.44 4.77L40.72 5.34L37.78 6.15L35.16 7.05L32.33 8.22L29.83 9.43L27.39 10.80L25.04 12.31L23.00 13.79L21.26 15.20L19.37 16.89L17.77 18.47L16.07 20.35L14.63 22.10L12.02 25.82L10.71 28.02L9.65 30.04L7.83 34.25L6.99 36.70L6.35 38.91L5.42 43.45L4.95 48.07L4.94 52.45L5.34 56.83L6.16 61.16L6.78 63.44L7.50 65.68L9.18 69.79L11.26 73.74L13.72 77.47L16.54 80.95L19.69 84.14L23.14 87.01L26.87 89.52L30.83 91.65L34.98 93.38L39.28 94.68L43.39 95.50L47.85 95.95L52.32 95.94L56.76 95.50L61.11 94.62L65.35 93.33L69.42 91.63L73.28 89.56L76.92 87.14L80.28 84.39L83.36 81.34L86.10 78.04L88.69 74.29L90.71 70.54L92.45 66.39L93.76 62.11L94.63 57.75L95.06 53.36L95.11 51.16L95.04 48.70L94.58 44.37L93.65 39.87L92.26 35.51L91.36 33.28L90.34 31.11L89.07 28.77L87.67 26.51L86.45 24.77L86.00 24.58L85.69 24.70L76.18 32.13L76.01 32.34L76.03 32.83L77.54 35.39L78.73 38.06L79.59 40.66L80.15 43.17L80.50 45.88L80.57 48.62L80.38 51.36L79.89 54.23L79.16 56.86L78.14 59.53L76.90 62.01L75.36 64.45L73.74 66.62L71.77 68.74L69.61 70.66L67.13 72.45L64.64 73.89L62.02 75.10L59.30 76.05L56.33 76.78L53.47 77.19L50.40 77.35L47.49 77.22L44.42 76.81L41.38 76.10L38.56 75.17L35.82 73.98L33.17 72.53L30.64 70.83L28.40 69.00L26.17 66.83L24.25 64.57L22.74 62.47L21.48 60.40L20.28 58.05L19.33 55.77L18.53 53.40L17.92 50.96L17.48 48.45L17.22 45.90L17.16 43.31L17.28 40.90L17.60 38.28L18.08 35.88L18.80 33.29L19.63 30.94L20.65 28.64L21.83 26.40L23.18 24.24L24.70 22.16L26.37 20.18L28.19 18.32L30.16 16.58L32.26 14.99L34.49 13.54L36.62 12.36L39.05 11.23L41.35 10.36L43.94 9.58L46.36 9.04L48.82 8.66L51.30 8.45L53.80 8.42Z"

/** The logo's own nun, one large letter. */
private fun nun(): Scene {
    val k = 5.1f
    val path = Path()
    PathParser().parsePathString(NunData).toPath().asAndroidPath()
        .transform(Matrix().apply { setScale(k, k); postTranslate(-50 * k, 250 - 50 * k) }, path)
    return Scene(
        levels = listOf(Level(path, 10f, 490f, 2, Stroke(k))),
        glows = listOf(Glow(-6f, 228f, 300f, core = .6f)),
        gem = Gem(-6f, 226f, 58f),
        flat = true
    )
}

/** One half of the open Mushaf: [side] = 1 for the right page, -1 for the left. */
internal fun mushafPage(side: Int): Path {
    val th = 23 * PI.toFloat() / 180
    val c = cos(th) * 246
    val s = sin(th) * 246
    val s0 = 212f
    val s1 = 452f
    val b = 62f
    val q = 26f
    val m = side
    return Path().apply {
        moveTo(0f, s1)
        cubicTo(m * c * .22f, s1 - s * .1f - b, m * c * .62f, s1 - s * .55f - b, m * c, s1 - s)
        lineTo(m * c, s0 - s + q)
        quadTo(m * c, s0 - s, m * (c - q * .9f), s0 - s - q * .12f)
        cubicTo(m * c * .62f, s0 - s * .55f - b, m * c * .22f, s0 - s * .1f - b, 0f, s0)
        close()
    }
}

/** Left and right Mushaf pages as separate [Level]s sharing the exact same [PageCurve]. */
internal fun mushafSplitLevels(): List<Level> {
    val th = 23 * PI.toFloat() / 180
    val c = cos(th) * 246
    val s = sin(th) * 246
    val s0 = 212f
    val s1 = 452f
    val b = 62f
    val curve = PageCurve(c, s, b, s0, s1, 7)
    return listOf(
        Level(mushafPage(-1), s0 - 90, s1, 2, curve),
        Level(mushafPage(1), s0 - 90, s1, 2, curve)
    )
}

/** An open book: two pages of seven lines each, fluted along their curve. */
private fun mushaf(): Scene {
    val th = 23 * PI.toFloat() / 180
    val c = cos(th) * 246
    val s = sin(th) * 246
    val s0 = 212f
    val s1 = 452f
    val b = 62f
    val pages = Path().apply {
        addPath(mushafPage(1))
        addPath(mushafPage(-1))
    }
    return Scene(
        levels = listOf(Level(pages, s0 - 90, s1, 2, PageCurve(c, s, b, s0, s1, 7))),
        glows = listOf(Glow(0f, 330f, 270f, sx = .8f)),
        gem = Gem(0f, 92f, 42f)
    )
}

/** Thirty petals, one for each juz, around three rings of lobes. */
private fun rosette(juz: List<JuzStrength>): Scene {
    fun lobes(outer: Float, inner: Float, offset: Float): Path = Path().apply {
        val h = 6 * PI / 180
        fun x(r: Float, a: Double) = (r * cos(a)).toFloat()
        fun y(r: Float, a: Double) = (250 + r * sin(a)).toFloat()
        for (i in 0 until 30) {
            val a = (i * 12 + offset - 90) * PI / 180
            if (i == 0) moveTo(x(inner, a - h), y(inner, a - h))
            quadTo(x(outer * .97f, a - h * .95), y(outer * .97f, a - h * .95), x(outer, a), y(outer, a))
            quadTo(x(outer * .97f, a + h * .95), y(outer * .97f, a + h * .95), x(inner, a + h), y(inner, a + h))
        }
        close()
    }
    class Ring(val outer: Float, val inner: Float, val offset: Float, val tone: Int, val ribs: Int)
    val rings = listOf(Ring(241f, 212f, 0f, 0, 90), Ring(170f, 146f, 6f, 1, 60), Ring(104f, 88f, 0f, 3, 30))
    return Scene(
        levels = rings.map {
            Level(lobes(it.outer, it.inner, it.offset), 250 - it.outer, 250 + it.outer, it.tone, Rays(it.ribs, it.offset))
        },
        glows = listOf(Glow(0f, 250f, 185f)),
        gem = Gem(0f, 250f, 36f),
        rim = 3f,
        over = { petals(juz) }
    )
}

internal fun petal(i: Int): Path = Path().apply {
    val a = (i * 12 - 90) * PI / 180
    fun x(r: Float, w: Float) = (r * cos(a) - w * sin(a)).toFloat()
    fun y(r: Float, w: Float) = (250 + r * sin(a) + w * cos(a)).toFloat()
    moveTo(x(196f, 0f), y(196f, 0f))
    cubicTo(x(204f, -15f), y(204f, -15f), x(226f, -13f), y(226f, -13f), x(241f, 0f), y(241f, 0f))
    cubicTo(x(226f, 13f), y(226f, 13f), x(204f, 15f), y(204f, 15f), x(196f, 0f), y(196f, 0f))
    close()
}

/** A voice: five bars, the gem on the middle one. */
private fun voice(): Scene {
    val heights = floatArrayOf(170f, 310f, 430f, 310f, 170f)
    val tones = intArrayOf(1, 2, 3, 2, 1)
    val w = 74f
    val gap = 16f
    return Scene(
        levels = heights.indices.map { i ->
            val x = (i - 2) * (w + gap)
            val h = heights[i]
            val bar = Path().apply { addRoundRect(RectF(x - w / 2, 250 - h / 2, x + w / 2, 250 + h / 2), w / 2, w / 2, Path.Direction.CW) }
            Level(bar, 250 - h / 2, 250 + h / 2, tones[i], Capsule(x, w, h))
        },
        glows = listOf(Glow(0f, 250f, 250f, core = .55f)),
        gem = Gem(0f, 250f, 46f),
        rim = 3.5f,
        flat = true
    )
}

private const val SpineWidth = 68f
private const val SpineGap = 10f
private const val SpineFoot = 472f
private val SpineTops = floatArrayOf(120f, 84f, 120f, 84f, 120f, 84f)

private fun spineLeft(i: Int) = -229 + i * (SpineWidth + SpineGap)

/** The Six Books. Those on the device are lit, and the gem hangs over the first of them. */
private fun books(onDevice: Set<Int>): Scene {
    val tones = intArrayOf(1, 2, 2, 3, 2, 1)
    val lit = SpineTops.indices.filter { it in onDevice }
    val first = spineLeft(lit.firstOrNull() ?: 0) + SpineWidth / 2
    // Each lit spine has a light of its own, cut off half way across the gap to its neighbours.
    val own = lit.map {
        val x = spineLeft(it)
        Glow(
            x + SpineWidth / 2, 320f, 330f, sx = .9f, core = .95f,
            clip = RectF(x - SpineGap / 2, -30f, x + SpineWidth + SpineGap / 2, 540f)
        )
    }
    return Scene(
        levels = SpineTops.mapIndexed { i, y ->
            val x = spineLeft(i)
            val spine = Path().apply {
                addRoundRect(RectF(x, y, x + SpineWidth, SpineFoot), floatArrayOf(22f, 22f, 22f, 22f, 9f, 9f, 9f, 9f), Path.Direction.CW)
            }
            Level(spine, y, SpineFoot, tones[i], Barrel(x + SpineWidth / 2, SpineWidth / 2))
        },
        glows = own + Glow(first, 330f, 230f, core = .2f, a = .55f),
        gem = Gem(first, 52f, 27f),
        rim = 3.5f,
        flat = true
    )
}

internal fun sceneFor(drawing: RoomDrawing, state: DrawingState): Scene = when (drawing) {
    RoomDrawing.NUN -> nun()
    RoomDrawing.MUSHAF -> mushaf()
    RoomDrawing.ROSETTE -> rosette(state.juz)
    RoomDrawing.VOICE -> voice()
    RoomDrawing.BOOKS -> books(state.books)
}
