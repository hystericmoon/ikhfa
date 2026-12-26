package com.example.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Analytical damped spring for Kinetic Sacred Geometry entrances.
 * Returns `0f` for `t <= 0f`, peaks above `1f` for elastic studio overshoot, and settles to `1f`.
 */
internal fun kineticSpring(t: Float, stiffness: Float = 9.5f, damping: Float = 0.50f): Float {
    if (t <= 0f) return 0f
    if (t >= 1.6f) return 1f
    val d = damping.coerceIn(0.05f, 0.99f)
    val w = stiffness
    val decay = exp((-d * w * t).toDouble()).toFloat()
    val wd = (w * sqrt((1f - d * d).toDouble())).toFloat()
    return 1f - decay * (cos((wd * t).toDouble()).toFloat() + (d * w / wd) * sin((wd * t).toDouble()).toFloat())
}

/** Smooth bell-curve flash (`0..1..0`) for lock-in glints, sweeps, and shockwave rings. */
internal fun flashPulse(t: Float, peakAt: Float, width: Float): Float {
    if (width <= 0f) return 0f
    val d = (t - peakAt) / width
    return if (abs(d) > 3f) 0f else exp((-d * d * 2.2f).toDouble()).toFloat()
}

@Stable
class MotionArtClock(
    val entranceSec: State<Float>,
    val ambientPhase: State<Float>
)

/**
 * Zero-recomposition clock driving both the one-shot entrance choreography and the seamless 24s
 * ambient motion loop. Both states are meant to be read exclusively inside a `Canvas` `DrawScope`.
 */
@Composable
fun rememberMotionArtClock(
    isActive: Boolean,
    animate: Boolean,
    hasLayers: Boolean
): MotionArtClock {
    val entrance = remember { Animatable(if (!animate) 2f else 0f) }
    LaunchedEffect(isActive, animate, hasLayers) {
        if (!animate) {
            entrance.snapTo(2f)
        } else if (isActive && hasLayers) {
            entrance.snapTo(0f)
            entrance.animateTo(1.8f, tween(durationMillis = 1800, easing = LinearEasing))
        } else {
            entrance.snapTo(2f)
        }
    }

    val ambient: State<Float> = if (animate && isActive && hasLayers) {
        val infinite = rememberInfiniteTransition(label = "motionArtAmbient")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    return remember(entrance, ambient) { MotionArtClock(entrance.asState(), ambient) }
}

private fun DrawScope.drawLayer(layer: ArtLayer, rect: Rect, alpha: Float) {
    if (alpha <= 0.005f || layer.right <= layer.left || layer.bottom <= layer.top) return
    val left = rect.left + layer.left * rect.width
    val top = rect.top + layer.top * rect.height
    val w = (layer.right - layer.left) * rect.width
    val h = (layer.bottom - layer.top) * rect.height
    drawImage(
        image = layer.bitmap,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.Medium
    )
}

private fun DrawScope.drawGoldBloom(
    center: Offset,
    radius: Float,
    coreColor: Color,
    glowColor: Color,
    intensity: Float
) {
    if (intensity <= 0.005f || radius <= 1f) return
    val a = intensity.coerceIn(0f, 1f)
    val brush = Brush.radialGradient(
        0f to coreColor.copy(alpha = 0.52f * a),
        0.42f to glowColor.copy(alpha = 0.22f * a),
        1f to glowColor.copy(alpha = 0f),
        center = center,
        radius = radius
    )
    drawCircle(brush = brush, radius = radius, center = center, blendMode = BlendMode.Screen)
}

private fun DrawScope.drawSpecularSweep(
    rect: Rect,
    phase: Float,
    shineColor: Color,
    intensity: Float
) {
    if (intensity <= 0.005f) return
    val p = ((phase % 1f) + 1f) % 1f
    val sx = rect.left + (p * 2.2f - 0.6f) * rect.width
    val band = rect.width * 0.24f
    val a = intensity.coerceIn(0f, 1f)
    val brush = Brush.linearGradient(
        0f to shineColor.copy(alpha = 0f),
        0.46f to shineColor.copy(alpha = 0.34f * a),
        0.56f to shineColor.copy(alpha = 0.12f * a),
        1f to shineColor.copy(alpha = 0f),
        start = Offset(sx - band, rect.top),
        end = Offset(sx + band, rect.top + rect.height * 0.72f)
    )
    clipRect(rect.left, rect.top, rect.right, rect.bottom) {
        drawRect(brush = brush, topLeft = rect.topLeft, size = rect.size, blendMode = BlendMode.SrcAtop)
    }
}

private val layerSavePaint = Paint()

/**
 * Draws the body geometry and specular sweep into a transparent offscreen layer so
 * [BlendMode.SrcAtop] clips the shimmer strictly to the artwork's opaque pixels with zero
 * background bleed or rectangular seam.
 */
private inline fun DrawScope.withArtworkShimmerLayer(rect: Rect, block: DrawScope.() -> Unit) {
    val margin = rect.width * 0.16f
    val bounds = Rect(
        left = rect.left - margin,
        top = rect.top - margin,
        right = rect.right + margin,
        bottom = rect.bottom + margin
    )
    drawIntoCanvas { canvas ->
        canvas.saveLayer(bounds, layerSavePaint)
        block()
        canvas.restore()
    }
}

/**
 * Draws [picture] using Kinetic Sacred Geometry multi-layer optical choreography.
 * Falls back cleanly to [RoomPicture.sharp] when layers are absent or motion is disabled.
 */
fun DrawScope.drawMotionArt(
    picture: RoomPicture,
    rect: Rect,
    entranceSec: Float,
    ambientPhase: Float,
    parallaxFraction: Float,
    baseAlpha: Float
) {
    val layers = picture.layers
    if (layers == null || (entranceSec >= 2f && ambientPhase == 0f)) {
        drawImage(
            image = picture.sharp,
            dstOffset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
            dstSize = IntSize(rect.width.roundToInt().coerceAtLeast(1), rect.height.roundToInt().coerceAtLeast(1)),
            alpha = baseAlpha.coerceIn(0f, 1f),
            filterQuality = FilterQuality.Medium
        )
        return
    }

    val side = rect.width
    val cx = rect.left + side * 0.5f
    val cy = rect.top + side * (254f / 508f)
    val gemCx = rect.left + layers.gemCenterX * side
    val gemCy = rect.top + layers.gemCenterY * side
    val gemR = layers.gemRadius * side

    val tau = (2.0 * PI).toFloat()
    val breath = sin((ambientPhase * tau * 8f).toDouble()).toFloat()
    val fastWave = ambientPhase * tau * 12f
    val sheenPhase = ambientPhase * 6f + parallaxFraction * 0.25f

    // Multi-depth 3D parallax offsets driven by horizontal swipe position.
    val pBackX = parallaxFraction * side * 0.032f
    val pMidX = parallaxFraction * side * 0.052f
    val pGemX = parallaxFraction * side * 0.075f

    when (layers.drawing) {
        RoomDrawing.NUN -> drawKineticNun(
            layers, rect, side, cx, cy, gemCx, gemCy, gemR,
            entranceSec, breath, sheenPhase, pBackX, pGemX, baseAlpha
        )
        RoomDrawing.MUSHAF -> drawKineticMushaf(
            layers, rect, side, cx, cy, gemCx, gemCy, gemR,
            entranceSec, breath, sheenPhase, pBackX, pGemX, baseAlpha
        )
        RoomDrawing.ROSETTE -> drawKineticRosette(
            layers, rect, side, cx, cy, gemCx, gemCy, gemR,
            entranceSec, ambientPhase, breath, sheenPhase, pBackX, pMidX, pGemX, baseAlpha
        )
        RoomDrawing.VOICE -> drawKineticVoice(
            layers, rect, side, cx, cy, gemCx, gemCy, gemR,
            entranceSec, fastWave, breath, sheenPhase, pBackX, pGemX, baseAlpha
        )
        RoomDrawing.BOOKS -> drawKineticBooks(
            layers, rect, side, cx, cy, gemCx, gemCy, gemR,
            entranceSec, breath, sheenPhase, pBackX, pGemX, baseAlpha
        )
    }
}

private fun DrawScope.drawKineticNun(
    layers: ArtLayers,
    rect: Rect,
    side: Float,
    cx: Float,
    cy: Float,
    gemCx: Float,
    gemCy: Float,
    gemR: Float,
    t: Float,
    breath: Float,
    sheenPhase: Float,
    pBackX: Float,
    pGemX: Float,
    baseAlpha: Float
) {
    val body = layers.parts.firstOrNull() ?: return
    val pArc = kineticSpring(t * 1.35f, stiffness = 9.2f, damping = 0.54f)
    val pGem = kineticSpring((t - 0.22f) * 1.50f, stiffness = 10.2f, damping = 0.48f)
    val sweepFrac = pArc.coerceIn(0f, 1.05f)
    val lockFlash = flashPulse(t, peakAt = 0.46f, width = 0.14f)

    // Crescent body with calligraphic sweep + anticipation counter-rotation.
    val localCenter = Offset(cx, cy)
    val arcCenter = Offset(cx + pBackX, cy)
    val bodyAlpha = (pArc * 1.5f).coerceIn(0f, 1f) * baseAlpha
    withArtworkShimmerLayer(rect) {
        if (sweepFrac > 0.02f) {
            val anticDeg = (1f - pArc.coerceIn(0f, 1.08f)) * -28f
            val breatheScale = 1f + breath * 0.008f
            val drawBody: DrawScope.() -> Unit = {
                translate(left = pBackX) {
                    scale(breatheScale, breatheScale, localCenter) {
                        rotate(anticDeg, localCenter) {
                            drawLayer(body, rect, bodyAlpha)
                        }
                    }
                }
            }
            if (sweepFrac < 0.995f) {
                val r = side * 0.72f
                val sweepDeg = 360f * sweepFrac
                val wedge = Path().apply {
                    moveTo(arcCenter.x, arcCenter.y)
                    arcTo(
                        Rect(arcCenter.x - r, arcCenter.y - r, arcCenter.x + r, arcCenter.y + r),
                        startAngleDegrees = -76f,
                        sweepAngleDegrees = sweepDeg,
                        forceMoveTo = false
                    )
                    close()
                }
                clipPath(wedge) { drawBody() }
            } else {
                drawBody()
            }
        }

        // Specular caustic sweep + lock-in glint clipped strictly to the crescent flutes.
        drawSpecularSweep(rect, sheenPhase, layers.specShine, (0.36f + lockFlash * 0.85f) * bodyAlpha)
    }

    // Bright golden leading-edge spark riding the sweeping tip.
    if (sweepFrac > 0.02f && sweepFrac < 0.995f) {
        val sweepDeg = 360f * sweepFrac
        val tipRad = (-76f + sweepDeg) * (PI / 180.0)
        val tipR = side * 0.41f
        val tip = Offset(
            arcCenter.x + cos(tipRad).toFloat() * tipR,
            arcCenter.y + sin(tipRad).toFloat() * tipR
        )
        drawGoldBloom(tip, side * 0.16f, layers.goldCore, layers.goldGlow, (1f - sweepFrac * 0.6f) * baseAlpha)
    }

    // Expanding golden halo ring when the gem locks in.
    if (lockFlash > 0.01f) {
        val ringP = ((t - 0.28f) / 0.42f).coerceIn(0f, 1f)
        drawCircle(
            color = layers.goldCore.copy(alpha = lockFlash * 0.45f * baseAlpha),
            radius = gemR * (1.2f + ringP * 2.8f),
            center = Offset(gemCx + pGemX, gemCy),
            style = Stroke(width = (side * 0.012f * (1f - ringP * 0.6f)).coerceAtLeast(1f)),
            blendMode = BlendMode.Screen
        )
    }

    // Independent floating golden gem with snappy twist on entrance.
    if (pGem > 0.01f) {
        val gemFloatY = breath * side * 0.014f + (1f - pGem) * -side * 0.14f
        val gemPos = Offset(gemCx + pGemX, gemCy + gemFloatY)
        val gemScale = (0.45f + 0.55f * pGem).coerceIn(0.1f, 1.25f)
        val gemRot = (1f - pGem) * 68f + breath * 2.4f
        val gemAlpha = (pGem * 1.6f).coerceIn(0f, 1f) * baseAlpha

        drawGoldBloom(gemPos, gemR * 3.4f, layers.goldCore, layers.goldGlow, (0.55f + 0.22f * breath + lockFlash * 0.6f) * gemAlpha)
        translate(left = pGemX, top = gemFloatY) {
            rotate(gemRot, Offset(gemCx, gemCy)) {
                scale(gemScale, gemScale, Offset(gemCx, gemCy)) {
                    drawLayer(layers.gem, rect, gemAlpha)
                }
            }
        }
    }
}

private fun DrawScope.drawKineticMushaf(
    layers: ArtLayers,
    rect: Rect,
    side: Float,
    cx: Float,
    cy: Float,
    gemCx: Float,
    gemCy: Float,
    gemR: Float,
    t: Float,
    breath: Float,
    sheenPhase: Float,
    pBackX: Float,
    pGemX: Float,
    baseAlpha: Float
) {
    val leftPage = layers.parts.getOrNull(0)
    val rightPage = layers.parts.getOrNull(1)
    val spinePivot = Offset(cx, rect.top + side * (360f / 508f))
    val beamFlash = flashPulse(t, peakAt = 0.34f, width = 0.13f)

    // Two independent fluted wings unfolding from the spine with staggered elastic spring.
    val wingConfigs = listOf(rightPage to 0.0f, leftPage to 0.08f)
    withArtworkShimmerLayer(rect) {
        wingConfigs.forEachIndexed { idx, (page, delay) ->
            if (page == null) return@forEachIndexed
            val dir = if (idx == 0) 1f else -1f
            val wt = kineticSpring((t - delay) * 1.38f, stiffness = 9.6f, damping = 0.50f)
            val alpha = (wt * 1.6f).coerceIn(0f, 1f) * baseAlpha
            if (alpha <= 0.005f) return@forEachIndexed

            val wingScaleX = (0.14f + 0.86f * wt.coerceIn(0f, 1.10f)) * (1f + breath * 0.015f)
            val wingLift = (1f - wt.coerceIn(0f, 1.08f)) * side * 0.05f
            val wingRot = dir * ((1f - wt.coerceIn(0f, 1.08f)) * 10f + breath * 1.2f)

            translate(left = pBackX, top = wingLift) {
                rotate(wingRot, spinePivot) {
                    scale(wingScaleX, 1f, spinePivot) {
                        drawLayer(page, rect, alpha)
                    }
                }
            }
        }

        // Specular caustic glide clipped strictly to the curved book ribs.
        drawSpecularSweep(rect, sheenPhase, layers.specShine, (0.34f + beamFlash * 0.7f) * baseAlpha)
    }

    // Luminous vertical golden spine beam flash as the pages snap open.
    if (beamFlash > 0.01f) {
        val beamH = side * 0.62f
        val beamW = side * 0.09f
        val brush = Brush.radialGradient(
            0f to layers.goldCore.copy(alpha = 0.62f * beamFlash * baseAlpha),
            0.5f to layers.goldGlow.copy(alpha = 0.25f * beamFlash * baseAlpha),
            1f to Color.Transparent,
            center = Offset(cx + pBackX, cy),
            radius = beamH * 0.55f
        )
        drawOval(
            brush = brush,
            topLeft = Offset(cx + pBackX - beamW, cy - beamH * 0.5f),
            size = Size(beamW * 2f, beamH),
            blendMode = BlendMode.Screen
        )
    }

    // Crowning gem arcing upward from the spine.
    val pGem = kineticSpring((t - 0.24f) * 1.42f, stiffness = 9.6f, damping = 0.52f)
    if (pGem > 0.01f) {
        val gemFloatY = breath * side * 0.013f + (1f - pGem) * side * 0.14f
        val gemScale = (0.45f + 0.55f * pGem).coerceIn(0.1f, 1.22f)
        val gemRot = (1f - pGem) * 52f + breath * 2.2f
        val gemAlpha = (pGem * 1.6f).coerceIn(0f, 1f) * baseAlpha
        val gemPos = Offset(gemCx + pGemX, gemCy + gemFloatY)

        drawGoldBloom(gemPos, gemR * 3.2f, layers.goldCore, layers.goldGlow, (0.50f + 0.22f * breath + beamFlash * 0.5f) * gemAlpha)
        translate(left = pGemX, top = gemFloatY) {
            rotate(gemRot, Offset(gemCx, gemCy)) {
                scale(gemScale, gemScale, Offset(gemCx, gemCy)) {
                    drawLayer(layers.gem, rect, gemAlpha)
                }
            }
        }
    }
}

private fun DrawScope.drawKineticRosette(
    layers: ArtLayers,
    rect: Rect,
    side: Float,
    cx: Float,
    cy: Float,
    gemCx: Float,
    gemCy: Float,
    gemR: Float,
    t: Float,
    ambientPhase: Float,
    breath: Float,
    sheenPhase: Float,
    pBackX: Float,
    pMidX: Float,
    pGemX: Float,
    baseAlpha: Float
) {
    // Parts are ordered: 0 = outer ring, 1 = mid ring, 2 = inner ring.
    val ringDelays = floatArrayOf(0.14f, 0.07f, 0.0f)
    val startTwist = floatArrayOf(44f, -38f, 30f)
    // Seamless 24s rotations (exact multiples of 12° lobe symmetry for inner & mid rings).
    val loopRot = floatArrayOf(
        sin((ambientPhase * 2.0 * PI * 2.0)).toFloat() * 4.5f,
        ambientPhase * -72f,
        ambientPhase * 108f
    )
    val ringParallax = floatArrayOf(pBackX, (pBackX + pMidX) * 0.5f, pMidX)
    val outerT = kineticSpring((t - ringDelays[0]) * 1.40f, stiffness = 9.4f, damping = 0.50f)

    val waveFlash = flashPulse(t, peakAt = 0.42f, width = 0.16f)
    withArtworkShimmerLayer(rect) {
        for (i in layers.parts.indices) {
            val part = layers.parts[i]
            val delay = ringDelays.getOrElse(i) { 0f }
            val rt = kineticSpring((t - delay) * 1.40f, stiffness = 9.4f, damping = 0.50f)
            val alpha = (rt * 1.6f).coerceIn(0f, 1f) * baseAlpha
            if (alpha <= 0.005f) continue

            val sc = (0.28f + 0.72f * rt.coerceIn(0f, 1.09f)) * (1f + breath * 0.008f)
            val rot = (1f - rt.coerceIn(0f, 1.08f)) * startTwist.getOrElse(i) { 0f } + loopRot.getOrElse(i) { 0f }
            val px = ringParallax.getOrElse(i) { pBackX }
            val pivot = Offset(cx, cy)

            translate(left = px) {
                rotate(rot, pivot) {
                    scale(sc, sc, pivot) {
                        drawLayer(part, rect, alpha)
                    }
                }
            }
        }

        // Memorized juz petals bloom with the outer ring and gently sway with it.
        layers.accent?.let { petals ->
            val pt = kineticSpring((t - 0.22f) * 1.55f, stiffness = 9.8f, damping = 0.52f)
            val pAlpha = (pt * 1.7f).coerceIn(0f, 1f) * baseAlpha
            if (pAlpha > 0.005f) {
                val sc = (0.65f + 0.35f * pt.coerceIn(0f, 1.10f)) * (1f + breath * 0.01f)
                val rot = (1f - outerT.coerceIn(0f, 1.08f)) * startTwist[0] + loopRot[0]
                val pivot = Offset(cx, cy)
                translate(left = pBackX) {
                    rotate(rot, pivot) {
                        scale(sc, sc, pivot) {
                            drawLayer(petals, rect, pAlpha)
                        }
                    }
                }
            }
        }

        drawSpecularSweep(rect, sheenPhase, layers.specShine, (0.30f + waveFlash * 0.72f) * baseAlpha)
    }

    // Expanding radial golden shockwave ring when the outer ring locks in.
    if (waveFlash > 0.01f) {
        val wp = ((t - 0.24f) / 0.48f).coerceIn(0f, 1f)
        drawCircle(
            color = layers.goldCore.copy(alpha = waveFlash * 0.52f * baseAlpha),
            radius = side * (0.14f + wp * 0.36f),
            center = Offset(cx + pBackX, cy),
            style = Stroke(width = (side * 0.014f * (1f - wp * 0.65f)).coerceAtLeast(1f)),
            blendMode = BlendMode.Screen
        )
    }

    // Pulsing central gem at foreground parallax depth.
    val pGem = kineticSpring(t * 1.5f, stiffness = 10f, damping = 0.52f)
    if (pGem > 0.01f) {
        val gemScale = (0.50f + 0.50f * pGem).coerceIn(0.1f, 1.2f)
        val gemAlpha = (pGem * 1.6f).coerceIn(0f, 1f) * baseAlpha
        val gemPos = Offset(gemCx + pGemX, gemCy)
        drawGoldBloom(gemPos, gemR * 3.4f, layers.goldCore, layers.goldGlow, (0.52f + 0.24f * breath + waveFlash * 0.5f) * gemAlpha)
        translate(left = pGemX) {
            rotate(breath * 2.2f, Offset(gemCx, gemCy)) {
                scale(gemScale, gemScale, Offset(gemCx, gemCy)) {
                    drawLayer(layers.gem, rect, gemAlpha)
                }
            }
        }
    }
}

private fun DrawScope.drawKineticVoice(
    layers: ArtLayers,
    rect: Rect,
    side: Float,
    cx: Float,
    cy: Float,
    gemCx: Float,
    gemCy: Float,
    gemR: Float,
    t: Float,
    fastWave: Float,
    breath: Float,
    sheenPhase: Float,
    pBackX: Float,
    pGemX: Float,
    baseAlpha: Float
) {
    val delays = floatArrayOf(0.22f, 0.10f, 0.0f, 0.12f, 0.24f)
    val colSpan = (90f / 508f) * side
    val peakFlash = flashPulse(t, peakAt = 0.26f, width = 0.12f)

    withArtworkShimmerLayer(rect) {
        layers.parts.forEachIndexed { i, bar ->
            val delay = delays.getOrElse(i) { 0f }
            val bt = kineticSpring((t - delay) * 1.62f, stiffness = 10.6f, damping = 0.45f)
            val alpha = (bt * 1.8f).coerceIn(0f, 1f) * baseAlpha
            if (alpha <= 0.005f) return@forEachIndexed

            val wave = sin((fastWave - abs(i - 2) * 0.85f).toDouble()).toFloat()
            val waveScale = 1f + wave * 0.11f
            val floatY = cos((fastWave - abs(i - 2) * 0.85f).toDouble()).toFloat() * side * 0.006f
            val sy = (0.18f + 0.82f * bt.coerceIn(0f, 1.16f)) * waveScale
            val barCx = cx + (i - 2) * colSpan

            translate(left = pBackX, top = floatY) {
                scale(1f, sy, Offset(barCx, cy)) {
                    drawLayer(bar, rect, alpha)
                }
            }
        }

        drawSpecularSweep(rect, sheenPhase, layers.specShine, (0.34f + peakFlash * 0.72f) * baseAlpha)
    }

    // Acoustic golden halo pulse radiating from the center bar peak.
    if (peakFlash > 0.01f) {
        val wp = ((t - 0.10f) / 0.36f).coerceIn(0f, 1f)
        drawCircle(
            color = layers.goldCore.copy(alpha = peakFlash * 0.48f * baseAlpha),
            radius = gemR * (1.1f + wp * 3.0f),
            center = Offset(gemCx + pGemX, gemCy),
            style = Stroke(width = (side * 0.012f * (1f - wp * 0.65f)).coerceAtLeast(1f)),
            blendMode = BlendMode.Screen
        )
    }

    // Independent center gem pulses without stretching with the middle capsule.
    val pGem = kineticSpring((t - 0.08f) * 1.5f, stiffness = 10.2f, damping = 0.48f)
    if (pGem > 0.01f) {
        val gemScale = (0.55f + 0.45f * pGem).coerceIn(0.1f, 1.2f)
        val gemAlpha = (pGem * 1.6f).coerceIn(0f, 1f) * baseAlpha
        val gemPos = Offset(gemCx + pGemX, gemCy)
        drawGoldBloom(gemPos, gemR * 3.2f, layers.goldCore, layers.goldGlow, (0.48f + 0.28f * breath + peakFlash * 0.55f) * gemAlpha)
        translate(left = pGemX) {
            rotate(breath * 2.8f, Offset(gemCx, gemCy)) {
                scale(gemScale, gemScale, Offset(gemCx, gemCy)) {
                    drawLayer(layers.gem, rect, gemAlpha)
                }
            }
        }
    }
}

private fun DrawScope.drawKineticBooks(
    layers: ArtLayers,
    rect: Rect,
    side: Float,
    cx: Float,
    cy: Float,
    gemCx: Float,
    gemCy: Float,
    gemR: Float,
    t: Float,
    breath: Float,
    sheenPhase: Float,
    pBackX: Float,
    pGemX: Float,
    baseAlpha: Float
) {
    val footY = rect.top + (472f / 508f) * side
    val firstLeft = cx - (229f / 508f) * side
    val spineW = (68f / 508f) * side
    val step = (78f / 508f) * side
    val settleFlash = flashPulse(t, peakAt = 0.48f, width = 0.16f)

    val sweepPhase = if (settleFlash > 0.02f) ((t - 0.24f) / 0.48f).coerceIn(0f, 1f) else sheenPhase
    withArtworkShimmerLayer(rect) {
        layers.parts.forEachIndexed { i, spine ->
            val delay = i * 0.065f
            val st = kineticSpring((t - delay) * 1.52f, stiffness = 10.2f, damping = 0.46f)
            val alpha = (st * 1.7f).coerceIn(0f, 1f) * baseAlpha
            if (alpha <= 0.005f) return@forEachIndexed

            val lift = (1f - st.coerceIn(0f, 1.08f)) * side * 0.16f
            val tilt = (1f - st.coerceIn(0f, 1.06f)) * -11f
            val localSpineCx = firstLeft + i * step + spineW * 0.5f

            translate(left = pBackX, top = lift) {
                rotate(tilt, Offset(localSpineCx, footY)) {
                    drawLayer(spine, rect, alpha)
                }
            }
        }

        // Golden settle sweep clipped strictly to the book spines.
        drawSpecularSweep(rect, sweepPhase, layers.specShine, (0.34f + settleFlash * 0.75f) * baseAlpha)
    }

    // Gentle living golden pulse on downloaded books.
    layers.parts.forEachIndexed { i, _ ->
        if (i !in layers.litIndices) return@forEachIndexed
        val delay = i * 0.065f
        val st = kineticSpring((t - delay) * 1.52f, stiffness = 10.2f, damping = 0.46f)
        val alpha = (st * 1.7f).coerceIn(0f, 1f) * baseAlpha
        if (alpha <= 0.005f) return@forEachIndexed
        val localSpineCx = firstLeft + i * step + spineW * 0.5f
        drawGoldBloom(
            center = Offset(localSpineCx + pBackX, cy + breath * side * 0.02f),
            radius = spineW * 1.7f,
            coreColor = layers.goldCore,
            glowColor = layers.goldGlow,
            intensity = (0.16f + 0.12f * breath) * alpha
        )
    }

    // Crowning gem drops with a crisp rotational snap onto its perch.
    val pGem = kineticSpring((t - 0.32f) * 1.55f, stiffness = 10.4f, damping = 0.48f)
    if (pGem > 0.01f) {
        val gemFloatY = breath * side * 0.010f + (1f - pGem) * -side * 0.09f
        val gemScale = (0.50f + 0.50f * pGem).coerceIn(0.1f, 1.22f)
        val gemRot = (1f - pGem) * 58f + breath * 2.0f
        val gemAlpha = (pGem * 1.6f).coerceIn(0f, 1f) * baseAlpha
        val gemPos = Offset(gemCx + pGemX, gemCy + gemFloatY)

        drawGoldBloom(gemPos, gemR * 3.4f, layers.goldCore, layers.goldGlow, (0.50f + 0.22f * breath + settleFlash * 0.45f) * gemAlpha)
        translate(left = pGemX, top = gemFloatY) {
            rotate(gemRot, Offset(gemCx, gemCy)) {
                scale(gemScale, gemScale, Offset(gemCx, gemCy)) {
                    drawLayer(layers.gem, rect, gemAlpha)
                }
            }
        }
    }
}
