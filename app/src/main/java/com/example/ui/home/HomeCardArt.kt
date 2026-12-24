package com.example.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R

internal const val ArtViewWidth = 240f
internal const val ArtViewHeight = 236f
internal val RosetteCenter = Offset(120f, 118f)

private const val ViewWidth = ArtViewWidth
private const val ViewHeight = ArtViewHeight

private fun svgPath(data: String): Path = PathParser().parsePathString(data).toPath()

/** Parsed once, on first use. All in the 240 x 236 viewport. */
private object ArtPaths {
    val standBack = svgPath("M164 142L62 222H86L184 150Z")
    val standFront = svgPath("M76 142L178 222H154L56 150Z")
    val cover = svgPath("M18 84Q74 62 120 94Q166 62 222 84V156Q166 136 120 166Q74 136 18 156Z")
    val page = svgPath("M30 74Q76 50 120 82V152Q76 122 30 142Z")
    val pageLines = svgPath("M44 88Q78 74 106 94M44 103Q78 89 106 109M44 118Q78 104 106 124M62 129Q84 124 106 138")
    val gutter = svgPath("M120 82Q128 76 138 72V140Q128 146 120 152Z")
    val petal = svgPath("M120 16Q129 38 120 62Q111 38 120 16Z")
    val nearWave = svgPath("M178 58Q210 96 178 140Q194 98 178 58Z")
    val farWave = svgPath("M200 38Q250 98 200 162Q228 98 200 38Z")
    val micStand = svgPath("M74 108v8a46 46 0 0 0 92 0v-8M120 162v36M90 202h60")
    val micShade = svgPath("M124 28.3a30 30 0 0 1 26 29.7v52a30 30 0 0 1-26 29.7Z")
    val micGlint = svgPath("M104 54q3-10 11-13")
    val micGrille = svgPath("M102 106h36M102 118h36")
}

internal val RosettePetalPath: Path get() = ArtPaths.petal

/** Runs [drawPetal] once for each of the 30 juz petals in the 240 x 236 viewport. */
internal inline fun DrawScope.drawRosettePetals(drawPetal: DrawScope.(index: Int) -> Unit) {
    for (i in 0 until 30) {
        rotate(i * 12f, pivot = RosetteCenter) { drawPetal(i) }
    }
}

private fun stroke(width: Float) = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)

/**
 * One card's drawing. Decorative: the card's text carries the meaning, so it has no semantics.
 * It only redraws when its colours or data change; the parallax moves its layer.
 */
@Composable
internal fun HomeCardArt(
    which: HomeCard,
    tone: HomeCardTone,
    juz: List<JuzStrength>,
    modifier: Modifier = Modifier
) {
    val nunLine = if (which == HomeCard.TODAY) painterResource(R.drawable.ic_nun_line) else null
    val nunDot = if (which == HomeCard.TODAY) painterResource(R.drawable.ic_nun_dot) else null

    Canvas(modifier = modifier) {
        val unit = minOf(size.width / ViewWidth, size.height / ViewHeight, 300.dp.toPx() / ViewHeight)
        if (unit <= 0f) return@Canvas
        translate((size.width - ViewWidth * unit) / 2f, (size.height - ViewHeight * unit) / 2f) {
            scale(unit, unit, pivot = Offset.Zero) {
                drawCircle(tone.disc, radius = 106f, center = Offset(120f, 118f))
                when (which) {
                    HomeCard.TODAY -> Unit
                    HomeCard.QURAN -> quran(tone)
                    HomeCard.MEMORIZE -> rosette(tone, juz)
                    HomeCard.PRACTICE -> microphone(tone)
                    HomeCard.HADITH -> books(tone)
                }
            }
            if (nunLine != null && nunDot != null) {
                // Drawn at its final pixel size: a vector painter scaled up afterwards blurs.
                nun(nunLine, unit, tone.main)
                nun(nunDot, unit, tone.goldOn(tone.disc))
            }
        }
    }
}

private fun DrawScope.nun(painter: Painter, unit: Float, color: Color) {
    translate(24f * unit, 20f * unit) {
        with(painter) { draw(Size(194f * unit, 194f * unit), colorFilter = ColorFilter.tint(color)) }
    }
}

/** The brand dot: a small tilted square. */
private fun DrawScope.diamond(x: Float, y: Float, r: Float, color: Color) {
    rotate(33f, pivot = Offset(x, y)) {
        drawRoundRect(color, Offset(x - r, y - r), Size(2 * r, 2 * r), CornerRadius(r * 0.14f))
    }
}

/** An open mushaf on its stand. */
private fun DrawScope.quran(tone: HomeCardTone) {
    drawPath(ArtPaths.standBack, tone.shade)
    drawPath(ArtPaths.standFront, tone.main)
    drawPath(ArtPaths.cover, tone.shade)
    openPage(tone)
    scale(-1f, 1f, pivot = Offset(120f, 0f)) { openPage(tone) }
    drawPath(ArtPaths.gutter, tone.shade, alpha = 0.14f)
    diamond(120f, 42f, 12f, tone.goldOn(tone.disc))
}

private fun DrawScope.openPage(tone: HomeCardTone) {
    drawPath(ArtPaths.page, tone.paper)
    drawPath(ArtPaths.pageLines, tone.main, alpha = 0.5f, style = stroke(4.5f))
}

/** Thirty petals, one per juz, as far along as the memorization map says. */
private fun DrawScope.rosette(tone: HomeCardTone, juz: List<JuzStrength>) {
    val center = RosetteCenter
    drawRosettePetals { i ->
        val strength = when (juz.getOrNull(i)) {
            JuzStrength.COMPLETE -> 1f
            JuzStrength.STARTED -> 0.65f
            else -> 0.3f
        }
        drawPath(RosettePetalPath, tone.main, alpha = strength)
    }
    drawCircle(tone.disc, radius = 46f, center = center)
    drawCircle(tone.main, radius = 46f, center = center, style = stroke(3.5f))
    drawCircle(
        tone.shade,
        radius = 35f,
        center = center,
        style = Stroke(
            width = 3f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 13.7f))
        )
    )
    diamond(120f, 118f, 14f, tone.goldOn(tone.disc))
}

private fun DrawScope.microphone(tone: HomeCardTone) {
    soundWaves(tone)
    scale(-1f, 1f, pivot = Offset(120f, 0f)) { soundWaves(tone) }
    drawPath(ArtPaths.micStand, tone.shade, style = stroke(10f))
    drawRoundRect(tone.main, Offset(90f, 28f), Size(60f, 112f), CornerRadius(30f))
    drawPath(ArtPaths.micShade, tone.shade, alpha = 0.45f)
    drawPath(ArtPaths.micGlint, tone.paper, alpha = 0.7f, style = stroke(5f))
    drawPath(ArtPaths.micGrille, tone.paper, alpha = 0.55f, style = stroke(4f))
    diamond(120f, 80f, 12f, tone.goldOn(tone.main))
}

private fun DrawScope.soundWaves(tone: HomeCardTone) {
    drawPath(ArtPaths.nearWave, tone.main, alpha = 0.85f)
    drawPath(ArtPaths.farWave, tone.main, alpha = 0.5f)
}

/** A stack of six books. */
private fun DrawScope.books(tone: HomeCardTone) {
    fun gold(on: Color) = tone.goldOn(on)
    book(tone, 34f, 194f, 172f, tone.shade, gold(tone.shade))
    book(tone, 46f, 167f, 158f, tone.main, tone.paper)
    book(tone, 30f, 140f, 164f, tone.paper, tone.main)
    book(tone, 48f, 113f, 150f, tone.shade, tone.paper)
    book(tone, 38f, 86f, 156f, tone.main, gold(tone.main))
    rotate(-7f, pivot = Offset(60f, 84f)) {
        book(tone, 58f, 57f, 136f, tone.paper, tone.shade)
    }
    diamond(126f, 29f, 12f, tone.goldOn(tone.disc))
}

private fun DrawScope.book(
    tone: HomeCardTone,
    x: Float,
    y: Float,
    width: Float,
    cover: Color,
    band: Color
) {
    drawRoundRect(cover, Offset(x, y), Size(width, 25f), CornerRadius(6f))
    drawLine(
        tone.paper,
        Offset(x + 7f, y + 3.5f),
        Offset(x + width - 7f, y + 3.5f),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round,
        alpha = 0.45f
    )
    for (bandX in floatArrayOf(x + 22f, x + 30f, x + width - 22f, x + width - 30f)) {
        drawLine(band, Offset(bandX, y + 1f), Offset(bandX, y + 24f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    }
}
