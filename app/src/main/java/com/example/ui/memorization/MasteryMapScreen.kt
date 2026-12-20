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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Pending
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChromeTokens
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlassPillButton
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors

/**
 * Visual 604-Page Madani Mushaf Mastery Grid & 16-Week Recitation Consistency Heatmap.
 */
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
    val tokens = rememberGlassChromeTokens()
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. 16-Week Consistency Heatmap
                item(key = "heatmap_card") {
                    ConsistencyHeatmapCard(
                        heatmap = state.activityHeatmap,
                        streakDays = effectiveStreakDays,
                        tokens = tokens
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
                                tint = tokens.accentInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = lString(R.string.mastery_grid_heading),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.primaryInk
                            )
                        }

                        // Accessible Legend (icon/symbol + count + label)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MasteryLegendPill(
                                symbol = "✓",
                                label = "${lString(R.string.mastery_legend_solid)} ($solidCount)",
                                containerColor = recitationStatusColors.correctContainer.copy(alpha = 0.85f),
                                contentColor = recitationStatusColors.correctText,
                                modifier = Modifier.weight(1f)
                            )
                            MasteryLegendPill(
                                symbol = "!",
                                label = "${lString(R.string.mastery_legend_due)} ($dueCount)",
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            MasteryLegendPill(
                                symbol = "•",
                                label = "${lString(R.string.mastery_legend_learning)} ($learningCount)",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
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
                            GlassPillButton(
                                text = lString(R.string.filter_all_juz),
                                leadingIcon = if (selectedJuz == null) Icons.Filled.Check else null,
                                selected = selectedJuz == null,
                                onClick = { selectedJuz = null },
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                            )
                        }
                        items((1..30).toList(), key = { "map_juz_$it" }) { juz ->
                            val isSel = selectedJuz == juz
                            GlassPillButton(
                                text = lString(R.string.filter_juz_label, juz),
                                leadingIcon = if (isSel) Icons.Filled.Check else null,
                                selected = isSel,
                                onClick = { selectedJuz = juz },
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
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
                                tokens = tokens,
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
            tokens = tokens,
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
    streakDays: Int,
    tokens: GlassChromeTokens
) {
    val primary = MaterialTheme.colorScheme.primary
    val emptyCellColor = tokens.buttonFill

    GlassCard(
        cornerRadius = 28.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("consistency_heatmap_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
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
                        tint = tokens.accentInk,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = lString(R.string.heatmap_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.cardPrimaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassPillBadge(
                    text = lString(R.string.streak_days_value, streakDays),
                    highlighted = true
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
                                1 -> primary.copy(alpha = 0.30f)
                                2 -> primary.copy(alpha = 0.55f)
                                3 -> primary.copy(alpha = 0.80f)
                                else -> primary
                            }
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(RoundedCornerShape(4.dp))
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
                    color = tokens.cardMutedInk
                )
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = lString(R.string.heatmap_less),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.cardMutedInk
                    )
                    listOf(0f, 0.30f, 0.55f, 0.80f, 1f).forEach { alpha ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (alpha == 0f) emptyCellColor else primary.copy(alpha = alpha))
                        )
                    }
                    Text(
                        text = lString(R.string.heatmap_more),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.cardMutedInk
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
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, contentColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Text(
            text = "$symbol $label",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PageTileCell(
    tile: PageMasteryTile,
    tokens: GlassChromeTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = recitationStatusColors
    val (bgColor, fgColor, symbol) = when (tile.status) {
        PageMasteryStatus.SOLID -> Triple(statusColors.correctContainer.copy(alpha = 0.85f), statusColors.correctText, "✓")
        PageMasteryStatus.DUE -> Triple(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f), MaterialTheme.colorScheme.onErrorContainer, "!")
        PageMasteryStatus.LEARNING -> Triple(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f), MaterialTheme.colorScheme.onSecondaryContainer, "•")
        PageMasteryStatus.UNSTARTED -> Triple(tokens.pillFill, tokens.cardMutedInk, "")
    }
    val tileCd = lString(R.string.mushaf_page_title, tile.pageNumber)
    val tileShape = remember { SquircleShape(14.dp) }

    Surface(
        shape = tileShape,
        color = bgColor,
        border = BorderStroke(
            width = if (tile.status == PageMasteryStatus.UNSTARTED) 0.8.dp else 1.dp,
            color = if (tile.status == PageMasteryStatus.UNSTARTED) {
                tokens.pillBorder
            } else {
                fgColor.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
            .height(48.dp)
            .clip(tileShape)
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
                fontWeight = if (tile.status == PageMasteryStatus.UNSTARTED) FontWeight.Medium else FontWeight.Bold,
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
    tokens: GlassChromeTokens,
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
        shape = SquircleShape(28.dp),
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
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassPillButton(
                    text = lString(R.string.action_close),
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                )
            }

            // Status summary card
            Surface(
                shape = SquircleShape(22.dp),
                color = tokens.pillFill,
                border = BorderStroke(0.9.dp, tokens.pillBorder),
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                GlassPillButton(
                    text = lString(R.string.mastery_read_page_btn),
                    leadingIcon = Icons.Filled.MenuBook,
                    onClick = onReadPage,
                    modifier = Modifier.weight(1f),
                    testTag = "mastery_sheet_read_btn"
                )
                GlassPillButton(
                    text = lString(R.string.mastery_recite_page_btn),
                    leadingIcon = Icons.Filled.Mic,
                    emphasized = true,
                    onClick = onRecitePage,
                    modifier = Modifier.weight(1f),
                    testTag = "mastery_sheet_recite_btn"
                )
            }
        }
    }
}
