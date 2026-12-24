package com.example.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.align.TajweedRule
import com.example.data.Ayah
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.quranDrawText
import com.example.ui.localization.lString
import com.example.ui.theme.ReadingSurfaceColors
import com.example.ui.theme.TajweedColors
import kotlin.math.roundToInt

internal data class SelectedMushafAyah(
    val ayah: Ayah,
    val wordIndex: Int,
    val anchorRectInPage: Rect
)

internal sealed class MushafRenderCluster {
    data class WordWithOptionalMarker(
        val word: QuranScriptFormatter.MushafLineToken.Word,
        val marker: QuranScriptFormatter.MushafLineToken.AyahMarker? = null
    ) : MushafRenderCluster()

    data class StandaloneMarker(
        val marker: QuranScriptFormatter.MushafLineToken.AyahMarker
    ) : MushafRenderCluster()
}

internal fun groupMushafLineTokens(
    tokens: List<QuranScriptFormatter.MushafLineToken>
): List<MushafRenderCluster> {
    if (tokens.isEmpty()) return emptyList()
    val clusters = ArrayList<MushafRenderCluster>(tokens.size)
    var i = 0
    while (i < tokens.size) {
        when (val current = tokens[i]) {
            is QuranScriptFormatter.MushafLineToken.Word -> {
                val nextMarker = tokens.getOrNull(i + 1) as? QuranScriptFormatter.MushafLineToken.AyahMarker
                if (nextMarker != null) {
                    clusters += MushafRenderCluster.WordWithOptionalMarker(word = current, marker = nextMarker)
                    i += 2
                } else {
                    clusters += MushafRenderCluster.WordWithOptionalMarker(word = current, marker = null)
                    i += 1
                }
            }
            is QuranScriptFormatter.MushafLineToken.AyahMarker -> {
                clusters += MushafRenderCluster.StandaloneMarker(current)
                i += 1
            }
        }
    }
    return clusters
}

/**
 * Custom edge-to-edge RTL justified single-line layout for authentic 15-line Madinah Mushaf lines.
 * - Places clusters strictly on a single line from right edge to left edge.
 * - Evenly distributes inter-cluster spacing so right and left text edges are crisp and aligned.
 * - Centers short lines (ceremonial Pages 1–2, single-cluster lines, or short surah-ending lines).
 */
@Composable
internal fun JustifiedMushafLineLayout(
    centerLine: Boolean,
    naturalGapPx: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        if (measurables.isEmpty()) {
            return@Layout layout(constraints.maxWidth, 0) {}
        }
        val childConstraints = constraints.copy(minWidth = 0, maxWidth = Int.MAX_VALUE)
        val placeables = measurables.map { it.measure(childConstraints) }
        val maxWidth = constraints.maxWidth
        val lineHeight = placeables.maxOfOrNull { it.height } ?: 0
        val totalChildrenWidth = placeables.sumOf { it.width }
        val count = placeables.size

        val shouldCenter = centerLine ||
            count == 1 ||
            (count <= 2 && totalChildrenWidth < (maxWidth * 0.56f))

        layout(maxWidth, lineHeight) {
            if (shouldCenter) {
                val gap = if (count > 1) {
                    val maxAllowedGap = ((maxWidth - totalChildrenWidth) / (count - 1)).coerceAtLeast(1)
                    naturalGapPx.coerceAtMost(maxAllowedGap)
                } else 0
                val totalUsed = totalChildrenWidth + gap * (count - 1)
                var xRight = ((maxWidth + totalUsed) / 2f).roundToInt().coerceAtMost(maxWidth)
                for (placeable in placeables) {
                    val x = xRight - placeable.width
                    val y = (lineHeight - placeable.height) / 2
                    placeable.placeRelative(x = x, y = y)
                    xRight = x - gap
                }
            } else {
                val remaining = (maxWidth - totalChildrenWidth).coerceAtLeast(0)
                val stepGap = remaining.toFloat() / (count - 1).toFloat()
                var xRightF = maxWidth.toFloat()
                for (i in placeables.indices) {
                    val placeable = placeables[i]
                    val x = if (i == placeables.lastIndex) {
                        0
                    } else {
                        (xRightF - placeable.width).roundToInt().coerceAtLeast(0)
                    }
                    val y = (lineHeight - placeable.height) / 2
                    placeable.placeRelative(x = x, y = y)
                    xRightF -= (placeable.width + stepGap)
                }
            }
        }
    }
}

/**
 * Renders one justified 15-line Mushaf text line with:
 * - Dynamic per-line horizontal fit so dense lines never wrap raggedly
 * - Full-ayah translucent selection highlight spanning words & markers
 * - Non-reflowing Recall / Hide mode (hidden words stay at alpha 0f preserving exact measured width)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MushafJustifiedTextLine(
    lineItem: QuranScriptFormatter.MushafLineItem.TextLine,
    baseFontSizeSp: Float,
    availableWidthPx: Int,
    fontFamily: FontFamily,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    editionPalette: MushafEditionPalette,
    tajweedColors: TajweedColors,
    enabledRules: Set<TajweedRule>,
    isCeremonialOpeningPage: Boolean,
    playingSurah: Int?,
    playingAyah: Int?,
    selectedAyah: SelectedMushafAyah?,
    recallModeEnabled: Boolean,
    hiddenWordKeys: Set<Pair<Int, Int>>,
    revealedWordKeys: Set<Pair<Int, Int>>,
    pageRootCoords: LayoutCoordinates?,
    onSelectAyah: (Ayah, Int, Rect) -> Unit,
    onRevealRecallWord: (Pair<Int, Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val tokenClusters = remember(lineItem.tokens) { groupMushafLineTokens(lineItem.tokens) }
    val peekWordCd = lString(R.string.cd_peek_hidden_word)

    // Estimate horizontal width of this line so dense lines smoothly scale down slightly and NEVER wrap raggedly
    val lineConcatText = remember(lineItem.tokens, preferences.ayahNumberStyle, preferences.arabicFontOption, preferences.scriptStyle) {
        buildString {
            lineItem.tokens.forEachIndexed { idx, tok ->
                if (idx > 0) append(' ')
                when (tok) {
                    is QuranScriptFormatter.MushafLineToken.Word -> append(quranDrawText(tok.displayText, preferences.arabicFontOption, preferences.scriptStyle))
                    is QuranScriptFormatter.MushafLineToken.AyahMarker -> {
                        append(formatArabicAyahMarker(tok.ayah.ayah, preferences.ayahNumberStyle, preferences.arabicFontOption))
                        if (tok.isSajdah) append(" ۩")
                    }
                }
            }
        }
    }

    val effectiveFontSizeSp = remember(lineConcatText, baseFontSizeSp, availableWidthPx, fontFamily, tokenClusters.size) {
        if (availableWidthPx <= 0 || lineConcatText.isBlank()) {
            baseFontSizeSp
        } else {
            val probeStyle = TextStyle(
                fontFamily = fontFamily,
                fontSize = baseFontSizeSp.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                localeList = LocaleList("ar")
            )
            val measured = textMeasurer.measure(
                text = AnnotatedString(lineConcatText),
                style = probeStyle,
                maxLines = 1,
                softWrap = false
            ).size.width
            // Account for small per-word padding + minimum inter-cluster gap
            val minPaddingPx = with(density) { (tokenClusters.size * 5.dp.toPx()).roundToInt() }
            val requiredPx = measured + minPaddingPx
            if (requiredPx > availableWidthPx && requiredPx > 0) {
                val ratio = (availableWidthPx.toFloat() / requiredPx.toFloat()) * 0.96f
                (baseFontSizeSp * ratio).coerceIn(11.5f, baseFontSizeSp)
            } else {
                baseFontSizeSp
            }
        }
    }

    val lineHeightSp = (effectiveFontSizeSp * 1.56f).sp
    val naturalGapPx = with(density) { (preferences.wordSpacingDp * 0.65f).dp.roundToPx().coerceAtLeast(4) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        JustifiedMushafLineLayout(
            centerLine = isCeremonialOpeningPage,
            naturalGapPx = naturalGapPx,
            modifier = modifier
        ) {
            tokenClusters.forEach { cluster ->
                when (cluster) {
                    is MushafRenderCluster.WordWithOptionalMarker -> {
                        val token = cluster.word
                        val marker = cluster.marker
                        val ayah = token.ayah
                        val isPlayingThis = playingSurah == ayah.surah && playingAyah == ayah.ayah
                        val isSelectedAyah = selectedAyah != null &&
                            selectedAyah.ayah.surah == ayah.surah &&
                            selectedAyah.ayah.ayah == ayah.ayah
                        val wordKey = (ayah.surah * 1000 + ayah.ayah) to token.wordIndex
                        val isHiddenInRecall = recallModeEnabled &&
                            wordKey in hiddenWordKeys &&
                            wordKey !in revealedWordKeys

                        val styled = remember(
                            token.displayText,
                            preferences.tajweedColorsEnabled,
                            enabledRules,
                            tajweedColors,
                            preferences.arabicFontOption,
                            preferences.scriptStyle
                        ) {
                            buildTajweedAnnotatedString(
                                text = token.displayText,
                                enabled = preferences.tajweedColorsEnabled,
                                colors = tajweedColors,
                                enabledRules = enabledRules,
                                font = preferences.arabicFontOption,
                                scriptStyle = preferences.scriptStyle
                            )
                        }

                        var clusterCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        val clusterHighlightBg = if (isSelectedAyah) {
                            editionPalette.selectionTint
                        } else {
                            Color.Transparent
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .onGloballyPositioned { clusterCoords = it }
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(clusterHighlightBg)
                                    .combinedClickable(
                                        onClick = {
                                            if (isHiddenInRecall) {
                                                onRevealRecallWord(wordKey)
                                            } else {
                                                val rect = computeRelativeRect(pageRootCoords, clusterCoords)
                                                onSelectAyah(ayah, token.wordIndex, rect)
                                            }
                                        },
                                        onLongClick = {
                                            val rect = computeRelativeRect(pageRootCoords, clusterCoords)
                                            onSelectAyah(ayah, token.wordIndex, rect)
                                        }
                                    )
                                    .padding(horizontal = 1.5.dp, vertical = 0.5.dp)
                            ) {
                                // Non-reflowing Recall word box: real Arabic text stays measured at alpha 0f
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = styled,
                                        fontFamily = fontFamily,
                                        fontSize = effectiveFontSizeSp.sp,
                                        lineHeight = lineHeightSp,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = if (isPlayingThis) {
                                            editionPalette.borderPrimary
                                        } else {
                                            surfaceColors.primaryInk
                                        },
                                        modifier = Modifier.alpha(if (isHiddenInRecall) 0f else 1f)
                                    )
                                    if (isHiddenInRecall) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .padding(vertical = 3.dp, horizontal = 1.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(surfaceColors.chromeBackground.copy(alpha = 0.92f))
                                                .semantics { contentDescription = peekWordCd }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(1.5.dp)
                                                    .background(editionPalette.borderPrimary.copy(alpha = 0.55f))
                                            )
                                        }
                                    }
                                }

                                if (marker != null) {
                                    val markerText = formatArabicAyahMarker(
                                        marker.ayah.ayah,
                                        preferences.ayahNumberStyle,
                                        preferences.arabicFontOption
                                    ) + if (marker.isSajdah) " ۩" else ""
                                    Text(
                                        text = markerText,
                                        fontFamily = fontFamily,
                                        fontSize = (effectiveFontSizeSp * 0.78f).sp,
                                        lineHeight = lineHeightSp,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = editionPalette.medallionColor
                                    )
                                }
                            }
                        }
                    }

                    is MushafRenderCluster.StandaloneMarker -> {
                        val marker = cluster.marker
                        val ayah = marker.ayah
                        val isSelectedAyah = selectedAyah != null &&
                            selectedAyah.ayah.surah == ayah.surah &&
                            selectedAyah.ayah.ayah == ayah.ayah
                        val markerText = formatArabicAyahMarker(
                            ayah.ayah,
                            preferences.ayahNumberStyle,
                            preferences.arabicFontOption
                        ) + if (marker.isSajdah) " ۩" else ""
                        var markerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = markerText,
                                fontFamily = fontFamily,
                                fontSize = (effectiveFontSizeSp * 0.78f).sp,
                                lineHeight = lineHeightSp,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                ),
                                color = editionPalette.medallionColor,
                                modifier = Modifier
                                    .onGloballyPositioned { markerCoords = it }
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSelectedAyah) editionPalette.selectionTint else Color.Transparent)
                                    .clickable(role = Role.Button) {
                                        val rect = computeRelativeRect(pageRootCoords, markerCoords)
                                        onSelectAyah(ayah, (ayah.displayWords.lastIndex).coerceAtLeast(0), rect)
                                    }
                                    .padding(horizontal = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun computeRelativeRect(
    root: LayoutCoordinates?,
    child: LayoutCoordinates?
): Rect {
    if (root == null || child == null || !root.isAttached || !child.isAttached) {
        return Rect(0f, 0f, 0f, 0f)
    }
    return root.localBoundingBoxOf(child, clipBounds = false)
}

/**
 * Floating Ayah Action Popover Bar with a triangular pointer caret matching
 * the attached reference screenshot (06_ayah_press_floating_bar.jpg).
 * Anchored directly above (or below when near top) the selected ayah and clamped within page bounds.
 */
@Composable
internal fun MushafAyahActionPopover(
    selected: SelectedMushafAyah,
    pageWidthPx: Int,
    pageHeightPx: Int,
    isBookmarked: Boolean,
    hasNote: Boolean,
    onBookmark: () -> Unit,
    onNote: () -> Unit,
    onShare: () -> Unit,
    onTranslate: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val popoverBg = Color(0xFF28593E)
    val popoverBorder = Color(0xFF477E60)
    val iconTint = Color.White
    val activeAccent = Color(0xFFF3C86A)

    val barWidthDp = 256.dp
    val barHeightDp = 50.dp
    val caretHeightDp = 9.dp
    val barWidthPx = with(density) { barWidthDp.toPx() }
    val barHeightPx = with(density) { barHeightDp.toPx() }
    val caretHeightPx = with(density) { caretHeightDp.toPx() }
    val marginPx = with(density) { 10.dp.toPx() }

    val anchor = selected.anchorRectInPage
    val totalHeightPx = barHeightPx + caretHeightPx
    val placeAbove = anchor.top > totalHeightPx + marginPx
    val rawY = if (placeAbove) {
        anchor.top - totalHeightPx - with(density) { 4.dp.toPx() }
    } else {
        anchor.bottom + with(density) { 4.dp.toPx() }
    }
    val clampedY = rawY.coerceIn(
        marginPx,
        (pageHeightPx - totalHeightPx - marginPx).coerceAtLeast(marginPx)
    )

    val anchorCenterX = if (anchor.width > 0f) anchor.center.x else pageWidthPx / 2f
    val rawX = anchorCenterX - barWidthPx / 2f
    val clampedX = rawX.coerceIn(
        marginPx,
        (pageWidthPx - barWidthPx - marginPx).coerceAtLeast(marginPx)
    )
    val caretCenterOffsetPx = (anchorCenterX - clampedX).coerceIn(
        with(density) { 22.dp.toPx() },
        (barWidthPx - with(density) { 22.dp.toPx() }).coerceAtLeast(with(density) { 22.dp.toPx() })
    )

    Column(
        modifier = modifier
            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
            .width(barWidthDp)
            .testTag("mushaf_ayah_floating_bar")
    ) {
        if (!placeAbove) {
            PopoverCaret(
                pointingUp = true,
                centerXPx = caretCenterOffsetPx,
                color = popoverBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(caretHeightDp)
            )
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = popoverBg,
            border = BorderStroke(1.dp, popoverBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeightDp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(10.dp),
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.32f)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBookmark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_popover_bookmark")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = lString(R.string.mushaf_action_bookmark),
                        tint = if (isBookmarked) activeAccent else iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onNote,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_popover_note")
                ) {
                    Icon(
                        imageVector = if (hasNote) Icons.Filled.Label else Icons.Outlined.NewLabel,
                        contentDescription = lString(R.string.mushaf_action_note),
                        tint = if (hasNote) activeAccent else iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_popover_share")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = lString(R.string.mushaf_action_share),
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = onTranslate,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_popover_translate")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = lString(R.string.mushaf_action_translate),
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_popover_play")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = lString(R.string.mushaf_action_play),
                        tint = iconTint,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }

        if (placeAbove) {
            PopoverCaret(
                pointingUp = false,
                centerXPx = caretCenterOffsetPx,
                color = popoverBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(caretHeightDp)
            )
        }
    }
}

@Composable
private fun PopoverCaret(
    pointingUp: Boolean,
    centerXPx: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val halfW = 8.dp.toPx()
        val path = Path().apply {
            if (pointingUp) {
                moveTo(centerXPx, 0f)
                lineTo(centerXPx + halfW, size.height)
                lineTo(centerXPx - halfW, size.height)
            } else {
                moveTo(centerXPx - halfW, 0f)
                lineTo(centerXPx + halfW, 0f)
                lineTo(centerXPx, size.height)
            }
            close()
        }
        drawPath(path = path, color = color)
    }
}
