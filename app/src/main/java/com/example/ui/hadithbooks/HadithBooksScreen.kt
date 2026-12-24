package com.example.ui.hadithbooks

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.HadithHubTab
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ReaderPreferences
import com.example.data.hadithbooks.HadithBook
import com.example.data.hadithbooks.HadithBookState
import com.example.data.hadithbooks.HadithEntry
import com.example.data.hadithbooks.HadithFailure
import com.example.data.hadithbooks.HadithTextNormalizer.Column as TextColumn
import com.example.ui.LocalBottomDockClearance
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChromeTokens
import com.example.ui.components.GlassInnerOrbButton
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassScreenCanvas
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.RemovableFilterChip
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lString

/** The Kutubus Sittah tab: shelf and search, then chapters, a chapter's hadith, and one hadith. */
@Composable
fun HadithBooksScreen(
    viewModel: HadithBooksViewModel,
    preferences: ReaderPreferences,
    onNavigateBack: () -> Unit,
    activeTab: HadithHubTab = HadithHubTab.BOOKS,
    onSelectTab: (HadithHubTab) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val saveable = rememberSaveableStateHolder()
    val handlesBack = viewModel.canStepBack(state)
    BackHandler(enabled = handlesBack) { viewModel.back() }

    val book = state.openBook
    val section = state.openSection
    // The citation is the detail's own heading, so the bar only names the book.
    val title = when {
        state.detailRef != null -> bookName(state.detailRef!!.substringBefore(':'))
        book != null -> bookName(book)
        else -> lString(R.string.hadithbooks_title)
    }

    GlassScreenCanvas { backdrop, tokens ->
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                GlassTopBar(
                    title = title,
                    onNavigateBack = { if (!viewModel.back()) onNavigateBack() },
                    backContentDescription = lString(R.string.cd_back),
                    backTestTag = "hadithbooks_back_btn",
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
                Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
                    when {
                        state.states == null -> ExpressiveLoadingBox(
                            caption = lString(R.string.hadithbooks_searching),
                            modifier = Modifier.fillMaxSize()
                        )

                        state.detailRef != null -> {
                            val detail = state.detail
                            if (detail != null) {
                                saveable.SaveableStateProvider("detail:${detail.ref}") {
                                    HadithBookDetail(
                                        entry = detail,
                                        hasGrading = viewModel.catalog.firstOrNull { it.key == detail.bookKey }?.hasGrading != false,
                                        hasNext = detail.id < ((state.states?.get(detail.bookKey) as? HadithBookState.Ready)?.count ?: 0),
                                        preferences = preferences,
                                        onStep = viewModel::step
                                    )
                                }
                            }
                        }

                        book != null && section != null -> saveable.SaveableStateProvider("section:$book:$section") {
                            SectionList(state, viewModel, book, section)
                        }

                        book != null -> saveable.SaveableStateProvider("book:$book") {
                            ChapterList(state, viewModel, book)
                        }

                        else -> {
                            if (state.installed.isNotEmpty()) {
                                GlassSearchBar(
                                    query = state.query,
                                    onQueryChange = viewModel::onQueryChange,
                                    placeholder = lString(R.string.hadithbooks_search_hint),
                                    clearContentDescription = lString(R.string.cd_clear_search),
                                    inputTestTag = "hadithbooks_search_input",
                                    backdrop = backdrop,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            if (state.query.isBlank() || state.installed.isEmpty()) {
                                saveable.SaveableStateProvider("shelf") { Shelf(state, viewModel) }
                            } else {
                                saveable.SaveableStateProvider("results") { Results(state, viewModel) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BooksList(
    testTag: String,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().testTag(testTag),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = LocalBottomDockClearance.current + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/** The screen's primary action; its label wraps instead of being cut off at large font sizes. */
@Composable
private fun WideButton(text: String, onClick: () -> Unit, testTag: String) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(testTag)
    ) {
        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text = text, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SourceLine() {
    Text(
        text = lString(R.string.hadithbooks_source_line),
        style = MaterialTheme.typography.labelSmall,
        color = rememberGlassChromeTokens().mutedInk,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    )
}

private fun isMetered(context: Context): Boolean =
    (context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)?.isActiveNetworkMetered == true

/** Downloads at once, or after a confirmation when the connection is metered. */
@Composable
private fun rememberDownload(viewModel: HadithBooksViewModel): (List<HadithBook>) -> Unit {
    val context = LocalContext.current
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    pending?.let { keys ->
        val books = viewModel.catalog.filter { it.key in keys.split(',') }
        ConfirmDialog(
            title = lString(R.string.hadithbooks_metered_title),
            body = lString(R.string.hadithbooks_metered_body, books.sumOf { it.downloadMb }),
            confirm = lString(R.string.hadithbooks_download),
            onConfirm = {
                viewModel.download(books.map { it.key })
                pending = null
            },
            onDismiss = { pending = null }
        )
    }
    return { books ->
        if (isMetered(context)) pending = books.joinToString(",") { it.key }
        else viewModel.download(books.map { it.key })
    }
}

@Composable
private fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("hadithbooks_confirm")) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(lString(R.string.hadithbooks_cancel)) } }
    )
}

private fun missingBooks(state: HadithBooksUiState, catalog: List<HadithBook>): List<HadithBook> =
    catalog.filter {
        val s = state.states?.get(it.key)
        s == null || s is HadithBookState.NotDownloaded || s is HadithBookState.Failed
    }

@Composable
private fun Shelf(state: HadithBooksUiState, viewModel: HadithBooksViewModel) {
    val tokens = rememberGlassChromeTokens()
    val download = rememberDownload(viewModel)
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val missing = missingBooks(state, viewModel.catalog)

    removing?.let { key ->
        ConfirmDialog(
            title = lString(R.string.hadithbooks_remove_title, bookName(key)),
            body = lString(R.string.hadithbooks_remove_body),
            confirm = lString(R.string.hadithbooks_remove_confirm),
            onConfirm = {
                viewModel.remove(key)
                removing = null
            },
            onDismiss = { removing = null }
        )
    }

    BooksList("hadithbooks_shelf") {
        if (state.installed.isEmpty()) {
            item(key = "intro") {
                Text(
                    text = lString(R.string.hadithbooks_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.primaryInk
                )
            }
        }
        if (missing.size > 1) {
            item(key = "download_all") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WideButton(
                        text = lString(
                            if (missing.size == viewModel.catalog.size) R.string.hadithbooks_download_all
                            else R.string.hadithbooks_download_rest,
                            // The six together are just under 17 MB; per-book figures are rounded.
                            if (missing.size == viewModel.catalog.size) 17 else missing.sumOf { it.downloadMb }
                        ),
                        onClick = { download(missing) },
                        testTag = "hadithbooks_download_all"
                    )
                    Text(
                        text = lString(R.string.hadithbooks_device_size, missing.sumOf { it.deviceMb }),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        items(viewModel.catalog, key = { it.key }) { book ->
            BookRow(
                book = book,
                state = state.states?.get(book.key) ?: HadithBookState.NotDownloaded,
                onOpen = { viewModel.openBook(book.key) },
                onDownload = { download(listOf(book)) },
                onCancel = { viewModel.cancelDownload(book.key) },
                onRemove = { removing = book.key }
            )
        }
        item(key = "source") { SourceLine() }
    }
}

@Composable
private fun BookRow(
    book: HadithBook,
    state: HadithBookState,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val name = bookName(book.key)
    val ready = state as? HadithBookState.Ready
    GlassCard(
        cornerRadius = 24.dp,
        onClick = if (ready != null) onOpen else null,
        modifier = Modifier.fillMaxWidth().testTag("hadithbook_row_${book.key}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.cardPrimaryInk
                    )
                    Text(
                        text = book.arabicName,
                        style = MaterialTheme.typography.titleMedium.copy(localeList = LocaleList("ar")),
                        color = tokens.cardPrimaryInk
                    )
                    Text(
                        text = if (ready != null) {
                            lString(R.string.hadithbooks_count, ready.count)
                        } else {
                            lString(R.string.hadithbooks_count_size, book.hadithCount, book.downloadMb)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.cardMutedInk
                    )
                }
                if (ready != null) {
                    GlassInnerOrbButton(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = lString(R.string.hadithbooks_remove_cd, name),
                        onClick = onRemove,
                        testTag = "hadithbook_remove_${book.key}"
                    )
                }
            }

            val status = when (state) {
                HadithBookState.NotDownloaded -> lString(R.string.hadithbooks_state_missing)
                HadithBookState.Queued -> lString(R.string.hadithbooks_state_queued)
                is HadithBookState.Downloading -> lString(R.string.hadithbooks_state_downloading, state.percent)
                HadithBookState.Preparing -> lString(R.string.hadithbooks_state_preparing)
                is HadithBookState.Ready -> lString(R.string.hadithbooks_state_ready)
                is HadithBookState.Failed -> lString(
                    when (state.reason) {
                        HadithFailure.NETWORK -> R.string.hadithbooks_failed_network
                        HadithFailure.CHECKSUM -> R.string.hadithbooks_failed_checksum
                        HadithFailure.STORAGE -> R.string.hadithbooks_failed_storage
                    }
                )
            }
            // TalkBack hears quarter steps, not every percent.
            val spoken = if (state is HadithBookState.Downloading) {
                "$name, " + lString(R.string.hadithbooks_state_downloading, state.percent / 25 * 25)
            } else {
                "$name, $status"
            }
            val busy = state is HadithBookState.Queued || state is HadithBookState.Downloading ||
                state is HadithBookState.Preparing
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (state is HadithBookState.Failed) MaterialTheme.colorScheme.error else tokens.cardMutedInk,
                modifier = Modifier.semantics {
                    contentDescription = spoken
                    if (busy || state is HadithBookState.Failed) liveRegion = LiveRegionMode.Polite
                }
            )
            if (state is HadithBookState.Downloading) {
                LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth())
            } else if (state is HadithBookState.Preparing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            when {
                busy -> {
                    val cd = lString(R.string.hadithbooks_cancel_cd, name)
                    GlassPillButton(
                        text = lString(R.string.hadithbooks_cancel),
                        onClick = onCancel,
                        modifier = Modifier.semantics { contentDescription = cd },
                        testTag = "hadithbook_cancel_${book.key}"
                    )
                }
                state is HadithBookState.NotDownloaded || state is HadithBookState.Failed -> {
                    val failed = state is HadithBookState.Failed
                    val cd = if (failed) {
                        lString(R.string.hadithbooks_retry_cd, name)
                    } else {
                        lString(R.string.hadithbooks_download_book_cd, name, book.downloadMb)
                    }
                    GlassPillButton(
                        text = lString(if (failed) R.string.action_retry else R.string.hadithbooks_download),
                        leadingIcon = Icons.Outlined.Download,
                        onClick = onDownload,
                        modifier = Modifier.semantics { contentDescription = cd },
                        testTag = "hadithbook_download_${book.key}"
                    )
                }
            }
        }
    }
}

/** Asks for the next page when the end of the list comes into view. */
@Composable
private fun LoadMoreAtEnd(listState: LazyListState, loaded: Int, onLoadMore: () -> Unit) {
    val nearEnd by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 5
        }
    }
    LaunchedEffect(nearEnd, loaded) { if (nearEnd && loaded > 0) onLoadMore() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Results(state: HadithBooksUiState, viewModel: HadithBooksViewModel) {
    val tokens = rememberGlassChromeTokens()
    val download = rememberDownload(viewModel)
    val listState = rememberLazyListState()
    val results = state.results
    var shownQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(state.resultsQuery, state.bookFilter, state.hideWeak, state.gradeWord) {
        val key = "${state.resultsQuery}|${state.bookFilter}|${state.hideWeak}|${state.gradeWord}"
        if (shownQuery != key) {
            shownQuery = key
            listState.scrollToItem(0)
        }
    }
    LoadMoreAtEnd(listState, results?.entries?.size ?: 0, viewModel::loadMoreResults)

    BooksList("hadithbooks_results", listState) {
        item(key = "filters") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill(lString(R.string.hadithbooks_filter_all), state.bookFilter == null, "hadithbooks_filter_all") {
                    viewModel.setBookFilter(null)
                }
                viewModel.catalog.filter { it.key in state.installed }.forEach { book ->
                    FilterPill(bookShortName(book.key), state.bookFilter == book.key, "hadithbooks_filter_${book.key}") {
                        viewModel.setBookFilter(if (state.bookFilter == book.key) null else book.key)
                    }
                }
                FilterPill(lString(R.string.hadithbooks_filter_hide_weak), state.hideWeak, "hadithbooks_filter_weak") {
                    viewModel.setHideWeak(!state.hideWeak)
                }
                state.gradeWord?.let { grade ->
                    RemovableFilterChip(
                        label = lString(
                            if (grade == "hasan") R.string.hadith_filter_hasan else R.string.hadith_filter_sahih
                        ),
                        onRemove = viewModel::clearGrade,
                        testTag = "hadithbooks_filter_grade"
                    )
                }
            }
        }
        // One character that is not a number searches nothing yet.
        val tooShort = state.query.trim().let { it.length < 2 && it.toIntOrNull() == null }
        item(key = "count") {
            val status = when {
                tooShort -> lString(R.string.hadithbooks_keep_typing)
                state.searching || results == null -> lString(R.string.hadithbooks_searching)
                results.total == 1 -> lString(R.string.hadithbooks_one_result)
                else -> lString(R.string.hadithbooks_results, results.total)
            }
            Text(
                text = status,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.primaryInk,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("hadithbooks_count")
            )
        }
        if (results != null && !tooShort) {
            if (results.total == 0 && !state.searching) {
                item(key = "none") {
                    val searched = viewModel.catalog
                        .filter { it.key in state.installed && (state.bookFilter == null || it.key == state.bookFilter) }
                    val resources = LocalLocalizedResources.current
                    val names = searched.joinToString(", ") { resources.getString(it.shortNameRes) }
                    val missing = missingBooks(state, viewModel.catalog)
                    GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = lString(R.string.hadithbooks_no_results_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.cardPrimaryInk,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = lString(R.string.hadithbooks_no_results_body, state.resultsQuery.trim(), names),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.cardPrimaryInk
                            )
                            if (state.hideWeak) {
                                Text(
                                    text = lString(R.string.hadithbooks_no_results_hide_weak),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.cardMutedInk
                                )
                            }
                            if (state.bookFilter != null || state.hideWeak || state.gradeWord != null) {
                                GlassPillButton(
                                    text = lString(R.string.hadithbooks_clear_filters),
                                    onClick = viewModel::clearFilters,
                                    testTag = "hadithbooks_clear_filters"
                                )
                            }
                            if (missing.isNotEmpty()) {
                                WideButton(
                                    text = lString(R.string.hadithbooks_download_rest, missing.sumOf { it.downloadMb }),
                                    onClick = { download(missing) },
                                    testTag = "hadithbooks_download_missing"
                                )
                            }
                        }
                    }
                }
            }
            items(results.entries, key = { it.ref }) { entry ->
                HadithEntryCard(entry, results.words, onClick = { viewModel.openDetail(entry) })
            }
            if (results.entries.size < results.total) {
                item(key = "more") {
                    GlassPillButton(
                        text = lString(R.string.hadithbooks_load_more),
                        onClick = viewModel::loadMoreResults,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "hadithbooks_load_more"
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(text: String, selected: Boolean, testTag: String, onClick: () -> Unit) {
    GlassPillButton(
        text = text,
        leadingIcon = if (selected) Icons.Filled.Check else null,
        selected = selected,
        onClick = onClick,
        testTag = testTag
    )
}

@Composable
private fun ChapterList(state: HadithBooksUiState, viewModel: HadithBooksViewModel, book: String) {
    val tokens = rememberGlassChromeTokens()
    var number by rememberSaveable { mutableStateOf("") }
    BooksList("hadithbooks_chapters") {
        item(key = "jump") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it.take(8) },
                        label = { Text(lString(R.string.hadithbooks_jump_label)) },
                        singleLine = true,
                        // Muslim has numbers such as 1599a, so the keyboard must offer letters.
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (book == "muslim") KeyboardType.Ascii else KeyboardType.Decimal,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(onGo = { viewModel.jumpTo(number) }),
                        shape = SquircleShape(18.dp),
                        modifier = Modifier.weight(1f).testTag("hadithbooks_jump_input")
                    )
                    GlassPillButton(
                        text = lString(R.string.hadithbooks_jump_go),
                        onClick = { viewModel.jumpTo(number) },
                        testTag = "hadithbooks_jump_go"
                    )
                }
                state.jumpMissing?.let {
                    Text(
                        text = lString(R.string.hadithbooks_jump_missing, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.primaryInk,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        }
        items(state.sections, key = { it.number }) { section ->
            GlassCard(
                cornerRadius = 22.dp,
                onClick = { viewModel.openSection(section.number) },
                modifier = Modifier.fillMaxWidth().testTag("hadithbooks_chapter_${section.number}")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (section.number != 0) {
                        Text(
                            text = lString(R.string.hadithbooks_chapter_number, section.number),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.cardMutedInk
                        )
                    }
                    Text(
                        text = chapterTitle(book, section.number, section.title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.cardPrimaryInk
                    )
                    Text(
                        text = lString(R.string.hadithbooks_count, section.count),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.cardMutedInk
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionList(state: HadithBooksUiState, viewModel: HadithBooksViewModel, book: String, number: Int) {
    val tokens = rememberGlassChromeTokens()
    val listState = rememberLazyListState()
    val section = state.sections.firstOrNull { it.number == number }
    LoadMoreAtEnd(listState, state.sectionEntries.size, viewModel::loadMoreSection)
    BooksList("hadithbooks_section", listState) {
        if (section != null) {
            item(key = "title") {
                Text(
                    text = chapterTitle(book, number, section.title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.primaryInk,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }
        items(state.sectionEntries, key = { it.id }) { entry ->
            HadithEntryCard(entry, emptyList(), onClick = { viewModel.openDetail(entry) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HadithBookDetail(
    entry: HadithEntry,
    hasGrading: Boolean,
    hasNext: Boolean,
    preferences: ReaderPreferences,
    onStep: (Int) -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val context = LocalContext.current
    val resources = LocalLocalizedResources.current
    val indonesian = LocalAppLanguage.current == AppLanguage.INDONESIAN
    var copied by remember(entry.ref) { mutableStateOf(false) }

    val wanted = if (indonesian) TextColumn.INDONESIAN else TextColumn.ENGLISH
    val own = if (indonesian) entry.indonesian else entry.english
    val fallback = if (indonesian) entry.english else entry.indonesian
    val translationColumn = if (own != null) wanted else if (indonesian) TextColumn.ENGLISH else TextColumn.INDONESIAN
    val translation = own ?: fallback
    val missingNotice = when {
        own != null -> null
        indonesian -> lString(R.string.hadithbooks_missing_indonesian)
        else -> lString(R.string.hadithbooks_missing_english)
    }

    val citation = citationLabel(entry)
    val chapter = chapterTitle(entry.bookKey, entry.section, entry.sectionTitle)
    val gradeLines = entry.grades.map { resources.getString(R.string.hadithbooks_grade_by, it.grader, it.grade) }
    val gradeNote = when {
        entry.grades.isNotEmpty() -> null
        hasGrading -> lString(R.string.hadithbooks_no_grade)
        else -> lString(R.string.hadithbooks_no_grading)
    }
    val source = lString(R.string.hadithbooks_source_line)
    val translationLabel = languageName(translationColumn)

    fun shareText(): String = listOfNotNull(
        citation,
        entry.arabic,
        missingNotice,
        translation?.let { if (own == null) "$translationLabel:\n$it" else it },
        (if (gradeLines.isEmpty()) gradeNote else gradeLines.joinToString("\n")),
        source
    ).joinToString("\n\n")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = LocalBottomDockClearance.current + 16.dp)
            .testTag("hadithbooks_detail"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = citation,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.primaryInk,
                modifier = Modifier.semantics { heading() }
            )
            Text(text = chapter, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedInk)
        }

        TextPanel(tokens) {
            val arabic = entry.arabic
            if (arabic != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SelectionContainer {
                        Text(
                            text = withPlainArabicPunctuation(arabic),
                            fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                            fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(20f, 34f).sp,
                            lineHeight = (preferences.arabicFontSizeSp * 1.65f).coerceIn(34f, 58f).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                localeList = LocaleList("ar")
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Text(
                    text = lString(R.string.hadithbooks_missing_arabic),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (missingNotice != null) {
            Text(
                text = missingNotice,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.primaryInk,
                modifier = Modifier.testTag("hadithbooks_missing_translation")
            )
        }
        if (translation != null) {
            TextPanel(tokens) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = translationLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { heading() }
                    )
                    SelectionContainer {
                        Text(
                            text = translation,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = preferences.translationFontSizeSp.sp,
                                lineHeight = (preferences.translationFontSizeSp * 1.55f).sp,
                                localeList = LocaleList(if (translationColumn == TextColumn.ENGLISH) "en" else "id")
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("hadithbooks_translation")
                        )
                    }
                }
            }
        }

        GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = lString(R.string.hadithbooks_grades_heading),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.cardPrimaryInk,
                    modifier = Modifier.semantics { heading() }
                )
                entry.grades.forEachIndexed { i, grade -> GradeLine(gradeLines[i], grade.isWeak) }
                gradeNote?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = tokens.cardMutedInk)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(text = source, style = MaterialTheme.typography.labelSmall, color = tokens.cardMutedInk)
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassPillButton(
                text = lString(if (copied) R.string.hadithbooks_copied else R.string.hadithbooks_copy),
                leadingIcon = if (copied) Icons.Filled.Check else Icons.Outlined.ContentCopy,
                onClick = {
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                        .setPrimaryClip(ClipData.newPlainText(citation, shareText()))
                    copied = true
                },
                testTag = "hadithbooks_copy"
            )
            GlassPillButton(
                text = lString(R.string.hadithbooks_share),
                leadingIcon = Icons.Outlined.Share,
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText())
                    runCatching { context.startActivity(Intent.createChooser(send, citation)) }
                },
                testTag = "hadithbooks_share"
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            GlassPillButton(
                text = lString(R.string.hadithbooks_previous),
                enabled = entry.id > 1,
                onClick = { onStep(-1) },
                testTag = "hadithbooks_previous"
            )
            GlassPillButton(
                text = lString(R.string.hadithbooks_next),
                enabled = hasNext,
                onClick = { onStep(1) },
                testTag = "hadithbooks_next"
            )
        }
    }
}

/**
 * The Quran fonts draw Arabic punctuation as ornaments (the comma becomes a ringed dot that looks
 * like a verse mark). Those characters are drawn with the system font; the text is unchanged.
 */
internal fun withPlainArabicPunctuation(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    text.forEachIndexed { i, c ->
        if (c == '\u060C' || c == '\u061B' || c == '\u061F') {
            addStyle(SpanStyle(fontFamily = FontFamily.Default), i, i + 1)
        }
    }
}

@Composable
private fun TextPanel(tokens: GlassChromeTokens, content: @Composable () -> Unit) {
    Surface(
        shape = SquircleShape(22.dp),
        color = tokens.pillFill,
        border = BorderStroke(0.9.dp, tokens.pillBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(16.dp).heightIn(min = 24.dp)) { content() }
    }
}
