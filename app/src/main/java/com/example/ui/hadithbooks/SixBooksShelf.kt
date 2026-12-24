package com.example.ui.hadithbooks

import android.content.Context
import android.net.ConnectivityManager
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.hadithbooks.HadithBook
import com.example.data.hadithbooks.HadithBookState
import com.example.data.hadithbooks.HadithFailure
import com.example.ui.localization.lString
import com.example.ui.room.BusyGem
import com.example.ui.room.LocalRoomColors
import com.example.ui.room.LocalRoomTone
import com.example.ui.room.Room
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomProgress
import com.example.ui.room.RoomTone
import com.example.ui.room.RoomType
import com.example.ui.room.atLeast
import com.example.ui.room.rememberReducedMotion
import com.example.ui.room.rememberRoomTone
import com.example.ui.room.roomColors
import com.example.ui.room.roomPaper
import com.example.ui.home.contrastOf

/** How far each spine stands in from the start and the end, so the stack looks hand laid. */
private val SpineInsets = listOf(28 to 22, 18 to 34, 8 to 22, 22 to 34, 12 to 28, 6 to 20)
private val Slide = 18.dp

private fun isMetered(context: Context): Boolean =
    (context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)?.isActiveNetworkMetered == true

/** Downloads at once, or after a confirmation when the connection is metered. */
@Composable
internal fun rememberDownload(viewModel: HadithBooksViewModel): (List<HadithBook>) -> Unit {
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

/** RoomDialog, with a tag on its confirm button. */
@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false
) {
    val paper = roomPaper()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().semantics { paneTitle = title },
            shape = RoundedCornerShape(32.dp),
            color = paper.ground,
            contentColor = paper.ink
        ) {
            CompositionLocalProvider(LocalRoomColors provides paper) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                    Text(title, style = RoomType.Heading, color = paper.ink, modifier = Modifier.semantics { heading() })
                    Text(body, style = RoomType.Body, color = paper.muted, modifier = Modifier.padding(top = 8.dp))
                    val colors = if (destructive) paper.copy(accent = paper.error, onAccent = paper.onError) else paper
                    CompositionLocalProvider(LocalRoomColors provides colors) {
                        RoomButton(
                            confirm,
                            onConfirm,
                            Modifier.fillMaxWidth().padding(top = 20.dp).testTag("hadithbooks_confirm")
                        )
                    }
                    RoomButton(
                        lString(R.string.hadithbooks_cancel),
                        onDismiss,
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        style = RoomButtonStyle.TEXT
                    )
                }
            }
        }
    }
}

internal fun missingBooks(state: HadithBooksUiState, catalog: List<HadithBook>): List<HadithBook> =
    catalog.filter {
        val s = state.states?.get(it.key)
        s == null || s is HadithBookState.NotDownloaded || s is HadithBookState.Failed
    }

/** The Six Books tab: the stack and the selected book, or the search results. */
@Composable
internal fun SixBooksShelf(
    state: HadithBooksUiState,
    viewModel: HadithBooksViewModel,
    selected: String,
    onSelect: (String) -> Unit
) {
    if (state.states == null) {
        RoomLoading()
        return
    }
    if (state.query.isNotBlank() && state.installed.isNotEmpty()) {
        SixBooksResults(state, viewModel)
        return
    }
    val colors = roomColors()
    val download = rememberDownload(viewModel)
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val missing = missingBooks(state, viewModel.catalog)
    val first = viewModel.catalog.firstOrNull { it.key in state.installed }
        ?: viewModel.catalog.firstOrNull { it.key == "bukhari" }
        ?: viewModel.catalog.first()
    val book = viewModel.catalog.firstOrNull { it.key == selected } ?: first
    // Fixed once chosen, so a finishing download never moves the selection.
    LaunchedEffect(selected) { if (selected.isEmpty()) onSelect(first.key) }

    removing?.let { key ->
        ConfirmDialog(
            title = lString(R.string.hadithbooks_remove_title, bookName(key)),
            body = lString(R.string.hadithbooks_remove_body),
            confirm = lString(R.string.hadithbooks_remove_confirm),
            onConfirm = {
                viewModel.remove(key)
                removing = null
            },
            onDismiss = { removing = null },
            destructive = true
        )
    }

    Column(
        Modifier
            .fillMaxWidth()
            .testTag("hadithbooks_shelf")
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp)
    ) {
        BookStack(viewModel.catalog, state, book.key, onSelect)
        SelectedBook(
            book = book,
            state = state.states[book.key] ?: HadithBookState.NotDownloaded,
            onOpen = { viewModel.openBook(book.key) },
            onDownload = { download(listOf(book)) },
            onCancel = { viewModel.cancelDownload(book.key) },
            onRemove = { removing = book.key }
        )
        if (missing.size > 1) {
            val all = missing.size == viewModel.catalog.size
            RoomButton(
                lString(
                    if (all) R.string.hadithbooks_download_all else R.string.hadithbooks_download_rest,
                    // The six together are just under 17 MB; per-book figures are rounded.
                    if (all && missing.size == 6) 17 else missing.sumOf { it.downloadMb }
                ),
                { download(missing) },
                Modifier.fillMaxWidth().padding(top = 24.dp).testTag("hadithbooks_download_all"),
                style = RoomButtonStyle.SECONDARY,
                icon = RoomIcons.Download
            )
            Text(
                lString(R.string.hadithbooks_device_size, missing.sumOf { it.deviceMb }),
                style = RoomType.Small,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
        if (state.installed.isEmpty()) {
            Text(
                lString(R.string.hadithbooks_intro),
                style = RoomType.Body,
                color = colors.ink,
                modifier = Modifier.padding(top = 20.dp)
            )
        }
        Text(
            lString(R.string.hadithbooks_source_line),
            style = RoomType.Action,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
        )
    }
}

private class SpineColors(val fill: Color, val text: Color, val band: Color, val edge: Color?)

/** Main, ink and card spines in turn. Each name reads at 4.5:1; a spine lost on the paper is outlined. */
@Composable
private fun spineColors(tone: RoomTone, index: Int): SpineColors {
    val paper = roomPaper()
    val fill: Color
    val preferred: Color
    when (index % 3) {
        0 -> { fill = tone.main; preferred = paper.ground }
        1 -> {
            fill = if (tone.isDark) lerp(tone.card, tone.main, 0.35f) else tone.ink
            preferred = if (tone.isDark) tone.ink else tone.card
        }
        else -> { fill = tone.card; preferred = tone.ink }
    }
    val pole = if (contrastOf(Color.Black, fill) > contrastOf(Color.White, fill)) Color.Black else Color.White
    val text = atLeast(preferred, fill, pole, 4.5f)
    val edge = if (contrastOf(fill, paper.ground) >= 3f) null else {
        atLeast(lerp(fill, paper.ink, 0.45f), paper.ground, paper.ink, 3f)
    }
    // Gold bands, ink ones on the card spine and wherever gold would vanish into the fill.
    val gold = if (contrastOf(paper.gold, fill) >= 1.5f) paper.gold else tone.gold
    return SpineColors(fill, text, if (index % 3 == 2) text else gold, edge)
}

@Composable
private fun BookStack(
    catalog: List<HadithBook>,
    state: HadithBooksUiState,
    selected: String,
    onSelect: (String) -> Unit
) {
    val tone = LocalRoomTone.current ?: rememberRoomTone(Room.HADITH)
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        catalog.forEachIndexed { index, book ->
            val (start, end) = SpineInsets[index % SpineInsets.size]
            Spine(
                book = book,
                state = state.states?.get(book.key) ?: HadithBookState.NotDownloaded,
                colors = spineColors(tone, index),
                selected = book.key == selected,
                onClick = { onSelect(book.key) },
                modifier = Modifier.padding(start = start.dp, end = end.dp)
            )
        }
    }
}

@Composable
private fun Spine(
    book: HadithBook,
    state: HadithBookState,
    colors: SpineColors,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ring = roomColors().ink
    val reduced = rememberReducedMotion()
    val slide by animateDpAsState(
        if (selected) Slide else 0.dp,
        if (reduced) snap() else tween(180),
        label = "spine"
    )
    val name = bookName(book.key)
    val ready = state as? HadithBookState.Ready
    val words = when (state) {
        HadithBookState.NotDownloaded -> lString(R.string.hadithbooks_spoken_missing)
        HadithBookState.Queued -> lString(R.string.hadithbooks_state_queued)
        is HadithBookState.Downloading -> lString(R.string.hadithbooks_state_downloading, state.percent / 25 * 25)
        HadithBookState.Preparing -> lString(R.string.hadithbooks_state_preparing)
        is HadithBookState.Ready -> lString(R.string.hadithbooks_spoken_downloaded)
        is HadithBookState.Failed -> lString(R.string.hadithbooks_spoken_failed)
    }
    val spoken = lString(R.string.hadithbooks_spoken, name, ready?.count ?: book.hadithCount, words)
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier
            .fillMaxWidth()
            .offset(x = slide)
            .drawBehind {
                if (selected) {
                    val gap = 4.dp.toPx()
                    drawRoundRect(
                        ring,
                        Offset(-gap, -gap),
                        Size(size.width + gap * 2, size.height + gap * 2),
                        CornerRadius(12.dp.toPx()),
                        style = Stroke(2.dp.toPx())
                    )
                }
            }
            .testTag("hadithbook_row_${book.key}")
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .background(colors.fill, shape)
            .then(colors.edge?.let { Modifier.border(1.5.dp, it, shape) } ?: Modifier)
            .drawBehind {
                val width = 3.dp.toPx()
                listOf(14.dp.toPx(), 21.dp.toPx()).forEach { from ->
                    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - from - width else from
                    drawRect(colors.band, Offset(x, 0f), Size(width, size.height))
                }
                if (state is HadithBookState.Downloading) {
                    val line = 4.dp.toPx()
                    val part = size.width * state.percent / 100f
                    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - part else 0f
                    drawRect(colors.text, Offset(x, size.height - line), Size(part, line))
                }
            }
            .heightIn(min = 54.dp)
            .padding(start = 38.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            name,
            style = RoomType.Button,
            color = colors.text,
            modifier = Modifier.weight(1f).clearAndSetSemantics {}
        )
        when (state) {
            is HadithBookState.Ready -> Icon(RoomIcons.Check, null, Modifier.size(22.dp), tint = colors.text)
            is HadithBookState.Downloading -> Text(
                lString(R.string.hadithbooks_percent, state.percent),
                style = RoomType.Small.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
                modifier = Modifier.clearAndSetSemantics {}
            )
            HadithBookState.Queued, HadithBookState.Preparing -> BusyGem(colors.text)
            is HadithBookState.Failed -> Icon(RoomIcons.Info, null, Modifier.size(22.dp), tint = colors.text)
            HadithBookState.NotDownloaded -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedBook(
    book: HadithBook,
    state: HadithBookState,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = roomColors()
    val name = bookName(book.key)
    val ready = state as? HadithBookState.Ready
    Column(Modifier.fillMaxWidth().padding(top = 26.dp).testTag("hadithbooks_selected")) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                name,
                style = RoomType.Heading.copy(fontSize = 24.sp, lineHeight = 30.sp),
                color = colors.ink,
                modifier = Modifier.padding(end = 12.dp).semantics { heading() }
            )
            Text(
                book.arabicName,
                style = RoomType.Heading.copy(fontWeight = FontWeight.Normal, lineHeight = 34.sp, localeList = LocaleList("ar")),
                color = colors.ink
            )
        }
        Text(
            if (ready != null) lString(R.string.hadithbooks_count, ready.count)
            else lString(R.string.hadithbooks_count_languages, book.hadithCount),
            style = RoomType.Body,
            color = colors.muted
        )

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
        val failed = state is HadithBookState.Failed
        Row(
            Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (failed) Icon(RoomIcons.Info, null, Modifier.size(20.dp), tint = colors.error)
            Text(
                status,
                style = RoomType.Small.copy(fontWeight = FontWeight.SemiBold),
                color = if (failed) colors.error else colors.ink,
                modifier = Modifier.testTag("hadithbooks_status").clearAndSetSemantics {
                    contentDescription = spoken
                    liveRegion = LiveRegionMode.Polite
                }
            )
        }
        if (state is HadithBookState.Downloading) {
            RoomProgress(state.percent / 100f, Modifier.padding(top = 8.dp))
        }

        val below = Modifier.fillMaxWidth().padding(top = 14.dp)
        when {
            busy -> {
                val cd = lString(R.string.hadithbooks_cancel_cd, name)
                RoomButton(
                    lString(R.string.hadithbooks_cancel),
                    onCancel,
                    below.testTag("hadithbook_cancel_${book.key}").semantics { contentDescription = cd },
                    style = RoomButtonStyle.SECONDARY
                )
            }
            ready != null -> {
                RoomButton(lString(R.string.hadithbooks_open), onOpen, below.testTag("hadithbook_open_${book.key}"))
                val cd = lString(R.string.hadithbooks_remove_cd, name)
                RoomButton(
                    lString(R.string.hadithbooks_remove_confirm),
                    onRemove,
                    Modifier.fillMaxWidth().padding(top = 4.dp).testTag("hadithbook_remove_${book.key}")
                        .semantics { contentDescription = cd },
                    style = RoomButtonStyle.TEXT,
                    icon = RoomIcons.Delete
                )
            }
            else -> {
                val cd = if (failed) lString(R.string.hadithbooks_retry_cd, name)
                else lString(R.string.hadithbooks_download_book_cd, name, book.downloadMb)
                RoomButton(
                    if (failed) lString(R.string.action_retry)
                    else lString(R.string.hadithbooks_download_size, book.downloadMb),
                    onDownload,
                    below.testTag("hadithbook_download_${book.key}").semantics { contentDescription = cd },
                    icon = RoomIcons.Download
                )
            }
        }
    }
}
