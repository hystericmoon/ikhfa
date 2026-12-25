package com.example.ui.room

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.home.JuzStrength
import com.example.ui.localization.lString
import kotlin.math.roundToInt

private const val Juz = 30

/** Bar colours on a room's ground: every bar at 3:1, the current pillar crowned with a gold gem. */
internal class JuzColors(val complete: Color, val started: Color, val untouched: Color, val current: Color, val gem: Color)

internal fun juzColors(colors: RoomColors): JuzColors {
    val untouched = atLeast(lerp(colors.ground, colors.ink, 0.5f), colors.ground, colors.ink)
    return JuzColors(
        complete = colors.ink,
        started = lerp(untouched, colors.ink, 0.5f),
        untouched = untouched,
        current = colors.accent,
        gem = colors.gold
    )
}

/**
 * Thirty bars that act as one slider. Tall is all memorized, middle is started, short is
 * untouched; [current] (1 to 30) is the accent pillar topped by a gold gem and named below.
 * Drag, tap or use TalkBack's slider gestures; [onJuzChange] is only called when the juz changes.
 */
@Composable
fun JuzStrip(
    strengths: List<JuzStrength>,
    current: Int,
    onJuzChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = juzColors(roomColors())
    val ink = roomColors().ink
    val juz = current.coerceIn(1, Juz)
    val name = lString(R.string.room_jump_to_juz)
    val value = lString(R.string.filter_juz_label, juz)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val latest by rememberUpdatedState(juz)
    val change by rememberUpdatedState(onJuzChange)
    fun go(target: Int) {
        val next = target.coerceIn(1, Juz)
        if (next != latest) change(next)
    }

    Column(
        modifier
            .fillMaxWidth()
            .testTag("juz_strip")
            .clearAndSetSemantics {
                contentDescription = name
                stateDescription = value
                progressBarRangeInfo = ProgressBarRangeInfo(juz.toFloat(), 1f..Juz.toFloat(), Juz - 2)
                setProgress { target ->
                    go(target.roundToInt())
                    true
                }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionRight -> { go(latest + if (rtl) -1 else 1); true }
                    Key.DirectionLeft -> { go(latest + if (rtl) 1 else -1); true }
                    else -> false
                }
            }
            .focusable()
            .pointerInput(rtl) {
                detectTapGestures { go(juzAt(it.x, size.width, rtl)) }
            }
            .pointerInput(rtl) {
                detectHorizontalDragGestures(
                    onDragStart = { go(juzAt(it.x, size.width, rtl)) }
                ) { change, _ ->
                    change.consume()
                    go(juzAt(change.position.x, size.width, rtl))
                }
            }
            .padding(vertical = 4.dp)
    ) {
        Canvas(Modifier.fillMaxWidth().height(48.dp)) {
            val gap = 3.dp.toPx()
            val bar = (size.width - gap * (Juz - 1)) / Juz
            val radius = CornerRadius(minOf(4.dp.toPx(), bar / 2))
            for (i in 0 until Juz) {
                val on = i == juz - 1
                val strength = strengths.getOrNull(i) ?: JuzStrength.UNTOUCHED
                val tall = when {
                    on -> 34.dp
                    strength == JuzStrength.COMPLETE -> 26.dp
                    strength == JuzStrength.STARTED -> 19.dp
                    else -> 11.dp
                }.toPx()
                val x = (if (rtl) Juz - 1 - i else i) * (bar + gap)
                val top = Offset(x, size.height - 2.dp.toPx() - tall)
                val box = Size(bar, tall)
                val color = when {
                    on -> palette.current
                    strength == JuzStrength.COMPLETE -> palette.complete
                    strength == JuzStrength.STARTED -> palette.started
                    else -> palette.untouched
                }
                drawRoundRect(color, top, box, radius)
                if (on) {
                    drawGem(palette.gem, Offset(x + bar / 2f, top.y - 6.dp.toPx()), 7.dp.toPx())
                }
            }
        }
        // The label follows the current bar and stays inside the strip.
        Layout(
            content = { Text(value, style = RoomType.Small.copy(fontWeight = FontWeight.Bold), color = ink, maxLines = 1) }
        ) { measurables, constraints ->
            val label = measurables.first().measure(Constraints())
            val width = constraints.maxWidth
            val index = if (rtl) Juz - juz else juz - 1
            val centre = (index + 0.5f) * width / Juz
            val x = (centre - label.width / 2f).roundToInt().coerceIn(0, (width - label.width).coerceAtLeast(0))
            layout(width, label.height) { label.place(x, 0) }
        }
    }
}

private fun juzAt(x: Float, width: Int, rtl: Boolean): Int {
    if (width <= 0) return 1
    val index = (x / width * Juz).toInt().coerceIn(0, Juz - 1)
    return if (rtl) Juz - index else index + 1
}
