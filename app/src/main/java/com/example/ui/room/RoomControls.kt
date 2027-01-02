package com.example.ui.room

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.ripple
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.glass.GlassOn
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GroupPlace
import com.example.ui.glass.InGlass
import com.example.ui.glass.LocalGlassOn
import com.example.ui.glass.LocalGlassScene
import com.example.ui.glass.glass
import com.example.ui.glass.glassPaint
import com.example.ui.glass.joinsBottom
import com.example.ui.glass.joinsTop
import com.example.ui.glass.rememberGlassColors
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

private val PillRadius = 26.dp

/**
 * The rooms' button: a pill at least 52 high; the label wraps. PRIMARY is the one main action
 * (accent, or white glass on the main-colour card), SECONDARY is glass, TEXT is the quiet third.
 * [loading] keeps the label and blocks taps.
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
    val main = style == RoomButtonStyle.PRIMARY && enabled
    val surface = when {
        style == RoomButtonStyle.TEXT -> Modifier
        main && LocalGlassOn.current.hero -> Modifier.glass(GlassRole.MAIN, PillRadius)
        main -> Modifier.background(colors.accent, RoundedCornerShape(PillRadius))
        else -> Modifier.glass(GlassRole.BUTTON, PillRadius)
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
            .heightIn(min = 52.dp)
            .widthIn(min = 64.dp)
            .then(surface)
            .clip(RoundedCornerShape(PillRadius))
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { if (loading) stateDescription = loadingLabel }
            .padding(horizontal = if (style == RoomButtonStyle.TEXT) 8.dp else 20.dp, vertical = 10.dp),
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
 * A round glass button, 40 across in a 48dp target. [selected] non-null makes it a toggle, shown
 * filled.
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
    val ripple = ripple(bounded = false, radius = 20.dp)
    val action = if (selected == null) {
        Modifier.clickable(null, ripple, enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.toggleable(selected, null, ripple, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
    }
    Box(modifier.size(48.dp).then(action), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(40.dp)
                .then(if (on) Modifier.background(colors.accent, CircleShape) else Modifier.glass(GlassRole.BUTTON, 20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription,
                Modifier.size(22.dp).graphicsLayer { alpha = if (enabled) 1f else 0.5f },
                tint = if (on) colors.onAccent else colors.ink
            )
        }
    }
}

/** The big play button, 64 round. Shows pause while [playing]. */
@Composable
fun RoomPlayButton(
    playing: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
    size: androidx.compose.ui.unit.Dp = 64.dp
) {
    val colors = roomColors()
    val surface = when {
        !enabled -> Modifier.glass(GlassRole.BUTTON, size / 2)
        LocalGlassOn.current.hero -> Modifier.glass(GlassRole.MAIN, size / 2)
        else -> Modifier.background(colors.accent, CircleShape)
    }
    Box(
        modifier
            .size(size)
            .then(surface)
            .clip(CircleShape)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        val tint = if (enabled) colors.onAccent else colors.muted
        val iconSize = if (size <= 52.dp) 22.dp else 28.dp
        if (loading) BusyGem(tint) else Icon(if (playing) RoomIcons.Pause else RoomIcons.Play, null, Modifier.size(iconSize), tint = tint)
    }
}

/**
 * Pick one of 2 to 4 options. The chosen one is filled, bold, and marked with a tiny gem pip
 * centered along the bottom edge so labels keep their full width. Options wrap onto more lines
 * when they do not fit. [testTags], if given, line up with [options].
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
    // With large text equal shares would cut words in two, so each choice takes its own width.
    val equal = LocalDensity.current.fontScale < 1.3f
    FlowRow(
        modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            val content = if (on) colors.onAccent else colors.ink
            Box(
                Modifier
                    .then(if (equal) Modifier.weight(1f) else Modifier)
                    .heightIn(min = 52.dp)
                    .then(
                        if (on) Modifier.background(colors.accent, RoundedCornerShape(PillRadius))
                        else Modifier.glass(GlassRole.BUTTON, PillRadius)
                    )
                    .clip(RoundedCornerShape(PillRadius))
                    .then(testTags.getOrNull(index)?.let { Modifier.testTag(it) } ?: Modifier)
                    .selectable(on, role = Role.RadioButton) { onSelect(index) }
                    .drawWithContent {
                        drawContent()
                        if (on) {
                            drawGem(content, Offset(size.width / 2f, size.height - 5.5.dp.toPx()), 4.5.dp.toPx())
                        }
                    }
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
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
    val groove = glassPaint(GlassRole.TRACK).tint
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
                    drawRoundRect(groove, cornerRadius = radius)
                    drawRoundRect(colors.outline, cornerRadius = radius, style = Stroke(1.5.dp.toPx()))
                    val width = size.width * part
                    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                    drawRoundRect(if (enabled) colors.accent else colors.outline, Offset(x, 0f), Size(width, size.height), radius)
                }
            )
        }
    )
}

/**
 * Text entry in a glass pill, outlined; focus and errors thicken or recolour the outline. [large]
 * is the headline style used by Search. [label] sits above and names the field; without it the
 * [placeholder] does. [onClear] adds a clear button.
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
    val on = LocalGlassOn.current
    val role = if (on.hero) GlassRole.BUTTON else GlassRole.FLOAT
    val seen = glassPaint(role).tint.compositeOver(colors.ground)
    var focused by remember { mutableStateOf(false) }
    val line = when {
        error != null -> atLeast(colors.error, seen, colors.ink)
        focused -> atLeast(colors.accent, seen, colors.ink)
        else -> atLeast(colors.outline, seen, colors.ink)
    }
    val thick = if (focused) 2.dp else 1.5.dp
    val name = label ?: placeholder.orEmpty()
    Column(modifier) {
        if (label != null) {
            Text(
                label,
                style = RoomType.Small,
                color = colors.muted,
                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp).clearAndSetSemantics {}
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                .onFocusChanged { focused = it.isFocused }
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
                val clear = onClear != null && value.isNotEmpty()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (large) 60.dp else 54.dp)
                        .glass(role, PillRadius)
                        .border(thick, line, RoundedCornerShape(PillRadius))
                        .padding(start = 20.dp, end = if (clear) 4.dp else 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (leadingIcon != null) Icon(leadingIcon, null, Modifier.size(22.dp), tint = colors.ink)
                    Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = style, color = colors.muted, modifier = Modifier.clearAndSetSemantics {})
                        }
                        field()
                    }
                    if (clear) {
                        CompositionLocalProvider(LocalGlassOn provides on.copy(inGlass = true)) {
                            RoomIconButton(RoomIcons.Close, lString(R.string.room_clear), onClear!!)
                        }
                    }
                }
            }
        )
        if (error != null) {
            Text(error, style = RoomType.Small, color = colors.error, modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics {})
        }
    }
}

/** Corners of a row's slice of a sheet. */
internal fun sliceShape(place: GroupPlace): RoundedCornerShape {
    val top = if (place.joinsTop) 0.dp else 28.dp
    val bottom = if (place.joinsBottom) 0.dp else 28.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * A list row. With [place] it is a slice of one glass card: stack the slices with no space between
 * them (see [com.example.ui.glass.groupPlace]). Without, it lies on the page. A line along the
 * bottom shows [progress].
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
    below: (@Composable ColumnScope.() -> Unit)? = null,
    place: GroupPlace? = null
) {
    val action = when {
        onClick == null -> Modifier
        checked != null -> Modifier.toggleable(checked, role = Role.Checkbox) { onClick() }
        else -> Modifier.combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
    }
    // With large text the trailing part would squeeze names until they broke.
    val trailingBelow = LocalDensity.current.fontScale >= 1.3f
    val quiet = if (spokenLabel == null) Modifier else Modifier.clearAndSetSemantics {}
    val sheet = place?.let { Modifier.glass(GlassRole.CARD, 28.dp, it.joinsTop, it.joinsBottom) } ?: Modifier
    val row: @Composable () -> Unit = {
        val colors = roomColors()
        Row(
            modifier
                .fillMaxWidth()
                .then(sheet)
                .then(if (place == null) Modifier else Modifier.clip(sliceShape(place)).padding(sliceEnds(place)))
                .then(
                    if (checked != true) Modifier else Modifier
                        .padding(horizontal = if (place == null) 0.dp else 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.lifted)
                )
                .then(action)
                .padding(
                    start = when {
                        place != null -> if (checked == true) 12.dp else 20.dp
                        checked != null -> 10.dp
                        else -> 0.dp
                    },
                    end = when {
                        place != null -> if (checked == true) 8.dp else 16.dp
                        checked != null -> 10.dp
                        else -> 0.dp
                    }
                )
                .semantics(mergeDescendants = true) { if (spokenLabel != null) contentDescription = spokenLabel }
                .then(
                    if (progress == null || progress <= 0f) Modifier
                    else Modifier.hairlineBelow(colors.hairline, if (leading != null) 52.dp else 0.dp, progress, colors.accent)
                )
                .heightIn(min = 72.dp)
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
    if (place == null) row() else InGlass(content = row)
}

/** The extra room above the first row and below the last. */
internal fun sliceEnds(place: GroupPlace) = PaddingValues(
    top = if (place.joinsTop) 0.dp else 6.dp,
    bottom = if (place.joinsBottom) 0.dp else 6.dp
)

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
    val onClick: () -> Unit,
    val enabled: Boolean = true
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
    val sheet = rememberGlassColors().paint(GlassRole.CARD).solid
    Box {
        RoomIconButton(icon, contentDescription, { open = true }, modifier)
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = sheet,
            border = BorderStroke(1.dp, paper.hairline)
        ) {
            // Its own window: nothing of the room lies behind it.
            CompositionLocalProvider(LocalRoomColors provides paper, LocalGlassScene provides null, LocalGlassOn provides GlassOn()) {
                items.forEach { item ->
                    val ink = paper.ink.copy(alpha = if (item.enabled) 1f else 0.5f)
                    DropdownMenuItem(
                        text = { Text(item.label, style = RoomType.Button.copy(fontWeight = FontWeight.SemiBold), color = ink) },
                        leadingIcon = item.icon?.let { glyph -> { Icon(glyph, null, Modifier.size(22.dp), tint = ink) } },
                        enabled = item.enabled,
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
            .glass(GlassRole.BUTTON, 24.dp)
            .clip(RoundedCornerShape(24.dp))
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

/** A progress bar with a gem at the point reached. The empty part is outlined. */
@Composable
fun RoomProgress(progress: Float, modifier: Modifier = Modifier, label: String? = null) {
    val colors = roomColors()
    val groove = glassPaint(GlassRole.TRACK).tint
    val part = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(18.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(part, 0f..1f)
                if (label != null) contentDescription = label
            }
            .drawBehind {
                val tall = 8.dp.toPx()
                val top = (size.height - tall) / 2
                val radius = CornerRadius(tall / 2)
                val edge = 1.dp.toPx()
                val rtl = layoutDirection == LayoutDirection.Rtl
                drawRoundRect(groove, Offset(0f, top), Size(size.width, tall), radius)
                drawRoundRect(
                    colors.outline,
                    Offset(edge / 2, top + edge / 2),
                    Size(size.width - edge, tall - edge),
                    radius,
                    style = Stroke(edge)
                )
                val width = size.width * part
                if (width > 0f) drawRoundRect(colors.accent, Offset(if (rtl) size.width - width else 0f, top), Size(width, tall), radius)
                val side = 13.dp.toPx()
                val half = size.height / 2
                val x = width.coerceIn(half, (size.width - half).coerceAtLeast(half))
                drawGem(colors.gold, Offset(if (rtl) size.width - x else x, half), side)
            }
    )
}
