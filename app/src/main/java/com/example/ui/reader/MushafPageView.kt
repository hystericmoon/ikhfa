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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.ikhfaFilterChipColors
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
 * Authentic 604-page Swipeable Madinah Mushaf Page View with:
 * - RTL HorizontalPager swiping across all 604 pages (swipe left-to-right to turn forward like a printed Mushaf)
 * - Optional True 15-Line Fixed Madinah Mushaf layout vs. Flow Memory-Palace Anchor layout
 * - Juz, Hizb, and authentic 15 Sajdah prostration badges
 * - Ornate Surah header banners, Script Style rendering, Reading Surfaces, and per-rule Tajweed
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
    onTapWord: (Ayah, Int) -> Unit,
    onRecitePage: (surah: Int, startAyah: Int, endAyah: Int) -> Unit,
    onPlayPageAudio: (surah: Int, startAyah: Int, endAyah: Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = (page.pageNumber - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )

    // Sync external page jumps (e.g. from Jump Dialog or Surah change) into pager
    LaunchedEffect(page.pageNumber) {
        val targetIdx = (page.pageNumber - 1).coerceIn(0, 603)
        if (pagerState.currentPage != targetIdx) {
            pagerState.scrollToPage(targetIdx)
        }
    }

    // Notify ViewModel when user swipes to a new page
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

    // Authentic RTL book direction: swiping right-to-left or left-to-right turns pages naturally like an Arabic Mushaf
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

            // Restore LTR for UI controls inside each page (Arabic text blocks set their own RTL)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val loaded = pageContent
                if (loaded == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = surfaceColors.ornamentAccent)
                    }
                } else {
                    SingleMushafPageScreen(
                        page = loaded,
                        surahMap = surahMap,
                        preferences = preferences,
                        surfaceColors = surfaceColors,
                        playingSurah = playingSurah,
                        playingAyah = playingAyah,
                        bottomPaddingDp = bottomPaddingDp,
                        onNavigatePage = { dest ->
                            val clamped = dest.coerceIn(1, 604)
                            onNavigatePage(clamped)
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(clamped - 1)
                            }
                        },
                        onToggleMushafDisplayStyle = onToggleMushafDisplayStyle,
                        onTapWord = onTapWord,
                        onRecitePage = onRecitePage,
                        onPlayPageAudio = onPlayPageAudio
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SingleMushafPageScreen(
    page: MushafPageContent,
    surahMap: Map<Int, SurahInfo>,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    playingSurah: Int?,
    playingAyah: Int?,
    bottomPaddingDp: Dp,
    onNavigatePage: (Int) -> Unit,
    onToggleMushafDisplayStyle: (MushafDisplayStyle) -> Unit,
    onTapWord: (Ayah, Int) -> Unit,
    onRecitePage: (surah: Int, startAyah: Int, endAyah: Int) -> Unit,
    onPlayPageAudio: (surah: Int, startAyah: Int, endAyah: Int) -> Unit
) {
    var showJumpDialog by rememberSaveable(page.pageNumber) { mutableStateOf(false) }
    var anchorMode by rememberSaveable { mutableStateOf(PageAnchorViewMode.READ) }
    var peekedWordIndices by remember(page.pageNumber) { mutableStateOf(emptySet<Int>()) }

    LaunchedEffect(page.pageNumber, anchorMode) {
        peekedWordIndices = emptySet()
    }

    val tColors = tajweedColors
    val fontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
    val enabledRules = remember(
        preferences.tajweedMaddEnabled,
        preferences.tajweedGhunnahEnabled,
        preferences.tajweedQalqalahEnabled,
        preferences.tajweedIkhfaEnabled,
        preferences.tajweedIdghamEnabled
    ) {
        enabledTajweedRules(preferences)
    }

    val isFixed15Line = preferences.mushafDisplayStyle == MushafDisplayStyle.FIXED_15_LINE
    val hasSajdah = remember(page) { QuranScriptFormatter.pageHasSajdah(page) }

    val ayatGroupedBySurah = remember(page.ayat) {
        val groups = mutableListOf<Pair<Int, MutableList<Ayah>>>()
        for (a in page.ayat) {
            val last = groups.lastOrNull()
            if (last != null && last.first == a.surah) {
                last.second.add(a)
            } else {
                groups.add(a.surah to mutableListOf(a))
            }
        }
        groups
    }

    val madinahLines = remember(page, surahMap, preferences.scriptStyle, isFixed15Line) {
        if (isFixed15Line) {
            QuranScriptFormatter.partitionIntoMadinahLines(
                page = page,
                surahMap = surahMap,
                scriptStyle = preferences.scriptStyle
            )
        } else {
            emptyList()
        }
    }

    val totalWordsOnPage = remember(page.ayat) {
        page.ayat.sumOf { it.displayWords.size }
    }
    val pageAnchors = remember(totalWordsOnPage) {
        PageAnchorAnalyzer.computeAnchors(totalWordsOnPage = totalWordsOnPage, anchorWidth = 3)
    }

    val primarySurahGroup = ayatGroupedBySurah.firstOrNull()
    val peekWordCd = lString(R.string.cd_peek_hidden_word)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("mushaf_page_view"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPaddingDp + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mushaf Page Header (Page / Juz / Hizb / Sajdah + 15-Line Mode toggle + Jump + Recite)
            item(key = "mushaf_header_${page.pageNumber}") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = surfaceColors.chromeBackground,
                    border = BorderStroke(1.dp, surfaceColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = surfaceColors.ornamentAccent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = lString(R.string.mushaf_page_meta, page.pageNumber, page.juz, page.hizb),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = surfaceColors.ornamentAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (hasSajdah) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.testTag("mushaf_sajdah_badge")
                                    ) {
                                        Text(
                                            text = lString(R.string.mushaf_sajdah_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            TextButton(
                                onClick = { showJumpDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mushaf_jump_page_btn")
                            ) {
                                Text(lString(R.string.mushaf_jump_page))
                            }
                        }

                        // 15-Line Madinah vs Flow toggle
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val chipColors = ikhfaFilterChipColors()
                            FilterChip(
                                selected = isFixed15Line,
                                onClick = { onToggleMushafDisplayStyle(MushafDisplayStyle.FIXED_15_LINE) },
                                label = { Text(lString(R.string.mushaf_style_15_line)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = chipColors,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mushaf_style_15line_chip")
                            )
                            FilterChip(
                                selected = !isFixed15Line,
                                onClick = { onToggleMushafDisplayStyle(MushafDisplayStyle.FLOW) },
                                label = { Text(lString(R.string.mushaf_style_flow)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.ViewStream, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = chipColors,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mushaf_style_flow_chip")
                            )
                        }

                        // Memory Palace Anchor Mode (available in Flow view)
                        if (!isFixed15Line) {
                            ExpressiveConnectedToggleGroup(
                                options = listOf(
                                    ExpressiveToggleOption(
                                        value = PageAnchorViewMode.READ,
                                        label = lString(R.string.mushaf_anchor_read),
                                        icon = Icons.Outlined.MenuBook,
                                        testTag = "mushaf_mode_read"
                                    ),
                                    ExpressiveToggleOption(
                                        value = PageAnchorViewMode.HIGHLIGHT,
                                        label = lString(R.string.mushaf_anchor_highlight),
                                        icon = Icons.Outlined.BookmarkAdded,
                                        testTag = "mushaf_mode_highlight"
                                    ),
                                    ExpressiveToggleOption(
                                        value = PageAnchorViewMode.RECALL,
                                        label = lString(R.string.mushaf_anchor_recall),
                                        icon = Icons.Outlined.Psychology,
                                        testTag = "mushaf_mode_recall"
                                    )
                                ),
                                selected = anchorMode,
                                onSelect = { anchorMode = it }
                            )

                            if (anchorMode != PageAnchorViewMode.READ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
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
                                    if (anchorMode == PageAnchorViewMode.RECALL && peekedWordIndices.isNotEmpty()) {
                                        TextButton(
                                            onClick = { peekedWordIndices = emptySet() },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text(lString(R.string.mushaf_anchor_reset_peeks))
                                        }
                                    }
                                }
                            }
                        }

                        if (primarySurahGroup != null) {
                            val sNum = primarySurahGroup.first
                            val startA = primarySurahGroup.second.first().ayah
                            val endA = primarySurahGroup.second.last().ayah
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onRecitePage(sNum, startA, endA) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("mushaf_recite_page_btn")
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = lString(R.string.mushaf_recite_page),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onPlayPageAudio(sNum, startA, endA) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = lString(R.string.reader_listen_btn),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Authentic Mushaf Framed Page Card (Double-bordered Madinah Manuscript Frame)
            item(key = "mushaf_body_${page.pageNumber}_${isFixed15Line}") {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = surfaceColors.pageBackground,
                    border = BorderStroke(1.5.dp, surfaceColors.ornamentAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = surfaceColors.pageBackground,
                        border = BorderStroke(0.75.dp, surfaceColors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isFixed15Line) 6.dp else 14.dp)
                        ) {
                            // Top page running header (Juz & Surah name, authentic Madinah Mushaf style)
                            val primarySurahInfo = primarySurahGroup?.first?.let { surahMap[it] }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lString(R.string.reader_juz_badge, page.juz),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = surfaceColors.secondaryInk
                                )
                                if (primarySurahInfo != null) {
                                    Text(
                                        text = primarySurahInfo.transliteration,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = surfaceColors.ornamentAccent
                                    )
                                }
                            }
                            HorizontalDivider(color = surfaceColors.hairlineBorder, thickness = 0.75.dp)

                            if (isFixed15Line) {
                                // True 15-Line Fixed Madinah Mushaf Layout
                                val lineFontSize = (preferences.arabicFontSizeSp * 0.82f).coerceIn(19f, 30f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mushaf_15line_container"),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    madinahLines.forEach { lineItem ->
                                        when (lineItem) {
                                            is QuranScriptFormatter.MushafLineItem.SurahBanner -> {
                                                MushafSurahBanner(
                                                    surahInfo = lineItem.surahInfo,
                                                    surahNumber = lineItem.surahNumber,
                                                    surfaceColors = surfaceColors
                                                )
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
                                                            .padding(vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            is QuranScriptFormatter.MushafLineItem.TextLine -> {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            space = (preferences.wordSpacingDp * 0.75f).dp,
                                                            alignment = Alignment.CenterHorizontally
                                                        ),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        lineItem.tokens.forEach { token ->
                                                            when (token) {
                                                                is QuranScriptFormatter.MushafLineToken.Word -> {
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
                                                                            .clip(MaterialTheme.shapes.extraSmall)
                                                                            .clickable { onTapWord(token.ayah, token.wordIndex) }
                                                                            .padding(horizontal = 1.dp)
                                                                    )
                                                                }
                                                                is QuranScriptFormatter.MushafLineToken.AyahMarker -> {
                                                                    val markerText = formatArabicAyahMarker(
                                                                        token.ayah.ayah,
                                                                        preferences.ayahNumberStyle
                                                                    ) + if (token.isSajdah) " ۩" else ""
                                                                    Text(
                                                                        text = markerText,
                                                                        fontFamily = fontFamily,
                                                                        fontSize = (lineFontSize * 0.82f).sp,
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
                                                HorizontalDivider(
                                                    color = surfaceColors.hairlineBorder.copy(alpha = 0.35f),
                                                    thickness = 0.5.dp
                                                )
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
                                        MushafSurahBanner(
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
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }

                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(preferences.wordSpacingDp.dp),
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
                                                            shape = MaterialTheme.shapes.small,
                                                            color = surfaceColors.chromeBackground,
                                                            border = BorderStroke(1.dp, surfaceColors.hairlineBorder),
                                                            modifier = Modifier
                                                                .clip(MaterialTheme.shapes.small)
                                                                .clickable(role = Role.Button) {
                                                                    peekedWordIndices = peekedWordIndices + globalPageIdx
                                                                }
                                                                .semantics { contentDescription = peekWordCd }
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .padding(horizontal = 12.dp, vertical = 4.dp),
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
                                                            shape = MaterialTheme.shapes.small,
                                                            color = anchorBg,
                                                            modifier = Modifier
                                                                .clip(MaterialTheme.shapes.small)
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

                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = surfaceColors.hairlineBorder)
                            Text(
                                text = "${page.pageNumber} / 604 · ${lString(R.string.mushaf_swipe_hint)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = surfaceColors.secondaryInk,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Previous / Next Mushaf Page navigation buttons (complements HorizontalPager swiping)
            item(key = "mushaf_nav_${page.pageNumber}") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigatePage((page.pageNumber - 1).coerceAtLeast(1)) },
                        enabled = page.pageNumber > 1,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("mushaf_prev_page_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lString(R.string.mushaf_prev_page),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onNavigatePage((page.pageNumber + 1).coerceAtMost(604)) },
                        enabled = page.pageNumber < 604,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("mushaf_next_page_btn")
                    ) {
                        Text(
                            text = lString(R.string.mushaf_next_page),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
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
private fun MushafSurahBanner(
    surahInfo: SurahInfo?,
    surahNumber: Int,
    surfaceColors: ReadingSurfaceColors
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = surfaceColors.bannerBackground,
        border = BorderStroke(1.dp, surfaceColors.ornamentAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (surahInfo != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = surahInfo.arabicName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 24.sp,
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
                    text = "${surahInfo.number}. ${surahInfo.transliteration} · ${lString(R.string.surah_ayah_count, surahInfo.ayahCount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = surfaceColors.ornamentAccent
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
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
