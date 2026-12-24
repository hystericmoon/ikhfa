package com.example.ui.hadith

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.HadithDetail
import com.example.data.ReaderPreferences
import com.example.data.hadithbooks.HadithBookState
import com.example.recognition.RecognitionEngine
import com.example.ui.components.HadithHubTab
import com.example.ui.hadithbooks.HadithBooksViewModel
import com.example.ui.hadithbooks.SixBooksDetail
import com.example.ui.hadithbooks.SixBooksDetailActions
import com.example.ui.hadithbooks.SixBooksDetailBar
import com.example.ui.hadithbooks.SixBooksFilterSheet
import com.example.ui.hadithbooks.SixBooksChapters
import com.example.ui.hadithbooks.SixBooksSection
import com.example.ui.hadithbooks.SixBooksShelf
import com.example.ui.hadithbooks.bookName
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.room.Room
import com.example.ui.room.RoomArt
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomTab
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.rememberRoomHeaderState
import com.example.ui.room.roomColors

/** The room's tabs, in the order they appear. */
private val HadithTabs = listOf(HadithHubTab.BOOKS, HadithHubTab.LIBRARY, HadithHubTab.SAVED, HadithHubTab.TOPICS)

/** Where the Hadith room opens: the Six Books once one is on the device, else content at once. */
fun defaultHadithTab(states: Map<String, HadithBookState>?): HadithHubTab =
    if (states?.values?.any { it is HadithBookState.Ready } == true) HadithHubTab.BOOKS else HadithHubTab.LIBRARY

/**
 * The one Hadith room: Six Books, Essentials, Saved and Topics, and the levels inside a book.
 * [hadithViewModel] is null only where the screen shows the Six Books alone.
 */
@Composable
fun HadithRoom(
    booksViewModel: HadithBooksViewModel,
    hadithViewModel: HadithViewModel?,
    preferences: ReaderPreferences,
    recognitionEngineFactory: (() -> RecognitionEngine)?,
    activeTab: HadithHubTab,
    onSelectTab: (HadithHubTab) -> Unit,
    onNavigateBack: () -> Unit,
    initialHadithId: String? = null,
    onInitialHadithConsumed: () -> Unit = {}
) {
    val books by booksViewModel.uiState.collectAsStateWithLifecycle()
    val essentials: HadithUiState? = if (hadithViewModel == null) null else {
        hadithViewModel.uiState.collectAsStateWithLifecycle().value
    }
    val language = LocalAppLanguage.current
    LaunchedEffect(language) { hadithViewModel?.onLanguageChanged(language) }
    LaunchedEffect(initialHadithId) {
        if (!initialHadithId.isNullOrBlank() && hadithViewModel != null) {
            hadithViewModel.openHadith(initialHadithId)
            onInitialHadithConsumed()
        }
    }
    // Keeps the view model's own idea of Saved current; each tab still filters its own list.
    LaunchedEffect(activeTab) {
        if (hadithViewModel == null) return@LaunchedEffect
        if (activeTab == HadithHubTab.SAVED) {
            hadithViewModel.setBookmarkedOnly(true)
        } else if (activeTab == HadithHubTab.LIBRARY && hadithViewModel.uiState.value.showBookmarkedOnly) {
            hadithViewModel.setBookmarkedOnly(false)
        }
    }

    val onBooks = activeTab == HadithHubTab.BOOKS
    val book = books.openBook?.takeIf { onBooks }
    val section = books.openSection
    val detailRef = books.detailRef?.takeIf { onBooks }
    val inside = book != null || detailRef != null
    val detail = books.detail?.takeIf { detailRef != null }

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var focusSearch by remember { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var selectedBook by rememberSaveable { mutableStateOf("") }
    var hifz by remember { mutableStateOf<HadithDetail?>(null) }

    val query = if (onBooks) books.query else essentials?.searchQuery.orEmpty()
    val searchable = !inside && when (activeTab) {
        HadithHubTab.BOOKS -> books.installed.isNotEmpty()
        HadithHubTab.TOPICS -> false
        else -> essentials != null
    }
    val fieldOpen = searchable && (searchOpen || query.isNotBlank())
    val showingResults = !inside && onBooks && books.query.isNotBlank() && books.installed.isNotEmpty()
    val filterCount = when {
        onBooks -> (if (books.bookFilter != null) 1 else 0) + (if (books.hideWeak) 1 else 0) +
            (if (books.gradeWord != null) 1 else 0)
        essentials != null -> essentials.sheetFilterCount
        else -> 0
    }

    fun setQuery(text: String) {
        if (onBooks) booksViewModel.onQueryChange(text) else hadithViewModel?.onSearchQueryChange(text)
    }

    fun back() {
        when {
            inside -> if (!booksViewModel.back()) onNavigateBack()
            fieldOpen -> {
                searchOpen = false
                if (onBooks) {
                    // False for a search opened from elsewhere: Back returns there.
                    if (books.query.isNotEmpty() && !booksViewModel.back()) onNavigateBack()
                } else {
                    setQuery("")
                }
            }
            else -> onNavigateBack()
        }
    }
    val handlesBack = if (inside) {
        booksViewModel.canStepBack(books)
    } else {
        fieldOpen && (!onBooks || books.query.isEmpty() || booksViewModel.canStepBack(books))
    }
    BackHandler(enabled = handlesBack) { back() }

    val headerState = rememberRoomHeaderState()
    val level = when {
        detailRef != null -> "detail"
        book != null && section != null -> "section:$book:$section"
        book != null -> "book:$book"
        else -> "main"
    }
    LaunchedEffect(level) { headerState.expand() }
    val saveable = rememberSaveableStateHolder()

    val title = when {
        detailRef != null -> bookName(detailRef.substringBefore(':'))
        book != null -> bookName(book)
        else -> lString(R.string.hadithroom_title)
    }
    val status = books.states?.let { states ->
        val ready = states.values.filterIsInstance<HadithBookState.Ready>()
        if (ready.isEmpty()) {
            lString(R.string.hadithroom_status_none, booksViewModel.catalog.sumOf { it.hadithCount })
        } else {
            lString(R.string.hadithroom_status_some, ready.size, booksViewModel.catalog.size, ready.sumOf { it.count })
        }
    }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(fieldOpen, focusSearch) {
        if (fieldOpen && focusSearch) {
            runCatching { focus.requestFocus() }
            focusSearch = false
        }
    }

    RoomScaffold(
        room = Room.HADITH,
        title = title,
        onBack = { back() },
        status = if (inside) null else status,
        largeTitle = !inside,
        headerState = headerState,
        art = { RoomArt(Room.HADITH) },
        titleContent = if (!fieldOpen) null else {
            {
                RoomTextField(
                    value = query,
                    onValueChange = ::setQuery,
                    modifier = Modifier.testTag(if (onBooks) "hadithbooks_search_input" else "hadith_search_input"),
                    placeholder = lString(if (onBooks) R.string.hadithbooks_search_hint else R.string.hadithroom_search_hint),
                    leadingIcon = null,
                    onClear = {
                        setQuery("")
                        searchOpen = false
                        focusManager.clearFocus()
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    focusRequester = focus
                )
            }
        },
        actions = {
            if (detail != null) {
                SixBooksDetailActions(detail, booksViewModel)
            } else if (!inside) {
                if (searchable && !fieldOpen) {
                    RoomIconButton(
                        RoomIcons.Search,
                        lString(R.string.hadithroom_search),
                        {
                            searchOpen = true
                            focusSearch = true
                        },
                        Modifier.testTag("hadith_search_btn")
                    )
                }
                val essentialsTab = activeTab == HadithHubTab.LIBRARY || activeTab == HadithHubTab.SAVED
                if ((essentialsTab && essentials != null) || showingResults) {
                    FilterAction(filterCount, if (onBooks) "hadithbooks_filter_btn" else "hadith_filter_btn") {
                        showFilters = true
                    }
                }
            }
        },
        tabs = if (inside) emptyList() else listOf(
            RoomTab(lString(R.string.hadithbooks_title), "hadith_tab_books"),
            RoomTab(lString(R.string.hadithroom_tab_essentials), "hadith_tab_essentials"),
            RoomTab(lString(R.string.hadithroom_tab_saved), "hadith_tab_saved"),
            RoomTab(lString(R.string.dock_hadith_topics), "hadith_tab_topics")
        ),
        selectedTab = HadithTabs.indexOf(activeTab).coerceAtLeast(0),
        onTabSelected = {
            if (HadithTabs[it] != activeTab) {
                searchOpen = false
                focusManager.clearFocus()
                onSelectTab(HadithTabs[it])
            }
        },
        bottomBar = if (detail == null) null else {
            { SixBooksDetailBar(detail, books, booksViewModel) }
        }
    ) { page ->
        when {
            inside && books.states == null -> RoomLoading()
            detailRef != null -> if (detail == null) RoomLoading() else {
                saveable.SaveableStateProvider("detail:${detail.ref}") {
                    SixBooksDetail(detail, booksViewModel, preferences)
                }
            }
            book != null && section != null -> saveable.SaveableStateProvider(level) {
                SixBooksSection(books, booksViewModel, book, section)
            }
            book != null -> saveable.SaveableStateProvider(level) {
                SixBooksChapters(books, booksViewModel, book)
            }
            else -> when (val tab = HadithTabs[page]) {
                HadithHubTab.BOOKS -> SixBooksShelf(books, booksViewModel, selectedBook) { selectedBook = it }
                HadithHubTab.TOPICS -> if (essentials == null || hadithViewModel == null) RoomLoading() else {
                    TopicsList(essentials, hadithViewModel) { onSelectTab(HadithHubTab.LIBRARY) }
                }
                else -> if (essentials == null || hadithViewModel == null) RoomLoading() else {
                    HadithList(essentials, hadithViewModel, tab == HadithHubTab.SAVED, onSelectTab)
                }
            }
        }
    }

    if (showFilters) {
        if (onBooks) {
            SixBooksFilterSheet(books, booksViewModel) { showFilters = false }
        } else if (essentials != null && hadithViewModel != null) {
            HadithFilterSheet(essentials, hadithViewModel, activeTab == HadithHubTab.SAVED) { showFilters = false }
        }
    }

    if (essentials != null && hadithViewModel != null) {
        HadithDetailSheets(essentials, hadithViewModel, preferences) { hifz = it }
    }
    hifz?.let { hadith ->
        if (recognitionEngineFactory != null) {
            HadithHifzSheet(hadith, preferences, recognitionEngineFactory, onDismiss = { hifz = null })
        }
    }
}

internal val HadithUiState.sheetFilterCount: Int
    get() = (if (showOfflineOnly) 1 else 0) +
        (if (collectionFilter != HadithCollectionFilter.ALL) 1 else 0) +
        (if (gradeFilter != HadithGradeFilter.ALL) 1 else 0)

/** The Filters button, with how many are on. */
@Composable
private fun FilterAction(count: Int, tag: String, onClick: () -> Unit) {
    val colors = roomColors()
    Box {
        RoomIconButton(
            RoomIcons.Filter,
            if (count == 0) lString(R.string.hadithroom_filters) else lString(R.string.hadithroom_filters_active, count),
            onClick,
            Modifier.testTag(tag)
        )
        if (count > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).heightIn(min = 18.dp).widthIn(min = 18.dp)
                    .background(colors.accent, CircleShape)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center
            ) {
                Text(count.toString(), style = RoomType.Action, color = colors.onAccent)
            }
        }
    }
}
