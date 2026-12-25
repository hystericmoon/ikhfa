@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.hadithbooks

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ReaderPreferences
import com.example.data.hadithbooks.HadithBookState
import com.example.data.hadithbooks.HadithEntry
import com.example.data.hadithbooks.HadithTextNormalizer.Column as TextColumn
import com.example.data.hadithbooks.shownGrade
import com.example.ui.components.HadithHubTab
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.hadith.HadithRoom
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChip
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomContentTop
import com.example.ui.glass.GlassCard
import com.example.ui.glass.groupPlace
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

/** The Hadith room with only the Six Books' data behind it. The app itself calls [HadithRoom]. */
@Composable
fun HadithBooksScreen(
    viewModel: HadithBooksViewModel,
    preferences: ReaderPreferences,
    onNavigateBack: () -> Unit,
    activeTab: HadithHubTab = HadithHubTab.BOOKS,
    onSelectTab: (HadithHubTab) -> Unit = {}
) {
    HadithRoom(
        booksViewModel = viewModel,
        hadithViewModel = null,
        preferences = preferences,
        recognitionEngineFactory = null,
        activeTab = activeTab,
        onSelectTab = onSelectTab,
        onNavigateBack = onNavigateBack
    )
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = RoomContentTop, bottom = 28.dp),
        content = content
    )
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

private fun gradeLabel(word: String) =
    if (word == "hasan") R.string.hadith_filter_hasan else R.string.hadith_filter_sahih

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SixBooksResults(state: HadithBooksUiState, viewModel: HadithBooksViewModel) {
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

    // One character that is not a number searches nothing yet.
    val tooShort = state.query.trim().let { it.length < 2 && it.toIntOrNull() == null }
    // The empty block below says it; no "0 results" line above it.
    val none = !tooShort && !state.searching && results?.total == 0
    val filtered = state.bookFilter != null || state.hideWeak || state.gradeWord != null
    BooksList("hadithbooks_results", listState) {
        if (filtered || !none) item(key = "filters") {
            GlassCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(20.dp, 14.dp)) {
                val colors = roomColors()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.bookFilter?.let { key ->
                        RoomChip(
                            bookShortName(key),
                            { viewModel.setBookFilter(null) },
                            Modifier.testTag("hadithbooks_chip_book")
                        )
                    }
                    if (state.hideWeak) {
                        RoomChip(
                            lString(R.string.hadithbooks_filter_hide_weak),
                            { viewModel.setHideWeak(false) },
                            Modifier.testTag("hadithbooks_chip_weak")
                        )
                    }
                    state.gradeWord?.let { grade ->
                        RoomChip(lString(gradeLabel(grade)), viewModel::clearGrade, Modifier.testTag("hadithbooks_filter_grade"))
                    }
                }
                if (!none) {
                    val status = when {
                        tooShort -> lString(R.string.hadithbooks_keep_typing)
                        state.searching || results == null -> lString(R.string.hadithbooks_searching)
                        results.total == 1 -> lString(R.string.hadithbooks_one_result)
                        else -> lString(R.string.hadithbooks_results, results.total)
                    }
                    Text(
                        text = status,
                        style = RoomType.Small.copy(fontWeight = FontWeight.Bold),
                        color = colors.ink,
                        modifier = Modifier.padding(top = if (filtered) 8.dp else 0.dp)
                            .testTag("hadithbooks_count")
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        }
        if (results != null && !tooShort) {
            if (results.total == 0 && !state.searching) {
                item(key = "none") {
                    val searched = viewModel.catalog
                        .filter { it.key in state.installed && (state.bookFilter == null || it.key == state.bookFilter) }
                    val resources = LocalLocalizedResources.current
                    val names = searched.joinToString(", ") { resources.getString(it.shortNameRes) }
                    val missing = missingBooks(state, viewModel.catalog)
                    GlassCard(Modifier.fillMaxWidth()) {
                        val colors = roomColors()
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                lString(R.string.hadithbooks_no_results_title),
                                style = RoomType.Heading,
                                color = colors.ink,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = lString(R.string.hadithbooks_no_results_body, state.resultsQuery.trim(), names),
                                style = RoomType.Body,
                                color = colors.ink,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                            if (state.hideWeak) {
                                Text(
                                    text = lString(R.string.hadithbooks_no_results_hide_weak),
                                    style = RoomType.Small,
                                    color = colors.muted
                                )
                            }
                            if (filtered) {
                                RoomButton(
                                    lString(R.string.hadithbooks_clear_filters),
                                    viewModel::clearFilters,
                                    Modifier.fillMaxWidth().testTag("hadithbooks_clear_filters")
                                )
                            }
                            if (missing.isNotEmpty()) {
                                RoomButton(
                                    lString(R.string.hadithbooks_download_rest, missing.sumOf { it.downloadMb }),
                                    { download(missing) },
                                    Modifier.fillMaxWidth().testTag("hadithbooks_download_missing"),
                                    style = RoomButtonStyle.SECONDARY,
                                    icon = RoomIcons.Download
                                )
                            }
                        }
                    }
                }
            }
            itemsIndexed(results.entries, key = { _, it -> it.ref }) { index, entry ->
                HadithEntryCard(
                    entry,
                    results.words,
                    onClick = { viewModel.openDetail(entry) },
                    place = groupPlace(index, results.entries.size)
                )
            }
            if (results.entries.size < results.total) {
                item(key = "more") {
                    RoomButton(
                        lString(R.string.hadithbooks_load_more),
                        viewModel::loadMoreResults,
                        Modifier.fillMaxWidth().padding(top = 12.dp).testTag("hadithbooks_load_more"),
                        style = RoomButtonStyle.SECONDARY
                    )
                }
            }
        }
    }
}

/** Which books to search, and whether to hide weak grades. */
@Composable
internal fun SixBooksFilterSheet(state: HadithBooksUiState, viewModel: HadithBooksViewModel, onDismiss: () -> Unit) {
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.hadithroom_filters),
        action = { RoomButton(lString(R.string.action_done), onDismiss, Modifier.fillMaxWidth()) }
    ) {
        val books = viewModel.catalog.filter { it.key in state.installed }
        val names = books.map { bookShortName(it.key) }
        RoomHeading(lString(R.string.hadithroom_book_heading))
        RoomChoice(
            listOf(lString(R.string.hadithbooks_filter_all)) + names,
            books.indexOfFirst { it.key == state.bookFilter } + 1,
            { viewModel.setBookFilter(if (it == 0) null else books[it - 1].key) },
            testTags = listOf("hadithbooks_filter_all") + books.map { "hadithbooks_filter_${it.key}" }
        )
        RoomSwitchRow(
            lString(R.string.hadithbooks_filter_hide_weak),
            state.hideWeak,
            viewModel::setHideWeak,
            Modifier.padding(top = 16.dp).testTag("hadithbooks_filter_weak")
        )
    }
}

@Composable
internal fun SixBooksChapters(state: HadithBooksUiState, viewModel: HadithBooksViewModel, book: String) {
    var number by rememberSaveable { mutableStateOf("") }
    BooksList("hadithbooks_chapters") {
        item(key = "jump") {
            GlassCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(16.dp)) {
                val colors = roomColors()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RoomTextField(
                            value = number,
                            onValueChange = { number = it.take(8) },
                            label = lString(R.string.hadithbooks_jump_label),
                            // Muslim has numbers such as 1599a, so the keyboard must offer letters.
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (book == "muslim") KeyboardType.Ascii else KeyboardType.Decimal,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(onGo = { viewModel.jumpTo(number) }),
                            modifier = Modifier.weight(1f).testTag("hadithbooks_jump_input")
                        )
                        RoomButton(
                            lString(R.string.hadithbooks_jump_go),
                            { viewModel.jumpTo(number) },
                            Modifier.widthIn(min = 80.dp).testTag("hadithbooks_jump_go"),
                            style = RoomButtonStyle.SECONDARY
                        )
                    }
                    state.jumpMissing?.let {
                        Text(
                            text = lString(R.string.hadithbooks_jump_missing, it),
                            style = RoomType.Small,
                            color = colors.ink,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }
            }
        }
        itemsIndexed(state.sections, key = { _, it -> it.number }) { index, section ->
            val count = lString(R.string.hadithbooks_count, section.count)
            RoomRow(
                title = chapterTitle(book, section.number, section.title),
                supporting = if (section.number == 0) count
                else lString(R.string.hadithbooks_chapter_number, section.number) + ", " + count,
                onClick = { viewModel.openSection(section.number) },
                modifier = Modifier.testTag("hadithbooks_chapter_${section.number}"),
                place = groupPlace(index, state.sections.size)
            )
        }
    }
}

@Composable
internal fun SixBooksSection(state: HadithBooksUiState, viewModel: HadithBooksViewModel, book: String, number: Int) {
    val listState = rememberLazyListState()
    val section = state.sections.firstOrNull { it.number == number }
    LoadMoreAtEnd(listState, state.sectionEntries.size, viewModel::loadMoreSection)
    BooksList("hadithbooks_section", listState) {
        if (section != null) {
            item(key = "title") {
                GlassCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Text(
                        chapterTitle(book, number, section.title),
                        style = RoomType.Heading,
                        color = roomColors().ink,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }
        }
        itemsIndexed(state.sectionEntries, key = { _, it -> it.id }) { index, entry ->
            HadithEntryCard(
                entry,
                emptyList(),
                onClick = { viewModel.openDetail(entry) },
                place = groupPlace(index, state.sectionEntries.size)
            )
        }
    }
}

/** What one hadith says in words, in the reader's language, for the screen and for Copy and Share. */
private class DetailText(
    val citation: String,
    val translationColumn: TextColumn,
    val translation: String?,
    val missingNotice: String?,
    val translationLabel: String,
    val gradeLines: List<String>,
    val gradeNote: String?,
    val source: String,
    val own: Boolean
) {
    fun share(entry: HadithEntry): String = listOfNotNull(
        citation,
        entry.arabic,
        missingNotice,
        translation?.let { if (!own) "$translationLabel:\n$it" else it },
        (if (gradeLines.isEmpty()) gradeNote else gradeLines.joinToString("\n")),
        source
    ).joinToString("\n\n")
}

@Composable
private fun detailText(entry: HadithEntry, viewModel: HadithBooksViewModel): DetailText {
    val resources = LocalLocalizedResources.current
    val indonesian = LocalAppLanguage.current == AppLanguage.INDONESIAN
    val wanted = if (indonesian) TextColumn.INDONESIAN else TextColumn.ENGLISH
    val own = if (indonesian) entry.indonesian else entry.english
    val fallback = if (indonesian) entry.english else entry.indonesian
    val column = if (own != null) wanted else if (indonesian) TextColumn.ENGLISH else TextColumn.INDONESIAN
    val missingNotice = when {
        own != null -> null
        indonesian -> lString(R.string.hadithbooks_missing_indonesian)
        else -> lString(R.string.hadithbooks_missing_english)
    }
    val hasGrading = viewModel.catalog.firstOrNull { it.key == entry.bookKey }?.hasGrading != false
    val gradeNote = when {
        entry.grades.isNotEmpty() -> null
        hasGrading -> lString(R.string.hadithbooks_no_grade)
        else -> lString(R.string.hadithbooks_no_grading)
    }
    return DetailText(
        citation = citationLabel(entry),
        translationColumn = column,
        translation = own ?: fallback,
        missingNotice = missingNotice,
        translationLabel = languageName(column),
        gradeLines = entry.grades.map { resources.getString(R.string.hadithbooks_grade_by, it.grader, it.grade) },
        gradeNote = gradeNote,
        source = lString(R.string.hadithbooks_source_line),
        own = own != null
    )
}

/** Copy and Share, in the header while a hadith is open. */
@Composable
internal fun SixBooksDetailActions(entry: HadithEntry, viewModel: HadithBooksViewModel) {
    val context = LocalContext.current
    val text = detailText(entry, viewModel)
    val done = lString(R.string.hadithbooks_copied)
    var copied by rememberSaveable(entry.ref) { mutableStateOf(false) }
    RoomIconButton(
        if (copied) RoomIcons.Check else RoomIcons.Copy,
        lString(if (copied) R.string.hadithbooks_copied else R.string.hadithbooks_copy),
        {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText(text.citation, text.share(entry)))
            copied = true
            Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
        },
        Modifier.testTag("hadithbooks_copy")
    )
    RoomIconButton(
        RoomIcons.Share,
        lString(R.string.hadithbooks_share),
        {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.share(entry))
            runCatching { context.startActivity(Intent.createChooser(send, text.citation)) }
        },
        Modifier.testTag("hadithbooks_share")
    )
}

@Composable
internal fun SixBooksDetailBar(entry: HadithEntry, state: HadithBooksUiState, viewModel: HadithBooksViewModel) {
    val count = (state.states?.get(entry.bookKey) as? HadithBookState.Ready)?.count ?: 0
    GlassCard(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        padding = PaddingValues(10.dp)
    ) {
      RoomButtonRow {
        RoomButton(
            lString(R.string.hadithbooks_previous),
            { viewModel.step(-1) },
            Modifier.testTag("hadithbooks_previous"),
            style = RoomButtonStyle.SECONDARY,
            enabled = entry.id > 1
        )
        RoomButton(
            lString(R.string.hadithbooks_next),
            { viewModel.step(1) },
            Modifier.testTag("hadithbooks_next"),
            style = RoomButtonStyle.SECONDARY,
            enabled = entry.id < count
        )
      }
    }
}

/** One hadith: citation, Arabic and grade on one card, the translation on the next. */
@Composable
internal fun SixBooksDetail(entry: HadithEntry, viewModel: HadithBooksViewModel, preferences: ReaderPreferences) {
    val text = detailText(entry, viewModel)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hadithbooks_detail")
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = RoomContentTop, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(Modifier.fillMaxWidth()) {
            val colors = roomColors()
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column {
                    Text(
                        text = text.citation,
                        style = RoomType.Heading,
                        color = colors.ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = chapterTitle(entry.bookKey, entry.section, entry.sectionTitle),
                        style = RoomType.Small,
                        color = colors.muted
                    )
                }

                val arabic = entry.arabic
                if (arabic != null) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        SelectionContainer {
                            Text(
                                text = withPlainArabicPunctuation(arabic),
                                fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                                fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(20f, 34f).sp,
                                lineHeight = (preferences.arabicFontSizeSp * 1.65f).coerceIn(34f, 58f).sp,
                                color = colors.ink,
                                style = RoomType.Body.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    Text(text = lString(R.string.hadithbooks_missing_arabic), style = RoomType.Body, color = colors.muted)
                }

                // Grade and source as one quiet line in words.
                val shown = entry.grades.shownGrade()
                val grade = shown?.let { lString(R.string.hadithbooks_grade_by, it.grader, it.grade) } ?: text.gradeNote
                val source = lString(R.string.hadithroom_source_short)
                GradeLine(
                    listOfNotNull(grade?.trimEnd('.'), source).joinToString(" · "),
                    weak = shown?.isWeak == true,
                    modifier = Modifier.testTag("hadithbooks_grade_line")
                )
            }
        }

        if (text.missingNotice != null || text.translation != null) {
            GlassCard(Modifier.fillMaxWidth()) {
                val colors = roomColors()
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    text.missingNotice?.let {
                        Text(
                            text = it,
                            style = RoomType.Body.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                            modifier = Modifier.testTag("hadithbooks_missing_translation")
                        )
                    }
                    text.translation?.let { translation ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = text.translationLabel,
                                style = RoomType.Small.copy(fontWeight = FontWeight.Bold),
                                color = colors.muted,
                                modifier = Modifier.semantics { heading() }
                            )
                            SelectionContainer {
                                Text(
                                    text = translation,
                                    style = RoomType.Body.copy(
                                        fontSize = preferences.translationFontSizeSp.sp,
                                        lineHeight = (preferences.translationFontSizeSp * 1.55f).sp,
                                        localeList = LocaleList(
                                            if (text.translationColumn == TextColumn.ENGLISH) "en" else "id"
                                        )
                                    ),
                                    color = colors.ink,
                                    modifier = Modifier.fillMaxWidth().testTag("hadithbooks_translation")
                                )
                            }
                        }
                    }
                }
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            val colors = roomColors()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entry.grades.size > 1) {
                    Text(
                        lString(R.string.hadithbooks_grades_heading),
                        style = RoomType.Heading,
                        color = colors.ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    entry.grades.forEachIndexed { i, it -> GradeLine(text.gradeLines[i], it.isWeak) }
                }
                Text(text = text.source, style = RoomType.Action, color = colors.muted)
            }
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

