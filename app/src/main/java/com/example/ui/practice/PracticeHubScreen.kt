package com.example.ui.practice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.IkhfaAppGraph
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.itemsIndexed
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GroupPlace
import com.example.ui.glass.glass
import com.example.ui.glass.groupPlace
import com.example.ui.room.LocalRoomBottomSpace
import com.example.ui.room.RoomContentTop
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.HideMode
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.memorization.SalahPresetEntity
import com.example.ui.components.PracticeHubTab
import com.example.ui.localization.lString
import com.example.ui.memorization.CreateSalahPresetDialog
import com.example.ui.memorization.MemorizationViewModel
import com.example.ui.room.Room
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomEmpty
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomTab
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.theme.AmiriQuranFontFamily

private enum class PracticeRangePreset { FULL, FIRST_TEN, CUSTOM }

/** Placeholder slots inside the localized practice setup sentence. */
internal enum class PracticeSentenceSlot { SURAH, START_AYAH, END_AYAH, HIDE_MODE }

internal sealed interface PracticeSentencePart {
    data class Text(val word: String) : PracticeSentencePart
    data class Blank(val slot: PracticeSentenceSlot) : PracticeSentencePart
}

private val PlaceholderRegex = Regex("%([1-4])\\\$s")

/**
 * Parses one localized sentence resource containing positional `%1$s`..`%4$s` placeholders
 * into wrapping word tokens and indivisible blank slots, regardless of word order.
 */
internal fun parsePracticeSentence(template: String): List<PracticeSentencePart> {
    val parts = mutableListOf<PracticeSentencePart>()
    var cursor = 0
    for (match in PlaceholderRegex.findAll(template)) {
        val before = template.substring(cursor, match.range.first)
        before.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.forEach { word ->
            parts += PracticeSentencePart.Text(word)
        }
        val slot = when (match.groupValues[1]) {
            "1" -> PracticeSentenceSlot.SURAH
            "2" -> PracticeSentenceSlot.START_AYAH
            "3" -> PracticeSentenceSlot.END_AYAH
            else -> PracticeSentenceSlot.HIDE_MODE
        }
        parts += PracticeSentencePart.Blank(slot)
        cursor = match.range.last + 1
    }
    if (cursor < template.length) {
        val tail = template.substring(cursor)
        tail.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.forEach { word ->
            parts += PracticeSentencePart.Text(word)
        }
    }
    return parts
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PracticeHubScreen(
    activeTab: PracticeHubTab,
    surahs: List<SurahInfo>,
    preferences: ReaderPreferences,
    memorizationViewModel: MemorizationViewModel,
    onStartRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onStartCommute: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onNavigateBack: () -> Unit,
    onSelectTab: (PracticeHubTab) -> Unit = {},
    onChangeHideMode: (HideMode) -> Unit = {},
    onToggleWhisperHints: (Boolean) -> Unit = {},
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val appGraph = remember(context) { IkhfaAppGraph.get(context.applicationContext) }
    val memState by memorizationViewModel.uiState.collectAsStateWithLifecycle()
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }
    val defaultSurah = preferences.bookmark?.surahNumber ?: 67

    var selectedSurahNumber by rememberSaveable { mutableIntStateOf(defaultSurah) }
    var rangePreset by rememberSaveable { mutableStateOf(PracticeRangePreset.FIRST_TEN) }
    var customStartInput by rememberSaveable { mutableStateOf("1") }
    var customEndInput by rememberSaveable { mutableStateOf("5") }
    var showSurahPicker by rememberSaveable { mutableStateOf(false) }
    var showRangePicker by rememberSaveable { mutableStateOf(false) }
    var showHideModePicker by rememberSaveable { mutableStateOf(false) }
    var showCreateSalahDialog by rememberSaveable { mutableStateOf(false) }
    var showTrapQuizSheet by rememberSaveable { mutableStateOf(false) }

    val selectedSurah = surahMap[selectedSurahNumber] ?: surahs.firstOrNull()
    val maxAyah = selectedSurah?.ayahCount ?: 30

    LaunchedEffect(selectedSurahNumber, maxAyah) {
        val currentEnd = customEndInput.toIntOrNull() ?: maxAyah
        if (currentEnd > maxAyah) customEndInput = maxAyah.toString()
        val currentStart = customStartInput.toIntOrNull() ?: 1
        if (currentStart > maxAyah) customStartInput = "1"
    }

    val resolvedStart = when (rangePreset) {
        PracticeRangePreset.FULL -> 1
        PracticeRangePreset.FIRST_TEN -> 1
        PracticeRangePreset.CUSTOM -> (customStartInput.toIntOrNull() ?: 1).coerceIn(1, maxAyah)
    }
    val resolvedEnd = when (rangePreset) {
        PracticeRangePreset.FULL -> maxAyah
        PracticeRangePreset.FIRST_TEN -> 10.coerceAtMost(maxAyah)
        PracticeRangePreset.CUSTOM -> (customEndInput.toIntOrNull() ?: maxAyah).coerceIn(resolvedStart, maxAyah)
    }

    val tabs = listOf(
        RoomTab(lString(R.string.practice_tab_recite), "practice_tab_recite"),
        RoomTab(lString(R.string.practice_tab_commute), "practice_tab_commute"),
        RoomTab(lString(R.string.practice_tab_salah), "practice_tab_salah")
    )

    RoomScaffold(
        room = Room.PRACTICE,
        title = lString(R.string.room_practice_title),
        onBack = onNavigateBack,
        actions = {
            if (activeTab == PracticeHubTab.SALAH_PREP) {
                RoomIconButton(
                    icon = RoomIcons.Add,
                    contentDescription = lString(R.string.salah_preset_add_btn),
                    onClick = { showCreateSalahDialog = true },
                    modifier = Modifier.testTag("add_salah_preset_btn")
                )
            }
        },
        tabs = tabs,
        selectedTab = activeTab.ordinal,
        onTabSelected = { onSelectTab(PracticeHubTab.entries[it]) }
    ) { tabIndex ->
        when (PracticeHubTab.entries[tabIndex]) {
            PracticeHubTab.RECITE_STUDIO, PracticeHubTab.COMMUTE_MODE -> {
                val isCommute = PracticeHubTab.entries[tabIndex] == PracticeHubTab.COMMUTE_MODE
                val surahLabel = selectedSurah?.transliteration
                    ?: lString(R.string.surah_fallback_name, selectedSurahNumber)
                val hideLabel = practiceHideShortLabel(preferences.defaultHideMode)
                val sentenceTemplate = lString(
                    if (isCommute) R.string.practice_sentence_commute else R.string.practice_sentence_recite
                )
                val sentenceParts = remember(sentenceTemplate) { parsePracticeSentence(sentenceTemplate) }

                // "Or repeat" offers due review first, else last read, else most recent session.
                val firstDue = memState.dueQueue.firstOrNull()
                val lastRead = preferences.bookmark
                val lastSession = memState.recentSessions.firstOrNull()
                val repeatTarget: Triple<Int, Int, Int>? = when {
                    firstDue != null -> Triple(firstDue.surah, firstDue.startAyah, firstDue.endAyah)
                    lastRead != null -> {
                        val bmMax = surahMap[lastRead.surahNumber]?.ayahCount ?: lastRead.ayahNumber
                        Triple(lastRead.surahNumber, lastRead.ayahNumber, (lastRead.ayahNumber + 9).coerceAtMost(bmMax))
                    }
                    lastSession != null -> Triple(lastSession.surah, lastSession.startAyah, lastSession.endAyah)
                    else -> null
                }
                val repeatTag = when {
                    firstDue != null -> "practice_quick_due_card"
                    lastRead != null -> "practice_quick_last_read_card"
                    else -> "practice_quick_recent_card"
                }

                PracticeSentencePage(
                    isCommute = isCommute,
                    parts = sentenceParts,
                    surahLabel = surahLabel,
                    startAyah = resolvedStart,
                    endAyah = resolvedEnd,
                    hideLabel = hideLabel,
                    whisperEnabled = preferences.handsFreeWhisperEnabled,
                    repeatLabel = repeatTarget?.let { (s, a, b) ->
                        val sName = surahMap[s]?.transliteration ?: lString(R.string.surah_fallback_name, s)
                        lString(R.string.practice_or_repeat, sName, a, b)
                    },
                    repeatTag = repeatTag,
                    onPickSurah = { showSurahPicker = true },
                    onPickRange = { showRangePicker = true },
                    onPickHideMode = { showHideModePicker = true },
                    onRepeatClick = repeatTarget?.let { (s, a, b) ->
                        {
                            if (isCommute) onStartCommute(s, a, b) else onStartRecite(s, a, b)
                        }
                    },
                    onStart = {
                        if (isCommute) {
                            onStartCommute(selectedSurahNumber, resolvedStart, resolvedEnd)
                        } else {
                            onStartRecite(selectedSurahNumber, resolvedStart, resolvedEnd)
                        }
                    },
                    onOpenTrapQuiz = { showTrapQuizSheet = true }
                )
            }

            PracticeHubTab.SALAH_PREP -> {
                PracticeSalahTab(
                    presets = memState.salahPresets,
                    surahMap = surahMap,
                    onAddPreset = { showCreateSalahDialog = true },
                    onRehearseRange = onStartRecite,
                    onDeletePreset = memorizationViewModel::deleteSalahPreset
                )
            }
        }
    }

    if (showSurahPicker) {
        PracticeSurahPickerSheet(
            surahs = surahs,
            selectedSurahNumber = selectedSurahNumber,
            onSelect = { surah ->
                selectedSurahNumber = surah.number
                customStartInput = "1"
                customEndInput = surah.ayahCount.toString()
                showSurahPicker = false
            },
            onDismiss = { showSurahPicker = false }
        )
    }

    if (showRangePicker) {
        PracticeRangePickerSheet(
            maxAyah = maxAyah,
            preset = rangePreset,
            customStart = customStartInput,
            customEnd = customEndInput,
            onApply = { newPreset, startStr, endStr ->
                rangePreset = newPreset
                customStartInput = startStr
                customEndInput = endStr
                showRangePicker = false
            },
            onDismiss = { showRangePicker = false }
        )
    }

    if (showHideModePicker) {
        PracticeHideModeSheet(
            selected = preferences.defaultHideMode,
            whisperEnabled = preferences.handsFreeWhisperEnabled,
            onSelectHideMode = { mode ->
                onChangeHideMode(mode)
            },
            onToggleWhisper = onToggleWhisperHints,
            onDismiss = { showHideModePicker = false }
        )
    }

    if (showCreateSalahDialog) {
        CreateSalahPresetDialog(
            surahMap = surahMap,
            onSave = { title, r1S, r1Start, r1End, r2S, r2Start, r2End ->
                memorizationViewModel.saveSalahPreset(title, r1S, r1Start, r1End, r2S, r2Start, r2End)
            },
            onDismiss = { showCreateSalahDialog = false }
        )
    }

    if (showTrapQuizSheet) {
        MutashabihatQuizSheet(
            trapsRepository = appGraph.mutashabihatTrapsRepository,
            quranRepository = appGraph.quranRepository,
            surahMap = surahMap,
            onReadAyah = onOpenReader,
            onReciteAyah = { s, a ->
                val maxA = surahMap[s]?.ayahCount ?: a
                onStartRecite(s, a, maxA.coerceAtMost(a + 2))
            },
            onDismiss = { showTrapQuizSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeSentencePage(
    isCommute: Boolean,
    parts: List<PracticeSentencePart>,
    surahLabel: String,
    startAyah: Int,
    endAyah: Int,
    hideLabel: String,
    whisperEnabled: Boolean,
    repeatLabel: String?,
    repeatTag: String,
    onPickSurah: () -> Unit,
    onPickRange: () -> Unit,
    onPickHideMode: () -> Unit,
    onRepeatClick: (() -> Unit)?,
    onStart: () -> Unit,
    onOpenTrapQuiz: () -> Unit = {}
) {
    val sentenceStyle = RoomType.Title.copy(
        fontSize = 31.sp,
        lineHeight = 46.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = RoomContentTop,
                bottom = 16.dp + LocalRoomBottomSpace.current
            )
            .testTag("practice_hub_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(Modifier.fillMaxWidth()) {
            val colors = roomColors()
            // Tight, so the start button below stays on a phone screen.
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_sentence_flow")
            ) {
                parts.forEach { part ->
                    when (part) {
                        is PracticeSentencePart.Text -> {
                            Text(
                                text = part.word,
                                style = sentenceStyle,
                                color = colors.ink
                            )
                        }
                        is PracticeSentencePart.Blank -> {
                            val (value, onClick, tag) = when (part.slot) {
                                PracticeSentenceSlot.SURAH -> Triple(surahLabel, onPickSurah, "practice_pick_surah_btn")
                                PracticeSentenceSlot.START_AYAH -> Triple(startAyah.toString(), onPickRange, "practice_range_from_btn")
                                PracticeSentenceSlot.END_AYAH -> Triple(endAyah.toString(), onPickRange, "practice_range_to_btn")
                                PracticeSentenceSlot.HIDE_MODE -> Triple(hideLabel, onPickHideMode, "practice_hide_mode_btn")
                            }
                            SentenceBlankButton(
                                text = value,
                                ink = colors.ink,
                                style = sentenceStyle,
                                onClick = onClick,
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }
                }
            }

            // Side by side when both fit, one under the other when they do not.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
            if (repeatLabel != null && onRepeatClick != null) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onRepeatClick)
                        .padding(vertical = 8.dp)
                        .testTag(repeatTag),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = repeatLabel,
                        style = RoomType.Body.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        ),
                        color = colors.ink
                    )
                }
            }

            if (!isCommute) {
                val whisperText = lString(
                    if (whisperEnabled) R.string.practice_whisper_on else R.string.practice_whisper_off
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onPickHideMode)
                        .padding(vertical = 6.dp)
                        .testTag("practice_whisper_status_line"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = whisperText,
                        style = RoomType.Small,
                        color = colors.ink
                    )
                }
            }
            }
            }
        }

        GlassCard(Modifier.fillMaxWidth(), GlassRole.HERO) {
            val colors = roomColors()
            val startLabel = lString(
                if (isCommute) R.string.practice_start_commute else R.string.practice_start_reciting
            )
            val startHint = lString(
                if (isCommute) R.string.practice_commute_hint else R.string.practice_voice_checked_hint
            )
            Text(
                text = lString(
                    if (isCommute) R.string.practice_tab_commute else R.string.practice_tab_recite
                ),
                style = RoomType.Title.copy(fontSize = 26.sp, lineHeight = 32.sp),
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = startHint,
                style = RoomType.Small,
                color = colors.muted,
                modifier = Modifier.padding(top = 4.dp)
            )
            RoomButton(
                text = startLabel,
                onClick = onStart,
                icon = if (isCommute) RoomIcons.Listen else RoomIcons.Mic,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .testTag(if (isCommute) "practice_start_commute_btn" else "practice_start_recite_btn")
            )
        }

        if (!isCommute) {
            GlassCard(Modifier.fillMaxWidth()) {
                val colors = roomColors()
                Text(
                    text = lString(R.string.trap_card_title),
                    style = RoomType.Heading,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = lString(R.string.trap_card_body),
                    style = RoomType.Small,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                RoomButton(
                    text = lString(R.string.trap_card_btn),
                    onClick = onOpenTrapQuiz,
                    style = RoomButtonStyle.SECONDARY,
                    icon = RoomIcons.Tafsir,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("practice_open_trap_quiz_btn")
                )
            }
        }
    }
}

@Composable
private fun SentenceBlankButton(
    text: String,
    ink: androidx.compose.ui.graphics.Color,
    style: androidx.compose.ui.text.TextStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .glass(GlassRole.BUTTON, 10.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                val underline = 3.dp.toPx()
                drawRect(
                    color = ink,
                    topLeft = Offset(0f, size.height - underline),
                    size = Size(size.width, underline)
                )
            }
            .padding(horizontal = 10.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = style,
            color = ink
        )
    }
}

@Composable
private fun PracticeSalahTab(
    presets: List<SalahPresetEntity>,
    surahMap: Map<Int, SurahInfo>,
    onAddPreset: () -> Unit,
    onRehearseRange: (surah: Int, start: Int, end: Int) -> Unit,
    onDeletePreset: (Long) -> Unit
) {
    if (presets.isEmpty()) {
        RoomEmpty(
            title = lString(R.string.salah_presets_heading),
            message = lString(R.string.salah_presets_empty),
            actionLabel = lString(R.string.salah_preset_add_btn),
            onAction = onAddPreset,
            modifier = Modifier.testTag("practice_hub_list")
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("practice_hub_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = RoomContentTop,
            bottom = 16.dp + LocalRoomBottomSpace.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(items = presets, key = { _, it -> "practice_salah_${it.id}" }) { index, preset ->
            val s1 = surahMap[preset.rakah1Surah]?.transliteration
                ?: lString(R.string.surah_fallback_name, preset.rakah1Surah)
            val s2 = surahMap[preset.rakah2Surah]?.transliteration
                ?: lString(R.string.surah_fallback_name, preset.rakah2Surah)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salah_preset_${preset.id}")
            ) {
                val colors = roomColors()
                // The list's own heading lies in its first card, never bare on the drawing.
                if (index == 0) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lString(R.string.salah_presets_heading),
                            style = RoomType.Small,
                            color = colors.muted,
                            modifier = Modifier.semantics { heading() }
                        )
                        RoomButton(
                            text = lString(R.string.salah_preset_add_btn),
                            onClick = onAddPreset,
                            style = RoomButtonStyle.TEXT
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = preset.title,
                        style = RoomType.Heading,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    RoomIconButton(
                        icon = RoomIcons.Delete,
                        contentDescription = lString(R.string.action_delete),
                        onClick = { onDeletePreset(preset.id) }
                    )
                }

                RoomRow(
                    title = lString(R.string.salah_rakah_1_short),
                    supporting = "$s1 ${preset.rakah1StartAyah}–${preset.rakah1EndAyah}",
                    trailing = {
                        RoomButton(
                            text = lString(R.string.salah_start_btn),
                            onClick = {
                                onRehearseRange(preset.rakah1Surah, preset.rakah1StartAyah, preset.rakah1EndAyah)
                            },
                            style = RoomButtonStyle.PRIMARY
                        )
                    },
                    onClick = {
                        onRehearseRange(preset.rakah1Surah, preset.rakah1StartAyah, preset.rakah1EndAyah)
                    }
                )

                RoomRow(
                    title = lString(R.string.salah_rakah_2_short),
                    supporting = "$s2 ${preset.rakah2StartAyah}–${preset.rakah2EndAyah}",
                    trailing = {
                        RoomButton(
                            text = lString(R.string.salah_start_btn),
                            onClick = {
                                onRehearseRange(preset.rakah2Surah, preset.rakah2StartAyah, preset.rakah2EndAyah)
                            },
                            style = RoomButtonStyle.SECONDARY
                        )
                    },
                    onClick = {
                        onRehearseRange(preset.rakah2Surah, preset.rakah2StartAyah, preset.rakah2EndAyah)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeSurahPickerSheet(
    surahs: List<SurahInfo>,
    selectedSurahNumber: Int,
    onSelect: (SurahInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(surahs, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) surahs
        else surahs.filter {
            it.number.toString() == q ||
                it.transliteration.lowercase().contains(q) ||
                it.englishName.lowercase().contains(q) ||
                it.indonesianName.lowercase().contains(q) ||
                it.arabicName.contains(q)
        }
    }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.practice_pick_surah_sheet_title),
        scrollable = false
    ) {
        RoomTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = lString(R.string.practice_search_surah_hint),
            leadingIcon = RoomIcons.Search,
            onClear = { query = "" },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
        ) {
            itemsIndexed(items = filtered, key = { _, it -> it.number }) { index, surah ->
                RoomRow(
                    title = "${surah.number}. ${surah.transliteration}",
                    supporting = lString(R.string.surah_ayah_count, surah.ayahCount),
                    trailing = {
                        Text(
                            text = surah.arabicName,
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 22.sp,
                            color = roomColors().ink
                        )
                    },
                    checked = surah.number == selectedSurahNumber,
                    onClick = { onSelect(surah) },
                    place = groupPlace(index, filtered.size)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeRangePickerSheet(
    maxAyah: Int,
    preset: PracticeRangePreset,
    customStart: String,
    customEnd: String,
    onApply: (PracticeRangePreset, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var localPreset by rememberSaveable { mutableStateOf(preset) }
    var startText by rememberSaveable { mutableStateOf(customStart) }
    var endText by rememberSaveable { mutableStateOf(customEnd) }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.practice_range_label),
        action = {
            RoomButton(
                text = lString(R.string.action_done),
                onClick = { onApply(localPreset, startText, endText) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_range_apply_btn")
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            RoomChoice(
                options = listOf(
                    lString(R.string.practice_range_full),
                    lString(R.string.practice_range_first_ten),
                    lString(R.string.practice_range_custom)
                ),
                selected = localPreset.ordinal,
                onSelect = { localPreset = PracticeRangePreset.entries[it] },
                testTags = listOf("practice_range_full", "practice_range_first_ten", "practice_range_custom")
            )

            if (localPreset == PracticeRangePreset.CUSTOM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RoomTextField(
                        value = startText,
                        onValueChange = { startText = it.filter(Char::isDigit).take(3) },
                        label = lString(R.string.practice_range_from),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("practice_custom_from_input")
                    )
                    RoomTextField(
                        value = endText,
                        onValueChange = { endText = it.filter(Char::isDigit).take(3) },
                        label = lString(R.string.practice_range_to),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("practice_custom_to_input")
                    )
                }
                Text(
                    text = "1–$maxAyah",
                    style = RoomType.Small,
                    color = roomColors().muted
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeHideModeSheet(
    selected: HideMode,
    whisperEnabled: Boolean,
    onSelectHideMode: (HideMode) -> Unit,
    onToggleWhisper: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        HideMode.HIDE_UPCOMING to R.string.hide_mode_upcoming,
        HideMode.HIDE_WHOLE_AYAH to R.string.hide_mode_whole_ayah,
        HideMode.FIRST_LETTER_ONLY to R.string.hide_mode_first_letter,
        HideMode.SMART_FADE to R.string.hide_mode_smart_fade,
        HideMode.TRANSITION_DRILL to R.string.hide_mode_transitions,
        HideMode.SHOW_ALL to R.string.hide_mode_show_all
    )

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.practice_hide_sheet_title)
    ) {
        options.forEachIndexed { index, (mode, labelRes) ->
            RoomRow(
                title = lString(labelRes),
                checked = selected == mode,
                onClick = { onSelectHideMode(mode) },
                modifier = Modifier.testTag("practice_hide_opt_${mode.key}"),
                place = groupPlace(index, options.size)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        RoomSwitchRow(
            title = lString(R.string.practice_whisper_switch_title),
            supporting = lString(R.string.practice_whisper_switch_sub),
            checked = whisperEnabled,
            onCheckedChange = onToggleWhisper,
            modifier = Modifier.testTag("practice_whisper_switch"),
            place = GroupPlace.ONLY
        )
    }
}

@Composable
private fun practiceHideShortLabel(mode: HideMode): String = when (mode) {
    HideMode.SHOW_ALL -> lString(R.string.practice_hide_short_show_all)
    HideMode.HIDE_UPCOMING -> lString(R.string.practice_hide_short_upcoming)
    HideMode.HIDE_WHOLE_AYAH -> lString(R.string.practice_hide_short_whole_ayah)
    HideMode.FIRST_LETTER_ONLY -> lString(R.string.practice_hide_short_first_letter)
    HideMode.SMART_FADE -> lString(R.string.practice_hide_short_fade)
    HideMode.TRANSITION_DRILL -> lString(R.string.practice_hide_short_transitions)
}
