package com.example.ui.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlignerStrictness
import com.example.data.ConcealmentStyle
import com.example.data.HideMode
import com.example.data.MistakeFeedbackStyle
import com.example.data.ReaderPreferences
import com.example.data.RecognitionEngineMode
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GroupPlace
import com.example.ui.glass.glass
import com.example.ui.localization.lString
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomSlider
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import kotlin.math.roundToInt

private val HIDE_MODES = listOf(
    Triple(HideMode.SHOW_ALL, R.string.hide_mode_show_all, R.string.hide_mode_show_all_desc),
    Triple(HideMode.HIDE_UPCOMING, R.string.hide_mode_upcoming, R.string.hide_mode_upcoming_desc),
    Triple(HideMode.HIDE_WHOLE_AYAH, R.string.hide_mode_whole_ayah, R.string.hide_mode_whole_ayah_desc),
    Triple(HideMode.FIRST_LETTER_ONLY, R.string.hide_mode_first_letter, R.string.hide_mode_first_letter_desc),
    Triple(HideMode.SMART_FADE, R.string.hide_mode_smart_fade, R.string.hide_mode_smart_fade_desc),
    Triple(HideMode.TRANSITION_DRILL, R.string.hide_mode_transitions, R.string.hide_mode_transitions_desc)
)

private val HINT_RANGE = 2..6

@Composable
internal fun RecitingTab(
    visible: Boolean,
    preferences: ReaderPreferences,
    onDefaultHideModeChange: (HideMode) -> Unit,
    onConcealmentStyleChange: (ConcealmentStyle) -> Unit,
    onAlignerStrictnessChange: (AlignerStrictness) -> Unit,
    onHesitationThresholdChange: (Int) -> Unit,
    onMistakeFeedbackStyleChange: (MistakeFeedbackStyle) -> Unit,
    onReciteAutoScrollChange: (Boolean) -> Unit,
    onHandsFreeWhisperChange: (Boolean) -> Unit,
    onRecognitionEngineModeChange: (RecognitionEngineMode) -> Unit
) {
    var expandedSection by rememberSaveable { mutableStateOf<String?>("hide_mode") }
    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }

    val hideModeSummary = lString(HIDE_MODES.firstOrNull { it.first == preferences.defaultHideMode }?.second ?: R.string.hide_mode_upcoming)
    val concealSummary = lString(
        when (preferences.concealmentStyle) {
            ConcealmentStyle.PILL -> R.string.conceal_pill
            ConcealmentStyle.UNDERLINE -> R.string.conceal_underline
            ConcealmentStyle.GHOST -> R.string.conceal_ghost
        }
    )
    val strictnessSummary = lString(
        when (preferences.alignerStrictness) {
            AlignerStrictness.LENIENT -> R.string.strictness_lenient
            AlignerStrictness.BALANCED -> R.string.strictness_balanced
            AlignerStrictness.STRICT -> R.string.strictness_strict
        }
    )
    val hintSummary = lString(R.string.settings_seconds, preferences.hesitationThresholdSeconds)
    val feedbackSummary = lString(
        when (preferences.mistakeFeedbackStyle) {
            MistakeFeedbackStyle.VIBRATION_ONLY -> R.string.feedback_vibration_only
            MistakeFeedbackStyle.SOFT_TONE -> R.string.feedback_soft_tone
            MistakeFeedbackStyle.SILENT_HIGHLIGHT -> R.string.feedback_silent_highlight
        }
    )
    val engineSummary = lString(
        when (preferences.recognitionEngineMode) {
            RecognitionEngineMode.GEMINI_CLOUD -> R.string.engine_gemini_title
            RecognitionEngineMode.ON_DEVICE_OFFLINE -> R.string.engine_offline_title
        }
    )

    SettingsList(visible) {
        item(key = "hide_mode") {
            AccordionSettingsCard(
                title = lString(R.string.setting_default_hide_mode),
                summary = hideModeSummary,
                expanded = expandedSection == "hide_mode",
                onToggle = { toggleSection("hide_mode") },
                headerTestTag = "settings_accordion_hide_mode"
            ) {
                Note(lString(R.string.setting_default_hide_mode_desc), Modifier.padding(bottom = 8.dp))
                val arabicFont = resolveArabicFontFamily(preferences.arabicFontOption)
                RadioColumn {
                    HIDE_MODES.forEach { (mode, title, description) ->
                        RadioRow(
                            title = lString(title),
                            supporting = lString(description),
                            selected = preferences.defaultHideMode == mode,
                            onSelect = { onDefaultHideModeChange(mode) },
                            testTag = "hide_mode_opt_${mode.key}",
                            below = {
                                HideModeExample(mode, preferences.concealmentStyle, arabicFont, preferences.arabicFontOption)
                            }
                        )
                    }
                }
            }
        }

        item(key = "concealment") {
            AccordionSettingsCard(
                title = lString(R.string.setting_concealment_style),
                summary = concealSummary,
                expanded = expandedSection == "concealment",
                onToggle = { toggleSection("concealment") },
                headerTestTag = "settings_accordion_concealment"
            ) {
                Note(lString(R.string.setting_concealment_style_desc), Modifier.padding(bottom = 10.dp))
                ConcealmentChoice(preferences, onConcealmentStyleChange)
            }
        }

        item(key = "strictness") {
            AccordionSettingsCard(
                title = lString(R.string.setting_aligner_strictness),
                summary = strictnessSummary,
                expanded = expandedSection == "strictness",
                onToggle = { toggleSection("strictness") },
                headerTestTag = "settings_accordion_strictness"
            ) {
                Note(lString(R.string.setting_aligner_strictness_desc), Modifier.padding(bottom = 8.dp))
                RadioColumn {
                    listOf(
                        Triple(AlignerStrictness.LENIENT, R.string.strictness_lenient, R.string.strictness_lenient_desc),
                        Triple(AlignerStrictness.BALANCED, R.string.strictness_balanced, R.string.strictness_balanced_desc),
                        Triple(AlignerStrictness.STRICT, R.string.strictness_strict, R.string.strictness_strict_desc)
                    ).forEach { (strictness, title, description) ->
                        RadioRow(
                            title = lString(title),
                            supporting = lString(description),
                            selected = preferences.alignerStrictness == strictness,
                            onSelect = { onAlignerStrictnessChange(strictness) },
                            testTag = "strictness_opt_${strictness.key}"
                        )
                    }
                }
            }
        }

        item(key = "hint_pause") {
            AccordionSettingsCard(
                title = lString(R.string.setting_hesitation_threshold),
                summary = hintSummary,
                expanded = expandedSection == "hint_pause",
                onToggle = { toggleSection("hint_pause") },
                headerTestTag = "settings_accordion_hint_pause"
            ) {
                Note(lString(R.string.setting_hesitation_threshold_desc), Modifier.padding(bottom = 8.dp))
                HintPause(preferences.hesitationThresholdSeconds, onHesitationThresholdChange)
            }
        }

        item(key = "feedback") {
            AccordionSettingsCard(
                title = lString(R.string.setting_mistake_feedback),
                summary = feedbackSummary,
                expanded = expandedSection == "feedback",
                onToggle = { toggleSection("feedback") },
                headerTestTag = "settings_accordion_feedback"
            ) {
                Note(lString(R.string.setting_mistake_feedback_desc), Modifier.padding(bottom = 8.dp))
                RadioColumn {
                    listOf(
                        Triple(MistakeFeedbackStyle.VIBRATION_ONLY, R.string.feedback_vibration_only, R.string.feedback_vibration_only_desc),
                        Triple(MistakeFeedbackStyle.SOFT_TONE, R.string.feedback_soft_tone, R.string.feedback_soft_tone_desc),
                        Triple(MistakeFeedbackStyle.SILENT_HIGHLIGHT, R.string.feedback_silent_highlight, R.string.feedback_silent_highlight_desc)
                    ).forEach { (style, title, description) ->
                        RadioRow(
                            title = lString(title),
                            supporting = lString(description),
                            selected = preferences.mistakeFeedbackStyle == style,
                            onSelect = { onMistakeFeedbackStyleChange(style) },
                            testTag = "mistake_feedback_${style.key}"
                        )
                    }
                }
            }
        }

        item(key = "switches") {
            Column {
                RoomSwitchRow(
                    title = lString(R.string.setting_recite_auto_scroll),
                    supporting = lString(R.string.setting_recite_auto_scroll_desc),
                    checked = preferences.reciteAutoScrollEnabled,
                    onCheckedChange = onReciteAutoScrollChange,
                    modifier = Modifier.testTag("settings_recite_autoscroll_switch"),
                    place = GroupPlace.FIRST
                )
                RoomSwitchRow(
                    title = lString(R.string.setting_hands_free_whisper),
                    supporting = lString(R.string.setting_hands_free_whisper_desc),
                    checked = preferences.handsFreeWhisperEnabled,
                    onCheckedChange = onHandsFreeWhisperChange,
                    modifier = Modifier.testTag("settings_whisper_switch"),
                    place = GroupPlace.LAST
                )
            }
        }

        item(key = "engine") {
            AccordionSettingsCard(
                title = lString(R.string.setting_recognition_engine),
                summary = engineSummary,
                expanded = expandedSection == "engine",
                onToggle = { toggleSection("engine") },
                headerTestTag = "settings_accordion_engine"
            ) {
                RadioColumn {
                    RadioRow(
                        title = lString(R.string.engine_gemini_title),
                        supporting = lString(R.string.engine_gemini_desc),
                        selected = preferences.recognitionEngineMode == RecognitionEngineMode.GEMINI_CLOUD,
                        onSelect = { onRecognitionEngineModeChange(RecognitionEngineMode.GEMINI_CLOUD) },
                        testTag = "engine_opt_gemini"
                    )
                    RadioRow(
                        title = lString(R.string.engine_offline_title),
                        supporting = lString(R.string.engine_offline_desc),
                        selected = preferences.recognitionEngineMode == RecognitionEngineMode.ON_DEVICE_OFFLINE,
                        onSelect = { onRecognitionEngineModeChange(RecognitionEngineMode.ON_DEVICE_OFFLINE) },
                        testTag = "engine_opt_offline"
                    )
                }
            }
        }
    }
}

/** Three radio options, each with its drawn sample. Side by side, stacked at large text. */
@Composable
private fun ConcealmentChoice(preferences: ReaderPreferences, onSelect: (ConcealmentStyle) -> Unit) {
    val arabicFont = resolveArabicFontFamily(preferences.arabicFontOption)
    val options = listOf(
        Triple(ConcealmentStyle.PILL, R.string.conceal_pill, R.string.conceal_pill_desc),
        Triple(ConcealmentStyle.UNDERLINE, R.string.conceal_underline, R.string.conceal_underline_desc),
        Triple(ConcealmentStyle.GHOST, R.string.conceal_ghost, R.string.conceal_ghost_desc)
    )
    val colors = roomColors()

    @Composable
    fun option(style: ConcealmentStyle, title: Int, description: Int, modifier: Modifier) {
        val on = preferences.concealmentStyle == style
        val shape = RoundedCornerShape(20.dp)
        Column(
            modifier
                .glass(if (on) GlassRole.THUMB else GlassRole.BUTTON, 20.dp)
                .then(if (on) Modifier.border(2.dp, colors.accent, shape) else Modifier)
                .clip(shape)
                .testTag("conceal_opt_${style.key}")
                .selectable(on, role = Role.RadioButton) { onSelect(style) }
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RadioGem(on)
            Column(Modifier.clearAndSetSemantics {}) {
                MiniArabicPreviewToken(
                    word = "ٱللَّهِ",
                    firstLetter = "ا…",
                    state = MiniTokenVisual.HIDDEN,
                    concealmentStyle = style,
                    arabicFontFamily = arabicFont,
                    arabicFontOption = preferences.arabicFontOption
                )
            }
            Text(
                lString(title),
                style = RoomType.Body.copy(fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold),
                color = colors.ink,
                textAlign = TextAlign.Center
            )
            Text(lString(description), style = RoomType.Small, color = if (on) colors.ink else colors.muted, textAlign = TextAlign.Center)
        }
    }

    if (largeText()) {
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (style, title, description) -> option(style, title, description, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Max).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (style, title, description) -> option(style, title, description, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

/** The value in words, a slider, and a button for each step. */
@Composable
private fun HintPause(seconds: Int, onChange: (Int) -> Unit) {
    val words = lString(R.string.settings_seconds, seconds)
    Text(words, style = RoomType.RowTitle, color = roomColors().ink, modifier = Modifier.clearAndSetSemantics {})
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RoomIconButton(
            MinusIcon,
            lString(R.string.settings_hint_shorter),
            { onChange(seconds - 1) },
            Modifier.testTag("settings_hint_minus"),
            enabled = seconds > HINT_RANGE.first
        )
        RoomSlider(
            value = seconds.toFloat().coerceIn(HINT_RANGE.first.toFloat(), HINT_RANGE.last.toFloat()),
            onValueChange = { onChange(it.roundToInt()) },
            label = lString(R.string.setting_hesitation_threshold),
            modifier = Modifier.weight(1f).testTag("settings_hint_slider"),
            valueRange = HINT_RANGE.first.toFloat()..HINT_RANGE.last.toFloat(),
            steps = HINT_RANGE.last - HINT_RANGE.first - 1,
            valueText = words
        )
        RoomIconButton(
            RoomIcons.Add,
            lString(R.string.settings_hint_longer),
            { onChange(seconds + 1) },
            Modifier.testTag("settings_hint_plus"),
            enabled = seconds < HINT_RANGE.last
        )
    }
}
