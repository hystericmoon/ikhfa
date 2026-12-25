package com.example.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.R
import com.example.ui.art.DrawingState
import com.example.ui.art.LocalDrawInline
import com.example.ui.art.RoomDrawing
import com.example.ui.art.RoomPicture
import com.example.ui.art.drawMotionArt
import com.example.ui.art.rememberMotionArtClock
import com.example.ui.art.rememberRoomPicture
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassScene
import com.example.ui.glass.LocalGlassScene
import com.example.ui.glass.rememberPageGlow
import com.example.ui.home.JuzStrength
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.rememberReducedMotion
import com.example.ui.room.roomColors
import com.example.ui.theme.AmiriQuranFontFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private class Page(
    val drawing: RoomDrawing,
    val title: Int,
    val line: Int,
    val state: DrawingState = DrawingState()
)

/** The drawings that show progress get a sample of it: three juz done, a fourth begun, six books. */
private val SAMPLE_JUZ = List(30) {
    when {
        it < 3 -> JuzStrength.COMPLETE
        it == 3 -> JuzStrength.STARTED
        else -> JuzStrength.UNTOUCHED
    }
}

private val PAGES = listOf(
    Page(RoomDrawing.MUSHAF, R.string.onboarding_read_title, R.string.onboarding_read_line),
    Page(RoomDrawing.VOICE, R.string.onboarding_hide_title, R.string.onboarding_hide_line),
    Page(
        RoomDrawing.ROSETTE, R.string.onboarding_memorize_title, R.string.onboarding_memorize_line,
        DrawingState(juz = SAMPLE_JUZ)
    ),
    Page(
        RoomDrawing.BOOKS, R.string.onboarding_hadith_title, R.string.onboarding_hadith_line,
        DrawingState(books = (0..5).toSet())
    ),
    Page(RoomDrawing.NUN, R.string.onboarding_setup_title, R.string.onboarding_setup_line)
)

/** Ayat a day; the last choice is "no goal yet", which writes nothing. */
private val GOALS = listOf(5, 10, 20)

/**
 * Five pages shown once. [onDailyGoalChosen] is called, before [onFinished], only when a number of
 * ayat was picked on the last page.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onDailyGoalChosen: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val pager = rememberPagerState(pageCount = { PAGES.size })
    val scope = rememberCoroutineScope()
    val reduced = rememberReducedMotion()
    var micGranted by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var micDenied by rememberSaveable { mutableStateOf(false) }
    var goal by rememberSaveable { mutableIntStateOf(-1) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
        micDenied = !granted
    }
    val finish: () -> Unit = {
        GOALS.getOrNull(goal)?.let(onDailyGoalChosen)
        onFinished()
    }

    val scheme = MaterialTheme.colorScheme
    val glow = rememberPageGlow()
    StatusBarIcons(dark = scheme.background.luminance() > 0.35f)
    // Where the page lies, so a card's glass can show the same glow behind it.
    var origin by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(Size.Zero) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                origin = it.positionInRoot()
                size = it.size.toSize()
            }
            .drawBehind { glow.draw(this, this.size) }
    ) {
        val wide = maxWidth > maxHeight
        val largeText = LocalDensity.current.fontScale >= 1.3f
        Column(Modifier.fillMaxSize()) {
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { index ->
                val page = PAGES[index]
                val setup = index == PAGES.lastIndex
                val picture = rememberRoomPicture(page.drawing, page.state).value
                val scene = remember { GlassScene() }
                SideEffect {
                    scene.picture = picture
                    scene.page = glow
                    scene.origin = origin
                    scene.pageSize = size
                }
                val words: @Composable (Modifier) -> Unit = { modifier ->
                    CompositionLocalProvider(LocalGlassScene provides scene) {
                        PageWords(page, modifier) {
                            if (index == 1) CoveredWords()
                            if (setup) {
                                Setup(
                                    micGranted = micGranted,
                                    micDenied = micDenied,
                                    onAllowMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                    goal = goal,
                                    onGoal = { goal = it }
                                )
                            }
                        }
                    }
                }
                // The scrolling part ends above the buttons, so nothing is ever under them.
                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    if (wide) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(0.42f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                PageArt(
                                    picture = picture,
                                    scene = scene,
                                    isActive = pager.currentPage == index,
                                    animate = !reduced,
                                    modifier = Modifier.fillMaxSize().padding(8.dp).aspectRatio(1f)
                                )
                            }
                            Column(
                                Modifier.weight(0.58f).fillMaxHeight().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.Center
                            ) { words(Modifier.padding(vertical = 8.dp)) }
                        }
                    } else {
                        // The setup page has the most to say, so its drawing is smaller. No drawing is so
                        // large that its foot shows below the card.
                        val side = minOf(maxWidth, maxHeight * if (setup) 0.46f else 0.72f, 560.dp)
                        val over = when {
                            setup -> 0.62f
                            largeText -> 0.6f
                            else -> 0.8f
                        }
                        // Spare height is shared above and below. The usual height of the words is
                        // enough for that, and keeps the drawings level from page to page.
                        val usual = when {
                            setup -> 430.dp
                            largeText -> 340.dp
                            else -> 200.dp
                        }
                        val top = ((maxHeight - side * over - usual) / 2).coerceAtLeast(0.dp)
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = top)) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                                PageArt(
                                    picture = picture,
                                    scene = scene,
                                    isActive = pager.currentPage == index,
                                    animate = !reduced,
                                    modifier = Modifier.requiredSize(side)
                                )
                                words(Modifier.padding(top = side * over, bottom = 8.dp))
                            }
                        }
                    }
                }
            }

            val last = pager.currentPage == PAGES.lastIndex
            val next: @Composable (Modifier) -> Unit = { modifier ->
                RoomButton(
                    lString(if (last) R.string.onboarding_get_started else R.string.onboarding_next),
                    onClick = {
                        if (last) {
                            finish()
                        } else {
                            scope.launch {
                                val target = pager.currentPage + 1
                                if (reduced) pager.scrollToPage(target) else pager.animateScrollToPage(target)
                            }
                        }
                    },
                    modifier = modifier.testTag("onboarding_primary_btn")
                )
            }
            val skip: @Composable (Modifier) -> Unit = { modifier ->
                RoomButton(
                    lString(R.string.onboarding_skip),
                    finish,
                    modifier.testTag("onboarding_skip_btn"),
                    RoomButtonStyle.TEXT
                )
            }
            val bottom = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 8.dp)
            if (wide) {
                Row(bottom, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    skip(Modifier)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { PageMarks(pager.currentPage) }
                    next(Modifier.widthIn(min = 200.dp))
                }
            } else {
                Column(bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                    PageMarks(pager.currentPage)
                    next(Modifier.padding(top = 10.dp).widthIn(max = 560.dp).fillMaxWidth())
                    skip(Modifier)
                }
            }
        }
    }
}

/** The page's drawing. It tells [scene] where it lies, so the glass over it can show it. */
@Composable
private fun PageArt(
    picture: RoomPicture?,
    scene: GlassScene,
    isActive: Boolean,
    animate: Boolean,
    modifier: Modifier
) {
    val inline = LocalDrawInline.current
    val clock = rememberMotionArtClock(
        isActive = isActive,
        animate = animate && !inline,
        hasLayers = picture?.layers != null
    )
    Canvas(modifier.onGloballyPositioned { scene.home = Rect(it.positionInRoot(), it.size.toSize()) }) {
        if (picture != null) {
            drawMotionArt(
                picture = picture,
                rect = Rect(Offset.Zero, size),
                entranceSec = clock.entranceSec.value,
                ambientPhase = clock.ambientPhase.value,
                parallaxFraction = 0f,
                baseAlpha = 1f
            )
        }
    }
}

@Composable
private fun PageWords(page: Page, modifier: Modifier, extra: @Composable () -> Unit) {
    GlassCard(
        modifier
            .padding(horizontal = 12.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
    ) {
        val colors = roomColors()
        Text(
            lString(page.title),
            style = RoomType.Title,
            color = colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            lString(page.line),
            style = RoomType.Body.copy(fontSize = 17.sp, lineHeight = 25.sp),
            color = colors.ink,
            modifier = Modifier.padding(top = 8.dp)
        )
        extra()
    }
}

/** A small picture of reciting: two words shown, two still covered. Covered words are not read out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoveredWords() {
    val colors = roomColors()
    val spoken = lString(R.string.onboarding_covered_words)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .clearAndSetSemantics { contentDescription = spoken },
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            listOf("بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَـٰنِ", "ٱلرَّحِيمِ").forEachIndexed { index, word ->
                val covered = index >= 2
                // A covered word keeps its place: a bar is drawn where it would be, not over it.
                val bar = if (index == 2) colors.accent else colors.outline
                Text(
                    word,
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 26.sp,
                    lineHeight = 48.sp,
                    style = RoomType.Body.copy(fontFamily = AmiriQuranFontFamily, localeList = LocaleList("ar")),
                    color = if (covered) Color.Transparent else colors.ink,
                    maxLines = 1,
                    softWrap = false,
                    modifier = if (!covered) Modifier else Modifier.drawBehind {
                        val tall = size.height * 0.5f
                        drawRoundRect(bar, Offset(0f, (size.height - tall) / 2), Size(size.width, tall), CornerRadius(10.dp.toPx()))
                    }
                )
            }
        }
    }
}

@Composable
private fun Setup(
    micGranted: Boolean,
    micDenied: Boolean,
    onAllowMic: () -> Unit,
    goal: Int,
    onGoal: (Int) -> Unit
) {
    val colors = roomColors()
    RoomButton(
        lString(if (micGranted) R.string.onboarding_mic_granted else R.string.onboarding_allow_mic),
        onAllowMic,
        Modifier.fillMaxWidth().padding(top = 16.dp).testTag("onboarding_allow_mic_btn"),
        RoomButtonStyle.SECONDARY,
        icon = if (micGranted) RoomIcons.Check else RoomIcons.Mic,
        enabled = !micGranted
    )
    if (!micGranted) {
        Text(
            lString(if (micDenied) R.string.onboarding_mic_denied else R.string.onboarding_mic_without),
            style = RoomType.Small,
            color = colors.ink,
            modifier = Modifier.padding(top = 8.dp).testTag("onboarding_mic_note")
        )
    }
    Text(
        lString(R.string.onboarding_mic_privacy),
        style = RoomType.Small,
        color = colors.muted,
        modifier = Modifier.padding(top = 8.dp)
    )
    RoomHeading(lString(R.string.onboarding_goal_heading))
    // Two to a row, so no label breaks inside a word.
    val options = GOALS.map { lString(R.string.onboarding_goal_ayat, it) } + lString(R.string.onboarding_goal_none)
    val tags = GOALS.map { "onboarding_goal_$it" } + "onboarding_goal_none"
    options.indices.chunked(2).forEach { row ->
        RoomChoice(
            options = row.map { options[it] },
            selected = row.indexOf(goal),
            onSelect = { onGoal(row[it]) },
            modifier = Modifier.padding(bottom = 8.dp),
            testTags = row.map { tags[it] }
        )
    }
}

/** One gem a page, the current one solid; read out as one "Page 2 of 5". */
@Composable
private fun PageMarks(current: Int) {
    val colors = roomColors()
    val spoken = lString(R.string.onboarding_page_of, current + 1, PAGES.size)
    Row(
        Modifier
            .testTag("onboarding_page_marks")
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(PAGES.size) { index ->
            Canvas(Modifier.size(14.dp)) {
                if (index == current) drawGem(colors.accent, center, size.minDimension)
                else drawGem(colors.outline, center, size.minDimension, stroke = 1.8.dp.toPx())
            }
        }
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
    SideEffect {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = dark
    }
}
