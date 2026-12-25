package com.example.ui.art

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import com.example.ui.home.JuzStrength
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

/** How much each fluted rib squeezes what is behind it. */
private const val Lens = 3.4f
/** The furthest a rib reaches for what it shows, in scene units. */
private const val Reach = 34f

private val Screen = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
private val Atop = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
private val Cut = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)

private fun linear(x0: Float, y0: Float, x1: Float, y1: Float, vararg stops: Pair<Float, Int>) = LinearGradient(
    x0, y0, x1, y1, IntArray(stops.size) { stops[it].second }, FloatArray(stops.size) { stops[it].first },
    Shader.TileMode.CLAMP
)

private fun vertical(top: Float, bottom: Float, vararg stops: Pair<Float, Int>) = linear(0f, top, 0f, bottom, *stops)

private fun radial(x: Float, y: Float, r: Float, vararg stops: Pair<Float, Int>) = RadialGradient(
    x, y, r, IntArray(stops.size) { stops[it].second }, FloatArray(stops.size) { stops[it].first },
    Shader.TileMode.CLAMP
)

private fun alpha(a: Float) = (a * 255).toInt() shl 24

/** Strength across one rib, from its stops, looked up by 256ths of the rib. */
private fun ramp(vararg stops: Pair<Float, Float>) = FloatArray(256) { i ->
    val f = i / 255f
    var n = 1
    while (n < stops.size - 1 && f > stops[n].first) n++
    val (from, a) = stops[n - 1]
    val (to, b) = stops[n]
    a + (b - a) * ((f - from) / (to - from)).coerceIn(0f, 1f)
}

/** One channel of [under] moved towards the same channel of [light] and then of [shade]. */
private fun lit(under: Int, light: Int, shade: Int, shift: Int, hi: Float, lo: Float): Int {
    var v = (under shr shift and 0xFF).toFloat()
    v += ((light shr shift and 0xFF) - v) * hi
    v += ((shade shr shift and 0xFF) - v) * lo
    return (v + .5f).toInt() shl shift
}

/** Draws one [Scene] into a square bitmap of [side] pixels. Not shared between threads. */
internal class Painter(private val side: Int, private val t: Tones) {
    private val k = side / 508f
    private val tx = side / 2f
    private val ty = side - 504 * k

    private lateinit var canvas: Canvas

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeMiter = 10f
    }
    private val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = Cut; color = -0x1000000 }
    private val bounds = RectF()

    private fun place(c: Canvas) {
        c.translate(tx, ty)
        c.scale(k, k)
    }

    private fun fill(p: Path, shader: Shader) {
        fillPaint.color = -0x1000000
        fillPaint.shader = shader
        fillPaint.xfermode = null
        canvas.drawPath(p, fillPaint)
    }

    /** Lays a shader over everything, in scene coordinates. */
    private fun wash(shader: Shader, mode: PorterDuffXfermode?) {
        fillPaint.color = -0x1000000
        fillPaint.shader = shader
        fillPaint.xfermode = mode
        canvas.drawPaint(fillPaint)
    }

    private fun fill(p: Path, color: Int) {
        fillPaint.shader = null
        fillPaint.xfermode = null
        fillPaint.color = color
        canvas.drawPath(p, fillPaint)
    }

    private fun stroke(p: Path, width: Float, color: Int) {
        strokePaint.shader = null
        strokePaint.color = color
        strokePaint.strokeWidth = width
        canvas.drawPath(p, strokePaint)
    }

    /** Widening strokes of one faint colour: a soft edge or halo. */
    private fun strokes(p: Path, n: Int, step: Float, color: Int) {
        for (i in 1..n) stroke(p, i * step, color)
    }

    /**
     * Draws [block] and keeps only what falls inside [p]. Canvas.clipPath has hard edges, so the
     * outside is erased from a layer instead.
     */
    private inline fun inside(p: Path, block: () -> Unit) {
        p.computeBounds(bounds, true)
        bounds.inset(-2f, -2f)
        val save = canvas.saveLayer(bounds, null)
        block()
        p.toggleInverseFillType()
        canvas.drawPath(p, cutPaint)
        p.toggleInverseFillType()
        canvas.restoreToCount(save)
    }

    fun paint(scene: Scene): Bitmap {
        val body = newBitmap()
        canvas = Canvas(body)
        place(canvas)
        levels(scene)
        glows(scene.glows, body)

        val out = newBitmap()
        canvas = Canvas(out)
        canvas.drawBitmap(body, 0f, 0f, null)
        place(canvas)
        ribs(scene.levels, body)
        body.recycle()
        rims(scene)
        scene.over?.invoke(this)
        gem(scene.gem)
        return out
    }

    private fun newBitmap(): Bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)

    /** Crops a full-frame bitmap using known scene-space bounds, avoiding a full pixel scan. */
    private fun cropToLayer(full: Bitmap, sceneBounds: RectF, padScene: Float): ArtLayer {
        val l = floor(tx + (sceneBounds.left - padScene) * k).toInt().coerceIn(0, side - 1)
        val t = floor(ty + (sceneBounds.top - padScene) * k).toInt().coerceIn(0, side - 1)
        val r = ceil(tx + (sceneBounds.right + padScene) * k).toInt().coerceIn(l + 1, side)
        val b = ceil(ty + (sceneBounds.bottom + padScene) * k).toInt().coerceIn(t + 1, side)
        val cropped = Bitmap.createBitmap(full, l, t, r - l, b - t).apply {
            density = Bitmap.DENSITY_NONE
            prepareToDraw()
        }
        full.recycle()
        val fSide = side.toFloat()
        return ArtLayer(
            bitmap = cropped.asImageBitmap(),
            left = l / fSide,
            top = t / fSide,
            right = r / fSide,
            bottom = b / fSide
        )
    }

    /** Paints one or more fluted-glass levels (without the gem or overlay) into a cropped layer. */
    private fun paintPart(levels: List<Level>, glows: List<Glow>, rim: Float, flat: Boolean): ArtLayer {
        val partScene = Scene(levels = levels, glows = glows, gem = Gem(0f, 0f, 0f), rim = rim, flat = flat)
        val body = newBitmap()
        canvas = Canvas(body)
        place(canvas)
        levels(partScene)
        glows(partScene.glows, body)

        val out = newBitmap()
        canvas = Canvas(out)
        canvas.drawBitmap(body, 0f, 0f, null)
        place(canvas)
        ribs(partScene.levels, body)
        body.recycle()
        rims(partScene)
        finish(out)
        val union = RectF()
        val tmp = RectF()
        levels.forEachIndexed { idx, lvl ->
            lvl.path.computeBounds(tmp, true)
            if (idx == 0) union.set(tmp) else union.union(tmp)
        }
        return cropToLayer(out, union, padScene = 18f)
    }

    private fun paintGemLayer(g: Gem): ArtLayer {
        val out = newBitmap()
        canvas = Canvas(out)
        place(canvas)
        gem(g)
        val gemBounds = RectF(g.x - g.r * 2.2f, g.y - g.r * 2.2f, g.x + g.r * 2.2f, g.y + g.r * 2.2f)
        return cropToLayer(out, gemBounds, padScene = 8f)
    }

    private fun paintPetalsLayer(juz: List<JuzStrength>): ArtLayer? {
        if (juz.none { it != JuzStrength.UNTOUCHED }) return null
        val out = newBitmap()
        canvas = Canvas(out)
        place(canvas)
        petals(juz)
        return cropToLayer(out, RectF(-250f, 0f, 250f, 500f), padScene = 4f)
    }

    /**
     * Renders [drawing] as separate fluted-glass parts, optional juz petals accent, and independent
     * golden gem light source so motion art can animate each optical layer cleanly.
     */
    fun paintLayers(drawing: RoomDrawing, state: DrawingState): ArtLayers {
        val scene = sceneFor(drawing, state)
        val parts = when (drawing) {
            RoomDrawing.NUN -> listOf(paintPart(scene.levels, scene.glows, scene.rim, scene.flat))
            RoomDrawing.MUSHAF -> mushafSplitLevels().map { paintPart(listOf(it), scene.glows, scene.rim, scene.flat) }
            RoomDrawing.ROSETTE -> scene.levels.map { paintPart(listOf(it), scene.glows, scene.rim, flat = true) }
            RoomDrawing.VOICE -> scene.levels.map { paintPart(listOf(it), scene.glows, scene.rim, scene.flat) }
            RoomDrawing.BOOKS -> scene.levels.map { paintPart(listOf(it), scene.glows, scene.rim, scene.flat) }
        }
        val accent = if (drawing == RoomDrawing.ROSETTE) paintPetalsLayer(state.juz) else null
        val gemLayer = paintGemLayer(scene.gem)
        return ArtLayers(
            drawing = drawing,
            parts = parts,
            accent = accent,
            gem = gemLayer,
            gemCenterX = (254f + scene.gem.x) / 508f,
            gemCenterY = (4f + scene.gem.y) / 508f,
            gemRadius = scene.gem.r / 508f,
            goldCore = Color(t.light(.90, 1.0, 1.0)),
            goldGlow = Color(t.light(.80, 1.0, 1.0)),
            specShine = Color(t.shine(1.0)),
            litIndices = if (drawing == RoomDrawing.BOOKS) state.books else emptySet()
        )
    }

    private fun levels(scene: Scene) = scene.levels.forEachIndexed { i, level ->
        val step = t.levels[level.tone]
        fill(
            level.path,
            vertical(
                level.top, level.bottom,
                0f to t.glass(step.l - if (i > 0) .03 else .0, step.k),
                .45f to t.glass(step.l, step.k),
                1f to t.glass(min(.95, step.l + if (t.dark) .03 else .2), step.k * .9)
            )
        )
        if (i > 0) {
            val above = t.levels[maxOf(0, level.tone - 1)]
            inside(level.path) { strokes(level.path, 14, 5f, t.glass(above.l, above.k, if (t.dark) .05 else .055)) }
        }
    }

    /**
     * The glows light only the glass. They are drawn over the whole frame and the levels' own
     * see-through edges are then put back: clipping to the shapes would leave dark fringes, which
     * the ribs would repeat as dotted lines.
     */
    private fun glows(glows: List<Glow>, body: Bitmap) {
        if (glows.isEmpty()) return
        val shape = IntArray(side * side)
        body.getPixels(shape, 0, side, 0, 0, side, side)
        glows.forEach { glow(it) }
        val lit = IntArray(side * side)
        body.getPixels(lit, 0, side, 0, 0, side, side)
        for (i in lit.indices) lit[i] = (shape[i] and 0xFF000000.toInt()) or (lit[i] and 0xFFFFFF)
        body.setPixels(lit, 0, side, 0, 0, side, side)
    }

    private fun glow(g: Glow) {
        val save = canvas.save()
        g.clip?.let { canvas.clipRect(it) }
        val f = t.gf * g.a
        val place = Matrix().apply { setScale(g.sx, 1f); postTranslate(g.x, g.y) }
        fun warm(l: Double, c: Double, h: Double, a: Double) = oklchToArgb(l, .13 * c, h, a * f)
        // The far light is added, so gold over the glass turns warm and never muddy.
        val far = radial(
            0f, 0f, g.r,
            0f to warm(.62, 1.0, 62.0, 1.0), .35f to warm(.5, .9, 40.0, .75),
            .65f to warm(.4, .6, 18.0, .42), 1f to warm(.3, .3, -4.0, 0.0)
        )
        far.setLocalMatrix(place)
        wash(far, Screen)
        val near = radial(
            0f, 0f, g.r * g.core,
            0f to t.light(.88, 1.0, .98 * f), .35f to t.light(.84, 1.05, .88 * f), .62f to t.light(.8, 1.0, .5 * f),
            .84f to t.light(.78, .8, .16 * f), 1f to t.light(.78, .6, 0.0)
        )
        near.setLocalMatrix(place)
        wash(near, null)
        canvas.restoreToCount(save)
    }

    /**
     * Cuts each level into ribs that follow its shape, each a small lens with a lit side and a
     * shaded side. They look into [body], the lit picture, and later levels cover earlier ones.
     */
    private fun ribs(levels: List<Level>, body: Bitmap) {
        val source = IntArray(side * side)
        body.getPixels(source, 0, side, 0, 0, side, side)
        val shine = ramp(0f to if (t.dark) .2f else .5f, .16f to .1f * t.sf.toFloat(), .55f to 0f, 1f to 0f)
        val shade = ramp(0f to 0f, .55f to 0f, .86f to if (t.dark) .2f else .09f, 1f to if (t.dark) .34f else .2f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = Atop }
        val toScene = Matrix()
        for (level in levels) {
            level.path.computeBounds(bounds, true)
            val left = (floor(tx + bounds.left * k).toInt() - 1).coerceIn(0, side - 1)
            val top = (floor(ty + bounds.top * k).toInt() - 1).coerceIn(0, side - 1)
            val right = (ceil(tx + bounds.right * k).toInt() + 1).coerceIn(left + 1, side)
            val bottom = (ceil(ty + bounds.bottom * k).toInt() + 1).coerceIn(top + 1, side)
            val width = right - left
            val pixels = IntArray(width * (bottom - top))
            flute(level.flute, source, pixels, left, top, width, shine, shade)
            val layer = Bitmap.createBitmap(pixels, width, bottom - top, Bitmap.Config.ARGB_8888)
            toScene.setTranslate(left - tx, top - ty)
            toScene.postScale(1 / k, 1 / k)
            paint.shader = BitmapShader(layer, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                .apply { setLocalMatrix(toScene) }
            canvas.drawPath(level.path, paint)
            layer.recycle()
        }
    }

    /** Fills [out], a box of the picture at [left], [top], with what one level's ribs show. */
    private fun flute(
        flute: Flute,
        source: IntArray,
        out: IntArray,
        left: Int,
        top: Int,
        width: Int,
        shine: FloatArray,
        shade: FloatArray
    ) {
        val light = t.shine(1.0)
        val dim = t.glass(.22, .7)
        val edge = shade[255]
        val toScene = 1 / k
        for (i in out.indices) {
            val px = left + i % width
            val py = top + i / width
            val own = source[py * side + px]
            if (own ushr 24 == 0 || !flute.at((px + .5f - tx) * toScene, (py + .5f - ty) * toScene)) continue
            val gx = flute.gx
            val gy = flute.gy
            val g2 = gx * gx + gy * gy
            val f = flute.u - flute.u.toInt()
            var seen = own
            if (g2 > 1e-9f && g2 < 1f) {
                // How far across the ribs the lens looks, from here.
                val want = (f - .5f) * Lens + .2f + .5f - f
                var m = want / g2
                val far = abs(want) / sqrt(g2)
                if (far > Reach) m *= Reach / far
                val sx = (px + gx * m * k + .5f).toInt().coerceIn(0, side - 1)
                val sy = (py + gy * m * k + .5f).toInt().coerceIn(0, side - 1)
                val there = source[sy * side + sx]
                if (there ushr 24 >= 200) seen = there
            }
            // Ribs to the pixel. The edge between two ribs is blended over one pixel.
            val pw = sqrt(g2) * toScene
            var hi = shine[(f * 255).toInt()]
            var lo = shade[(f * 255).toInt()]
            if (f < pw) {
                val m = f / pw
                hi *= m
                lo = lo * m + edge * (1 - m)
            }
            // Ribs too thin to see fade out.
            val fine = ((1 / pw - 3) / 4).coerceIn(0f, 1f)
            hi *= fine
            lo *= fine
            out[i] = -0x1000000 or
                lit(seen, light, dim, 16, hi, lo) or lit(seen, light, dim, 8, hi, lo) or lit(seen, light, dim, 0, hi, lo)
        }
    }

    private fun rims(scene: Scene) {
        val edge = linear(
            -190f, 0f, 190f, 430f,
            *listOf(0f to .95, .3f to .55, .52f to .12, .8f to .5, 1f to .1)
                .map { it.first to t.shine(it.second * t.sf) }.toTypedArray()
        )
        val sheet = linear(
            -240f, 0f, 240f, 440f,
            *listOf(0f to .2, .34f to .05, .5f to .0, .72f to .05, 1f to .0)
                .map { it.first to t.shine(it.second * t.sf) }.toTypedArray()
        )
        scene.levels.forEachIndexed { i, level ->
            inside(level.path) {
                if (i < 3) fill(level.path, sheet)
                strokePaint.shader = edge
                strokePaint.color = alpha(.1f)
                for (n in 1..5) {
                    strokePaint.strokeWidth = n * 3f
                    canvas.drawPath(level.path, strokePaint)
                }
                strokePaint.color = alpha(if (level.tone > 2) .7f else 1f)
                strokePaint.strokeWidth = scene.rim
                canvas.drawPath(level.path, strokePaint)
            }
            if (i > 0 && !scene.flat) {
                // The shadow this level drops on the one behind it.
                val around = Path(scene.levels[i - 1].path).apply {
                    addPath(level.path)
                    fillType = Path.FillType.EVEN_ODD
                }
                inside(around) { strokes(level.path, 6, 4f, t.glass(.2, .6, if (t.dark) .05 else .03)) }
            }
        }
    }

    fun petals(juz: List<JuzStrength>) {
        for (i in 0 until min(30, juz.size)) {
            if (juz[i] == JuzStrength.UNTOUCHED) continue
            val full = juz[i] == JuzStrength.COMPLETE
            val p = petal(i)
            strokes(p, if (full) 5 else 2, 4f, t.light(.84, 1.0, .07))
            fill(p, t.light(if (full) .86 else .8, 1.0, if (full) 1.0 else .38))
            stroke(p, 1.6f, t.light(.96, .5, if (full) .9 else .5))
        }
    }

    /** The light source: a turned square with a halo. */
    private fun gem(g: Gem) {
        val p = Path().apply { addRoundRect(RectF(-g.r, -g.r, g.r, g.r), g.r * .2f, g.r * .2f, Path.Direction.CW) }
        p.transform(Matrix().apply { setRotate(33f); postTranslate(g.x, g.y) })
        strokes(p, 9, 4.5f, t.light(.86, .9, .07))
        fill(
            p,
            vertical(
                g.y - g.r * 1.4f, g.y + g.r * 1.4f,
                0f to if (t.dark) t.light(.9, .8) else t.light(.8, 1.05),
                1f to if (t.dark) t.light(.8, 1.0) else t.light(.95, .5)
            )
        )
        inside(p) { stroke(p, 2.5f, t.shine(.8)) }
    }

    /** Adds a fine grain. */
    fun finish(bitmap: Bitmap) {
        canvas = Canvas(bitmap)
        val size = side.toFloat()
        val paint = Paint().apply {
            xfermode = Atop
            shader = BitmapShader(Grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        }
        canvas.drawRect(0f, 0f, size, size, paint)
    }
}

/** A fixed speckle, the same on every run. */
private val Grain: Bitmap by lazy {
    var r = 7L
    val pixels = IntArray(128 * 128) {
        r = r * 16807 % 2147483647
        val v = (r and 255).toInt()
        (9 shl 24) or (v shl 16) or (v shl 8) or v
    }
    Bitmap.createBitmap(pixels, 128, 128, Bitmap.Config.ARGB_8888)
}
