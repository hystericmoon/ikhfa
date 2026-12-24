package com.example.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RevelationType
import com.example.ui.hadith.HadithCollectionFilter
import com.example.ui.hadith.HadithGradeFilter
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChip
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

/** The header's Filters button. The number of active filters is shown and spoken. */
@Composable
internal fun SearchFilterButton(count: Int, onClick: () -> Unit) {
    val colors = roomColors()
    val on = count > 0
    val spoken = if (on) {
        lString(R.string.search_filter_button_count_cd, count)
    } else {
        lString(R.string.search_filters_toggle)
    }
    val content = if (on) colors.onAccent else colors.ink
    Row(
        Modifier
            .testTag("search_filter_button")
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (on) colors.accent else colors.button)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spoken }
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(RoomIcons.Filter, null, Modifier.size(24.dp), tint = content)
        if (on) Text(count.toString(), style = RoomType.Button, color = content, modifier = Modifier.clearAndSetSemantics {})
    }
}

/** Everything that is narrowing the results, each removable. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchActiveFilters(filters: UnifiedSearchFilters, viewModel: UnifiedSearchViewModel, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth().testTag("search_facets_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filters.selectedJuz?.let {
            RoomChip(
                lString(R.string.search_filter_juz_value, it),
                { viewModel.setJuzFilter(null) },
                Modifier.testTag("search_active_juz")
            )
        }
        filters.revelationFilter?.let {
            RoomChip(
                lString(revelationLabel(it)),
                { viewModel.setRevelationFilter(null) },
                Modifier.testTag("search_active_revelation")
            )
        }
        if (filters.memorizationFilter != SearchMemorizationFilter.ALL) {
            RoomChip(
                lString(memorizationLabel(filters.memorizationFilter)),
                { viewModel.setMemorizationFilter(SearchMemorizationFilter.ALL) },
                Modifier.testTag("search_active_memorization")
            )
        }
        if (filters.hadithCollectionFilter != HadithCollectionFilter.ALL) {
            RoomChip(
                lString(collectionLabel(filters.hadithCollectionFilter)),
                { viewModel.setHadithCollectionFilter(HadithCollectionFilter.ALL) },
                Modifier.testTag("search_active_collection")
            )
        }
        if (filters.hadithGradeFilter != HadithGradeFilter.ALL) {
            RoomChip(
                lString(gradeLabel(filters.hadithGradeFilter)),
                { viewModel.setHadithGradeFilter(HadithGradeFilter.ALL) },
                Modifier.testTag("search_active_grade")
            )
        }
        if (filters.hadithOfflineOnly) {
            RoomChip(
                lString(R.string.search_filter_hadith_offline),
                viewModel::toggleHadithOfflineOnly,
                Modifier.testTag("search_active_offline")
            )
        }
    }
}

private fun revelationLabel(type: RevelationType?): Int = when (type) {
    null -> R.string.search_filter_any
    RevelationType.MECCAN -> R.string.search_filter_revelation_meccan
    RevelationType.MEDINAN -> R.string.search_filter_revelation_medinan
}

private fun memorizationLabel(filter: SearchMemorizationFilter): Int = when (filter) {
    SearchMemorizationFilter.ALL -> R.string.search_filter_any
    SearchMemorizationFilter.MEMORIZED -> R.string.search_filter_mem_memorized
    SearchMemorizationFilter.LEARNING -> R.string.search_filter_mem_learning
    SearchMemorizationFilter.WEAK_SPOTS -> R.string.search_filter_mem_weak
}

private fun collectionLabel(filter: HadithCollectionFilter): Int = when (filter) {
    HadithCollectionFilter.ALL -> R.string.hadith_filter_all
    HadithCollectionFilter.BUKHARI -> R.string.hadith_filter_bukhari
    HadithCollectionFilter.MUSLIM -> R.string.hadith_filter_muslim
}

private fun gradeLabel(filter: HadithGradeFilter): Int = when (filter) {
    HadithGradeFilter.ALL -> R.string.search_filter_any
    HadithGradeFilter.SAHIH -> R.string.hadith_filter_sahih
    HadithGradeFilter.HASAN -> R.string.hadith_filter_hasan
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchFilterSheet(
    state: UnifiedSearchUiState,
    viewModel: UnifiedSearchViewModel,
    onDismiss: () -> Unit
) {
    val filters = state.activeFilters
    val quran = state.scope.usesQuranFilters
    val hadith = state.scope.usesHadithFilters
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.search_filters_toggle),
        modifier = Modifier.testTag("search_filter_sheet"),
        action = {
            RoomButtonRow {
                RoomButton(
                    lString(R.string.search_filters_clear),
                    viewModel::clearAllFilters,
                    Modifier.testTag("search_clear_filters_btn"),
                    RoomButtonStyle.SECONDARY,
                    enabled = filters.hasAnyFilter
                )
                val count = state.resultCount
                RoomButton(
                    when (count) {
                        null -> lString(R.string.search_filter_show_results)
                        1 -> lString(R.string.search_filter_show_one_result)
                        else -> lString(R.string.search_filter_show_count, count)
                    },
                    onDismiss,
                    Modifier.testTag("search_filter_show")
                )
            }
        }
    ) {
        Column(Modifier.fillMaxWidth().testTag("search_filter_sheet_content")) {
            if (quran) {
                if (hadith) ScopeLabel(lString(R.string.search_scope_quran))
                QuranFilterGroups(filters, viewModel)
            }
            if (hadith) {
                if (quran) {
                    Spacer(Modifier.size(12.dp))
                    ScopeLabel(lString(R.string.search_scope_hadith))
                }
                HadithFilterGroups(filters, viewModel)
            }
        }
    }
}

/** Which of the two searches the groups below narrow, when the sheet holds both. */
@Composable
private fun ScopeLabel(text: String) {
    Text(
        text,
        style = RoomType.Body.copy(fontWeight = FontWeight.SemiBold),
        color = roomColors().muted,
        modifier = Modifier.padding(top = 4.dp).semantics { heading() }
    )
}

@Composable
private fun QuranFilterGroups(filters: UnifiedSearchFilters, viewModel: UnifiedSearchViewModel) {
    Column(Modifier.testTag("search_facet_juz")) {
        RoomHeading(lString(R.string.search_filter_group_juz))
        JuzGrid(filters.selectedJuz, viewModel::setJuzFilter)
    }
    RoomHeading(lString(R.string.search_filter_group_revealed))
    val revealed = listOf(null, RevelationType.MECCAN, RevelationType.MEDINAN)
    SearchChoice(
        options = revealed.map { lString(revelationLabel(it)) },
        selected = revealed.indexOf(filters.revelationFilter),
        onSelect = { viewModel.setRevelationFilter(revealed[it]) },
        testTags = listOf("search_facet_revealed_any", "search_facet_meccan", "search_facet_medinan")
    )
    RoomHeading(lString(R.string.search_filter_group_memorization))
    val memory = SearchMemorizationFilter.entries
    SearchChoice(
        options = memory.map { lString(memorizationLabel(it)) },
        selected = memory.indexOf(filters.memorizationFilter),
        onSelect = { viewModel.setMemorizationFilter(memory[it]) },
        testTags = listOf(
            "search_facet_memorization_any",
            "search_facet_memorized",
            "search_facet_learning",
            "search_facet_weak_spots"
        )
    )
}

@Composable
private fun HadithFilterGroups(filters: UnifiedSearchFilters, viewModel: UnifiedSearchViewModel) {
    RoomHeading(lString(R.string.hadith_filter_collection_heading))
    val collections = HadithCollectionFilter.entries
    SearchChoice(
        options = collections.map { lString(collectionLabel(it)) },
        selected = collections.indexOf(filters.hadithCollectionFilter),
        onSelect = { viewModel.setHadithCollectionFilter(collections[it]) },
        testTags = listOf("search_facet_collection_all", "search_facet_bukhari", "search_facet_muslim")
    )
    RoomHeading(lString(R.string.hadith_filter_grade_heading))
    val grades = HadithGradeFilter.entries
    SearchChoice(
        options = grades.map { lString(gradeLabel(it)) },
        selected = grades.indexOf(filters.hadithGradeFilter),
        onSelect = { viewModel.setHadithGradeFilter(grades[it]) },
        testTags = listOf("search_facet_grade_any", "search_facet_sahih", "search_facet_hasan")
    )
    RoomSwitchRow(
        title = lString(R.string.search_filter_hadith_offline),
        checked = filters.hadithOfflineOnly,
        onCheckedChange = { viewModel.toggleHadithOfflineOnly() },
        modifier = Modifier.padding(top = 12.dp).testTag("search_facet_offline")
    )
}

/**
 * Pick one, filled and ticked. Unlike RoomChoice each option is as wide as its words, so four of
 * them wrap onto a second line instead of breaking "Medinan" in two.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchChoice(options: List<String>, selected: Int, onSelect: (Int) -> Unit, testTags: List<String>) {
    val colors = roomColors()
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            val content = if (on) colors.onAccent else colors.ink
            Row(
                Modifier
                    .heightIn(min = 52.dp)
                    .widthIn(min = 72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (on) colors.accent else colors.button)
                    .testTag(testTags[index])
                    .selectable(on, role = Role.RadioButton) { onSelect(index) }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (on) Icon(RoomIcons.Check, null, Modifier.size(18.dp), tint = content)
                Text(
                    label,
                    style = RoomType.Button.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold),
                    color = content
                )
            }
        }
    }
}

/** "All" on its own line, then the thirty juz in an even grid of radio cells. */
@Composable
private fun JuzGrid(selected: Int?, onSelect: (Int?) -> Unit) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        JuzCell(
            lString(R.string.hadith_filter_all),
            selected == null,
            { onSelect(null) },
            Modifier.fillMaxWidth().testTag("search_facet_juz_all")
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cell = 48.dp * (1f + (scale - 1f) * 0.6f)
            val columns = ((maxWidth + 8.dp) / (cell + 8.dp)).toInt().coerceIn(1, 10)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..30).chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { juz ->
                            JuzCell(
                                juz.toString(),
                                selected == juz,
                                { onSelect(juz) },
                                Modifier.weight(1f).testTag("search_facet_juz_$juz"),
                                spoken = lString(R.string.search_filter_juz_value, juz)
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** Selected is filled, ringed and bold, so it does not rest on colour. */
@Composable
private fun JuzCell(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier, spoken: String? = null) {
    val colors = roomColors()
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (on) colors.accent else colors.button)
            .then(if (on) Modifier.border(3.dp, colors.ink, shape) else Modifier)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .semantics { if (spoken != null) contentDescription = spoken }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = RoomType.Button.copy(fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold),
            color = if (on) colors.onAccent else colors.ink,
            textAlign = TextAlign.Center,
            modifier = if (spoken != null) Modifier.clearAndSetSemantics {} else Modifier
        )
    }
}
