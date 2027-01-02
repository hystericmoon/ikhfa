package com.example.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ReaderPreferences
import com.example.data.hadithbooks.HadithSearchRequest
import com.example.ui.components.FilterAction
import com.example.ui.glass.GlassCard
import com.example.ui.glass.groupPlace
import com.example.ui.hadithbooks.HadithEntryCard
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.room.LocalRoomColors
import com.example.ui.room.Room
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomContentTop
import com.example.ui.room.RoomEmpty
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.platform.LocalContext
import com.example.IkhfaAppGraph
import com.example.data.AppLanguage
import com.example.data.SearchConcept
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomTab
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.atLeast
import com.example.ui.room.roomPaper
import com.example.ui.room.rememberRoomHeaderState
import com.example.ui.room.roomColors

/** Search across Quran, hadith, notes and curated topics. */
@Composable
fun UnifiedSearchScreen(
    viewModel: UnifiedSearchViewModel,
    preferences: ReaderPreferences,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenHadith: (hadithId: String) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenBookHadith: (ref: String) -> Unit = {},
    onSeeAllBookHits: (HadithSearchRequest) -> Unit = {},
    /** True once it is known that none of the six books is on the device. */
    noBooksDownloaded: Boolean = false,
    onOpenSixBooks: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    val header = rememberRoomHeaderState()
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val usesFilters = state.scope.usesQuranFilters || state.scope.usesHadithFilters

    // Once per visit: not on the way back from a result, and not after rotation.
    var autofocused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!autofocused) {
            autofocused = true
            if (viewModel.uiState.value.query.isBlank()) {
                withFrameNanos { }
                focus.requestFocus()
                keyboard?.show()
            }
        }
    }
    // Typing while the field has slid away brings it back.
    var seenQuery by rememberSaveable { mutableStateOf(state.query) }
    LaunchedEffect(state.query) {
        if (state.query != seenQuery) {
            seenQuery = state.query
            header.expand()
        }
    }

    val actions = SearchActions(
        onOpenReader = onOpenReader,
        onOpenRecite = onOpenRecite,
        onOpenHadith = onOpenHadith,
        onOpenBookHadith = onOpenBookHadith,
        onSeeAllBookHits = onSeeAllBookHits,
        onOpenSixBooks = onOpenSixBooks
    )

    RoomScaffold(
        room = Room.NEUTRAL,
        title = lString(R.string.search_room_title),
        onBack = null,
        largeTitle = false,
        // Back and title together: the back button keeps its tag, the title brings the field back.
        titleContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoomIconButton(
                    RoomIcons.Back,
                    lString(R.string.cd_back),
                    onNavigateBack,
                    Modifier.testTag("unified_search_back_btn")
                )
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { header.expand() }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        lString(R.string.search_room_title),
                        style = RoomType.BarTitle,
                        color = roomColors().ink,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }
        },
        actions = {
            if (usesFilters) {
                FilterAction(
                    state.activeFilters.activeCount,
                    {
                        focusManager.clearFocus()
                        showFilterSheet = true
                    },
                    Modifier.testTag("search_filter_button")
                )
            }
        },
        signature = {
            // On a room colour "muted" is the ink itself, so a placeholder would pass for typed words.
            val colors = roomColors()
            val quiet = atLeast(roomPaper().muted, colors.ground, colors.ink, 4.5f)
            CompositionLocalProvider(LocalRoomColors provides colors.copy(muted = quiet)) {
                RoomTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.padding(top = 4.dp).testTag("unified_search_input"),
                    placeholder = lString(R.string.search_field_placeholder),
                    large = true,
                    leadingIcon = RoomIcons.Search,
                    onClear = { viewModel.onQueryChange("") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboard?.hide()
                        focusManager.clearFocus()
                    }),
                    focusRequester = focus
                )
            }
        },
        tabs = SearchScope.entries.map { RoomTab(lString(scopeLabel(it)), "search_scope_${it.name.lowercase()}") },
        selectedTab = state.scope.ordinal,
        onTabSelected = { viewModel.onScopeSelected(SearchScope.entries[it]) },
        swipeable = false,
        headerState = header,
        drawing = null
    ) { tab ->
        // The state holds one scope at a time, so only the chosen page has anything to show.
        Box(Modifier.fillMaxSize()) {
            if (tab == state.scope.ordinal) {
                SearchResults(state, viewModel, preferences, actions, noBooksDownloaded)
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

private fun scopeLabel(scope: SearchScope): Int = when (scope) {
    SearchScope.ALL -> R.string.search_scope_all
    SearchScope.QURAN -> R.string.search_scope_quran
    SearchScope.HADITH -> R.string.search_scope_hadith
    SearchScope.NOTES -> R.string.search_scope_notes
    SearchScope.TOPICS -> R.string.search_scope_topics
}

internal class SearchActions(
    val onOpenReader: (Int, Int) -> Unit,
    val onOpenRecite: (Int, Int, Int) -> Unit,
    val onOpenHadith: (String) -> Unit,
    val onOpenBookHadith: (String) -> Unit,
    val onSeeAllBookHits: (HadithSearchRequest) -> Unit,
    val onOpenSixBooks: () -> Unit
)

private val UnifiedSearchUiState.totalHits: Int
    get() = quranHits.size + hadithHits.size + noteHits.size + (bookHits?.total ?: 0)

/** The number for "Show n results", or null while there is no settled number to promise. */
internal val UnifiedSearchUiState.resultCount: Int?
    get() = if (isIndexing || isSearching || showsTopics) null else totalHits

private val Gutter = 16.dp

@Composable
private fun SearchResults(
    state: UnifiedSearchUiState,
    viewModel: UnifiedSearchViewModel,
    preferences: ReaderPreferences,
    actions: SearchActions,
    noBooksDownloaded: Boolean
) {
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val appGraph = remember(context) { IkhfaAppGraph.get(context.applicationContext) }
    val filters = state.activeFilters
    val topics = state.showsTopics
    val hasChips = filters.hasAnyFilter
    val needsBooks = noBooksDownloaded && state.scope == SearchScope.HADITH
    // Under "All", only beside an actual search.
    val needsBooksInAll = noBooksDownloaded && state.scope == SearchScope.ALL && !topics && state.query.isNotBlank()

    var conceptMatches by remember { mutableStateOf<List<SearchConcept>>(emptyList()) }
    var featuredConcepts by remember { mutableStateOf<List<SearchConcept>>(emptyList()) }
    var conceptSurahNames by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var conceptSnippets by remember { mutableStateOf<Map<Pair<Int, Int>, String>>(emptyMap()) }
    LaunchedEffect(Unit) {
        featuredConcepts = runCatching {
            appGraph.conceptSearchRepository.getAllConcepts().take(6)
        }.getOrDefault(emptyList())
        conceptSurahNames = runCatching {
            appGraph.quranRepository.getSurahs().associate { it.number to it.transliteration }
        }.getOrDefault(emptyMap())
    }
    LaunchedEffect(state.query, state.scope, preferences.selectedTranslationKey, language) {
        val matched = if (state.query.length >= 2 && (state.scope == SearchScope.ALL || state.scope == SearchScope.QURAN)) {
            runCatching { appGraph.conceptSearchRepository.matchQuery(state.query, maxConcepts = 2) }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }
        conceptMatches = matched
        if (matched.isNotEmpty()) {
            val transKey = preferences.selectedTranslationKey.ifBlank { language.defaultTranslationKey() }
            val bySurah = matched.flatMap { it.ayat.take(4) }.groupBy { it.surah }
            val snippets = HashMap<Pair<Int, Int>, String>()
            for ((surahNum, refs) in bySurah) {
                val surahTrans = runCatching {
                    appGraph.translationRepository.getSurahTranslations(transKey, surahNum)
                }.getOrDefault(emptyMap())
                for (ref in refs) {
                    surahTrans[ref.ayah]?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { txt ->
                        snippets[ref.surah to ref.ayah] = if (txt.length > 92) txt.take(91).trimEnd() + "…" else txt
                    }
                }
            }
            conceptSnippets = snippets
        } else {
            conceptSnippets = emptyMap()
        }
    }

    val listState = rememberLazyListState()
    // New results start at the top; coming back to the same ones keeps the place.
    val shown = "${state.query}|$filters"
    var resultsFor by rememberSaveable { mutableStateOf(shown) }
    LaunchedEffect(state.quranHits, state.hadithHits, state.noteHits, state.bookHits, state.topics) {
        if (shown != resultsFor) {
            resultsFor = shown
            listState.scrollToItem(0)
        }
    }

    val empty = when {
        state.isIndexing -> false
        topics -> state.topics.isEmpty()
        else -> state.totalHits == 0 && conceptMatches.isEmpty()
    }

    Box(Modifier.fillMaxSize().testTag("unified_search_results")) {
        if (state.isIndexing || empty) {
            Column(Modifier.fillMaxSize()) {
                if (hasChips) SearchActiveFilters(filters, viewModel, Modifier.padding(start = Gutter, end = Gutter, top = RoomContentTop))
                if (needsBooks) NoBooksLine(actions.onOpenSixBooks, Modifier.padding(start = Gutter, end = Gutter, top = RoomContentTop))
                Box(Modifier.weight(1f)) {
                    when {
                        state.isIndexing -> RoomLoading(label = lString(R.string.loading_quran))
                        state.isSearching -> RoomLoading(label = lString(R.string.search_searching))
                        state.scope == SearchScope.NOTES && state.query.isBlank() && !hasChips -> RoomEmpty(
                            title = lString(R.string.search_notes_empty_title),
                            message = lString(R.string.search_notes_empty_hint)
                        )
                        else -> RoomEmpty(
                            title = lString(R.string.search_no_results_title),
                            message = lString(R.string.unified_search_empty_hint),
                            actionLabel = if (hasChips) lString(R.string.search_filters_clear_all) else null,
                            onAction = viewModel::clearAllFilters
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = SearchGutter, end = SearchGutter, top = RoomContentTop, bottom = 24.dp)
            ) {
                if (hasChips) {
                    item(key = "chips") { SearchActiveFilters(filters, viewModel, Modifier.padding(horizontal = SearchInset)) }
                }
                if (needsBooks) {
                    item(key = "no_books") {
                        NoBooksLine(
                            actions.onOpenSixBooks,
                            Modifier.padding(start = SearchInset, end = SearchInset, top = if (hasChips) 12.dp else 0.dp)
                        )
                    }
                }
                if (topics) {
                    if (state.query.isBlank() && !hasChips && (state.scope == SearchScope.ALL || state.scope == SearchScope.TOPICS) && featuredConcepts.isNotEmpty()) {
                        item(key = "hdr_feelings_topics") { SearchHeading(lString(R.string.concept_search_browse_heading)) }
                        item(key = "feelings_chips_topics") {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = SearchInset, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                featuredConcepts.forEach { concept ->
                                    RoomButton(
                                        text = concept.localizedTitle(language),
                                        onClick = {
                                            val q = if (language == AppLanguage.INDONESIAN) {
                                                concept.titleId.split(" ").first()
                                            } else {
                                                concept.titleEn.split(" ").first()
                                            }
                                            viewModel.onQueryChange(q)
                                        },
                                        style = RoomButtonStyle.SECONDARY
                                    )
                                }
                            }
                        }
                    }
                    item(key = "topics_header") { SearchHeading(lString(R.string.topics_heading)) }
                    itemsIndexed(items = state.topics, key = { _, it -> "topic_${it.id}" }) { index, topic ->
                        TopicRow(
                            place = groupPlace(index, state.topics.size),
                            topic = topic,
                            language = language,
                            expanded = state.selectedTopicId == topic.id,
                            previews = state.topicPreviewHits,
                            preferences = preferences,
                            onToggle = { viewModel.selectTopic(topic.id) },
                            actions = actions
                        )
                    }
                    return@LazyColumn
                }

                if (state.query.isBlank() && hasChips) {
                    item(key = "facet_browse_banner") {
                        GlassCard(Modifier.fillMaxWidth().padding(start = SearchInset, end = SearchInset, top = 12.dp)) {
                            QuietLine(lString(R.string.search_facet_browse_hint))
                        }
                    }
                }

                if (state.query.isBlank() && !hasChips && (state.scope == SearchScope.ALL || state.scope == SearchScope.QURAN) && featuredConcepts.isNotEmpty()) {
                    item(key = "hdr_feelings") { SearchHeading(lString(R.string.concept_search_browse_heading)) }
                    item(key = "feelings_chips") {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = SearchInset, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            featuredConcepts.forEach { concept ->
                                RoomButton(
                                    text = concept.localizedTitle(language),
                                    onClick = {
                                        val q = if (language == AppLanguage.INDONESIAN) {
                                            concept.titleId.split(" ").first()
                                        } else {
                                            concept.titleEn.split(" ").first()
                                        }
                                        viewModel.onQueryChange(q)
                                    },
                                    style = RoomButtonStyle.SECONDARY
                                )
                            }
                        }
                    }
                }

                if (conceptMatches.isNotEmpty()) {
                    conceptMatches.forEach { concept ->
                        val refs = concept.ayat.take(4)
                        item(key = "hdr_concept_${concept.key}") {
                            SearchHeading(concept.localizedTitle(language))
                        }
                        itemsIndexed(
                            items = refs,
                            key = { _, ref -> "cm_${concept.key}_${ref.surah}_${ref.ayah}" }
                        ) { idx, ref ->
                            val surahName = conceptSurahNames[ref.surah]
                                ?: lString(R.string.surah_fallback_name, ref.surah)
                            val snippet = conceptSnippets[ref.surah to ref.ayah]
                            RoomRow(
                                title = "$surahName ${ref.surah}:${ref.ayah}",
                                supporting = snippet ?: lString(R.string.concept_search_open_ayah, ref.surah, ref.ayah),
                                onClick = { actions.onOpenReader(ref.surah, ref.ayah) },
                                place = groupPlace(idx, refs.size),
                                modifier = Modifier.padding(horizontal = SearchInset).testTag("concept_hit_${concept.key}_${ref.surah}_${ref.ayah}")
                            )
                        }
                    }
                }

                if (state.quranHits.isNotEmpty()) {
                    item(key = "hdr_quran") {
                        SearchHeading(lString(R.string.search_heading_count, lString(R.string.search_scope_quran), state.quranHits.size))
                    }
                    itemsIndexed(items = state.quranHits, key = { _, it -> "qh_${it.surah}_${it.ayah}" }) { index, hit ->
                        QuranResult(hit, state.query, preferences, actions, groupPlace(index, state.quranHits.size))
                    }
                }

                if (state.hadithHits.isNotEmpty()) {
                    item(key = "hdr_hadith") {
                        SearchHeading(lString(R.string.search_heading_count, lString(R.string.search_scope_hadith), state.hadithHits.size))
                    }
                    itemsIndexed(items = state.hadithHits, key = { _, it -> "hh_${it.id}" }) { index, hit ->
                        HadithResult(hit, state.query, groupPlace(index, state.hadithHits.size)) {
                            actions.onOpenHadith(hit.id)
                        }
                    }
                }

                state.bookHits?.let { books ->
                    item(key = "hdr_books") {
                        SearchHeading(
                            lString(R.string.search_heading_count, lString(R.string.hadithbooks_group_title), books.total),
                            actionLabel = lString(R.string.hadithbooks_see_all),
                            actionTag = "search_books_see_all",
                            onAction = { state.bookRequest?.let(actions.onSeeAllBookHits) }
                        )
                    }
                    itemsIndexed(items = books.entries, key = { _, it -> "bk_${it.ref}" }) { index, entry ->
                        HadithEntryCard(
                            place = groupPlace(index, books.entries.size),
                            entry = entry,
                            words = books.words,
                            side = SearchCardSide,
                            onClick = { actions.onOpenBookHadith(entry.ref) }
                        )
                    }
                }

                if (state.noteHits.isNotEmpty()) {
                    item(key = "hdr_notes") {
                        SearchHeading(lString(R.string.search_heading_count, lString(R.string.search_scope_notes), state.noteHits.size))
                    }
                    itemsIndexed(items = state.noteHits, key = { _, it -> "nh_${it.surah}_${it.ayah}" }) { index, note ->
                        NoteResult(note, state.query, groupPlace(index, state.noteHits.size)) {
                            actions.onOpenReader(note.surah, note.ayah)
                        }
                    }
                }

                if (needsBooksInAll) {
                    if (state.hadithHits.isEmpty()) {
                        item(key = "hdr_no_books") { SearchHeading(lString(R.string.search_scope_hadith)) }
                    }
                    item(key = "no_books_all") {
                        NoBooksLine(actions.onOpenSixBooks, Modifier.padding(horizontal = SearchInset))
                    }
                }
            }
        }
    }
}

@Composable
private fun NoBooksLine(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(modifier.fillMaxWidth().testTag("search_no_books")) {
        QuietLine(lString(R.string.search_books_none))
        RoomButton(
            lString(R.string.search_books_none_btn),
            onOpen,
            Modifier.fillMaxWidth().padding(top = 12.dp).testTag("search_open_six_books"),
            RoomButtonStyle.SECONDARY
        )
    }
}
