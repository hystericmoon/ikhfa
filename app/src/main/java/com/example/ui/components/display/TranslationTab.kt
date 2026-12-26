package com.example.ui.components.display

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ReaderPreferences
import com.example.data.TranslationMeta
import com.example.ui.localization.lString
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
internal fun TranslationTab(
    preferences: ReaderPreferences,
    availableTranslations: List<TranslationMeta>,
    onOpenTranslationSettings: (() -> Unit)?,
    onTranslationFontSizeChange: (Float) -> Unit,
    onShowLatinTransliterationChange: (Boolean) -> Unit,
    onShowFootnotesChange: (Boolean) -> Unit,
    onMutashabihatAlertsChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit
) {
    val colors = roomColors()
    val key = preferences.selectedTranslationKey
    val translationOn = key.isNotBlank()
    val current = if (!translationOn) {
        lString(R.string.translation_off)
    } else {
        availableTranslations.firstOrNull { it.key == key }?.title ?: key
    }
    OptionCard {
        RoomRow(
            title = lString(R.string.display_translation_row),
            supporting = current,
            onClick = onOpenTranslationSettings,
            trailing = onOpenTranslationSettings?.let {
                { Text(lString(R.string.display_translation_change), style = RoomType.Button, color = colors.accent) }
            },
            modifier = Modifier.testTag("sheet_translation_settings_shortcut")
        )
    }

    // The size also sets the Latin letters, so it stays usable while either is shown.
    val sizeUsed = translationOn || preferences.showLatinTransliteration
    val size = preferences.translationFontSizeSp
    val range = ReaderPreferences.MIN_TRANSLATION_FONT_SP..ReaderPreferences.MAX_TRANSLATION_FONT_SP
    OptionCard(spacing = 8.dp) {
        Stepper(
            label = lString(R.string.display_translation_size),
            valueText = lString(R.string.setting_font_size_value, size.roundToInt()),
            value = size,
            range = range,
            onSlide = { onTranslationFontSizeChange(it.roundToInt().toFloat()) },
            onMinus = { onTranslationFontSizeChange((ceil(size) - 1f).coerceIn(range)) },
            onPlus = { onTranslationFontSizeChange((floor(size) + 1f).coerceIn(range)) },
            minusLabel = lString(R.string.display_translation_smaller),
            plusLabel = lString(R.string.display_translation_larger),
            tag = "translation_size_slider",
            enabled = sizeUsed
        )
        if (!translationOn) {
            Text(
                lString(if (sizeUsed) R.string.display_translation_off_latin else R.string.display_translation_off),
                style = RoomType.Small,
                color = roomColors().muted
            )
        }
    }

    OptionCard {
        RoomSwitchRow(
            title = lString(R.string.display_latin),
            supporting = lString(R.string.display_latin_note),
            checked = preferences.showLatinTransliteration,
            onCheckedChange = onShowLatinTransliterationChange,
            modifier = Modifier.testTag("sheet_latin_transliteration_switch")
        )
        RoomSwitchRow(
            title = lString(R.string.display_footnotes),
            supporting = lString(R.string.display_footnotes_note),
            checked = preferences.showFootnotes,
            onCheckedChange = onShowFootnotesChange,
            modifier = Modifier.testTag("sheet_footnotes_switch")
        )
        RoomSwitchRow(
            title = lString(R.string.display_similar),
            supporting = lString(R.string.display_similar_note),
            checked = preferences.mutashabihatAlertsEnabled,
            onCheckedChange = onMutashabihatAlertsChange,
            modifier = Modifier.testTag("sheet_mutashabihat_switch")
        )
        RoomSwitchRow(
            title = lString(R.string.display_screen_on),
            supporting = lString(R.string.display_screen_on_note),
            checked = preferences.keepScreenOn,
            onCheckedChange = onKeepScreenOnChange,
            modifier = Modifier.testTag("sheet_keep_screen_switch")
        )
    }
}
