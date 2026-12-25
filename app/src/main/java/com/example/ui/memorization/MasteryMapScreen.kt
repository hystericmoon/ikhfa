package com.example.ui.memorization

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.InGlass
import com.example.ui.glass.glass
import com.example.ui.glass.groupPlace
import com.example.ui.localization.lPlural
import com.example.ui.localization.lString
import com.example.ui.room.GemNumber
import com.example.ui.room.GemState
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomProgress
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.roomColors

/**
 * 16-Week Activity Chart, Recent Sessions, Progress by Juz, and 604-Page Madani Mastery Grid.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MasteryMapContent(
    viewModel: MemorizationViewModel,
    streakShieldUsedEpochDay: Long = -1L,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = roomColors()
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

    if (state.pageMasteryTiles.isEmpty()) {
        RoomLoading(
            label = lString(R.string.loading_quran),
            modifier = modifier.fillMaxSize()
        )
        return
    }

    val chunkedPages = remember(filteredPages) { filteredPages.chunked(6) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("mastery_map_list"),
        contentPadding = listPadding()
    ) {
        // 1. 16-Week Activity Chart
        item(key = "heatmap_card") {
            GlassCard(Modifier.fillMaxWidth().testTag("consistency_heatmap_card")) {
                ConsistencyHeatmapSection(
                    heatmap = state.activityHeatmap,
                    streakDays = effectiveStreakDays
                )
            }
        }

        // 2. Recent sessions (under the activity chart)
        if (state.recentSessions.isNotEmpty()) {
            item(key = "recent_sessions_header") {
                RoomHeading(lString(R.string.recent_sessions_heading), Modifier.padding(horizontal = 4.dp))
            }
            val sessions = state.recentSessions.take(8)
            itemsIndexed(
                items = sessions,
                key = { _, it -> "sess_${it.id}" }
            ) { index, session ->
                val surahName = state.surahMap[session.surah]?.transliteration
                    ?: lString(R.string.surah_fallback_name, session.surah)
                RoomRow(
                    title = "$surahName · ${lString(R.string.recite_range_label, session.startAyah, session.endAyah)}",
                    supporting = "${lString(R.string.summary_correct_label, session.correctCount)} · ${lString(R.string.recite_hints_used, session.hintsUsed)}",
                    trailing = {
                        Text(
                            text = "${session.accuracyPercent}%",
                            style = RoomType.Button,
                            color = roomColors().accent
                        )
                    },
                    place = groupPlace(index, sessions.size)
                )
            }
        }

        // 3. The mosaic is one card, drawn in slices so the 604 pages stay lazy.
        item(key = "mosaic_header") {
            Spacer(modifier = Modifier.height(CardGap))
            MosaicSlice(first = true) {
                Column(
                    modifier = Modifier.padding(top = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = lString(R.string.mastery_grid_heading),
                        style = RoomType.Heading,
                        color = roomColors().ink,
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .semantics { heading() }
                    )

                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MasteryLegendChip(
                            symbol = "✓",
                            label = "${lString(R.string.mastery_legend_solid)} ($solidCount)",
                            filled = true,
                            isError = false
                        )
                        MasteryLegendChip(
                            symbol = "!",
                            label = "${lString(R.string.mastery_legend_due)} ($dueCount)",
                            filled = true,
                            isError = true
                        )
                        MasteryLegendChip(
                            symbol = "•",
                            label = "${lString(R.string.mastery_legend_learning)} ($learningCount)",
                            filled = false,
                            isError = false
                        )
                    }

                    // 4. Juz Filter Row
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "all_juz") {
                            MapFilterChip(
                                label = lString(R.string.filter_all_juz),
                                selected = selectedJuz == null,
                                onClick = { selectedJuz = null }
                            )
                        }
                        items((1..30).toList(), key = { "map_juz_$it" }) { juz ->
                            MapFilterChip(
                                label = lString(R.string.filter_juz_label, juz),
                                selected = selectedJuz == juz,
                                onClick = { selectedJuz = juz }
                            )
                        }
                    }
                }
            }
        }

        // 5. 604-Page Mosaic Grid (6 pages per row, minimum 48dp touch target)
        itemsIndexed(
            items = chunkedPages,
            key = { _, row -> "page_row_${row.first().pageNumber}" }
        ) { index, rowTiles ->
            val last = index == chunkedPages.lastIndex
            MosaicSlice(last = last) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = if (last) 16.dp else 0.dp),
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

        // 6. Progress by Juz (under the map & activity chart)
        item(key = "juz_progress_header") {
            RoomHeading(lString(R.string.juz_progress_heading), Modifier.padding(horizontal = 4.dp))
        }
        itemsIndexed(
            items = state.juzProgress,
            key = { _, it -> "juz_prog_${it.juzNumber}" }
        ) { index, juz ->
            val gemState = when {
                juz.memorizedAyat >= juz.totalAyat && juz.totalAyat > 0 -> GemState.KNOWN
                juz.memorizedAyat > 0 || juz.memorizingAyat > 0 -> GemState.LEARNING
                else -> GemState.NOT_STARTED
            }
            val fraction = juz.progressFraction.coerceIn(0f, 1f)
            RoomRow(
                title = lString(R.string.filter_juz_label, juz.juzNumber),
                supporting = lString(R.string.juz_progress_counts, juz.memorizedAyat, juz.totalAyat),
                leading = { GemNumber(number = juz.juzNumber, state = gemState) },
                below = if (fraction > 0f) {
                    { RoomProgress(fraction) }
                } else {
                    null
                },
                place = groupPlace(index, state.juzProgress.size)
            )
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

/** One lazy row's part of the mosaic card. */
@Composable
private fun MosaicSlice(first: Boolean = false, last: Boolean = false, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().glass(GlassRole.CARD, 28.dp, joinTop = !first, joinBottom = !last)) {
        InGlass(content = content)
    }
}

@Composable
private fun ConsistencyHeatmapSection(
    heatmap: ConsistencyHeatmapData,
    streakDays: Int
) {
    val colors = roomColors()
    val columns = remember(heatmap.cells) { heatmap.cells.chunked(7) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lString(R.string.heatmap_heading),
                style = RoomType.Heading,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = lPlural(R.plurals.streak_days_value, streakDays),
                style = RoomType.Button,
                color = colors.accent
            )
        }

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
                            0 -> colors.hairline
                            1 -> colors.accent.copy(alpha = 0.30f)
                            2 -> colors.accent.copy(alpha = 0.55f)
                            3 -> colors.accent.copy(alpha = 0.80f)
                            else -> colors.accent
                        }
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(fill)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lString(
                    R.string.heatmap_stats_summary,
                    heatmap.activeDaysCount,
                    heatmap.totalSessionsInWindow,
                    heatmap.totalMinutesInWindow
                ),
                style = RoomType.Small,
                color = colors.muted,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = lString(R.string.heatmap_less),
                    style = RoomType.Small,
                    color = colors.muted
                )
                listOf(0f, 0.30f, 0.55f, 0.80f, 1f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (alpha == 0f) colors.hairline else colors.accent.copy(alpha = alpha))
                    )
                }
                Text(
                    text = lString(R.string.heatmap_more),
                    style = RoomType.Small,
                    color = colors.muted
                )
            }
        }
    }
}

@Composable
private fun MasteryLegendChip(
    symbol: String,
    label: String,
    filled: Boolean,
    isError: Boolean
) {
    val colors = roomColors()
    val bg = when {
        isError -> colors.error
        filled -> colors.accent
        else -> colors.lifted
    }
    val fg = when {
        isError -> colors.onError
        filled -> colors.onAccent
        else -> colors.ink
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = if (!filled) BorderStroke(1.dp, colors.outline) else null
    ) {
        Text(
            text = "$symbol $label",
            style = RoomType.Action,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MapFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = roomColors()
    val surface = if (selected) {
        Modifier.background(colors.accent, RoundedCornerShape(24.dp))
    } else {
        Modifier.glass(GlassRole.BUTTON, 24.dp)
    }
    val fg = if (selected) colors.onAccent else colors.ink
    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .then(surface)
            .clip(RoundedCornerShape(24.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (selected) {
            Icon(RoomIcons.Check, null, Modifier.size(16.dp), tint = fg)
        }
        Text(
            text = label,
            style = RoomType.Action,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Line height of the mark under a page number. */
private val MarkLine = 12.sp

@Composable
private fun PageTileCell(
    tile: PageMasteryTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = roomColors()
    val (bgColor, fgColor, borderColor, symbol) = when (tile.status) {
        PageMasteryStatus.SOLID -> PageTileColors(colors.accent, colors.onAccent, colors.accent, "✓")
        PageMasteryStatus.DUE -> PageTileColors(colors.error, colors.onError, colors.error, "!")
        PageMasteryStatus.LEARNING -> PageTileColors(colors.lifted, colors.ink, colors.outline, "•")
        PageMasteryStatus.UNSTARTED -> PageTileColors(Color.Transparent, colors.muted, colors.hairline, "")
    }
    val pageLabel = lString(R.string.mushaf_page_title, tile.pageNumber)
    val stateLabel = when (tile.status) {
        PageMasteryStatus.SOLID -> lString(R.string.mastery_legend_solid)
        PageMasteryStatus.DUE -> lString(R.string.mastery_legend_due)
        PageMasteryStatus.LEARNING -> lString(R.string.mastery_legend_learning)
        PageMasteryStatus.UNSTARTED -> null
    }
    val tileCd = if (stateLabel == null) pageLabel else "$pageLabel, $stateLabel"
    val tileShape = RoundedCornerShape(12.dp)
    // Every tile has room for the number and its mark, so large text never cuts the mark off.
    val tileHeight = with(LocalDensity.current) {
        maxOf(48.dp, RoomType.Action.lineHeight.toDp() + MarkLine.toDp() + 6.dp)
    }

    Surface(
        shape = tileShape,
        color = bgColor,
        border = BorderStroke(
            width = if (tile.status == PageMasteryStatus.LEARNING) 1.5.dp else 1.dp,
            color = borderColor
        ),
        modifier = modifier
            .height(tileHeight)
            .clip(tileShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = tileCd }
            .testTag("mastery_page_tile_${tile.pageNumber}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tile.pageNumber.toString(),
                style = RoomType.Action.copy(
                    fontWeight = if (tile.status == PageMasteryStatus.UNSTARTED) FontWeight.Medium else FontWeight.Bold
                ),
                color = fgColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            if (symbol.isNotEmpty()) {
                Text(
                    text = symbol,
                    style = RoomType.Action.copy(fontSize = 11.sp, lineHeight = MarkLine),
                    color = fgColor
                )
            }
        }
    }
}

private data class PageTileColors(
    val bg: Color,
    val fg: Color,
    val border: Color,
    val symbol: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageDetailBottomSheet(
    tile: PageMasteryTile,
    surahMap: Map<Int, SurahInfo>,
    onReadPage: () -> Unit,
    onRecitePage: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = roomColors()
    val startSurahName = surahMap[tile.startSurah]?.transliteration
        ?: lString(R.string.surah_fallback_name, tile.startSurah)
    val endSurahName = surahMap[tile.endSurah]?.transliteration
        ?: lString(R.string.surah_fallback_name, tile.endSurah)
    val rangeLabel = if (tile.startSurah == tile.endSurah) {
        "$startSurahName ${tile.startSurah}:${tile.startAyah}–${tile.endAyah}"
    } else {
        "$startSurahName ${tile.startSurah}:${tile.startAyah} → $endSurahName ${tile.endSurah}:${tile.endAyah}"
    }

    RoomSheet(
        onDismiss = onDismiss,
        title = "${lString(R.string.mushaf_page_title, tile.pageNumber)} · ${lString(R.string.reader_juz_badge, tile.juz)}",
        action = {
            RoomButtonRow {
                RoomButton(
                    text = lString(R.string.mastery_read_page_btn),
                    onClick = onReadPage,
                    style = RoomButtonStyle.SECONDARY,
                    icon = RoomIcons.Tafsir,
                    modifier = Modifier.testTag("mastery_sheet_read_btn")
                )
                RoomButton(
                    text = lString(R.string.mastery_recite_page_btn),
                    onClick = onRecitePage,
                    style = RoomButtonStyle.PRIMARY,
                    icon = RoomIcons.Mic,
                    modifier = Modifier.testTag("mastery_sheet_recite_btn")
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = rangeLabel,
                style = RoomType.Body,
                color = colors.muted
            )
            GlassCard(Modifier.fillMaxWidth(), radius = 20.dp, padding = PaddingValues(16.dp)) {
            val colors = roomColors()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val gemColor = when (tile.status) {
                        PageMasteryStatus.SOLID -> colors.accent
                        PageMasteryStatus.DUE -> colors.error
                        else -> colors.outline
                    }
                    drawGem(
                        color = gemColor,
                        center = center,
                        side = 16.dp.toPx(),
                        stroke = if (tile.status == PageMasteryStatus.UNSTARTED) 1.8.dp.toPx() else null
                    )
                }
                Text(
                    text = lString(
                        R.string.mastery_page_stats,
                        tile.memorizedAyat,
                        tile.totalAyat,
                        tile.dueAyat
                    ),
                    style = RoomType.Body,
                    color = colors.ink
                )
            }
            }
        }
    }
}
