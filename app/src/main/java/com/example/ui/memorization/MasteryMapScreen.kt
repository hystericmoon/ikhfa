package com.example.ui.memorization

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Pending
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.SurahInfo
import com.example.memorization.ConsistencyHeatmapData
import com.example.memorization.PageMasteryStatus
import com.example.memorization.PageMasteryTile
import com.example.memorization.SpacedRepetition
import com.example.ui.LocalBottomDockClearance
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors

/**
 * Visual 604-Page Madani Mushaf Mastery Grid & 16-Week Recitation Consistency Heatmap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasteryMapScreen(
    viewModel: MemorizationViewModel,
    streakShieldUsedEpochDay: Long = -1L,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mastery_map_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = lString(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = lString(R.string.mastery_map_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            )
        }
    ) { innerPadding ->
        MasteryMapContent(
            viewModel = viewModel,
            streakShieldUsedEpochDay = streakShieldUsedEpochDay,
            onOpenReader = onOpenReader,
            onOpenRecite = onOpenRecite,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasteryMapContent(
    viewModel: MemorizationViewModel,
    streakShieldUsedEpochDay: Long = -1L,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val effectiveStreakDays = remember(
        state.activeSessionDays,
        state.todayEpochDay,
        state.streakDays,
        streakShieldUsedEpochDay
    ) {
        if (state.todayEpochDay > 0L) {
            SpacedRepetition.calculateStreakDaysWithShield(
                activeEpochDays = state.activeSessionDays,
                todayEpochDay = state.todayEpochDay,
                shieldEpochDay = streakShieldUsedEpochDay
            )
        } else {
            state.streakDays
        }
    }
    var selectedJuz by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedPageTile by remember { mutableStateOf<PageMasteryTile?>(null) }

    val filteredPages = remember(state.pageMasteryTiles, selectedJuz) {
        if (selectedJuz == null) {
            state.pageMasteryTiles
        } else {
            state.pageMasteryTiles.filter { it.juz == selectedJuz }
        }
    }

    val solidCount = remember(state.pageMasteryTiles) {
        state.pageMasteryTiles.count { it.status == PageMasteryStatus.SOLID }
    }
    val dueCount = remember(state.pageMasteryTiles) {
        state.pageMasteryTiles.count { it.status == PageMasteryStatus.DUE }
    }
    val learningCount = remember(state.pageMasteryTiles) {
        state.pageMasteryTiles.count { it.status == PageMasteryStatus.LEARNING }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (state.pageMasteryTiles.isEmpty()) {
            ExpressiveLoadingBox(
                caption = lString(R.string.loading_quran),
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val chunkedPages = remember(filteredPages) { filteredPages.chunked(6) }
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomDockClearance = LocalBottomDockClearance.current
            val effectiveBottom = if (bottomDockClearance > 0.dp) bottomDockClearance + 20.dp else navBarBottom + 24.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .testTag("mastery_map_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = effectiveBottom
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                    // 1. 16-Week Consistency Heatmap
                    item(key = "heatmap_card") {
                        ConsistencyHeatmapCard(
                            heatmap = state.activityHeatmap,
                            streakDays = effectiveStreakDays
                        )
                    }

                    // 2. 604-Page Mastery Summary & Legend
                    item(key = "mosaic_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GridView,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = lString(R.string.mastery_grid_heading),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Accessible Legend (never color-only: icon/symbol + count + label)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MasteryLegendPill(
                                    symbol = "✓",
                                    label = "${lString(R.string.mastery_legend_solid)} ($solidCount)",
                                    containerColor = recitationStatusColors.correctContainer,
                                    contentColor = recitationStatusColors.correctText,
                                    modifier = Modifier.weight(1f)
                                )
                                MasteryLegendPill(
                                    symbol = "!",
                                    label = "${lString(R.string.mastery_legend_due)} ($dueCount)",
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                MasteryLegendPill(
                                    symbol = "•",
                                    label = "${lString(R.string.mastery_legend_learning)} ($learningCount)",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 3. Juz Filter Row
                    item(key = "juz_filter_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item(key = "all_juz") {
                                FilterChip(
                                    selected = selectedJuz == null,
                                    onClick = { selectedJuz = null },
                                    label = { Text(lString(R.string.filter_all_juz)) },
                                    leadingIcon = if (selectedJuz == null) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = ikhfaFilterChipColors(),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                            items((1..30).toList(), key = { "map_juz_$it" }) { juz ->
                                val isSel = selectedJuz == juz
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedJuz = juz },
                                    label = { Text(lString(R.string.filter_juz_label, juz)) },
                                    leadingIcon = if (isSel) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = ikhfaFilterChipColors(),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }

                    // 4. 604-Page Mosaic Grid (6 pages per row, minimum 48dp touch target)
                    items(
                        items = chunkedPages,
                        key = { row -> "page_row_${row.first().pageNumber}" }
                    ) { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                PageTileCell(
                                    tile = tile,
                                    onClick = { selectedPageTile = tile },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(6 - rowTiles.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                    }
                }
            }
        }
    }

    selectedPageTile?.let { tile ->
        PageDetailBottomSheet(
            tile = tile,
            surahMap = state.surahMap,
            onReadPage = {
                selectedPageTile = null
                onOpenReader(tile.startSurah, tile.startAyah)
            },
            onRecitePage = {
                selectedPageTile = null
                val endAyahForStartSurah = if (tile.endSurah == tile.startSurah) {
                    tile.endAyah
                } else {
                    state.surahMap[tile.startSurah]?.ayahCount ?: tile.startAyah
                }
                onOpenRecite(tile.startSurah, tile.startAyah, endAyahForStartSurah)
            },
            onDismiss = { selectedPageTile = null }
        )
    }
}

@Composable
private fun ConsistencyHeatmapCard(
    heatmap: ConsistencyHeatmapData,
    streakDays: Int
) {
    val primary = MaterialTheme.colorScheme.primary
    val emptyCellColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("consistency_heatmap_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = lString(R.string.heatmap_heading),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = lString(R.string.streak_days_value, streakDays),
                    style = MaterialTheme.typography.labelMedium,
                    color = primary,
                    maxLines = 1
                )
            }

            // 16 columns (weeks) x 7 rows (days) scrollable grid
            val columns = remember(heatmap.cells) { heatmap.cells.chunked(7) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                columns.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { cell ->
                            val fill = when (cell.intensityLevel) {
                                0 -> emptyCellColor
                                1 -> primary.copy(alpha = 0.28f)
                                2 -> primary.copy(alpha = 0.52f)
                                3 -> primary.copy(alpha = 0.78f)
                                else -> primary
                            }
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(fill)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = lString(
                        R.string.heatmap_stats_summary,
                        heatmap.activeDaysCount,
                        heatmap.totalSessionsInWindow,
                        heatmap.totalMinutesInWindow
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = lString(R.string.heatmap_less),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(0f, 0.28f, 0.52f, 0.78f, 1f).forEach { alpha ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (alpha == 0f) emptyCellColor else primary.copy(alpha = alpha))
                        )
                    }
                    Text(
                        text = lString(R.string.heatmap_more),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MasteryLegendPill(
    symbol: String,
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        modifier = modifier
    ) {
        Text(
            text = "$symbol $label",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PageTileCell(
    tile: PageMasteryTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = recitationStatusColors
    val (bgColor, fgColor, symbol) = when (tile.status) {
        PageMasteryStatus.SOLID -> Triple(statusColors.correctContainer, statusColors.correctText, "✓")
        PageMasteryStatus.DUE -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, "!")
        PageMasteryStatus.LEARNING -> Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, "•")
        PageMasteryStatus.UNSTARTED -> Triple(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.onSurfaceVariant, "")
    }
    val tileCd = lString(R.string.mushaf_page_title, tile.pageNumber)

    Surface(
        shape = MaterialTheme.shapes.small,
        color = bgColor,
        border = BorderStroke(
            width = if (tile.status == PageMasteryStatus.UNSTARTED) 0.75.dp else 1.dp,
            color = if (tile.status == PageMasteryStatus.UNSTARTED) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                fgColor.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
            .height(48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "$tileCd ${tile.status.name}" }
            .testTag("mastery_page_tile_${tile.pageNumber}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tile.pageNumber.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (tile.status == PageMasteryStatus.UNSTARTED) FontWeight.Normal else FontWeight.SemiBold,
                color = fgColor,
                fontSize = 12.sp
            )
            if (symbol.isNotEmpty()) {
                Text(
                    text = symbol,
                    style = MaterialTheme.typography.labelSmall,
                    color = fgColor,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageDetailBottomSheet(
    tile: PageMasteryTile,
    surahMap: Map<Int, SurahInfo>,
    onReadPage: () -> Unit,
    onRecitePage: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val startSurahName = surahMap[tile.startSurah]?.transliteration ?: "Surah ${tile.startSurah}"
    val endSurahName = surahMap[tile.endSurah]?.transliteration ?: "Surah ${tile.endSurah}"
    val rangeLabel = if (tile.startSurah == tile.endSurah) {
        "$startSurahName ${tile.startSurah}:${tile.startAyah}–${tile.endAyah}"
    } else {
        "$startSurahName ${tile.startSurah}:${tile.startAyah} → $endSurahName ${tile.endSurah}:${tile.endAyah}"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${lString(R.string.mushaf_page_title, tile.pageNumber)} · ${lString(R.string.reader_juz_badge, tile.juz)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            // Status summary card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val icon = when (tile.status) {
                            PageMasteryStatus.SOLID -> Icons.Filled.CheckCircle
                            PageMasteryStatus.DUE -> Icons.Filled.WarningAmber
                            else -> Icons.Outlined.Pending
                        }
                        val tint = when (tile.status) {
                            PageMasteryStatus.SOLID -> recitationStatusColors.correctText
                            PageMasteryStatus.DUE -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                        Text(
                            text = lString(
                                R.string.mastery_page_stats,
                                tile.memorizedAyat,
                                tile.totalAyat,
                                tile.dueAyat
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onReadPage,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mastery_sheet_read_btn")
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.mastery_read_page_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onRecitePage,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mastery_sheet_recite_btn")
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.mastery_recite_page_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
