package com.example.ui.hadith

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HadithCategory
import com.example.data.HadithRepository
import com.example.data.HadithSummary
import com.example.ui.components.HadithHubTab
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChip
import com.example.ui.room.RoomContentTop
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GroupPlace
import com.example.ui.glass.glass
import com.example.ui.glass.groupPlace
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomMark
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

private val ListPadding = PaddingValues(start = 16.dp, end = 16.dp, top = RoomContentTop, bottom = 28.dp)

/** Essentials, or with [saved] the bookmarked hadith of every topic. */
@Composable
internal fun HadithList(
    state: HadithUiState,
    viewModel: HadithViewModel,
    saved: Boolean,
    onSelectTab: (HadithHubTab) -> Unit
) {
    val language = LocalAppLanguage.current
    // Filtered here for this tab: a swipe shows Essentials and Saved side by side.
    val items = remember(state, saved) { state.copy(showBookmarkedOnly = saved).filteredHadiths }
    val starter = state.selectedCategoryId == HadithRepository.CATEGORY_STARTER
    val category = state.allCategories.firstOrNull { it.id == state.selectedCategoryId }
        ?: state.categories.firstOrNull { it.id == state.selectedCategoryId }
    val canLoadMore = !saved && state.hasMorePages && !starter
    val filtered = state.sheetFilterCount > 0 || state.searchQuery.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(if (saved) "hadith_saved_list" else "hadith_list"),
        contentPadding = ListPadding
    ) {
        // Essentials always opens with its topic; Saved only has a card while filters are on.
        val shownCategory = category.takeIf { !starter }
        if (!saved || state.sheetFilterCount > 0) {
            item(key = "topic") {
                GlassCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(20.dp, 12.dp)) {
                    if (!saved) {
                        // The chip below names the picked topic.
                        val picked = state.selectedSubcategory != null || shownCategory != null
                        TopicHeading(
                            lString(if (picked) R.string.hadith_topic_picker_label else R.string.hadith_category_starter),
                            lString(R.string.hadithroom_change_topic)
                        ) { onSelectTab(HadithHubTab.TOPICS) }
                    }
                    ActiveChips(state, viewModel, saved, shownCategory)
                }
            }
        }

        when {
            state.isLoadingList && !saved -> item(key = "loading") {
                RoomLoading(Modifier.fillParentMaxHeight(0.6f), label = lString(R.string.hadith_loading))
            }
            !saved && state.listError != null && items.isEmpty() -> item(key = "error") {
                EmptyBlock(lString(R.string.hadithroom_error_title), lString(R.string.hadith_offline_error)) {
                    RoomButton(
                        lString(R.string.action_retry),
                        { viewModel.selectSubcategory(state.selectedSubcategoryId) },
                        Modifier.fillMaxWidth().testTag("hadith_retry_btn")
                    )
                }
            }
            items.isEmpty() -> item(key = "empty") {
                val (title, message) = when {
                    state.sheetFilterCount > 0 ->
                        R.string.hadith_no_filter_matches to R.string.hadithroom_empty_filters_hint
                    state.searchQuery.isNotBlank() ->
                        R.string.hadith_empty_state to R.string.hadithroom_empty_search_hint
                    saved -> R.string.hadithroom_saved_empty to R.string.hadithroom_saved_empty_hint
                    else -> R.string.hadithroom_empty_topic_title to R.string.hadithroom_empty_topic_hint
                }
                EmptyBlock(lString(title), lString(message)) {
                    if (state.sheetFilterCount > 0) {
                        RoomButton(
                            lString(R.string.hadith_filter_reset),
                            { viewModel.resetFilters(preserveBookmarked = saved) },
                            Modifier.fillMaxWidth().testTag("hadith_reset_filters_btn")
                        )
                    }
                    if (saved && !filtered) {
                        RoomButton(
                            lString(R.string.hadithroom_browse),
                            { onSelectTab(HadithHubTab.LIBRARY) },
                            Modifier.fillMaxWidth().testTag("hadith_browse_btn")
                        )
                    }
                    if (canLoadMore) LoadMoreButton(state, viewModel)
                }
            }
            else -> {
                itemsIndexed(items, key = { _, it -> it.id }) { index, summary ->
                    HadithRow(
                        place = groupPlace(index, items.size),
                        summary = summary,
                        bookmarked = summary.id in state.bookmarkedIds,
                        onOpen = { viewModel.openHadith(summary.id) },
                        onToggleBookmark = { viewModel.toggleBookmark(summary.id) }
                    )
                }
                item(key = "attribution") {
                    GlassCard(Modifier.fillMaxWidth().padding(top = 12.dp), padding = PaddingValues(20.dp, 14.dp)) {
                        if (canLoadMore) LoadMoreButton(state, viewModel)
                        Text(
                            lString(R.string.hadith_attribution_footer),
                            style = RoomType.Action,
                            color = roomColors().muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = if (canLoadMore) 8.dp else 0.dp)
                        )
                    }
                }
            }
        }
    }
}

/** RoomHeading without its space above, for the first line of a card. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicHeading(text: String, actionLabel: String, onAction: () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = RoomType.Heading, color = roomColors().ink, modifier = Modifier.semantics { heading() })
        RoomButton(actionLabel, onAction, style = RoomButtonStyle.TEXT)
    }
}

@Composable
private fun LoadMoreButton(state: HadithUiState, viewModel: HadithViewModel) {
    RoomButton(
        lString(if (state.isLoadingMore) R.string.hadith_loading_more else R.string.hadith_load_more),
        viewModel::loadMoreHadiths,
        Modifier.fillMaxWidth().testTag("hadith_load_more_btn"),
        style = RoomButtonStyle.SECONDARY,
        loading = state.isLoadingMore
    )
}

/** The picked topic and the sheet's filters, each removable. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveChips(state: HadithUiState, viewModel: HadithViewModel, saved: Boolean, category: HadithCategory?) {
    val language = LocalAppLanguage.current
    val sub = state.selectedSubcategory
    if (state.sheetFilterCount == 0 && (saved || (category == null && sub == null))) return
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!saved && category != null) {
            RoomChip(
                category.localizedTitle(language),
                { viewModel.selectCategory(HadithRepository.CATEGORY_STARTER) },
                Modifier.testTag("hadith_active_category_chip")
            )
        }
        if (!saved && sub != null) {
            RoomChip(
                sub.localizedTitle(language),
                { viewModel.selectSubcategory(null) },
                Modifier.testTag("hadith_active_topic_chip")
            )
        }
        if (state.showOfflineOnly) {
            RoomChip(
                lString(R.string.search_filter_hadith_offline),
                viewModel::toggleOfflineOnly,
                Modifier.testTag("hadith_chip_offline")
            )
        }
        if (state.collectionFilter != HadithCollectionFilter.ALL) {
            RoomChip(
                lString(
                    if (state.collectionFilter == HadithCollectionFilter.BUKHARI) R.string.hadith_filter_bukhari
                    else R.string.hadith_filter_muslim
                ),
                { viewModel.setCollectionFilter(HadithCollectionFilter.ALL) },
                Modifier.testTag("hadith_chip_collection")
            )
        }
        if (state.gradeFilter != HadithGradeFilter.ALL) {
            RoomChip(
                lString(
                    if (state.gradeFilter == HadithGradeFilter.SAHIH) R.string.hadith_filter_sahih
                    else R.string.hadith_filter_hasan
                ),
                { viewModel.setGradeFilter(HadithGradeFilter.ALL) },
                Modifier.testTag("hadith_chip_grade")
            )
        }
    }
}

/** Like RoomEmpty, but it sits in a list and its buttons keep their tags. */
@Composable
private fun EmptyBlock(title: String, message: String, actions: @Composable ColumnScope.() -> Unit) {
    GlassCard(Modifier.fillMaxWidth().padding(top = 12.dp), padding = PaddingValues(24.dp)) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoomMark(size = 112.dp)
            Text(
                title,
                style = RoomType.Heading,
                color = roomColors().ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(message, style = RoomType.Body, color = roomColors().muted, textAlign = TextAlign.Center)
            actions()
        }
    }
}

@Composable
private fun HadithRow(
    summary: HadithSummary,
    bookmarked: Boolean,
    place: GroupPlace,
    onOpen: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    // A blank title marks a saved hadith whose content isn't on this device.
    val unavailable = summary.title.isBlank()
    val meta = listOfNotNull(
        lString(R.string.hadithroom_on_device).takeIf { summary.isOfflineCached },
        summary.grade.takeIf { it.isNotBlank() },
        summary.attribution.takeIf { it.isNotBlank() }
    ).joinToString(" · ")
    RoomRow(
        title = if (unavailable) lString(R.string.hadith_saved_unavailable_title, summary.id) else summary.title,
        supporting = if (unavailable) {
            lString(R.string.hadith_saved_unavailable_subtitle)
        } else {
            meta.ifEmpty { "HadeethEnc.com" }
        },
        onClick = onOpen,
        place = place,
        modifier = Modifier.testTag("hadith_card_${summary.id}"),
        trailing = {
            RoomIconButton(
                if (bookmarked) RoomIcons.SaveFilled else RoomIcons.Save,
                lString(R.string.hadith_bookmark_cd),
                onToggleBookmark,
                Modifier.testTag("hadith_bookmark_${summary.id}"),
                selected = bookmarked
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TopicsList(state: HadithUiState, viewModel: HadithViewModel, onPicked: () -> Unit) {
    val language = LocalAppLanguage.current
    val rows = state.categories.size + 1
    LazyColumn(modifier = Modifier.fillMaxSize().testTag("hadith_topics_list"), contentPadding = ListPadding) {
        item(key = "header") {
            GlassCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text(
                    lString(R.string.hadith_topics_tab_heading),
                    style = RoomType.Heading,
                    color = roomColors().ink,
                    modifier = Modifier.semantics { heading() }
                )
                Text(lString(R.string.hadith_topics_tab_subtitle), style = RoomType.Small, color = roomColors().muted)
            }
        }
        item(key = "starter") {
            TopicRow(
                title = lString(R.string.hadith_category_starter),
                supporting = lString(R.string.hadithroom_on_device),
                selected = state.selectedCategoryId == HadithRepository.CATEGORY_STARTER,
                tag = "hadith_topic_starter",
                place = groupPlace(0, rows)
            ) {
                viewModel.selectCategory(HadithRepository.CATEGORY_STARTER)
                onPicked()
            }
        }
        itemsIndexed(state.categories, key = { _, it -> "topic_${it.id}" }) { index, category ->
            val subs = state.allCategories.filter { it.parentId == category.id }
            TopicRow(
                title = category.localizedTitle(language),
                supporting = lString(R.string.hadithroom_topic_count, category.hadeethsCount),
                selected = state.selectedCategoryId == category.id && state.selectedSubcategoryId == null,
                tag = "hadith_topic_${category.id}",
                place = groupPlace(index + 1, rows),
                below = if (subs.isEmpty()) null else {
                    {
                        FlowRow(
                            Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            subs.forEach { sub ->
                                SubTopic(sub.localizedTitle(language), state.selectedSubcategoryId == sub.id) {
                                    viewModel.selectCategoryAndSubcategory(category.id, sub.id)
                                    onPicked()
                                }
                            }
                        }
                    }
                }
            ) {
                viewModel.selectCategory(category.id)
                onPicked()
            }
        }
    }
}

@Composable
private fun TopicRow(
    title: String,
    supporting: String,
    selected: Boolean,
    tag: String,
    place: GroupPlace,
    below: (@Composable ColumnScope.() -> Unit)? = null,
    onClick: () -> Unit
) {
    // With large text the trailing part gets its own line, too much for a mere arrow.
    val arrow = LocalDensity.current.fontScale < 1.3f
    RoomRow(
        title = title,
        supporting = supporting,
        onClick = onClick,
        place = place,
        modifier = Modifier.testTag(tag).semantics { this.selected = selected },
        trailing = if (!selected && !arrow) null else {
            {
            Icon(
                if (selected) RoomIcons.Check else RoomIcons.ChevronEnd,
                null,
                Modifier.size(22.dp),
                tint = if (selected) roomColors().accent else roomColors().muted
            )
            }
        },
        below = below
    )
}

/** A sub-topic button: 48dp, wrapping, ticked and filled when picked. */
@Composable
private fun SubTopic(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = roomColors()
    val ink = if (selected) colors.onAccent else colors.ink
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .then(
                if (selected) Modifier.background(colors.accent, RoundedCornerShape(24.dp))
                else Modifier.glass(GlassRole.BUTTON, 24.dp)
            )
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selected) Icon(RoomIcons.Check, null, Modifier.size(18.dp), tint = ink)
        Text(label, style = RoomType.Small, color = ink)
    }
}
