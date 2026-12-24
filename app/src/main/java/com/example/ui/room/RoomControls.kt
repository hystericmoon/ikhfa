package com.example.ui.room

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.localization.lString

/** A 1dp divider along the bottom edge, starting [start] in from the start side. */
internal fun Modifier.hairlineBelow(color: Color, start: androidx.compose.ui.unit.Dp = 0.dp, progress: Float? = null, fill: Color = color) =
    drawWithContent {
        drawContent()
        val rtl = layoutDirection == LayoutDirection.Rtl
        val from = start.toPx()
        val width = size.width - from
        val line = 1.dp.toPx()
        drawRect(color, Offset(if (rtl) 0f else from, size.height - line), Size(width, line))
        if (progress != null && progress > 0f) {
            val thick = 3.dp.toPx()
            val part = width * progress.coerceAtMost(1f)
            drawRoundRect(
                fill,
                Offset(if (rtl) width - part else from, size.height - thick),
                Size(part, thick),
                CornerRadius(thick / 2)
            )
        }
    }

/** A gem turning, for work in progress. Still when animations are off. */
@Composable
internal fun BusyGem(color: Color, modifier: Modifier = Modifier) {
    val turn = if (rememberReducedMotion()) null else rememberInfiniteTransition(label = "busy")
        .animateFloat(0f, 90f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "turn")
    Box(modifier.size(22.dp).graphicsLayer { rotationZ = turn?.value ?: 0f }, contentAlignment = Alignment.Center) {
        Gem(13.dp, color)
    }
}

enum class RoomButtonStyle { PRIMARY, SECONDARY, TEXT }

/**
 * The rooms' button: 56 high, radius 20; the label wraps. PRIMARY is the one main action,
 * SECONDARY sits beside it, TEXT is the quiet third. [loading] keeps the label and blocks taps.
 */
@Composable
fun RoomButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: RoomButtonStyle = RoomButtonStyle.PRIMARY,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true
) {
    val colors = roomColors()
    val fill = when {
        style == RoomButtonStyle.TEXT -> Color.Transparent
        !enabled -> colors.button
        style == RoomButtonStyle.PRIMARY -> colors.accent
        else -> colors.button
    }
    val content = when {
        !enabled -> colors.muted
        style == RoomButtonStyle.PRIMARY -> colors.onAccent
        else -> colors.ink
    }
    val loadingLabel = lString(R.string.room_loading)
    val mark: (@Composable () -> Unit)? = when {
        loading -> { @Composable { BusyGem(content) } }
        icon != null -> { @Composable { Icon(icon, null, Modifier.size(22.dp), tint = content) } }
        else -> null
    }
    Box(
        modifier
            .heightIn(min = if (style == RoomButtonStyle.TEXT) 52.dp else 56.dp)
            .widthIn(min = 64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(fill)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { if (loading) stateDescription = loadingLabel }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BesideOrAbove(mark) { Text(text, style = RoomType.Button, color = content, textAlign = TextAlign.Center) }
    }
}

/**
 * Buttons side by side, equal width and height, after an optional [leading] control (a play
 * button). When a label would not fit they stack, full width. Add your own padding.
 */
@Composable
fun RoomButtonRow(
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    buttons: @Composable () -> Unit
) {
    Layout(contents = listOf<@Composable () -> Unit>({ leading?.invoke() }, buttons), modifier = modifier.fillMaxWidth()) { (leadM, buttonM), constraints ->
        val gap = 10.dp.roundToPx()
        val width = constraints.maxWidth
        val lead = leadM.firstOrNull()?.measure(Constraints())
        val start = if (lead == null) 0 else lead.width + gap
        val count = buttonM.size.coerceAtLeast(1)
        val share = (width - start - gap * (count - 1)) / count
        if (buttonM.all { it.minIntrinsicWidth(Constraints.Infinity) <= share }) {
            val tall = buttonM.maxOfOrNull { it.minIntrinsicHeight(share) } ?: 0
            val placed = buttonM.map { it.measure(Constraints(minWidth = share, maxWidth = share, minHeight = tall)) }
            val height = maxOf(placed.maxOfOrNull { it.height } ?: 0, lead?.height ?: 0)
            layout(width, height) {
                lead?.placeRelative(0, (height - lead.height) / 2)
                placed.forEachIndexed { i, it -> it.placeRelative(start + i * (share + gap), (height - it.height) / 2) }
            }
        } else {
            val placed = buttonM.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }
            var y = if (lead == null) 0 else lead.height + gap
            val height = y + placed.sumOf { it.height } + gap * (count - 1)
            layout(width, height) {
                lead?.place((width - lead.width) / 2, 0)
                placed.forEach {
                    it.place(0, y)
                    y += it.height + gap
                }
            }
        }
    }
}

/** The mark beside the text; above it when that would break a word in two. */
@Composable
private fun BesideOrAbove(mark: (@Composable () -> Unit)?, text: @Composable () -> Unit) {
    Layout(contents = listOf<@Composable () -> Unit>({ mark?.invoke() }, text)) { (markM, textM), constraints ->
        val gap = 8.dp.roundToPx()
        val icon = markM.firstOrNull()?.measure(Constraints())
        val label = textM.first()
        val beside = icon == null ||
            label.minIntrinsicWidth(Constraints.Infinity) + icon.width + gap <= constraints.maxWidth
        val taken = if (icon != null && beside) icon.width + gap else 0
        val words = label.measure(
            Constraints(maxWidth = if (constraints.hasBoundedWidth) (constraints.maxWidth - taken).coerceAtLeast(0) else Constraints.Infinity)
        )
        val width = if (beside) taken + words.width else maxOf(words.width, icon.width)
        val height = if (icon == null || beside) maxOf(words.height, icon?.height ?: 0) else words.height + icon.height + gap / 2
        layout(width, height) {
            when {
                icon == null -> words.placeRelative((width - words.width) / 2, (height - words.height) / 2)
                beside -> {
                    icon.placeRelative(0, (height - icon.height) / 2)
                    words.placeRelative(taken, (height - words.height) / 2)
                }
                else -> {
                    icon.place((width - icon.width) / 2, 0)
                    words.place((width - words.width) / 2, height - words.height)
                }
            }
        }
    }
}

/**
 * A 48dp square icon button, radius 17. [selected] non-null makes it a toggle, shown filled.
 */
@Composable
fun RoomIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean? = null
) {
    val colors = roomColors()
    val on = selected == true
    val action = if (selected == null) {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.toggleable(selected, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
    }
    Box(
        modifier
            .size(48.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (on) colors.accent else colors.button)
            .then(action),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription,
            Modifier.size(24.dp).graphicsLayer { alpha = if (enabled) 1f else 0.5f },
            tint = if (on) colors.onAccent else colors.ink
        )
    }
}

/** The big play button: 64, radius 24. Shows pause while [playing]. */
@Composable
fun RoomPlayButton(
    playing: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true
) {
    val colors = roomColors()
    Box(
        modifier
            .size(64.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (enabled) colors.accent else colors.button)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        val tint = if (enabled) colors.onAccent else colors.muted
        if (loading) BusyGem(tint) else Icon(if (playing) RoomIcons.Pause else RoomIcons.Play, null, Modifier.size(28.dp), tint = tint)
    }
}

/**
 * Pick one of 2 to 4 options. The chosen one is filled, bold and ticked. Options wrap onto more
 * lines when they do not fit. [testTags], if given, line up with [options].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomChoice(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTags: List<String> = emptyList()
) {
    val colors = roomColors()
    FlowRow(
        modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            val content = if (on) colors.onAccent else colors.ink
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (on) colors.accent else colors.button)
                    .then(testTags.getOrNull(index)?.let { Modifier.testTag(it) } ?: Modifier)
                    .selectable(on, role = Role.RadioButton) { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (on) Icon(RoomIcons.Check, null, Modifier.size(18.dp), tint = content)
                Text(
                    label,
                    style = if (on) RoomType.Button else RoomType.Button.copy(fontWeight = FontWeight.SemiBold),
                    color = content,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** A slider with a gem for its handle. [label] names it for TalkBack, [valueText] speaks the value. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    valueText: String? = null,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val colors = roomColors()
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics {
                contentDescription = label
                if (valueText != null) stateDescription = valueText
            },
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        thumb = {
            Box(Modifier.size(28.dp, 44.dp), contentAlignment = Alignment.Center) {
                Gem(20.dp, if (enabled) colors.accent else colors.outline)
            }
        },
        track = { state ->
            val span = state.valueRange.endInclusive - state.valueRange.start
            val part = if (span <= 0f) 0f else ((state.value - state.valueRange.start) / span).coerceIn(0f, 1f)
            Box(
                Modifier.fillMaxWidth().height(8.dp).drawBehind {
                    val radius = CornerRadius(size.height / 2)
                    drawRoundRect(colors.outline, cornerRadius = radius, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                    val width = size.width * part
                    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                    drawRoundRect(if (enabled) colors.accent else colors.outline, Offset(x, 0f), Size(width, size.height), radius)
                }
            )
        }
    )
}

/**
 * Text entry on a 3dp underline. [large] is the headline style used by Search. [label] sits above
 * and names the field; without it the [placeholder] does. [onClear] adds a clear button.
 */
@Composable
fun RoomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    large: Boolean = false,
    leadingIcon: ImageVector? = null,
    onClear: (() -> Unit)? = null,
    error: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    focusRequester: FocusRequester? = null
) {
    val colors = roomColors()
    val style = (if (large) RoomType.Title.copy(fontSize = 26.sp, lineHeight = 34.sp) else RoomType.RowTitle.copy(fontWeight = FontWeight.SemiBold))
        .copy(color = colors.ink)
    val line = if (error != null) colors.error else colors.ink
    val name = label ?: placeholder.orEmpty()
    Column(modifier) {
        if (label != null) {
            Text(label, style = RoomType.Small, color = colors.muted, modifier = Modifier.clearAndSetSemantics {})
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                .semantics {
                    contentDescription = name
                    if (error != null) stateDescription = error
                },
            enabled = enabled,
            singleLine = singleLine,
            textStyle = style,
            cursorBrush = SolidColor(colors.ink),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            decorationBox = { field ->
                Row(
                    Modifier
                        .heightIn(min = if (large) 60.dp else 52.dp)
                        .drawBehind {
                            val thick = 3.dp.toPx()
                            drawRect(line, Offset(0f, size.height - thick), Size(size.width, thick))
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (leadingIcon != null) Icon(leadingIcon, null, Modifier.size(26.dp), tint = colors.ink)
                    Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = style, color = colors.muted, modifier = Modifier.clearAndSetSemantics {})
                        }
                        field()
                    }
                    if (onClear != null && value.isNotEmpty()) {
                        RoomIconButton(RoomIcons.Close, lString(R.string.room_clear), onClear)
                    }
                }
            }
        )
        if (error != null) {
            Text(error, style = RoomType.Small, color = colors.error, modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics {})
        }
    }
}

/**
 * A list row on paper: no card, a hairline underneath that fills 3dp up to [progress].
 *
 * [checked] non-null makes it a tick row (queue selection). [spokenLabel] replaces everything the
 * row reads out; use it only for rows with no buttons inside.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoomRow(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    progress: Float? = null,
    checked: Boolean? = null,
    spokenLabel: String? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = roomColors()
    val action = when {
        onClick == null -> Modifier
        checked != null -> Modifier.toggleable(checked, role = Role.Checkbox) { onClick() }
        else -> Modifier.combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
    }
    // With large text the trailing part would squeeze names until they broke.
    val trailingBelow = LocalDensity.current.fontScale >= 1.3f
    val quiet = if (spokenLabel == null) Modifier else Modifier.clearAndSetSemantics {}
    Row(
        modifier
            .fillMaxWidth()
            .then(if (checked == true) Modifier.clip(RoundedCornerShape(16.dp)).background(colors.lifted) else Modifier)
            .then(action)
            // Tick rows are inset so their fill has room around the text.
            .padding(horizontal = if (checked != null) 10.dp else 0.dp)
            .semantics(mergeDescendants = true) { if (spokenLabel != null) contentDescription = spokenLabel }
            .hairlineBelow(colors.hairline, if (leading != null) 52.dp else 0.dp, progress, colors.accent)
            .heightIn(min = 76.dp)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) Box(Modifier.widthIn(min = 38.dp), contentAlignment = Alignment.Center) { leading() }
        Column(Modifier.weight(1f).then(quiet)) {
            Text(title, style = RoomType.RowTitle, color = colors.ink)
            if (supporting != null) Text(supporting, style = RoomType.Small, color = colors.muted)
            if (trailing != null && trailingBelow) Box(Modifier.align(Alignment.End).then(quiet)) { trailing() }
            below?.invoke(this)
        }
        if (trailing != null && !trailingBelow) Box(quiet) { trailing() }
        if (checked == true) Icon(RoomIcons.Check, null, Modifier.size(22.dp), tint = colors.accent)
    }
}

/** A section heading, marked as a heading. [actionLabel] adds a quiet button at the end. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomHeading(
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    val colors = roomColors()
    FlowRow(
        modifier.fillMaxWidth().padding(top = 26.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = RoomType.Heading, color = colors.ink, modifier = Modifier.semantics { heading() })
        if (actionLabel != null) RoomButton(actionLabel, onAction, style = RoomButtonStyle.TEXT)
    }
}

class RoomMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val testTag: String? = null,
    val onClick: () -> Unit
)

/** A "More" button with its menu. Meant for a header's actions. */
@Composable
fun RoomMenu(
    items: List<RoomMenuItem>,
    modifier: Modifier = Modifier,
    contentDescription: String = lString(R.string.room_more),
    icon: ImageVector = RoomIcons.More
) {
    var open by remember { mutableStateOf(false) }
    val paper = roomPaper()
    Box {
        RoomIconButton(icon, contentDescription, { open = true }, modifier)
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = paper.lifted
        ) {
            CompositionLocalProvider(LocalRoomColors provides paper) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.label, style = RoomType.Button.copy(fontWeight = FontWeight.SemiBold), color = paper.ink) },
                        leadingIcon = item.icon?.let { glyph -> { Icon(glyph, null, Modifier.size(22.dp), tint = paper.ink) } },
                        onClick = { open = false; item.onClick() },
                        modifier = item.testTag?.let { Modifier.testTag(it) } ?: Modifier
                    )
                }
            }
        }
    }
}

/** An active filter. Tapping it anywhere removes it. */
@Composable
fun RoomChip(label: String, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val colors = roomColors()
    val spoken = lString(R.string.search_filter_remove_cd, label)
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(colors.button)
            .clickable(role = Role.Button, onClick = onRemove)
            .semantics { contentDescription = spoken }
            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = RoomType.Small.copy(fontWeight = FontWeight.SemiBold), color = colors.ink, modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics {})
        Icon(RoomIcons.Close, null, Modifier.size(18.dp), tint = colors.ink)
    }
}

/** A plain progress bar, outlined so the empty part is visible. */
@Composable
fun RoomProgress(progress: Float, modifier: Modifier = Modifier, label: String? = null) {
    val colors = roomColors()
    val part = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(10.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(part, 0f..1f)
                if (label != null) contentDescription = label
            }
            .drawBehind {
                val radius = CornerRadius(size.height / 2)
                val edge = 1.5.dp.toPx()
                drawRoundRect(
                    colors.outline,
                    Offset(edge / 2, edge / 2),
                    Size(size.width - edge, size.height - edge),
                    radius,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(edge)
                )
                val width = size.width * part
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                if (width > 0f) drawRoundRect(colors.accent, Offset(x, 0f), Size(width, size.height), radius)
            }
    )
}
