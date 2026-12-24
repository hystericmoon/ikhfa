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

internal class Level(val path: Path, val top: Float, val bottom: Float, val tone: Int)
internal class Glow(val x: Float, val y: Float, val r: Float, val sx: Float = 1f, val sy: Float = 1f, val core: Float = .62f)
internal class Gem(val x: Float, val y: Float, val r: Float)

internal class Scene(
    val levels: List<Level>,
    val glows: List<Glow>,
    val gem: Gem,
    val rib: Float = 15f,
    val rim: Float = 4f,
    val flat: Boolean = false,
    /** Share of the frame that fades out at the bottom, or 0. */
    val fade: Float = 0f,
    val over: (Painter.() -> Unit)? = null
)

private const val NunData = "M56.50 8.57L56.91 8.45L57.11 8.08L57.46 4.81L57.37 4.49L57.12 4.28L54.76 4.07L51.98 4.00L49.21 4.08L46.45 4.33L43.44 4.77L40.72 5.34L37.78 6.15L35.16 7.05L32.33 8.22L29.83 9.43L27.39 10.80L25.04 12.31L23.00 13.79L21.26 15.20L19.37 16.89L17.77 18.47L16.07 20.35L14.63 22.10L12.02 25.82L10.71 28.02L9.65 30.04L7.83 34.25L6.99 36.70L6.35 38.91L5.42 43.45L4.95 48.07L4.94 52.45L5.34 56.83L6.16 61.16L6.78 63.44L7.50 65.68L9.18 69.79L11.26 73.74L13.72 77.47L16.54 80.95L19.69 84.14L23.14 87.01L26.87 89.52L30.83 91.65L34.98 93.38L39.28 94.68L43.39 95.50L47.85 95.95L52.32 95.94L56.76 95.50L61.11 94.62L65.35 93.33L69.42 91.63L73.28 89.56L76.92 87.14L80.28 84.39L83.36 81.34L86.10 78.04L88.69 74.29L90.71 70.54L92.45 66.39L93.76 62.11L94.63 57.75L95.06 53.36L95.11 51.16L95.04 48.70L94.58 44.37L93.65 39.87L92.26 35.51L91.36 33.28L90.34 31.11L89.07 28.77L87.67 26.51L86.45 24.77L86.00 24.58L85.69 24.70L76.18 32.13L76.01 32.34L76.03 32.83L77.54 35.39L78.73 38.06L79.59 40.66L80.15 43.17L80.50 45.88L80.57 48.62L80.38 51.36L79.89 54.23L79.16 56.86L78.14 59.53L76.90 62.01L75.36 64.45L73.74 66.62L71.77 68.74L69.61 70.66L67.13 72.45L64.64 73.89L62.02 75.10L59.30 76.05L56.33 76.78L53.47 77.19L50.40 77.35L47.49 77.22L44.42 76.81L41.38 76.10L38.56 75.17L35.82 73.98L33.17 72.53L30.64 70.83L28.40 69.00L26.17 66.83L24.25 64.57L22.74 62.47L21.48 60.40L20.28 58.05L19.33 55.77L18.53 53.40L17.92 50.96L17.48 48.45L17.22 45.90L17.16 43.31L17.28 40.90L17.60 38.28L18.08 35.88L18.80 33.29L19.63 30.94L20.65 28.64L21.83 26.40L23.18 24.24L24.70 22.16L26.37 20.18L28.19 18.32L30.16 16.58L32.26 14.99L34.49 13.54L36.62 12.36L39.05 11.23L41.35 10.36L43.94 9.58L46.36 9.04L48.82 8.66L51.30 8.45L53.80 8.42Z"

/** The logo's own nun, three times, one inside the other. */
private fun nun(): Scene {
    val base = PathParser().parsePathString(NunData).toPath().asAndroidPath()
    fun level(k: Float, x: Float, y: Float, tone: Int): Level {
        val m = Matrix().apply { setScale(k, k); postTranslate(x - 50 * k, y - 50 * k) }
        return Level(Path().also { base.transform(m, it) }, y - 46 * k, y + 46 * k, tone)
    }
    return Scene(
        levels = listOf(level(5.25f, 0f, 250f, 1), level(3.42f, -6f, 222f, 2), level(2.12f, -10f, 204f, 4)),
        glows = listOf(Glow(-12f, 196f, 300f, core = .5f)),
        gem = Gem(-13f, 192f, 33f),
        flat = true
    )
}

/** An open book: five fans of pages. */
private fun mushaf(): Scene {
    fun leaf(degrees: Float, length: Float, s0: Float, s1: Float, b: Float): Path {
        val th = degrees * PI.toFloat() / 180
        val c = cos(th) * length
        val s = sin(th) * length
        val q = 14f
        return Path().apply {
            for (m in intArrayOf(1, -1)) {
                moveTo(0f, s1)
                cubicTo(m * c * .22f, s1 - s * .1f - b, m * c * .62f, s1 - s * .55f - b, m * c, s1 - s)
                lineTo(m * c, s0 - s + q)
                quadTo(m * c, s0 - s, m * (c - q * .8f), s0 - s - q * .15f)
                cubicTo(m * c * .62f, s0 - s * .55f - b, m * c * .22f, s0 - s * .1f - b, 0f, s0)
                close()
            }
        }
    }
    val leaves = listOf(
        leaf(4f, 240f, 458f, 250f, 46f), leaf(19f, 240f, 450f, 250f, 46f), leaf(34f, 236f, 442f, 250f, 42f),
        leaf(49f, 230f, 434f, 250f, 34f), leaf(64f, 220f, 426f, 250f, 22f)
    )
    return Scene(
        levels = leaves.mapIndexed { i, p -> Level(p, 60f, 452f, i) },
        glows = listOf(Glow(0f, 330f, 250f, sx = .62f)),
        gem = Gem(0f, 60f, 27f),
        over = { gutterLight() }
    )
}

/** Thirty petals, one for each juz, around five rings of lobes. */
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
    val rings = listOf(Triple(241f, 214f, 0f), Triple(196f, 172f, 6f), Triple(152f, 133f, 0f), Triple(112f, 97f, 6f), Triple(78f, 67f, 0f))
    return Scene(
        levels = rings.mapIndexed { i, (a, b, o) -> Level(lobes(a, b, o), 250 - a, 250 + a, i) },
        glows = listOf(Glow(0f, 250f, 170f)),
        gem = Gem(0f, 250f, 30f),
        rib = 14f,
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

/** A voice: seven bars on each side of the gem. */
private fun voice(): Scene {
    val heights = floatArrayOf(190f, 300f, 236f, 400f, 268f, 330f, 150f)
    val tones = intArrayOf(4, 3, 3, 2, 2, 1, 0)
    val w = 24f
    val gap = 5f
    val levels = mutableListOf<Level>()
    for (i in 6 downTo 0) for (m in intArrayOf(-1, 1)) {
        val x = m * (51 + i * (w + gap))
        val h = heights[i] * if (i == 6) .8f else 1f
        val bar = Path().apply { addRoundRect(RectF(x - w / 2, 250 - h / 2, x + w / 2, 250 + h / 2), w / 2, w / 2, Path.Direction.CW) }
        levels += Level(bar, 250 - h / 2, 250 + h / 2, tones[i])
    }
    return Scene(
        levels = levels,
        glows = listOf(Glow(0f, 250f, 230f, sy = 1.3f, core = .56f)),
        gem = Gem(0f, 250f, 33f),
        rib = 9f,
        rim = 2.5f,
        flat = true
    )
}

/** Left, width, top of each spine. */
internal class Spine(val x: Float, val w: Float, val y: Float) {
    fun path(): Path = Path().apply {
        addRoundRect(RectF(x, y, x + w, 520f), floatArrayOf(13f, 13f, 13f, 13f, 0f, 0f, 0f, 0f), Path.Direction.CW)
    }
}

private val Spines = listOf(
    Spine(-228f, 72f, 96f), Spine(-153f, 64f, 58f), Spine(-86f, 84f, 120f),
    Spine(1f, 60f, 40f), Spine(64f, 78f, 84f), Spine(145f, 68f, 132f)
)

/** The Six Books. Those on the device are lit. */
private fun books(onDevice: Set<Int>): Scene {
    val lit = Spines.indices.filter { it in onDevice }
    val tones = intArrayOf(1, 3, 2, 4, 2, 1)
    return Scene(
        levels = Spines.mapIndexed { i, s -> Level(s.path(), s.y, 500f, tones[i]) },
        glows = lit.map { Glow(Spines[it].x + Spines[it].w / 2, 300f, 235f, sx = .62f) },
        gem = Gem(Spines[lit.firstOrNull() ?: 0].x + 36, 46f, 25f),
        rib = 12f,
        rim = 3f,
        flat = true,
        fade = .3f,
        over = { spines(Spines, lit) }
    )
}

internal fun sceneFor(drawing: RoomDrawing, state: DrawingState): Scene = when (drawing) {
    RoomDrawing.NUN -> nun()
    RoomDrawing.MUSHAF -> mushaf()
    RoomDrawing.ROSETTE -> rosette(state.juz)
    RoomDrawing.VOICE -> voice()
    RoomDrawing.BOOKS -> books(state.books)
}
