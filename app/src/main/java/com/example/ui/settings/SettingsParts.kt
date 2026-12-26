package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.localization.lString
import com.example.ui.room.LocalRoomBottomSpace
import com.example.ui.room.RoomContentTop
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.roomColors

/** One tab: a column of glass cards. Only the visible one carries the list tag. */
@Composable
internal fun SettingsList(visible: Boolean, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (visible) Modifier.testTag("settings_list") else Modifier),
        contentPadding = PaddingValues(
            start = 16.dp, top = RoomContentTop, end = 16.dp, bottom = 32.dp + LocalRoomBottomSpace.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/** The heading inside a card. */
@Composable
internal fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = RoomType.Heading,
        color = roomColors().ink,
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp).semantics { heading() }
    )
}

/** One group of settings: a card of glass with its heading inside. */
@Composable
internal fun SettingsCard(
    title: String,
    modifier: Modifier = Modifier,
    /** Space between the things in the card. */
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            CardTitle(title)
            content()
        }
    }
}

/** Single-open accordion settings card showing the current value summary when collapsed. */
@Composable
internal fun AccordionSettingsCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    headerTestTag: String? = null,
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = roomColors()
    val stateText = lString(if (expanded) R.string.settings_section_expanded else R.string.settings_section_collapsed)
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .then(if (headerTestTag != null) Modifier.testTag(headerTestTag) else Modifier)
                    .semantics {
                        heading()
                        stateDescription = stateText
                    }
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = RoomType.Heading,
                        color = colors.ink
                    )
                    if (!expanded && summary.isNotBlank()) {
                        Text(
                            text = summary,
                            style = RoomType.Small,
                            color = colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = RoomIcons.ChevronDown,
                    contentDescription = null,
                    tint = colors.ink,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = if (expanded) 180f else 0f }
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    content = content
                )
            }
        }
    }
}

/** Large text: things that sit side by side stack instead. */
@Composable
internal fun largeText(): Boolean = LocalDensity.current.fontScale >= 1.3f

@Composable
internal fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, style = RoomType.Small, color = roomColors().muted, modifier = modifier)
}

/** A result or state in words, read out when it changes. Errors carry an icon as well as the colour. */
@Composable
internal fun StatusText(text: String, modifier: Modifier = Modifier, error: Boolean = false) {
    val colors = roomColors()
    val ink = if (error) colors.error else colors.ink
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (error) Icon(RoomIcons.Info, null, Modifier.size(20.dp), tint = ink)
        Text(text, style = RoomType.Small.copy(fontWeight = FontWeight.SemiBold), color = ink, modifier = Modifier.weight(1f))
    }
}

/** The radio mark: a solid gem when chosen, an outline when not. */
@Composable
internal fun RadioGem(selected: Boolean) {
    val colors = roomColors()
    Canvas(Modifier.size(22.dp)) {
        val side = 15.dp.toPx()
        if (selected) drawGem(colors.accent, center, side)
        else drawGem(colors.outline, center, side, stroke = 1.8.dp.toPx())
    }
}

/**
 * One choice of a radio group: gem, title, one quiet line, then whatever the chosen one opens. The
 * chosen one is raised on its own piece of glass and its gem is solid.
 */
@Composable
internal fun RadioRow(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    below: (@Composable () -> Unit)? = null
) {
    val colors = roomColors()
    val open = selected && below != null
    Column(
        modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.glass(GlassRole.THUMB, 20.dp) else Modifier)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .testTag(testTag)
                    .selectable(selected, role = Role.RadioButton, onClick = onSelect)
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioGem(selected)
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = RoomType.Button.copy(fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold),
                        color = colors.ink
                    )
                    // The raised glass is only measured for the ink.
                    if (supporting != null) {
                        Text(supporting, style = RoomType.Small, color = if (selected) colors.ink else colors.muted)
                    }
                }
            }
            trailing?.invoke()
        }
        if (open) Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) { below.invoke() }
    }
}

@Composable
internal fun RadioColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
}

/** Equal tiles in rows of [columns]: five or more short options, or any choice at large text, where
 *  RoomChoice would break a word in two. */
@Composable
internal fun ChoiceGrid(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    testTags: List<String>,
    columns: Int = 3,
    largeColumns: Int = 2
) {
    val colors = roomColors()
    val perRow = if (largeText()) largeColumns else columns
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.indices.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { index ->
                    val on = index == selected
                    val ink = if (on) colors.onAccent else colors.ink
                    Row(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .then(
                                if (on) Modifier.background(colors.accent, RoundedCornerShape(18.dp))
                                else Modifier.glass(GlassRole.BUTTON, 18.dp)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .testTag(testTags[index])
                            .selectable(on, role = Role.RadioButton) { onSelect(index) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (on) Icon(RoomIcons.Check, null, Modifier.size(18.dp), tint = ink)
                        Text(options[index], style = RoomType.Button.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold), color = ink)
                    }
                }
                repeat(perRow - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

private fun stroke(name: String, size: Dp = 24.dp, path: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, size, size, 24f, 24f)
        .addPath(PathData(path), stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round)
        .build()

/** RoomIcons has Add but no minus. */
internal val MinusIcon: ImageVector = stroke("Minus") {
    moveTo(5f, 12f)
    quadTo(12f, 11.5f, 19f, 12f)
}
