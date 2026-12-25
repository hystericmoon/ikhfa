package com.example.ui.room

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.glass.GlassCard
import com.example.ui.localization.lString
import kotlinx.coroutines.delay

/** The Ikhfa mark: the nun and its dot. Decorative. */
@Composable
fun RoomMark(modifier: Modifier = Modifier, size: Dp = 120.dp) {
    val colors = roomColors()
    Box(modifier.size(size)) {
        Image(painterResource(R.drawable.ic_nun_line), null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(colors.accent))
        Image(painterResource(R.drawable.ic_nun_dot), null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(colors.gold))
    }
}

/** Centred on a glass card, and scrollable so large text or a small screen never cuts it off. */
@Composable
private fun Centred(modifier: Modifier, fill: Boolean = true, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val tall = if (constraints.hasBoundedHeight) maxHeight else 0.dp
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = tall)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassCard(
                if (fill) Modifier.widthIn(max = 420.dp).fillMaxWidth() else Modifier,
                padding = PaddingValues(24.dp)
            ) {
                Column(
                    if (fill) Modifier.fillMaxWidth() else Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) { content() }
            }
        }
    }
}

/**
 * Nothing here: the mark (or your [art]), one plain line, one action. Put it where the content
 * would be; do not put it inside a LazyColumn item.
 */
@Composable
fun RoomEmpty(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    secondLabel: String? = null,
    onSecond: () -> Unit = {},
    art: (@Composable () -> Unit)? = null
) {
    Centred(modifier) {
        val colors = roomColors()
        if (art != null) art() else RoomMark(size = 150.dp)
        if (title != null) {
            Text(
                title,
                style = RoomType.Heading.copy(fontSize = RoomType.Title.fontSize * 0.75f, lineHeight = RoomType.Title.lineHeight * 0.8f),
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 26.dp).semantics { heading() }
            )
        }
        Text(
            message,
            style = RoomType.Body,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = if (title == null) 20.dp else 8.dp).widthIn(max = 320.dp)
        )
        if (actionLabel != null) RoomButton(actionLabel, onAction, Modifier.fillMaxWidth().padding(top = 24.dp))
        if (secondLabel != null) RoomButton(secondLabel, onSecond, Modifier.fillMaxWidth().padding(top = 4.dp), RoomButtonStyle.TEXT)
    }
}

/** Loading: nothing for 300 ms, then the mark, breathing unless animations are off. */
@Composable
fun RoomLoading(modifier: Modifier = Modifier, label: String = lString(R.string.room_loading)) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(300)
        show = true
    }
    if (!show) {
        Box(modifier.fillMaxSize())
        return
    }
    val breath = if (rememberReducedMotion()) null else rememberInfiniteTransition(label = "loading")
        .animateFloat(1f, 0.45f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "breath")
    Centred(modifier.semantics {
        contentDescription = label
        liveRegion = LiveRegionMode.Polite
    }, fill = false) {
        RoomMark(Modifier.graphicsLayer { alpha = breath?.value ?: 1f }, size = 96.dp)
    }
}

/** Something failed: the mark, one plain line, try again. */
@Composable
fun RoomError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryLabel: String = lString(R.string.action_retry)
) {
    RoomEmpty(message, modifier.semantics { liveRegion = LiveRegionMode.Polite }, actionLabel = retryLabel, onAction = onRetry)
}
