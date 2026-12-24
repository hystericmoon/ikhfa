package com.example.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.R
import com.example.ui.home.HomeCard
import com.example.ui.home.HomeCardArt
import com.example.ui.home.JuzStrength
import com.example.ui.home.homeCardTone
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
import kotlinx.coroutines.launch

private class Page(val card: HomeCard, val title: Int, val line: Int)

private val PAGES = listOf(
    Page(HomeCard.QURAN, R.string.onboarding_read_title, R.string.onboarding_read_line),
    Page(HomeCard.PRACTICE, R.string.onboarding_hide_title, R.string.onboarding_hide_line),
    Page(HomeCard.MEMORIZE, R.string.onboarding_memorize_title, R.string.onboarding_memorize_line),
    Page(HomeCard.HADITH, R.string.onboarding_hadith_title, R.string.onboarding_hadith_line),
    Page(HomeCard.TODAY, R.string.onboarding_setup_title, R.string.onboarding_setup_line)
)

/** Ayat a day; the last choice is "no goal yet", which writes nothing. */
private val GOALS = listOf(5, 10, 20)

/** The memorize drawing is decoration here, not progress, so it is drawn evenly filled. */
private val ART_JUZ = List(30) { if (it < 12) JuzStrength.COMPLETE else JuzStrength.STARTED }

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
    val isDark = scheme.background.luminance() < 0.5f
    StatusBarIcons(dark = homeCardTone(PAGES[pager.currentPage].card, scheme, isDark).card.luminance() > 0.35f)

    BoxWithConstraints(Modifier.fillMaxSize().background(scheme.background)) {
        val wide = maxWidth > maxHeight
        val largeText = LocalDensity.current.fontScale >= 1.3f
        val screenHeight = maxHeight
        Column(Modifier.fillMaxSize()) {
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { index ->
                val page = PAGES[index]
                val setup = index == PAGES.lastIndex
                val words: @Composable () -> Unit = {
                    PageWords(page) {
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
                if (wide) {
                    Row(Modifier.fillMaxSize()) {
                        ArtBlock(
                            page.card,
                            isDark,
                            artHeight = screenHeight * 0.5f,
                            shape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp),
                            modifier = Modifier.weight(0.42f).fillMaxHeight()
                        )
                        Box(
                            Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) { words() }
                    }
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        val share = when {
                            setup -> 0.18f
                            largeText -> 0.28f
                            else -> 0.42f
                        }
                        ArtBlock(
                            page.card,
                            isDark,
                            artHeight = screenHeight * share,
                            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        words()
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

/** The room's color with its Home drawing. */
@Composable
private fun ArtBlock(
    card: HomeCard,
    isDark: Boolean,
    artHeight: Dp,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    val tone = homeCardTone(card, MaterialTheme.colorScheme, isDark)
    Box(
        modifier
            .clip(shape)
            .background(tone.card)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        HomeCardArt(card, tone, ART_JUZ, Modifier.height(artHeight).aspectRatio(240f / 236f, matchHeightConstraintsFirst = true))
    }
}

@Composable
private fun PageWords(page: Page, extra: @Composable () -> Unit) {
    val colors = roomColors()
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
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
}

/** A small picture of reciting: two words shown, two still covered. Covered words are not read out. */
@Composable
private fun CoveredWords() {
    val colors = roomColors()
    val spoken = lString(R.string.onboarding_covered_words)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .clearAndSetSemantics { contentDescription = spoken },
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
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
