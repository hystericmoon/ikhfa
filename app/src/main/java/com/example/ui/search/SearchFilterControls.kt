package com.example.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RevelationType
import com.example.ui.components.FilterPillText
import com.example.ui.components.FilterRowPill
import com.example.ui.components.RemovableFilterChip
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.hadith.HadithCollectionFilter
import com.example.ui.hadith.HadithGradeFilter
import com.example.ui.localization.lString

/** Where to search. Kept visibly apart from the filters below it, which narrow the results. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchScopeTabs(selected: SearchScope, onSelect: (SearchScope) -> Unit) {
    val tokens = rememberGlassChromeTokens()
    SecondaryScrollableTabRow(
        selectedTabIndex = selected.ordinal,
        containerColor = Color.Transparent,
        edgePadding = 8.dp,
        minTabWidth = 56.dp,
        indicator = {
            TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selected.ordinal),
                height = 3.dp,
                color = MaterialTheme.colorScheme.primary
            )
        },
        modifier = Modifier.fillMaxWidth().testTag("search_scope_row")
    ) {
        SearchScope.entries.forEach { scope ->
            val isSelected = scope == selected
            Tab(
                selected = isSelected,
                onClick = { onSelect(scope) },
                selectedContentColor = tokens.primaryInk,
                unselectedContentColor = tokens.mutedInk,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("search_scope_${scope.name.lowercase()}")
            ) {
                Text(
                    text = lString(
                        when (scope) {
                            SearchScope.ALL -> R.string.search_scope_all
                            SearchScope.QURAN -> R.string.search_scope_quran
                            SearchScope.HADITH -> R.string.search_scope_hadith
                            SearchScope.NOTES -> R.string.search_scope_notes
                            SearchScope.TOPICS -> R.string.search_scope_topics
                        }
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                )
            }
        }
    }
}

/** The Filter button and, beside it, everything that is narrowing the results. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchFilterRow(
    filters: UnifiedSearchFilters,
    viewModel: UnifiedSearchViewModel,
    onOpenSheet: () -> Unit
) {
    val count = filters.activeCount
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("search_facets_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterRowPill(
            spokenLabel = if (count > 0) {
                lString(R.string.search_filter_button_count_cd, count)
            } else {
                lString(R.string.search_filters_toggle)
            },
            onClick = onOpenSheet,
            testTag = "search_filter_button",
            active = count > 0
        ) {
            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
            FilterPillText(
                if (count > 0) lString(R.string.search_filter_button_count, count)
                else lString(R.string.search_filter_button)
            )
        }
        filters.selectedJuz?.let {
            RemovableFilterChip(
                label = lString(R.string.search_filter_juz_value, it),
                onRemove = { viewModel.setJuzFilter(null) },
                testTag = "search_active_juz"
            )
        }
        filters.revelationFilter?.let {
            RemovableFilterChip(
                label = lString(revelationLabel(it)),
                onRemove = { viewModel.setRevelationFilter(null) },
                testTag = "search_active_revelation"
            )
        }
        if (filters.memorizationFilter != SearchMemorizationFilter.ALL) {
            RemovableFilterChip(
                label = lString(memorizationLabel(filters.memorizationFilter)),
                onRemove = { viewModel.setMemorizationFilter(SearchMemorizationFilter.ALL) },
                testTag = "search_active_memorization"
            )
        }
        if (filters.hadithCollectionFilter != HadithCollectionFilter.ALL) {
            RemovableFilterChip(
                label = lString(collectionLabel(filters.hadithCollectionFilter)),
                onRemove = { viewModel.setHadithCollectionFilter(HadithCollectionFilter.ALL) },
                testTag = "search_active_collection"
            )
        }
        if (filters.hadithGradeFilter != HadithGradeFilter.ALL) {
            RemovableFilterChip(
                label = lString(gradeLabel(filters.hadithGradeFilter)),
                onRemove = { viewModel.setHadithGradeFilter(HadithGradeFilter.ALL) },
                testTag = "search_active_grade"
            )
        }
        if (filters.hadithOfflineOnly) {
            RemovableFilterChip(
                label = lString(R.string.search_filter_hadith_offline),
                onRemove = viewModel::toggleHadithOfflineOnly,
                testTag = "search_active_offline"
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SearchFilterSheet(
    state: UnifiedSearchUiState,
    viewModel: UnifiedSearchViewModel,
    onDismiss: () -> Unit
) {
    val filters = state.activeFilters
    val quran = state.scope.usesQuranFilters
    val hadith = state.scope.usesHadithFilters
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SquircleShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(modifier = Modifier.fillMaxWidth().testTag("search_filter_sheet")) {
            Text(
                text = lString(R.string.search_filters_toggle),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() }
            )
            // Takes what the title and footer leave, so the footer stays put.
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .testTag("search_filter_sheet_content")
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (quran) {
                    if (hadith) SectionTitle(lString(R.string.search_scope_quran))
                    QuranFilterGroups(filters, viewModel)
                }
                if (hadith) {
                    if (quran) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SectionTitle(lString(R.string.search_scope_hadith))
                    }
                    HadithFilterGroups(filters, viewModel)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // At large font sizes the primary button takes a line of its own.
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = viewModel::clearAllFilters,
                    enabled = filters.hasAnyFilter,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("search_clear_filters_btn")
                ) {
                    Text(lString(R.string.search_filters_clear))
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.widthIn(min = 210.dp).weight(1f).heightIn(min = 48.dp).testTag("search_filter_show")
                ) {
                    val count = state.resultCount
                    Text(
                        text = when (count) {
                            null -> lString(R.string.search_filter_show_results)
                            1 -> lString(R.string.search_filter_show_one_result)
                            else -> lString(R.string.search_filter_show_count, count)
                        },
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun QuranFilterGroups(filters: UnifiedSearchFilters, viewModel: UnifiedSearchViewModel) {
    FilterGroup(lString(R.string.search_filter_group_juz), "search_facet_juz") {
        ChoiceChip(
            text = lString(R.string.hadith_filter_all),
            selected = filters.selectedJuz == null,
            onClick = { viewModel.setJuzFilter(null) },
            testTag = "search_facet_juz_all"
        )
        (1..30).forEach { juz ->
            ChoiceChip(
                text = juz.toString(),
                spokenLabel = lString(R.string.search_filter_juz_value, juz),
                selected = filters.selectedJuz == juz,
                onClick = { viewModel.setJuzFilter(juz) },
                testTag = "search_facet_juz_$juz"
            )
        }
    }
    FilterGroup(lString(R.string.search_filter_group_revealed)) {
        listOf(
            null to "search_facet_revealed_any",
            RevelationType.MECCAN to "search_facet_meccan",
            RevelationType.MEDINAN to "search_facet_medinan"
        ).forEach { (type, tag) ->
            ChoiceChip(
                text = lString(revelationLabel(type)),
                selected = filters.revelationFilter == type,
                onClick = { viewModel.setRevelationFilter(type) },
                testTag = tag
            )
        }
    }
    FilterGroup(lString(R.string.search_filter_group_memorization)) {
        listOf(
            SearchMemorizationFilter.ALL to "search_facet_memorization_any",
            SearchMemorizationFilter.MEMORIZED to "search_facet_memorized",
            SearchMemorizationFilter.LEARNING to "search_facet_learning",
            SearchMemorizationFilter.WEAK_SPOTS to "search_facet_weak_spots"
        ).forEach { (filter, tag) ->
            ChoiceChip(
                text = lString(memorizationLabel(filter)),
                selected = filters.memorizationFilter == filter,
                onClick = { viewModel.setMemorizationFilter(filter) },
                testTag = tag
            )
        }
    }
}

@Composable
private fun HadithFilterGroups(filters: UnifiedSearchFilters, viewModel: UnifiedSearchViewModel) {
    FilterGroup(lString(R.string.hadith_filter_collection_heading)) {
        listOf(
            HadithCollectionFilter.ALL to "search_facet_collection_all",
            HadithCollectionFilter.BUKHARI to "search_facet_bukhari",
            HadithCollectionFilter.MUSLIM to "search_facet_muslim"
        ).forEach { (filter, tag) ->
            ChoiceChip(
                text = lString(collectionLabel(filter)),
                selected = filters.hadithCollectionFilter == filter,
                onClick = { viewModel.setHadithCollectionFilter(filter) },
                testTag = tag
            )
        }
    }
    FilterGroup(lString(R.string.hadith_filter_grade_heading)) {
        listOf(
            HadithGradeFilter.ALL to "search_facet_grade_any",
            HadithGradeFilter.SAHIH to "search_facet_sahih",
            HadithGradeFilter.HASAN to "search_facet_hasan"
        ).forEach { (filter, tag) ->
            ChoiceChip(
                text = lString(gradeLabel(filter)),
                selected = filters.hadithGradeFilter == filter,
                onClick = { viewModel.setHadithGradeFilter(filter) },
                testTag = tag
            )
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = filters.hadithOfflineOnly,
                role = Role.Switch,
                onValueChange = { viewModel.toggleHadithOfflineOnly() }
            )
            .testTag("search_facet_offline"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = lString(R.string.search_filter_hadith_offline),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = filters.hadithOfflineOnly, onCheckedChange = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(heading: String, testTag: String? = null, chips: @Composable () -> Unit) {
    Column(modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier) {
        Text(
            text = heading,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { chips() }
    }
}

@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    spokenLabel: String? = null
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = if (selected) colors.secondaryContainer else Color.Transparent,
        contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
        modifier = Modifier
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .widthIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = if (spokenLabel != null) {
                    Modifier.semantics { contentDescription = spokenLabel }
                } else {
                    Modifier
                }
            )
        }
    }
}
