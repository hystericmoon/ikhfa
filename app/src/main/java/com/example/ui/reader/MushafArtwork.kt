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
import com.example.ui.theme.ReadingSurfaceColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
    val paperEdge = if (isDark) Color(0xFF424242) else Color(0xFFB5AA93)
    val spine = if (isDark) Color(0xFF000000) else Color(0xFF3E3529)

    return when (scriptStyle) {
        ScriptStyle.UTHMANI, ScriptStyle.TAJWEED -> {
            // Madani 1421 — muted sage-teal & soft gold
            if (!isDark) {
                MushafEditionPalette(
                    borderPrimary = Color(0xFF5A8A7D),
                    borderSecondary = Color(0xFFC39C4A),
                    bannerFill = Color(0xFFEAF2EF),
                    bannerAccentFill = Color(0xFFD5E6E0),
                    ornamentHighlight = Color(0xFFC39C4A),
                    medallionColor = Color(0xFF4F7F72),
                    selectionTint = Color(0xFF4E8C7D).copy(alpha = 0.18f),
                    selectionBorder = Color(0xFF3A7264).copy(alpha = 0.40f),
                    paperEdgeLine = paperEdge,
                    spineShadow = spine,
                    styleVariant = MushafBannerVariant.MADANI_1421
                )
            } else {
                MushafEditionPalette(
                    borderPrimary = Color(0xFF72B0A0),
                    borderSecondary = Color(0xFFD9B664),
                    bannerFill = Color(0xFF152520),
                    bannerAccentFill = Color(0xFF1F3830),
                    ornamentHighlight = Color(0xFFD9B664),
                    medallionColor = Color(0xFF83C2B2),
                    selectionTint = Color(0xFF6AB5A3).copy(alpha = 0.24f),
                    selectionBorder = Color(0xFF85CFC0).copy(alpha = 0.50f),
                    paperEdgeLine = paperEdge,
                    spineShadow = spine,
                    styleVariant = MushafBannerVariant.MADANI_1421
                )
            }
        }

        ScriptStyle.UTHMANI_REGULAR -> {
            // Classic Madani 1405 — crisp ink-black / warm charcoal
            if (!isDark) {
                MushafEditionPalette(
                    borderPrimary = Color(0xFF1F1E1C),
                    borderSecondary = Color(0xFF54504A),
                    bannerFill = Color(0xFFFBF9F4),
                    bannerAccentFill = Color(0xFFEDEAE2),
                    ornamentHighlight = Color(0xFF2B2824),
                    medallionColor = Color(0xFF2C2A27),
                    selectionTint = Color(0xFF3E6F64).copy(alpha = 0.16f),
                    selectionBorder = Color(0xFF2D594F).copy(alpha = 0.36f),
                    paperEdgeLine = paperEdge,
                    spineShadow = spine,
                    styleVariant = MushafBannerVariant.CLASSIC_1405
                )
            } else {
                MushafEditionPalette(
                    borderPrimary = Color(0xFFD9D5CC),
                    borderSecondary = Color(0xFF918C82),
                    bannerFill = Color(0xFF171715),
                    bannerAccentFill = Color(0xFF242320),
                    ornamentHighlight = Color(0xFFE5E1D8),
                    medallionColor = Color(0xFFC9C4B8),
                    selectionTint = Color(0xFF72B5A4).copy(alpha = 0.22f),
                    selectionBorder = Color(0xFF8EC9BA).copy(alpha = 0.45f),
                    paperEdgeLine = paperEdge,
                    spineShadow = spine,
                    styleVariant = MushafBannerVariant.CLASSIC_1405
                )
            }
        }

        ScriptStyle.SHEMERLY -> {
            // Shemerly Mushaf — warm terracotta / peach & amber-gold
            if (!isDark) {
                MushafEditionPalette(
                    borderPrimary = Color(0xFFC96F3C),
                    borderSecondary = Color(0xFFDE9B43),
                    bannerFill = Color(0xFFFBE6D2),
                    bannerAccentFill = Color(0xFFF4CBA6),
                    ornamentHighlight = Color(0xFFB55A2A),
                    medallionColor = Color(0xFF2A211B),
                    selectionTint = Color(0xFFC96F3C).copy(alpha = 0.17f),
                    selectionBorder = Color(0xFFB25A28).copy(alpha = 0.40f),
                    paperEdgeLine = paperEdge,
                    spineShadow = spine,
                    styleVariant = MushafBannerVariant.SHEMERLY
                )
            } else {
                MushafEditionPalette(
                    borderPrimary = Color(0xFFE4935E),
                    borderSecondary = Color(0xFFEBB665),
                    bannerFill = Color(0xFF2B1C14),
                    bannerAccentFill = Color(0xFF3E271B),
                    ornamentHighlight = Color(0xFFF1B87D),
                    medallionColor = Color(0xFFE6B68A),
                    selectionTint = Color(0xFFE4935E).copy(alpha = 0.24f),
                    selectionBorder = Color(0xFFF0AD7C).copy(alpha = 0.48f),
                    paperEdgeLine = paperEdge,
                    spineShadow = spine,
                    styleVariant = MushafBannerVariant.SHEMERLY
                )
            }
        }

        ScriptStyle.INDO_PAK, ScriptStyle.LPMQ -> {
            // Indo-Pak & Rasm Imla'i (Iqro' / Kemenag) — classic emerald & gold
            if (!isDark) {
                MushafEditionPalette(
                    borderPrimary = Color(0xFF1D6B4A),
                    borderSecondary = Color(0xFFC59B38),
                    bannerFill = Color(0xFFE6F3EC),
                    bannerAccentFill = Color(0xFFCDE6D8),
                    ornamentHighlight = Color(0xFFC59B38),
                    medallionColor = Color(0xFF1B6445),
                    selectionTint = Color(0xFF1D6B4A).copy(alpha = 0.16f),
                    selectionBorder = Color(0xFF16563B).copy(alpha = 0.38f),
                    paperEdgeLine = paperEdge,
                    spineShadow = spine,
                    styleVariant = MushafBannerVariant.INDOPAK_IMLAEI
                )
            } else {
                MushafEditionPalette(
                    borderPrimary = Color(0xFF5DC494),
                    borderSecondary = Color(0xFFE0BA5F),
                    bannerFill = Color(0xFF11261C),
                    bannerAccentFill = Color(0xFF1A3A2B),
                    ornamentHighlight = Color(0xFFE0BA5F),
                    medallionColor = Color(0xFF72D1A5),
                    selectionTint = Color(0xFF5DC494).copy(alpha = 0.22f),
                    selectionBorder = Color(0xFF78D6AA).copy(alpha = 0.48f),
                    paperEdgeLine = paperEdge,
                    spineShadow = spine,
                    styleVariant = MushafBannerVariant.INDOPAK_IMLAEI
                )
            }
        }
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
 * Draws the authentic rectangular printed Mushaf manuscript border enclosing the 15 lines:
 * - Standard pages (3..604): sharp rectangular outer frame + inner double hairline + stepped geometric corner rosettes
 * - Ceremonial opening pages (1 & 2): richer double-banded illuminated ornamental border with repeating diamond lattice
 */
fun DrawScope.drawPrintedManuscriptTextBorder(
    palette: MushafEditionPalette,
    isCeremonialOpeningPage: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 4f || h <= 4f) return

    if (isCeremonialOpeningPage) {
        val band = 8.5.dp.toPx()
        val outerStroke = 1.6.dp.toPx()
        val innerStroke = 1.1.dp.toPx()

        // Outer illuminated band fill
        drawRect(
            color = palette.bannerFill.copy(alpha = 0.85f),
            topLeft = Offset(0f, 0f),
            size = Size(w, band)
        )
        drawRect(
            color = palette.bannerFill.copy(alpha = 0.85f),
            topLeft = Offset(0f, h - band),
            size = Size(w, band)
        )
        drawRect(
            color = palette.bannerFill.copy(alpha = 0.85f),
            topLeft = Offset(0f, band),
            size = Size(band, h - band * 2f)
        )
        drawRect(
            color = palette.bannerFill.copy(alpha = 0.85f),
            topLeft = Offset(w - band, band),
            size = Size(band, h - band * 2f)
        )

        // Outer and inner crisp rectangular borders
        drawRect(
            color = palette.borderPrimary,
            topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
            size = Size(w - outerStroke, h - outerStroke),
            style = Stroke(width = outerStroke)
        )
        drawRect(
            color = palette.borderSecondary.copy(alpha = 0.85f),
            topLeft = Offset(2.8.dp.toPx(), 2.8.dp.toPx()),
            size = Size(w - 5.6.dp.toPx(), h - 5.6.dp.toPx()),
            style = Stroke(width = 0.75.dp.toPx())
        )
        drawRect(
            color = palette.borderPrimary,
            topLeft = Offset(band, band),
            size = Size(w - band * 2f, h - band * 2f),
            style = Stroke(width = innerStroke)
        )
        drawRect(
            color = palette.borderSecondary.copy(alpha = 0.75f),
            topLeft = Offset(band + 2.5.dp.toPx(), band + 2.5.dp.toPx()),
            size = Size(w - (band + 2.5.dp.toPx()) * 2f, h - (band + 2.5.dp.toPx()) * 2f),
            style = Stroke(width = 0.65.dp.toPx())
        )

        // Repeating diamond filigree along top & bottom bands
        val step = 10.dp.toPx()
        val diamondR = 2.6.dp.toPx()
        var x = band + step * 0.5f
        while (x < w - band - diamondR) {
            drawDiamond(Offset(x, band / 2f), diamondR, palette.borderPrimary.copy(alpha = 0.62f))
            drawDiamond(Offset(x, h - band / 2f), diamondR, palette.borderPrimary.copy(alpha = 0.62f))
            x += step
        }
        // Repeating diamond filigree along left & right bands
        var y = band + step * 0.5f
        while (y < h - band - diamondR) {
            drawDiamond(Offset(band / 2f, y), diamondR, palette.borderPrimary.copy(alpha = 0.62f))
            drawDiamond(Offset(w - band / 2f, y), diamondR, palette.borderPrimary.copy(alpha = 0.62f))
            y += step
        }

        // Ceremonial 8-point corner rosettes
        val cr = band * 0.52f
        listOf(
            Offset(band / 2f, band / 2f),
            Offset(w - band / 2f, band / 2f),
            Offset(band / 2f, h - band / 2f),
            Offset(w - band / 2f, h - band / 2f)
        ).forEach { corner ->
            drawRubElHizbStar(
                center = corner,
                radius = cr,
                primaryColor = palette.borderPrimary,
                accentColor = palette.borderSecondary,
                fillColor = palette.bannerAccentFill
            )
        }
    } else {
        // Standard printed Mushaf sharp rectangular double-hairline frame + stepped corner brackets
        val outerStroke = 1.25.dp.toPx()
        val innerInset = 3.2.dp.toPx()
        val innerStroke = 0.75.dp.toPx()

        // Outer crisp rectangular rule
        drawRect(
            color = palette.borderPrimary.copy(alpha = 0.80f),
            topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
            size = Size(w - outerStroke, h - outerStroke),
            style = Stroke(width = outerStroke)
        )

        // Inner double-hairline rectangular border
        drawRect(
            color = palette.borderSecondary.copy(alpha = 0.62f),
            topLeft = Offset(innerInset, innerInset),
            size = Size(w - innerInset * 2f, h - innerInset * 2f),
            style = Stroke(width = innerStroke)
        )

        // Detailed stepped Islamic geometric corner brackets & mini corner rosettes
        val arm = 9.dp.toPx()
        val step = 3.2.dp.toPx()
        val cornerStroke = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
        val corners = listOf(
            Pair(1f, 1f),    // Top-Left
            Pair(-1f, 1f),   // Top-Right
            Pair(1f, -1f),   // Bottom-Left
            Pair(-1f, -1f)   // Bottom-Right
        )
        corners.forEach { (dx, dy) ->
            val ox = if (dx > 0) innerInset else w - innerInset
            val oy = if (dy > 0) innerInset else h - innerInset
            val bracketPath = Path().apply {
                moveTo(ox, oy + dy * arm)
                lineTo(ox + dx * step, oy + dy * arm)
                lineTo(ox + dx * step, oy + dy * step)
                lineTo(ox + dx * arm, oy + dy * step)
                lineTo(ox + dx * arm, oy)
            }
            drawPath(
                path = bracketPath,
                color = palette.borderPrimary.copy(alpha = 0.82f),
                style = cornerStroke
            )
            // Small corner rosette dot/diamond
            drawDiamond(
                center = Offset(ox + dx * (step * 0.55f), oy + dy * (step * 0.55f)),
                radius = 1.8.dp.toPx(),
                color = palette.borderSecondary
            )
        }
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

    val outerStroke = if (compact) 1.dp.toPx() else 1.25.dp.toPx()
    val inset = if (compact) 2.2.dp.toPx() else 3.dp.toPx()
    val sideWidth = (w * 0.25f).coerceIn(22.dp.toPx(), 78.dp.toPx())
    val cy = h / 2f

    // 1. Base rectangular banner fill
    drawRect(color = palette.bannerFill)

    // 2. Side ornate panel fills
    drawRect(
        color = palette.bannerAccentFill.copy(alpha = 0.72f),
        topLeft = Offset(inset, inset),
        size = Size(sideWidth - inset, h - inset * 2f)
    )
    drawRect(
        color = palette.bannerAccentFill.copy(alpha = 0.72f),
        topLeft = Offset(w - sideWidth, inset),
        size = Size(sideWidth - inset, h - inset * 2f)
    )

    // 3. Sharp double rectangular outer border
    drawRect(
        color = palette.borderPrimary,
        topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
        size = Size(w - outerStroke, h - outerStroke),
        style = Stroke(width = outerStroke)
    )
    drawRect(
        color = palette.borderSecondary.copy(alpha = 0.75f),
        topLeft = Offset(inset, inset),
        size = Size(w - inset * 2f, h - inset * 2f),
        style = Stroke(width = 0.75.dp.toPx())
    )

    // 4. Edition-specific side arabesque & cartouche framing
    val cartoucheLeft = sideWidth
    val cartoucheRight = w - sideWidth
    val neckRadius = (h * 0.34f).coerceAtMost(14.dp.toPx())

    when (palette.styleVariant) {
        MushafBannerVariant.MADANI_1421 -> {
            // Soft curved arabesque arches + botanical side loops (matching 02_mushaf_madani_1421)
            val stroke = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)
            listOf(true, false).forEach { isLeft ->
                val sx = if (isLeft) inset + 3.dp.toPx() else w - inset - 3.dp.toPx()
                val ex = if (isLeft) cartoucheLeft else cartoucheRight
                val midX = (sx + ex) / 2f
                val loopR = (h * 0.27f).coerceAtMost(11.dp.toPx())

                // Interlocking S-scroll waves
                val wavePath = Path().apply {
                    moveTo(sx, inset + 2.dp.toPx())
                    quadraticTo(midX, cy - loopR * 0.4f, ex, cy)
                    quadraticTo(midX, cy + loopR * 0.4f, sx, h - inset - 2.dp.toPx())
                }
                drawPath(wavePath, color = palette.borderPrimary.copy(alpha = 0.78f), style = stroke)
                drawCircle(
                    color = palette.borderSecondary.copy(alpha = 0.75f),
                    radius = loopR * 0.42f,
                    center = Offset(midX, cy),
                    style = Stroke(width = 0.85.dp.toPx())
                )
                drawCircle(
                    color = palette.borderPrimary.copy(alpha = 0.55f),
                    radius = 1.6.dp.toPx(),
                    center = Offset(midX, cy)
                )
            }
            // Curved cartouche brackets flanking central title
            drawCartoucheBracket(cartoucheLeft, h, inset, neckRadius, isLeft = true, color = palette.borderPrimary)
            drawCartoucheBracket(cartoucheRight, h, inset, neckRadius, isLeft = false, color = palette.borderPrimary)
        }

        MushafBannerVariant.CLASSIC_1405 -> {
            // Crisp black/charcoal dense arabesque lattice + twin circular medallions (matching 03_mushaf_classic_1405)
            val medallionR = (h * 0.32f).coerceAtMost(12.dp.toPx())
            listOf(true, false).forEach { isLeft ->
                val panelStart = if (isLeft) inset else cartoucheRight
                val panelEnd = if (isLeft) cartoucheLeft else w - inset
                val panelCenter = (panelStart + panelEnd) / 2f
                val medallionX = if (isLeft) panelEnd - medallionR * 1.15f else panelStart + medallionR * 1.15f
                val latticeStart = if (isLeft) panelStart + 2.dp.toPx() else medallionX + medallionR + 1.5.dp.toPx()
                val latticeEnd = if (isLeft) medallionX - medallionR - 1.5.dp.toPx() else panelEnd - 2.dp.toPx()

                // Dense geometric scrollwork lattice
                if (latticeEnd > latticeStart + 4f) {
                    val latticeW = latticeEnd - latticeStart
                    val cols = 3
                    val cellW = latticeW / cols
                    for (c in 0 until cols) {
                        val cx = latticeStart + cellW * (c + 0.5f)
                        drawDiamond(
                            center = Offset(cx, cy),
                            radius = (cellW * 0.42f).coerceAtMost(h * 0.28f),
                            color = palette.borderPrimary.copy(alpha = 0.75f),
                            strokeOnly = true
                        )
                        drawCircle(
                            color = palette.borderPrimary.copy(alpha = 0.70f),
                            radius = 1.4.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                }
                // Classic circular open medallion
                drawCircle(
                    color = palette.bannerFill,
                    radius = medallionR,
                    center = Offset(medallionX, cy)
                )
                drawCircle(
                    color = palette.borderPrimary,
                    radius = medallionR,
                    center = Offset(medallionX, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = palette.borderSecondary.copy(alpha = 0.7f),
                    radius = medallionR * 0.72f,
                    center = Offset(medallionX, cy),
                    style = Stroke(width = 0.6.dp.toPx())
                )
                // Inner accent dot at outer corner
                drawCircle(
                    color = palette.borderPrimary,
                    radius = 1.2.dp.toPx(),
                    center = Offset(panelCenter, inset + 2.dp.toPx())
                )
            }
            // Central double-curved cartouche frame
            drawCartoucheBracket(cartoucheLeft, h, inset, neckRadius, isLeft = true, color = palette.borderPrimary)
            drawCartoucheBracket(cartoucheRight, h, inset, neckRadius, isLeft = false, color = palette.borderPrimary)
        }

        MushafBannerVariant.SHEMERLY -> {
            // Warm terracotta/peach banner with white-outlined diamond side medallions (matching 04_mushaf_shemerly)
            val step = 6.dp.toPx()
            // Subtle zig-zag ornamental trim along top & bottom
            val trimStroke = Stroke(width = 0.75.dp.toPx())
            val topZig = Path().apply {
                moveTo(inset, inset + 1.5.dp.toPx())
                var x = inset
                var up = false
                while (x < w - inset) {
                    x = (x + step).coerceAtMost(w - inset)
                    lineTo(x, inset + if (up) 1.dp.toPx() else 3.2.dp.toPx())
                    up = !up
                }
            }
            drawPath(topZig, color = palette.borderPrimary.copy(alpha = 0.55f), style = trimStroke)

            // Side diamond medallions with bright center
            listOf(true, false).forEach { isLeft ->
                val panelStart = if (isLeft) inset else cartoucheRight
                val panelEnd = if (isLeft) cartoucheLeft else w - inset
                val cx = (panelStart + panelEnd) / 2f
                val rx = ((panelEnd - panelStart) * 0.38f).coerceAtMost(18.dp.toPx())
                val ry = (h * 0.30f).coerceAtMost(12.dp.toPx())
                val diamond = Path().apply {
                    moveTo(cx, cy - ry)
                    lineTo(cx + rx, cy)
                    lineTo(cx, cy + ry)
                    lineTo(cx - rx, cy)
                    close()
                }
                drawPath(diamond, color = palette.bannerFill)
                drawPath(diamond, color = palette.borderPrimary, style = Stroke(width = 1.dp.toPx()))
                drawDiamond(Offset(cx, cy), (ry * 0.36f), palette.borderSecondary.copy(alpha = 0.85f))
            }
            drawCartoucheBracket(cartoucheLeft, h, inset, neckRadius, isLeft = true, color = palette.borderPrimary)
            drawCartoucheBracket(cartoucheRight, h, inset, neckRadius, isLeft = false, color = palette.borderPrimary)
        }

        MushafBannerVariant.INDOPAK_IMLAEI -> {
            // Classic emerald & gold octagonal rosettes and lattice panels
            listOf(true, false).forEach { isLeft ->
                val panelStart = if (isLeft) inset else cartoucheRight
                val panelEnd = if (isLeft) cartoucheLeft else w - inset
                val cx = (panelStart + panelEnd) / 2f
                val r = (h * 0.28f).coerceAtMost(10.dp.toPx())
                drawRubElHizbStar(
                    center = Offset(cx, cy),
                    radius = r,
                    primaryColor = palette.borderPrimary,
                    accentColor = palette.borderSecondary,
                    fillColor = palette.bannerFill
                )
            }
            drawCartoucheBracket(cartoucheLeft, h, inset, neckRadius, isLeft = true, color = palette.borderSecondary)
            drawCartoucheBracket(cartoucheRight, h, inset, neckRadius, isLeft = false, color = palette.borderSecondary)
        }
    }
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

/**
 * Helper to draw an ornate multi-scallop circular Ayah medallion if needed in thumbnails or accents.
 */
fun DrawScope.drawAyahRosetteOutline(
    center: Offset,
    radius: Float,
    color: Color
) {
    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = Stroke(width = 0.85.dp.toPx())
    )
    val petals = 8
    for (i in 0 until petals) {
        val angle = (2.0 * PI * i) / petals
        val px = center.x + (radius * 1.08f * cos(angle)).toFloat()
        val py = center.y + (radius * 1.08f * sin(angle)).toFloat()
        drawCircle(color = color, radius = 0.9.dp.toPx(), center = Offset(px, py))
    }
}
