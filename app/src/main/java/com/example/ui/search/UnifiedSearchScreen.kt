package com.example.ui.search

import com.example.ui.components.rememberQuranDrawText
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.ui.hadithbooks.HadithEntryCard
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.data.ArabicFontOption
import com.example.data.ScriptStyle
import com.example.data.hadithbooks.HadithSearchRequest
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChromeTokens
import com.example.ui.components.GlassInnerOrbButton
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassScreenCanvas
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.SquircleShape
import com.example.ui.components.resolveArabicFontFamily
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
    onNavigateBack: () -> Unit,
    onOpenBookHadith: (ref: String) -> Unit = {},
    onSeeAllBookHits: (HadithSearchRequest) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val arabicFont = resolveArabicFontFamily(preferences.arabicFontOption)
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }

    GlassScreenCanvas { backdrop, tokens ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassTopBar(
                title = lString(R.string.unified_search_title),
                onNavigateBack = onNavigateBack,
                backIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                backContentDescription = lString(R.string.cd_back),
                backTestTag = "unified_search_back_btn",
                backdrop = backdrop,
                tokens = tokens
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                ) {
                    // Optical Glass Search Input
                    GlassSearchBar(
                        query = state.query,
                        onQueryChange = viewModel::onQueryChange,
                        placeholder = lString(R.string.unified_search_hint),
                        clearContentDescription = lString(R.string.cd_clear_search),
                        inputTestTag = "unified_search_input",
                        backdrop = backdrop,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )

                    SearchScopeTabs(selected = state.scope, onSelect = viewModel::onScopeSelected)

                    if (state.scope.usesQuranFilters || state.scope.usesHadithFilters) {
                        SearchFilterRow(
                            filters = state.activeFilters,
                            viewModel = viewModel,
                            onOpenSheet = { showFilterSheet = true }
                        )
                    }

                    if (state.isIndexing) {
                        ExpressiveLoadingBox(
                            caption = lString(R.string.loading_quran),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        val showTopicsMode = state.showsTopics

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("unified_search_results"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 10.dp,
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
                                            tint = tokens.accentInk,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = lString(R.string.topics_heading),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryInk
                                        )
                                    }
                                }

                                items(items = state.topics, key = { "topic_${it.id}" }) { topic ->
                                    val isExpanded = state.selectedTopicId == topic.id
                                    GlassCard(
                                        cornerRadius = 26.dp,
                                        borderTint = if (isExpanded) MaterialTheme.colorScheme.primary else null,
                                        onClick = { viewModel.selectTopic(topic.id) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("topic_card_${topic.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                                        fontWeight = FontWeight.Bold,
                                                        color = tokens.cardPrimaryInk
                                                    )
                                                    Text(
                                                        text = topic.localizedSubtitle(language),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = tokens.cardMutedInk
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                GlassPillBadge(
                                                    text = lString(R.string.surah_ayah_count, topic.verses.size),
                                                    highlighted = isExpanded
                                                )
                                            }

                                            if (isExpanded && state.topicPreviewHits.isNotEmpty()) {
                                                HorizontalDivider(
                                                    thickness = 0.75.dp,
                                                    color = tokens.cardHairlineInk
                                                )
                                                state.topicPreviewHits.forEach { hit ->
                                                    QuranHitInnerBlock(
                                                        hit = hit,
                                                        arabicFont = arabicFont,
                                                        arabicFontOption = preferences.arabicFontOption,
                                                        scriptStyle = preferences.scriptStyle,
                                                        tokens = tokens,
                                                        onRead = { onOpenReader(hit.surah, hit.ayah) },
                                                        onRecite = { onOpenRecite(hit.surah, hit.ayah, hit.ayah) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                if (state.query.isBlank() && state.activeFilters.hasAnyFilter) {
                                    item(key = "facet_browse_banner") {
                                        Text(
                                            text = lString(R.string.search_facet_browse_hint),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = tokens.mutedInk
                                        )
                                    }
                                }

                                if (!state.isSearching && state.totalHits == 0) {
                                    item(key = "no_hits") {
                                        val noNotesYet = state.scope == SearchScope.NOTES &&
                                            state.query.isBlank()
                                        GlassCard(
                                            cornerRadius = 28.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = lString(
                                                        if (noNotesYet) R.string.search_notes_empty_title
                                                        else R.string.search_no_results_title
                                                    ),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tokens.cardPrimaryInk
                                                )
                                                Text(
                                                    text = lString(
                                                        if (noNotesYet) R.string.search_notes_empty_hint
                                                        else R.string.unified_search_empty_hint
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.cardMutedInk,
                                                    textAlign = TextAlign.Center
                                                )
                                                if (state.activeFilters.hasAnyFilter) {
                                                    GlassPillButton(
                                                        text = lString(R.string.search_filters_clear_all),
                                                        onClick = viewModel::clearAllFilters
                                                    )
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
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryInk
                                        )
                                    }
                                    items(
                                        items = state.quranHits,
                                        key = { "qh_${it.surah}_${it.ayah}" }
                                    ) { hit ->
                                        GlassCard(
                                            cornerRadius = 26.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            QuranHitInnerBlock(
                                                hit = hit,
                                                arabicFont = arabicFont,
                                                arabicFontOption = preferences.arabicFontOption,
                                                scriptStyle = preferences.scriptStyle,
                                                tokens = tokens,
                                                onRead = { onOpenReader(hit.surah, hit.ayah) },
                                                onRecite = { onOpenRecite(hit.surah, hit.ayah, hit.ayah) },
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    }
                                }

                                if (state.hadithHits.isNotEmpty()) {
                                    item(key = "hdr_hadith") {
                                        Text(
                                            text = "${lString(R.string.search_scope_hadith)} (${state.hadithHits.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryInk
                                        )
                                    }
                                    items(
                                        items = state.hadithHits,
                                        key = { "hh_${it.id}" }
                                    ) { h ->
                                        GlassCard(
                                            cornerRadius = 26.dp,
                                            onClick = { onOpenHadith(h.id) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("search_hadith_hit_${h.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.AutoStories,
                                                            contentDescription = null,
                                                            tint = tokens.accentInk,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = h.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = tokens.cardPrimaryInk,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    GlassInnerOrbButton(
                                                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = lString(R.string.search_hadith_open_detail_hint),
                                                        onClick = { onOpenHadith(h.id) },
                                                        orbSize = 36.dp,
                                                        iconSize = 17.dp
                                                    )
                                                }
                                                if (h.grade.isNotBlank() || h.attribution.isNotBlank()) {
                                                    GlassPillBadge(
                                                        text = listOf(h.attribution, h.grade)
                                                            .filter { it.isNotBlank() }
                                                            .joinToString(" · ")
                                                    )
                                                }
                                                if (h.translationSnippet.isNotBlank()) {
                                                    Text(
                                                        text = h.translationSnippet,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = tokens.cardMutedInk,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                state.bookHits?.let { books ->
                                    item(key = "hdr_books") {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "${lString(R.string.hadithbooks_group_title)} (${books.total})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.primaryInk,
                                                modifier = Modifier
                                                    .align(Alignment.CenterVertically)
                                                    .semantics { heading() }
                                            )
                                            GlassPillButton(
                                                text = lString(R.string.hadithbooks_see_all),
                                                onClick = { state.bookRequest?.let(onSeeAllBookHits) },
                                                testTag = "search_books_see_all"
                                            )
                                        }
                                    }
                                    items(items = books.entries, key = { "bk_${it.ref}" }) { entry ->
                                        HadithEntryCard(
                                            entry = entry,
                                            words = books.words,
                                            onClick = { onOpenBookHadith(entry.ref) }
                                        )
                                    }
                                }

                                if (state.noteHits.isNotEmpty()) {
                                    item(key = "hdr_notes") {
                                        Text(
                                            text = "${lString(R.string.search_scope_notes)} (${state.noteHits.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryInk
                                        )
                                    }
                                    items(
                                        items = state.noteHits,
                                        key = { "nh_${it.surah}_${it.ayah}" }
                                    ) { n ->
                                        GlassCard(
                                            cornerRadius = 24.dp,
                                            borderTint = MaterialTheme.colorScheme.tertiary,
                                            onClick = { onOpenReader(n.surah, n.ayah) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.StickyNote2,
                                                        contentDescription = null,
                                                        tint = tokens.accentInk,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "${n.surahName} ${n.surah}:${n.ayah}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = tokens.accentInk
                                                    )
                                                }
                                                Text(
                                                    text = n.noteText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.cardPrimaryInk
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

        if (showFilterSheet) {
            SearchFilterSheet(
                state = state,
                viewModel = viewModel,
                onDismiss = { showFilterSheet = false }
            )
        }
    }
}

private val UnifiedSearchUiState.totalHits: Int
    get() = quranHits.size + hadithHits.size + noteHits.size + (bookHits?.total ?: 0)

/** The number for "Show n results", or null while there is no settled number to promise. */
internal val UnifiedSearchUiState.resultCount: Int?
    get() = if (isIndexing || isSearching || showsTopics) null else totalHits

@Composable
private fun QuranHitInnerBlock(
    hit: QuranSearchHit,
    arabicFont: androidx.compose.ui.text.font.FontFamily,
    arabicFontOption: ArabicFontOption,
    scriptStyle: ScriptStyle,
    tokens: GlassChromeTokens,
    onRead: () -> Unit,
    onRecite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassPillBadge(
                text = "${hit.surahName} · ${hit.surah}:${hit.ayah}",
                highlighted = true
            )
            GlassPillBadge(
                text = lString(R.string.search_filter_juz_value, hit.juz)
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = rememberQuranDrawText(
                    QuranScriptFormatter.format(hit.arabicText, scriptStyle),
                    arabicFontOption
                ),
                fontFamily = arabicFont,
                fontSize = 22.sp,
                lineHeight = 40.sp,
                textAlign = TextAlign.Right,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                    localeList = LocaleList("ar")
                ),
                color = tokens.cardPrimaryInk,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!hit.translationText.isNullOrBlank()) {
            Text(
                text = hit.translationText,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.cardMutedInk,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPillButton(
                text = lString(R.string.nav_read),
                leadingIcon = Icons.Filled.MenuBook,
                onClick = onRead,
                modifier = Modifier.weight(1f)
            )
            GlassPillButton(
                text = lString(R.string.reader_recite_btn),
                leadingIcon = Icons.Filled.Mic,
                selected = true,
                onClick = onRecite,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
