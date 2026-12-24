package com.example.ui.puzzle

import com.example.ui.components.rememberQuranDrawText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.puzzle.AyahSequenceSlot
import com.example.puzzle.PuzzleQuestion
import com.example.puzzle.PuzzleTextChoice
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassHeaderOrbButton
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassScreenCanvas
import com.example.ui.components.LocalPaperGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.components.SquircleShape
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
internal fun SurahPuzzlePlayContent(
    session: ActivePuzzleSession,
    preferences: ReaderPreferences,
    isPlayingAudio: Boolean,
    hasNextStageInSurah: Boolean,
    onClose: () -> Unit,
    onPlayAudio: () -> Unit,
    onToggleHint: () -> Unit,
    onTapWordTile: (String) -> Unit,
    onClearFilledSlot: (Int) -> Unit,
    onSelectChoice: (String) -> Unit,
    onContinue: () -> Unit,
    onPlayAgain: () -> Unit,
    onPlayNext: () -> Unit
) {
    if (session.isFinished) {
        PuzzleCelebrationSummary(
            session = session,
            hasNextStageInSurah = hasNextStageInSurah,
            onPlayAgain = onPlayAgain,
            onPlayNext = onPlayNext,
            onBackToMap = onClose
        )
        return
    }

    val question = session.currentQuestion ?: return
    val statusColors = recitationStatusColors
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(session.wrongShakeTick) {
        if (session.wrongShakeTick > 0) {
            for (target in listOf(-14f, 14f, -10f, 10f, -5f, 0f)) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 45))
            }
        }
    }

    GlassScreenCanvas { backdrop, tokens ->
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassHeaderOrbButton(
                                icon = Icons.Filled.Close,
                                contentDescription = lString(R.string.action_close),
                                onClick = onClose,
                                backdrop = backdrop,
                                testTag = "puzzle_play_close_btn"
                            )

                            ExpressiveWavyLinearProgress(
                                progress = session.progressFraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .testTag("puzzle_progress_bar"),
                                color = statusColors.correctText,
                                trackColor = tokens.hairlineInk
                            )

                            GlassPillBadge(
                                text = "${session.currentQuestionIndex + 1}/${session.totalQuestions}"
                            )

                            if (session.currentStreak > 0) {
                                GlassPillBadge(
                                    text = session.currentStreak.toString(),
                                    leadingIcon = Icons.Filled.LocalFireDepartment,
                                    tintColor = PuzzleGoldStarColor
                                )
                            }
                        }

                        // Subtle Surah & stage subtitle
                        val stageText = if (session.round.stage.totalStages > 1) {
                            "${session.round.surah.transliteration} · ${lString(R.string.puzzle_stage_label, session.round.stage.stageIndex + 1)} (${lString(R.string.recite_range_label, session.round.stage.startAyah, session.round.stage.endAyah)})"
                        } else {
                            session.round.surah.transliteration
                        }
                        Text(
                            text = stageText,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairlineInk)
                }
            },
            bottomBar = {
                PuzzleFeedbackBottomBar(
                    feedbackState = session.feedbackState,
                    isLastQuestion = session.currentQuestionIndex == session.totalQuestions - 1,
                    onContinue = onContinue
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header row: Question type instruction + Speaker + Hint bulb orbs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val (badgeRes, instructionRes) = when (question) {
                                is PuzzleQuestion.FillMissingWords ->
                                    R.string.puzzle_type_fill_words to R.string.puzzle_instruction_fill_words
                                is PuzzleQuestion.ContinueAyah ->
                                    R.string.puzzle_type_continue_ayah to R.string.puzzle_instruction_continue_ayah
                                is PuzzleQuestion.FillMissingAyah ->
                                    R.string.puzzle_type_missing_ayah to R.string.puzzle_instruction_missing_ayah
                            }
                            GlassPillBadge(
                                text = lString(badgeRes),
                                highlighted = true
                            )
                            Text(
                                text = lString(instructionRes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.primaryInk
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            GlassHeaderOrbButton(
                                icon = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = lString(R.string.puzzle_cd_listen_ayah),
                                onClick = onPlayAudio,
                                orbSize = 42.dp,
                                iconSize = 21.dp,
                                iconTint = if (isPlayingAudio) tokens.accentInk else tokens.cardPrimaryInk,
                                accentTint = if (isPlayingAudio) MaterialTheme.colorScheme.primary else null,
                                backdrop = backdrop,
                                testTag = "puzzle_speaker_btn"
                            )
                            GlassHeaderOrbButton(
                                icon = if (session.hintVisible) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
                                contentDescription = lString(R.string.puzzle_cd_toggle_hint),
                                onClick = onToggleHint,
                                orbSize = 42.dp,
                                iconSize = 21.dp,
                                iconTint = if (session.hintVisible) PuzzleGoldStarColor else tokens.cardPrimaryInk,
                                accentTint = if (session.hintVisible) PuzzleGoldStarColor else null,
                                backdrop = backdrop,
                                testTag = "puzzle_hint_btn"
                            )
                        }
                    }

                    // Expandable Kid-Friendly Hint Card (Latin Transliteration + Translation)
                    AnimatedVisibility(
                        visible = session.hintVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        GlassCard(
                            cornerRadius = 24.dp,
                            accentTint = PuzzleGoldStarColor,
                            borderTint = PuzzleGoldStarColor.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("puzzle_hint_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = lString(R.string.puzzle_hint_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentInk
                                )
                                if (!question.latinHint.isNullOrBlank()) {
                                    Text(
                                        text = question.latinHint.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.SansSerif,
                                            fontStyle = FontStyle.Italic,
                                            fontWeight = FontWeight.Normal
                                        ),
                                        color = tokens.cardPrimaryInk
                                    )
                                }
                                if (!question.translationHint.isNullOrBlank()) {
                                    Text(
                                        text = question.translationHint.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.cardMutedInk
                                    )
                                }
                            }
                        }
                    }

                    // Question Body by Type
                    when (question) {
                        is PuzzleQuestion.FillMissingWords -> {
                            FillMissingWordsBody(
                                question = question,
                                filledSlotTileIds = session.filledSlotTileIds,
                                feedbackState = session.feedbackState,
                                preferences = preferences,
                                arabicFontFamily = arabicFontFamily,
                                onClearFilledSlot = onClearFilledSlot,
                                onTapWordTile = onTapWordTile
                            )
                        }
                        is PuzzleQuestion.ContinueAyah -> {
                            ContinueAyahBody(
                                question = question,
                                selectedChoiceId = session.selectedChoiceId,
                                feedbackState = session.feedbackState,
                                preferences = preferences,
                                arabicFontFamily = arabicFontFamily,
                                onSelectChoice = onSelectChoice
                            )
                        }
                        is PuzzleQuestion.FillMissingAyah -> {
                            FillMissingAyahBody(
                                question = question,
                                selectedChoiceId = session.selectedChoiceId,
                                feedbackState = session.feedbackState,
                                preferences = preferences,
                                arabicFontFamily = arabicFontFamily,
                                onSelectChoice = onSelectChoice
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FillMissingWordsBody(
    question: PuzzleQuestion.FillMissingWords,
    filledSlotTileIds: List<String?>,
    feedbackState: QuestionFeedbackState,
    preferences: ReaderPreferences,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    onClearFilledSlot: (Int) -> Unit,
    onTapWordTile: (String) -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val backdrop = LocalPaperGlassBackdrop.current
    val statusColors = recitationStatusColors
    val tileById = remember(question.wordChoices) { question.wordChoices.associateBy { it.id } }
    val formattedWords = remember(question.ayah, preferences.scriptStyle) {
        QuranScriptFormatter.formatDisplayWords(question.ayah, preferences.scriptStyle)
    }

    // Ayah card with blank slots
    GlassCard(
        cornerRadius = 28.dp,
        accentTint = if (feedbackState == QuestionFeedbackState.CORRECT) statusColors.correctText else null,
        borderTint = if (feedbackState == QuestionFeedbackState.CORRECT) statusColors.correctText else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                formattedWords.forEachIndexed { wordIdx, word ->
                    val blankSlotPos = question.blankIndices.indexOf(wordIdx)
                    if (blankSlotPos >= 0) {
                        val filledId = filledSlotTileIds.getOrNull(blankSlotPos)
                        val filledText = filledId?.let { tileById[it]?.text }?.let {
                            QuranScriptFormatter.formatWord(it, preferences.scriptStyle)
                        }
                        Surface(
                            onClick = {
                                if (filledId != null && feedbackState != QuestionFeedbackState.CORRECT) {
                                    onClearFilledSlot(blankSlotPos)
                                }
                            },
                            shape = SquircleShape(16.dp),
                            color = when {
                                feedbackState == QuestionFeedbackState.CORRECT -> statusColors.correctContainer
                                filledText != null -> tokens.activeFill
                                else -> tokens.pillFill
                            },
                            border = BorderStroke(
                                width = 1.4.dp,
                                color = when {
                                    feedbackState == QuestionFeedbackState.CORRECT -> statusColors.correctText
                                    filledText != null -> tokens.activeBorder
                                    else -> tokens.accentInk.copy(alpha = 0.55f)
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("puzzle_blank_slot_$blankSlotPos")
                        ) {
                            Text(
                                text = filledText?.let {
                                    rememberQuranDrawText(it, preferences.arabicFontOption, preferences.scriptStyle)
                                } ?: "______",
                                fontFamily = arabicFontFamily,
                                fontSize = 26.sp,
                                lineHeight = 38.sp,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                ),
                                color = when {
                                    feedbackState == QuestionFeedbackState.CORRECT -> statusColors.correctText
                                    filledText != null -> tokens.cardPrimaryInk
                                    else -> tokens.accentInk.copy(alpha = 0.75f)
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Text(
                            text = rememberQuranDrawText(word, preferences.arabicFontOption, preferences.scriptStyle),
                            fontFamily = arabicFontFamily,
                            fontSize = 28.sp,
                            lineHeight = 46.sp,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                localeList = LocaleList("ar")
                            ),
                            color = tokens.cardPrimaryInk
                        )
                    }
                }
                Text(
                    text = formatArabicAyahMarker(question.ayah.ayah, preferences.ayahNumberStyle, preferences.arabicFontOption),
                    fontFamily = arabicFontFamily,
                    fontSize = 24.sp,
                    lineHeight = 44.sp,
                    color = tokens.accentInk
                )
            }
        }
    }

    Text(
        text = lString(R.string.puzzle_word_tray_label),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = tokens.mutedInk
    )

    // Shuffled bottom word tile tray
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("puzzle_word_tray"),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            question.wordChoices.forEach { tile ->
                val isUsed = tile.id in filledSlotTileIds
                val enabled = !isUsed && feedbackState != QuestionFeedbackState.CORRECT
                val formattedTile = remember(tile.text, preferences.scriptStyle) {
                    QuranScriptFormatter.formatWord(tile.text, preferences.scriptStyle)
                }
                OpticalGlassSurface(
                    shape = SquircleShape(18.dp),
                    cornerRadius = 18.dp,
                    preset = if (isUsed) OpticalGlassPreset.VELLUM else OpticalGlassPreset.CRYSTAL,
                    borderTint = if (isUsed) tokens.cardHairlineInk else tokens.activeBorder,
                    backdrop = backdrop,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(SquircleShape(18.dp))
                        .clickable(
                            enabled = enabled,
                            role = Role.Button,
                            onClick = { onTapWordTile(tile.id) }
                        )
                        .testTag("puzzle_word_tile_${tile.id}")
                ) {
                    Text(
                        text = rememberQuranDrawText(formattedTile, preferences.arabicFontOption, preferences.scriptStyle),
                        fontFamily = arabicFontFamily,
                        fontSize = 26.sp,
                        lineHeight = 38.sp,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        color = if (isUsed) {
                            tokens.cardMutedInk.copy(alpha = 0.35f)
                        } else {
                            tokens.cardPrimaryInk
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueAyahBody(
    question: PuzzleQuestion.ContinueAyah,
    selectedChoiceId: String?,
    feedbackState: QuestionFeedbackState,
    preferences: ReaderPreferences,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    onSelectChoice: (String) -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val promptText = remember(question.promptWords, preferences.scriptStyle) {
        question.promptWords.joinToString(" ") { QuranScriptFormatter.formatWord(it, preferences.scriptStyle) }
    }

    GlassCard(
        cornerRadius = 28.dp,
        accentTint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = rememberQuranDrawText(promptText, preferences.arabicFontOption, preferences.scriptStyle) + "  ...",
                    fontFamily = arabicFontFamily,
                    fontSize = 28.sp,
                    lineHeight = 46.sp,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    color = tokens.cardPrimaryInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    PuzzleChoiceCardsList(
        choices = question.choices,
        selectedChoiceId = selectedChoiceId,
        feedbackState = feedbackState,
        preferences = preferences,
        arabicFontFamily = arabicFontFamily,
        onSelectChoice = onSelectChoice
    )
}

@Composable
private fun FillMissingAyahBody(
    question: PuzzleQuestion.FillMissingAyah,
    selectedChoiceId: String?,
    feedbackState: QuestionFeedbackState,
    preferences: ReaderPreferences,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    onSelectChoice: (String) -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val statusColors = recitationStatusColors

    // Sequence of 3 ayahs with one missing slot
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        question.sequenceSlots.forEach { slot ->
            when (slot) {
                is AyahSequenceSlot.Shown -> {
                    val formatted = remember(slot.ayah, preferences.scriptStyle) {
                        QuranScriptFormatter.formatDisplayWords(slot.ayah, preferences.scriptStyle).joinToString(" ")
                    }
                    GlassCard(
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tokens.buttonFill,
                                border = BorderStroke(0.9.dp, tokens.buttonBorder),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = slot.ayah.ayah.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.cardPrimaryInk
                                    )
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = rememberQuranDrawText(formatted, preferences.arabicFontOption, preferences.scriptStyle),
                                    fontFamily = arabicFontFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 38.sp,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        letterSpacing = 0.sp,
                                        localeList = LocaleList("ar")
                                    ),
                                    color = tokens.cardPrimaryInk,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                is AyahSequenceSlot.Missing -> {
                    val revealed = feedbackState == QuestionFeedbackState.CORRECT
                    val revealedText = remember(question.targetAyah, preferences.scriptStyle) {
                        QuranScriptFormatter.formatDisplayWords(question.targetAyah, preferences.scriptStyle)
                            .joinToString(" ")
                    }
                    GlassCard(
                        cornerRadius = 24.dp,
                        accentTint = if (revealed) statusColors.correctText else MaterialTheme.colorScheme.primary,
                        borderTint = if (revealed) statusColors.correctText else tokens.activeBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("puzzle_missing_ayah_slot")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (revealed) statusColors.correctText else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = slot.ayahNumber.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            if (revealed) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = rememberQuranDrawText(revealedText, preferences.arabicFontOption, preferences.scriptStyle),
                                        fontFamily = arabicFontFamily,
                                        fontSize = 23.sp,
                                        lineHeight = 38.sp,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = statusColors.correctText,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Text(
                                    text = lString(R.string.puzzle_missing_ayah_placeholder, slot.ayahNumber),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentInk,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    HorizontalDivider(color = tokens.hairlineInk)

    PuzzleChoiceCardsList(
        choices = question.choices,
        selectedChoiceId = selectedChoiceId,
        feedbackState = feedbackState,
        preferences = preferences,
        arabicFontFamily = arabicFontFamily,
        onSelectChoice = onSelectChoice
    )
}

@Composable
private fun PuzzleChoiceCardsList(
    choices: List<PuzzleTextChoice>,
    selectedChoiceId: String?,
    feedbackState: QuestionFeedbackState,
    preferences: ReaderPreferences,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    onSelectChoice: (String) -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val statusColors = recitationStatusColors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        choices.forEach { choice ->
            val isPicked = choice.id == selectedChoiceId
            val isCorrectReveal = feedbackState == QuestionFeedbackState.CORRECT && choice.isCorrect
            val isWrongPick = feedbackState == QuestionFeedbackState.WRONG && isPicked

            val formatted = remember(choice.text, preferences.scriptStyle) {
                choice.text.split(" ").joinToString(" ") {
                    QuranScriptFormatter.formatWord(it, preferences.scriptStyle)
                }
            }

            GlassCard(
                cornerRadius = 24.dp,
                accentTint = when {
                    isCorrectReveal -> statusColors.correctText
                    isWrongPick -> MaterialTheme.colorScheme.error
                    else -> null
                },
                borderTint = when {
                    isCorrectReveal -> statusColors.correctText
                    isWrongPick -> MaterialTheme.colorScheme.error
                    else -> null
                },
                onClick = if (feedbackState != QuestionFeedbackState.CORRECT) {
                    { onSelectChoice(choice.id) }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("puzzle_choice_${choice.id}")
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = rememberQuranDrawText(formatted, preferences.arabicFontOption, preferences.scriptStyle),
                        fontFamily = arabicFontFamily,
                        fontSize = 24.sp,
                        lineHeight = 40.sp,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        color = when {
                            isCorrectReveal -> statusColors.correctText
                            isWrongPick -> MaterialTheme.colorScheme.error
                            else -> tokens.cardPrimaryInk
                        },
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PuzzleFeedbackBottomBar(
    feedbackState: QuestionFeedbackState,
    isLastQuestion: Boolean,
    onContinue: () -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val backdrop = LocalPaperGlassBackdrop.current
    val statusColors = recitationStatusColors
    AnimatedVisibility(
        visible = feedbackState != QuestionFeedbackState.IDLE,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val isCorrect = feedbackState == QuestionFeedbackState.CORRECT
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            OpticalGlassSurface(
                shape = SquircleShape(28.dp),
                cornerRadius = 28.dp,
                preset = OpticalGlassPreset.CRYSTAL,
                accentTint = if (isCorrect) statusColors.correctText else MaterialTheme.colorScheme.error,
                borderTint = if (isCorrect) statusColors.correctText else MaterialTheme.colorScheme.error,
                backdrop = backdrop,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("puzzle_feedback_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isCorrect) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = statusColors.correctText,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (isCorrect) {
                                lString(R.string.puzzle_feedback_correct)
                            } else {
                                lString(R.string.puzzle_feedback_try_again)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect) statusColors.correctText else tokens.cardPrimaryInk
                        )
                    }

                    if (isCorrect) {
                        GlassPillButton(
                            text = if (isLastQuestion) {
                                lString(R.string.puzzle_action_finish)
                            } else {
                                lString(R.string.puzzle_action_continue)
                            },
                            emphasized = true,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                            onClick = onContinue,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "puzzle_continue_btn"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PuzzleCelebrationSummary(
    session: ActivePuzzleSession,
    hasNextStageInSurah: Boolean,
    onPlayAgain: () -> Unit,
    onPlayNext: () -> Unit,
    onBackToMap: () -> Unit
) {
    val statusColors = recitationStatusColors
    val accuracyPct = remember(session.totalQuestions, session.mistakesCount) {
        val totalAttempts = (session.totalQuestions + session.mistakesCount).coerceAtLeast(1)
        ((session.totalQuestions.toFloat() / totalAttempts.toFloat()) * 100f).roundToInt().coerceIn(1, 100)
    }

    val starScales = remember { listOf(Animatable(0.2f), Animatable(0.2f), Animatable(0.2f)) }
    LaunchedEffect(session.earnedStars) {
        starScales.forEachIndexed { idx, anim ->
            delay(idx * 130L)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    val headlineRes = when (session.earnedStars) {
        3 -> R.string.puzzle_summary_title_3_stars
        2 -> R.string.puzzle_summary_title_2_stars
        else -> R.string.puzzle_summary_title_1_star
    }

    GlassScreenCanvas { _, tokens ->
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .testTag("puzzle_summary_screen"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Big Animated 1–3 Golden Stars
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in 0 until 3) {
                            val earned = (idx + 1) <= session.earnedStars
                            val size = if (idx == 1) 66.dp else 54.dp
                            Icon(
                                imageVector = if (earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (earned) PuzzleGoldStarColor else tokens.mutedInk.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .size(size)
                                    .scale(starScales[idx].value)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = lString(headlineRes),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.primaryInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = session.round.surah.transliteration,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.accentInk,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Stats row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryStatPill(
                            label = lString(R.string.summary_accuracy),
                            value = "$accuracyPct%",
                            accent = statusColors.correctText,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatPill(
                            label = lString(R.string.puzzle_stat_best_streak),
                            value = "${session.bestStreak}",
                            accent = PuzzleGoldStarColor,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatPill(
                            label = lString(R.string.puzzle_stat_stars),
                            value = "${session.earnedStars}/3",
                            accent = tokens.accentInk,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Primary CTA: Next Stage or Next Surah
                    GlassPillButton(
                        text = if (hasNextStageInSurah) {
                            lString(R.string.puzzle_action_next_stage)
                        } else {
                            lString(R.string.puzzle_action_next_surah)
                        },
                        leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        emphasized = true,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        onClick = onPlayNext,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "puzzle_summary_next_btn"
                    )

                    GlassPillButton(
                        text = lString(R.string.puzzle_action_play_again),
                        leadingIcon = Icons.Filled.Replay,
                        selected = true,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                        onClick = onPlayAgain,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "puzzle_summary_replay_btn"
                    )

                    GlassPillButton(
                        text = lString(R.string.puzzle_action_back_to_map),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                        onClick = onBackToMap,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "puzzle_summary_map_btn"
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = rememberGlassChromeTokens()
    GlassCard(
        cornerRadius = 24.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.cardMutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
