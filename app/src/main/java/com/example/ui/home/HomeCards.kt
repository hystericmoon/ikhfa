package com.example.ui.home

import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.example.R
import com.example.ui.art.DrawingState
import com.example.ui.art.LocalDrawInline
import com.example.ui.art.RoomDrawing
import com.example.ui.art.RoomPicture
import com.example.ui.art.drawMotionArt
import com.example.ui.art.rememberMotionArtClock
import com.example.ui.glass.GlassOn
import com.example.ui.glass.GlassPaint
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GlassScene
import com.example.ui.glass.LocalGlassOn
import com.example.ui.glass.LocalGlassScene
import com.example.ui.glass.PageGlow
import com.example.ui.glass.glass
import com.example.ui.glass.glassPaint
import com.example.ui.glass.rememberGlassColors
import com.example.ui.glass.rememberPageGlow
import com.example.ui.localization.lString
import kotlin.math.abs
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private val CardRadius = 38.dp
private val SheetRadius = 28.dp
private val SheetInset = 10.dp
private val RowPadding = 16.dp
private val CardSpacing = 12.dp
private val ShortWindowHeight = 380.dp
private val GemsSpace = 30.dp
private val GemsSpaceShort = 22.dp
/** A room card's sheet keeps its height from card to card, one line of text or two. */
private val MinSheetHeight = 124.dp
private val MaxCardWidth = 326.dp
private const val MaxCardRatio = 2.1f
private const val ParallaxDp = 28
/** The design is drawn on a card this size; everything scales from it. */
private const val DesignWidth = 326f
private const val DesignHeight = 612f
private const val SheetShare = 0.62f

/** Where a drawing hangs in the design card: the side of its square and its left and top. */
private class ArtPlace(val drawing: RoomDrawing, val size: Float, val x: Float, val y: Float)

private fun artPlace(card: HomeCard) = when (card) {
    HomeCard.TODAY -> ArtPlace(RoomDrawing.NUN, 270f, 28f, 26f)
    HomeCard.QURAN -> ArtPlace(RoomDrawing.MUSHAF, 270f, 28f, 92f)
    HomeCard.MEMORIZE -> ArtPlace(RoomDrawing.ROSETTE, 270f, 28f, 88f)
    HomeCard.PRACTICE -> ArtPlace(RoomDrawing.VOICE, 270f, 28f, 88f)
    HomeCard.HADITH -> ArtPlace(RoomDrawing.BOOKS, 270f, 28f, 100f)
}

/** The drawing's square inside a card of [card] pixels. */
private fun artRect(place: ArtPlace, card: Size, density: Float, short: Boolean, rtl: Boolean): Rect {
    if (short) {
        // Beside the words: whole, and centred in what the sheet leaves free.
        val free = card.width * (1f - SheetShare)
        val side = minOf(card.height, free) * 0.98f
        val centre = if (rtl) card.width - free / 2 else free / 2
        return Rect(Offset(centre - side / 2, (card.height - side) / 2), Size(side, side))
    }
    val width = card.width / density
    val height = card.height / density
    val scale = minOf(width / DesignWidth, height / DesignHeight)
    val side = place.size * scale
    val left = width / 2 + (place.x + place.size / 2 - DesignWidth / 2) * scale - side / 2
    val top = place.y * scale + (height - DesignHeight * scale).coerceAtLeast(0f) * 0.35f
    return Rect(Offset(left * density, top * density), Size(side * density, side * density))
}

/** Where each card sits in the row, in pixels. All cards are the same width. */
private class RowGeometry(val viewport: Int, val card: Int, val padding: Int, spacing: Int) {
    val step = card + spacing
    private val maxScroll =
        (2 * padding + HomeCard.entries.size * card + (HomeCard.entries.size - 1) * spacing - viewport)
            .coerceAtLeast(0)

    /** The scroll at which card [index] rests: centred, or against a margin at either end. */
    fun rest(index: Int): Int = (padding + index * step - (viewport - card) / 2).coerceIn(0, maxScroll)

    fun isFullyVisible(index: Int, scroll: Int): Boolean {
        val left = padding + index * step - scroll
        return left >= -1 && left + card <= viewport + 1
    }

    /** In a wide window several cards share the last resting place; the end belongs to the last one. */
    fun nearest(scroll: Int): Int =
        if (maxScroll > 0 && scroll >= maxScroll) HomeCard.entries.lastIndex
        else HomeCard.entries.indices.minBy { abs(rest(it) - scroll) }
}

/**
 * Today and the four destinations as one row of tall cards. A card that is only peeking is brought
 * to the centre by a tap, so swiping is never the only way to reach it.
 */
@Composable
internal fun HomeCardsRow(
    uiState: BentoHomeUiState,
    onToday: () -> Unit,
    today: TodayCardState,
    onResumeReading: () -> Unit,
    onOpenQuranHub: () -> Unit,
    onOpenMemorizationHub: () -> Unit,
    onOpenPracticeHub: () -> Unit,
    onOpenHadithHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val parallax = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var settledCard by rememberSaveable { mutableIntStateOf(0) }

    // All five drawings are asked for at once, the nearest card's first.
    val source = LocalHomePictures.current
    val first = remember { settledCard }
    val order = remember(first) { HomeCard.entries.sortedBy { abs(it.ordinal - first) } }
    val pictures = arrayOfNulls<State<RoomPicture?>>(HomeCard.entries.size)
    for (card in order) {
        key(card) {
            val drawing = artPlace(card).drawing
            val state = when (drawing) {
                RoomDrawing.ROSETTE -> DrawingState(juz = uiState.juzStrengths)
                RoomDrawing.BOOKS -> DrawingState(books = uiState.downloadedBooks)
                else -> DrawingState()
            }
            pictures[card.ordinal] = source.picture(drawing, state, card == HomeCard.TODAY)
        }
    }
    val current = remember { mutableIntStateOf(settledCard) }

    BoxWithConstraints(modifier = modifier) {
        val isShort = maxHeight - GemsSpaceShort < ShortWindowHeight
        val gemsSpace = if (isShort) GemsSpaceShort else GemsSpace
        val rowHeight = maxHeight - gemsSpace
        val cardWidth = if (isShort) {
            minOf(maxWidth * 0.8f, 520.dp)
        } else {
            minOf(maxWidth * (DesignWidth / 390f), MaxCardWidth)
        }
        val cardHeight = if (isShort) rowHeight else minOf(rowHeight, cardWidth * MaxCardRatio)
        val geometry = with(density) {
            RowGeometry(constraints.maxWidth, cardWidth.roundToPx(), RowPadding.roundToPx(), CardSpacing.roundToPx())
        }
        val currentGeometry by rememberUpdatedState(geometry)
        fun scroll() = listState.firstVisibleItemIndex * currentGeometry.step + listState.firstVisibleItemScrollOffset

        // After a rotation or resize the saved pixel offset is wrong; the saved card is not.
        LaunchedEffect(geometry.viewport, geometry.card) {
            listState.scrollToItem(settledCard, geometry.rest(settledCard) - settledCard * geometry.step)
        }
        LaunchedEffect(listState) {
            snapshotFlow { listState.isScrollInProgress }
                .drop(1)
                .filter { !it }
                .collect { settledCard = currentGeometry.nearest(scroll()) }
        }
        LaunchedEffect(listState) {
            snapshotFlow { currentGeometry.nearest(scroll()) }.collect { current.intValue = it }
        }

        // TalkBack's double tap always opens: its focus already says which card is meant.
        fun open(index: Int, action: () -> Unit) {
            val touchExploring = context.getSystemService(AccessibilityManager::class.java)
                ?.isTouchExplorationEnabled == true
            if (touchExploring || currentGeometry.isFullyVisible(index, scroll())) {
                action()
            } else {
                scope.launch {
                    val g = currentGeometry
                    listState.animateScrollToItem(index, g.rest(index) - index * g.step)
                }
            }
        }

        // Read while drawing only, so scrolling moves the drawing without recomposing.
        fun parallaxFraction(index: Int): Float {
            if (!parallax || isShort) return 0f
            val g = currentGeometry
            val away = ((g.rest(index) - scroll()).toFloat() / g.card).coerceIn(-1f, 1f)
            return if (rtl) -away else away
        }

        fun slide(index: Int): Float = parallaxFraction(index) * ParallaxDp * density.density

        // The markers stay under the cards, also where a tall window leaves room to spare.
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyRow(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Center),
                contentPadding = PaddingValues(horizontal = RowPadding),
                horizontalArrangement = Arrangement.spacedBy(CardSpacing),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .testTag("home_cards_row")
                    .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = HomeCard.entries.size) }
            ) {
                items(HomeCard.entries.size, key = { HomeCard.entries[it].name }) { index ->
                    val which = HomeCard.entries[index]
                    val picture = pictures[index]!!.value
                    val place = Modifier
                        .width(cardWidth)
                        .height(cardHeight)
                        .semantics { collectionItemInfo = CollectionItemInfo(0, 1, index, 1) }

                    if (which == HomeCard.TODAY) {
                        TodayCard(
                            today = today,
                            picture = picture,
                            isActive = current.intValue == index,
                            fade = parallax,
                            slide = { slide(index) },
                            parallaxFraction = { parallaxFraction(index) },
                            cardHeight = cardHeight,
                            short = isShort,
                            cardWidth = cardWidth,
                            onClick = { open(index, onToday) },
                            onResumeReading = { open(index, onResumeReading) },
                            modifier = place
                                .testTag("home_today_card")
                                // Not a button itself; only a peeking card reacts, by coming forward.
                                .pointerInput(index) { detectTapGestures { open(index) {} } }
                                .semantics { isTraversalGroup = true }
                        )
                    } else {
                        val title: String
                        val subtitle: String
                        val tag: String
                        val action: () -> Unit
                        when (which) {
                            HomeCard.QURAN -> {
                                val shownOnToday = today is TodayCardState.Continue ||
                                    (today as? TodayCardState.Review)?.resume != null
                                val surah = uiState.lastReadSurahName
                                val ayah = uiState.lastReadAyah
                                title = lString(R.string.home_bento_quran_title)
                                subtitle = if (!shownOnToday && surah != null && ayah != null) {
                                    lString(R.string.home_bento_quran_last_read, surah, ayah)
                                } else {
                                    lString(R.string.home_bento_quran_subtitle)
                                }
                                tag = "bento_card_quran"
                                action = onOpenQuranHub
                            }
                            HomeCard.MEMORIZE -> {
                                val complete = uiState.juzStrengths.count { it == JuzStrength.COMPLETE }
                                title = lString(R.string.home_bento_hifz_title)
                                subtitle = if (complete > 0) {
                                    lString(R.string.home_bento_hifz_juz, complete)
                                } else {
                                    lString(R.string.home_bento_hifz_track)
                                }
                                tag = "bento_card_memorization"
                                action = onOpenMemorizationHub
                            }
                            HomeCard.PRACTICE -> {
                                title = lString(R.string.home_bento_practice_title)
                                subtitle = lString(R.string.home_bento_practice_subtitle)
                                tag = "bento_card_practice"
                                action = onOpenPracticeHub
                            }
                            else -> {
                                title = lString(R.string.home_bento_hadith_title)
                                // The drawing shows the books on the phone in gold, so the words say it too.
                                val books = uiState.downloadedBooks.size
                                subtitle = if (books == 0) {
                                    lString(R.string.home_bento_hadith_subtitle, uiState.offlineHadithCount)
                                } else {
                                    lString(R.string.home_bento_hadith_subtitle_books, books, uiState.offlineHadithCount)
                                }
                                tag = "bento_card_hadith"
                                action = onOpenHadithHub
                            }
                        }
                        GlassArtCard(
                            card = which,
                            picture = picture,
                            isActive = current.intValue == index,
                            fade = parallax,
                            slide = { slide(index) },
                            parallaxFraction = { parallaxFraction(index) },
                            cardHeight = cardHeight,
                            short = isShort,
                            modifier = place
                                .testTag(tag)
                                .glass(GlassRole.CLEAR, CardRadius)
                                .clip(RoundedCornerShape(CardRadius))
                                .clickable(role = Role.Button) { open(index, action) }
                        ) { colors ->
                            FittedTitle(title, cardWidth, colors.ink)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.muted
                            )
                        }
                    }
                }
            }
            Gems(current = current, short = isShort)
        }
    }
}

/** One marker per card. The row already tells TalkBack where it is, so these say nothing. */
@Composable
private fun Gems(current: IntState, short: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val accent = if (dark) scheme.tertiary else scheme.primary
    val other = if (contrastOf(scheme.outline, scheme.background) >= 3f) scheme.outline else scheme.onSurfaceVariant
    Canvas(
        modifier = Modifier
            .padding(top = if (short) 6.dp else 14.dp)
            .size(width = 96.dp, height = 16.dp)
            .testTag("home_gems")
            .clearAndSetSemantics { }
    ) {
        val selected = current.intValue
        val gap = 8.dp.toPx()
        val widths = List(HomeCard.entries.size) { (if (it == selected) 16.dp else 9.dp).toPx() }
        var x = (size.width - widths.sum() - gap * (widths.size - 1)) / 2
        widths.forEachIndexed { index, width ->
            val middle = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x - width / 2 else x + width / 2, center.y)
            // The square inside its box, turned as in the logo.
            val side = width * 0.72f
            rotate(33f, middle) {
                drawRoundRect(
                    color = if (index == selected) accent else other,
                    topLeft = middle - Offset(side / 2, side / 2),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(side * 0.16f)
                )
            }
            x += width + gap
        }
    }
}

@Composable
private fun titleStyle(compact: Boolean) = with(MaterialTheme.typography) {
    val size = if (compact) 28 else 34
    headlineLarge.copy(
        fontSize = size.sp,
        lineHeight = (size * 1.18f).sp,
        letterSpacing = (-0.02).em,
        fontWeight = FontWeight.Bold,
        lineBreak = LineBreak.Heading
    )
}

/** A one-word title shrinks before it breaks in two. */
@Composable
private fun FittedTitle(title: String, width: Dp, color: Color) {
    var scale by remember(title, width, LocalDensity.current.fontScale) { mutableFloatStateOf(1f) }
    val style = titleStyle(compact = false)
    Text(
        text = title,
        style = style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale),
        color = color,
        onTextLayout = { if (it.lineCount > 1 && ' ' !in title && scale > 0.5f) scale *= 0.9f }
    )
}

/**
 * A tall clear-glass card: the drawing hangs inside and a frosted sheet lies across the bottom,
 * or down the far side in a short window. Words that do not fit scroll inside the sheet.
 */
@Composable
private fun GlassArtCard(
    card: HomeCard,
    picture: RoomPicture?,
    isActive: Boolean,
    fade: Boolean,
    slide: () -> Float,
    parallaxFraction: () -> Float,
    cardHeight: Dp,
    short: Boolean,
    modifier: Modifier = Modifier,
    words: @Composable ColumnScope.(GlassPaint) -> Unit
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current.density
    val inline = LocalDrawInline.current
    val place = remember(card) { artPlace(card) }
    // A picture that arrives late fades in; one already there is simply shown.
    val arrival = remember { Animatable(if (picture != null) 1f else 0f) }
    LaunchedEffect(picture != null) {
        if (picture != null) arrival.animateTo(1f, tween(300))
    }
    val clock = rememberMotionArtClock(
        isActive = isActive,
        animate = fade && !inline,
        hasLayers = picture?.layers != null
    )
    val hero = card == HomeCard.TODAY
    val currentSlide by rememberUpdatedState(slide)
    val currentFade by rememberUpdatedState(fade)
    val scene = remember { GlassScene({ currentSlide() }, { if (currentFade) arrival.value else 1f }) }
    // The sheet frosts the drawing over the card's own colour, not over the page.
    val pageGlow = rememberPageGlow()
    val solid = rememberGlassColors().paint(GlassRole.HERO).solid
    val ground = remember(pageGlow, solid) {
        if (hero) PageGlow(solid, Color.White, 0.10f, 0.06f) else pageGlow
    }
    SideEffect {
        scene.picture = picture
        scene.page = ground
    }

    Box(
        modifier = modifier.onGloballyPositioned {
            val origin = it.positionInRoot()
            val size = it.size.toSize()
            scene.origin = origin
            scene.pageSize = size
            scene.home = artRect(place, size, density, short, rtl).translate(origin)
        }
    ) {
        if (picture != null) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { translationX = slide() }
                    .testTag("home_art_${place.drawing.name.lowercase()}")
            ) {
                val rect = artRect(place, size, density, short, rtl)
                val baseAlpha = scene.fade()
                drawMotionArt(
                    picture = picture,
                    rect = rect,
                    entranceSec = clock.entranceSec.value,
                    ambientPhase = clock.ambientPhase.value,
                    parallaxFraction = parallaxFraction(),
                    baseAlpha = baseAlpha
                )
            }
        }
        CompositionLocalProvider(
            LocalGlassScene provides scene,
            LocalGlassOn provides GlassOn(hero = hero)
        ) {
            val role = if (hero) GlassRole.HERO else GlassRole.CARD
            val colors = glassPaint(role)
            val sheet = if (short) {
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(SheetInset)
                    .fillMaxWidth(SheetShare)
                    .fillMaxHeight()
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(SheetInset)
                    .fillMaxWidth()
                    .heightIn(
                        min = minOf(MinSheetHeight, cardHeight - SheetInset * 2),
                        max = cardHeight - SheetInset * 2
                    )
            }
            // Only the Today card keeps an inner glass box; the four room cards sit directly on their main glass card.
            val sheetChrome = if (hero) {
                sheet.testTag("home_sheet_${card.name.lowercase()}").glass(role, SheetRadius).clip(RoundedCornerShape(SheetRadius))
            } else {
                sheet.testTag("home_sheet_${card.name.lowercase()}")
            }
            Box(modifier = sheetChrome) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .then(if (short) Modifier.heightIn(min = cardHeight - SheetInset * 2) else Modifier)
                        .padding(horizontal = 18.dp, vertical = if (short) 12.dp else 18.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    CompositionLocalProvider(LocalGlassOn provides GlassOn(inGlass = true, hero = hero)) {
                        words(colors)
                    }
                }
            }
        }
    }
}

/** "3 due · 4-day streak"; the streak is left out at zero. */
@Composable
private fun dueLine(dueCount: Int, streakDays: Int): String {
    val due = if (dueCount > 0) {
        lString(R.string.home_due_count, dueCount)
    } else {
        lString(R.string.home_today_nothing_due)
    }
    return if (streakDays > 0) "$due · ${lString(R.string.widget_streak_days, streakDays)}" else due
}

@Composable
private fun TodayCard(
    today: TodayCardState,
    picture: RoomPicture?,
    isActive: Boolean,
    fade: Boolean,
    slide: () -> Float,
    parallaxFraction: () -> Float,
    cardHeight: Dp,
    short: Boolean,
    cardWidth: Dp,
    onClick: () -> Unit,
    onResumeReading: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title: String
    val line: String
    val action: String
    when (today) {
        is TodayCardState.Review -> {
            val item = today.item
            title = when {
                item == null || today.surahName == null ->
                    lString(R.string.home_today_due_for_review, today.dueCount)
                item.startAyah == item.endAyah ->
                    lString(R.string.home_today_review_ayah, today.surahName, item.startAyah)
                else ->
                    lString(R.string.home_today_review_range, today.surahName, item.startAyah, item.endAyah)
            }
            line = dueLine(today.dueCount, today.streakDays)
            action = lString(R.string.home_today_start_review)
        }
        is TodayCardState.Continue -> {
            title = lString(R.string.home_today_continue, today.place.label)
            line = dueLine(0, today.streakDays)
            action = lString(R.string.home_bento_quran_resume_cta)
        }
        TodayCardState.Start -> {
            title = lString(R.string.home_today_start_title)
            line = lString(R.string.home_today_start_line)
            action = lString(R.string.home_today_start_reading)
        }
    }
    // A title that would take three lines steps down a size.
    var compact by remember(title, cardWidth, LocalDensity.current.fontScale) { mutableStateOf(false) }

    GlassArtCard(
        card = HomeCard.TODAY,
        picture = picture,
        isActive = isActive,
        fade = fade,
        slide = slide,
        parallaxFraction = parallaxFraction,
        cardHeight = cardHeight,
        short = short,
        modifier = modifier.glass(GlassRole.HERO, CardRadius).clip(RoundedCornerShape(CardRadius))
    ) { colors ->
        val button = glassPaint(GlassRole.MAIN)
        Text(
            text = lString(R.string.home_today_label),
            style = MaterialTheme.typography.labelLarge,
            color = colors.muted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = titleStyle(compact || short).let {
                if (compact || short) it else it.copy(fontSize = 32.sp, lineHeight = 38.sp)
            },
            color = colors.ink,
            modifier = Modifier.semantics { heading() },
            onTextLayout = { if (it.lineCount > 2) compact = true }
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = line, style = MaterialTheme.typography.bodyLarge, color = colors.muted)
        Spacer(modifier = Modifier.height(if (short) 10.dp else 14.dp))
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = button.ink
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("home_today_button")
                .glass(GlassRole.MAIN, 26.dp)
        ) {
            Text(
                text = action,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
        }
        // Reading stays one tap away on days with reviews due.
        val resume = (today as? TodayCardState.Review)?.resume
        if (resume != null) {
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onResumeReading,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("home_today_resume")
            ) {
                Text(
                    text = lString(R.string.home_today_continue, resume.label),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
