package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class BentoWatermarkKind {
    QURAN,
    MEMORIZATION,
    PRACTICE,
    GAMES,
    HADITH
}

/**
 * Bespoke monoline outlined watermark icons drawn via native Compose Canvas so
 * stroke thickness scales seamlessly in real time via [strokeWidth].
 */
@Composable
fun BentoWatermarkIcon(
    kind: BentoWatermarkKind,
    tint: Color,
    strokeWidth: Dp = 2.4.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = strokeWidth.toPx().coerceAtLeast(1f)
        val stroke = Stroke(
            width = sw,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (kind) {
            BentoWatermarkKind.QURAN -> {
                // Minimalist open Mushaf book with gently arched pages & spine
                val cx = w * 0.50f
                val topY = h * 0.22f
                val botY = h * 0.78f
                val padX = w * 0.12f

                val leftPage = Path().apply {
                    moveTo(cx, topY + h * 0.08f)
                    cubicTo(cx - w * 0.12f, topY, padX + w * 0.06f, topY, padX, topY + h * 0.06f)
                    lineTo(padX, botY - h * 0.02f)
                    cubicTo(padX + w * 0.08f, botY - h * 0.06f, cx - w * 0.12f, botY - h * 0.06f, cx, botY + h * 0.02f)
                }
                val rightPage = Path().apply {
                    moveTo(cx, topY + h * 0.08f)
                    cubicTo(cx + w * 0.12f, topY, w - padX - w * 0.06f, topY, w - padX, topY + h * 0.06f)
                    lineTo(w - padX, botY - h * 0.02f)
                    cubicTo(w - padX - w * 0.08f, botY - h * 0.06f, cx + w * 0.12f, botY - h * 0.06f, cx, botY + h * 0.02f)
                }
                drawPath(leftPage, color = tint, style = stroke)
                drawPath(rightPage, color = tint, style = stroke)
                drawLine(color = tint, start = Offset(cx, topY + h * 0.08f), end = Offset(cx, botY + h * 0.02f), strokeWidth = sw, cap = StrokeCap.Round)
                // Delicate ayah lines on left page
                listOf(0.39f, 0.50f, 0.61f).forEach { yf ->
                    drawLine(
                        color = tint,
                        start = Offset(padX + w * 0.08f, h * yf),
                        end = Offset(cx - w * 0.07f, h * yf),
                        strokeWidth = sw * 0.8f,
                        cap = StrokeCap.Round
                    )
                }
            }

            BentoWatermarkKind.MEMORIZATION -> {
                // Clean 2x2 rounded-square Bento map grid
                val pad = w * 0.16f
                val gap = w * 0.10f
                val cell = (w - pad * 2f - gap) * 0.5f
                val cr = CornerRadius(cell * 0.28f, cell * 0.28f)
                for (r in 0..1) {
                    for (c in 0..1) {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(pad + c * (cell + gap), pad + r * (cell + gap)),
                            size = Size(cell, cell),
                            cornerRadius = cr,
                            style = stroke
                        )
                    }
                }
            }

            BentoWatermarkKind.PRACTICE -> {
                // Minimalist capsule studio microphone + cradle arc + stem
                val cx = w * 0.50f
                val micW = w * 0.28f
                val micH = h * 0.44f
                val micTop = h * 0.14f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - micW * 0.5f, micTop),
                    size = Size(micW, micH),
                    cornerRadius = CornerRadius(micW * 0.5f, micW * 0.5f),
                    style = stroke
                )
                val cradleR = w * 0.24f
                val cradleTop = micTop + micH * 0.36f
                drawArc(
                    color = tint,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - cradleR, cradleTop - cradleR * 0.12f),
                    size = Size(cradleR * 2f, cradleR * 2f),
                    style = stroke
                )
                val stemTop = cradleTop + cradleR * 1.88f
                drawLine(color = tint, start = Offset(cx, stemTop), end = Offset(cx, h * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(color = tint, start = Offset(cx - w * 0.15f, h * 0.86f), end = Offset(cx + w * 0.15f, h * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
            }

            BentoWatermarkKind.GAMES -> {
                // Refined geometric puzzle piece outline
                val l = w * 0.20f
                val t = h * 0.24f
                val r = w * 0.76f
                val b = h * 0.80f
                val midX = (l + r) * 0.5f
                val midY = (t + b) * 0.5f
                val tab = w * 0.11f

                val path = Path().apply {
                    moveTo(l + w * 0.06f, t)
                    lineTo(midX - tab * 0.75f, t)
                    cubicTo(midX - tab, t - tab * 1.4f, midX + tab, t - tab * 1.4f, midX + tab * 0.75f, t)
                    lineTo(r - w * 0.06f, t)
                    quadraticTo(r, t, r, t + h * 0.06f)
                    lineTo(r, midY - tab * 0.75f)
                    cubicTo(r + tab * 1.4f, midY - tab, r + tab * 1.4f, midY + tab, r, midY + tab * 0.75f)
                    lineTo(r, b - h * 0.06f)
                    quadraticTo(r, b, r - w * 0.06f, b)
                    lineTo(l + w * 0.06f, b)
                    quadraticTo(l, b, l, b - h * 0.06f)
                    lineTo(l, t + h * 0.06f)
                    quadraticTo(l, t, l + w * 0.06f, t)
                    close()
                }
                drawPath(path, color = tint, style = stroke)
            }

            BentoWatermarkKind.HADITH -> {
                // Stacked scroll/book pages with delicate bookmark ribbon
                val l = w * 0.20f
                val t = h * 0.16f
                val bookW = w * 0.54f
                val bookH = h * 0.64f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(l + w * 0.09f, t + h * 0.08f),
                    size = Size(bookW, bookH),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(l, t),
                    size = Size(bookW, bookH),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                // Clean bookmark notch inside front cover
                val bmX = l + bookW * 0.68f
                val bm = Path().apply {
                    moveTo(bmX, t)
                    lineTo(bmX, t + bookH * 0.34f)
                    lineTo(bmX + bookW * 0.09f, t + bookH * 0.27f)
                    lineTo(bmX + bookW * 0.18f, t + bookH * 0.34f)
                    lineTo(bmX + bookW * 0.18f, t)
                }
                drawPath(bm, color = tint, style = stroke)
            }
        }
    }
}
