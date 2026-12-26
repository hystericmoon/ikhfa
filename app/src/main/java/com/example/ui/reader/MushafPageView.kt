package com.example.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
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
import com.example.data.MadinahPageLineMap
import com.example.data.MushafDisplayStyle
import com.example.data.MushafPageContent
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.enabledTajweedRules
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.rememberDrawnWidthRoom
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.home.contrastOf
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.rememberReducedMotion
import com.example.ui.theme.ReadingSurfaceColors
import com.example.ui.theme.resolveReadingSurfaceColors
import com.example.ui.theme.tajweedColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** From this width two pages sit side by side. */
internal val MushafSpreadMinWidth = 600.dp

private enum class PageAnchorViewMode {
    READ,
    HIGHLIGHT,
    RECALL
}

/** A finished line-map lookup; [map] is null when the page has none and the fallback layout applies. */
private class LineMapLoad(val map: MadinahPageLineMap?)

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
 * Authentic 604-page Swipeable Printed Madinah Mushaf View:
 * - Single-page RTL HorizontalPager on phones (< 600.dp)
 * - Side-by-side Open-Book Two-Page RTL Spread on tablets/landscape (>= 600.dp):
 *   Odd page on the RIGHT, Even page on the LEFT, joined by a realistic center binding spine
 * - Line-exact 15-line justified layout fitted cleanly inside the viewport (zero vertical scroll needed)
 * - Non-reflowing Recall / Hide mode right inside 15-line mode
 * - Edition-specific rectangular printed borders, Surah header banners, and mirrored Odd/Even Huffaz cues
 * - Individual ayah selection with translucent full-ayah highlight and floating action popover bar
 */
@Composable
fun MushafPageView(
    page: MushafPageContent,
    surahMap: Map<Int, SurahInfo>,
    preferences: ReaderPreferences,
    playingSurah: Int?,
    playingAyah: Int?,
    topHeaderClearanceDp: Dp = 0.dp,
    bottomPaddingDp: Dp,
    isHeaderExpanded: Boolean = true,
    onToggleHeader: () -> Unit = {},
    /** The controls lie over the page when shown, so showing them never moves a word. */
    controlsCoverPage: Boolean = false,
    /** The reader swiped to another page or scrolled this one. */
    onPageDragged: () -> Unit = {},
    jumpSheetRequestId: Int = 0,
    loadPage: suspend (Int) -> MushafPageContent,
    peekPage: (Int) -> MushafPageContent? = { null },
    loadPageLineMap: suspend (Int) -> MadinahPageLineMap? = { null },
    peekPageLineMap: (Int) -> MadinahPageLineMap? = { null },
    bookmarkedAyahKeys: Set<Pair<Int, Int>> = emptySet(),
    notedAyahKeys: Set<Pair<Int, Int>> = emptySet(),
    onNavigatePage: (Int) -> Unit,
    onToggleMushafDisplayStyle: (MushafDisplayStyle) -> Unit,
    onTapWord: (Ayah, Int) -> Unit,
    onBookmarkAyah: (Ayah) -> Unit = {},
    onOpenAyahNote: (Ayah) -> Unit = {},
    onShareAyah: (Ayah) -> Unit = {},
    onOpenAyahTranslation: (Ayah, Int) -> Unit = { _, _ -> },
    onPlayFromAyah: (Ayah) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val surfaceColors = resolveReadingSurfaceColors(preferences.readingSurface)
    val editionPalette = remember(preferences.scriptStyle, surfaceColors) {
        resolveMushafEditionPalette(preferences.scriptStyle, surfaceColors)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceColors.canvasBackground)
    ) {
        val isTwoPageSpread = maxWidth >= MushafSpreadMinWidth

        if (isTwoPageSpread) {
            MushafTwoPageSpreadPager(
                page = page,
                surahMap = surahMap,
                preferences = preferences,
                surfaceColors = surfaceColors,
                editionPalette = editionPalette,
                playingSurah = playingSurah,
                playingAyah = playingAyah,
                topHeaderClearanceDp = topHeaderClearanceDp,
                bottomPaddingDp = bottomPaddingDp,
                isHeaderExpanded = isHeaderExpanded,
                onToggleHeader = onToggleHeader,
                controlsCoverPage = controlsCoverPage,
                onPageDragged = onPageDragged,
                jumpSheetRequestId = jumpSheetRequestId,
                loadPage = loadPage,
                peekPage = peekPage,
                loadPageLineMap = loadPageLineMap,
                peekPageLineMap = peekPageLineMap,
                bookmarkedAyahKeys = bookmarkedAyahKeys,
                notedAyahKeys = notedAyahKeys,
                onNavigatePage = onNavigatePage,
                onToggleMushafDisplayStyle = onToggleMushafDisplayStyle,
                onTapWord = onTapWord,
                onBookmarkAyah = onBookmarkAyah,
                onOpenAyahNote = onOpenAyahNote,
                onShareAyah = onShareAyah,
                onOpenAyahTranslation = onOpenAyahTranslation,
                onPlayFromAyah = onPlayFromAyah
            )
        } else {
            MushafSinglePagePager(
                page = page,
                surahMap = surahMap,
                preferences = preferences,
                surfaceColors = surfaceColors,
                editionPalette = editionPalette,
                playingSurah = playingSurah,
                playingAyah = playingAyah,
                topHeaderClearanceDp = topHeaderClearanceDp,
                bottomPaddingDp = bottomPaddingDp,
                isHeaderExpanded = isHeaderExpanded,
                onToggleHeader = onToggleHeader,
                controlsCoverPage = controlsCoverPage,
                onPageDragged = onPageDragged,
                jumpSheetRequestId = jumpSheetRequestId,
                loadPage = loadPage,
                peekPage = peekPage,
                loadPageLineMap = loadPageLineMap,
                peekPageLineMap = peekPageLineMap,
                bookmarkedAyahKeys = bookmarkedAyahKeys,
                notedAyahKeys = notedAyahKeys,
                onNavigatePage = onNavigatePage,
                onToggleMushafDisplayStyle = onToggleMushafDisplayStyle,
                onTapWord = onTapWord,
                onBookmarkAyah = onBookmarkAyah,
                onOpenAyahNote = onOpenAyahNote,
                onShareAyah = onShareAyah,
                onOpenAyahTranslation = onOpenAyahTranslation,
                onPlayFromAyah = onPlayFromAyah
            )
        }
    }
}

@Composable
private fun MushafSinglePagePager(
    page: MushafPageContent,
    surahMap: Map<Int, SurahInfo>,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    editionPalette: MushafEditionPalette,
    playingSurah: Int?,
    playingAyah: Int?,
    topHeaderClearanceDp: Dp,
    bottomPaddingDp: Dp,
    isHeaderExpanded: Boolean,
    onToggleHeader: () -> Unit,
    controlsCoverPage: Boolean,
    onPageDragged: () -> Unit,
    jumpSheetRequestId: Int,
    loadPage: suspend (Int) -> MushafPageContent,
    peekPage: (Int) -> MushafPageContent?,
    loadPageLineMap: suspend (Int) -> MadinahPageLineMap?,
    peekPageLineMap: (Int) -> MadinahPageLineMap?,
    bookmarkedAyahKeys: Set<Pair<Int, Int>>,
    notedAyahKeys: Set<Pair<Int, Int>>,
    onNavigatePage: (Int) -> Unit,
    onToggleMushafDisplayStyle: (MushafDisplayStyle) -> Unit,
    onTapWord: (Ayah, Int) -> Unit,
    onBookmarkAyah: (Ayah) -> Unit,
    onOpenAyahNote: (Ayah) -> Unit,
    onShareAyah: (Ayah) -> Unit,
    onOpenAyahTranslation: (Ayah, Int) -> Unit,
    onPlayFromAyah: (Ayah) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = (page.pageNumber - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )

    val currentPageNumber by rememberUpdatedState(page.pageNumber)
    val currentOnNavigatePage by rememberUpdatedState(onNavigatePage)
    // Page the pager itself asked for: its arrival must not scroll a pager that has since moved on.
    var requestedByPager by remember { mutableIntStateOf(0) }

    LaunchedEffect(page.pageNumber) {
        val fromPager = page.pageNumber == requestedByPager
        requestedByPager = 0
        val targetIdx = (page.pageNumber - 1).coerceIn(0, 603)
        if (!fromPager && pagerState.currentPage != targetIdx) {
            pagerState.scrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage + 1 }
            .distinctUntilChanged()
            .collect { settledPageNumber ->
                val expected = requestedByPager.takeIf { it != 0 } ?: currentPageNumber
                if (settledPageNumber != expected) {
                    requestedByPager = settledPageNumber
                    currentOnNavigatePage(settledPageNumber)
                }
            }
    }

    val isFixed15Line = preferences.mushafDisplayStyle == MushafDisplayStyle.FIXED_15_LINE
    var showJumpDialog by rememberSaveable { mutableStateOf(false) }
    var recall15LineEnabled by rememberSaveable { mutableStateOf(false) }
    var anchorMode by rememberSaveable { mutableStateOf(PageAnchorViewMode.READ) }

    LaunchedEffect(jumpSheetRequestId) {
        if (jumpSheetRequestId > 0) showJumpDialog = true
    }

    val activePageNum = (pagerState.currentPage + 1).coerceIn(1, 604)
    val hasSajdah = remember(page.ayat) {
        page.ayat.any { QuranScriptFormatter.isSajdahAyah(it.surah, it.ayah) }
    }
    val animatedTopClearance by animateDpAsState(
        targetValue = if (isHeaderExpanded && !controlsCoverPage) topHeaderClearanceDp else 4.dp,
        label = "mushafSingleTopClearance"
    )

    val controls = @Composable {
        MushafTopEditorialRibbon(
            pageBadgeLabel = lString(R.string.mushaf_page_title, activePageNum),
            hasSajdah = hasSajdah,
            isFixed15Line = isFixed15Line,
            recall15LineEnabled = recall15LineEnabled,
            anchorMode = anchorMode,
            surfaceColors = surfaceColors,
            editionPalette = editionPalette,
            onOpenJumpDialog = { showJumpDialog = true },
            onToggleRecall = { recall15LineEnabled = !recall15LineEnabled },
            onSelectAnchorMode = { anchorMode = it },
            onToggleMushafDisplayStyle = onToggleMushafDisplayStyle,
            modifier = Modifier.widthIn(max = 720.dp)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColors.canvasBackground)
            .statusBarsPadding()
            .padding(
                start = 4.dp,
                end = 4.dp,
                top = animatedTopClearance,
                bottom = bottomPaddingDp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnimatedVisibility(
            visible = isHeaderExpanded && !controlsCoverPage,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            controls()
        }

        if (isFixed15Line && recall15LineEnabled) {
            Text(
                text = lString(R.string.mushaf_recall_active_hint),
                style = RoomType.Small,
                color = surfaceColors.secondaryInk,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )
        } else if (!isFixed15Line && isHeaderExpanded && !controlsCoverPage) {
            Text(
                text = when (anchorMode) {
                    PageAnchorViewMode.READ -> lString(R.string.mushaf_anchor_hint_read)
                    PageAnchorViewMode.HIGHLIGHT -> lString(R.string.mushaf_anchor_hint_highlight)
                    PageAnchorViewMode.RECALL -> lString(R.string.mushaf_anchor_hint_recall)
                },
                style = RoomType.Small,
                color = surfaceColors.secondaryInk,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 12.dp)
                    .testTag("mushaf_anchor_helper_hint")
            )
        }

        // Authentic RTL book direction: swipe right for next page, left for previous
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .weight(1f)
                    .background(surfaceColors.canvasBackground)
                    .onDragInside(onPageDragged)
                    .testTag("mushaf_horizontal_pager")
            ) { pagerIdx ->
                val targetPageNum = pagerIdx + 1
                var pageContent by remember(targetPageNum) {
                    mutableStateOf(if (targetPageNum == page.pageNumber) page else peekPage(targetPageNum))
                }
                var lineMapLoad by remember(targetPageNum) {
                    mutableStateOf(peekPageLineMap(targetPageNum)?.let { LineMapLoad(it) })
                }

                LaunchedEffect(targetPageNum) {
                    if (pageContent == null || pageContent?.pageNumber != targetPageNum) {
                        pageContent = runCatching { loadPage(targetPageNum) }.getOrNull()
                    }
                }
                LaunchedEffect(targetPageNum, preferences.scriptStyle) {
                    lineMapLoad = LineMapLoad(runCatching { loadPageLineMap(targetPageNum) }.getOrNull())
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val loaded = pageContent
                    val lineMap = lineMapLoad
                    // Waiting for the map avoids laying the page out twice.
                    if (loaded == null || lineMap == null) {
                        MushafLoadingPlaceholder(surfaceColors = surfaceColors, accent = editionPalette.borderPrimary)
                    } else {
                        MushafPrintedPagePanel(
                            page = loaded,
                            pageLineMap = lineMap.map,
                            surahMap = surahMap,
                            preferences = preferences,
                            surfaceColors = surfaceColors,
                            editionPalette = editionPalette,
                            isOddPage = loaded.pageNumber % 2 == 1,
                            isTwoPageSpread = false,
                            isFixed15Line = isFixed15Line,
                            recall15LineEnabled = recall15LineEnabled,
                            anchorMode = anchorMode,
                            playingSurah = playingSurah,
                            playingAyah = playingAyah,
                            bookmarkedAyahKeys = bookmarkedAyahKeys,
                            notedAyahKeys = notedAyahKeys,
                            onToggleHeader = onToggleHeader,
                            onTapWord = onTapWord,
                            onBookmarkAyah = onBookmarkAyah,
                            onOpenAyahNote = onOpenAyahNote,
                            onShareAyah = onShareAyah,
                            onOpenAyahTranslation = onOpenAyahTranslation,
                            onPlayFromAyah = onPlayFromAyah
                        )
                    }
                }
            }
        }
    }

    if (controlsCoverPage) {
        MushafControlsOverPage(
            visible = isHeaderExpanded,
            topClearance = topHeaderClearanceDp,
            surfaceColors = surfaceColors,
            onDismiss = onToggleHeader,
            controls = controls
        )
    }

    if (showJumpDialog) {
        MushafJumpPageDialog(
            currentPage = activePageNum,
            onJump = { target ->
                showJumpDialog = false
                val safeDest = target.coerceIn(1, 604)
                coroutineScope.launch {
                    pagerState.animateScrollToPage(safeDest - 1)
                }
                onNavigatePage(safeDest)
            },
            onDismiss = { showJumpDialog = false }
        )
    }
}

@Composable
private fun MushafTwoPageSpreadPager(
    page: MushafPageContent,
    surahMap: Map<Int, SurahInfo>,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    editionPalette: MushafEditionPalette,
    playingSurah: Int?,
    playingAyah: Int?,
    topHeaderClearanceDp: Dp,
    bottomPaddingDp: Dp,
    isHeaderExpanded: Boolean,
    onToggleHeader: () -> Unit,
    controlsCoverPage: Boolean,
    onPageDragged: () -> Unit,
    jumpSheetRequestId: Int,
    loadPage: suspend (Int) -> MushafPageContent,
    peekPage: (Int) -> MushafPageContent?,
    loadPageLineMap: suspend (Int) -> MadinahPageLineMap?,
    peekPageLineMap: (Int) -> MadinahPageLineMap?,
    bookmarkedAyahKeys: Set<Pair<Int, Int>>,
    notedAyahKeys: Set<Pair<Int, Int>>,
    onNavigatePage: (Int) -> Unit,
    onToggleMushafDisplayStyle: (MushafDisplayStyle) -> Unit,
    onTapWord: (Ayah, Int) -> Unit,
    onBookmarkAyah: (Ayah) -> Unit,
    onOpenAyahNote: (Ayah) -> Unit,
    onShareAyah: (Ayah) -> Unit,
    onOpenAyahTranslation: (Ayah, Int) -> Unit,
    onPlayFromAyah: (Ayah) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val initialSpread = ((page.pageNumber - 1) / 2).coerceIn(0, 301)
    val pagerState = rememberPagerState(
        initialPage = initialSpread,
        pageCount = { 302 }
    )

    val currentPageNumber by rememberUpdatedState(page.pageNumber)
    val currentOnNavigatePage by rememberUpdatedState(onNavigatePage)
    // Page the pager itself asked for: its arrival must not scroll a pager that has since moved on.
    var requestedByPager by remember { mutableIntStateOf(0) }

    LaunchedEffect(page.pageNumber) {
        val fromPager = page.pageNumber == requestedByPager
        requestedByPager = 0
        val targetSpread = ((page.pageNumber - 1) / 2).coerceIn(0, 301)
        if (!fromPager && pagerState.currentPage != targetSpread) {
            pagerState.scrollToPage(targetSpread)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settledSpread ->
                val expected = requestedByPager.takeIf { it != 0 } ?: currentPageNumber
                if ((expected - 1) / 2 != settledSpread) {
                    val oddPage = settledSpread * 2 + 1
                    requestedByPager = oddPage
                    currentOnNavigatePage(oddPage)
                }
            }
    }

    var recall15LineEnabled by rememberSaveable { mutableStateOf(false) }
    var anchorMode by rememberSaveable { mutableStateOf(PageAnchorViewMode.READ) }
    var showJumpDialog by rememberSaveable { mutableStateOf(false) }
    val isFixed15Line = preferences.mushafDisplayStyle == MushafDisplayStyle.FIXED_15_LINE

    LaunchedEffect(jumpSheetRequestId) {
        if (jumpSheetRequestId > 0) showJumpDialog = true
    }

    val activeOddPage = pagerState.currentPage * 2 + 1
    val activeEvenPage = (activeOddPage + 1).coerceAtMost(604)
    val spreadHasSajdah = remember(page.ayat) {
        page.ayat.any { QuranScriptFormatter.isSajdahAyah(it.surah, it.ayah) }
    }
    val animatedTopClearance by animateDpAsState(
        targetValue = if (isHeaderExpanded && !controlsCoverPage) topHeaderClearanceDp else 4.dp,
        label = "mushafSpreadTopClearance"
    )

    val controls = @Composable {
        MushafTopEditorialRibbon(
            pageBadgeLabel = lString(R.string.mushaf_two_page_spread_label, activeOddPage, activeEvenPage),
            hasSajdah = spreadHasSajdah,
            isFixed15Line = isFixed15Line,
            recall15LineEnabled = recall15LineEnabled,
            anchorMode = anchorMode,
            surfaceColors = surfaceColors,
            editionPalette = editionPalette,
            onOpenJumpDialog = { showJumpDialog = true },
            onToggleRecall = { recall15LineEnabled = !recall15LineEnabled },
            onSelectAnchorMode = { anchorMode = it },
            onToggleMushafDisplayStyle = onToggleMushafDisplayStyle
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColors.canvasBackground)
            .statusBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = animatedTopClearance, bottom = bottomPaddingDp)
            .testTag("mushaf_two_page_spread"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnimatedVisibility(
            visible = isHeaderExpanded && !controlsCoverPage,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            controls()
        }

        // RTL pager for 302 two-page spreads (Spread 0 = Pages 1 & 2, ..., Spread 301 = Pages 603 & 604)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(surfaceColors.canvasBackground)
                    .onDragInside(onPageDragged)
                    .testTag("mushaf_horizontal_pager")
            ) { spreadIdx ->
                val oddPageNum = spreadIdx * 2 + 1
                val evenPageNum = (oddPageNum + 1).coerceAtMost(604)

                var oddPage by remember(oddPageNum) {
                    mutableStateOf(if (page.pageNumber == oddPageNum) page else peekPage(oddPageNum))
                }
                var evenPage by remember(evenPageNum) {
                    mutableStateOf(if (page.pageNumber == evenPageNum) page else peekPage(evenPageNum))
                }
                var oddLineMap by remember(oddPageNum) {
                    mutableStateOf(peekPageLineMap(oddPageNum)?.let { LineMapLoad(it) })
                }
                var evenLineMap by remember(evenPageNum) {
                    mutableStateOf(peekPageLineMap(evenPageNum)?.let { LineMapLoad(it) })
                }

                LaunchedEffect(oddPageNum) {
                    if (oddPage == null || oddPage?.pageNumber != oddPageNum) {
                        oddPage = runCatching { loadPage(oddPageNum) }.getOrNull()
                    }
                }
                LaunchedEffect(evenPageNum) {
                    if (evenPage == null || evenPage?.pageNumber != evenPageNum) {
                        evenPage = runCatching { loadPage(evenPageNum) }.getOrNull()
                    }
                }
                LaunchedEffect(oddPageNum, preferences.scriptStyle) {
                    oddLineMap = LineMapLoad(runCatching { loadPageLineMap(oddPageNum) }.getOrNull())
                }
                LaunchedEffect(evenPageNum, preferences.scriptStyle) {
                    evenLineMap = LineMapLoad(runCatching { loadPageLineMap(evenPageNum) }.getOrNull())
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    // Open-book two-page spread: Even page on LEFT, Odd page on RIGHT
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            val loadedEven = evenPage
                            val evenMap = evenLineMap
                            if (loadedEven == null || evenMap == null) {
                                MushafLoadingPlaceholder(surfaceColors, editionPalette.borderPrimary)
                            } else {
                                MushafPrintedPagePanel(
                                    page = loadedEven,
                                    pageLineMap = evenMap.map,
                                    surahMap = surahMap,
                                    preferences = preferences,
                                    surfaceColors = surfaceColors,
                                    editionPalette = editionPalette,
                                    isOddPage = false,
                                    isTwoPageSpread = true,
                                    isFixed15Line = isFixed15Line,
                                    recall15LineEnabled = recall15LineEnabled,
                                    anchorMode = anchorMode,
                                    playingSurah = playingSurah,
                                    playingAyah = playingAyah,
                                    bookmarkedAyahKeys = bookmarkedAyahKeys,
                                    notedAyahKeys = notedAyahKeys,
                                    onToggleHeader = onToggleHeader,
                                    onTapWord = onTapWord,
                                    onBookmarkAyah = onBookmarkAyah,
                                    onOpenAyahNote = onOpenAyahNote,
                                    onShareAyah = onShareAyah,
                                    onOpenAyahTranslation = onOpenAyahTranslation,
                                    onPlayFromAyah = onPlayFromAyah
                                )
                            }
                        }

                        // Central book binding gutter crease
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            editionPalette.spineShadow.copy(alpha = 0.25f),
                                            editionPalette.spineShadow.copy(alpha = 0.50f),
                                            editionPalette.spineShadow.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            val loadedOdd = oddPage
                            val oddMap = oddLineMap
                            if (loadedOdd == null || oddMap == null) {
                                MushafLoadingPlaceholder(surfaceColors, editionPalette.borderPrimary)
                            } else {
                                MushafPrintedPagePanel(
                                    page = loadedOdd,
                                    pageLineMap = oddMap.map,
                                    surahMap = surahMap,
                                    preferences = preferences,
                                    surfaceColors = surfaceColors,
                                    editionPalette = editionPalette,
                                    isOddPage = true,
                                    isTwoPageSpread = true,
                                    isFixed15Line = isFixed15Line,
                                    recall15LineEnabled = recall15LineEnabled,
                                    anchorMode = anchorMode,
                                    playingSurah = playingSurah,
                                    playingAyah = playingAyah,
                                    bookmarkedAyahKeys = bookmarkedAyahKeys,
                                    notedAyahKeys = notedAyahKeys,
                                    onToggleHeader = onToggleHeader,
                                    onTapWord = onTapWord,
                                    onBookmarkAyah = onBookmarkAyah,
                                    onOpenAyahNote = onOpenAyahNote,
                                    onShareAyah = onShareAyah,
                                    onOpenAyahTranslation = onOpenAyahTranslation,
                                    onPlayFromAyah = onPlayFromAyah
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (controlsCoverPage) {
        MushafControlsOverPage(
            visible = isHeaderExpanded,
            topClearance = topHeaderClearanceDp,
            surfaceColors = surfaceColors,
            onDismiss = onToggleHeader,
            controls = controls
        )
    }

    if (showJumpDialog) {
        MushafJumpPageDialog(
            currentPage = page.pageNumber,
            onJump = { target ->
                showJumpDialog = false
                val safeDest = target.coerceIn(1, 604)
                coroutineScope.launch {
                    pagerState.animateScrollToPage((safeDest - 1) / 2)
                }
                onNavigatePage(safeDest)
            },
            onDismiss = { showJumpDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun MushafPrintedPagePanel(
    page: MushafPageContent,
    pageLineMap: MadinahPageLineMap?,
    surahMap: Map<Int, SurahInfo>,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    editionPalette: MushafEditionPalette,
    isOddPage: Boolean,
    isTwoPageSpread: Boolean,
    isFixed15Line: Boolean,
    recall15LineEnabled: Boolean,
    anchorMode: PageAnchorViewMode,
    playingSurah: Int?,
    playingAyah: Int?,
    bookmarkedAyahKeys: Set<Pair<Int, Int>>,
    notedAyahKeys: Set<Pair<Int, Int>>,
    onToggleHeader: () -> Unit,
    onTapWord: (Ayah, Int) -> Unit,
    onBookmarkAyah: (Ayah) -> Unit,
    onOpenAyahNote: (Ayah) -> Unit,
    onShareAyah: (Ayah) -> Unit,
    onOpenAyahTranslation: (Ayah, Int) -> Unit,
    onPlayFromAyah: (Ayah) -> Unit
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

    val isCeremonialOpeningPage = page.pageNumber <= 2
    val hasSajdah = remember(page.ayat) {
        page.ayat.any { QuranScriptFormatter.isSajdahAyah(it.surah, it.ayah) }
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

    val madinahLines = remember(page.pageNumber, page.ayat, preferences.scriptStyle, surahMap, pageLineMap) {
        QuranScriptFormatter.buildLinesFromExactMap(
            page = page,
            surahMap = surahMap,
            scriptStyle = preferences.scriptStyle,
            lineMap = pageLineMap
        )
    }

    // Recall state for 15-line non-reflowing hide mode
    val pageAnchors = remember(page.pageNumber, page.ayat) {
        val totalWords = page.ayat.sumOf { it.displayWords.size }
        PageAnchorAnalyzer.computeAnchors(totalWords)
    }
    val hidden15LineWordKeys = remember(page.pageNumber, madinahLines, pageAnchors) {
        val hidden = HashSet<Pair<Int, Int>>()
        var runningIdx = 0
        madinahLines.forEach { line ->
            if (line is QuranScriptFormatter.MushafLineItem.TextLine) {
                line.tokens.forEach { token ->
                    if (token is QuranScriptFormatter.MushafLineToken.Word) {
                        val visible = PageAnchorAnalyzer.isWordVisibleInAnchorDrill(
                            wordIndexOnPage = runningIdx,
                            anchors = pageAnchors,
                            peekedIndices = emptySet()
                        )
                        if (!visible) {
                            hidden += (token.ayah.surah * 1000 + token.ayah.ayah) to token.wordIndex
                        }
                        runningIdx++
                    }
                }
            }
        }
        hidden
    }
    var revealed15LineWords by remember(page.pageNumber, recall15LineEnabled) {
        mutableStateOf(emptySet<Pair<Int, Int>>())
    }

    // Flow-mode anchor peek state
    var peekedFlowIndices by remember(page.pageNumber, anchorMode) { mutableStateOf(emptySet<Int>()) }

    // Individual Ayah selection + popover anchoring state
    var selectedAyah by remember(page.pageNumber) { mutableStateOf<SelectedMushafAyah?>(null) }
    var pageRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var pageWidthPx by remember { mutableIntStateOf(0) }
    var pageHeightPx by remember { mutableIntStateOf(0) }

    val handleSelectAyah: (Ayah, Int, androidx.compose.ui.geometry.Rect) -> Unit = { ayah, wordIdx, rect ->
        val current = selectedAyah
        if (current != null &&
            current.ayah.surah == ayah.surah &&
            current.ayah.ayah == ayah.ayah &&
            current.wordIndex == wordIdx
        ) {
            // Secondary tap on the same already-selected word opens single-word inspector directly
            selectedAyah = null
            onTapWord(ayah, wordIdx)
        } else {
            selectedAyah = SelectedMushafAyah(
                ayah = ayah,
                wordIndex = wordIdx,
                anchorRectInPage = rect
            )
        }
    }

    // Portrait stays slim (10dp) for larger Arabic; landscape spread keeps 16dp inner spine (clears center button)
    // and 22dp outer margin (clears edge words' 48dp touch targets for margin taps).
    val startPad = if (isTwoPageSpread) {
        if (isOddPage) 16.dp else 22.dp
    } else 10.dp
    val endPad = if (isTwoPageSpread) {
        if (isOddPage) 22.dp else 16.dp
    } else 10.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                pageRootCoords = coords
                pageWidthPx = coords.size.width
                pageHeightPx = coords.size.height
            }
            .drawBehind {
                drawPrintedPagePaperAndMargins(
                    pageNumber = page.pageNumber,
                    surfaceColors = surfaceColors,
                    palette = editionPalette,
                    isOddPage = isOddPage,
                    showSpineShadow = true,
                    showPaperEdges = true,
                    showMarginRosette = true,
                    hasSajdah = hasSajdah
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (selectedAyah != null) {
                    selectedAyah = null
                } else {
                    onToggleHeader()
                }
            }
            .padding(start = startPad, end = endPad, top = 6.dp, bottom = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Clean Running Top Header (Surah name + Juz' N matching 01_madani_page_borders)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val surahHeaderLabel = primarySurahInfo?.let { "Surah ${it.transliteration}" }.orEmpty()
                val juzHeaderLabel = lString(R.string.reader_juz_badge, page.juz)
                Text(
                    text = if (isOddPage) surahHeaderLabel else juzHeaderLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = surfaceColors.secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isOddPage) juzHeaderLabel else surahHeaderLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = surfaceColors.secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Sharp Rectangular Printed Manuscript Border Enclosing the Quran Text
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .drawBehind {
                        drawPrintedManuscriptTextBorder(
                            palette = editionPalette,
                            isCeremonialOpeningPage = isCeremonialOpeningPage
                        )
                    }
                    .padding(
                        horizontal = if (isCeremonialOpeningPage) 10.dp else 6.dp,
                        vertical = if (isCeremonialOpeningPage) 8.dp else 4.dp
                    )
            ) {
                if (isFixed15Line) {
                    // 15-line justified Madinah layout, fitted to the page. It scrolls only when the page is too short.
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("mushaf_15line_container")
                    ) {
                        val density = LocalDensity.current
                        val availableWidthPx = with(density) { maxWidth.roundToPx() }
                        val availableHeightDp = maxHeight.value
                        val fontScale = density.fontScale.coerceAtLeast(1f)

                        // Calculate effective slots + exact fixed overhead for banners, spacing gaps, and font scaling
                        val effectiveSlots = remember(madinahLines, isCeremonialOpeningPage) {
                            val sum = madinahLines.sumOf { line ->
                                when (line) {
                                    is QuranScriptFormatter.MushafLineItem.SurahBanner -> 1.85
                                    is QuranScriptFormatter.MushafLineItem.BismillahLine -> 1.15
                                    is QuranScriptFormatter.MushafLineItem.TextLine -> 1.0
                                }
                            }.toFloat()
                            if (isCeremonialOpeningPage) sum.coerceAtLeast(8.5f) else sum.coerceAtLeast(15f)
                        }
                        val bannerCount = remember(madinahLines) {
                            madinahLines.count { it is QuranScriptFormatter.MushafLineItem.SurahBanner }
                        }
                        val bismillahCount = remember(madinahLines) {
                            madinahLines.count { it is QuranScriptFormatter.MushafLineItem.BismillahLine }
                        }
                        val textLineCount = remember(madinahLines) {
                            madinahLines.count { it is QuranScriptFormatter.MushafLineItem.TextLine }
                        }
                        val isCompactBanner = !isCeremonialOpeningPage && effectiveSlots > 14f
                        val bannerHeightDp = if (isCompactBanner) 42f else 66f
                        val gapDp = if (isCeremonialOpeningPage) 6f else 1.5f
                        val totalGapsDp = (madinahLines.size - 1).coerceAtLeast(0) * gapDp
                        val safetyHeadroomDp = if (isCeremonialOpeningPage) 22f else 16f
                        val usableForTextDp = (
                            availableHeightDp -
                                (bannerCount * bannerHeightDp * fontScale) -
                                totalGapsDp -
                                safetyHeadroomDp
                            ).coerceAtLeast(80f)
                        val textLineSlots = (textLineCount + bismillahCount * 1.15f).coerceAtLeast(1f)
                        val perLineFactor = if (isCeremonialOpeningPage) 1.88f else 1.78f

                        // Responsive font size that honors user preference yet guarantees every line fits inside border
                        val userPreferredSp = if (isCeremonialOpeningPage) {
                            (preferences.arabicFontSizeSp * 0.96f).coerceIn(18f, 32f)
                        } else {
                            (preferences.arabicFontSizeSp * 0.86f).coerceIn(15f, 28f)
                        }
                        val heightFittedSp = usableForTextDp / (textLineSlots * perLineFactor * fontScale)
                        // Too short for the whole page at a readable size (landscape, very large text): the
                        // page scrolls. Squeezed in, its last lines got no height and went missing.
                        val scrolls = heightFittedSp < smallestMushafTextSp(density)
                        val baseLineFontSizeSp = when {
                            !scrolls -> minOf(userPreferredSp, heightFittedSp.coerceAtMost(32f))
                            isCeremonialOpeningPage -> userPreferredSp
                            // The width already limits the full lines, so the basmala must not outgrow them.
                            else -> minOf(userPreferredSp, with(density) { userPreferredSp.dp.toSp().value })
                        }

                        val scrollState = rememberScrollState()
                        Column(
                            modifier = if (scrolls) {
                                Modifier
                                    .fillMaxWidth()
                                    .scrollMark(scrollState, color = surfaceColors.secondaryInk, atEnd = isOddPage)
                                    .verticalScroll(scrollState)
                            } else {
                                Modifier.fillMaxSize()
                            },
                            verticalArrangement = when {
                                scrolls -> Arrangement.spacedBy(gapDp.dp)
                                isCeremonialOpeningPage -> Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                                else -> Arrangement.SpaceBetween
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            madinahLines.forEach { lineItem ->
                                when (lineItem) {
                                    is QuranScriptFormatter.MushafLineItem.SurahBanner -> {
                                        PrintedSurahHeaderBanner(
                                            surahInfo = lineItem.surahInfo,
                                            surahNumber = lineItem.surahNumber,
                                            palette = editionPalette,
                                            inkColor = surfaceColors.primaryInk,
                                            compact = !isCeremonialOpeningPage && effectiveSlots > 14f,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }

                                    is QuranScriptFormatter.MushafLineItem.BismillahLine -> {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = rememberQuranDrawText(lineItem.text, preferences.arabicFontOption),
                                                fontFamily = fontFamily,
                                                fontSize = (baseLineFontSizeSp * 0.94f).sp,
                                                lineHeight = (baseLineFontSizeSp * 1.48f).sp,
                                                maxLines = 1,
                                                softWrap = false,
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

                                    is QuranScriptFormatter.MushafLineItem.TextLine -> {
                                        MushafJustifiedTextLine(
                                            lineItem = lineItem,
                                            baseFontSizeSp = baseLineFontSizeSp,
                                            availableWidthPx = availableWidthPx,
                                            fontFamily = fontFamily,
                                            preferences = preferences,
                                            surfaceColors = surfaceColors,
                                            editionPalette = editionPalette,
                                            tajweedColors = tColors,
                                            enabledRules = enabledRules,
                                            isCeremonialOpeningPage = isCeremonialOpeningPage,
                                            playingSurah = playingSurah,
                                            playingAyah = playingAyah,
                                            selectedAyah = selectedAyah,
                                            recallModeEnabled = recall15LineEnabled,
                                            hiddenWordKeys = hidden15LineWordKeys,
                                            revealedWordKeys = revealed15LineWords,
                                            pageRootCoords = pageRootCoords,
                                            onSelectAyah = handleSelectAyah,
                                            onRevealRecallWord = { key ->
                                                revealed15LineWords = revealed15LineWords + key
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Continuous Flow Mode with Memory Palace Anchor Drills + Full-Ayah Selection
                    val peekWordCd = lString(R.string.cd_peek_hidden_word)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("mushaf_page_list"),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "flow_body_${page.pageNumber}") {
                            var runningPageWordIdx = 0
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ayatGroupedBySurah.forEach { (surahNum, surahAyat) ->
                                    val surahInfo = surahMap[surahNum]
                                    val startsAtAyah1 = surahAyat.firstOrNull()?.ayah == 1
                                    if (startsAtAyah1 && surahInfo != null) {
                                        PrintedSurahHeaderBanner(
                                            surahInfo = surahInfo,
                                            surahNumber = surahNum,
                                            palette = editionPalette,
                                            inkColor = surfaceColors.primaryInk,
                                            compact = false
                                        )
                                        if (!surahInfo.bismillah.isNullOrBlank()) {
                                            val formattedBismillah = remember(surahInfo.bismillah, preferences.scriptStyle) {
                                                surahInfo.bismillah
                                                    .split(" ")
                                                    .joinToString(" ") { QuranScriptFormatter.formatWord(it, preferences.scriptStyle) }
                                            }
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = rememberQuranDrawText(formattedBismillah, preferences.arabicFontOption),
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
                                                        .padding(vertical = 2.dp)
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
                                                val isSelectedThis = selectedAyah != null &&
                                                    selectedAyah?.ayah?.surah == ayah.surah &&
                                                    selectedAyah?.ayah?.ayah == ayah.ayah
                                                val formattedWords = remember(ayah, preferences.scriptStyle, pageLineMap) {
                                                    QuranScriptFormatter.formatDisplayWords(ayah, preferences.scriptStyle, pageLineMap)
                                                }

                                                formattedWords.forEachIndexed { wIdx, word ->
                                                    val globalPageIdx = runningPageWordIdx++
                                                    val zone = if (anchorMode != PageAnchorViewMode.READ) {
                                                        pageAnchors.zoneOf(globalPageIdx)
                                                    } else null
                                                    val isHiddenInRecall = anchorMode == PageAnchorViewMode.RECALL &&
                                                        !PageAnchorAnalyzer.isWordVisibleInAnchorDrill(
                                                            wordIndexOnPage = globalPageIdx,
                                                            anchors = pageAnchors,
                                                            peekedIndices = peekedFlowIndices
                                                        )

                                                    if (isHiddenInRecall) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = surfaceColors.chromeBackground,
                                                            border = BorderStroke(1.dp, surfaceColors.hairlineBorder),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable(role = Role.Button) {
                                                                    peekedFlowIndices = peekedFlowIndices + globalPageIdx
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
                                                            tColors,
                                                            preferences.arabicFontOption,
                                                            preferences.scriptStyle
                                                        ) {
                                                            buildTajweedAnnotatedString(
                                                                text = word,
                                                                enabled = preferences.tajweedColorsEnabled,
                                                                colors = tColors,
                                                                enabledRules = enabledRules,
                                                                font = preferences.arabicFontOption
                                                            )
                                                        }
                                                        val wordBg = when {
                                                            isSelectedThis -> editionPalette.selectionTint
                                                            zone == PageAnchorZone.TOP -> MaterialTheme.colorScheme.primaryContainer
                                                            zone == PageAnchorZone.MIDDLE -> MaterialTheme.colorScheme.secondaryContainer
                                                            zone == PageAnchorZone.BOTTOM -> MaterialTheme.colorScheme.tertiaryContainer
                                                            else -> Color.Transparent
                                                        }
                                                        val wordInk = when {
                                                            zone == PageAnchorZone.TOP -> MaterialTheme.colorScheme.onPrimaryContainer
                                                            zone == PageAnchorZone.MIDDLE -> MaterialTheme.colorScheme.onSecondaryContainer
                                                            zone == PageAnchorZone.BOTTOM -> MaterialTheme.colorScheme.onTertiaryContainer
                                                            isPlayingThis -> editionPalette.borderPrimary
                                                            else -> surfaceColors.primaryInk
                                                        }
                                                        val room = rememberDrawnWidthRoom()
                                                        var wordCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = wordBg,
                                                            modifier = Modifier
                                                                .onGloballyPositioned { wordCoords = it }
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .combinedClickable(
                                                                    onClick = {
                                                                        handleSelectAyah(
                                                                            ayah,
                                                                            wIdx,
                                                                            computeRelativeRect(pageRootCoords, wordCoords)
                                                                        )
                                                                    },
                                                                    onLongClick = {
                                                                        handleSelectAyah(
                                                                            ayah,
                                                                            wIdx,
                                                                            computeRelativeRect(pageRootCoords, wordCoords)
                                                                        )
                                                                    }
                                                                )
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
                                                                color = wordInk,
                                                                onTextLayout = room.onTextLayout,
                                                                modifier = Modifier
                                                                    .padding(horizontal = if (zone != null) 6.dp else 2.dp)
                                                                    .then(room.modifier)
                                                            )
                                                        }
                                                    }
                                                }

                                                val isSajdah = QuranScriptFormatter.isSajdahAyah(ayah.surah, ayah.ayah)
                                                val markerText = formatArabicAyahMarker(ayah.ayah, preferences.ayahNumberStyle, preferences.arabicFontOption) +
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
                                                    color = editionPalette.medallionColor,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (isSelectedThis) editionPalette.selectionTint else Color.Transparent)
                                                        .padding(horizontal = 2.dp)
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

        }

        // Floating Action Popover Bar anchored to the selected Ayah (matching 06_ayah_press_floating_bar)
        val activeSelection = selectedAyah
        if (activeSelection != null && pageWidthPx > 0 && pageHeightPx > 0) {
            val selAyah = activeSelection.ayah
            val isBookmarked = (selAyah.surah to selAyah.ayah) in bookmarkedAyahKeys
            val hasNote = (selAyah.surah to selAyah.ayah) in notedAyahKeys

            MushafAyahActionPopover(
                selected = activeSelection,
                pageWidthPx = pageWidthPx,
                pageHeightPx = pageHeightPx,
                isBookmarked = isBookmarked,
                hasNote = hasNote,
                onBookmark = {
                    selectedAyah = null
                    onBookmarkAyah(selAyah)
                },
                onNote = {
                    selectedAyah = null
                    onOpenAyahNote(selAyah)
                },
                onShare = {
                    selectedAyah = null
                    onShareAyah(selAyah)
                },
                onTranslate = {
                    val wIdx = activeSelection.wordIndex
                    selectedAyah = null
                    onOpenAyahTranslation(selAyah, wIdx)
                },
                onPlay = {
                    selectedAyah = null
                    onPlayFromAyah(selAyah)
                }
            )
        }
    }
}

/** The control row on a plain strip under the header: the words behind it stay where they are. */
@Composable
private fun MushafControlsOverPage(
    visible: Boolean,
    topClearance: Dp,
    surfaceColors: ReadingSurfaceColors,
    onDismiss: () -> Unit,
    controls: @Composable () -> Unit
) {
    val reduced = rememberReducedMotion()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    AnimatedVisibility(
        visible = visible,
        enter = if (reduced) fadeIn(snap()) else fadeIn(tween(180)),
        exit = if (reduced) fadeOut(snap()) else fadeOut(tween(140))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // A tap between the buttons must not pick a word nobody can see.
                .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
                .background(surfaceColors.canvasBackground)
                .statusBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = topClearance, bottom = 8.dp)
                .testTag("mushaf_controls_over_page")
        ) {
            controls()
        }
    }
}

/** Shows how far a page is scrolled, on the frame line at its outer edge, so a cut page never looks finished. */
private fun Modifier.scrollMark(state: ScrollState, color: Color, atEnd: Boolean): Modifier = drawBehind {
    if (state.maxValue <= 0 || state.maxValue == Int.MAX_VALUE) return@drawBehind
    val height = size.height * size.height / (size.height + state.maxValue)
    val top = (size.height - height) * state.value / state.maxValue
    val width = 4.dp.toPx()
    // The frame line runs 9dp outside the text.
    val x = if (atEnd) size.width + 9.dp.toPx() - width / 2 else -9.dp.toPx() - width / 2
    drawRoundRect(color, Offset(x, top), Size(width, height), CornerRadius(width / 2))
}

/** Calls [onDrag] when a finger moves something inside, not when the app scrolls by itself. */
private fun Modifier.onDragInside(onDrag: () -> Unit): Modifier = composed {
    val currentOnDrag by rememberUpdatedState(onDrag)
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available != Offset.Zero) currentOnDrag()
                return Offset.Zero
            }
        }
    }
    nestedScroll(connection)
}

@Composable
private fun MushafTopEditorialRibbon(
    pageBadgeLabel: String,
    hasSajdah: Boolean,
    isFixed15Line: Boolean,
    recall15LineEnabled: Boolean,
    anchorMode: PageAnchorViewMode,
    surfaceColors: ReadingSurfaceColors,
    editionPalette: MushafEditionPalette,
    onOpenJumpDialog: () -> Unit,
    onToggleRecall: () -> Unit,
    onSelectAnchorMode: (PageAnchorViewMode) -> Unit,
    onToggleMushafDisplayStyle: (MushafDisplayStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeFill = surfaceColors.ornamentAccent
    val activeInk = remember(activeFill) {
        if (contrastOf(Color.White, activeFill) >= contrastOf(Color.Black, activeFill)) {
            Color.White
        } else {
            Color.Black
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tap "Page 562" to jump to any page (1 to 604)
                MushafQuietControlButton(
                    label = pageBadgeLabel,
                    selected = false,
                    surfaceColors = surfaceColors,
                    activeFill = activeFill,
                    activeInk = activeInk,
                    contentDescription = lString(R.string.mushaf_jump_page),
                    onClick = onOpenJumpDialog,
                    modifier = Modifier.testTag("mushaf_jump_page_btn")
                )

                if (hasSajdah) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(surfaceColors.chromeBackground)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("mushaf_sajdah_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "۩ ${lString(R.string.mushaf_sajdah_badge)}",
                            style = RoomType.Action,
                            color = surfaceColors.primaryInk,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (isFixed15Line) {
                    MushafQuietToggleButton(
                        label = lString(R.string.mushaf_recall_toggle),
                        icon = RoomIcons.Eye,
                        selected = recall15LineEnabled,
                        surfaceColors = surfaceColors,
                        activeFill = activeFill,
                        activeInk = activeInk,
                        onClick = onToggleRecall,
                        modifier = Modifier.testTag("mushaf_recall_toggle_btn")
                    )
                }
            }

            Row(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MushafQuietTabButton(
                    label = lString(R.string.mushaf_style_15line_short),
                    selected = isFixed15Line,
                    surfaceColors = surfaceColors,
                    activeFill = activeFill,
                    activeInk = activeInk,
                    onClick = { onToggleMushafDisplayStyle(MushafDisplayStyle.FIXED_15_LINE) },
                    modifier = Modifier.testTag("mushaf_style_15line")
                )
                MushafQuietTabButton(
                    label = lString(R.string.mushaf_style_flow_short),
                    selected = !isFixed15Line,
                    surfaceColors = surfaceColors,
                    activeFill = activeFill,
                    activeInk = activeInk,
                    onClick = { onToggleMushafDisplayStyle(MushafDisplayStyle.FLOW) },
                    modifier = Modifier.testTag("mushaf_style_flow")
                )
            }
        }

        if (!isFixed15Line) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MushafQuietTabButton(
                    label = lString(R.string.mushaf_anchor_read),
                    selected = anchorMode == PageAnchorViewMode.READ,
                    surfaceColors = surfaceColors,
                    activeFill = activeFill,
                    activeInk = activeInk,
                    onClick = { onSelectAnchorMode(PageAnchorViewMode.READ) },
                    modifier = Modifier.testTag("mushaf_anchor_read")
                )
                MushafQuietTabButton(
                    label = lString(R.string.mushaf_anchor_highlight),
                    selected = anchorMode == PageAnchorViewMode.HIGHLIGHT,
                    surfaceColors = surfaceColors,
                    activeFill = activeFill,
                    activeInk = activeInk,
                    onClick = { onSelectAnchorMode(PageAnchorViewMode.HIGHLIGHT) },
                    modifier = Modifier.testTag("mushaf_anchor_highlight")
                )
                MushafQuietTabButton(
                    label = lString(R.string.mushaf_anchor_recall),
                    selected = anchorMode == PageAnchorViewMode.RECALL,
                    surfaceColors = surfaceColors,
                    activeFill = activeFill,
                    activeInk = activeInk,
                    onClick = { onSelectAnchorMode(PageAnchorViewMode.RECALL) },
                    modifier = Modifier.testTag("mushaf_anchor_recall")
                )
            }
        }
    }
}

@Composable
private fun MushafQuietControlButton(
    label: String,
    selected: Boolean,
    surfaceColors: ReadingSurfaceColors,
    activeFill: Color,
    activeInk: Color,
    contentDescription: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = "$label, $contentDescription" }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) activeFill else surfaceColors.chromeBackground,
            border = BorderStroke(1.dp, if (selected) activeFill else surfaceColors.hairlineBorder)
        ) {
            Text(
                text = label,
                style = RoomType.Action,
                color = if (selected) activeInk else surfaceColors.primaryInk,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun MushafQuietToggleButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    surfaceColors: ReadingSurfaceColors,
    activeFill: Color,
    activeInk: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .toggleable(value = selected, role = Role.Switch, onValueChange = { onClick() }),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) activeFill else surfaceColors.chromeBackground,
            border = BorderStroke(1.dp, if (selected) activeFill else surfaceColors.hairlineBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) activeInk else surfaceColors.primaryInk,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = RoomType.Action,
                    color = if (selected) activeInk else surfaceColors.primaryInk,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MushafQuietTabButton(
    label: String,
    selected: Boolean,
    surfaceColors: ReadingSurfaceColors,
    activeFill: Color,
    activeInk: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) activeFill else surfaceColors.chromeBackground,
            border = BorderStroke(1.dp, if (selected) activeFill else surfaceColors.hairlineBorder)
        ) {
            Box(
                modifier = Modifier
                    .drawWithContent {
                        drawContent()
                        if (selected) {
                            val side = 4.dp.toPx()
                            val center = Offset(size.width / 2f, size.height - 4.5.dp.toPx())
                            rotate(degrees = 33f, pivot = center) {
                                drawRoundRect(
                                    color = activeInk,
                                    topLeft = Offset(center.x - side / 2f, center.y - side / 2f),
                                    size = Size(side, side),
                                    cornerRadius = CornerRadius(side * 0.18f)
                                )
                            }
                        }
                    }
                    .padding(start = 12.dp, end = 12.dp, top = 7.dp, bottom = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = if (selected) RoomType.Action.copy(fontWeight = FontWeight.Bold) else RoomType.Action,
                    color = if (selected) activeInk else surfaceColors.primaryInk,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MushafLoadingPlaceholder(
    surfaceColors: ReadingSurfaceColors,
    @Suppress("UNUSED_PARAMETER") accent: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColors.canvasBackground),
        contentAlignment = Alignment.Center
    ) {
        RoomLoading(label = lString(R.string.loading_quran))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MushafJumpPageDialog(
    currentPage: Int,
    onJump: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pageInput by rememberSaveable { mutableStateOf(currentPage.toString()) }
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.mushaf_jump_page_title),
        action = {
            RoomButton(
                text = lString(R.string.action_done),
                onClick = {
                    val target = (pageInput.toIntOrNull() ?: currentPage).coerceIn(1, 604)
                    onJump(target)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_jump_confirm_btn")
            )
        }
    ) {
        RoomTextField(
            value = pageInput,
            onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
            label = lString(R.string.reader_mushaf_page_range),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mushaf_jump_page_input")
        )
    }
}
