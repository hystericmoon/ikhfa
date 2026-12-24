package com.example.ui.home

import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.localization.lString
import kotlin.math.abs
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(32.dp)
private val RowPadding = 16.dp
private val CardSpacing = 12.dp
private val ShortWindowHeight = 380.dp
private val MinArtHeight = 96.dp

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

    fun nearest(scroll: Int): Int = HomeCard.entries.indices.minBy { abs(rest(it) - scroll) }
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
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val tones = remember(scheme, isDark) { HomeCard.entries.map { homeCardTone(it, scheme, isDark) } }
    val parallax = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var settledCard by rememberSaveable { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = modifier) {
        val cardHeight = maxHeight
        val short = cardHeight < ShortWindowHeight
        val cardWidth = minOf(maxWidth * 0.8f, if (short) 520.dp else 340.dp)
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

        fun artModifier(index: Int): Modifier = if (!parallax) Modifier else Modifier.graphicsLayer {
            // Scroll state is read here only, so scrolling moves layers without recomposing.
            val g = currentGeometry
            val away = ((g.rest(index) - scroll()).toFloat() / g.card).coerceIn(-1f, 1f)
            val d = if (rtl) -away else away
            // Beside the words there is no room to slide without running into them.
            translationX = if (short) 0f else d * 46.dp.toPx()
            rotationZ = d * 7f
            scaleX = 1f - abs(d) * 0.12f
            scaleY = scaleX
        }

        LazyRow(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Center),
            contentPadding = PaddingValues(horizontal = RowPadding),
            horizontalArrangement = Arrangement.spacedBy(CardSpacing),
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_cards_row")
                .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = HomeCard.entries.size) }
        ) {
            items(HomeCard.entries.size, key = { HomeCard.entries[it].name }) { index ->
                val which = HomeCard.entries[index]
                val tone = tones[index]
                val art: @Composable (Modifier) -> Unit = { artLayout ->
                    HomeCardArt(which, tone, uiState.juzStrengths, artLayout.then(artModifier(index)))
                }
                val place = Modifier
                    .width(cardWidth)
                    .fillMaxHeight()
                    .semantics { collectionItemInfo = CollectionItemInfo(0, 1, index, 1) }

                if (which == HomeCard.TODAY) {
                    TodayCard(
                        today = today,
                        tone = tone,
                        cardHeight = cardHeight,
                        short = short,
                        cardWidth = cardWidth,
                        art = art,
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
                            subtitle = lString(R.string.home_bento_hadith_subtitle, uiState.offlineHadithCount)
                            tag = "bento_card_hadith"
                            action = onOpenHadithHub
                        }
                    }
                    CardSurface(
                        tone = tone,
                        cardHeight = cardHeight,
                        short = short,
                        art = art,
                        modifier = place
                            .testTag(tag)
                            .clip(CardShape)
                            .clickable(role = Role.Button) { open(index, action) }
                    ) {
                        Text(text = title, style = titleStyle(compact = false))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = subtitle, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun titleStyle(compact: Boolean) = with(MaterialTheme.typography) {
    (if (compact) headlineMedium else headlineLarge).copy(
        fontWeight = FontWeight.Bold,
        lineBreak = LineBreak.Heading
    )
}

/**
 * Art above the words, or beside them in a short window. The art gives up height to large text,
 * down to [MinArtHeight]; after that the card's content scrolls.
 */
@Composable
private fun CardSurface(
    tone: HomeCardTone,
    cardHeight: Dp,
    short: Boolean,
    art: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    words: @Composable () -> Unit
) {
    Surface(shape = CardShape, color = tone.card, contentColor = tone.ink, modifier = modifier) {
        if (short) {
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                art(Modifier.weight(0.6f).fillMaxHeight().padding(vertical = 12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = cardHeight)
                        .padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    words()
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                ArtOverWords(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = cardHeight)
                        .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 26.dp),
                    art = { art(Modifier) },
                    words = words
                )
            }
        }
    }
}

/** The words take what they need; the art gets the rest of the card, but never under [MinArtHeight]. */
@Composable
private fun ArtOverWords(
    modifier: Modifier,
    art: @Composable () -> Unit,
    words: @Composable () -> Unit
) {
    Layout(
        contents = listOf(art, { Column(modifier = Modifier.padding(top = 14.dp)) { words() } }),
        modifier = modifier
    ) { (artMeasurables, wordMeasurables), constraints ->
        val width = constraints.maxWidth
        val text = wordMeasurables.first().measure(constraints.copy(minHeight = 0))
        val artHeight = maxOf(MinArtHeight.roundToPx(), constraints.minHeight - text.height)
        val picture = artMeasurables.first().measure(
            Constraints.fixed(width, artHeight)
        )
        layout(width, artHeight + text.height) {
            picture.placeRelative(0, 0)
            text.placeRelative(0, artHeight)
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
    tone: HomeCardTone,
    cardHeight: Dp,
    short: Boolean,
    cardWidth: Dp,
    art: @Composable (Modifier) -> Unit,
    onClick: () -> Unit,
    onResumeReading: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    // A dark theme's primary is its light accent: right for the button, glaring as a whole card.
    val isDark = colorScheme.background.luminance() < 0.5f
    val buttonColor = if (isDark) colorScheme.primary else colorScheme.onPrimary
    val buttonContent = if (isDark) colorScheme.onPrimary else colorScheme.primary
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

    CardSurface(
        tone = tone,
        cardHeight = cardHeight,
        short = short,
        art = art,
        modifier = modifier
    ) {
        Text(text = lString(R.string.home_today_label), style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = titleStyle(compact || short),
            onTextLayout = { if (it.lineCount > 2) compact = true }
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = line, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(if (short) 10.dp else 18.dp))
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonColor,
                contentColor = buttonContent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("home_today_button")
        ) {
            Text(
                text = action,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
        }
        // Reading stays one tap away on days with reviews due.
        val resume = (today as? TodayCardState.Review)?.resume
        if (resume != null) {
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onResumeReading,
                colors = ButtonDefaults.textButtonColors(contentColor = tone.ink),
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
