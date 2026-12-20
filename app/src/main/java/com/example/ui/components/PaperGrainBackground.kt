package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Palette-tuned ink colors that soften harsh #000000/#FFFFFF into authentic
 * sumi/walnut/iron-gall ink (Light Paper) or chalk parchment ink (Dark Rag Paper).
 */
@Immutable
data class IkhfaInkColors(
    val ink: Color,
    val inkMuted: Color,
    val inkRule: Color,
    val paperBase: Color,
    val isDark: Boolean
)

@Composable
fun rememberIkhfaInkColors(
    colorScheme: ColorScheme = MaterialTheme.colorScheme
): IkhfaInkColors {
    val isDark = colorScheme.surface.luminance() < 0.5f
    return remember(colorScheme.background, colorScheme.onBackground, colorScheme.primary, isDark) {
        if (isDark) {
            val base = lerp(colorScheme.background, Color(0xFF141311), 0.45f)
            val chalk = lerp(Color(0xFFEDE6D8), colorScheme.onBackground, 0.35f)
            IkhfaInkColors(
                ink = chalk,
                inkMuted = chalk.copy(alpha = 0.70f),
                inkRule = chalk.copy(alpha = 0.14f),
                paperBase = base,
                isDark = true
            )
        } else {
            val warmPaper = lerp(colorScheme.background, Color(0xFFF3ECE0), 0.58f)
            val walnutInk = lerp(Color(0xFF1F1C18), colorScheme.primary, 0.16f)
            IkhfaInkColors(
                ink = walnutInk,
                inkMuted = walnutInk.copy(alpha = 0.68f),
                inkRule = walnutInk.copy(alpha = 0.13f),
                paperBase = warmPaper,
                isDark = false
            )
        }
    }
}

/**
 * Process-wide cached pure fine grain tile (256x256).
 * Clean monochrome noise only — zero cotton fibers, flecks, clouds, or laid-paper lines.
 */
private object PaperGrainTileCache {
    val tile: ImageBitmap by lazy { buildTile() }

    private fun buildTile(): ImageBitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val rng = Random(1337)
        for (i in pixels.indices) {
            val v = (128 + ((rng.nextFloat() - 0.5f) * 86f).toInt()).coerceIn(0, 255)
            pixels[i] = AndroidColor.argb(255, v, v, v)
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp.asImageBitmap()
    }
}

/**
 * Grainy gradient paper surface driven by the active 60:30:10 ColorScheme.
 * Moves palette color pools behind the liquid-glass cards & controls so refraction
 * and specular highlights always have rich tonal contrast to bend against.
 */
@Composable
fun PaperGrainBackground(
    modifier: Modifier = Modifier,
    style: PaperBackgroundStyle = PaperBackgroundStyle.SOFT_WASH,
    grainAlpha: Float = 0.18f,
    showWatermark: Boolean = true
) {
    val colorScheme = MaterialTheme.colorScheme
    val inkColors = rememberIkhfaInkColors(colorScheme)
    val grainBrush = remember {
        ShaderBrush(
            ImageShader(
                image = PaperGrainTileCache.tile,
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated
            )
        )
    }

    val isDarkCanvas = inkColors.isDark || style == PaperBackgroundStyle.NOIR_MIST

    // Soft vs Bold 60:30:10 tonal wash pools behind the uncolored glass
    // CLEAN_PAPER uses a strict single-color-wheel monochromatic ramp from colorScheme.primary.
    val primary = colorScheme.primary
    val baseColor = when (style) {
        PaperBackgroundStyle.CLEAN_PAPER -> if (inkColors.isDark) {
            lerp(Color(0xFF0A0B0C), primary, 0.14f)
        } else {
            lerp(Color(0xFFFFFFFF), primary, 0.055f)
        }
        PaperBackgroundStyle.NOIR_MIST -> Color(0xFF0A0B0D)
        PaperBackgroundStyle.MONO_PAPER -> if (inkColors.isDark) Color(0xFF191816) else Color(0xFFEEE8DC)
        PaperBackgroundStyle.WARM_SILK -> if (inkColors.isDark) Color(0xFF171310) else Color(0xFFF0E3D1)
        PaperBackgroundStyle.BOLD_MESH -> if (inkColors.isDark) Color(0xFF0E1214) else Color(0xFFE7DFD2)
        PaperBackgroundStyle.GEO_ART -> if (inkColors.isDark) Color(0xFF0D1114) else Color(0xFFEDE5D8)
        PaperBackgroundStyle.SOFT_WASH -> inkColors.paperBase
    }

    val washA = when (style) {
        PaperBackgroundStyle.CLEAN_PAPER -> if (inkColors.isDark) {
            lerp(baseColor, primary, 0.44f).copy(alpha = 0.62f)
        } else {
            lerp(Color.White, primary, 0.46f).copy(alpha = 0.62f)
        }
        PaperBackgroundStyle.BOLD_MESH -> colorScheme.primary.copy(alpha = if (inkColors.isDark) 0.72f else 0.78f)
        PaperBackgroundStyle.GEO_ART -> colorScheme.primary.copy(alpha = if (inkColors.isDark) 0.56f else 0.62f)
        PaperBackgroundStyle.NOIR_MIST -> Color(0xFF2D4C4E).copy(alpha = 0.58f)
        PaperBackgroundStyle.MONO_PAPER -> Color.Transparent
        PaperBackgroundStyle.WARM_SILK -> if (inkColors.isDark) Color(0xFF9C5E36).copy(alpha = 0.62f) else Color(0xFFD9945C).copy(alpha = 0.68f)
        PaperBackgroundStyle.SOFT_WASH -> if (inkColors.isDark) colorScheme.primary.copy(alpha = 0.42f) else lerp(colorScheme.primaryContainer, colorScheme.primary, 0.36f).copy(alpha = 0.60f)
    }
    val washB = when (style) {
        PaperBackgroundStyle.CLEAN_PAPER -> Color.Transparent
        PaperBackgroundStyle.BOLD_MESH -> colorScheme.tertiary.copy(alpha = if (inkColors.isDark) 0.68f else 0.72f)
        PaperBackgroundStyle.GEO_ART -> colorScheme.tertiary.copy(alpha = if (inkColors.isDark) 0.52f else 0.58f)
        PaperBackgroundStyle.NOIR_MIST -> Color(0xFF5E472D).copy(alpha = 0.48f)
        PaperBackgroundStyle.MONO_PAPER -> Color.Transparent
        PaperBackgroundStyle.WARM_SILK -> if (inkColors.isDark) Color(0xFF3A5B6E).copy(alpha = 0.58f) else Color(0xFF8AAAB5).copy(alpha = 0.58f)
        PaperBackgroundStyle.SOFT_WASH -> if (inkColors.isDark) colorScheme.tertiary.copy(alpha = 0.36f) else lerp(colorScheme.tertiaryContainer, colorScheme.tertiary, 0.32f).copy(alpha = 0.56f)
    }
    val washC = when (style) {
        PaperBackgroundStyle.CLEAN_PAPER -> if (inkColors.isDark) {
            lerp(baseColor, primary, 0.28f).copy(alpha = 0.48f)
        } else {
            lerp(Color.White, primary, 0.38f).copy(alpha = 0.54f)
        }
        PaperBackgroundStyle.BOLD_MESH -> colorScheme.secondary.copy(alpha = if (inkColors.isDark) 0.60f else 0.62f)
        PaperBackgroundStyle.GEO_ART -> colorScheme.secondary.copy(alpha = if (inkColors.isDark) 0.42f else 0.48f)
        PaperBackgroundStyle.NOIR_MIST -> Color(0xFF283044).copy(alpha = 0.44f)
        PaperBackgroundStyle.MONO_PAPER -> if (inkColors.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF7A6D5C).copy(alpha = 0.16f)
        PaperBackgroundStyle.WARM_SILK -> if (inkColors.isDark) Color(0xFF7A4448).copy(alpha = 0.48f) else Color(0xFFD89D8B).copy(alpha = 0.54f)
        PaperBackgroundStyle.SOFT_WASH -> if (inkColors.isDark) colorScheme.secondary.copy(alpha = 0.36f) else lerp(colorScheme.secondaryContainer, colorScheme.secondary, 0.28f).copy(alpha = 0.50f)
    }
    val washD = when (style) {
        PaperBackgroundStyle.CLEAN_PAPER -> Color.Transparent
        PaperBackgroundStyle.BOLD_MESH -> lerp(colorScheme.primary, colorScheme.tertiary, 0.45f).copy(alpha = if (inkColors.isDark) 0.50f else 0.54f)
        PaperBackgroundStyle.GEO_ART -> lerp(colorScheme.primary, Color(0xFFD8A45D), 0.55f).copy(alpha = if (inkColors.isDark) 0.40f else 0.48f)
        PaperBackgroundStyle.NOIR_MIST -> Color(0xFF8C7A58).copy(alpha = 0.22f)
        PaperBackgroundStyle.MONO_PAPER -> Color.Transparent
        PaperBackgroundStyle.WARM_SILK -> if (inkColors.isDark) Color(0xFF9C7E46).copy(alpha = 0.44f) else Color(0xFFE8C684).copy(alpha = 0.56f)
        PaperBackgroundStyle.SOFT_WASH -> if (inkColors.isDark) colorScheme.primary.copy(alpha = 0.26f) else lerp(colorScheme.primaryContainer, colorScheme.tertiaryContainer, 0.45f).copy(alpha = 0.42f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val dim = max(w, h)

        // 1. Base rag / mushaf paper color
        drawRect(color = baseColor)

        // 2. Ambient gradient pools (gives optical glass color & contrast to bend!)
        if (style == PaperBackgroundStyle.CLEAN_PAPER) {
            if (isDarkCanvas) {
                // Dark single-hue vertical/diagonal ramp: lighter theme shade -> deep dark theme shade
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            lerp(baseColor, primary, 0.32f),
                            baseColor,
                            lerp(Color.Black, primary, 0.10f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w * 0.85f, h)
                    )
                )
                // Soft lighter single-hue glow top-left + darker rich pool bottom-right
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washA, Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.08f),
                        radius = dim * 0.62f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washC, Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.90f),
                        radius = dim * 0.56f
                    )
                )
            } else {
                // Really light clean white paper with a noticeable airy splash of the single theme color
                // across top, whisper through middle, and bottom — bright & colorful without getting dark.
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.07f),
                            Color.Transparent,
                            primary.copy(alpha = 0.06f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washA, Color.Transparent),
                        center = Offset(w * 0.50f, -h * 0.02f),
                        radius = dim * 0.56f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washC, Color.Transparent),
                        center = Offset(w * 0.50f, h * 1.02f),
                        radius = dim * 0.54f
                    )
                )
            }
        } else {
            if (style == PaperBackgroundStyle.WARM_SILK) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(washA, washC, baseColor, washB),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
            }
            if (washA.alpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washA, Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.16f),
                        radius = dim * 0.54f
                    )
                )
            }
            if (washB.alpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washB, Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.34f),
                        radius = dim * 0.50f
                    )
                )
            }
            if (washC.alpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washC, Color.Transparent),
                        center = Offset(w * 0.24f, h * 0.78f),
                        radius = dim * 0.48f
                    )
                )
            }
            if (washD.alpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washD, Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.88f),
                        radius = dim * 0.42f
                    )
                )
            }
        }

        // 2b. Crisp high-contrast shapes/bands behind the glass so bevel bending & prism split POP!
        when (style) {
            PaperBackgroundStyle.CLEAN_PAPER -> {
                // Deliberately clean: zero lines, discs, or watermarks.
                // Dark mode gets a soft atmospheric vignette; Light mode stays pure airy white.
                if (isDarkCanvas) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.28f)
                            ),
                            center = Offset(w * 0.5f, h * 0.42f),
                            radius = dim * 0.74f
                        )
                    )
                }
            }
            PaperBackgroundStyle.BOLD_MESH -> {
                // Crisp luminous pigment discs + diagonal brush ribbon
                drawCircle(
                    color = colorScheme.primary.copy(alpha = if (isDarkCanvas) 0.48f else 0.44f),
                    radius = w * 0.30f,
                    center = Offset(w * 0.16f, h * 0.28f)
                )
                drawCircle(
                    color = colorScheme.tertiary.copy(alpha = if (isDarkCanvas) 0.46f else 0.42f),
                    radius = w * 0.26f,
                    center = Offset(w * 0.86f, h * 0.56f)
                )
                drawCircle(
                    color = (if (isDarkCanvas) Color(0xFFE4B46E) else colorScheme.secondary).copy(alpha = 0.34f),
                    radius = w * 0.22f,
                    center = Offset(w * 0.24f, h * 0.72f)
                )
                rotate(degrees = -22f, pivot = Offset(w * 0.5f, h * 0.48f)) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isDarkCanvas) 0.16f else 0.32f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset(-w * 0.3f, h * 0.42f),
                        size = androidx.compose.ui.geometry.Size(w * 1.6f, h * 0.11f)
                    )
                }
            }
            PaperBackgroundStyle.MONO_PAPER -> {
                // Authentic printed Mushaf horizontal ruling lines so curved glass visibly warps ink lines!
                val lineColor = (if (isDarkCanvas) Color.White else inkColors.ink).copy(alpha = if (isDarkCanvas) 0.13f else 0.12f)
                val step = 36.dp.toPx()
                var ly = step
                while (ly < h) {
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, ly),
                        end = Offset(w, ly),
                        strokeWidth = 1.dp.toPx()
                    )
                    ly += step
                }
                // Crisp vertical margin rules
                drawLine(
                    color = colorScheme.tertiary.copy(alpha = 0.32f),
                    start = Offset(w * 0.10f, 0f),
                    end = Offset(w * 0.10f, h),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = colorScheme.tertiary.copy(alpha = 0.32f),
                    start = Offset(w * 0.90f, 0f),
                    end = Offset(w * 0.90f, h),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            PaperBackgroundStyle.NOIR_MIST -> {
                // Dramatic angled light shafts + crisp arc over obsidian rag paper
                rotate(degrees = 28f, pivot = Offset(w * 0.5f, h * 0.45f)) {
                    drawRect(
                        color = Color(0xFF4F9D85).copy(alpha = 0.24f),
                        topLeft = Offset(-w * 0.2f, h * 0.22f),
                        size = androidx.compose.ui.geometry.Size(w * 1.4f, 68.dp.toPx())
                    )
                    drawRect(
                        color = Color(0xFFD29B54).copy(alpha = 0.22f),
                        topLeft = Offset(-w * 0.2f, h * 0.54f),
                        size = androidx.compose.ui.geometry.Size(w * 1.4f, 44.dp.toPx())
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = w * 0.42f,
                    center = Offset(w * 0.78f, h * 0.28f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            PaperBackgroundStyle.WARM_SILK -> {
                // Sculptural crisp folded-paper diagonal curves
                val ridgeColor = (if (isDarkCanvas) Color(0xFFFFE6C2) else Color.White).copy(alpha = if (isDarkCanvas) 0.18f else 0.34f)
                val bands = listOf(0.20f, 0.38f, 0.56f, 0.74f)
                bands.forEachIndexed { idx, frac ->
                    drawCircle(
                        color = if (idx % 2 == 0) washA.copy(alpha = 0.36f) else washB.copy(alpha = 0.30f),
                        radius = w * (0.52f + idx * 0.08f),
                        center = Offset(if (idx % 2 == 0) -w * 0.12f else w * 1.12f, h * frac)
                    )
                    drawCircle(
                        color = ridgeColor,
                        radius = w * (0.52f + idx * 0.08f),
                        center = Offset(if (idx % 2 == 0) -w * 0.12f else w * 1.12f, h * frac),
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                }
            }
            PaperBackgroundStyle.GEO_ART -> {
                // Crisp Islamic geometric grid & concentric arches built to showcase optical bevel bending!
                val gridCol = (if (isDarkCanvas) Color.White else inkColors.ink).copy(alpha = if (isDarkCanvas) 0.18f else 0.14f)
                val accentDisc = colorScheme.tertiary.copy(alpha = if (isDarkCanvas) 0.42f else 0.44f)
                val primaryDisc = colorScheme.primary.copy(alpha = if (isDarkCanvas) 0.46f else 0.42f)
                drawCircle(color = primaryDisc, radius = w * 0.28f, center = Offset(w * 0.20f, h * 0.22f))
                drawCircle(color = accentDisc, radius = w * 0.22f, center = Offset(w * 0.80f, h * 0.48f))
                drawCircle(color = primaryDisc, radius = w * 0.20f, center = Offset(w * 0.28f, h * 0.78f))
                val cell = w * 0.28f
                var gy = cell * 0.4f
                while (gy < h + cell) {
                    var gx = cell * 0.2f
                    while (gx < w + cell) {
                        val c = Offset(gx, gy)
                        val r = cell * 0.36f
                        val tl = Offset(c.x - r, c.y - r)
                        drawRect(color = gridCol, topLeft = tl, size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f), style = Stroke(width = 1.1.dp.toPx()))
                        rotate(degrees = 45f, pivot = c) {
                            drawRect(color = gridCol, topLeft = tl, size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f), style = Stroke(width = 1.1.dp.toPx()))
                        }
                        gx += cell
                    }
                    gy += cell
                }
            }
            PaperBackgroundStyle.SOFT_WASH -> {
                // Gentle architectural concentric rings so even calm Wash bends real crisp arcs!
                val ringCol = (if (isDarkCanvas) Color.White else inkColors.ink).copy(alpha = if (isDarkCanvas) 0.12f else 0.09f)
                listOf(0.28f, 0.46f, 0.66f).forEach { frac ->
                    drawCircle(
                        color = ringCol,
                        radius = w * frac,
                        center = Offset(w * 0.82f, h * 0.28f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }

        // 3. Quiet geometric Rub el Hizb watermark etched subtly into the paper
        if (showWatermark) {
            val wmCenter = Offset(w * 0.82f, h * 0.24f)
            val wmSize = (minOf(w, h) * 0.32f)
            val wmStroke = Stroke(width = 1.5.dp.toPx())
            val wmColor = (if (isDarkCanvas) Color.White else inkColors.ink).copy(
                alpha = if (isDarkCanvas) 0.20f else 0.14f
            )
            val topLeft = Offset(wmCenter.x - wmSize / 2f, wmCenter.y - wmSize / 2f)
            drawRect(
                color = wmColor,
                topLeft = topLeft,
                size = androidx.compose.ui.geometry.Size(wmSize, wmSize),
                style = wmStroke
            )
            rotate(degrees = 45f, pivot = wmCenter) {
                drawRect(
                    color = wmColor,
                    topLeft = topLeft,
                    size = androidx.compose.ui.geometry.Size(wmSize, wmSize),
                    style = wmStroke
                )
            }
            drawCircle(
                color = wmColor,
                radius = wmSize * 0.30f,
                center = wmCenter,
                style = wmStroke
            )
        }

        // 4. Tactile tiled cotton paper grain + fibers
        if (style == PaperBackgroundStyle.CLEAN_PAPER) {
            if (isDarkCanvas) {
                drawRect(
                    brush = grainBrush,
                    alpha = grainAlpha.coerceIn(0f, 0.38f),
                    blendMode = BlendMode.Overlay
                )
                drawRect(
                    brush = grainBrush,
                    alpha = (grainAlpha * 0.35f).coerceIn(0f, 0.16f),
                    blendMode = BlendMode.Softlight
                )
            } else {
                // Keep Light paper genuinely bright & white while preserving tactile cotton tooth
                drawRect(
                    brush = grainBrush,
                    alpha = (grainAlpha * 0.44f).coerceIn(0f, 0.18f),
                    blendMode = BlendMode.Multiply
                )
                drawRect(
                    brush = grainBrush,
                    alpha = (grainAlpha * 0.28f).coerceIn(0f, 0.12f),
                    blendMode = BlendMode.Softlight
                )
            }
        } else {
            drawRect(
                brush = grainBrush,
                alpha = grainAlpha.coerceIn(0f, 0.45f),
                blendMode = if (isDarkCanvas) BlendMode.Overlay else BlendMode.Multiply
            )
        }
    }
}
