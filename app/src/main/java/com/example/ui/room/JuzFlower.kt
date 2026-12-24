package com.example.ui.room

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.ui.home.ArtViewHeight
import com.example.ui.home.ArtViewWidth
import com.example.ui.home.JuzStrength
import com.example.ui.home.RosetteCenter
import com.example.ui.home.RosettePetalPath
import com.example.ui.home.drawRosettePetals

/** Colours of the 30-petal flower on its ground: every petal state reads at 3:1. */
internal class JuzFlowerColors(
    val disc: Color,
    val ring: Color,
    val complete: Color,
    val started: Color,
    val untouched: Color
)

internal fun juzFlowerColors(colors: RoomColors, tone: RoomTone?): JuzFlowerColors {
    val ground = colors.ground
    if (tone == null) {
        return JuzFlowerColors(
            disc = colors.lifted,
            ring = colors.accent,
            complete = colors.accent,
            started = colors.outline,
            untouched = colors.outline
        )
    }
    val main = atLeast(tone.main, ground, colors.ink)
    val shade = atLeast(tone.shade, ground, colors.ink)
    return JuzFlowerColors(
        disc = tone.disc,
        ring = main,
        complete = main,
        started = shade,
        untouched = shade
    )
}

/**
 * Thirty petals, one per juz, with an empty ring in the middle for a summary such as "7 of 30 juz".
 * Complete petals are solid, started petals are half filled from the ring, and untouched petals are
 * outlined. Shares its petal geometry with [com.example.ui.home.HomeCardArt].
 */
@Composable
fun JuzFlower(
    strengths: List<JuzStrength>,
    modifier: Modifier = Modifier,
    centre: @Composable BoxScope.() -> Unit = {}
) {
    val palette = juzFlowerColors(roomColors(), LocalRoomTone.current)
    Box(
        modifier = modifier.aspectRatio(ArtViewWidth / ArtViewHeight),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            val unit = minOf(size.width / ArtViewWidth, size.height / ArtViewHeight)
            if (unit <= 0f) return@Canvas
            val petalStroke = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val ringStroke = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            translate((size.width - ArtViewWidth * unit) / 2f, (size.height - ArtViewHeight * unit) / 2f) {
                scale(unit, unit, pivot = Offset.Zero) {
                    drawRosettePetals { i ->
                        when (strengths.getOrNull(i)) {
                            JuzStrength.COMPLETE -> {
                                drawPath(RosettePetalPath, palette.complete)
                            }
                            JuzStrength.STARTED -> {
                                // Half-filled outward from the ring, plus outline, so state never relies on colour alone.
                                clipRect(top = 38f) {
                                    drawPath(RosettePetalPath, palette.started)
                                }
                                drawPath(RosettePetalPath, palette.complete, style = petalStroke)
                            }
                            else -> {
                                drawPath(RosettePetalPath, palette.untouched, style = petalStroke)
                            }
                        }
                    }
                    drawCircle(palette.disc, radius = 49f, center = RosetteCenter)
                    drawCircle(palette.ring, radius = 49f, center = RosetteCenter, style = ringStroke)
                }
            }
        }
        centre()
    }
}
