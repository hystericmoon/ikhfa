package com.example.ui.hadithbooks

import android.content.Context
import android.net.ConnectivityManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import androidx.compose.foundation.layout.fillMaxSize
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassOn
import com.example.ui.glass.GroupPlace
import com.example.ui.glass.LocalGlassOn
import com.example.ui.glass.LocalGlassScene
import com.example.ui.glass.groupPlace
import com.example.ui.glass.pageGlow
import com.example.ui.glass.rememberPageGlow
import com.example.ui.room.RoomContentTop
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomMenu
import com.example.ui.room.RoomMenuItem
import com.example.ui.room.RoomRow
import com.example.data.hadithbooks.HadithBook
import com.example.data.hadithbooks.HadithBookState
import com.example.data.hadithbooks.HadithFailure
import com.example.ui.localization.lString
import com.example.ui.room.LocalRoomColors
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.room.roomPaper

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
            CompositionLocalProvider(
                LocalRoomColors provides paper,
                LocalGlassScene provides null,
                LocalGlassOn provides GlassOn()
            ) {
                Column(Modifier.pageGlow(rememberPageGlow()).verticalScroll(rememberScrollState()).padding(24.dp)) {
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

/** The Six Books tab: one row for each book, or the search results. */
@Composable
internal fun SixBooksShelf(state: HadithBooksUiState, viewModel: HadithBooksViewModel) {
    if (state.states == null) {
        RoomLoading()
        return
    }
    if (state.query.isNotBlank() && state.installed.isNotEmpty()) {
        SixBooksResults(state, viewModel)
        return
    }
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
            onDismiss = { removing = null },
            destructive = true
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .testTag("hadithbooks_shelf")
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = RoomContentTop, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            viewModel.catalog.forEachIndexed { index, book ->
                BookRow(
                    book = book,
                    state = state.states[book.key] ?: HadithBookState.NotDownloaded,
                    place = groupPlace(index, viewModel.catalog.size),
                    onOpen = { viewModel.openBook(book.key) },
                    onDownload = { download(listOf(book)) },
                    onCancel = { viewModel.cancelDownload(book.key) },
                    onRemove = { removing = book.key }
                )
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            val colors = roomColors()
            if (missing.size > 1) {
                val all = missing.size == viewModel.catalog.size
                RoomButton(
                    lString(
                        if (all) R.string.hadithbooks_download_all else R.string.hadithbooks_download_rest,
                        // The six together are just under 17 MB; per-book figures are rounded.
                        if (all && missing.size == 6) 17 else missing.sumOf { it.downloadMb }
                    ),
                    { download(missing) },
                    Modifier.fillMaxWidth().testTag("hadithbooks_download_all"),
                    style = RoomButtonStyle.SECONDARY,
                    icon = RoomIcons.Download
                )
                Text(
                    lString(R.string.hadithbooks_device_size, missing.sumOf { it.deviceMb }),
                    style = RoomType.Small,
                    color = colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp)
                )
            }
            if (state.installed.isEmpty()) {
                Text(
                    lString(R.string.hadithbooks_intro),
                    style = RoomType.Body,
                    color = colors.ink,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            Text(
                lString(R.string.hadithbooks_source_line),
                style = RoomType.Action,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * One book. A book on the device opens, one that is not downloads; a download in progress can only
 * be cancelled. The row is one spoken label, its buttons their own.
 */
@Composable
private fun BookRow(
    book: HadithBook,
    state: HadithBookState,
    place: GroupPlace,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit
) {
    val name = bookName(book.key)
    val ready = state as? HadithBookState.Ready
    val failed = state is HadithBookState.Failed
    val busy = state is HadithBookState.Queued || state is HadithBookState.Downloading ||
        state is HadithBookState.Preparing
    val count = ready?.count ?: book.hadithCount
    val countWords = lString(R.string.hadithbooks_count, count)
    val failure = (state as? HadithBookState.Failed)?.let {
        lString(
            when (it.reason) {
                HadithFailure.NETWORK -> R.string.hadithbooks_failed_network
                HadithFailure.CHECKSUM -> R.string.hadithbooks_failed_checksum
                HadithFailure.STORAGE -> R.string.hadithbooks_failed_storage
            }
        )
    }
    val line = when (state) {
        HadithBookState.NotDownloaded -> lString(R.string.hadithbooks_count_size, book.hadithCount, book.downloadMb)
        HadithBookState.Queued -> "$countWords · ${lString(R.string.hadithbooks_state_queued)}"
        is HadithBookState.Downloading ->
            "$countWords · ${lString(R.string.hadithbooks_state_downloading, state.percent)}"
        HadithBookState.Preparing -> "$countWords · ${lString(R.string.hadithbooks_state_preparing)}"
        is HadithBookState.Ready -> "$countWords · ${lString(R.string.hadithroom_on_device)}"
        is HadithBookState.Failed -> countWords
    }
    // TalkBack hears quarter steps, not every percent.
    val words = when (state) {
        HadithBookState.NotDownloaded -> lString(R.string.hadithbooks_spoken_missing)
        HadithBookState.Queued -> lString(R.string.hadithbooks_state_queued)
        is HadithBookState.Downloading -> lString(R.string.hadithbooks_state_downloading, state.percent / 25 * 25)
        HadithBookState.Preparing -> lString(R.string.hadithbooks_state_preparing)
        is HadithBookState.Ready -> lString(R.string.hadithbooks_spoken_downloaded)
        is HadithBookState.Failed -> failure.orEmpty()
    }
    val spoken = lString(R.string.hadithbooks_spoken, name, count, words)
    // With large text RoomRow would put the buttons between the name and its status line.
    val large = LocalDensity.current.fontScale >= 1.3f
    val actions: @Composable () -> Unit = {
        when {
            busy -> RoomIconButton(
                RoomIcons.Close,
                lString(R.string.hadithbooks_cancel_cd, name),
                onCancel,
                Modifier.testTag("hadithbook_cancel_${book.key}")
            )
            ready != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                RoomMenu(
                    items = listOf(
                        RoomMenuItem(
                            lString(R.string.hadithbooks_remove_confirm),
                            RoomIcons.Delete,
                            "hadithbook_remove_${book.key}",
                            onRemove
                        )
                    ),
                    modifier = Modifier.testTag("hadithbook_more_${book.key}"),
                    contentDescription = "${lString(R.string.room_more)}, $name"
                )
                Icon(RoomIcons.ChevronEnd, null, Modifier.size(22.dp), tint = roomColors().muted)
            }
            else -> RoomIconButton(
                RoomIcons.Download,
                if (failed) lString(R.string.hadithbooks_retry_cd, name)
                else lString(R.string.hadithbooks_download_book_cd, name, book.downloadMb),
                onDownload,
                Modifier.testTag("hadithbook_download_${book.key}")
            )
        }
    }

    RoomRow(
        title = name,
        modifier = Modifier.testTag("hadithbook_row_${book.key}"),
        onClick = when {
            busy -> null
            ready != null -> onOpen
            else -> onDownload
        },
        place = place,
        progress = (state as? HadithBookState.Downloading)?.let { it.percent / 100f },
        below = {
            val colors = roomColors()
            Column(
                Modifier.testTag("hadithbooks_status").clearAndSetSemantics {
                    contentDescription = spoken
                    liveRegion = LiveRegionMode.Polite
                }
            ) {
                Text(line, style = RoomType.Small, color = colors.muted)
                if (failure != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(RoomIcons.Info, null, Modifier.size(18.dp), tint = colors.error)
                        Text(failure, style = RoomType.Small.copy(fontWeight = FontWeight.SemiBold), color = colors.error)
                    }
                }
            }
            if (large) Box(Modifier.align(Alignment.End)) { actions() }
        },
        trailing = if (large) null else actions
    )
}
