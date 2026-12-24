package com.example.ui.room

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.localization.lString

private const val GemTurn = 33f
private const val GemCorner = 0.16f

/** Width of a turned square per unit of side. */
private const val GemSpan = 1.3833f

/** The gem as a Compose shape, sized to stay inside its bounds. */
object GemShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val side = size.minDimension / GemSpan
        val half = side / 2f
        val path = Path().apply {
            addRoundRect(RoundRect(Rect(-half, -half, half, half), CornerRadius(side * GemCorner)))
            transform(Matrix().apply { rotateZ(GemTurn) })
            translate(size.center())
        }
        return Outline.Generic(path)
    }

    private fun Size.center() = Offset(width / 2f, height / 2f)
}

/** Draws a gem with sides of [side] pixels around [center]. */
fun DrawScope.drawGem(color: Color, center: Offset, side: Float, stroke: Float? = null) {
    rotate(GemTurn, pivot = center) {
        val inset = stroke?.div(2f) ?: 0f
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - side / 2f + inset, center.y - side / 2f + inset),
            size = Size(side - 2 * inset, side - 2 * inset),
            cornerRadius = CornerRadius(side * GemCorner),
            style = if (stroke == null) androidx.compose.ui.graphics.drawscope.Fill else Stroke(stroke)
        )
    }
}

/**
 * A decorative gem with sides of [size]. [second] paints the end half in another colour (palette
 * swatches); [ring] draws the selection ring around it. Put the meaning in the parent's semantics.
 */
@Composable
fun Gem(
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    second: Color? = null,
    ring: Color? = null
) {
    Canvas(modifier.size(size)) {
        val side = this.size.minDimension
        drawGem(color, center, side)
        if (second != null) {
            rotate(GemTurn) { clipRect(left = center.x) { drawRoundRect(second, cornerRadius = CornerRadius(side * GemCorner)) } }
        }
        if (ring != null) {
            val outer = side + 9.dp.toPx()
            drawGem(ring, center, outer + 3.dp.toPx(), stroke = 3.dp.toPx())
        }
    }
}

/** How well an ayah or surah is known. */
enum class GemState { NOT_STARTED, LEARNING, KNOWN }

/** The spoken name of a gem state, for rows that merge their own label. */
@Composable
fun gemStateLabel(state: GemState): String = lString(
    when (state) {
        GemState.NOT_STARTED -> R.string.room_gem_not_started
        GemState.LEARNING -> R.string.room_gem_learning
        GemState.KNOWN -> R.string.room_gem_known
    }
)

/** An ayah or surah number in a gem. Outline, half filled or solid; spoken as "12, learning". */
@Composable
fun GemNumber(
    number: Int,
    state: GemState,
    modifier: Modifier = Modifier,
    spokenLabel: String = lString(R.string.room_gem_number, number, gemStateLabel(state))
) {
    val colors = roomColors()
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val numberColor = if (state == GemState.KNOWN) colors.onAccent else colors.ink
    Box(
        modifier
            .size(38.dp * scale)
            .clearAndSetSemantics { contentDescription = spokenLabel }
            .drawBehind {
                val side = 28.dp.toPx() * scale
                val line = 1.8.dp.toPx()
                when (state) {
                    GemState.KNOWN -> drawGem(colors.accent, center, side)
                    GemState.LEARNING -> {
                        clipRect(top = center.y) { drawGem(colors.half, center, side) }
                        // Short outer ticks mark the fill line without crossing even three-digit numbers.
                        val reach = side * 0.56f
                        val inner = side * 0.45f
                        drawLine(colors.outline, Offset(center.x - reach, center.y), Offset(center.x - inner, center.y), line)
                        drawLine(colors.outline, Offset(center.x + inner, center.y), Offset(center.x + reach, center.y), line)
                        drawGem(colors.outline, center, side, stroke = line)
                    }
                    GemState.NOT_STARTED -> drawGem(colors.outline, center, side, stroke = line)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            number.toString(),
            style = RoomType.Small.copy(fontWeight = FontWeight.Bold),
            color = numberColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Progress as gems: [filled] of [total]. Past ten it becomes a bar. [label] is what is spoken,
 * "6 of 10" by default.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GemDots(
    filled: Int,
    total: Int,
    modifier: Modifier = Modifier,
    label: String = lString(R.string.room_of, filled, total)
) {
    if (total > 10) {
        RoomProgress(filled.toFloat() / total, modifier, label)
        return
    }
    val colors = roomColors()
    FlowRow(
        modifier
            .clearAndSetSemantics { contentDescription = label }
            .padding(horizontal = 3.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        repeat(total) { index ->
            Canvas(Modifier.size(19.dp)) {
                if (index < filled) {
                    drawGem(colors.accent, center, size.minDimension)
                } else {
                    drawGem(colors.outline, center, size.minDimension, stroke = 1.8.dp.toPx())
                }
            }
        }
    }
}

/**
 * The switch drawing, 58 x 34. With [onCheckedChange] null it is only a picture, for use inside a
 * row that is itself toggleable (see [RoomSwitchRow]).
 */
@Composable
fun GemSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = roomColors()
    val on by animateFloatAsState(
        if (checked) 1f else 0f,
        animationSpec = if (rememberReducedMotion()) snap() else tween(200),
        label = "gemSwitch"
    )
    val toggle = if (onCheckedChange == null) Modifier else Modifier
        .minimumInteractiveComponentSize()
        .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    Canvas(modifier.then(toggle).size(58.dp, 34.dp)) {
        val strength = if (enabled) 1f else 0.5f
        val rtl = layoutDirection == LayoutDirection.Rtl
        val radius = 13.dp.toPx()
        val edge = 2.dp.toPx()
        drawRoundRect(colors.accent, cornerRadius = CornerRadius(radius), alpha = on * strength)
        drawRoundRect(
            color = lerp(colors.outline, colors.accent, on),
            topLeft = Offset(edge / 2, edge / 2),
            size = Size(size.width - edge, size.height - edge),
            cornerRadius = CornerRadius(radius - edge / 2),
            style = Stroke(edge),
            alpha = strength
        )
        val from = 17.dp.toPx()
        val x = from + (40.dp.toPx() - from) * on
        val side = (14f + 6f * on).dp.toPx()
        drawGem(
            lerp(colors.outline, colors.onAccent, on).copy(alpha = strength),
            Offset(if (rtl) size.width - x else x, size.height / 2),
            side
        )
    }
}

/** A whole row that toggles: title, optional line under it, switch at the end, hairline below. */
@Composable
fun RoomSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    enabled: Boolean = true
) {
    val colors = roomColors()
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .hairlineBelow(colors.hairline)
            .heightIn(min = 68.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = RoomType.Button.copy(fontWeight = FontWeight.SemiBold), color = if (enabled) colors.ink else colors.muted)
            if (supporting != null) Text(supporting, style = RoomType.Small, color = colors.muted)
        }
        GemSwitch(checked, onCheckedChange = null, enabled = enabled)
    }
}
