package com.example.ui.puzzle

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.EveryAyahAudioPlayer
import com.example.data.ReaderPreferences
import com.example.puzzle.PuzzleProgressSnapshot
import com.example.puzzle.PuzzleSortOrder
import com.example.puzzle.SurahPuzzleStage
import com.example.ui.LocalBottomDockClearance
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassScreenCanvas
import com.example.ui.components.GlassTopBar
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.recitationStatusColors

internal val PuzzleGoldStarColor = Color(0xFFF5A623)

@Composable
fun SurahPuzzleScreen(
    viewModel: SurahPuzzleViewModel,
    audioPlayer: EveryAyahAudioPlayer,
    preferences: ReaderPreferences,
    onNavigateBack: () -> Unit,
    onGameplayActiveChanged: (Boolean) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val audioState by audioPlayer.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.activeSession != null) {
        onGameplayActiveChanged(state.activeSession != null)
    }

    DisposableEffect(Unit) {
        onDispose {
            audioPlayer.stop()
            onGameplayActiveChanged(false)
        }
    }

    val activeSession = state.activeSession
    if (activeSession != null) {
        BackHandler {
            viewModel.exitGameplay()
        }
        SurahPuzzlePlayContent(
            session = activeSession,
            preferences = preferences,
            isPlayingAudio = audioState.isPlaying || audioState.isLoading,
            hasNextStageInSurah = viewModel.hasNextStageInSameSurah(),
            onClose = viewModel::exitGameplay,
            onPlayAudio = viewModel::playCurrentAyahAudio,
            onToggleHint = viewModel::toggleHint,
            onTapWordTile = viewModel::onTapWordTile,
            onClearFilledSlot = viewModel::onClearFilledSlot,
            onSelectChoice = viewModel::onSelectTextChoice,
            onContinue = viewModel::onContinueNextQuestion,
            onPlayAgain = viewModel::playAgain,
            onPlayNext = viewModel::playNextTarget
        )
    } else {
        Juz30PuzzleMapScreen(
            state = state,
            onSortOrderChange = viewModel::setSortOrder,
            onSurahClick = viewModel::onSurahCardClick,
            onStageSelected = viewModel::startStage,
            onDismissStagePicker = viewModel::dismissStagePicker,
            onNavigateBack = onNavigateBack
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Juz30PuzzleMapScreen(
    state: SurahPuzzleUiState,
    onSortOrderChange: (PuzzleSortOrder) -> Unit,
    onSurahClick: (Juz30SurahMapItem) -> Unit,
    onStageSelected: (com.example.data.SurahInfo, SurahPuzzleStage) -> Unit,
    onDismissStagePicker: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val language = LocalAppLanguage.current

    GlassScreenCanvas { backdrop, tokens ->
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                GlassTopBar(
                    title = lString(R.string.puzzle_map_title),
                    onNavigateBack = onNavigateBack,
                    backContentDescription = lString(R.string.cd_back),
                    backTestTag = "puzzle_map_back_btn",
                    backdrop = backdrop,
                    tokens = tokens
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                if (state.isLoading) {
                    ExpressiveLoadingBox(
                        caption = lString(R.string.loading_quran),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val bottomDockClearance = LocalBottomDockClearance.current
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 800.dp)
                            .testTag("puzzle_map_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = if (bottomDockClearance > 0.dp) bottomDockClearance + 20.dp else 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Hero Juz 30 Trophy & Star Progress Banner
                        item(key = "puzzle_hero_banner") {
                            Juz30PuzzleHeroBanner(
                                totalStars = state.totalEarnedStars,
                                maxStars = state.maxPossibleStars,
                                masteredCount = state.masteredSurahsCount,
                                totalSurahs = state.mapItems.size
                            )
                        }

                        // Sort Toggle Chips: Shortest -> Longest vs Surah Order
                        item(key = "puzzle_sort_row") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassPillButton(
                                    text = lString(R.string.puzzle_sort_surah_order),
                                    leadingIcon = if (state.sortOrder == PuzzleSortOrder.SURAH_ORDER) Icons.Filled.Check else null,
                                    selected = state.sortOrder == PuzzleSortOrder.SURAH_ORDER,
                                    onClick = { onSortOrderChange(PuzzleSortOrder.SURAH_ORDER) },
                                    testTag = "puzzle_sort_surah"
                                )
                                GlassPillButton(
                                    text = lString(R.string.puzzle_sort_shortest),
                                    leadingIcon = if (state.sortOrder == PuzzleSortOrder.SHORTEST_FIRST) Icons.Filled.Check else null,
                                    selected = state.sortOrder == PuzzleSortOrder.SHORTEST_FIRST,
                                    onClick = { onSortOrderChange(PuzzleSortOrder.SHORTEST_FIRST) },
                                    testTag = "puzzle_sort_shortest"
                                )
                            }
                        }

                        // All 37 Unlocked Juz 30 Surah Puzzle Cards
                        items(
                            items = state.mapItems,
                            key = { "puzzle_surah_${it.surah.number}" }
                        ) { item ->
                            Juz30SurahPuzzleCard(
                                item = item,
                                meaning = item.surah.localizedMeaning(language),
                                onClick = { onSurahClick(item) }
                            )
                        }

                        item(key = "puzzle_map_bottom_spacer") {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }

        // Multi-Stage Picker Bottom Sheet for longer Juz 30 Surahs
        state.stagePickerSurah?.let { item ->
            SurahStagePickerSheet(
                item = item,
                progress = state.progress,
                onSelectStage = { stage -> onStageSelected(item.surah, stage) },
                onDismiss = onDismissStagePicker
            )
        }
    }
}

@Composable
private fun Juz30PuzzleHeroBanner(
    totalStars: Int,
    maxStars: Int,
    masteredCount: Int,
    totalSurahs: Int
) {
    val tokens = rememberGlassChromeTokens()
    val fraction = if (maxStars > 0) (totalStars.toFloat() / maxStars.toFloat()).coerceIn(0f, 1f) else 0f

    GlassCard(
        cornerRadius = 30.dp,
        accentTint = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("puzzle_hero_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tokens.activeFill,
                        border = BorderStroke(0.9.dp, tokens.activeBorder),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = null,
                                tint = tokens.accentInk,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = lString(R.string.puzzle_hero_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.cardPrimaryInk
                        )
                        Text(
                            text = lString(R.string.puzzle_hero_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.cardMutedInk
                        )
                    }
                }
                GlassPillBadge(
                    text = "$totalStars / $maxStars",
                    leadingIcon = Icons.Filled.EmojiEvents,
                    tintColor = PuzzleGoldStarColor
                )
            }

            ExpressiveWavyLinearProgress(
                progress = fraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = tokens.accentInk,
                trackColor = tokens.cardHairlineInk
            )

            Text(
                text = lString(R.string.puzzle_hero_mastered_count, masteredCount, totalSurahs),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.cardMutedInk
            )
        }
    }
}

@Composable
private fun Juz30SurahPuzzleCard(
    item: Juz30SurahMapItem,
    meaning: String,
    onClick: () -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val isMastered = item.earnedStars == 3
    val statusColors = recitationStatusColors

    GlassCard(
        cornerRadius = 24.dp,
        accentTint = if (isMastered) statusColors.correctText else null,
        borderTint = if (isMastered) statusColors.correctText.copy(alpha = 0.45f) else null,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("puzzle_surah_card_${item.surah.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Surah Number Badge
            Surface(
                shape = CircleShape,
                color = if (isMastered) {
                    statusColors.correctText.copy(alpha = 0.18f)
                } else {
                    tokens.buttonFill
                },
                border = BorderStroke(
                    0.9.dp,
                    if (isMastered) statusColors.correctText.copy(alpha = 0.45f) else tokens.buttonBorder
                ),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = item.surah.number.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isMastered) statusColors.correctText else tokens.cardPrimaryInk
                    )
                }
            }

            // Latin name + metadata
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.surah.transliteration,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.cardPrimaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (meaning.isNotBlank()) {
                    Text(
                        text = meaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.cardMutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lString(R.string.surah_ayah_count, item.surah.ayahCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.accentInk
                    )
                    if (item.stages.size > 1) {
                        Text(
                            text = "· ${lString(R.string.puzzle_stages_progress, item.completedStages, item.stages.size)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.cardMutedInk
                        )
                    } else {
                        Text(
                            text = "· ${lString(R.string.puzzle_full_surah_round)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.cardMutedInk
                        )
                    }
                }
            }

            // Arabic Name + Earned 0-3 Stars
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = item.surah.arabicName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        color = tokens.cardPrimaryInk,
                        maxLines = 1
                    )
                }
                PuzzleStarsRow(
                    earnedStars = item.earnedStars,
                    starSizeDp = 17f
                )
            }
        }
    }
}

@Composable
internal fun PuzzleStarsRow(
    earnedStars: Int,
    starSizeDp: Float = 18f,
    modifier: Modifier = Modifier
) {
    val tokens = rememberGlassChromeTokens()
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (idx in 1..3) {
            val filled = idx <= earnedStars
            Icon(
                imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (filled) PuzzleGoldStarColor else tokens.cardMutedInk.copy(alpha = 0.45f),
                modifier = Modifier.size(starSizeDp.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurahStagePickerSheet(
    item: Juz30SurahMapItem,
    progress: PuzzleProgressSnapshot,
    onSelectStage: (SurahPuzzleStage) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SquircleShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.surah.transliteration,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lString(R.string.puzzle_stage_picker_subtitle, item.stages.size, item.surah.ayahCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassPillButton(
                    text = lString(R.string.action_close),
                    onClick = onDismiss
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item.stages.forEach { stage ->
                    val stageStars = progress.starsForStage(stage.surahNumber, stage.stageIndex)
                    Surface(
                        onClick = { onSelectStage(stage) },
                        shape = SquircleShape(22.dp),
                        color = if (stageStars > 0) tokens.activeFill else tokens.pillFill,
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (stageStars > 0) tokens.activeBorder else tokens.pillBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("puzzle_stage_btn_${stage.surahNumber}_${stage.stageIndex}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = tokens.buttonFill,
                                    border = BorderStroke(0.9.dp, tokens.buttonBorder),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = lString(R.string.puzzle_stage_label, stage.stageIndex + 1),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = lString(R.string.recite_range_label, stage.startAyah, stage.endAyah),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PuzzleStarsRow(earnedStars = stageStars, starSizeDp = 18f)
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
