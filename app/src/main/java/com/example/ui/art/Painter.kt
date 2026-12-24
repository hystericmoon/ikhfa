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
import com.example.ui.home.JuzStrength
import kotlin.math.ceil
import kotlin.math.min

/** How much each fluted rib squeezes what is behind it. */
private const val Lens = 3.4f

private val Screen = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
private val Atop = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
private val Keep = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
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
        ribs(scene, body)
        body.recycle()
        place(canvas)
        rims(scene)
        scene.over?.invoke(this)
        gem(scene.gem)
        return out
    }

    private fun newBitmap(): Bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)

    private fun levels(scene: Scene) = scene.levels.forEachIndexed { i, level ->
        val index = min(4, level.tone)
        val step = t.levels[index]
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
            val above = t.levels[maxOf(0, index - 1)]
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
        val f = t.gf
        val place = Matrix().apply { setScale(g.sx, g.sy); postTranslate(g.x, g.y) }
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
    }

    /** Cuts the glass into upright ribs, each a small lens with a lit side and a shaded side. */
    private fun ribs(scene: Scene, body: Bitmap) {
        val rib = scene.rib * k
        val n = ceil(side / rib / 2).toInt() + 1
        val lens = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val behind = BitmapShader(body, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        lens.shader = behind
        lens.xfermode = Atop
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        sheen.shader = linear(
            0f, 0f, rib, 0f,
            0f to t.shine(if (t.dark) .2 else .5), .16f to t.shine(.1 * t.sf), .55f to t.shine(0.0),
            .86f to t.glass(.22, .7, if (t.dark) .2 else .09), 1f to t.glass(.22, .7, if (t.dark) .34 else .2)
        )
        sheen.xfermode = Atop
        val m = Matrix()
        for (q in -n - 1..n) {
            val x = tx + q * rib
            if (x + rib < 0 || x > side) continue
            val from = x + rib / 2 - rib * Lens / 2 + rib * .2f
            m.setScale(1 / Lens, 1f)
            m.postTranslate(x - from / Lens, 0f)
            behind.setLocalMatrix(m)
            lens.shader = behind
            canvas.drawRect(x, 0f, x + rib + .6f, side.toFloat(), lens)
            canvas.save()
            canvas.translate(x, 0f)
            canvas.drawRect(0f, 0f, rib + .6f, side.toFloat(), sheen)
            canvas.restore()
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

    /** Light rising from the fold of the open book. */
    fun gutterLight() {
        canvas.save()
        canvas.scale(.2f, 1f)
        fillPaint.color = -0x1000000
        fillPaint.xfermode = null
        fillPaint.shader = radial(
            0f, 330f, 120f,
            0f to t.light(.97, .45, .95), .5f to t.light(.88, .9, .5), 1f to t.light(.8, 1.0, 0.0)
        )
        canvas.drawRect(-130f, 200f, 130f, 460f, fillPaint)
        canvas.restore()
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

    fun spines(spines: List<Spine>, lit: List<Int>) {
        val flat = Path()
        spines.forEachIndexed { i, s ->
            val on = i in lit
            if (on) inside(s.path()) {
                flat.rewind()
                flat.addRect(s.x + 13, s.y + 14, s.x + s.w - 13, s.y + 534, Path.Direction.CW)
                fill(
                    flat,
                    vertical(
                        s.y, 500f,
                        0f to t.light(.8, 1.0, .25), .35f to t.light(.86, 1.0, .8),
                        .75f to t.light(.95, .6, .95), 1f to t.light(.97, .4, .9)
                    )
                )
            }
            val band = if (on) t.light(.99, .2, .9) else t.light(.8, 1.0, .85)
            for (y in floatArrayOf(44f, 56f, 206f, 218f)) {
                flat.rewind()
                flat.addRect(s.x + 3, s.y + y, s.x + s.w - 3, s.y + y + 3.4f, Path.Direction.CW)
                fill(flat, band)
            }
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

    /** Fades the finished picture out towards the bottom, then adds a fine grain. */
    fun finish(bitmap: Bitmap, sceneFade: Float, frameFade: Float) {
        canvas = Canvas(bitmap)
        val size = side.toFloat()
        val paint = Paint().apply { xfermode = Keep; isDither = true }
        if (sceneFade > 0) {
            paint.shader = vertical(
                size * (1 - sceneFade), size,
                0f to alpha(1f), .35f to alpha(.86f), .65f to alpha(.48f), .88f to alpha(.1f), 1f to 0
            )
            canvas.drawRect(0f, 0f, size, size, paint)
        }
        paint.shader = vertical(size * (1 - frameFade), size, 0f to alpha(1f), 1f to 0)
        canvas.drawRect(0f, 0f, size, size, paint)
        paint.xfermode = Atop
        paint.shader = BitmapShader(Grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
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
