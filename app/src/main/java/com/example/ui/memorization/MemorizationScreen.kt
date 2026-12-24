package com.example.ui.memorization

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DailyGoalType
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.memorization.AdaptivePlanProgress
import com.example.memorization.ReviewQueueItem
import com.example.memorization.SabaqSabqiManzilPlan
import com.example.memorization.SpacedRepetition
import com.example.memorization.WeakSpotAyah
import com.example.ui.components.MemorizationHubTab
import com.example.ui.localization.lString
import com.example.ui.room.GemDots
import com.example.ui.room.JuzFlower
import com.example.ui.room.Room
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomEmpty
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomPlayButton
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomTab
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.roomColors
import com.example.ui.theme.AmiriQuranFontFamily

/** Pure display model for today's goal gems (max 10 gems, else a progress bar). */
internal data class GoalGemModel(
    val filled: Int,
    val total: Int,
    val isBar: Boolean,
    val goalMet: Boolean
)

internal fun goalGemModel(achieved: Int, target: Int): GoalGemModel {
    val safeTarget = target.coerceAtLeast(1)
    val safeAchieved = achieved.coerceAtLeast(0)
    return GoalGemModel(
        filled = safeAchieved.coerceAtMost(safeTarget),
        total = safeTarget,
        isBar = safeTarget > 10,
        goalMet = safeAchieved >= safeTarget
    )
}

/** Real activity state for each of the last 7 days; days before first use are never shown as missed. */
internal enum class WeekDayState { BEFORE_START, OPEN, ACTIVE, REST_DAY }

internal fun weekDayStates(
    todayEpochDay: Long,
    activeDays: Set<Long>,
    firstActiveEpochDay: Long?,
    shieldUsedEpochDay: Long
): List<WeekDayState> {
    if (todayEpochDay <= 0L) return List(7) { WeekDayState.BEFORE_START }
    val startDay = todayEpochDay - 6L
    return (0..6).map { offset ->
        val day = startDay + offset
        when {
            day in activeDays -> WeekDayState.ACTIVE
            shieldUsedEpochDay > 0L && day == shieldUsedEpochDay -> WeekDayState.REST_DAY
            firstActiveEpochDay == null || day < firstActiveEpochDay -> WeekDayState.BEFORE_START
            else -> WeekDayState.OPEN
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemorizationScreen(
    viewModel: MemorizationViewModel,
    preferences: ReaderPreferences,
    activeTab: MemorizationHubTab = MemorizationHubTab.TODAY,
    onSelectTab: (MemorizationHubTab) -> Unit = {},
    onUpdateDailyGoal: (DailyGoalType, Int) -> Unit,
    onActivateStreakShield: () -> Unit,
    onStartReviewRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit = { _, _ -> },
    onNavigateBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreatePlanDialog by rememberSaveable { mutableStateOf(false) }
    var showEditGoalDialog by rememberSaveable { mutableStateOf(false) }

    val effectiveStreakDays = remember(
        state.activeSessionDays,
        state.todayEpochDay,
        state.streakDays,
        preferences.streakShieldUsedEpochDay
    ) {
        if (state.todayEpochDay > 0L) {
            SpacedRepetition.calculateStreakDaysWithShield(
                activeEpochDays = state.activeSessionDays,
                todayEpochDay = state.todayEpochDay,
                shieldEpochDay = preferences.streakShieldUsedEpochDay
            )
        } else {
            state.streakDays
        }
    }

    val tabs = listOf(
        RoomTab(lString(R.string.memorize_tab_today), "memorize_tab_today"),
        RoomTab(lString(R.string.memorize_tab_plans), "memorize_tab_plans"),
        RoomTab(lString(R.string.memorize_tab_weak), "memorize_tab_weak"),
        RoomTab(lString(R.string.memorize_tab_map), "memorize_tab_map")
    )

    val largeFont = LocalDensity.current.fontScale >= 1.3f
    val flowerSize = if (largeFont) 248.dp else 272.dp
    val flowerCd = lString(R.string.memorize_juz_flower_cd, state.completedJuzCount)

    RoomScaffold(
        room = Room.MEMORIZE,
        title = lString(R.string.room_memorize_title),
        onBack = onNavigateBack,
        largeTitle = false,
        actions = {
            if (activeTab == MemorizationHubTab.PLANS) {
                RoomIconButton(
                    icon = RoomIcons.Add,
                    contentDescription = lString(R.string.pace_planner_add_btn),
                    onClick = { showCreatePlanDialog = true },
                    modifier = Modifier.testTag("add_pace_plan_btn")
                )
            } else {
                RoomIconButton(
                    icon = RoomIcons.Queue,
                    contentDescription = lString(R.string.memorize_tab_plans),
                    onClick = { onSelectTab(MemorizationHubTab.PLANS) },
                    modifier = Modifier.testTag("memorize_header_plans_btn")
                )
            }
        },
        signature = {
            val colors = roomColors()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(32.dp))
                        .clickable(role = Role.Button) { onSelectTab(MemorizationHubTab.MASTERY_MAP) }
                        .semantics { contentDescription = flowerCd }
                        .testTag("memorize_juz_flower"),
                    contentAlignment = Alignment.Center
                ) {
                    JuzFlower(
                        strengths = state.juzStrengths,
                        modifier = Modifier.size(flowerSize)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clearAndSetSemantics {}
                        ) {
                            Text(
                                text = state.completedJuzCount.toString(),
                                style = RoomType.Title.copy(
                                    fontSize = if (largeFont) 32.sp else 48.sp,
                                    lineHeight = if (largeFont) 36.sp else 52.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = colors.ink
                            )
                            Text(
                                text = lString(R.string.memorize_of_30_juz),
                                style = RoomType.Small.copy(
                                    fontSize = if (largeFont) 10.sp else 14.sp,
                                    lineHeight = if (largeFont) 13.sp else 20.sp
                                ),
                                color = colors.ink
                            )
                        }
                    }
                }
            }
        },
        tabs = tabs,
        selectedTab = activeTab.ordinal,
        onTabSelected = { onSelectTab(MemorizationHubTab.entries[it]) },
        swipeable = activeTab != MemorizationHubTab.MASTERY_MAP
    ) { tabIndex ->
        when (MemorizationHubTab.entries[tabIndex]) {
            MemorizationHubTab.TODAY -> {
                MemorizeTodayTab(
                    state = state,
                    effectiveStreakDays = effectiveStreakDays,
                    preferences = preferences,
                    onEditGoal = { showEditGoalDialog = true },
                    onActivateShield = onActivateStreakShield,
                    onStartReviewRecite = onStartReviewRecite,
                    onOpenMap = { onSelectTab(MemorizationHubTab.MASTERY_MAP) }
                )
            }

            MemorizationHubTab.PLANS -> {
                MemorizePlansTab(
                    plans = state.planProgressList,
                    onAddPlan = { showCreatePlanDialog = true },
                    onDeletePlan = viewModel::deletePlan,
                    onPracticePlan = { planId ->
                        state.planPracticeRanges[planId]?.let {
                            onStartReviewRecite(it.surah, it.startAyah, it.endAyah)
                        }
                    }
                )
            }

            MemorizationHubTab.WEAK_SPOTS -> {
                MemorizeWeakSpotsTab(
                    weakSpots = state.weakSpots,
                    surahMap = state.surahMap,
                    onDrill = { spot ->
                        val maxA = state.surahMap[spot.surah]?.ayahCount ?: spot.ayah
                        onStartReviewRecite(
                            spot.surah,
                            (spot.ayah - 1).coerceAtLeast(1),
                            (spot.ayah + 1).coerceAtMost(maxA)
                        )
                    }
                )
            }

            MemorizationHubTab.MASTERY_MAP -> {
                MasteryMapContent(
                    viewModel = viewModel,
                    streakShieldUsedEpochDay = preferences.streakShieldUsedEpochDay,
                    onOpenReader = onOpenReader,
                    onOpenRecite = onStartReviewRecite,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (showCreatePlanDialog) {
        CreatePacePlanDialog(
            surahMap = state.surahMap,
            onCreateJuzPlan = viewModel::createJuzPlan,
            onCreateSurahPlan = viewModel::createSurahPlan,
            onDismiss = { showCreatePlanDialog = false }
        )
    }

    if (showEditGoalDialog) {
        DailyGoalEditorSheet(
            currentType = preferences.dailyGoalType,
            currentTarget = preferences.dailyGoalTarget,
            onSave = { newType, newTarget ->
                showEditGoalDialog = false
                onUpdateDailyGoal(newType, newTarget)
            },
            onDismiss = { showEditGoalDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemorizeTodayTab(
    state: MemorizationUiState,
    effectiveStreakDays: Int,
    preferences: ReaderPreferences,
    onEditGoal: () -> Unit,
    onActivateShield: () -> Unit,
    onStartReviewRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenMap: () -> Unit
) {
    val colors = roomColors()
    val (achieved, _) = remember(
        preferences.dailyGoalType,
        preferences.dailyGoalTarget,
        state.todayAyatCount,
        state.todayDurationSeconds
    ) {
        QuranScriptFormatter.computeDailyGoalProgress(
            goalType = preferences.dailyGoalType,
            goalTarget = preferences.dailyGoalTarget,
            todayAyatCount = state.todayAyatCount,
            todayDurationSeconds = state.todayDurationSeconds
        )
    }
    val unitLabel = when (preferences.dailyGoalType) {
        DailyGoalType.AYAT -> lString(R.string.goal_unit_ayat)
        DailyGoalType.PAGES -> lString(R.string.goal_unit_pages)
        DailyGoalType.MINUTES -> lString(R.string.goal_unit_minutes)
    }
    val goalModel = remember(achieved, preferences.dailyGoalTarget) {
        goalGemModel(achieved, preferences.dailyGoalTarget)
    }
    val weekStates = remember(
        state.todayEpochDay,
        state.activeSessionDays,
        state.firstActiveEpochDay,
        preferences.streakShieldUsedEpochDay
    ) {
        weekDayStates(
            todayEpochDay = state.todayEpochDay,
            activeDays = state.activeSessionDays,
            firstActiveEpochDay = state.firstActiveEpochDay,
            shieldUsedEpochDay = preferences.streakShieldUsedEpochDay
        )
    }
    val shieldActiveToday = state.todayEpochDay > 0L &&
        SpacedRepetition.isStreakShieldActiveToday(
            shieldUsedEpochDay = preferences.streakShieldUsedEpochDay,
            todayEpochDay = state.todayEpochDay
        )
    val shieldReady = state.todayEpochDay > 0L &&
        SpacedRepetition.isStreakShieldReady(
            shieldUsedEpochDay = preferences.streakShieldUsedEpochDay,
            todayEpochDay = state.todayEpochDay
        )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("memorization_screen_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // 1. Due today hero + further due passages
        if (state.dueQueue.isNotEmpty()) {
            val first = state.dueQueue.first()
            val rest = state.dueQueue.drop(1)
            item(key = "due_today_hero") {
                val surahName = state.surahMap[first.surah]?.transliteration
                    ?: lString(R.string.surah_fallback_name, first.surah)
                val moreText = when (rest.size) {
                    0 -> "${lString(R.string.reader_juz_badge, first.juz)} · ${lString(R.string.due_queue_last_acc, first.averageAccuracy)}"
                    1 -> lString(R.string.memorize_then_more_one)
                    else -> lString(R.string.memorize_then_more_many, rest.size)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("due_review_${first.surah}_${first.startAyah}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = lString(R.string.memorize_due_today),
                            style = RoomType.Small,
                            color = colors.muted
                        )
                        Text(
                            text = "$surahName ${first.startAyah}–${first.endAyah}",
                            style = RoomType.Title.copy(fontSize = 26.sp, lineHeight = 32.sp),
                            color = colors.ink
                        )
                        Text(
                            text = moreText,
                            style = RoomType.Small,
                            color = colors.muted
                        )
                    }
                    RoomPlayButton(
                        playing = false,
                        onClick = { onStartReviewRecite(first.surah, first.startAyah, first.endAyah) },
                        contentDescription = lString(R.string.due_queue_review_btn)
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(top = 10.dp),
                    thickness = 1.dp,
                    color = colors.hairline
                )
            }

            if (rest.isNotEmpty()) {
                items(
                    items = rest,
                    key = { "due_${it.surah}_${it.startAyah}_${it.endAyah}" }
                ) { item ->
                    val surahName = state.surahMap[item.surah]?.transliteration
                        ?: lString(R.string.surah_fallback_name, item.surah)
                    RoomRow(
                        title = "$surahName ${item.startAyah}–${item.endAyah}",
                        supporting = "${lString(R.string.reader_juz_badge, item.juz)} · ${lString(R.string.due_queue_last_acc, item.averageAccuracy)}",
                        trailing = {
                            RoomIconButton(
                                icon = RoomIcons.Mic,
                                contentDescription = lString(R.string.due_queue_review_btn),
                                onClick = { onStartReviewRecite(item.surah, item.startAyah, item.endAyah) }
                            )
                        },
                        onClick = { onStartReviewRecite(item.surah, item.startAyah, item.endAyah) },
                        modifier = Modifier.testTag("due_review_${item.surah}_${item.startAyah}")
                    )
                }
            }
        } else {
            item(key = "due_queue_empty") {
                val nextSabaq = state.sabaqSabqiManzil.sabaqPassages.firstOrNull()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = lString(R.string.memorize_caught_up_title),
                        style = RoomType.Heading,
                        color = colors.ink
                    )
                    Text(
                        text = lString(R.string.memorize_caught_up_body),
                        style = RoomType.Body,
                        color = colors.muted
                    )
                    RoomButtonRow {
                        RoomButton(
                            text = lString(R.string.memorize_learn_new),
                            onClick = {
                                if (nextSabaq != null) {
                                    onStartReviewRecite(nextSabaq.surah, nextSabaq.startAyah, nextSabaq.endAyah)
                                } else {
                                    onStartReviewRecite(67, 1, 5)
                                }
                            },
                            style = RoomButtonStyle.PRIMARY
                        )
                        RoomButton(
                            text = lString(R.string.memorize_open_map),
                            onClick = onOpenMap,
                            style = RoomButtonStyle.SECONDARY
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 6.dp),
                        thickness = 1.dp,
                        color = colors.hairline
                    )
                }
            }
        }

        // 2. Daily goal line as gems (max 10 gems, else bar) with Edit
        item(key = "daily_goal_section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_goal_shield_card")
            ) {
                val goalHeadingText = lString(
                    R.string.memorize_goal_heading,
                    achieved,
                    preferences.dailyGoalTarget,
                    unitLabel
                )
                val goalSpoken = if (goalModel.goalMet) {
                    lString(R.string.memorize_goal_met_spoken, achieved, preferences.dailyGoalTarget, unitLabel)
                } else {
                    goalHeadingText
                }
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 22.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = goalHeadingText,
                        style = RoomType.Heading,
                        color = colors.ink
                    )
                    RoomButton(
                        text = lString(R.string.daily_goal_edit_btn),
                        onClick = onEditGoal,
                        style = RoomButtonStyle.TEXT,
                        modifier = Modifier.testTag("edit_daily_goal_btn")
                    )
                }

                GemDots(
                    filled = goalModel.filled,
                    total = goalModel.total,
                    label = goalSpoken,
                    modifier = Modifier.testTag("daily_goal_gems")
                )

                // 3. This week: 7 real-activity gems + streak + rest-day shield
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lString(R.string.memorize_this_week),
                        style = RoomType.Heading,
                        color = colors.ink
                    )
                    Text(
                        text = lString(R.string.streak_days_value, effectiveStreakDays),
                        style = RoomType.Button,
                        color = colors.accent
                    )
                }

                WeekActivityGems(
                    days = weekStates,
                    modifier = Modifier.testTag("this_week_gems")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Rest-day shield row
                val shieldDesc = when {
                    shieldActiveToday -> lString(R.string.streak_shield_active_desc)
                    shieldReady -> lString(R.string.streak_shield_ready_desc)
                    else -> {
                        val daysLeft = (7L - (state.todayEpochDay - preferences.streakShieldUsedEpochDay))
                            .coerceIn(1L, 7L)
                            .toInt()
                        lString(R.string.streak_shield_cooldown_desc, daysLeft)
                    }
                }
                RoomRow(
                    title = lString(R.string.memorize_rest_day_title),
                    supporting = shieldDesc,
                    leading = {
                        RestDayGemIcon(active = shieldActiveToday)
                    },
                    trailing = {
                        RoomButton(
                            text = if (shieldActiveToday) {
                                lString(R.string.streak_shield_active_btn)
                            } else {
                                lString(R.string.memorize_rest_day_use)
                            },
                            onClick = onActivateShield,
                            style = if (shieldActiveToday) RoomButtonStyle.PRIMARY else RoomButtonStyle.SECONDARY,
                            enabled = shieldReady && !shieldActiveToday,
                            modifier = Modifier.testTag("activate_streak_shield_btn")
                        )
                    }
                )
            }
        }

        // 4. How it settles: New (Sabaq), Recent (Sabqi), Settled (Manzil)
        item(key = "sabaq_sabqi_manzil_section") {
            HowItSettlesSection(
                plan = state.sabaqSabqiManzil,
                surahMap = state.surahMap,
                onReciteRange = onStartReviewRecite
            )
        }
    }
}

@Composable
private fun WeekActivityGems(
    days: List<WeekDayState>,
    modifier: Modifier = Modifier
) {
    val colors = roomColors()
    val activeCount = days.count { it == WeekDayState.ACTIVE }
    val restCount = days.count { it == WeekDayState.REST_DAY }
    val spoken = "${lString(R.string.memorize_this_week)}: $activeCount ${lString(R.string.memorize_week_day_active)}" +
        if (restCount > 0) ", $restCount ${lString(R.string.memorize_week_day_rest)}" else ""

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { dayState ->
            Canvas(modifier = Modifier.size(22.dp)) {
                val side = size.minDimension * 0.85f
                val stroke = 1.8.dp.toPx()
                when (dayState) {
                    WeekDayState.ACTIVE -> drawGem(colors.accent, center, side)
                    WeekDayState.REST_DAY -> {
                        drawGem(colors.outline, center, side, stroke = stroke)
                        drawGem(colors.gold, center, side * 0.42f)
                    }
                    WeekDayState.BEFORE_START, WeekDayState.OPEN -> {
                        drawGem(colors.outline, center, side, stroke = stroke)
                    }
                }
            }
        }
    }
}

@Composable
private fun RestDayGemIcon(active: Boolean) {
    val colors = roomColors()
    Canvas(modifier = Modifier.size(32.dp)) {
        val side = 22.dp.toPx()
        drawGem(
            color = if (active) colors.accent else colors.outline,
            center = center,
            side = side,
            stroke = if (active) null else 1.8.dp.toPx()
        )
        if (!active) {
            drawGem(colors.gold, center, side * 0.42f)
        }
    }
}

@Composable
private fun HowItSettlesSection(
    plan: SabaqSabqiManzilPlan,
    surahMap: Map<Int, SurahInfo>,
    onReciteRange: (surah: Int, startAyah: Int, endAyah: Int) -> Unit
) {
    val colors = roomColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sabaq_sabqi_manzil_section")
    ) {
        RoomHeading(lString(R.string.memorize_how_it_settles))

        val nextSabaq = plan.sabaqPassages.firstOrNull()
        val sabaqSub = if (nextSabaq != null) {
            val sName = surahMap[nextSabaq.surah]?.transliteration
                ?: lString(R.string.surah_fallback_name, nextSabaq.surah)
            "${lString(R.string.memorize_tier_new_sub)} · $sName ${nextSabaq.startAyah}–${nextSabaq.endAyah}"
        } else {
            lString(R.string.memorize_tier_new_sub)
        }
        RoomRow(
            title = lString(R.string.memorize_tier_new),
            supporting = sabaqSub,
            leading = { SettlingTierMark(stage = 0) },
            trailing = {
                Text(
                    text = plan.sabaqAyatCount.toString(),
                    style = RoomType.Heading,
                    color = colors.ink
                )
            },
            onClick = {
                if (nextSabaq != null) {
                    onReciteRange(nextSabaq.surah, nextSabaq.startAyah, nextSabaq.endAyah)
                } else {
                    onReciteRange(67, 1, 5)
                }
            },
            modifier = Modifier.testTag("ssm_sabaq_btn")
        )

        val nextSabqi = plan.sabqiPassages.firstOrNull()
        val sabqiSub = if (nextSabqi != null) {
            val sName = surahMap[nextSabqi.surah]?.transliteration
                ?: lString(R.string.surah_fallback_name, nextSabqi.surah)
            "${lString(R.string.memorize_tier_recent_sub)} · $sName ${nextSabqi.startAyah}–${nextSabqi.endAyah}"
        } else {
            lString(R.string.memorize_tier_recent_sub)
        }
        RoomRow(
            title = lString(R.string.memorize_tier_recent),
            supporting = sabqiSub,
            leading = { SettlingTierMark(stage = 1) },
            trailing = {
                Text(
                    text = plan.sabqiAyatCount.toString(),
                    style = RoomType.Heading,
                    color = colors.ink
                )
            },
            onClick = nextSabqi?.let {
                { onReciteRange(it.surah, it.startAyah, it.endAyah) }
            },
            modifier = Modifier.testTag("ssm_sabqi_btn")
        )

        val nextManzil = plan.manzilPassages.firstOrNull()
        val manzilSub = if (nextManzil != null) {
            val sName = surahMap[nextManzil.surah]?.transliteration
                ?: lString(R.string.surah_fallback_name, nextManzil.surah)
            "${lString(R.string.memorize_tier_settled_sub)} · $sName ${nextManzil.startAyah}–${nextManzil.endAyah}"
        } else {
            lString(R.string.memorize_tier_settled_sub)
        }
        RoomRow(
            title = lString(R.string.memorize_tier_settled),
            supporting = manzilSub,
            leading = { SettlingTierMark(stage = 2) },
            trailing = {
                Text(
                    text = plan.manzilAyatCount.toString(),
                    style = RoomType.Heading,
                    color = colors.ink
                )
            },
            onClick = nextManzil?.let {
                { onReciteRange(it.surah, it.startAyah, it.endAyah) }
            },
            modifier = Modifier.testTag("ssm_manzil_btn")
        )
    }
}

/** Growing gem in a dotted circle: stage 0 = New (gold), 1 = Recent (muted/half), 2 = Settled (full accent). */
@Composable
private fun SettlingTierMark(stage: Int) {
    val colors = roomColors()
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    Canvas(modifier = Modifier.size(36.dp)) {
        drawCircle(
            color = colors.outline,
            radius = size.minDimension / 2f - 2.dp.toPx(),
            style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash)
        )
        val (gemColor, gemSide) = when (stage) {
            0 -> colors.gold to 11.dp.toPx()
            1 -> colors.outline to 16.dp.toPx()
            else -> colors.accent to 20.dp.toPx()
        }
        drawGem(gemColor, center, gemSide)
    }
}

@Composable
private fun MemorizePlansTab(
    plans: List<AdaptivePlanProgress>,
    onAddPlan: () -> Unit,
    onDeletePlan: (Long) -> Unit,
    onPracticePlan: (Long) -> Unit
) {
    if (plans.isEmpty()) {
        RoomEmpty(
            title = lString(R.string.memorize_plans_heading),
            message = lString(R.string.memorize_plans_empty),
            actionLabel = lString(R.string.pace_planner_add_btn),
            onAction = onAddPlan,
            modifier = Modifier.testTag("memorization_screen_list")
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("memorization_screen_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        item(key = "plans_heading") {
            RoomHeading(
                text = lString(R.string.memorize_plans_heading),
                actionLabel = lString(R.string.pace_planner_add_btn),
                onAction = onAddPlan
            )
        }
        items(items = plans, key = { "plan_${it.plan.id}" }) { progress ->
            RoomRow(
                title = progress.plan.title,
                supporting = lString(
                    R.string.pace_planner_quota_summary,
                    progress.todayQuotaAyat,
                    progress.remainingDays,
                    progress.completedAyat,
                    progress.plan.totalAyat
                ),
                progress = progress.progressFraction.coerceIn(0f, 1f),
                trailing = {
                    RoomIconButton(
                        icon = RoomIcons.Delete,
                        contentDescription = lString(R.string.action_delete),
                        onClick = { onDeletePlan(progress.plan.id) }
                    )
                },
                below = {
                    Spacer(modifier = Modifier.height(10.dp))
                    RoomButton(
                        text = lString(R.string.pace_planner_recite_quota, progress.todayQuotaAyat),
                        onClick = { onPracticePlan(progress.plan.id) },
                        icon = RoomIcons.Mic,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemorizeWeakSpotsTab(
    weakSpots: List<WeakSpotAyah>,
    surahMap: Map<Int, SurahInfo>,
    onDrill: (WeakSpotAyah) -> Unit
) {
    val colors = roomColors()
    if (weakSpots.isEmpty()) {
        RoomEmpty(
            title = lString(R.string.weak_spots_heading),
            message = lString(R.string.memorize_weak_empty),
            modifier = Modifier.testTag("memorization_screen_list")
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("memorization_screen_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        item(key = "weak_spots_heading") {
            RoomHeading(lString(R.string.weak_spots_heading))
        }
        items(items = weakSpots, key = { "weak_${it.surah}_${it.ayah}" }) { spot ->
            val surahName = surahMap[spot.surah]?.transliteration
                ?: lString(R.string.surah_fallback_name, spot.surah)
            RoomRow(
                title = "$surahName ${spot.surah}:${spot.ayah}",
                trailing = {
                    RoomButton(
                        text = lString(R.string.weak_spots_drill_btn),
                        onClick = { onDrill(spot) },
                        style = RoomButtonStyle.SECONDARY
                    )
                },
                below = {
                    Spacer(modifier = Modifier.height(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            spot.weakWords.take(4).forEach { w ->
                                val slipCount = w.wrongCount + w.skipCount + w.peekCount + w.hesitationCount
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.lifted)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = w.displayWord,
                                        fontFamily = AmiriQuranFontFamily,
                                        fontSize = 18.sp,
                                        style = RoomType.Body.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "${slipCount}×",
                                        style = RoomType.Small.copy(fontWeight = FontWeight.Bold),
                                        color = colors.error
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DailyGoalEditorSheet(
    currentType: DailyGoalType,
    currentTarget: Int,
    onSave: (DailyGoalType, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by rememberSaveable { mutableStateOf(currentType) }
    var targetText by rememberSaveable { mutableStateOf(currentTarget.toString()) }
    val presets = when (selectedType) {
        DailyGoalType.AYAT -> listOf(5, 10, 20, 40)
        DailyGoalType.PAGES -> listOf(1, 2, 5, 10)
        DailyGoalType.MINUTES -> listOf(10, 15, 20, 30)
    }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.daily_goal_dialog_title),
        action = {
            RoomButton(
                text = lString(R.string.action_save),
                onClick = {
                    val safeTarget = (targetText.toIntOrNull() ?: currentTarget).coerceIn(1, 500)
                    onSave(selectedType, safeTarget)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_goal_save_btn")
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RoomChoice(
                options = listOf(
                    lString(R.string.goal_unit_ayat),
                    lString(R.string.goal_unit_pages),
                    lString(R.string.goal_unit_minutes)
                ),
                selected = selectedType.ordinal,
                onSelect = { idx ->
                    val type = DailyGoalType.entries[idx]
                    selectedType = type
                    targetText = when (type) {
                        DailyGoalType.AYAT -> "10"
                        DailyGoalType.PAGES -> "2"
                        DailyGoalType.MINUTES -> "15"
                    }
                }
            )

            RoomChoice(
                options = presets.map { it.toString() },
                selected = presets.indexOf(targetText.toIntOrNull()).coerceAtLeast(-1),
                onSelect = { idx -> targetText = presets[idx].toString() }
            )

            RoomTextField(
                value = targetText,
                onValueChange = { targetText = it.filter(Char::isDigit).take(3) },
                label = lString(R.string.daily_goal_target_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
