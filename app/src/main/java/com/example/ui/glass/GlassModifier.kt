package com.example.ui.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.room.RoomColors
import com.example.ui.room.roomColors

/**
 * What the parts here are standing on. [inGlass] glass only adds its tint, [hero] is the main
 * colour, [tone] a room's own colour. [flatButtons]: buttons are only their fill in the room colours,
 * for the reader, whose page and bars take their inks from the reading surface, not the theme.
 */
internal data class GlassOn(
    val inGlass: Boolean = false,
    val hero: Boolean = false,
    val tone: RoomColors? = null,
    val flatButtons: Boolean = false
)

internal val LocalGlassOn = compositionLocalOf { GlassOn() }

/** The paint of [role] where you are. */
@Composable
internal fun glassPaint(role: GlassRole): GlassPaint {
    val colors = rememberGlassColors()
    val on = LocalGlassOn.current
    val base = colors.paint(role, on.hero)
    val tone = on.tone ?: return base
    return tonePaint(tone, role, base)
}

/** On a room's own colour glass is a slightly inked shade of it, under the room's ink. */
internal fun tonePaint(tone: RoomColors, role: GlassRole, base: GlassPaint): GlassPaint {
    val color = when (role) {
        GlassRole.MAIN -> tone.accent
        GlassRole.THUMB -> tone.button
        GlassRole.TRACK -> tone.ground
        else -> tone.button
    }
    return base.copy(tint = color, solid = color, ink = tone.ink, muted = tone.muted, rim = 0.5f)
}

/**
 * Glass of [role]. Over the room's drawing it shows the frosted drawing behind it; elsewhere it is
 * a tint on the page. [joinTop] and [joinBottom] let stacked rows read as one long sheet.
 */
@Composable
fun Modifier.glass(role: GlassRole, radius: Dp, joinTop: Boolean = false, joinBottom: Boolean = false): Modifier {
    if (role == GlassRole.BUTTON && LocalGlassOn.current.flatButtons) {
        return this then Modifier.background(roomColors().button, RoundedCornerShape(radius))
    }
    val paint = glassPaint(role)
    val colors = rememberGlassColors()
    val scene = if (LocalGlassOn.current.inGlass) null else LocalGlassScene.current
    return this then GlassElement(
        paint, radius, joinTop, joinBottom, scene, colors.tier, colors.dark, shadowed = role != GlassRole.TRACK
    )
}

private data class GlassElement(
    val paint: GlassPaint,
    val radius: Dp,
    val joinTop: Boolean,
    val joinBottom: Boolean,
    val scene: GlassScene?,
    val tier: GlassTier,
    val dark: Boolean,
    val shadowed: Boolean
) : ModifierNodeElement<GlassNode>() {
    override fun create() = GlassNode(this)
    override fun update(node: GlassNode) {
        node.spec = this
        node.invalidateDraw()
    }
}

private class GlassNode(var spec: GlassElement) :
    Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var position = Offset.Unspecified
    private var width = 0
    private var height = 0

    /** Whether the last draw showed, or could show, the picture. */
    private var overPicture = false

    private val surface = GlassSurfacePainter()
    private var frost: PicturePainter? = null

    // Made once, so redrawing while the header moves builds nothing new.
    private val drawPage: DrawScope.() -> Unit = {
        val scene = spec.scene
        val page = scene?.page
        if (page != null) {
            translate(scene.origin.x - position.x, scene.origin.y - position.y) { page.draw(this, scene.pageSize) }
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val now = coordinates.positionInRoot()
        width = coordinates.size.width
        height = coordinates.size.height
        if (now == position) return
        position = now
        val scene = spec.scene ?: return
        // Only glass over the picture has to redraw when it moves.
        if (overPicture || overlaps(scene, width.toFloat(), height.toFloat())) invalidateDraw()
    }

    private fun overlaps(scene: GlassScene, w: Float, h: Float): Boolean {
        if (position == Offset.Unspecified) return false
        return Snapshot.withoutReadObservation {
            val home = scene.home
            val shift = scene.shift.floatValue
            !home.isEmpty && position.x < home.right && position.x + w > home.left &&
                position.y < home.bottom - shift && position.y + h > home.top - shift
        }
    }

    override fun ContentDrawScope.draw() {
        val scene = spec.scene
        val picture = scene?.picture
        var behind: Rect? = null
        var alpha = 0f
        overPicture = false
        if (spec.tier != GlassTier.SOLID && picture != null && !scene.home.isEmpty &&
            overlaps(scene, size.width, size.height)
        ) {
            overPicture = true
            alpha = scene.alpha.floatValue * scene.fade()
            if (alpha > 0f) {
                behind = scene.home.translate(scene.slide() - position.x, -position.y - scene.shift.floatValue)
            }
        }
        surface.page = if (behind == null) null else drawPage
        val drawPicture = if (behind == null || picture == null) null else {
            val bitmap = picture.soft.asAndroidBitmap()
            val painter = frost?.takeIf { it.bitmap === bitmap } ?: PicturePainter(bitmap).also { frost = it }
            painter.at(behind, alpha)
        }
        with(surface) {
            paint(
                spec.paint, spec.radius.toPx(), spec.joinTop, spec.joinBottom,
                spec.tier, spec.dark, spec.shadowed, drawPicture
            )
        }
        drawContent()
    }
}

/** Draws the soft picture where it lies behind the glass, bent at the edge on the lens tier. */
internal class PicturePainter(val bitmap: Bitmap) {
    private val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val matrix = Matrix()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var lens: Lens? = null
    private var lensFailed = false
    var place = Rect.Zero
        private set

    fun at(place: Rect, alpha: Float): PicturePainter {
        this.place = place
        matrix.setScale(place.width / bitmap.width, place.height / bitmap.height)
        matrix.postTranslate(place.left, place.top)
        shader.setLocalMatrix(matrix)
        paint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
        return this
    }

    fun draw(
        scope: DrawScope, shape: Rect, radius: Float, lensHeight: Float, lensAmount: Float,
        tier: GlassTier
    ) {
        paint.shader = shader
        if (tier == GlassTier.LENS && Build.VERSION.SDK_INT >= 33 && lensHeight > 0f && !lensFailed) {
            val bent = runCatching {
                (lens ?: Lens().also { lens = it }).use(shader, shape, radius, lensHeight, lensAmount)
            }.getOrNull()
            if (bent == null) lensFailed = true else paint.shader = bent
        }
        // Only where the picture is: past its frame there is nothing to show.
        scope.drawIntoCanvas {
            it.nativeCanvas.drawRect(
                maxOf(place.left, 0f), maxOf(place.top, 0f),
                minOf(place.right, scope.size.width), minOf(place.bottom, scope.size.height), paint
            )
        }
    }
}

private const val LensAgsl = """
uniform shader img;
uniform float2 origin;
uniform float2 size;
uniform float radius;
uniform float lensHeight;
uniform float lensAmount;

float sdf(float2 p) {
    float2 q = abs(p - size * 0.5) - size * 0.5 + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

half4 main(float2 xy) {
    float2 p = xy - origin;
    float d = sdf(p);
    if (-d >= lensHeight) return img.eval(xy);
    float2 g = float2(sdf(p + float2(1.0, 0.0)) - sdf(p - float2(1.0, 0.0)),
                      sdf(p + float2(0.0, 1.0)) - sdf(p - float2(0.0, 1.0)));
    g /= max(length(g), 0.001);
    float t = 1.0 - max(0.0, -d) / lensHeight;
    float bend = (1.0 - sqrt(1.0 - t * t)) * lensAmount;
    half4 c = img.eval(xy - g * bend);
    c.r = min(img.eval(xy - g * bend * 1.12).r, c.a);
    c.b = min(img.eval(xy - g * bend * 0.88).b, c.a);
    return c;
}
"""

@RequiresApi(33)
private class Lens {
    private val shader = RuntimeShader(LensAgsl)

    fun use(
        picture: Shader, shape: Rect, radius: Float, lensHeight: Float, lensAmount: Float
    ): Shader {
        val small = minOf(shape.width, shape.height)
        shader.setInputShader("img", picture)
        shader.setFloatUniform("origin", shape.left, shape.top)
        shader.setFloatUniform("size", shape.width, shape.height)
        shader.setFloatUniform("radius", radius)
        shader.setFloatUniform("lensHeight", minOf(lensHeight, small * 0.42f).coerceAtLeast(1f))
        shader.setFloatUniform("lensAmount", minOf(lensAmount, small * 0.5f))
        return shader
    }
}

/** A rounded rectangle path, rebuilt only when it changes. */
internal class ShapePath {
    private val path = Path()
    private var rect = Rect.Zero
    private var radius = -1f

    fun of(rect: Rect, radius: Float): Path {
        if (rect != this.rect || radius != this.radius) {
            this.rect = rect
            this.radius = radius
            path.reset()
            path.addRoundRect(RoundRect(rect, CornerRadius(radius)))
        }
        return path
    }
}
