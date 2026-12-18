package com.example.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.RevelationType
import com.example.data.ScriptStyle
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.hadith.HadithCollectionFilter
import com.example.ui.hadith.HadithGradeFilter
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString

/**
 * Super-Advanced Universal Search & Multi-Facet Filter across Quran (6,236 ayat),
 * Hadith library (direct detail open), Personal Hifz Notes, and Curated Topics.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedSearchScreen(
    viewModel: UnifiedSearchViewModel,
    preferences: ReaderPreferences,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenHadith: (hadithId: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val arabicFont = resolveArabicFontFamily(preferences.arabicFontOption)
    val chipColors = ikhfaFilterChipColors()
    var showJuzPickerSheet by rememberSaveable { mutableStateOf(false) }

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
                            .testTag("unified_search_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = lString(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = lString(R.string.unified_search_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                actions = {
                    if (state.filters.hasAnyFilter) {
                        TextButton(
                            onClick = viewModel::clearAllFilters,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("search_clear_filters_btn")
                        ) {
                            Text(lString(R.string.search_filters_clear_all))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                // Search Input
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    placeholder = {
                        Text(
                            text = lString(R.string.unified_search_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.onQueryChange("") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = lString(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("unified_search_input")
                )

                // Scope Selector Row (All / Quran / Hadith / Notes / Topics)
                val scopes = listOf(
                    SearchScope.ALL to R.string.search_scope_all,
                    SearchScope.QURAN to R.string.search_scope_quran,
                    SearchScope.HADITH to R.string.search_scope_hadith,
                    SearchScope.NOTES to R.string.search_scope_notes,
                    SearchScope.TOPICS to R.string.search_scope_topics
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("search_scope_row")
                ) {
                    items(scopes, key = { it.first.name }) { (scope, labelRes) ->
                        val selected = state.scope == scope
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onScopeSelected(scope) },
                            label = { Text(lString(labelRes), maxLines = 1) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = chipColors,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("search_scope_${scope.name.lowercase()}")
                        )
                    }
                }

                // Multi-Facet Filter Strip (adapts to selected scope)
                if (state.scope != SearchScope.TOPICS) {
                    val showQuranFacets = state.scope == SearchScope.ALL ||
                        state.scope == SearchScope.QURAN ||
                        state.scope == SearchScope.NOTES
                    val showHadithFacets = state.scope == SearchScope.ALL ||
                        state.scope == SearchScope.HADITH

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("search_facets_row")
                    ) {
                        if (showQuranFacets) {
                            item(key = "facet_juz") {
                                val juz = state.filters.selectedJuz
                                FilterChip(
                                    selected = juz != null,
                                    onClick = { showJuzPickerSheet = true },
                                    label = {
                                        Text(
                                            text = if (juz != null) {
                                                lString(R.string.search_filter_juz_value, juz)
                                            } else {
                                                lString(R.string.search_filter_juz_all)
                                            },
                                            maxLines = 1
                                        )
                                    },
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_facet_juz")
                                )
                            }
                            item(key = "facet_meccan") {
                                FilterChip(
                                    selected = state.filters.revelationFilter == RevelationType.MECCAN,
                                    onClick = { viewModel.setRevelationFilter(RevelationType.MECCAN) },
                                    label = { Text(lString(R.string.search_filter_revelation_meccan), maxLines = 1) },
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_facet_meccan")
                                )
                            }
                            item(key = "facet_medinan") {
                                FilterChip(
                                    selected = state.filters.revelationFilter == RevelationType.MEDINAN,
                                    onClick = { viewModel.setRevelationFilter(RevelationType.MEDINAN) },
                                    label = { Text(lString(R.string.search_filter_revelation_medinan), maxLines = 1) },
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_facet_medinan")
                                )
                            }
                            if (state.scope != SearchScope.NOTES) {
                                item(key = "facet_mem_memorized") {
                                    FilterChip(
                                        selected = state.filters.memorizationFilter == SearchMemorizationFilter.MEMORIZED,
                                        onClick = { viewModel.setMemorizationFilter(SearchMemorizationFilter.MEMORIZED) },
                                        label = { Text(lString(R.string.search_filter_mem_memorized), maxLines = 1) },
                                        colors = chipColors,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("search_facet_memorized")
                                    )
                                }
                                item(key = "facet_mem_learning") {
                                    FilterChip(
                                        selected = state.filters.memorizationFilter == SearchMemorizationFilter.LEARNING,
                                        onClick = { viewModel.setMemorizationFilter(SearchMemorizationFilter.LEARNING) },
                                        label = { Text(lString(R.string.search_filter_mem_learning), maxLines = 1) },
                                        colors = chipColors,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("search_facet_learning")
                                    )
                                }
                                item(key = "facet_mem_weak") {
                                    FilterChip(
                                        selected = state.filters.memorizationFilter == SearchMemorizationFilter.WEAK_SPOTS,
                                        onClick = { viewModel.setMemorizationFilter(SearchMemorizationFilter.WEAK_SPOTS) },
                                        label = { Text(lString(R.string.search_filter_mem_weak), maxLines = 1) },
                                        colors = chipColors,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("search_facet_weak_spots")
                                    )
                                }
                            }
                        }

                        if (showHadithFacets) {
                            item(key = "facet_bukhari") {
                                FilterChip(
                                    selected = state.filters.hadithCollectionFilter == HadithCollectionFilter.BUKHARI,
                                    onClick = { viewModel.setHadithCollectionFilter(HadithCollectionFilter.BUKHARI) },
                                    label = { Text(lString(R.string.hadith_filter_bukhari), maxLines = 1) },
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_facet_bukhari")
                                )
                            }
                            item(key = "facet_muslim") {
                                FilterChip(
                                    selected = state.filters.hadithCollectionFilter == HadithCollectionFilter.MUSLIM,
                                    onClick = { viewModel.setHadithCollectionFilter(HadithCollectionFilter.MUSLIM) },
                                    label = { Text(lString(R.string.hadith_filter_muslim), maxLines = 1) },
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_facet_muslim")
                                )
                            }
                            item(key = "facet_sahih") {
                                FilterChip(
                                    selected = state.filters.hadithGradeFilter == HadithGradeFilter.SAHIH,
                                    onClick = { viewModel.setHadithGradeFilter(HadithGradeFilter.SAHIH) },
                                    label = { Text(lString(R.string.hadith_filter_sahih), maxLines = 1) },
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_facet_sahih")
                                )
                            }
                            item(key = "facet_hasan") {
                                FilterChip(
                                    selected = state.filters.hadithGradeFilter == HadithGradeFilter.HASAN,
                                    onClick = { viewModel.setHadithGradeFilter(HadithGradeFilter.HASAN) },
                                    label = { Text(lString(R.string.hadith_filter_hasan), maxLines = 1) },
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_facet_hasan")
                                )
                            }
                            item(key = "facet_offline") {
                                FilterChip(
                                    selected = state.filters.hadithOfflineOnly,
                                    onClick = viewModel::toggleHadithOfflineOnly,
                                    label = { Text(lString(R.string.search_filter_hadith_offline), maxLines = 1) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_facet_offline")
                                )
                            }
                        }
                    }
                }

                if (state.isIndexing) {
                    ExpressiveLoadingBox(
                        caption = lString(R.string.loading_quran),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    val showTopicsMode = state.scope == SearchScope.TOPICS ||
                        (state.query.isBlank() && !state.filters.hasAnyFilter)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("unified_search_results"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = navBarBottom + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (showTopicsMode) {
                            item(key = "topics_header") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CollectionsBookmark,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = lString(R.string.topics_heading),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            items(items = state.topics, key = { "topic_${it.id}" }) { topic ->
                                val isExpanded = state.selectedTopicId == topic.id
                                Surface(
                                    onClick = { viewModel.selectTopic(topic.id) },
                                    shape = MaterialTheme.shapes.large,
                                    color = if (isExpanded) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("topic_card_${topic.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = topic.localizedTitle(language),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = topic.localizedSubtitle(language),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = lString(R.string.surah_ayah_count, topic.verses.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        if (isExpanded && state.topicPreviewHits.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            state.topicPreviewHits.forEach { hit ->
                                                QuranHitCard(
                                                    hit = hit,
                                                    arabicFont = arabicFont,
                                                    scriptStyle = preferences.scriptStyle,
                                                    onRead = { onOpenReader(hit.surah, hit.ayah) },
                                                    onRecite = { onOpenRecite(hit.surah, hit.ayah, hit.ayah) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            if (state.query.isBlank() && state.filters.hasAnyFilter) {
                                item(key = "facet_browse_banner") {
                                    Text(
                                        text = lString(R.string.search_facet_browse_hint),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            val totalHits = state.quranHits.size + state.hadithHits.size + state.noteHits.size
                            if (!state.isSearching && totalHits == 0) {
                                item(key = "no_hits") {
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = lString(R.string.empty_search_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = lString(R.string.unified_search_empty_hint),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            if (state.filters.hasAnyFilter) {
                                                OutlinedButton(
                                                    onClick = viewModel::clearAllFilters,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Text(lString(R.string.search_filters_clear_all))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.quranHits.isNotEmpty()) {
                                item(key = "hdr_quran") {
                                    Text(
                                        text = "${lString(R.string.search_scope_quran)} (${state.quranHits.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                items(
                                    items = state.quranHits,
                                    key = { "qh_${it.surah}_${it.ayah}" }
                                ) { hit ->
                                    QuranHitCard(
                                        hit = hit,
                                        arabicFont = arabicFont,
                                        scriptStyle = preferences.scriptStyle,
                                        onRead = { onOpenReader(hit.surah, hit.ayah) },
                                        onRecite = { onOpenRecite(hit.surah, hit.ayah, hit.ayah) }
                                    )
                                }
                            }

                            if (state.hadithHits.isNotEmpty()) {
                                item(key = "hdr_hadith") {
                                    Text(
                                        text = "${lString(R.string.search_scope_hadith)} (${state.hadithHits.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                items(
                                    items = state.hadithHits,
                                    key = { "hh_${it.id}" }
                                ) { h ->
                                    Surface(
                                        onClick = { onOpenHadith(h.id) },
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("search_hadith_hit_${h.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.AutoStories,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = h.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = lString(R.string.search_hadith_open_detail_hint),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (h.grade.isNotBlank() || h.attribution.isNotBlank()) {
                                                Text(
                                                    text = listOf(h.attribution, h.grade).filter { it.isNotBlank() }.joinToString(" · "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (h.translationSnippet.isNotBlank()) {
                                                Text(
                                                    text = h.translationSnippet,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.noteHits.isNotEmpty()) {
                                item(key = "hdr_notes") {
                                    Text(
                                        text = "${lString(R.string.search_scope_notes)} (${state.noteHits.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                items(
                                    items = state.noteHits,
                                    key = { "nh_${it.surah}_${it.ayah}" }
                                ) { n ->
                                    Surface(
                                        onClick = { onOpenReader(n.surah, n.ayah) },
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.StickyNote2,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "${n.surahName} ${n.surah}:${n.ayah}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                            Text(
                                                text = n.noteText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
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

    if (showJuzPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showJuzPickerSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = lString(R.string.search_filter_juz_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = state.filters.selectedJuz == null,
                        onClick = {
                            viewModel.setJuzFilter(null)
                            showJuzPickerSheet = false
                        },
                        label = { Text(lString(R.string.search_filter_juz_all)) },
                        colors = chipColors,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    (1..30).forEach { juz ->
                        FilterChip(
                            selected = state.filters.selectedJuz == juz,
                            onClick = {
                                viewModel.setJuzFilter(juz)
                                showJuzPickerSheet = false
                            },
                            label = { Text(lString(R.string.search_filter_juz_value, juz)) },
                            colors = chipColors,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranHitCard(
    hit: QuranSearchHit,
    arabicFont: androidx.compose.ui.text.font.FontFamily,
    scriptStyle: ScriptStyle,
    onRead: () -> Unit,
    onRecite: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${hit.surahName} · ${hit.surah}:${hit.ayah}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = lString(R.string.search_filter_juz_value, hit.juz),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = QuranScriptFormatter.format(hit.arabicText, scriptStyle),
                    fontFamily = arabicFont,
                    fontSize = 22.sp,
                    lineHeight = 40.sp,
                    textAlign = TextAlign.Right,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!hit.translationText.isNullOrBlank()) {
                Text(
                    text = hit.translationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRead,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.nav_read),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onRecite,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.reader_recite_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
