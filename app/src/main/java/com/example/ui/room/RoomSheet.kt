package com.example.ui.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.glass.GlassOn
import com.example.ui.glass.LocalGlassOn
import com.example.ui.glass.LocalGlassScene
import com.example.ui.glass.pageGlow
import com.example.ui.glass.rememberPageGlow
import com.example.ui.localization.lString

private val HandleHeight = 48.dp

/**
 * The one sheet: the page and its glow, 32 top radius, [title] at the start, close at the end, [action] pinned at
 * the bottom. With [scrollable] false, [content] may hold its own LazyColumn.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomSheet(
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val paper = roomPaper()
    val glow = rememberPageGlow()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = paper.ground,
        contentColor = paper.ink,
        // The handle and the content each paint their part of one glow.
        dragHandle = {
            Box(Modifier.fillMaxWidth().pageGlow(glow), contentAlignment = Alignment.Center) { BottomSheetDefaults.DragHandle() }
        }
    ) {
        CompositionLocalProvider(LocalRoomColors provides paper, LocalGlassScene provides null, LocalGlassOn provides GlassOn()) {
            Column(modifier.fillMaxWidth().pageGlow(glow, above = HandleHeight).imePadding().semantics { paneTitle = title }) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(title, style = RoomType.Heading, color = paper.ink, modifier = Modifier.weight(1f).semantics { heading() })
                    RoomIconButton(RoomIcons.Close, lString(R.string.action_close), onDismiss)
                }
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                    content = content
                )
                if (action != null) {
                    Box(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)) { action() }
                }
            }
        }
    }
}

/**
 * For destructive or metered confirmations only. Buttons are stacked. [destructive] paints the
 * confirm button in the error colour.
 */
@Composable
fun RoomDialog(
    onDismiss: () -> Unit,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    dismissLabel: String = lString(R.string.room_cancel),
    destructive: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val paper = roomPaper()
    val glow = rememberPageGlow()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier.widthIn(max = 420.dp).fillMaxWidth().semantics { paneTitle = title },
            shape = RoundedCornerShape(32.dp),
            color = paper.ground,
            contentColor = paper.ink
        ) {
            CompositionLocalProvider(
                LocalRoomColors provides paper,
                LocalContentColor provides paper.ink,
                LocalGlassScene provides null,
                LocalGlassOn provides GlassOn()
            ) {
                Column(Modifier.pageGlow(glow).padding(24.dp)) {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        Text(title, style = RoomType.Heading, color = paper.ink, modifier = Modifier.semantics { heading() })
                        if (text != null) Text(text, style = RoomType.Body, color = paper.muted, modifier = Modifier.padding(top = 8.dp))
                        content?.invoke(this)
                    }
                    val confirm = if (destructive) paper.copy(accent = paper.error, onAccent = paper.onError) else paper
                    CompositionLocalProvider(LocalRoomColors provides confirm) {
                        RoomButton(confirmLabel, onConfirm, Modifier.fillMaxWidth().padding(top = 20.dp))
                    }
                    RoomButton(dismissLabel, onDismiss, Modifier.fillMaxWidth().padding(top = 4.dp), RoomButtonStyle.TEXT)
                }
            }
        }
    }
}
