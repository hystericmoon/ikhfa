package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AcousticMirrorAnalyzer
import com.example.audio.PaceVerdict
import com.example.audio.VoiceContourAnalysis
import com.example.data.QariAcousticContour
import com.example.data.WordTimingSpan
import com.example.ui.localization.lString
import com.example.ui.room.Gem
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

/**
 * Offline Visual Tajweed Mirror.
 * Plots the user's recorded voice contour against either a Colab Qari pitch contour
 * (when `acoustic_contours/<reciter>.json.gz` is bundled) or the bundled word-timing rhythm bars.
 */
@Composable
fun VisualTajweedMirrorPanel(
    analysis: VoiceContourAnalysis,
    qariTimings: List<WordTimingSpan>?,
    qariContour: QariAcousticContour?,
    modifier: Modifier = Modifier
) {
    val colors = roomColors()
    val hasPitchOverlay = qariContour != null && qariContour.pitchBins.isNotEmpty()
    val qariBars = qariContour?.energyBins?.takeIf { it.isNotEmpty() }
        ?: qariTimings?.let { AcousticMirrorAnalyzer.qariRhythmFromWordTimings(it, analysis.energyBins.size) }
        ?: emptyList()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.lifted)
            .padding(16.dp)
            .testTag("visual_tajweed_mirror_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lString(R.string.mirror_title),
                style = RoomType.RowTitle,
                color = colors.ink
            )
            analysis.paceRatio?.let { ratio ->
                val badge = when (analysis.verdict) {
                    PaceVerdict.BALANCED -> lString(R.string.mirror_pace_balanced)
                    PaceVerdict.FASTER_THAN_QARI -> lString(
                        R.string.mirror_pace_faster,
                        AcousticMirrorAnalyzer.percentDiffLabel(ratio)
                    )
                    PaceVerdict.SLOWER_THAN_QARI -> lString(
                        R.string.mirror_pace_slower,
                        AcousticMirrorAnalyzer.percentDiffLabel(ratio)
                    )
                    null -> ""
                }
                if (badge.isNotBlank()) {
                    Text(
                        text = badge,
                        style = RoomType.Small,
                        color = if (analysis.verdict == PaceVerdict.BALANCED) colors.accent else colors.ink
                    )
                }
            }
        }

        val userColor = colors.accent
        val qariColor = colors.gold
        val trackColor = colors.hairline

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        ) {
            val bins = analysis.energyBins.size.coerceAtLeast(1)
            val gap = 4f
            val barW = ((size.width - gap * (bins - 1)) / bins).coerceAtLeast(2f)

            // Subtle midline
            drawLine(
                color = trackColor,
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 2f
            )

            // Qari reference energy/rhythm bars (top/center subtle band)
            if (qariBars.isNotEmpty()) {
                for (i in 0 until minOf(bins, qariBars.size)) {
                    val h = (qariBars[i] * size.height * 0.65f).coerceAtLeast(4f)
                    val x = i * (barW + gap)
                    drawRoundRect(
                        color = qariColor.copy(alpha = 0.42f),
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            // User energy bars
            for (i in analysis.energyBins.indices) {
                val h = (analysis.energyBins[i] * size.height * 0.62f).coerceAtLeast(4f)
                val x = i * (barW + gap)
                drawRoundRect(
                    color = userColor.copy(alpha = 0.68f),
                    topLeft = Offset(x, size.height - h),
                    size = Size(barW * 0.65f, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }

            // Pitch contour line overlay (User always drawn; Qari drawn when Colab contour pack exists)
            fun drawPitchLine(points: List<Float>, color: androidx.compose.ui.graphics.Color, strokePx: Float) {
                if (points.isEmpty()) return
                val path = Path()
                var started = false
                for (i in points.indices) {
                    val p = points[i]
                    if (p <= 0f) {
                        started = false
                        continue
                    }
                    val x = i * (barW + gap) + barW * 0.5f
                    val y = size.height * 0.08f + (1f - p) * (size.height * 0.62f)
                    if (!started) {
                        path.moveTo(x, y)
                        started = true
                    } else {
                        path.lineTo(x, y)
                    }
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            if (hasPitchOverlay) {
                drawPitchLine(qariContour.pitchBins, qariColor, 4.5f)
            }
            drawPitchLine(analysis.pitchBins, userColor, 4.5f)
        }

        // Legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Gem(size = 8.dp, color = colors.accent)
                Text(
                    text = lString(R.string.mirror_legend_you),
                    style = RoomType.Small,
                    color = colors.muted
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Gem(size = 8.dp, color = colors.gold)
                Text(
                    text = lString(
                        if (hasPitchOverlay) R.string.mirror_legend_qari_pitch
                        else R.string.mirror_legend_qari_rhythm
                    ),
                    style = RoomType.Small,
                    color = colors.muted
                )
            }
        }
    }
}
