package com.example.ui.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ScriptStyle
import com.example.data.SurahInfo
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrandGold
import com.example.ui.theme.ReadingSurfaceColors

/**
 * Edition-specific color palette for printed Mushaf borders, Surah header banners,
 * ayah medallions, and marginalia rosettes, adapting cleanly to Light, Paper, and Dark/OLED surfaces.
 */
data class MushafEditionPalette(
    val borderPrimary: Color,
    val borderSecondary: Color,
    val bannerFill: Color,
    val bannerAccentFill: Color,
    val ornamentHighlight: Color,
    val medallionColor: Color,
    val selectionTint: Color,
    val selectionBorder: Color,
    val paperEdgeLine: Color,
    val spineShadow: Color,
    val styleVariant: MushafBannerVariant
)

enum class MushafBannerVariant {
    MADANI_1421,
    CLASSIC_1405,
    SHEMERLY,
    INDOPAK_IMLAEI
}

fun resolveMushafEditionPalette(
    scriptStyle: ScriptStyle,
    surfaceColors: ReadingSurfaceColors
): MushafEditionPalette {
    val isDark = surfaceColors.isDark
    val accent = surfaceColors.ornamentAccent
    val paperEdge = if (isDark) Color(0xFF424242) else lerp(surfaceColors.hairlineBorder, accent, 0.22f)
    val spine = if (isDark) Color(0xFF000000) else Color(0xFF3E3529)
    val variant = when (scriptStyle) {
        ScriptStyle.UTHMANI, ScriptStyle.TAJWEED -> MushafBannerVariant.MADANI_1421
        ScriptStyle.UTHMANI_REGULAR -> MushafBannerVariant.CLASSIC_1405
        ScriptStyle.SHEMERLY -> MushafBannerVariant.SHEMERLY
        ScriptStyle.INDO_PAK, ScriptStyle.LPMQ -> MushafBannerVariant.INDOPAK_IMLAEI
    }
    return if (!isDark) {
        MushafEditionPalette(
            borderPrimary = accent,
            borderSecondary = BrandGold,
            bannerFill = accent.copy(alpha = 0.08f),
            bannerAccentFill = accent.copy(alpha = 0.14f),
            ornamentHighlight = BrandGold,
            medallionColor = accent,
            selectionTint = accent.copy(alpha = 0.14f),
            selectionBorder = accent.copy(alpha = 0.36f),
            paperEdgeLine = paperEdge,
            spineShadow = spine,
            styleVariant = variant
        )
    } else {
        val softAccent = lerp(accent, Color.White, 0.22f)
        MushafEditionPalette(
            borderPrimary = softAccent,
            borderSecondary = BrandGold,
            bannerFill = softAccent.copy(alpha = 0.12f),
            bannerAccentFill = softAccent.copy(alpha = 0.20f),
            ornamentHighlight = BrandGold,
            medallionColor = softAccent,
            selectionTint = softAccent.copy(alpha = 0.20f),
            selectionBorder = softAccent.copy(alpha = 0.44f),
            paperEdgeLine = paperEdge,
            spineShadow = spine,
            styleVariant = variant
        )
    }
}

/**
 * Draws the outer printed book page surface:
 * - Multi-layered stacked paper-edge lines on the outer margin (Right on odd pages, Left on even pages)
 * - Soft vertical binding spine shadow on the inner gutter (Left on odd pages, Right on even pages)
 * - Optional outer-margin 8-point Rub el Hizb star rosette (and Sajdah accent) outside the text border
 */
fun DrawScope.drawPrintedPagePaperAndMargins(
    pageNumber: Int,
    surfaceColors: ReadingSurfaceColors,
    palette: MushafEditionPalette,
    isOddPage: Boolean = pageNumber % 2 == 1,
    showSpineShadow: Boolean = true,
    showPaperEdges: Boolean = true,
    showMarginRosette: Boolean = true,
    hasSajdah: Boolean = false
) {
    // 1. Paper surface
    drawRect(color = surfaceColors.pageBackground)

    // 2. Subtle warm page sheen
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.borderPrimary.copy(alpha = 0.025f),
                Color.Transparent,
                palette.borderSecondary.copy(alpha = 0.025f)
            )
        )
    )

    // 3. Inner binding spine / gutter shadow (Left on odd/right-hand page, Right on even/left-hand page)
    if (showSpineShadow) {
        val spineWidth = 22.dp.toPx()
        val maxAlpha = if (surfaceColors.isDark) 0.45f else 0.16f
        val midAlpha = if (surfaceColors.isDark) 0.18f else 0.05f
        if (isOddPage) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.spineShadow.copy(alpha = maxAlpha),
                        palette.spineShadow.copy(alpha = midAlpha),
                        Color.Transparent
                    ),
                    startX = 0f,
                    endX = spineWidth
                ),
                topLeft = Offset.Zero,
                size = Size(spineWidth, size.height)
            )
        } else {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.spineShadow.copy(alpha = midAlpha),
                        palette.spineShadow.copy(alpha = maxAlpha)
                    ),
                    startX = size.width - spineWidth,
                    endX = size.width
                ),
                topLeft = Offset(size.width - spineWidth, 0f),
                size = Size(spineWidth, size.height)
            )
        }
    }

    // 4. Stacked paper-edge thickness lines on the OUTER edge (Right on odd page, Left on even page)
    if (showPaperEdges) {
        val edgeCount = 4
        val stepPx = 2.3.dp.toPx()
        val strokePx = 0.75.dp.toPx()
        for (i in 0 until edgeCount) {
            val inset = 1.dp.toPx() + i * stepPx
            val alpha = (0.44f - i * 0.08f).coerceAtLeast(0.14f)
            val x = if (isOddPage) size.width - inset else inset
            drawLine(
                color = palette.paperEdgeLine.copy(alpha = alpha),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = strokePx
            )
        }
    }

    // 5. Outer margin 8-point Rub el Hizb star rosette (placed cleanly in outer margin outside text frame)
    if (showMarginRosette) {
        val rosetteRadius = 6.2.dp.toPx()
        val marginCenterX = if (isOddPage) {
            size.width - 14.dp.toPx()
        } else {
            14.dp.toPx()
        }
        val rosetteY = size.height * 0.24f
        drawRubElHizbStar(
            center = Offset(marginCenterX, rosetteY),
            radius = rosetteRadius,
            primaryColor = palette.borderPrimary.copy(alpha = 0.78f),
            accentColor = palette.borderSecondary.copy(alpha = 0.85f),
            fillColor = palette.bannerFill
        )

        if (hasSajdah) {
            val sajdahY = size.height * 0.54f
            drawSajdahMarginEmblem(
                center = Offset(marginCenterX, sajdahY),
                radius = 5.5.dp.toPx(),
                strokeColor = palette.borderPrimary.copy(alpha = 0.82f),
                accentColor = palette.ornamentHighlight
            )
        }
    }
}

/**
 * Draws the slim Ikhfa manuscript border enclosing the Quran lines:
 * - Standard pages (3..604): crisp 1dp rounded theme hairline + 4 tiny rotated gold corner gems
 * - Ceremonial opening pages (1 & 2): slim double rounded hairline in theme accent & gold + corner gems
 */
fun DrawScope.drawPrintedManuscriptTextBorder(
    palette: MushafEditionPalette,
    isCeremonialOpeningPage: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 4f || h <= 4f) return

    val outerRadius = 10.dp.toPx()
    val cornerOffset = 2.8.dp.toPx()

    if (isCeremonialOpeningPage) {
        val outerStroke = 1.25.dp.toPx()
        val innerInset = 3.dp.toPx()
        val innerStroke = 0.75.dp.toPx()
        val innerRadius = 8.dp.toPx()

        drawRoundRect(
            color = palette.borderPrimary.copy(alpha = 0.60f),
            topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
            size = Size(w - outerStroke, h - outerStroke),
            cornerRadius = CornerRadius(outerRadius),
            style = Stroke(width = outerStroke)
        )
        drawRoundRect(
            color = palette.borderSecondary.copy(alpha = 0.65f),
            topLeft = Offset(innerInset, innerInset),
            size = Size(w - innerInset * 2f, h - innerInset * 2f),
            cornerRadius = CornerRadius(innerRadius),
            style = Stroke(width = innerStroke)
        )

        val gemSize = 4.5.dp.toPx()
        val corners = listOf(
            Offset(cornerOffset, cornerOffset),
            Offset(w - cornerOffset, cornerOffset),
            Offset(cornerOffset, h - cornerOffset),
            Offset(w - cornerOffset, h - cornerOffset)
        )
        corners.forEach { corner ->
            drawRotatedGem(corner, gemSize, palette.borderSecondary)
        }
    } else {
        val outerStroke = 1.dp.toPx()
        drawRoundRect(
            color = palette.borderPrimary.copy(alpha = 0.45f),
            topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
            size = Size(w - outerStroke, h - outerStroke),
            cornerRadius = CornerRadius(outerRadius),
            style = Stroke(width = outerStroke)
        )

        val gemSize = 3.dp.toPx()
        val corners = listOf(
            Offset(cornerOffset, cornerOffset),
            Offset(w - cornerOffset, cornerOffset),
            Offset(cornerOffset, h - cornerOffset),
            Offset(w - cornerOffset, h - cornerOffset)
        )
        corners.forEach { corner ->
            drawRotatedGem(corner, gemSize, palette.borderSecondary)
        }
    }
}

private fun DrawScope.drawRotatedGem(center: Offset, size: Float, color: Color) {
    rotate(degrees = 33f, pivot = center) {
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - size / 2f, center.y - size / 2f),
            size = Size(size, size),
            cornerRadius = CornerRadius(size * 0.18f)
        )
    }
}

/**
 * Authentic full-width rectangular printed Surah header banner matching the Madani 1421,
 * Classic Madani 1405, Shemerly, and Indo-Pak / Imla'i editions.
 */
@Composable
fun PrintedSurahHeaderBanner(
    surahTitleArabic: String,
    subtitleText: String?,
    palette: MushafEditionPalette,
    inkColor: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val verticalPad: Dp = if (compact) 4.dp else 7.dp
    val titleSize = if (compact) 16.sp else 21.sp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawPrintedSurahBannerArtwork(palette = palette, compact = compact)
            }
            .padding(
                horizontal = if (compact) 28.dp else 44.dp,
                vertical = verticalPad
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = surahTitleArabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = titleSize,
                    lineHeight = (titleSize.value * 1.28f).sp,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    color = inkColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!subtitleText.isNullOrBlank() && !compact) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = palette.borderPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun PrintedSurahHeaderBanner(
    surahInfo: SurahInfo?,
    surahNumber: Int,
    palette: MushafEditionPalette,
    inkColor: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val arabicTitle = surahInfo?.arabicName?.let { name ->
        if (name.startsWith("سُورَة") || name.startsWith("سورة")) name else "سُورَةُ $name"
    } ?: "سُورَةُ $surahNumber"
    val subtitle = if (!compact && surahInfo != null) {
        "${surahInfo.transliteration} · ${surahInfo.ayahCount}"
    } else null

    PrintedSurahHeaderBanner(
        surahTitleArabic = arabicTitle,
        subtitleText = subtitle,
        palette = palette,
        inkColor = inkColor,
        compact = compact,
        modifier = modifier
    )
}

private fun DrawScope.drawPrintedSurahBannerArtwork(
    palette: MushafEditionPalette,
    compact: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 8f || h <= 8f) return

    val strokeW = if (compact) 0.9.dp.toPx() else 1.dp.toPx()
    val corner = CornerRadius(h / 2f)
    val cy = h / 2f

    // Clean Ikhfa rounded cartouche banner tinted with the active theme palette
    drawRoundRect(
        color = palette.bannerFill,
        topLeft = Offset.Zero,
        size = Size(w, h),
        cornerRadius = corner
    )
    drawRoundRect(
        color = palette.borderPrimary.copy(alpha = 0.35f),
        topLeft = Offset(strokeW / 2f, strokeW / 2f),
        size = Size(w - strokeW, h - strokeW),
        cornerRadius = corner,
        style = Stroke(width = strokeW)
    )

    // Subtle rotated BrandGold gem finials anchoring both ends
    val gemSize = if (compact) 5.dp.toPx() else 6.5.dp.toPx()
    val insetX = (if (compact) 14.dp else 20.dp).toPx().coerceAtMost(w * 0.16f)
    drawRotatedGem(Offset(insetX, cy), gemSize, palette.borderSecondary)
    drawRotatedGem(Offset(w - insetX, cy), gemSize, palette.borderSecondary)
}

private fun DrawScope.drawCartoucheBracket(
    x: Float,
    height: Float,
    inset: Float,
    curveRadius: Float,
    isLeft: Boolean,
    color: Color
) {
    val dir = if (isLeft) 1f else -1f
    val path = Path().apply {
        moveTo(x, inset)
        cubicTo(
            x + dir * curveRadius * 0.85f, height * 0.22f,
            x + dir * curveRadius * 0.85f, height * 0.78f,
            x, height - inset
        )
    }
    drawPath(
        path = path,
        color = color.copy(alpha = 0.85f),
        style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
    )
}

/**
 * Draws an authentic 8-point Islamic Rub el Hizb star rosette (two overlapping rotated squares + center ring).
 */
fun DrawScope.drawRubElHizbStar(
    center: Offset,
    radius: Float,
    primaryColor: Color,
    accentColor: Color,
    fillColor: Color
) {
    val side = radius * 1.42f
    val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)
    val squareSize = Size(side, side)
    val stroke = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Miter)

    // First square (0 deg)
    drawRect(color = fillColor, topLeft = topLeft, size = squareSize)
    drawRect(color = primaryColor, topLeft = topLeft, size = squareSize, style = stroke)

    // Second square (45 deg)
    rotate(degrees = 45f, pivot = center) {
        drawRect(color = fillColor, topLeft = topLeft, size = squareSize)
        drawRect(color = primaryColor, topLeft = topLeft, size = squareSize, style = stroke)
    }

    // Center gold/accent ring + dot
    drawCircle(
        color = accentColor,
        radius = radius * 0.42f,
        center = center,
        style = Stroke(width = 0.85.dp.toPx())
    )
    drawCircle(
        color = primaryColor,
        radius = radius * 0.16f,
        center = center
    )
}

private fun DrawScope.drawSajdahMarginEmblem(
    center: Offset,
    radius: Float,
    strokeColor: Color,
    accentColor: Color
) {
    val arch = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.72f, center.y)
        lineTo(center.x + radius * 0.55f, center.y + radius * 0.85f)
        lineTo(center.x - radius * 0.55f, center.y + radius * 0.85f)
        lineTo(center.x - radius * 0.72f, center.y)
        close()
    }
    drawPath(arch, color = accentColor.copy(alpha = 0.25f))
    drawPath(arch, color = strokeColor, style = Stroke(width = 1.dp.toPx()))
    drawCircle(color = accentColor, radius = 1.5.dp.toPx(), center = center)
}

private fun DrawScope.drawDiamond(
    center: Offset,
    radius: Float,
    color: Color,
    strokeOnly: Boolean = false
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    if (strokeOnly) {
        drawPath(path, color = color, style = Stroke(width = 0.8.dp.toPx()))
    } else {
        drawPath(path, color = color)
    }
}
