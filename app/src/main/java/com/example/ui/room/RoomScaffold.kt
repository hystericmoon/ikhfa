package com.example.ui.room

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.ui.home.HomeCard
import com.example.ui.home.HomeCardArt
import com.example.ui.home.JuzStrength
import com.example.ui.localization.lString
import kotlinx.coroutines.flow.drop

/** How far the header has collapsed. Screens rarely need it beyond [expand] and [collapse]. */
@Stable
class RoomHeaderState internal constructor(initial: Float) {
    internal var offset by mutableFloatStateOf(initial)

    /** Pixels the header can give up; set while it is measured. */
    internal var range = 0

    /** 0 fully open, 1 fully collapsed. */
    val collapsedFraction: Float
        get() = offset.let { if (range <= 0) 0f else (it / range).coerceIn(0f, 1f) }

    fun expand() { offset = 0f }
    fun collapse() { offset = if (range > 0) range.toFloat() else Float.MAX_VALUE }

    /** Moves by a drag delta (negative is up) and returns how much of it was used. */
    internal fun drag(delta: Float): Float {
        val old = offset.coerceIn(0f, range.toFloat())
        val new = (old - delta).coerceIn(0f, range.toFloat())
        offset = new
        return old - new
    }

    internal val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
            if (available.y < 0f) Offset(0f, drag(available.y)) else Offset.Zero

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
            if (available.y > 0f) Offset(0f, drag(available.y)) else Offset.Zero
    }
}

@Composable
fun rememberRoomHeaderState(): RoomHeaderState = rememberSaveable(
    saver = Saver<RoomHeaderState, Float>(save = { it.offset }, restore = { RoomHeaderState(it) })
) { RoomHeaderState(0f) }

/** One tab of a room. */
class RoomTab(val label: String, val testTag: String? = null)

/** The text-only tabs, with a gem under the selected one. They scroll sideways when they do not fit. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoomTabs(
    tabs: List<RoomTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = roomColors()
    Row(
        modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        tabs.forEachIndexed { index, tab ->
            val on = index == selected
            val reveal = remember { BringIntoViewRequester() }
            if (on) LaunchedEffect(Unit) { reveal.bringIntoView() }
            val style = RoomType.Tab.copy(fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold)
            Box(
                Modifier
                    .bringIntoViewRequester(reveal)
                    .heightIn(min = 52.dp)
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .then(tab.testTag?.let { Modifier.testTag(it) } ?: Modifier)
                    .selectable(on, role = Role.Tab) { onSelect(index) }
                    .drawBehind {
                        if (on) drawGem(colors.ink, Offset(center.x, size.height - 9.5.dp.toPx()), 9.dp.toPx())
                    }
                    .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    tab.label,
                    style = style,
                    color = if (on) colors.ink else colors.ink.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** The Home card's drawing for a room, for [RoomScaffold]'s art slot. Decorative. */
@Composable
fun RoomArt(room: Room, modifier: Modifier = Modifier, juz: List<JuzStrength> = emptyList()) {
    val card = when (room) {
        Room.QURAN -> HomeCard.QURAN
        Room.MEMORIZE, Room.COMMUTE -> HomeCard.MEMORIZE
        Room.PRACTICE -> HomeCard.PRACTICE
        Room.HADITH -> HomeCard.HADITH
        Room.NEUTRAL -> return
    }
    HomeCardArt(card, rememberRoomTone(room).art, juz, modifier.aspectRatio(240f / 236f))
}

private val MaxContent = 720.dp

/**
 * A room: coloured header, then paper.
 *
 * The header has an icon row (back and [actions], at most two, or three with a [RoomMenu]), then
 * the large [title], [status], [art] at the end side and [signature] below them, then [tabs].
 * As the content scrolls up it collapses to one row with the title, keeping the tabs. Content that
 * scrolls (LazyColumn, verticalScroll) drives this by itself; add your own 20dp side padding.
 * The scaffold handles every window inset.
 *
 * @param largeTitle false puts the title (and status under it) in the icon row, for Reader,
 *   Memorize, Practice and Search; [signature] still collapses.
 * @param titleContent replaces the title in the icon row (search field, range button). The large
 *   title, status and art are then left out.
 * @param fullColor the whole screen in the room colour (Practice, Commute).
 * @param swipeable false when a tab has its own sideways gesture.
 * @param headerVisible false hides the header (mushaf full page).
 * @param content called with the tab index, 0 when there are no tabs.
 */
@Composable
fun RoomScaffold(
    room: Room,
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    status: String? = null,
    onStatusClick: (() -> Unit)? = null,
    largeTitle: Boolean = true,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    art: (@Composable () -> Unit)? = null,
    signature: (@Composable () -> Unit)? = null,
    tabs: List<RoomTab> = emptyList(),
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    swipeable: Boolean = true,
    fullColor: Boolean = false,
    headerVisible: Boolean = true,
    headerState: RoomHeaderState = rememberRoomHeaderState(),
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable (tab: Int) -> Unit
) {
    val tone = rememberRoomTone(room)
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val onRoom = remember(tone, scheme) { toneColors(tone, scheme) }
    val paper = roomPaper()
    val body = if (fullColor) onRoom else paper
    StatusBarIcons(dark = (if (headerVisible) tone.card else body.ground).luminance() > 0.35f)

    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)

    CompositionLocalProvider(LocalRoomTone provides tone) {
        Layout(
            modifier = modifier
                .fillMaxSize()
                .background(body.ground)
                .nestedScroll(headerState.connection),
            contents = listOf(
                {
                    if (headerVisible) {
                        CompositionLocalProvider(LocalRoomColors provides onRoom, LocalContentColor provides onRoom.ink) {
                            RoomHeader(
                                state = headerState,
                                title = title,
                                onBack = onBack,
                                status = status,
                                onStatusClick = onStatusClick,
                                largeTitle = largeTitle && titleContent == null,
                                titleContent = titleContent,
                                actions = actions,
                                art = art,
                                signature = signature,
                                tabs = tabs,
                                selectedTab = selectedTab,
                                onTabSelected = onTabSelected,
                                rounded = !fullColor
                            )
                        }
                    }
                },
                {
                    CompositionLocalProvider(LocalRoomColors provides body, LocalContentColor provides body.ink) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .windowInsetsPadding(sides)
                                .then(if (headerVisible) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars))
                                .then(if (bottomBar == null) Modifier.windowInsetsPadding(bottomInsets) else Modifier),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(Modifier.widthIn(max = MaxContent).fillMaxSize()) {
                                RoomPages(tabs.size, selectedTab, onTabSelected, swipeable, content)
                            }
                        }
                    }
                },
                {
                    if (bottomBar != null) {
                        CompositionLocalProvider(LocalRoomColors provides body, LocalContentColor provides body.ink) {
                            Box(
                                Modifier.fillMaxWidth().windowInsetsPadding(sides).windowInsetsPadding(bottomInsets),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(Modifier.widthIn(max = MaxContent).fillMaxWidth()) { bottomBar() }
                            }
                        }
                    }
                }
            )
        ) { (headerM, contentM, bottomM), constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val loose = Constraints(minWidth = width, maxWidth = width, maxHeight = height)
            val bottom = bottomM.map { it.measure(loose) }
            val bottomHeight = bottom.sumOf { it.height }
            val header = headerM.map { it.measure(loose.copy(maxHeight = (height - bottomHeight).coerceAtLeast(0))) }
            val headerHeight = header.sumOf { it.height }
            val rest = (height - bottomHeight - headerHeight).coerceAtLeast(0)
            val main = contentM.map { it.measure(Constraints.fixed(width, rest)) }
            layout(width, height) {
                main.forEach { it.place(0, headerHeight) }
                header.forEach { it.place(0, 0) }
                bottom.forEach { it.place(0, height - bottomHeight) }
            }
        }
    }
}

@Composable
private fun RoomPages(
    count: Int,
    selected: Int,
    onSelected: (Int) -> Unit,
    swipeable: Boolean,
    content: @Composable (Int) -> Unit
) {
    if (count == 0) {
        content(0)
        return
    }
    val pager = rememberPagerState(initialPage = selected.coerceIn(0, count - 1)) { count }
    val reduced = rememberReducedMotion()
    val current by rememberUpdatedState(selected)
    val report by rememberUpdatedState(onSelected)
    LaunchedEffect(selected) {
        if (pager.currentPage != selected || pager.currentPageOffsetFraction != 0f) {
            if (reduced) pager.scrollToPage(selected) else pager.animateScrollToPage(selected)
        }
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.drop(1).collect { if (it != current) report(it) }
    }
    HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = swipeable, verticalAlignment = Alignment.Top) { page ->
        Box(Modifier.fillMaxSize()) { content(page) }
    }
}

@Composable
private fun RoomHeader(
    state: RoomHeaderState,
    title: String,
    onBack: (() -> Unit)?,
    status: String?,
    onStatusClick: (() -> Unit)?,
    largeTitle: Boolean,
    titleContent: (@Composable () -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    art: (@Composable () -> Unit)?,
    signature: (@Composable () -> Unit)?,
    tabs: List<RoomTab>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    rounded: Boolean
) {
    val colors = roomColors()
    val compactShown by remember(state) { derivedStateOf { state.collapsedFraction > 0.6f } }
    val gone by remember(state) { derivedStateOf { state.collapsedFraction >= 1f } }
    val drag = rememberScrollableState { state.drag(it) }
    val shape = if (rounded) RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp) else RoundedCornerShape(0.dp)
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.ground)
            // So the header can always be pushed away, even when it leaves no room for content.
            .scrollable(drag, Orientation.Vertical)
            .windowInsetsPadding(sides)
            .windowInsetsPadding(WindowInsets.statusBars),
        contents = listOf(
            {
                Capped {
                    BarRow(
                        ownWidth = titleContent == null,
                        back = { if (onBack != null) RoomIconButton(RoomIcons.Back, lString(R.string.room_back), onBack) },
                        actions = { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions) },
                        title = {
                            when {
                                titleContent != null -> titleContent()
                                !largeTitle -> Column {
                                    Text(title, style = RoomType.BarTitle, color = colors.ink, modifier = Modifier.semantics { heading() })
                                    if (status != null) StatusLine(status, onStatusClick)
                                }
                                else -> Text(
                                    title,
                                    style = RoomType.BarTitle,
                                    color = colors.ink,
                                    modifier = Modifier
                                        .graphicsLayer { alpha = ((state.collapsedFraction - 0.6f) / 0.4f).coerceIn(0f, 1f) }
                                        .then(if (compactShown) Modifier.semantics { heading() } else Modifier.clearAndSetSemantics {})
                                )
                            }
                        }
                    )
                }
            },
            {
                if (largeTitle || signature != null) {
                    // Nothing to read or press once it has slid away.
                    Box(if (gone) Modifier.clearAndSetSemantics {} else Modifier) { Capped {
                        Column(Modifier.fillMaxWidth()) {
                            if (largeTitle) TitleBlock(title, status, onStatusClick, art)
                            if (signature != null) Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { signature() }
                        }
                    } }
                }
            },
            {
                if (tabs.isNotEmpty()) {
                    Capped { RoomTabs(tabs, selectedTab, onTabSelected, Modifier.fillMaxWidth()) }
                }
            }
        )
    ) { (rowM, blockM, tabsM), constraints ->
        val width = constraints.maxWidth
        val free = Constraints(minWidth = width, maxWidth = width)
        val row = rowM.map { it.measure(free) }
        val block = blockM.map { it.measure(free) }
        val bar = tabsM.map { it.measure(free) }
        val rowHeight = row.sumOf { it.height }
        val barHeight = bar.sumOf { it.height }
        val full = block.sumOf { it.height }
        state.range = full
        val off = state.offset.coerceIn(0f, full.toFloat()).toInt()
        val room = if (constraints.hasBoundedHeight) (constraints.maxHeight - rowHeight - barHeight).coerceAtLeast(0) else full
        val visible = (full - off).coerceIn(0, room)
        val tail = if (tabs.isEmpty()) 16.dp.roundToPx() else 0
        val height = (rowHeight + visible + barHeight + tail).coerceAtMost(constraints.maxHeight)
        layout(width, height) {
            if (visible > 0) {
                block.forEach {
                    // Slides up under the icon row, clipped to what is left of it.
                    it.placeWithLayer(0, rowHeight - off) {
                        clip = true
                        this.shape = BlockWindow(off.toFloat(), visible.toFloat())
                        alpha = 1f - (state.collapsedFraction - 0.5f).coerceAtLeast(0f) * 2f
                    }
                }
            }
            row.forEach { it.place(0, 0) }
            bar.forEach { it.place(0, rowHeight + visible) }
        }
    }
}

private class BlockWindow(val top: Float, val height: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ) = androidx.compose.ui.graphics.Outline.Rectangle(
        androidx.compose.ui.geometry.Rect(0f, top, size.width, top + height)
    )
}

/**
 * The icon row: back, title, actions. With [ownWidth], a title whose longest word does not fit
 * between them moves to its own line below.
 */
@Composable
private fun BarRow(
    ownWidth: Boolean,
    back: @Composable () -> Unit,
    title: @Composable () -> Unit,
    actions: @Composable () -> Unit
) {
    Layout(
        contents = listOf(back, title, actions),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
    ) { (backM, titleM, actionsM), constraints ->
        val gap = 8.dp.roundToPx()
        val width = constraints.maxWidth
        val start = backM.firstOrNull()?.measure(Constraints())
        val end = actionsM.firstOrNull()?.measure(Constraints(maxWidth = width))
        val from = if (start == null) 0 else start.width + gap
        val between = (width - from - (end?.width?.let { if (it > 0) it + gap else 0 } ?: 0)).coerceAtLeast(0)
        val words = titleM.firstOrNull()
        val below = ownWidth && words != null && words.minIntrinsicWidth(Constraints.Infinity) > between
        val room = if (below) width else between
        val text = words?.measure(Constraints(minWidth = room, maxWidth = room))
        val top = maxOf(48.dp.roundToPx(), start?.height ?: 0, end?.height ?: 0, if (below) 0 else text?.height ?: 0)
        val height = if (below) top + (text?.height ?: 0) + gap / 2 else top
        layout(width, height) {
            start?.placeRelative(0, (top - start.height) / 2)
            end?.placeRelative(width - end.width, (top - end.height) / 2)
            text?.placeRelative(if (below) 0 else from, if (below) top + gap / 2 else (top - text.height) / 2)
        }
    }
}

@Composable
private fun Capped(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = MaxContent).fillMaxWidth()) { content() }
    }
}

@Composable
private fun TitleBlock(title: String, status: String?, onStatusClick: (() -> Unit)?, art: (@Composable () -> Unit)?) {
    val colors = roomColors()
    val large = LocalDensity.current.fontScale >= 1.3f
    // Drawings shrink first when text is large.
    val artSize = when {
        large -> 108.dp
        LocalConfiguration.current.screenWidthDp >= 600 -> 232.dp
        else -> 168.dp
    }
    Layout(
        contents = listOf(
            {
                Column(Modifier.padding(start = 20.dp, top = 12.dp, end = if (art == null) 20.dp else 8.dp, bottom = 4.dp)) {
                    Text(title, style = RoomType.Title, color = colors.ink, modifier = Modifier.semantics { heading() })
                    if (status != null) StatusLine(status, onStatusClick)
                }
            },
            { if (art != null) Box(Modifier.width(artSize).heightIn(max = artSize)) { art() } }
        )
    ) { (textM, artM), constraints ->
        val width = constraints.maxWidth
        val picture = artM.map { it.measure(Constraints(maxWidth = artSize.roundToPx(), maxHeight = artSize.roundToPx())) }
        val pictureWidth = picture.maxOfOrNull { it.width } ?: 0
        val textWidth = (width - pictureWidth).coerceAtLeast(0)
        val text = textM.map { it.measure(Constraints(minWidth = textWidth, maxWidth = textWidth)) }
        val height = maxOf(text.sumOf { it.height }, picture.maxOfOrNull { it.height } ?: 0)
        layout(width, height) {
            text.forEach { it.placeRelative(0, 0) }
            picture.forEach { it.placeRelative(width - pictureWidth, 0) }
        }
    }
}

@Composable
private fun StatusLine(status: String, onClick: (() -> Unit)?) {
    val colors = roomColors()
    Row(
        if (onClick == null) Modifier else Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("room_status"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(status, style = RoomType.Body, color = colors.ink, modifier = Modifier.weight(1f, fill = false))
        if (onClick != null) Icon(RoomIcons.ChevronEnd, null, Modifier.width(18.dp), tint = colors.ink)
    }
}

/** Rooms on screen, newest last. The newest decides the status bar icons. */
private object StatusBar {
    private val requests = LinkedHashMap<Any, Boolean>()
    private var before = false

    fun put(key: Any, window: Window, dark: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (requests.isEmpty()) before = controller.isAppearanceLightStatusBars
        requests[key] = dark
        controller.isAppearanceLightStatusBars = requests.values.last()
    }

    fun remove(key: Any, window: Window) {
        requests.remove(key)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            requests.values.lastOrNull() ?: before
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@Composable
private fun StatusBarIcons(dark: Boolean) {
    val view = LocalView.current
    val window = view.context.activity()?.window ?: return
    val key = remember { Any() }
    DisposableEffect(window) {
        onDispose { StatusBar.remove(key, window) }
    }
    LaunchedEffect(window, dark) { StatusBar.put(key, window, dark) }
}
