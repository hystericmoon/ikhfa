package com.example.ui.hadith

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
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
import com.example.data.HadithDetail
import com.example.data.HadithRepository
import com.example.data.HadithSummary
import com.example.data.ReaderPreferences
import com.example.recognition.RecognitionEngine
import com.example.ui.LocalBottomDockClearance
import com.example.ui.components.ExpressiveConnectedToggleGroup
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.ExpressiveToggleOption
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassHeaderOrbButton
import com.example.ui.components.GlassInnerOrbButton
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassScreenCanvas
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.HadithHubTab
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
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

    val sheetFilterCount = remember(state.showOfflineOnly, state.collectionFilter, state.gradeFilter) {
        (if (state.showOfflineOnly) 1 else 0) +
            (if (state.collectionFilter != HadithCollectionFilter.ALL) 1 else 0) +
            (if (state.gradeFilter != HadithGradeFilter.ALL) 1 else 0)
    }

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

    GlassScreenCanvas { backdrop, tokens ->
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                GlassTopBar(
                    title = lString(R.string.hadith_title),
                    subtitle = lString(R.string.hadith_source_subtitle),
                    onNavigateBack = onNavigateBack,
                    backContentDescription = lString(R.string.hub_back_to_home_cd),
                    backTestTag = "hadith_back_btn",
                    backdrop = backdrop,
                    tokens = tokens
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
                            top = 12.dp,
                            bottom = bottomDockClearance + 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "topics_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = lString(R.string.hadith_topics_tab_heading),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.primaryInk
                                )
                                Text(
                                    text = lString(R.string.hadith_topics_tab_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedInk
                                )
                            }
                        }

                        item(key = "topic_starter_card") {
                            val selected = state.selectedCategoryId == HadithRepository.CATEGORY_STARTER
                            GlassCard(
                                cornerRadius = 26.dp,
                                accentTint = if (selected) MaterialTheme.colorScheme.primary else null,
                                borderTint = if (selected) tokens.activeBorder else null,
                                onClick = {
                                    viewModel.selectCategory(HadithRepository.CATEGORY_STARTER)
                                    onSelectTab(HadithHubTab.LIBRARY)
                                },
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
                                        color = tokens.cardPrimaryInk
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.CloudDone,
                                        contentDescription = null,
                                        tint = tokens.accentInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        items(items = state.categories, key = { "topic_root_${it.id}" }) { cat ->
                            val selected = state.selectedCategoryId == cat.id
                            val subs = state.allCategories.filter { it.parentId == cat.id }
                            GlassCard(
                                cornerRadius = 26.dp,
                                accentTint = if (selected) MaterialTheme.colorScheme.secondary else null,
                                borderTint = if (selected) tokens.activeBorder else null,
                                onClick = {
                                    viewModel.selectCategory(cat.id)
                                    onSelectTab(HadithHubTab.LIBRARY)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cat.localizedTitle(language),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.cardPrimaryInk,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        GlassPillBadge(
                                            text = "${cat.hadeethsCount}",
                                            highlighted = selected
                                        )
                                    }
                                    if (subs.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            subs.forEach { sub ->
                                                GlassPillButton(
                                                    text = sub.localizedTitle(language),
                                                    selected = state.selectedSubcategoryId == sub.id,
                                                    onClick = {
                                                        viewModel.selectCategoryAndSubcategory(cat.id, sub.id)
                                                        onSelectTab(HadithHubTab.LIBRARY)
                                                    }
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
                    // Optical-glass search bar + CRYSTAL circular filter orb
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassSearchBar(
                            query = state.searchQuery,
                            onQueryChange = viewModel::onSearchQueryChange,
                            placeholder = lString(R.string.hadith_search_hint),
                            clearContentDescription = lString(R.string.action_close),
                            inputTestTag = "hadith_search_input",
                            backdrop = backdrop,
                            modifier = Modifier.weight(1f)
                        )

                        BadgedBox(
                            badge = {
                                if (sheetFilterCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text(sheetFilterCount.toString())
                                    }
                                }
                            }
                        ) {
                            GlassHeaderOrbButton(
                                icon = Icons.Filled.Tune,
                                contentDescription = lString(R.string.hadith_filter_button_cd),
                                onClick = { showFilterSheet = true },
                                orbSize = 46.dp,
                                iconSize = 21.dp,
                                iconTint = if (sheetFilterCount > 0) tokens.accentInk else tokens.cardPrimaryInk,
                                accentTint = if (sheetFilterCount > 0) MaterialTheme.colorScheme.primary else null,
                                backdrop = backdrop,
                                testTag = "hadith_filter_btn"
                            )
                        }
                    }

                    // Clean single horizontal strip for Starter + root categories.
                    // Saved lists every category, so category chips would have no effect there.
                    if (!state.showBookmarkedOnly) LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "cat_starter") {
                            val selected = state.selectedCategoryId == HadithRepository.CATEGORY_STARTER
                            GlassPillButton(
                                text = lString(R.string.hadith_category_starter),
                                leadingIcon = if (selected) Icons.Filled.Check else null,
                                selected = selected,
                                onClick = { viewModel.selectCategory(HadithRepository.CATEGORY_STARTER) }
                            )
                        }
                        items(state.categories, key = { it.id }) { cat ->
                            val selected = state.selectedCategoryId == cat.id
                            GlassPillButton(
                                text = "${cat.localizedTitle(language)} (${cat.hadeethsCount})",
                                leadingIcon = if (selected) Icons.Filled.Check else null,
                                selected = selected,
                                onClick = { viewModel.selectCategory(cat.id) }
                            )
                        }
                    }

                    // Dismissible active-topic pill when filtered from Topics tab
                    state.selectedSubcategory?.takeIf { !state.showBookmarkedOnly }?.let { selectedSub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassPillButton(
                                text = "${selectedSub.localizedTitle(language)} (${selectedSub.hadeethsCount})",
                                leadingIcon = Icons.Filled.Close,
                                selected = true,
                                onClick = { viewModel.selectSubcategory(null) },
                                testTag = "hadith_active_topic_chip"
                            )
                        }
                    }

                    val canLoadMore = !state.showBookmarkedOnly &&
                        state.hasMorePages &&
                        state.selectedCategoryId != HadithRepository.CATEGORY_STARTER

                    when {
                        state.isLoadingList && !state.showBookmarkedOnly -> {
                            ExpressiveLoadingBox(
                                caption = lString(R.string.hadith_loading),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }

                        !state.showBookmarkedOnly && state.listError != null && state.filteredHadiths.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = lString(R.string.hadith_offline_error),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.cardMutedInk,
                                            textAlign = TextAlign.Center
                                        )
                                        GlassPillButton(
                                            text = lString(R.string.action_retry),
                                            selected = true,
                                            onClick = { viewModel.selectSubcategory(state.selectedSubcategoryId) }
                                        )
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
                                GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = if (sheetFilterCount > 0) {
                                                lString(R.string.hadith_no_filter_matches)
                                            } else {
                                                lString(R.string.hadith_empty_state)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.cardMutedInk,
                                            textAlign = TextAlign.Center
                                        )
                                        if (sheetFilterCount > 0) {
                                            GlassPillButton(
                                                text = lString(R.string.hadith_filter_reset),
                                                selected = true,
                                                onClick = { viewModel.resetFilters(preserveBookmarked = activeTab == HadithHubTab.SAVED) },
                                                testTag = "hadith_reset_filters_btn"
                                            )
                                        }
                                        if (canLoadMore) {
                                            GlassPillButton(
                                                text = if (state.isLoadingMore) {
                                                    lString(R.string.hadith_loading_more)
                                                } else {
                                                    lString(R.string.hadith_load_more)
                                                },
                                                enabled = !state.isLoadingMore,
                                                onClick = viewModel::loadMoreHadiths,
                                                testTag = "hadith_load_more_btn"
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

                                if (canLoadMore) {
                                    item(key = "hadith_load_more") {
                                        GlassPillButton(
                                            text = if (state.isLoadingMore) {
                                                lString(R.string.hadith_loading_more)
                                            } else {
                                                lString(R.string.hadith_load_more)
                                            },
                                            enabled = !state.isLoadingMore,
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                                            onClick = viewModel::loadMoreHadiths,
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "hadith_load_more_btn"
                                        )
                                    }
                                }

                                item(key = "hadith_attribution_footer") {
                                    Text(
                                        text = lString(R.string.hadith_attribution_footer),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.mutedInk,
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

        if (showFilterSheet) {
            HadithFilterBottomSheet(
                showOfflineOnly = state.showOfflineOnly,
                collectionFilter = state.collectionFilter,
                gradeFilter = state.gradeFilter,
                activeFilterCount = sheetFilterCount,
                onToggleOfflineOnly = viewModel::toggleOfflineOnly,
                onSelectCollection = viewModel::setCollectionFilter,
                onSelectGrade = viewModel::setGradeFilter,
                onReset = { viewModel.resetFilters(preserveBookmarked = activeTab == HadithHubTab.SAVED) },
                onDismiss = { showFilterSheet = false }
            )
        }

        if (state.isLoadingDetail || state.detailError != null) {
            ModalBottomSheet(
                onDismissRequest = viewModel::closeHadithDetail,
                shape = SquircleShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                if (state.isLoadingDetail) {
                    ExpressiveLoadingBox(
                        caption = lString(R.string.hadith_loading),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .navigationBarsPadding()
                            .padding(bottom = 24.dp)
                            .testTag("hadith_detail_error"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = lString(R.string.hadith_detail_error),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        GlassPillButton(
                            text = lString(R.string.action_retry),
                            selected = true,
                            onClick = { state.failedDetailId?.let(viewModel::openHadith) },
                            testTag = "hadith_detail_retry_btn"
                        )
                    }
                }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HadithFilterBottomSheet(
    showOfflineOnly: Boolean,
    collectionFilter: HadithCollectionFilter,
    gradeFilter: HadithGradeFilter,
    activeFilterCount: Int,
    onToggleOfflineOnly: () -> Unit,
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
        shape = SquircleShape(28.dp),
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                GlassPillButton(
                    text = lString(R.string.hadith_filter_reset),
                    enabled = activeFilterCount > 0,
                    onClick = onReset,
                    testTag = "hadith_filter_reset_btn"
                )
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

            GlassPillButton(
                text = lString(R.string.action_done),
                emphasized = true,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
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
    val tokens = rememberGlassChromeTokens()
    GlassCard(
        cornerRadius = 24.dp,
        onClick = onOpen,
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
                // A blank title marks a saved hadith whose content isn't on this device
                val isUnavailable = summary.title.isBlank()
                Text(
                    text = if (isUnavailable) {
                        lString(R.string.hadith_saved_unavailable_title, summary.id)
                    } else {
                        summary.title
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.cardPrimaryInk,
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
                            tint = tokens.accentInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (metaParts.isNotEmpty()) {
                                "${lString(R.string.hadith_offline_ready)} · $metaParts"
                            } else {
                                lString(R.string.hadith_offline_ready)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.accentInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = if (isUnavailable) {
                                lString(R.string.hadith_saved_unavailable_subtitle)
                            } else {
                                metaParts.ifEmpty { "HadeethEnc.com" }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.cardMutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            GlassInnerOrbButton(
                icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                contentDescription = lString(R.string.hadith_bookmark_cd),
                active = isBookmarked,
                onClick = onToggleBookmark,
                orbSize = 40.dp,
                iconSize = 19.dp
            )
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
    val tokens = rememberGlassChromeTokens()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SquircleShape(28.dp),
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                GlassInnerOrbButton(
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = lString(R.string.hadith_bookmark_cd),
                    active = isBookmarked,
                    onClick = onToggleBookmark,
                    orbSize = 40.dp,
                    iconSize = 19.dp
                )
            }

            // Grade + Attribution pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (detail.grade.isNotBlank()) {
                    GlassPillBadge(text = detail.grade, highlighted = true)
                }
                if (detail.attribution.isNotBlank()) {
                    GlassPillBadge(text = detail.attribution)
                }
            }

            // Unmodified Arabic Hadith Text (RTL)
            if (detail.arabicText.isNotBlank()) {
                Surface(
                    shape = SquircleShape(22.dp),
                    color = tokens.pillFill,
                    border = BorderStroke(0.9.dp, tokens.pillBorder),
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
                GlassPillButton(
                    text = lString(R.string.hadith_memorize_btn),
                    leadingIcon = Icons.Filled.Mic,
                    emphasized = true,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    onClick = onMemorizeHadith,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "hadith_memorize_btn"
                )
            }

            // Simplified Explanation (Sharh)
            if (detail.explanation.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = lString(R.string.hadith_explanation_heading),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                GlassPillButton(
                    text = "HadeethEnc.com",
                    leadingIcon = Icons.Outlined.OpenInNew,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(detail.sourceUrl)))
                        }
                    }
                )
            }
        }
    }
}
