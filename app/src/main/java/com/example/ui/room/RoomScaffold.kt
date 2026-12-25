package com.example.ui.room

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import androidx.compose.foundation.ExperimentalFoundationApi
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
import com.example.ui.localization.lString
import kotlinx.coroutines.flow.drop
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.example.ui.art.DrawingState
import com.example.ui.art.RoomDrawing
import com.example.ui.art.rememberRoomPicture
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.opticalGlassBackdropSource
import com.example.ui.components.rememberOpticalGlassBackdrop
import com.example.ui.glass.GlassOn
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GlassScene
import com.example.ui.glass.GlassSurfacePainter
import com.example.ui.glass.InGlass
import com.example.ui.glass.LocalGlassOn
import com.example.ui.glass.LocalGlassScene
import com.example.ui.glass.LocalGlassTier
import com.example.ui.glass.LocalPictureOverride
import com.example.ui.glass.PageGlow
import com.example.ui.glass.glass
import com.example.ui.glass.glassPaint
import com.example.ui.glass.pageGlow
import com.example.ui.glass.rememberGlassColors
import com.example.ui.glass.rememberGlassTier
import com.example.ui.glass.rememberPageGlow
import kotlin.math.roundToInt

/** How far the header has collapsed. Screens rarely need it beyond [expand] and [collapse]. */
@Stable
class RoomHeaderState internal constructor(initial: Float) {
    internal var offset by mutableFloatStateOf(initial)

    /** Pixels the header can give up; set while it is measured. */
    internal var range = 0

    /** The collapsed fraction at which the title appears in the icon row. */
    internal var titleFrom by mutableFloatStateOf(0.6f)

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

/**
 * The tabs as a segmented control: a track of glass with a thumb on the selected tab and a small gem
 * before its label. Equal widths when they fit, sideways scroll when they do not. With large text
 * (from 1.3) in a window at least 480dp high they wrap into rows instead.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoomTabs(
    tabs: List<RoomTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    val wraps = LocalDensity.current.fontScale >= 1.3f && LocalConfiguration.current.screenHeightDp >= 480
    Box(modifier.padding(horizontal = 10.dp).fillMaxWidth().glass(GlassRole.TRACK, 24.dp)) {
        InGlass {
            val colors = roomColors()
            val thumb = glassPaint(GlassRole.THUMB)
            val glass = rememberGlassColors()
            val at = animateFloatAsState(
                selected.toFloat(),
                if (rememberReducedMotion()) snap() else tween(250),
                label = "tab"
            )
            // x, y, width and height of each tab, for the thumb.
            val places = remember(tabs.size) { IntArray(tabs.size * 4) }
            val painter = remember { GlassSurfacePainter() }
            val gem = if (glass.dark) colors.gold else colors.accent
            Layout(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .horizontalScroll(scroll)
                    .drawBehind {
                        if (tabs.isEmpty()) return@drawBehind
                        val spot = at.value.coerceIn(0f, tabs.size - 1f)
                        val a = spot.toInt()
                        val b = (a + 1).coerceAtMost(tabs.size - 1)
                        val part = spot - a
                        fun between(k: Int) = places[a * 4 + k] + (places[b * 4 + k] - places[a * 4 + k]) * part
                        val x = between(0)
                        val y = between(1)
                        val w = between(2)
                        val h = between(3)
                        val edge = 4.dp.toPx()
                        inset(x, y + edge, size.width - x - w, size.height - y - h + edge) {
                            with(painter) {
                                paint(thumb, 20.dp.toPx(), false, false, glass.tier, glass.dark, true, null)
                            }
                        }
                    }
                    .selectableGroup(),
                content = {
                    tabs.forEachIndexed { index, tab ->
                        val on = index == selected
                        val reveal = remember { BringIntoViewRequester() }
                        if (on) LaunchedEffect(Unit) { reveal.bringIntoView() }
                        Row(
                            Modifier
                                .bringIntoViewRequester(reveal)
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .then(tab.testTag?.let { Modifier.testTag(it) } ?: Modifier)
                                .selectable(on, role = Role.Tab) { onSelect(index) }
                                // The gem takes its room from the padding, so widths hold still.
                                .padding(horizontal = if (on) 6.dp else 13.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (on) Gem(9.dp, gem, Modifier.padding(end = 5.dp))
                            Text(
                                tab.label,
                                style = RoomType.Tab.copy(fontSize = 14.sp),
                                color = if (on) colors.ink else colors.muted,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            ) { measurables, constraints ->
                val natural = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
                val room = constraints.minWidth
                // One row, which scrolls if it must, unless wrapping is allowed and every label fits.
                val rows = (if (wraps) tabRows(natural, room) else null) ?: listOf(natural.size)
                val widths = mutableListOf<Int>()
                rows.forEach { count -> widths += tabWidths(natural.subList(widths.size, widths.size + count), room) }
                val tall = measurables.indices.maxOfOrNull { measurables[it].minIntrinsicHeight(widths[it]) } ?: 0
                val height = maxOf(tall, 48.dp.roundToPx())
                val placed = measurables.mapIndexed { i, it -> it.measure(Constraints.fixed(widths[i], height)) }
                val width = if (rows.size > 1) room else maxOf(widths.sum(), room)
                layout(width, height * rows.size) {
                    var i = 0
                    rows.forEachIndexed { row, count ->
                        var x = 0
                        repeat(count) {
                            val item = placed[i]
                            places[i * 4] = if (layoutDirection == LayoutDirection.Rtl) width - x - item.width else x
                            places[i * 4 + 1] = row * height
                            places[i * 4 + 2] = item.width
                            places[i * 4 + 3] = height
                            item.placeRelative(x, row * height)
                            x += item.width
                            i++
                        }
                    }
                }
            }
        }
    }
}

/** Equal widths when the widest fits, else each its own plus an equal share of what is left. */
private fun tabWidths(natural: List<Int>, room: Int): List<Int> {
    val count = natural.size.coerceAtLeast(1)
    return when {
        (natural.maxOrNull() ?: 0) * count <= room -> List(natural.size) { room / count }
        natural.sum() <= room -> natural.map { it + (room - natural.sum()) / count }
        else -> natural
    }
}

/**
 * How many tabs go on each row, in order: as few rows as will hold them, then the split whose widest
 * row is narrowest. Null when one label is wider than the room by itself.
 */
internal fun tabRows(natural: List<Int>, room: Int): List<Int>? {
    if (natural.any { it > room }) return null
    // Every way to cut the tabs from [from] on into [rows] rows, with the width of the widest.
    fun split(from: Int, rows: Int): Pair<Int, List<Int>>? {
        if (rows == 1) {
            val wide = natural.subList(from, natural.size).sum()
            return if (wide <= room) wide to listOf(natural.size - from) else null
        }
        var best: Pair<Int, List<Int>>? = null
        for (end in from + 1..natural.size - rows + 1) {
            val first = natural.subList(from, end).sum()
            if (first > room) break
            val rest = split(end, rows - 1) ?: continue
            val wide = maxOf(first, rest.first)
            // On a tie the earlier row takes more.
            if (best == null || wide <= best.first) best = wide to (listOf(end - from) + rest.second)
        }
        return best
    }
    return (1..natural.size).firstNotNullOfOrNull { split(0, it)?.second }
}

private val MaxContent = 720.dp

/** The space between the title panel and the first thing in a list. Also the depth of its fade. */
val RoomContentTop = 12.dp

/** How much of the content a floating bar covers at the bottom. Add it to contentPadding. */
val LocalRoomBottomSpace = compositionLocalOf { 0.dp }

/** What a floating bar blurs: the room's content behind it. */
internal val LocalRoomBackdrop = compositionLocalOf<OpticalGlassBackdrop?> { null }

/** A drawing's size and place, in dp, on a window 390dp wide. */
private class Spot(val size: Float, val x: Float, val y: Float)

private fun spotOf(drawing: RoomDrawing, room: Room): Spot = when {
    room == Room.NEUTRAL -> Spot(270f, 112f, 6f)
    drawing == RoomDrawing.ROSETTE -> Spot(404f, -7f, 42f)
    drawing == RoomDrawing.BOOKS -> Spot(388f, 1f, 94f)
    drawing == RoomDrawing.VOICE -> Spot(420f, -15f, 30f)
    else -> Spot(400f, -5f, 28f)
}

private fun defaultDrawing(room: Room): RoomDrawing = when (room) {
    Room.QURAN, Room.NEUTRAL -> RoomDrawing.MUSHAF
    Room.MEMORIZE -> RoomDrawing.ROSETTE
    Room.PRACTICE, Room.COMMUTE -> RoomDrawing.VOICE
    Room.HADITH -> RoomDrawing.BOOKS
}

/** Where the title panel rests, from the top of an 844dp window. */
private fun panelTop(room: Room): Dp = when (room) {
    Room.QURAN, Room.HADITH -> 262.dp
    Room.MEMORIZE, Room.PRACTICE, Room.COMMUTE -> 312.dp
    Room.NEUTRAL -> 208.dp
}

/**
 * A room: the page, its drawing, a header and the content.
 *
 * The header is an icon row (back and [actions], at most two, or three with a [RoomMenu]), space for
 * the drawing, then one glass panel with the [title], [status], [signature], [titleAction] and
 * [tabs]. As the content scrolls up the drawing leaves first, then the title, keeping the tabs.
 * Content that scrolls (LazyColumn, verticalScroll) drives this by itself; add your own side
 * padding and [RoomContentTop]. The scaffold handles every window inset.
 *
 * @param largeTitle false puts the title (and status under it) in the icon row, for Reader,
 *   Memorize, Practice and Search; [signature] still collapses. Such rooms have no drawing.
 * @param titleContent replaces the title in the icon row (search field, range button). The large
 *   title, status and drawing are then left out.
 * @param fullColor the whole screen in the room colour (Practice, Commute).
 * @param swipeable false when a tab has its own sideways gesture.
 * @param headerVisible false hides the header (mushaf full page).
 * @param drawing the picture behind the top of the page, or null for none.
 * @param titleAction a pill at the end of the title.
 * @param floatingBar lies over the bottom of the content, usually a [RoomFloatBar].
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
    signature: (@Composable () -> Unit)? = null,
    tabs: List<RoomTab> = emptyList(),
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    swipeable: Boolean = true,
    fullColor: Boolean = false,
    headerVisible: Boolean = true,
    headerState: RoomHeaderState = rememberRoomHeaderState(),
    bottomBar: (@Composable () -> Unit)? = null,
    drawing: RoomDrawing? = defaultDrawing(room),
    drawingState: DrawingState = DrawingState(),
    titleAction: (@Composable () -> Unit)? = null,
    floatingBar: (@Composable () -> Unit)? = null,
    content: @Composable (tab: Int) -> Unit
) {
    val tone = rememberRoomTone(room)
    val scheme = MaterialTheme.colorScheme
    val onRoom = remember(tone, scheme) { toneColors(tone, scheme) }
    val paper = roomPaper()
    val body = if (fullColor) onRoom else paper
    val tier = rememberGlassTier()
    val schemeGlow = rememberPageGlow()
    val page = if (!fullColor) schemeGlow else remember(onRoom) {
        pageGlow(onRoom.ground, lerp(onRoom.ground, Color.White, 0.35f), listOf(onRoom.ink), 0.5f, 0.35f)
    }
    StatusBarIcons(dark = page.base.luminance() > 0.35f)

    val shown = if (headerVisible && largeTitle && titleContent == null && !fullColor) drawing else null
    val picture = if (shown == null) null else {
        val fake = LocalPictureOverride.current
        if (fake != null) fake(shown) else rememberRoomPicture(shown, drawingState).value
    }
    val scene = remember { GlassScene() }
    SideEffect {
        scene.picture = picture
        scene.page = page
    }
    val backdrop = if (floatingBar == null) null else rememberOpticalGlassBackdrop()
    var covered by remember { mutableStateOf(0.dp) }
    var contentAt by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)

    CompositionLocalProvider(
        LocalRoomTone provides tone,
        LocalGlassTier provides tier,
        LocalGlassScene provides scene,
        LocalGlassOn provides GlassOn(tone = if (fullColor) onRoom else null)
    ) {
        Layout(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { scene.origin = it.positionInRoot() }
                .drawBehind { clipRect { drawRoomBack(scene, page, size) } }
                .nestedScroll(headerState.connection),
            contents = listOf(
                {
                    if (headerVisible) {
                        CompositionLocalProvider(LocalRoomColors provides body, LocalContentColor provides body.ink) {
                            RoomHeader(
                                state = headerState,
                                scene = scene,
                                room = room,
                                title = title,
                                onBack = onBack,
                                status = status,
                                onStatusClick = onStatusClick,
                                largeTitle = largeTitle && titleContent == null,
                                titleContent = titleContent,
                                titleAction = titleAction,
                                actions = actions,
                                drawn = shown != null,
                                signature = signature,
                                tabs = tabs,
                                selectedTab = selectedTab,
                                onTabSelected = onTabSelected
                            )
                        }
                    }
                },
                {
                    CompositionLocalProvider(
                        LocalRoomColors provides body,
                        LocalContentColor provides body.ink,
                        LocalRoomBottomSpace provides if (floatingBar == null) 0.dp else covered
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .then(
                                    if (backdrop == null) Modifier else Modifier
                                        .onGloballyPositioned { contentAt = it.positionInRoot() }
                                        .opticalGlassBackdropSource(backdrop)
                                        // The bar blurs the page and drawing too, not only what lies on them.
                                        .drawBehind {
                                            clipRect {
                                                translate(scene.origin.x - contentAt.x, scene.origin.y - contentAt.y) {
                                                    drawRoomBack(scene, page, scene.pageSize)
                                                }
                                            }
                                        }
                                )
                                .then(if (headerVisible) Modifier.topFade() else Modifier)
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
                },
                {
                    if (floatingBar != null) {
                        CompositionLocalProvider(LocalRoomBackdrop provides backdrop, LocalGlassScene provides null) {
                            Box(
                                Modifier.fillMaxWidth().windowInsetsPadding(sides)
                                    .then(if (bottomBar == null) Modifier.windowInsetsPadding(bottomInsets) else Modifier),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    Modifier
                                        .widthIn(max = MaxContent)
                                        .fillMaxWidth()
                                        .onSizeChanged { covered = with(density) { it.height.toDp() } }
                                        .padding(16.dp)
                                ) { floatingBar() }
                            }
                        }
                    }
                }
            )
        ) { (headerM, contentM, bottomM, floatM), constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            scene.pageSize = Size(width.toFloat(), height.toFloat())
            scene.home = if (shown == null) Rect.Zero else {
                val spot = spotOf(shown, room)
                // Grows with the window up to 620dp, then stays centred over the content.
                val scale = minOf(width.toDp().value / 390f, 620f / spot.size)
                val side = (spot.size * scale).dp.toPx()
                val left = width / 2f + ((spot.x + spot.size / 2f - 195f) * scale).dp.toPx() - side / 2f
                val top = (spot.y * scale).dp.toPx()
                Rect(Offset(left, top) + scene.origin, Size(side, side))
            }
            val loose = Constraints(minWidth = width, maxWidth = width, maxHeight = height)
            val bottom = bottomM.map { it.measure(loose) }
            val bottomHeight = bottom.sumOf { it.height }
            val header = headerM.map { it.measure(loose.copy(maxHeight = (height - bottomHeight).coerceAtLeast(0))) }
            val headerHeight = header.sumOf { it.height }
            val rest = (height - bottomHeight - headerHeight).coerceAtLeast(0)
            val main = contentM.map { it.measure(Constraints.fixed(width, rest)) }
            val floating = floatM.map { it.measure(loose) }
            layout(width, height) {
                main.forEach { it.place(0, headerHeight) }
                header.forEach { it.place(0, 0) }
                bottom.forEach { it.place(0, height - bottomHeight) }
                floating.forEach { it.place(0, height - bottomHeight - it.height) }
            }
        }
    }
}

/** The page and the room's drawing, with the window's top left corner at the origin. */
private fun DrawScope.drawRoomBack(scene: GlassScene, page: PageGlow, pageSize: Size) {
    page.draw(this, pageSize)
    val picture = scene.picture ?: return
    val alpha = scene.alpha.floatValue
    val at = scene.home
    if (alpha <= 0f || at.isEmpty) return
    val origin = scene.origin
    drawImage(
        picture.sharp,
        dstOffset = IntOffset(
            (at.left - origin.x).roundToInt(),
            (at.top - origin.y - scene.shift.floatValue).roundToInt()
        ),
        dstSize = IntSize(at.width.roundToInt(), at.height.roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Medium
    )
}

/** Rows fade out as they pass under the header instead of being cut off. */
private fun Modifier.topFade(): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            val deep = RoomContentTop.toPx()
            val fade = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, deep)
            onDrawWithContent {
                drawContent()
                drawRect(fade, size = size.copy(height = deep), blendMode = BlendMode.DstIn)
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
    scene: GlassScene,
    room: Room,
    title: String,
    onBack: (() -> Unit)?,
    status: String?,
    onStatusClick: (() -> Unit)?,
    largeTitle: Boolean,
    titleContent: (@Composable () -> Unit)?,
    titleAction: (@Composable () -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    drawn: Boolean,
    signature: (@Composable () -> Unit)?,
    tabs: List<RoomTab>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val colors = roomColors()
    val compactShown by remember(state) { derivedStateOf { state.collapsedFraction > state.titleFrom } }
    val gone by remember(state) { derivedStateOf { state.collapsedFraction >= 1f } }
    val drag = rememberScrollableState { state.drag(it) }
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    val statusTop = WindowInsets.statusBars.getTop(LocalDensity.current)
    val large = LocalDensity.current.fontScale >= 1.3f
    val block = largeTitle || signature != null
    val overflow = remember { mutableStateOf(false) }

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            // A header taller than the window is cut at its edge. Otherwise the panel keeps its shadow.
            .graphicsLayer { clip = overflow.value }
            // So the header can always be pushed away, even when it leaves no room for content.
            .scrollable(drag, Orientation.Vertical)
            .windowInsetsPadding(sides)
            .windowInsetsPadding(WindowInsets.statusBars),
        contents = listOf(
            {
                Capped {
                    BarRow(
                        ownWidth = titleContent == null,
                        oneWord = ' ' !in title && (largeTitle || status == null),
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
                                        .graphicsLayer {
                                            val from = state.titleFrom
                                            alpha = ((state.collapsedFraction - from) / (1f - from)).coerceIn(0f, 1f)
                                        }
                                        .then(if (compactShown) Modifier.semantics { heading() } else Modifier.clearAndSetSemantics {})
                                )
                            }
                        }
                    )
                }
            },
            {
                if (block) {
                    // Nothing to read or press once it has slid away.
                    Box(if (gone) Modifier.clearAndSetSemantics {} else Modifier) {
                        InGlass {
                            Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = if (tabs.isEmpty()) 16.dp else 4.dp)) {
                                if (largeTitle) TitleBlock(title, status, onStatusClick, titleAction)
                                if (signature != null) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { signature() }
                            }
                        }
                    }
                }
            },
            {
                if (tabs.isNotEmpty()) {
                    InGlass {
                        RoomTabs(tabs, selectedTab, onTabSelected, Modifier.fillMaxWidth().padding(vertical = 10.dp))
                    }
                }
            },
            {
                if (block || tabs.isNotEmpty()) Box(Modifier.glass(GlassRole.CARD, 28.dp))
            }
        )
    ) { (rowM, blockM, tabsM, panelM), constraints ->
        val width = constraints.maxWidth
        val panelWidth = (minOf(width, MaxContent.roundToPx()) - 32.dp.roundToPx()).coerceAtLeast(0)
        val left = (width - panelWidth) / 2
        val row = rowM.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }
        val within = Constraints(minWidth = panelWidth, maxWidth = panelWidth)
        val body = blockM.map { it.measure(within) }
        val bar = tabsM.map { it.measure(within) }
        val rowHeight = row.sumOf { it.height }
        val barHeight = bar.sumOf { it.height }
        val full = body.sumOf { it.height }
        // The space the drawing shows in; less on short windows and with large text.
        val tall = if (constraints.hasBoundedHeight) constraints.maxHeight + statusTop else 844.dp.roundToPx()
        val short = ((tall.toDp() - 480.dp) / (844.dp - 480.dp)).coerceIn(0f, 1f)
        val space = when {
            !drawn || short <= 0f -> 0
            large -> 48.dp.roundToPx()
            else -> ((panelTop(room).roundToPx() - statusTop - rowHeight).coerceAtLeast(0) * short).toInt()
        }
        val gap = if (space == 0 && panelM.isNotEmpty()) 4.dp.roundToPx() else 0
        state.range = space + full
        // The title shows in the icon row only once the drawing has gone.
        state.titleFrom = if (space > 0) 0.9f else 0.6f
        val off = state.offset.coerceIn(0f, state.range.toFloat()).toInt()
        val art = (space - off).coerceAtLeast(0)
        val slid = (off - space).coerceAtLeast(0)
        val top = rowHeight + art + gap
        val free = if (constraints.hasBoundedHeight) (constraints.maxHeight - rowHeight - barHeight - gap).coerceAtLeast(0) else full
        val visible = (full - slid).coerceIn(0, free)
        val panelHeight = visible + barHeight
        val panel = panelM.map { it.measure(Constraints.fixed(panelWidth, panelHeight)) }
        val fraction = state.collapsedFraction
        scene.shift.floatValue = (space - art).toFloat()
        scene.alpha.floatValue = 1f - ((fraction - 0.35f) / 0.55f).coerceIn(0f, 1f)
        val height = (top + panelHeight).coerceAtMost(constraints.maxHeight)
        overflow.value = top + full - slid + barHeight > constraints.maxHeight
        layout(width, height) {
            if (panelHeight > 0) panel.forEach { it.place(left, top) }
            if (visible > 0) {
                body.forEach {
                    // Slides up under the icon row, clipped to what is left of it.
                    it.placeWithLayer(left, top - slid) {
                        clip = true
                        this.shape = BlockWindow(slid.toFloat(), visible.toFloat())
                        alpha = 1f - (if (full > 0) slid.toFloat() / full - 0.5f else 0f).coerceAtLeast(0f) * 2f
                    }
                }
            }
            row.forEach { it.place(0, 0) }
            bar.forEach { it.place(left, top + visible) }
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
    oneWord: Boolean,
    back: @Composable () -> Unit,
    title: @Composable () -> Unit,
    actions: @Composable () -> Unit
) {
    Layout(
        contents = listOf(back, title, actions),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
    ) { (backM, titleM, actionsM), constraints ->
        val gap = 8.dp.roundToPx()
        val width = constraints.maxWidth
        val start = backM.firstOrNull()?.measure(Constraints())
        val end = actionsM.firstOrNull()?.measure(Constraints(maxWidth = width))
        val from = if (start == null) 0 else start.width + gap
        val between = (width - from - (end?.width?.let { if (it > 0) it + gap else 0 } ?: 0)).coerceAtLeast(0)
        val words = titleM.firstOrNull()
        // A title of one word, such as Al-Qur'an, is never cut in two.
        val need = when {
            !ownWidth || words == null -> 0
            oneWord -> words.maxIntrinsicWidth(Constraints.Infinity)
            else -> words.minIntrinsicWidth(Constraints.Infinity)
        }
        val below = need > between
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

/** The large title and status, with [action] at the end, or under them when text is large. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitleBlock(title: String, status: String?, onStatusClick: (() -> Unit)?, action: (@Composable () -> Unit)?) {
    val colors = roomColors()
    val large = LocalDensity.current.fontScale >= 1.3f
    val words: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            Text(
                title,
                style = RoomType.Title.copy(fontSize = 32.sp, lineHeight = 38.sp),
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            if (status != null) StatusLine(status, onStatusClick)
        }
    }
    val pad = Modifier.fillMaxWidth().padding(start = 20.dp, end = if (action == null) 20.dp else 12.dp, bottom = 4.dp)
    if (action == null) {
        words(pad)
    } else if (large) {
        Column(pad, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            words(Modifier)
            action()
        }
    } else {
        Row(pad, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            words(Modifier.weight(1f))
            action()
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
        Text(status, style = RoomType.Body, color = colors.muted, modifier = Modifier.weight(1f, fill = false))
        if (onClick != null) Icon(RoomIcons.ChevronEnd, null, Modifier.width(18.dp), tint = colors.muted)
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
