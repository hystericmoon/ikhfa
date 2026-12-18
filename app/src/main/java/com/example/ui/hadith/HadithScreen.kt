package com.example.ui.hadith

import android.content.Intent
import android.net.Uri
import com.example.ui.LocalBottomDockClearance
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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.AppLanguage
import com.example.data.HadithCategory
import com.example.data.HadithDetail
import com.example.data.HadithRepository
import com.example.data.HadithSummary
import com.example.data.ReaderPreferences
import com.example.recognition.RecognitionEngine
import com.example.ui.components.ExpressiveConnectedToggleGroup
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.ExpressiveToggleOption
import com.example.ui.components.HadithHubTab
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HadithScreen(
    viewModel: HadithViewModel,
    preferences: ReaderPreferences,
    recognitionEngineFactory: () -> RecognitionEngine,
    activeTab: HadithHubTab = HadithHubTab.LIBRARY,
    onSelectTab: (HadithHubTab) -> Unit = {},
    initialHadithId: String? = null,
    onInitialHadithConsumed: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    var activeHifzHadith by remember { mutableStateOf<HadithDetail?>(null) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showTopicSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(language) {
        viewModel.onLanguageChanged(language)
    }

    LaunchedEffect(initialHadithId) {
        if (!initialHadithId.isNullOrBlank()) {
            viewModel.openHadith(initialHadithId)
            onInitialHadithConsumed()
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == HadithHubTab.SAVED) {
            viewModel.setBookmarkedOnly(true)
        } else if (activeTab == HadithHubTab.LIBRARY && state.showBookmarkedOnly) {
            viewModel.setBookmarkedOnly(false)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hadith_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = lString(R.string.hub_back_to_home_cd)
                            )
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = lString(R.string.hadith_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = lString(R.string.hadith_source_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (activeTab == HadithHubTab.SAVED) {
                                onSelectTab(HadithHubTab.LIBRARY)
                            } else {
                                onSelectTab(HadithHubTab.SAVED)
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_bookmark_filter_btn")
                    ) {
                        Icon(
                            imageVector = if (state.showBookmarkedOnly) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = lString(R.string.hadith_bookmarks_only),
                            tint = if (state.showBookmarkedOnly) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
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
            if (activeTab == HadithHubTab.TOPICS) {
                val bottomDockClearance = LocalBottomDockClearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .testTag("hadith_topics_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = bottomDockClearance + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "topics_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = lString(R.string.hadith_topics_tab_heading),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = lString(R.string.hadith_topics_tab_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item(key = "topic_starter_card") {
                        val selected = state.selectedCategoryId == HadithRepository.CATEGORY_STARTER
                        Surface(
                            onClick = {
                                viewModel.selectCategory(HadithRepository.CATEGORY_STARTER)
                                onSelectTab(HadithHubTab.LIBRARY)
                            },
                            shape = MaterialTheme.shapes.large,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lString(R.string.hadith_category_starter),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Outlined.CloudDone,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    items(items = state.categories, key = { "topic_root_${it.id}" }) { cat ->
                        val selected = state.selectedCategoryId == cat.id
                        val subs = state.allCategories.filter { it.parentId == cat.id }
                        Surface(
                            onClick = {
                                viewModel.selectCategory(cat.id)
                                onSelectTab(HadithHubTab.LIBRARY)
                            },
                            shape = MaterialTheme.shapes.large,
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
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
                                        text = cat.localizedTitle(language),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${cat.hadeethsCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (subs.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        subs.take(6).forEach { sub ->
                                            FilterChip(
                                                selected = state.selectedSubcategoryId == sub.id,
                                                onClick = {
                                                    viewModel.selectCategory(cat.id)
                                                    viewModel.selectSubcategory(sub.id)
                                                    onSelectTab(HadithHubTab.LIBRARY)
                                                },
                                                label = {
                                                    Text(
                                                        text = sub.localizedTitle(language),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = ikhfaFilterChipColors(),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                // Search field + Filter button row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = { Text(lString(R.string.hadith_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = lString(R.string.action_close))
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hadith_search_input")
                    )

                    BadgedBox(
                        badge = {
                            if (state.activeFilterCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Text(state.activeFilterCount.toString())
                                }
                            }
                        }
                    ) {
                        FilledTonalIconButton(
                            onClick = { showFilterSheet = true },
                            colors = if (state.activeFilterCount > 0) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hadith_filter_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = lString(R.string.hadith_filter_button_cd)
                            )
                        }
                    }
                }

                // Clean single horizontal strip for Starter + root categories
                val chipColors = ikhfaFilterChipColors()
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "cat_starter") {
                        val selected = state.selectedCategoryId == HadithRepository.CATEGORY_STARTER
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectCategory(HadithRepository.CATEGORY_STARTER) },
                            label = { Text(lString(R.string.hadith_category_starter)) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = chipColors,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                    items(state.categories, key = { it.id }) { cat ->
                        val selected = state.selectedCategoryId == cat.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectCategory(cat.id) },
                            label = { Text("${cat.localizedTitle(language)} (${cat.hadeethsCount})") },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = chipColors,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                // Compact Subcategory / Topic picker (shown only when selected root has subcategories)
                val subcategories = state.subcategoriesForSelectedRoot
                if (subcategories.isNotEmpty()) {
                    val selectedSub = state.selectedSubcategory
                    val topicLabel = selectedSub?.let { sub ->
                        "${sub.localizedTitle(language)} (${sub.hadeethsCount})"
                    } ?: lString(R.string.hadith_topic_all)

                    Surface(
                        onClick = { showTopicSheet = true },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selectedSub != null) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selectedSub != null) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_subcategory_picker")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = if (selectedSub != null) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${lString(R.string.hadith_topic_picker_label)}: $topicLabel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selectedSub != null) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = lString(R.string.hadith_topic_sheet_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                when {
                    state.isLoadingList -> {
                        ExpressiveLoadingBox(
                            caption = lString(R.string.hadith_loading),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }

                    state.listError != null && state.filteredHadiths.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = lString(R.string.hadith_offline_error),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = { viewModel.selectSubcategory(state.selectedSubcategoryId) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(lString(R.string.action_retry))
                                }
                            }
                        }
                    }

                    state.filteredHadiths.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (state.activeFilterCount > 0) {
                                        lString(R.string.hadith_no_filter_matches)
                                    } else {
                                        lString(R.string.hadith_empty_state)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (state.activeFilterCount > 0) {
                                    OutlinedButton(
                                        onClick = viewModel::resetFilters,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("hadith_reset_filters_btn")
                                    ) {
                                        Text(lString(R.string.hadith_filter_reset))
                                    }
                                }
                                if (state.hasMorePages && state.selectedCategoryId != HadithRepository.CATEGORY_STARTER) {
                                    TextButton(
                                        onClick = viewModel::loadMoreHadiths,
                                        enabled = !state.isLoadingMore,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("hadith_load_more_btn")
                                    ) {
                                        Text(
                                            if (state.isLoadingMore) {
                                                lString(R.string.hadith_loading_more)
                                            } else {
                                                lString(R.string.hadith_load_more)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val bottomDockClearance = LocalBottomDockClearance.current
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("hadith_list"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = bottomDockClearance + 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.filteredHadiths, key = { it.id }) { summary ->
                                HadithListCard(
                                    summary = summary,
                                    isBookmarked = summary.id in state.bookmarkedIds,
                                    onOpen = { viewModel.openHadith(summary.id) },
                                    onToggleBookmark = { viewModel.toggleBookmark(summary.id) }
                                )
                            }

                            if (state.hasMorePages && state.selectedCategoryId != HadithRepository.CATEGORY_STARTER) {
                                item(key = "hadith_load_more") {
                                    OutlinedButton(
                                        onClick = viewModel::loadMoreHadiths,
                                        enabled = !state.isLoadingMore,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("hadith_load_more_btn")
                                    ) {
                                        if (state.isLoadingMore) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(lString(R.string.hadith_loading_more))
                                        } else {
                                            Text(lString(R.string.hadith_load_more))
                                        }
                                    }
                                }
                            }

                            item(key = "hadith_attribution_footer") {
                                Text(
                                    text = lString(R.string.hadith_attribution_footer),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTopicSheet && state.subcategoriesForSelectedRoot.isNotEmpty()) {
        HadithSubcategoryPickerSheet(
            subcategories = state.subcategoriesForSelectedRoot,
            selectedSubcategoryId = state.selectedSubcategoryId,
            language = language,
            onSelect = { subId ->
                showTopicSheet = false
                viewModel.selectSubcategory(subId)
            },
            onDismiss = { showTopicSheet = false }
        )
    }

    if (showFilterSheet) {
        HadithFilterBottomSheet(
            showOfflineOnly = state.showOfflineOnly,
            showBookmarkedOnly = state.showBookmarkedOnly,
            collectionFilter = state.collectionFilter,
            gradeFilter = state.gradeFilter,
            activeFilterCount = state.activeFilterCount,
            onToggleOfflineOnly = viewModel::toggleOfflineOnly,
            onToggleBookmarkedOnly = viewModel::toggleBookmarkedOnly,
            onSelectCollection = viewModel::setCollectionFilter,
            onSelectGrade = viewModel::setGradeFilter,
            onReset = viewModel::resetFilters,
            onDismiss = { showFilterSheet = false }
        )
    }

    if (state.isLoadingDetail) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeHadithDetail,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            ExpressiveLoadingBox(
                caption = lString(R.string.hadith_loading),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }
    }

    state.selectedDetail?.let { detail ->
        HadithDetailSheet(
            detail = detail,
            isBookmarked = detail.id in state.bookmarkedIds,
            preferences = preferences,
            onToggleBookmark = { viewModel.toggleBookmark(detail.id) },
            onMemorizeHadith = {
                activeHifzHadith = detail
                viewModel.closeHadithDetail()
            },
            onDismiss = viewModel::closeHadithDetail
        )
    }

    activeHifzHadith?.let { detail ->
        HadithHifzSheet(
            hadith = detail,
            preferences = preferences,
            recognitionEngineFactory = recognitionEngineFactory,
            onDismiss = { activeHifzHadith = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HadithSubcategoryPickerSheet(
    subcategories: List<HadithCategory>,
    selectedSubcategoryId: String?,
    language: AppLanguage,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(bottom = 20.dp)
                .testTag("hadith_subcategory_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = lString(R.string.hadith_topic_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "topic_all") {
                    TopicOptionRow(
                        title = lString(R.string.hadith_topic_all),
                        count = null,
                        selected = selectedSubcategoryId == null,
                        onClick = { onSelect(null) },
                        modifier = Modifier.testTag("hadith_topic_option_all")
                    )
                }
                items(subcategories, key = { it.id }) { sub ->
                    TopicOptionRow(
                        title = sub.localizedTitle(language),
                        count = sub.hadeethsCount,
                        selected = selectedSubcategoryId == sub.id,
                        onClick = { onSelect(sub.id) },
                        modifier = Modifier.testTag("hadith_topic_option_${sub.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicOptionRow(
    title: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (count != null) "$title ($count)" else title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HadithFilterBottomSheet(
    showOfflineOnly: Boolean,
    showBookmarkedOnly: Boolean,
    collectionFilter: HadithCollectionFilter,
    gradeFilter: HadithGradeFilter,
    activeFilterCount: Int,
    onToggleOfflineOnly: () -> Unit,
    onToggleBookmarkedOnly: () -> Unit,
    onSelectCollection: (HadithCollectionFilter) -> Unit,
    onSelectGrade: (HadithGradeFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val collectionOptions = listOf(
        ExpressiveToggleOption(
            value = HadithCollectionFilter.ALL,
            label = lString(R.string.hadith_filter_all),
            testTag = "hadith_filter_col_all"
        ),
        ExpressiveToggleOption(
            value = HadithCollectionFilter.BUKHARI,
            label = lString(R.string.hadith_filter_bukhari),
            testTag = "hadith_filter_col_bukhari"
        ),
        ExpressiveToggleOption(
            value = HadithCollectionFilter.MUSLIM,
            label = lString(R.string.hadith_filter_muslim),
            testTag = "hadith_filter_col_muslim"
        )
    )
    val gradeOptions = listOf(
        ExpressiveToggleOption(
            value = HadithGradeFilter.ALL,
            label = lString(R.string.hadith_filter_all),
            testTag = "hadith_filter_grade_all"
        ),
        ExpressiveToggleOption(
            value = HadithGradeFilter.SAHIH,
            label = lString(R.string.hadith_filter_sahih),
            testTag = "hadith_filter_grade_sahih"
        ),
        ExpressiveToggleOption(
            value = HadithGradeFilter.HASAN,
            label = lString(R.string.hadith_filter_hasan),
            testTag = "hadith_filter_grade_hasan"
        )
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .testTag("hadith_filter_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lString(R.string.hadith_filter_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onReset,
                    enabled = activeFilterCount > 0,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("hadith_filter_reset_btn")
                ) {
                    Text(lString(R.string.hadith_filter_reset))
                }
            }

            // Offline / Cached only toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = lString(R.string.hadith_filter_offline_only),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lString(R.string.hadith_filter_offline_only_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = showOfflineOnly,
                    onCheckedChange = { onToggleOfflineOnly() },
                    modifier = Modifier.testTag("hadith_filter_offline_switch")
                )
            }

            // Bookmarked only toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = lString(R.string.hadith_filter_bookmarked_only),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lString(R.string.hadith_filter_bookmarked_only_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = showBookmarkedOnly,
                    onCheckedChange = { onToggleBookmarkedOnly() },
                    modifier = Modifier.testTag("hadith_filter_bookmarked_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Collection filter (Bukhari / Muslim)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = lString(R.string.hadith_filter_collection_heading),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ExpressiveConnectedToggleGroup(
                    options = collectionOptions,
                    selected = collectionFilter,
                    onSelect = onSelectCollection
                )
            }

            // Grade filter (Sahih / Hasan)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = lString(R.string.hadith_filter_grade_heading),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ExpressiveConnectedToggleGroup(
                    options = gradeOptions,
                    selected = gradeFilter,
                    onSelect = onSelectGrade
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Text(lString(R.string.action_done))
            }
        }
    }
}

@Composable
private fun HadithListCard(
    summary: HadithSummary,
    isBookmarked: Boolean,
    onOpen: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    Surface(
        onClick = onOpen,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadith_card_${summary.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = remember(summary.grade, summary.attribution) {
                    listOfNotNull(
                        summary.grade.takeIf { it.isNotBlank() },
                        summary.attribution.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (summary.isOfflineCached) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (metaParts.isNotEmpty()) {
                                "${lString(R.string.hadith_offline_ready)} · $metaParts"
                            } else {
                                lString(R.string.hadith_offline_ready)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = metaParts.ifEmpty { "HadeethEnc.com" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = lString(R.string.hadith_bookmark_cd),
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HadithDetailSheet(
    detail: HadithDetail,
    isBookmarked: Boolean,
    preferences: ReaderPreferences,
    onToggleBookmark: () -> Unit,
    onMemorizeHadith: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
                Text(
                    text = detail.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleBookmark, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = lString(R.string.hadith_bookmark_cd),
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Grade + Attribution pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (detail.grade.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = detail.grade,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (detail.attribution.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = detail.attribution,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Unmodified Arabic Hadith Text (RTL)
            if (detail.arabicText.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = detail.arabicText,
                            fontFamily = arabicFontFamily,
                            fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(20f, 34f).sp,
                            lineHeight = (preferences.arabicFontSizeSp * 1.65f).coerceIn(34f, 58f).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                localeList = LocaleList("ar")
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    }
                }
            }

            // Unmodified Localized Translation (LTR)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = detail.translationText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = preferences.translationFontSizeSp.sp,
                        lineHeight = (preferences.translationFontSizeSp * 1.55f).sp,
                        localeList = LocaleList(detail.languageCode)
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Primary CTA: Memorize Hadith with Ikhfa Hide-and-Recite!
            if (detail.arabicText.isNotBlank()) {
                Button(
                    onClick = onMemorizeHadith,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("hadith_memorize_btn")
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(lString(R.string.hadith_memorize_btn))
                }
            }

            // Simplified Explanation (Sharh)
            if (detail.explanation.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = lString(R.string.hadith_explanation_heading),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = detail.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Key Benefits (Hints)
            if (detail.hints.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = lString(R.string.hadith_benefits_heading),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                detail.hints.forEach { hint ->
                    Text(
                        text = "• $hint",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Vocabulary meanings
            if (detail.wordsMeanings.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = lString(R.string.hadith_vocabulary_heading),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                detail.wordsMeanings.forEach { wm ->
                    Text(
                        text = "${wm.word}: ${wm.meaning}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lString(R.string.hadith_source_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(detail.sourceUrl)))
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("HadeethEnc.com")
                }
            }
        }
    }
}
