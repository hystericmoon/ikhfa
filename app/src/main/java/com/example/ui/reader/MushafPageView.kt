package com.example.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.align.PageAnchorAnalyzer
import com.example.align.PageAnchorZone
import com.example.data.Ayah
import com.example.data.MushafDisplayStyle
import com.example.data.MushafPageContent
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.ui.components.ExpressiveConnectedToggleGroup
import com.example.ui.components.ExpressiveToggleOption
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.enabledTajweedRules
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ReadingSurfaceColors
import com.example.ui.theme.resolveReadingSurfaceColors
import com.example.ui.theme.tajweedColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class PageAnchorViewMode {
    READ,
    HIGHLIGHT,
    RECALL
}

/**
 * Resolves the primary Surah and inclusive ayah range represented on a Mushaf page,
 * used by the context-aware bottom dock (Listen / Recite / Commute) and top bar.
 */
fun resolveMushafPagePrimaryRange(page: MushafPageContent): Triple<Int, Int, Int>? {
    if (page.ayat.isEmpty()) return null
    val firstSurah = page.ayat.first().surah
    val surahAyat = page.ayat.filter { it.surah == firstSurah }
    val startAyah = surahAyat.firstOrNull()?.ayah ?: return null
    val endAyah = surahAyat.lastOrNull()?.ayah ?: startAyah
    return Triple(firstSurah, startAyah, endAyah)
}

/**
 * Illuminated 604-page Swipeable Madinah Mushaf Page View:
 * - Authentic RTL HorizontalPager swiping across all 604 pages
 * - Slim 1-row editorial ribbon (Jump-to-Page + Sajdah indicator + 15-Line / Flow toggle)
 * - Custom Canvas-drawn Madinah double-hairline manuscript frame with corner diamond flourishes
 * - Illuminated calligraphic Surah cartouche and uninterrupted open lines (no noisy per-line dividers)
 * - Ceremonial centered spacing for opening pages (Page 1 Al-Fatihah & Page 2 Al-Baqarah)
 * - Minimal centered folio pager footer so >88% of viewport belongs to the Quran
 */
@Composable
fun MushafPageView(
    page: MushafPageContent,
    surahMap: Map<Int, SurahInfo>,
    preferences: ReaderPreferences,
    playingSurah: Int?,
    playingAyah: Int?,
    bottomPaddingDp: Dp,
    loadPage: suspend (Int) -> MushafPageContent,
    onNavigatePage: (Int) -> Unit,
    onToggleMushafDisplayStyle: (MushafDisplayStyle) -> Unit,
    onTapWord: (Ayah, Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = (page.pageNumber - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )

    LaunchedEffect(page.pageNumber) {
        val targetIdx = (page.pageNumber - 1).coerceIn(0, 603)
        if (pagerState.currentPage != targetIdx) {
            pagerState.scrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage + 1 }
            .distinctUntilChanged()
            .collect { settledPageNumber ->
                if (settledPageNumber != page.pageNumber) {
                    onNavigatePage(settledPageNumber)
                }
            }
    }

    val surfaceColors = resolveReadingSurfaceColors(preferences.readingSurface)

    // Authentic RTL book direction: swipe right for next page, left for previous
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceColors.canvasBackground)
                .testTag("mushaf_horizontal_pager")
        ) { pagerIdx ->
            val targetPageNum = pagerIdx + 1
            var pageContent by remember(targetPageNum) {
                mutableStateOf(if (targetPageNum == page.pageNumber) page else null)
            }
            LaunchedEffect(targetPageNum) {
                if (pageContent == null || pageContent?.pageNumber != targetPageNum) {
                    pageContent = runCatching { loadPage(targetPageNum) }.getOrNull()
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val loaded = pageContent
                if (loaded == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfaceColors.canvasBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = surfaceColors.ornamentAccent,
                            strokeWidth = 2.5.dp
                        )
                    }
                } else {
                    MushafSinglePage(
                        page = loaded,
                        surahMap = surahMap,
                        preferences = preferences,
                        surfaceColors = surfaceColors,
                        playingSurah = playingSurah,
                        playingAyah = playingAyah,
                        bottomPaddingDp = bottomPaddingDp,
                        onNavigatePage = { destPage ->
                            val safeDest = destPage.coerceIn(1, 604)
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(safeDest - 1)
                            }
                            onNavigatePage(safeDest)
                        },
                        onToggleMushafDisplayStyle = onToggleMushafDisplayStyle,
                        onTapWord = onTapWord
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MushafSinglePage(
    page: MushafPageContent,
    surahMap: Map<Int, SurahInfo>,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    playingSurah: Int?,
    playingAyah: Int?,
    bottomPaddingDp: Dp,
    onNavigatePage: (Int) -> Unit,
    onToggleMushafDisplayStyle: (MushafDisplayStyle) -> Unit,
    onTapWord: (Ayah, Int) -> Unit
) {
    val fontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
    val tColors = tajweedColors
    val enabledRules = remember(
        preferences.tajweedMaddEnabled,
        preferences.tajweedGhunnahEnabled,
        preferences.tajweedQalqalahEnabled,
        preferences.tajweedIkhfaEnabled,
        preferences.tajweedIdghamEnabled
    ) { enabledTajweedRules(preferences) }

    val isFixed15Line = preferences.mushafDisplayStyle == MushafDisplayStyle.FIXED_15_LINE
    val isCeremonialOpeningPage = page.pageNumber <= 2

    var showJumpDialog by rememberSaveable(page.pageNumber) { mutableStateOf(false) }
    var anchorMode by rememberSaveable(page.pageNumber) { mutableStateOf(PageAnchorViewMode.READ) }
    var peekedWordIndices by remember(page.pageNumber, anchorMode) { mutableStateOf(emptySet<Int>()) }

    val pageAnchors = remember(page.pageNumber, page.ayat) {
        val totalWords = page.ayat.sumOf { it.displayWords.size }
        PageAnchorAnalyzer.computeAnchors(totalWords)
    }

    val ayatGroupedBySurah = remember(page.ayat) {
        val groups = mutableListOf<Pair<Int, MutableList<Ayah>>>()
        for (ayah in page.ayat) {
            val last = groups.lastOrNull()
            if (last != null && last.first == ayah.surah) {
                last.second.add(ayah)
            } else {
                groups.add(ayah.surah to mutableListOf(ayah))
            }
        }
        groups
    }

    val primarySurahInfo = ayatGroupedBySurah.firstOrNull()?.first?.let { surahMap[it] }

    val madinahLines = remember(page.pageNumber, page.ayat, preferences.scriptStyle, surahMap) {
        QuranScriptFormatter.partitionIntoMadinahLines(
            page = page,
            surahMap = surahMap,
            scriptStyle = preferences.scriptStyle
        )
    }

    val hasSajdah = remember(page.ayat) {
        page.ayat.any { QuranScriptFormatter.isSajdahAyah(it.surah, it.ayah) }
    }

    val peekWordCd = lString(R.string.cd_peek_hidden_word)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColors.canvasBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("mushaf_page_list"),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = bottomPaddingDp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Slim 1-row Editorial Mushaf Ribbon (Jump + Sajdah + 15-Line / Flow switch)
            item(key = "mushaf_ribbon_${page.pageNumber}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { showJumpDialog = true },
                            shape = RoundedCornerShape(999.dp),
                            color = surfaceColors.chromeBackground,
                            border = BorderStroke(0.75.dp, surfaceColors.hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mushaf_jump_page_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = surfaceColors.ornamentAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${page.pageNumber} / 604",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = surfaceColors.primaryInk,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Outlined.UnfoldMore,
                                    contentDescription = lString(R.string.mushaf_jump_page),
                                    tint = surfaceColors.secondaryInk,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        if (hasSajdah) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("mushaf_sajdah_badge")
                            ) {
                                Text(
                                    text = "۩ ${lString(R.string.mushaf_sajdah_badge)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    MushafLayoutSegmentedPill(
                        isFixed15Line = isFixed15Line,
                        surfaceColors = surfaceColors,
                        onSelect = onToggleMushafDisplayStyle
                    )
                }
            }

            // Compact Memory Palace Anchor bar (Flow mode only — stays out of the way in 15-Line mode)
            if (!isFixed15Line) {
                item(key = "mushaf_anchor_bar_${page.pageNumber}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val anchorOptions = listOf(
                            ExpressiveToggleOption(
                                value = PageAnchorViewMode.READ,
                                label = lString(R.string.mushaf_anchor_read),
                                testTag = "mushaf_anchor_read"
                            ),
                            ExpressiveToggleOption(
                                value = PageAnchorViewMode.HIGHLIGHT,
                                label = lString(R.string.mushaf_anchor_highlight),
                                testTag = "mushaf_anchor_highlight"
                            ),
                            ExpressiveToggleOption(
                                value = PageAnchorViewMode.RECALL,
                                label = lString(R.string.mushaf_anchor_recall),
                                testTag = "mushaf_anchor_recall"
                            )
                        )
                        ExpressiveConnectedToggleGroup(
                            options = anchorOptions,
                            selected = anchorMode,
                            onSelect = { anchorMode = it }
                        )

                        Text(
                            text = when (anchorMode) {
                                PageAnchorViewMode.READ -> lString(R.string.mushaf_anchor_hint_read)
                                PageAnchorViewMode.HIGHLIGHT -> lString(R.string.mushaf_anchor_hint_highlight)
                                PageAnchorViewMode.RECALL -> lString(R.string.mushaf_anchor_hint_recall)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaceColors.secondaryInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .testTag("mushaf_anchor_helper_hint")
                        )

                        if (anchorMode != PageAnchorViewMode.READ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnchorLegendChip(
                                    label = lString(R.string.mushaf_anchor_top),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                AnchorLegendChip(
                                    label = lString(R.string.mushaf_anchor_mid),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                AnchorLegendChip(
                                    label = lString(R.string.mushaf_anchor_end),
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Illuminated Madinah Manuscript Page Canvas
            item(key = "mushaf_manuscript_${page.pageNumber}_${isFixed15Line}") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .drawBehind {
                            drawIlluminatedManuscriptFrame(surfaceColors = surfaceColors)
                        }
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(
                            if (isCeremonialOpeningPage && isFixed15Line) 12.dp
                            else if (isFixed15Line) 6.dp
                            else 12.dp
                        )
                    ) {
                        // Authentic Manuscript Running Header (Juz/Hizb on left · Arabic Surah title on right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${lString(R.string.reader_juz_badge, page.juz)} · Hizb ${page.hizb}",
                                style = MaterialTheme.typography.labelSmall,
                                color = surfaceColors.secondaryInk
                            )
                            if (primarySurahInfo != null) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = primarySurahInfo.arabicName,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 15.sp,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = surfaceColors.ornamentAccent
                                    )
                                }
                            }
                        }

                        // Delicate Diamond Manuscript Rule
                        ManuscriptOrnamentalRule(accentColor = surfaceColors.ornamentAccent)

                        if (isFixed15Line) {
                            val lineFontSize = if (isCeremonialOpeningPage) {
                                (preferences.arabicFontSizeSp * 0.92f).coerceIn(22f, 34f)
                            } else {
                                (preferences.arabicFontSizeSp * 0.82f).coerceIn(19f, 30f)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = if (isCeremonialOpeningPage) 8.dp else 2.dp)
                                    .testTag("mushaf_15line_container"),
                                verticalArrangement = Arrangement.spacedBy(if (isCeremonialOpeningPage) 10.dp else 5.dp)
                            ) {
                                madinahLines.forEach { lineItem ->
                                    when (lineItem) {
                                        is QuranScriptFormatter.MushafLineItem.SurahBanner -> {
                                            MushafSurahCartouche(
                                                surahInfo = lineItem.surahInfo,
                                                surahNumber = lineItem.surahNumber,
                                                surfaceColors = surfaceColors
                                            )
                                            if (isCeremonialOpeningPage) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                            }
                                        }

                                        is QuranScriptFormatter.MushafLineItem.BismillahLine -> {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = lineItem.text,
                                                    fontFamily = fontFamily,
                                                    fontSize = (lineFontSize * 0.94f).sp,
                                                    lineHeight = (lineFontSize * 1.75f).sp,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontWeight = FontWeight.Normal,
                                                        letterSpacing = 0.sp,
                                                        localeList = LocaleList("ar")
                                                    ),
                                                    color = surfaceColors.primaryInk,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp)
                                                )
                                            }
                                        }

                                        is QuranScriptFormatter.MushafLineItem.TextLine -> {
                                            val tokenClusters = remember(lineItem.tokens) {
                                                groupMushafLineTokens(lineItem.tokens)
                                            }
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(
                                                        space = (preferences.wordSpacingDp * 0.72f).dp,
                                                        alignment = Alignment.CenterHorizontally
                                                    ),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    tokenClusters.forEach { cluster ->
                                                        when (cluster) {
                                                            is MushafRenderCluster.WordWithOptionalMarker -> {
                                                                val token = cluster.word
                                                                val marker = cluster.marker
                                                                val isPlayingThis = playingSurah == token.ayah.surah &&
                                                                    playingAyah == token.ayah.ayah
                                                                val styled = remember(
                                                                    token.displayText,
                                                                    preferences.tajweedColorsEnabled,
                                                                    enabledRules,
                                                                    tColors
                                                                ) {
                                                                    buildTajweedAnnotatedString(
                                                                        text = token.displayText,
                                                                        enabled = preferences.tajweedColorsEnabled,
                                                                        colors = tColors,
                                                                        enabledRules = enabledRules
                                                                    )
                                                                }
                                                                if (marker != null) {
                                                                    val markerText = formatArabicAyahMarker(
                                                                        marker.ayah.ayah,
                                                                        preferences.ayahNumberStyle
                                                                    ) + if (marker.isSajdah) " ۩" else ""
                                                                    // Bind ayah marker to its preceding word so it never orphans onto a new line
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = styled,
                                                                            fontFamily = fontFamily,
                                                                            fontSize = lineFontSize.sp,
                                                                            lineHeight = (lineFontSize * 1.85f).sp,
                                                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                                                fontWeight = FontWeight.Normal,
                                                                                letterSpacing = 0.sp,
                                                                                localeList = LocaleList("ar")
                                                                            ),
                                                                            color = if (isPlayingThis) {
                                                                                surfaceColors.ornamentAccent
                                                                            } else {
                                                                                surfaceColors.primaryInk
                                                                            },
                                                                            modifier = Modifier
                                                                                .clip(RoundedCornerShape(6.dp))
                                                                                .clickable { onTapWord(token.ayah, token.wordIndex) }
                                                                                .padding(horizontal = 2.dp)
                                                                        )
                                                                        Text(
                                                                            text = markerText,
                                                                            fontFamily = fontFamily,
                                                                            fontSize = (lineFontSize * 0.80f).sp,
                                                                            lineHeight = (lineFontSize * 1.85f).sp,
                                                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                                                fontWeight = FontWeight.Normal,
                                                                                letterSpacing = 0.sp,
                                                                                localeList = LocaleList("ar")
                                                                            ),
                                                                            color = surfaceColors.ornamentAccent,
                                                                            modifier = Modifier.padding(horizontal = 1.dp)
                                                                        )
                                                                    }
                                                                } else {
                                                                    Text(
                                                                        text = styled,
                                                                        fontFamily = fontFamily,
                                                                        fontSize = lineFontSize.sp,
                                                                        lineHeight = (lineFontSize * 1.85f).sp,
                                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                                            fontWeight = FontWeight.Normal,
                                                                            letterSpacing = 0.sp,
                                                                            localeList = LocaleList("ar")
                                                                        ),
                                                                        color = if (isPlayingThis) {
                                                                            surfaceColors.ornamentAccent
                                                                        } else {
                                                                            surfaceColors.primaryInk
                                                                        },
                                                                        modifier = Modifier
                                                                            .clip(RoundedCornerShape(6.dp))
                                                                            .clickable { onTapWord(token.ayah, token.wordIndex) }
                                                                            .padding(horizontal = 2.dp)
                                                                    )
                                                                }
                                                            }

                                                            is MushafRenderCluster.StandaloneMarker -> {
                                                                val marker = cluster.marker
                                                                val markerText = formatArabicAyahMarker(
                                                                    marker.ayah.ayah,
                                                                    preferences.ayahNumberStyle
                                                                ) + if (marker.isSajdah) " ۩" else ""
                                                                Text(
                                                                    text = markerText,
                                                                    fontFamily = fontFamily,
                                                                    fontSize = (lineFontSize * 0.80f).sp,
                                                                    lineHeight = (lineFontSize * 1.85f).sp,
                                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                                        fontWeight = FontWeight.Normal,
                                                                        letterSpacing = 0.sp,
                                                                        localeList = LocaleList("ar")
                                                                    ),
                                                                    color = surfaceColors.ornamentAccent,
                                                                    modifier = Modifier.padding(horizontal = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Continuous Flow Mode with Memory Palace Anchors
                            var runningPageWordIdx = 0

                            ayatGroupedBySurah.forEach { (surahNum, surahAyat) ->
                                val surahInfo = surahMap[surahNum]
                                val startsAtAyah1 = surahAyat.firstOrNull()?.ayah == 1

                                if (startsAtAyah1 && surahInfo != null) {
                                    MushafSurahCartouche(
                                        surahInfo = surahInfo,
                                        surahNumber = surahNum,
                                        surfaceColors = surfaceColors
                                    )

                                    if (!surahInfo.bismillah.isNullOrBlank()) {
                                        val formattedBismillah = remember(surahInfo.bismillah, preferences.scriptStyle) {
                                            surahInfo.bismillah
                                                .split(" ")
                                                .joinToString(" ") { QuranScriptFormatter.formatWord(it, preferences.scriptStyle) }
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = formattedBismillah,
                                                fontFamily = fontFamily,
                                                fontSize = (preferences.arabicFontSizeSp * 0.88f).sp,
                                                lineHeight = (preferences.arabicFontSizeSp * 1.85f).sp,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Normal,
                                                    letterSpacing = 0.sp,
                                                    localeList = LocaleList("ar")
                                                ),
                                                color = surfaceColors.primaryInk,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(
                                            space = preferences.wordSpacingDp.dp,
                                            alignment = if (isCeremonialOpeningPage) Alignment.CenterHorizontally else Alignment.Start
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        surahAyat.forEach { ayah ->
                                            val isPlayingThis = playingSurah == ayah.surah && playingAyah == ayah.ayah
                                            val formattedWords = remember(ayah, preferences.scriptStyle) {
                                                QuranScriptFormatter.formatDisplayWords(ayah, preferences.scriptStyle)
                                            }
                                            formattedWords.forEachIndexed { wIdx, word ->
                                                val globalPageIdx = runningPageWordIdx++
                                                val zone = if (anchorMode != PageAnchorViewMode.READ) {
                                                    pageAnchors.zoneOf(globalPageIdx)
                                                } else {
                                                    null
                                                }
                                                val isHiddenInRecall = anchorMode == PageAnchorViewMode.RECALL &&
                                                    !PageAnchorAnalyzer.isWordVisibleInAnchorDrill(
                                                        wordIndexOnPage = globalPageIdx,
                                                        anchors = pageAnchors,
                                                        peekedIndices = peekedWordIndices
                                                    )

                                                if (isHiddenInRecall) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = surfaceColors.chromeBackground,
                                                        border = BorderStroke(1.dp, surfaceColors.hairlineBorder),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable(role = Role.Button) {
                                                                peekedWordIndices = peekedWordIndices + globalPageIdx
                                                            }
                                                            .semantics { contentDescription = peekWordCd }
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = "•••",
                                                                fontSize = (preferences.arabicFontSizeSp * 0.65f).sp,
                                                                color = surfaceColors.secondaryInk
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    val styled = remember(
                                                        word,
                                                        preferences.tajweedColorsEnabled,
                                                        enabledRules,
                                                        tColors
                                                    ) {
                                                        buildTajweedAnnotatedString(
                                                            text = word,
                                                            enabled = preferences.tajweedColorsEnabled,
                                                            colors = tColors,
                                                            enabledRules = enabledRules
                                                        )
                                                    }
                                                    val anchorBg = when (zone) {
                                                        PageAnchorZone.TOP -> MaterialTheme.colorScheme.primaryContainer
                                                        PageAnchorZone.MIDDLE -> MaterialTheme.colorScheme.secondaryContainer
                                                        PageAnchorZone.BOTTOM -> MaterialTheme.colorScheme.tertiaryContainer
                                                        null -> Color.Transparent
                                                    }
                                                    val anchorTextColor = when {
                                                        zone == PageAnchorZone.TOP -> MaterialTheme.colorScheme.onPrimaryContainer
                                                        zone == PageAnchorZone.MIDDLE -> MaterialTheme.colorScheme.onSecondaryContainer
                                                        zone == PageAnchorZone.BOTTOM -> MaterialTheme.colorScheme.onTertiaryContainer
                                                        isPlayingThis -> surfaceColors.ornamentAccent
                                                        else -> surfaceColors.primaryInk
                                                    }

                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = anchorBg,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onTapWord(ayah, wIdx) }
                                                    ) {
                                                        Text(
                                                            text = styled,
                                                            fontFamily = fontFamily,
                                                            fontSize = preferences.arabicFontSizeSp.sp,
                                                            lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                                fontWeight = FontWeight.Normal,
                                                                letterSpacing = 0.sp,
                                                                localeList = LocaleList("ar")
                                                            ),
                                                            color = anchorTextColor,
                                                            modifier = Modifier.padding(horizontal = if (zone != null) 6.dp else 2.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            val isSajdah = QuranScriptFormatter.isSajdahAyah(ayah.surah, ayah.ayah)
                                            val markerText = formatArabicAyahMarker(ayah.ayah, preferences.ayahNumberStyle) +
                                                if (isSajdah) " ۩" else ""
                                            Text(
                                                text = markerText,
                                                fontFamily = fontFamily,
                                                fontSize = (preferences.arabicFontSizeSp * 0.85f).sp,
                                                lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Normal,
                                                    letterSpacing = 0.sp,
                                                    localeList = LocaleList("ar")
                                                ),
                                                color = surfaceColors.ornamentAccent,
                                                modifier = Modifier.padding(horizontal = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Subtle bottom ornamental folio medallion inside the manuscript
                        Spacer(modifier = Modifier.height(4.dp))
                        ManuscriptOrnamentalRule(accentColor = surfaceColors.ornamentAccent)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onNavigatePage((page.pageNumber - 1).coerceAtLeast(1)) },
                                enabled = page.pageNumber > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mushaf_prev_page_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = lString(R.string.mushaf_prev_page),
                                    tint = if (page.pageNumber > 1) surfaceColors.ornamentAccent else surfaceColors.hairlineBorder
                                )
                            }

                            Surface(
                                onClick = { showJumpDialog = true },
                                shape = CircleShape,
                                color = surfaceColors.bannerBackground,
                                border = BorderStroke(0.75.dp, surfaceColors.ornamentAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = lString(R.string.mushaf_page_title, page.pageNumber),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = surfaceColors.primaryInk,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                )
                            }

                            IconButton(
                                onClick = { onNavigatePage((page.pageNumber + 1).coerceAtMost(604)) },
                                enabled = page.pageNumber < 604,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mushaf_next_page_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = lString(R.string.mushaf_next_page),
                                    tint = if (page.pageNumber < 604) surfaceColors.ornamentAccent else surfaceColors.hairlineBorder
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJumpDialog) {
        var pageInput by rememberSaveable { mutableStateOf(page.pageNumber.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text(lString(R.string.mushaf_jump_page_title)) },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
                    label = { Text("1–604") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = (pageInput.toIntOrNull() ?: page.pageNumber).coerceIn(1, 604)
                        showJumpDialog = false
                        onNavigatePage(target)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showJumpDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun MushafLayoutSegmentedPill(
    isFixed15Line: Boolean,
    surfaceColors: ReadingSurfaceColors,
    onSelect: (MushafDisplayStyle) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = surfaceColors.chromeBackground,
        border = BorderStroke(0.75.dp, surfaceColors.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MushafLayoutSegmentItem(
                icon = Icons.Outlined.GridOn,
                label = lString(R.string.mushaf_style_15line_short),
                selected = isFixed15Line,
                surfaceColors = surfaceColors,
                onClick = { onSelect(MushafDisplayStyle.FIXED_15_LINE) },
                testTag = "mushaf_style_15line"
            )
            MushafLayoutSegmentItem(
                icon = Icons.Outlined.ViewStream,
                label = lString(R.string.mushaf_style_flow_short),
                selected = !isFixed15Line,
                surfaceColors = surfaceColors,
                onClick = { onSelect(MushafDisplayStyle.FLOW) },
                testTag = "mushaf_style_flow"
            )
        }
    }
}

@Composable
private fun MushafLayoutSegmentItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    surfaceColors: ReadingSurfaceColors,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) surfaceColors.ornamentAccent.copy(alpha = 0.18f) else Color.Transparent,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) surfaceColors.ornamentAccent else surfaceColors.secondaryInk,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) surfaceColors.ornamentAccent else surfaceColors.secondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Custom Canvas-drawn illuminated Madinah manuscript frame with double hairline rules
 * and geometric diamond corner ornaments.
 */
private fun DrawScope.drawIlluminatedManuscriptFrame(surfaceColors: ReadingSurfaceColors) {
    val outerRadius = 22.dp.toPx()
    val innerInset = 5.5.dp.toPx()
    val innerRadius = 17.dp.toPx()

    // Base page canvas
    drawRoundRect(
        color = surfaceColors.pageBackground,
        cornerRadius = CornerRadius(outerRadius, outerRadius)
    )

    // Subtle warm/luminous manuscript center glow
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                surfaceColors.ornamentAccent.copy(alpha = 0.04f),
                Color.Transparent,
                surfaceColors.ornamentAccent.copy(alpha = 0.03f)
            )
        ),
        cornerRadius = CornerRadius(outerRadius, outerRadius)
    )

    // Outer frame rule
    drawRoundRect(
        color = surfaceColors.ornamentAccent.copy(alpha = 0.36f),
        topLeft = Offset(0.75.dp.toPx(), 0.75.dp.toPx()),
        size = Size(size.width - 1.5.dp.toPx(), size.height - 1.5.dp.toPx()),
        cornerRadius = CornerRadius(outerRadius, outerRadius),
        style = Stroke(width = 1.25.dp.toPx())
    )

    // Inner delicate hairline rule
    drawRoundRect(
        color = surfaceColors.ornamentAccent.copy(alpha = 0.18f),
        topLeft = Offset(innerInset, innerInset),
        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
        cornerRadius = CornerRadius(innerRadius, innerRadius),
        style = Stroke(width = 0.75.dp.toPx())
    )

    // Geometric corner diamond flourishes
    val d = 3.2.dp.toPx()
    val offset = innerInset + 8.dp.toPx()
    val ornamentColor = surfaceColors.ornamentAccent.copy(alpha = 0.32f)
    listOf(
        Offset(offset, offset),
        Offset(size.width - offset, offset),
        Offset(offset, size.height - offset),
        Offset(size.width - offset, size.height - offset)
    ).forEach { center ->
        val diamond = Path().apply {
            moveTo(center.x, center.y - d)
            lineTo(center.x + d, center.y)
            lineTo(center.x, center.y + d)
            lineTo(center.x - d, center.y)
            close()
        }
        drawPath(path = diamond, color = ornamentColor)
    }
}

@Composable
private fun ManuscriptOrnamentalRule(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .drawBehind {
                val cy = size.height / 2f
                val cx = size.width / 2f
                val gap = 10.dp.toPx()
                val lineColor = accentColor.copy(alpha = 0.24f)
                val diamondColor = accentColor.copy(alpha = 0.55f)
                val stroke = 0.8.dp.toPx()
                drawLine(
                    color = lineColor,
                    start = Offset(0f, cy),
                    end = Offset((cx - gap).coerceAtLeast(0f), cy),
                    strokeWidth = stroke
                )
                drawLine(
                    color = lineColor,
                    start = Offset((cx + gap).coerceAtMost(size.width), cy),
                    end = Offset(size.width, cy),
                    strokeWidth = stroke
                )
                val r = 3.2.dp.toPx()
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(path = diamond, color = diamondColor)
            }
    )
}

/**
 * Calligraphic Madinah Surah Cartouche with illuminated top/bottom double bands
 * and symmetrical side diamond finials.
 */
@Composable
private fun MushafSurahCartouche(
    surahInfo: SurahInfo?,
    surahNumber: Int,
    surfaceColors: ReadingSurfaceColors
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                val r = 14.dp.toPx()
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            surfaceColors.ornamentAccent.copy(alpha = 0.08f),
                            surfaceColors.bannerBackground,
                            surfaceColors.ornamentAccent.copy(alpha = 0.08f)
                        )
                    ),
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = surfaceColors.ornamentAccent.copy(alpha = 0.42f),
                    topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                    size = Size(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Inner top & bottom subtle accent bands
                val insetX = 16.dp.toPx()
                val bandColor = surfaceColors.ornamentAccent.copy(alpha = 0.22f)
                drawLine(
                    color = bandColor,
                    start = Offset(insetX, 4.dp.toPx()),
                    end = Offset(size.width - insetX, 4.dp.toPx()),
                    strokeWidth = 0.75.dp.toPx()
                )
                drawLine(
                    color = bandColor,
                    start = Offset(insetX, size.height - 4.dp.toPx()),
                    end = Offset(size.width - insetX, size.height - 4.dp.toPx()),
                    strokeWidth = 0.75.dp.toPx()
                )
                // Symmetrical side diamond finials
                val cy = size.height / 2f
                val finSize = 4.dp.toPx()
                val finColor = surfaceColors.ornamentAccent.copy(alpha = 0.50f)
                listOf(14.dp.toPx(), size.width - 14.dp.toPx()).forEach { x ->
                    val path = Path().apply {
                        moveTo(x, cy - finSize)
                        lineTo(x + finSize, cy)
                        lineTo(x, cy + finSize)
                        lineTo(x - finSize, cy)
                        close()
                    }
                    drawPath(path = path, color = finColor)
                }
            }
            .padding(vertical = 10.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (surahInfo != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = surahInfo.arabicName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 26.sp,
                        lineHeight = 36.sp,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        color = surfaceColors.primaryInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = "${surahInfo.transliteration} · ${lString(R.string.surah_ayah_count, surahInfo.ayahCount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = surfaceColors.ornamentAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "Surah $surahNumber",
                    style = MaterialTheme.typography.titleSmall,
                    color = surfaceColors.primaryInk
                )
            }
        }
    }
}

@Composable
private fun AnchorLegendChip(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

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

