package com.example.ui.memorization

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DailyGoalType
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.memorization.AdaptivePlanProgress
import com.example.memorization.JuzProgress
import com.example.memorization.RecitationSessionEntity
import com.example.memorization.ReviewQueueItem
import com.example.memorization.SabaqSabqiManzilPlan
import com.example.memorization.SpacedRepetition
import com.example.memorization.WeakSpotAyah
import com.example.ui.LocalBottomDockClearance
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChromeTokens
import com.example.ui.components.GlassInnerOrbButton
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassScreenCanvas
import com.example.ui.components.GlassTopBar
import com.example.ui.components.MemorizationHubTab
import com.example.ui.components.SquircleShape
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.recitationStatusColors

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class
)
@Composable
fun MemorizationScreen(
    viewModel: MemorizationViewModel,
    preferences: ReaderPreferences,
    activeTab: MemorizationHubTab = MemorizationHubTab.TODAY,
    onUpdateDailyGoal: (DailyGoalType, Int) -> Unit,
    onActivateStreakShield: () -> Unit,
    onStartReviewRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit = { _, _ -> },
    onNavigateBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreatePlanDialog by rememberSaveable { mutableStateOf(false) }
    var showEditGoalDialog by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(activeTab) {
        if (listState.firstVisibleItemIndex > 1) {
            listState.scrollToItem(0)
        }
    }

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

    val topBarTitle = when (activeTab) {
        MemorizationHubTab.TODAY -> lString(R.string.review_title)
        MemorizationHubTab.PLANS -> lString(R.string.pace_planner_heading)
        MemorizationHubTab.WEAK_SPOTS -> lString(R.string.weak_spots_heading)
        MemorizationHubTab.MASTERY_MAP -> lString(R.string.mastery_map_title)
    }

    GlassScreenCanvas { backdrop, tokens ->
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = topBarTitle,
                onNavigateBack = onNavigateBack,
                backIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                backContentDescription = lString(R.string.hub_back_to_home_cd),
                backTestTag = "memorization_back_btn",
                backdrop = backdrop,
                tokens = tokens
            )

            if (activeTab == MemorizationHubTab.MASTERY_MAP) {
                MasteryMapContent(
                    viewModel = viewModel,
                    streakShieldUsedEpochDay = preferences.streakShieldUsedEpochDay,
                    onOpenReader = onOpenReader,
                    onOpenRecite = onStartReviewRecite,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val bottomDockClearance = LocalBottomDockClearance.current
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                            .testTag("memorization_screen_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = bottomDockClearance + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (activeTab) {
                            MemorizationHubTab.TODAY -> {
                                item(key = "daily_goal_and_shield_card") {
                                    CompactReviewSummaryCard(
                                        streakDays = effectiveStreakDays,
                                        totalMemorizedAyat = state.totalMemorizedAyat,
                                        totalMemorizingAyat = state.totalMemorizingAyat,
                                        goalType = preferences.dailyGoalType,
                                        goalTarget = preferences.dailyGoalTarget,
                                        todayAyatCount = state.todayAyatCount,
                                        todayDurationSeconds = state.todayDurationSeconds,
                                        todayEpochDay = state.todayEpochDay,
                                        shieldUsedEpochDay = preferences.streakShieldUsedEpochDay,
                                        tokens = tokens,
                                        onEditGoal = { showEditGoalDialog = true },
                                        onActivateShield = onActivateStreakShield
                                    )
                                }

                                item(key = "due_queue_header") {
                                    Text(
                                        text = lString(R.string.due_queue_heading),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.primaryInk
                                    )
                                }

                                if (state.dueQueue.isEmpty()) {
                                    item(key = "due_queue_empty") {
                                        GlassCard(
                                            cornerRadius = 28.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(18.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.EventAvailable,
                                                    contentDescription = null,
                                                    tint = tokens.accentInk,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Text(
                                                    text = lString(R.string.due_queue_empty_title),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tokens.cardPrimaryInk
                                                )
                                                Text(
                                                    text = lString(R.string.due_queue_empty_subtitle),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.cardMutedInk
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    items(
                                        items = state.dueQueue,
                                        key = { "due_${it.surah}_${it.startAyah}_${it.endAyah}" }
                                    ) { item ->
                                        DueReviewCard(
                                            item = item,
                                            surah = state.surahMap[item.surah],
                                            tokens = tokens,
                                            onStart = {
                                                onStartReviewRecite(item.surah, item.startAyah, item.endAyah)
                                            }
                                        )
                                    }
                                }

                                item(key = "sabaq_sabqi_manzil_card") {
                                    SabaqSabqiManzilSection(
                                        plan = state.sabaqSabqiManzil,
                                        surahMap = state.surahMap,
                                        tokens = tokens,
                                        onReciteRange = onStartReviewRecite
                                    )
                                }
                            }

                            MemorizationHubTab.PLANS -> {
                                item(key = "pace_planner_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = lString(R.string.pace_planner_heading),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        GlassPillButton(
                                            text = lString(R.string.pace_planner_add_btn),
                                            leadingIcon = Icons.Filled.Add,
                                            selected = true,
                                            onClick = { showCreatePlanDialog = true },
                                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                                            testTag = "add_pace_plan_btn"
                                        )
                                    }
                                }

                                if (state.planProgressList.isEmpty()) {
                                    item(key = "pace_planner_empty") {
                                        GlassCard(
                                            cornerRadius = 26.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = lString(R.string.pace_planner_empty),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.cardMutedInk,
                                                modifier = Modifier.padding(18.dp)
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = state.planProgressList,
                                        key = { "plan_${it.plan.id}" }
                                    ) { progress ->
                                        PacePlanCard(
                                            progress = progress,
                                            tokens = tokens,
                                            onDelete = { viewModel.deletePlan(progress.plan.id) },
                                            onPracticeToday = {
                                                val targetSurah = progress.plan.targetSurah
                                                    ?: state.surahMap.values.firstOrNull {
                                                        progress.plan.targetJuz != null && progress.plan.targetJuz in it.juzNumbers
                                                    }?.number
                                                    ?: 78
                                                val maxA = state.surahMap[targetSurah]?.ayahCount ?: 10
                                                val quota = progress.todayQuotaAyat.coerceIn(1, maxA)
                                                onStartReviewRecite(targetSurah, 1, quota)
                                            }
                                        )
                                    }
                                }
                            }

                            MemorizationHubTab.WEAK_SPOTS -> {
                                if (state.weakSpots.isNotEmpty()) {
                                    item(key = "weak_spots_header") {
                                        Text(
                                            text = lString(R.string.weak_spots_heading),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryInk
                                        )
                                    }
                                    items(
                                        items = state.weakSpots,
                                        key = { "weak_${it.surah}_${it.ayah}" }
                                    ) { spot ->
                                        WeakSpotCard(
                                            spot = spot,
                                            surah = state.surahMap[spot.surah],
                                            tokens = tokens,
                                            onDrill = {
                                                val maxA = state.surahMap[spot.surah]?.ayahCount ?: spot.ayah
                                                onStartReviewRecite(
                                                    spot.surah,
                                                    (spot.ayah - 1).coerceAtLeast(1),
                                                    (spot.ayah + 1).coerceAtMost(maxA)
                                                )
                                            }
                                        )
                                    }
                                } else {
                                    item(key = "weak_spots_empty") {
                                        GlassCard(
                                            cornerRadius = 26.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = lString(R.string.due_queue_empty_subtitle),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.cardMutedInk,
                                                modifier = Modifier.padding(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (state.recentSessions.isNotEmpty()) {
                                    item(key = "recent_sessions_header") {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = lString(R.string.recent_sessions_heading),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryInk
                                        )
                                    }
                                    items(
                                        items = state.recentSessions.take(8),
                                        key = { "sess_${it.id}" }
                                    ) { session ->
                                        RecentSessionRow(
                                            session = session,
                                            surah = state.surahMap[session.surah],
                                            tokens = tokens
                                        )
                                    }
                                }

                                item(key = "juz_progress_header") {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = lString(R.string.juz_progress_heading),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.primaryInk
                                    )
                                }

                                items(
                                    items = state.juzProgress,
                                    key = { "juz_prog_${it.juzNumber}" }
                                ) { juz ->
                                    JuzProgressRow(juz = juz, tokens = tokens)
                                }
                            }

                            MemorizationHubTab.MASTERY_MAP -> Unit
                        }
                    }
                }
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
        DailyGoalEditorDialog(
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
private fun CompactReviewSummaryCard(
    streakDays: Int,
    totalMemorizedAyat: Int,
    totalMemorizingAyat: Int,
    goalType: DailyGoalType,
    goalTarget: Int,
    todayAyatCount: Int,
    todayDurationSeconds: Long,
    todayEpochDay: Long,
    shieldUsedEpochDay: Long,
    tokens: GlassChromeTokens,
    onEditGoal: () -> Unit,
    onActivateShield: () -> Unit
) {
    val (achieved, progressFraction) = remember(goalType, goalTarget, todayAyatCount, todayDurationSeconds) {
        QuranScriptFormatter.computeDailyGoalProgress(
            goalType = goalType,
            goalTarget = goalTarget,
            todayAyatCount = todayAyatCount,
            todayDurationSeconds = todayDurationSeconds
        )
    }
    val unitLabel = when (goalType) {
        DailyGoalType.AYAT -> lString(R.string.goal_unit_ayat)
        DailyGoalType.PAGES -> lString(R.string.goal_unit_pages)
        DailyGoalType.MINUTES -> lString(R.string.goal_unit_minutes)
    }
    val shieldActiveToday = todayEpochDay > 0L &&
        SpacedRepetition.isStreakShieldActiveToday(
            shieldUsedEpochDay = shieldUsedEpochDay,
            todayEpochDay = todayEpochDay
        )
    val shieldReady = todayEpochDay > 0L &&
        SpacedRepetition.isStreakShieldReady(
            shieldUsedEpochDay = shieldUsedEpochDay,
            todayEpochDay = todayEpochDay
        )

    GlassCard(
        cornerRadius = 30.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_goal_shield_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top strip: Streak + Memorized/Learning counters + Edit Goal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    GlassPillBadge(
                        text = lString(R.string.streak_days_value, streakDays),
                        leadingIcon = Icons.Filled.LocalFireDepartment,
                        highlighted = true
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = lString(R.string.review_summary_memorized_short, totalMemorizedAyat),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = recitationStatusColors.correctText,
                            maxLines = 1
                        )
                        if (totalMemorizingAyat > 0) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.cardMutedInk
                            )
                            Text(
                                text = lString(R.string.review_summary_memorizing_short, totalMemorizingAyat),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.cardMutedInk,
                                maxLines = 1
                            )
                        }
                    }
                }

                GlassPillButton(
                    text = lString(R.string.daily_goal_edit_btn),
                    leadingIcon = Icons.Outlined.Edit,
                    onClick = onEditGoal,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    testTag = "edit_daily_goal_btn"
                )
            }

            // Daily Goal Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lString(R.string.daily_goal_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.cardPrimaryInk
                    )
                    Text(
                        text = lString(R.string.daily_goal_progress_label, achieved, goalTarget, unitLabel),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (progressFraction >= 1f) {
                            recitationStatusColors.correctText
                        } else {
                            tokens.cardMutedInk
                        }
                    )
                }
                ExpressiveWavyLinearProgress(
                    progress = progressFraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp),
                    color = if (progressFraction >= 1f) {
                        recitationStatusColors.correctText
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = tokens.cardHairlineInk
                )
            }

            HorizontalDivider(thickness = 0.75.dp, color = tokens.cardHairlineInk)

            // Streak Shield Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = when {
                            shieldActiveToday -> recitationStatusColors.correctText
                            shieldReady -> tokens.accentInk
                            else -> tokens.cardMutedInk
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = lString(R.string.streak_shield_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.cardPrimaryInk
                        )
                        Text(
                            text = when {
                                shieldActiveToday -> lString(R.string.streak_shield_active_desc)
                                shieldReady -> lString(R.string.streak_shield_ready_desc)
                                else -> {
                                    val daysLeft = (7L - (todayEpochDay - shieldUsedEpochDay)).coerceIn(1L, 7L).toInt()
                                    lString(R.string.streak_shield_cooldown_desc, daysLeft)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.cardMutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassPillButton(
                    text = if (shieldActiveToday) {
                        lString(R.string.streak_shield_active_btn)
                    } else {
                        lString(R.string.streak_shield_use_btn)
                    },
                    selected = shieldActiveToday,
                    enabled = shieldReady && !shieldActiveToday,
                    onClick = onActivateShield,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    testTag = "activate_streak_shield_btn"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyGoalEditorDialog(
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

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = SquircleShape(28.dp),
        title = { Text(lString(R.string.daily_goal_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = lString(R.string.daily_goal_choose_unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        DailyGoalType.AYAT to R.string.goal_unit_ayat,
                        DailyGoalType.PAGES to R.string.goal_unit_pages,
                        DailyGoalType.MINUTES to R.string.goal_unit_minutes
                    ).forEach { (type, labelRes) ->
                        val selected = selectedType == type
                        GlassPillButton(
                            text = lString(labelRes),
                            selected = selected,
                            onClick = {
                                selectedType = type
                                targetText = when (type) {
                                    DailyGoalType.AYAT -> "10"
                                    DailyGoalType.PAGES -> "2"
                                    DailyGoalType.MINUTES -> "15"
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val isPicked = targetText.toIntOrNull() == preset
                        GlassPillButton(
                            text = preset.toString(),
                            selected = isPicked,
                            onClick = { targetText = preset.toString() },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter(Char::isDigit).take(3) },
                    label = { Text(lString(R.string.daily_goal_target_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTarget = (targetText.toIntOrNull() ?: currentTarget).coerceIn(1, 500)
                    onSave(selectedType, safeTarget)
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(lString(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(lString(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeakSpotCard(
    spot: WeakSpotAyah,
    surah: SurahInfo?,
    tokens: GlassChromeTokens,
    onDrill: () -> Unit
) {
    GlassCard(
        cornerRadius = 26.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${surah?.transliteration ?: "Surah ${spot.surah}"} · ${spot.surah}:${spot.ayah}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.cardPrimaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                GlassPillButton(
                    text = lString(R.string.weak_spots_drill_btn),
                    selected = true,
                    onClick = onDrill,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                spot.weakWords.take(4).forEach { w ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = recitationStatusColors.wrongContainer.copy(alpha = 0.85f),
                        border = BorderStroke(0.75.dp, recitationStatusColors.wrongText.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "${w.displayWord} (${w.wrongCount + w.skipCount + w.peekCount + w.hesitationCount}×)",
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            color = recitationStatusColors.wrongText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PacePlanCard(
    progress: AdaptivePlanProgress,
    tokens: GlassChromeTokens,
    onDelete: () -> Unit,
    onPracticeToday: () -> Unit
) {
    GlassCard(
        cornerRadius = 26.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = progress.plan.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.cardPrimaryInk
                    )
                    Text(
                        text = lString(
                            R.string.pace_planner_quota_summary,
                            progress.todayQuotaAyat,
                            progress.remainingDays,
                            progress.completedAyat,
                            progress.plan.totalAyat
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.cardMutedInk
                    )
                }
                GlassInnerOrbButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = lString(R.string.action_delete),
                    onClick = onDelete,
                    orbSize = 38.dp,
                    iconSize = 18.dp
                )
            }
            ExpressiveWavyLinearProgress(
                progress = progress.progressFraction.coerceIn(0f, 1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = tokens.cardHairlineInk
            )
            GlassPillButton(
                text = lString(R.string.pace_planner_recite_quota, progress.todayQuotaAyat),
                leadingIcon = Icons.Filled.Mic,
                selected = true,
                onClick = onPracticeToday,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DueReviewCard(
    item: ReviewQueueItem,
    surah: SurahInfo?,
    tokens: GlassChromeTokens,
    onStart: () -> Unit
) {
    GlassCard(
        cornerRadius = 26.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("due_review_${item.surah}_${item.startAyah}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${surah?.transliteration ?: "Surah ${item.surah}"} · ${lString(R.string.recite_range_label, item.startAyah, item.endAyah)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.cardPrimaryInk
                )
                Text(
                    text = "${lString(R.string.reader_juz_badge, item.juz)} · ${lString(R.string.due_queue_last_acc, item.averageAccuracy)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.cardMutedInk
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            GlassPillButton(
                text = lString(R.string.due_queue_review_btn),
                leadingIcon = Icons.Filled.Mic,
                emphasized = true,
                onClick = onStart,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun RecentSessionRow(
    session: RecitationSessionEntity,
    surah: SurahInfo?,
    tokens: GlassChromeTokens
) {
    GlassCard(
        cornerRadius = 24.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${surah?.transliteration ?: "Surah ${session.surah}"} · ${lString(R.string.recite_range_label, session.startAyah, session.endAyah)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.cardPrimaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${lString(R.string.summary_correct_label, session.correctCount)} · ${lString(R.string.recite_hints_used, session.hintsUsed)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.cardMutedInk
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            GlassPillBadge(
                text = "${session.accuracyPercent}%",
                highlighted = true
            )
        }
    }
}

@Composable
private fun JuzProgressRow(
    juz: JuzProgress,
    tokens: GlassChromeTokens
) {
    GlassCard(
        cornerRadius = 22.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lString(R.string.filter_juz_label, juz.juzNumber),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.cardPrimaryInk
                )
                Text(
                    text = lString(R.string.juz_progress_counts, juz.memorizedAyat, juz.totalAyat),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.cardMutedInk
                )
            }
            ExpressiveWavyLinearProgress(
                progress = juz.progressFraction.coerceIn(0f, 1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = tokens.cardHairlineInk
            )
        }
    }
}

@Composable
private fun SabaqSabqiManzilSection(
    plan: SabaqSabqiManzilPlan,
    surahMap: Map<Int, SurahInfo>,
    tokens: GlassChromeTokens,
    onReciteRange: (surah: Int, startAyah: Int, endAyah: Int) -> Unit
) {
    val statusColors = recitationStatusColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sabaq_sabqi_manzil_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = lString(R.string.ssm_heading),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.primaryInk
        )

        // 1. Sabaq (New Memorization)
        val nextSabaq = plan.sabaqPassages.firstOrNull()
        TierActionCard(
            icon = Icons.Outlined.School,
            tierTitle = lString(R.string.ssm_sabaq_title),
            tierSubtitle = if (nextSabaq != null) {
                val sName = surahMap[nextSabaq.surah]?.transliteration ?: "Surah ${nextSabaq.surah}"
                "$sName ${nextSabaq.startAyah}–${nextSabaq.endAyah} · ${lString(R.string.ssm_ayat_count, plan.sabaqAyatCount)}"
            } else {
                lString(R.string.ssm_sabaq_empty)
            },
            progress = plan.sabaqProgress,
            accentColor = MaterialTheme.colorScheme.primary,
            buttonLabel = lString(R.string.ssm_recite_sabaq),
            tokens = tokens,
            onAction = {
                if (nextSabaq != null) {
                    onReciteRange(nextSabaq.surah, nextSabaq.startAyah, nextSabaq.endAyah)
                } else {
                    onReciteRange(67, 1, 5)
                }
            },
            testTag = "ssm_sabaq_btn"
        )

        // 2. Sabqi (Recent 7-Day Review)
        val nextSabqi = plan.sabqiPassages.firstOrNull()
        TierActionCard(
            icon = Icons.Outlined.History,
            tierTitle = lString(R.string.ssm_sabqi_title),
            tierSubtitle = if (nextSabqi != null) {
                val sName = surahMap[nextSabqi.surah]?.transliteration ?: "Surah ${nextSabqi.surah}"
                "$sName ${nextSabqi.startAyah}–${nextSabqi.endAyah} · ${lString(R.string.ssm_ayat_count, plan.sabqiAyatCount)}"
            } else {
                lString(R.string.ssm_sabqi_empty)
            },
            progress = plan.sabqiProgress,
            accentColor = MaterialTheme.colorScheme.secondary,
            buttonLabel = lString(R.string.ssm_recite_sabqi),
            enabled = nextSabqi != null,
            tokens = tokens,
            onAction = {
                if (nextSabqi != null) {
                    onReciteRange(nextSabqi.surah, nextSabqi.startAyah, nextSabqi.endAyah)
                }
            },
            testTag = "ssm_sabqi_btn"
        )

        // 3. Manzil (Long-Term Rotating Review)
        val nextManzil = plan.manzilPassages.firstOrNull()
        TierActionCard(
            icon = Icons.Outlined.Loop,
            tierTitle = lString(R.string.ssm_manzil_title),
            tierSubtitle = if (nextManzil != null) {
                val sName = surahMap[nextManzil.surah]?.transliteration ?: "Surah ${nextManzil.surah}"
                "$sName ${nextManzil.startAyah}–${nextManzil.endAyah} · ${lString(R.string.ssm_manzil_due, plan.manzilDueCount, plan.manzilAyatCount)}"
            } else {
                lString(R.string.ssm_manzil_empty)
            },
            progress = plan.manzilProgress,
            accentColor = statusColors.correctText,
            buttonLabel = lString(R.string.ssm_recite_manzil),
            enabled = nextManzil != null,
            tokens = tokens,
            onAction = {
                if (nextManzil != null) {
                    onReciteRange(nextManzil.surah, nextManzil.startAyah, nextManzil.endAyah)
                }
            },
            testTag = "ssm_manzil_btn"
        )
    }
}

@Composable
private fun TierActionCard(
    icon: ImageVector,
    tierTitle: String,
    tierSubtitle: String,
    progress: Float,
    accentColor: Color,
    buttonLabel: String,
    tokens: GlassChromeTokens,
    enabled: Boolean = true,
    onAction: () -> Unit,
    testTag: String
) {
    GlassCard(
        cornerRadius = 26.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = tierTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.cardPrimaryInk
                        )
                        Text(
                            text = tierSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.cardMutedInk
                        )
                    }
                }
                if (enabled) {
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassPillButton(
                        text = buttonLabel,
                        selected = true,
                        onClick = onAction,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        testTag = testTag
                    )
                }
            }
            ExpressiveWavyLinearProgress(
                progress = progress.coerceIn(0f, 1f),
                color = accentColor,
                trackColor = tokens.cardHairlineInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }
    }
}
