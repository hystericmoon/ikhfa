package com.example.ui.memorization

import com.example.ui.LocalBottomDockClearance
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DailyGoalType
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.memorization.AdaptivePlanProgress
import com.example.memorization.JuzProgress
import com.example.memorization.PageMasteryStatus
import com.example.memorization.RecitationSessionEntity
import com.example.memorization.ReviewQueueItem
import com.example.memorization.SabaqSabqiManzilPlan
import com.example.memorization.SalahPresetEntity
import com.example.memorization.SpacedRepetition
import com.example.memorization.WeakSpotAyah
import com.example.ui.components.ExpressiveConnectedToggleGroup
import com.example.ui.components.ExpressiveToggleOption
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.recitationStatusColors

private enum class ReviewSubTab {
    TODAY,
    PRACTICE,
    PROGRESS
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun MemorizationScreen(
    viewModel: MemorizationViewModel,
    preferences: ReaderPreferences,
    onUpdateDailyGoal: (DailyGoalType, Int) -> Unit,
    onActivateStreakShield: () -> Unit,
    onStartReviewRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenCommuteReview: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenImamTest: () -> Unit,
    onOpenMasteryMap: () -> Unit,
    juz30PuzzleStars: Int = 0,
    onOpenSurahPuzzle: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeSubTab by rememberSaveable { mutableStateOf(ReviewSubTab.TODAY) }
    var showCreatePlanDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateSalahDialog by rememberSaveable { mutableStateOf(false) }
    var showEditGoalDialog by rememberSaveable { mutableStateOf(false) }
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(activeSubTab) {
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

    val subTabOptions = listOf(
        ExpressiveToggleOption(
            value = ReviewSubTab.TODAY,
            label = lString(R.string.review_tab_today),
            testTag = "review_tab_today"
        ),
        ExpressiveToggleOption(
            value = ReviewSubTab.PRACTICE,
            label = lString(R.string.review_tab_practice),
            testTag = "review_tab_practice"
        ),
        ExpressiveToggleOption(
            value = ReviewSubTab.PROGRESS,
            label = lString(R.string.review_tab_progress),
            testTag = "review_tab_progress"
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = lString(R.string.review_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                    top = 8.dp,
                    bottom = bottomDockClearance + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Compact Top Summary Card (Streak + Memorized/Learning + Daily Goal + Streak Shield)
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
                        onEditGoal = { showEditGoalDialog = true },
                        onActivateShield = onActivateStreakShield
                    )
                }

                // 2. Crisp 3-Tab Switcher: Today / Practice / Progress
                item(key = "review_sub_tabs") {
                    ExpressiveConnectedToggleGroup(
                        options = subTabOptions,
                        selected = activeSubTab,
                        onSelect = { activeSubTab = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_sub_tabs")
                    )
                }

                when (activeSubTab) {
                    ReviewSubTab.TODAY -> {
                        // Quick "Fix Weak Spots" action when weak spots exist
                        val topWeak = state.weakSpots.firstOrNull()
                        if (topWeak != null) {
                            item(key = "today_fix_weak_spots") {
                                FilledTonalButton(
                                    onClick = {
                                        val maxA = state.surahMap[topWeak.surah]?.ayahCount ?: topWeak.ayah
                                        val startA = (topWeak.ayah - 1).coerceAtLeast(1)
                                        val endA = (topWeak.ayah + 1).coerceAtMost(maxA)
                                        onStartReviewRecite(topWeak.surah, startA, endA)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("fix_weak_spots_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Healing,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = lString(R.string.weak_spots_fix_btn),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Daily review (muraja'ah) queue
                        item(key = "due_queue_header") {
                            Text(
                                text = lString(R.string.due_queue_heading),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (state.dueQueue.isEmpty()) {
                            item(key = "due_queue_empty") {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.EventAvailable,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = lString(R.string.due_queue_empty_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = lString(R.string.due_queue_empty_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    onStart = {
                                        onStartReviewRecite(item.surah, item.startAyah, item.endAyah)
                                    }
                                )
                            }
                        }

                        // Sabaq / Sabqi / Manzil 3-Tier Planner
                        item(key = "sabaq_sabqi_manzil_card") {
                            SabaqSabqiManzilSection(
                                plan = state.sabaqSabqiManzil,
                                surahMap = state.surahMap,
                                onReciteRange = onStartReviewRecite
                            )
                        }
                    }

                    ReviewSubTab.PRACTICE -> {
                        // Juz 30 Surah Puzzle Entry Card
                        item(key = "surah_puzzle_entry_card") {
                            Surface(
                                onClick = onOpenSurahPuzzle,
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_surah_puzzle_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Extension,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondary,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = lString(R.string.puzzle_entry_card_title),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = lString(
                                                    R.string.puzzle_entry_card_subtitle,
                                                    juz30PuzzleStars,
                                                    37 * 3
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = lString(R.string.puzzle_entry_card_title),
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Imam Test Challenge Card & Primary Button
                        item(key = "imam_test_card") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Casino,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = lString(R.string.imam_test_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = lString(R.string.imam_test_card_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = onOpenImamTest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("open_imam_test_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Casino,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = lString(R.string.imam_test_btn),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Salah (Prayer) Rehearsal Presets
                        item(key = "salah_presets_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lString(R.string.salah_presets_heading),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = { showCreateSalahDialog = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_salah_preset_btn")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(lString(R.string.salah_preset_add_btn))
                                }
                            }
                        }

                        if (state.salahPresets.isEmpty()) {
                            item(key = "salah_presets_empty") {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = lString(R.string.salah_presets_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(
                                items = state.salahPresets,
                                key = { "salah_${it.id}" }
                            ) { preset ->
                                SalahPresetCard(
                                    preset = preset,
                                    surahMap = state.surahMap,
                                    onRehearseRakah1 = {
                                        onStartReviewRecite(
                                            preset.rakah1Surah,
                                            preset.rakah1StartAyah,
                                            preset.rakah1EndAyah
                                        )
                                    },
                                    onRehearseRakah2 = {
                                        onStartReviewRecite(
                                            preset.rakah2Surah,
                                            preset.rakah2StartAyah,
                                            preset.rakah2EndAyah
                                        )
                                    },
                                    onDelete = { viewModel.deleteSalahPreset(preset.id) }
                                )
                            }
                        }
                    }

                    ReviewSubTab.PROGRESS -> {
                        // 604-Page Mastery Grid & Consistency Heatmap Entry Card
                        item(key = "mastery_map_entry_card") {
                            val solidPages = state.pageMasteryTiles.count { it.status == PageMasteryStatus.SOLID }
                            val duePages = state.pageMasteryTiles.count { it.status == PageMasteryStatus.DUE }
                            Surface(
                                onClick = onOpenMasteryMap,
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_mastery_map_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.GridView,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = lString(R.string.mastery_map_card_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = lString(
                                                    R.string.mastery_map_card_subtitle,
                                                    solidPages,
                                                    duePages,
                                                    state.activityHeatmap.activeDaysCount
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = lString(R.string.mastery_map_title),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Adaptive Hifz & Khatam Pace Plans
                        item(key = "pace_planner_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lString(R.string.pace_planner_heading),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = { showCreatePlanDialog = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_pace_plan_btn")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(lString(R.string.pace_planner_add_btn))
                                }
                            }
                        }

                        if (state.planProgressList.isEmpty()) {
                            item(key = "pace_planner_empty") {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = lString(R.string.pace_planner_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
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

                        // Mistake & Hesitation Heatmap (Weak Spots Breakdown)
                        if (state.weakSpots.isNotEmpty()) {
                            item(key = "weak_spots_header") {
                                Text(
                                    text = lString(R.string.weak_spots_heading),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            items(
                                items = state.weakSpots.take(4),
                                key = { "weak_${it.surah}_${it.ayah}" }
                            ) { spot ->
                                WeakSpotCard(
                                    spot = spot,
                                    surah = state.surahMap[spot.surah],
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
                        }

                        // Recent Sessions
                        if (state.recentSessions.isNotEmpty()) {
                            item(key = "recent_sessions_header") {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = lString(R.string.recent_sessions_heading),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            items(
                                items = state.recentSessions.take(5),
                                key = { "sess_${it.id}" }
                            ) { session ->
                                RecentSessionRow(
                                    session = session,
                                    surah = state.surahMap[session.surah]
                                )
                            }
                        }

                        // 30-Juz progress list
                        item(key = "juz_progress_header") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lString(R.string.juz_progress_heading),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        items(
                            items = state.juzProgress,
                            key = { "juz_prog_${it.juzNumber}" }
                        ) { juz ->
                            JuzProgressRow(juz = juz)
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(92.dp))
                }
            }

            // Material 3 Expressive FloatingActionButtonMenu for Quick Hifz Actions
            val fabCd = lString(R.string.cd_quick_hifz_menu)
            FloatingActionButtonMenu(
                expanded = fabMenuExpanded,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = 8.dp)
                    .testTag("memorization_fab_menu"),
                button = {
                    ToggleFloatingActionButton(
                        checked = fabMenuExpanded,
                        onCheckedChange = { fabMenuExpanded = !fabMenuExpanded },
                        modifier = Modifier
                            .semantics { contentDescription = fabCd }
                            .testTag("memorization_fab_toggle")
                    ) {
                        Icon(
                            imageVector = if (checkedProgress > 0.5f) Icons.Filled.Close else Icons.Filled.Add,
                            contentDescription = null
                        )
                    }
                }
            ) {
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        val due = state.dueQueue.firstOrNull()
                        if (due != null) {
                            onOpenCommuteReview(due.surah, due.startAyah, due.endAyah)
                        } else {
                            onOpenCommuteReview(67, 1, 30)
                        }
                    },
                    icon = { Icon(Icons.Filled.Headphones, contentDescription = null) },
                    text = { Text(lString(R.string.commute_mode_short)) }
                )
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        onOpenSurahPuzzle()
                    },
                    icon = { Icon(Icons.Filled.Extension, contentDescription = null) },
                    text = { Text(lString(R.string.puzzle_fab_label)) }
                )
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        onOpenImamTest()
                    },
                    icon = { Icon(Icons.Outlined.Casino, contentDescription = null) },
                    text = { Text(lString(R.string.imam_test_btn)) }
                )
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        showCreatePlanDialog = true
                    },
                    icon = { Icon(Icons.Outlined.EventAvailable, contentDescription = null) },
                    text = { Text(lString(R.string.pace_planner_add_btn)) }
                )
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        onOpenMasteryMap()
                    },
                    icon = { Icon(Icons.Filled.GridView, contentDescription = null) },
                    text = { Text(lString(R.string.mastery_map_title)) }
                )
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        showCreateSalahDialog = true
                    },
                    icon = { Icon(Icons.Filled.Mic, contentDescription = null) },
                    text = { Text(lString(R.string.salah_preset_add_btn)) }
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

    if (showCreateSalahDialog) {
        CreateSalahPresetDialog(
            surahMap = state.surahMap,
            onSave = viewModel::saveSalahPreset,
            onDismiss = { showCreateSalahDialog = false }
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

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_goal_shield_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = lString(R.string.streak_days_value, streakDays),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = lString(R.string.review_summary_memorized_short, totalMemorizedAyat),
                            style = MaterialTheme.typography.labelMedium,
                            color = recitationStatusColors.correctText,
                            maxLines = 1
                        )
                        if (totalMemorizingAyat > 0) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = lString(R.string.review_summary_memorizing_short, totalMemorizingAyat),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onEditGoal,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_daily_goal_btn")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(lString(R.string.daily_goal_edit_btn))
                }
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lString(R.string.daily_goal_progress_label, achieved, goalTarget, unitLabel),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (progressFraction >= 1f) {
                            recitationStatusColors.correctText
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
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
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Streak Shield Row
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
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = when {
                            shieldActiveToday -> recitationStatusColors.correctText
                            shieldReady -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = lString(R.string.streak_shield_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onActivateShield,
                    enabled = shieldReady && !shieldActiveToday,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("activate_streak_shield_btn")
                ) {
                    Text(
                        text = if (shieldActiveToday) {
                            lString(R.string.streak_shield_active_btn)
                        } else {
                            lString(R.string.streak_shield_use_btn)
                        },
                        maxLines = 1
                    )
                }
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
    val chipColors = ikhfaFilterChipColors()
    val presets = when (selectedType) {
        DailyGoalType.AYAT -> listOf(5, 10, 20, 40)
        DailyGoalType.PAGES -> listOf(1, 2, 5, 10)
        DailyGoalType.MINUTES -> listOf(10, 15, 20, 30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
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
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedType = type
                                targetText = when (type) {
                                    DailyGoalType.AYAT -> "10"
                                    DailyGoalType.PAGES -> "2"
                                    DailyGoalType.MINUTES -> "15"
                                }
                            },
                            label = { Text(lString(labelRes)) },
                            colors = chipColors,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val isPicked = targetText.toIntOrNull() == preset
                        FilterChip(
                            selected = isPicked,
                            onClick = { targetText = preset.toString() },
                            label = { Text(preset.toString()) },
                            colors = chipColors,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter(Char::isDigit).take(3) },
                    label = { Text(lString(R.string.daily_goal_target_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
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
    onDrill: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${surah?.transliteration ?: "Surah ${spot.surah}"} · ${spot.surah}:${spot.ayah}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onDrill,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.weak_spots_drill_btn))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                spot.weakWords.take(4).forEach { w ->
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = recitationStatusColors.wrongContainer
                    ) {
                        Text(
                            text = "${w.displayWord} (${w.wrongCount + w.skipCount + w.peekCount + w.hesitationCount}×)",
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            color = recitationStatusColors.wrongText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
    onDelete: () -> Unit,
    onPracticeToday: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        color = MaterialTheme.colorScheme.onSurface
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = lString(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ExpressiveWavyLinearProgress(
                progress = progress.progressFraction.coerceIn(0f, 1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            OutlinedButton(
                onClick = onPracticeToday,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(lString(R.string.pace_planner_recite_quota, progress.todayQuotaAyat))
            }
        }
    }
}

@Composable
private fun SalahPresetCard(
    preset: SalahPresetEntity,
    surahMap: Map<Int, SurahInfo>,
    onRehearseRakah1: () -> Unit,
    onRehearseRakah2: () -> Unit,
    onDelete: () -> Unit
) {
    val s1 = surahMap[preset.rakah1Surah]?.transliteration ?: "Surah ${preset.rakah1Surah}"
    val s2 = surahMap[preset.rakah2Surah]?.transliteration ?: "Surah ${preset.rakah2Surah}"

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = lString(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onRehearseRakah1,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = "R1 · $s1 ${preset.rakah1StartAyah}–${preset.rakah1EndAyah}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onRehearseRakah2,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = "R2 · $s2 ${preset.rakah2StartAyah}–${preset.rakah2EndAyah}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DueReviewCard(
    item: ReviewQueueItem,
    surah: SurahInfo?,
    onStart: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${lString(R.string.reader_juz_badge, item.juz)} · ${lString(R.string.due_queue_last_acc, item.averageAccuracy)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Button(
                onClick = onStart,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(lString(R.string.due_queue_review_btn))
            }
        }
    }
}

@Composable
private fun RecentSessionRow(
    session: RecitationSessionEntity,
    surah: SurahInfo?
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${surah?.transliteration ?: "Surah ${session.surah}"} · ${lString(R.string.recite_range_label, session.startAyah, session.endAyah)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${lString(R.string.summary_correct_label, session.correctCount)} · ${lString(R.string.recite_hints_used, session.hintsUsed)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${session.accuracyPercent}%",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun JuzProgressRow(juz: JuzProgress) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lString(R.string.filter_juz_label, juz.juzNumber),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = lString(R.string.juz_progress_counts, juz.memorizedAyat, juz.totalAyat),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ExpressiveWavyLinearProgress(
            progress = juz.progressFraction.coerceIn(0f, 1f),
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
}

@Composable
private fun SabaqSabqiManzilSection(
    plan: SabaqSabqiManzilPlan,
    surahMap: Map<Int, SurahInfo>,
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
            color = MaterialTheme.colorScheme.onSurface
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
            onAction = {
                if (nextSabaq != null) {
                    onReciteRange(nextSabaq.surah, nextSabaq.startAyah, nextSabaq.endAyah)
                } else {
                    // Launch Al-Mulk 1-5 as a gentle new Sabaq starter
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tierTitle: String,
    tierSubtitle: String,
    progress: Float,
    accentColor: androidx.compose.ui.graphics.Color,
    buttonLabel: String,
    enabled: Boolean = true,
    onAction: () -> Unit,
    testTag: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tierSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (enabled) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onAction,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(testTag)
                    ) {
                        Text(
                            text = buttonLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            ExpressiveWavyLinearProgress(
                progress = progress.coerceIn(0f, 1f),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }
    }
}
