package com.example.ui.components.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ArabicFontOption
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.ScriptStyle
import com.example.ui.components.quranDrawText
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import kotlin.math.roundToInt

private class Edition(val style: ScriptStyle, val name: Int, val line: Int)

private val EDITIONS = listOf(
    Edition(ScriptStyle.UTHMANI, R.string.mushaf_edition_madani_1421_title, R.string.display_edition_madani_1421),
    Edition(ScriptStyle.UTHMANI_REGULAR, R.string.mushaf_edition_classic_1405_title, R.string.display_edition_classic_1405),
    Edition(ScriptStyle.SHEMERLY, R.string.mushaf_edition_shemerly_title, R.string.display_edition_shemerly),
    Edition(ScriptStyle.INDO_PAK, R.string.mushaf_edition_indopak_title, R.string.display_edition_indopak),
    Edition(ScriptStyle.LPMQ, R.string.mushaf_edition_imlaei_iqro_title, R.string.display_edition_imlaei)
)

private val FONT_NAMES = mapOf(
    ArabicFontOption.KFGQPC_HAFS to (R.string.font_kfgqpc_hafs to R.string.display_font_hafs_line),
    ArabicFontOption.AMIRI_QURAN to (R.string.font_amiri_quran to R.string.display_font_amiri_quran_line),
    ArabicFontOption.SCHEHERAZADE_NEW to (R.string.font_scheherazade to R.string.display_font_scheherazade_line),
    ArabicFontOption.NOTO_NASKH_ARABIC to (R.string.font_noto_naskh to R.string.display_font_noto_line),
    ArabicFontOption.INDOPAK_NASTALIQ to (R.string.font_indopak_nastaliq to R.string.display_font_indopak_line),
    ArabicFontOption.AMIRI_CLASSIC to (R.string.font_amiri_classic to R.string.display_font_amiri_classic_line)
)

/** Ayah 112:1, adapted to a script the same way the reader adapts it. */
private fun sample(style: ScriptStyle): String =
    "قُلْ هُوَ ٱللَّهُ أَحَدٌ".split(" ").joinToString(" ") { QuranScriptFormatter.formatWord(it, style) }

@Composable
internal fun TextTab(
    preferences: ReaderPreferences,
    onFontSizeChange: (Float) -> Unit,
    onScriptStyleChange: (ScriptStyle) -> Unit,
    onArabicFontOptionChange: (ArabicFontOption) -> Unit
) {
    val size = preferences.arabicFontSizeSp
    OptionCard {
        Stepper(
            label = lString(R.string.display_text_size),
            valueText = lString(R.string.setting_font_size_value, size.roundToInt()),
            value = size,
            range = ReaderPreferences.MIN_ARABIC_FONT_SP..ReaderPreferences.MAX_ARABIC_FONT_SP,
            onSlide = { onFontSizeChange((it / 2f).roundToInt() * 2f) },
            onMinus = { onFontSizeChange(size - 2f) },
            onPlus = { onFontSizeChange(size + 2f) },
            minusLabel = lString(R.string.cd_decrease_font),
            plusLabel = lString(R.string.cd_increase_font),
            tag = "font_size_slider",
            minusTag = "font_decrease_button",
            plusTag = "font_increase_button",
            steps = ((ReaderPreferences.MAX_ARABIC_FONT_SP - ReaderPreferences.MIN_ARABIC_FONT_SP) / 2f).toInt() - 1
        )
    }

    OptionCard(lString(R.string.display_edition_heading), spacing = 8.dp) {
        Column(
            Modifier.fillMaxWidth().selectableGroup().testTag("mushaf_edition_carousel"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EDITIONS.forEach { edition ->
                val selected = preferences.scriptStyle == edition.style ||
                    (preferences.scriptStyle == ScriptStyle.TAJWEED && edition.style == ScriptStyle.UTHMANI)
                val font = edition.style.recommendedFont()
                RadioRow(selected, { onScriptStyleChange(edition.style) }, "script_style_${edition.style.key}") {
                    Text(lString(edition.name), style = RoomType.RowTitle, color = roomColors().ink)
                    Text(lString(edition.line), style = RoomType.Small, color = roomColors().muted)
                    Specimen(quranDrawText(sample(edition.style), font), font)
                }
            }
        }
    }

    val recommended = preferences.scriptStyle.recommendedFont()
    val automatic = preferences.arabicFontOption == recommended
    val current = lString(FONT_NAMES.getValue(preferences.arabicFontOption).first)
    var open by rememberSaveable { mutableStateOf(false) }
    val openState = lString(if (open) R.string.display_state_open else R.string.display_state_closed)
    OptionCard {
        RoomRow(
            title = lString(R.string.display_change_font),
            supporting = lString(if (automatic) R.string.display_font_auto else R.string.display_font_custom, current),
            onClick = { open = !open },
            trailing = { Icon(if (open) RoomIcons.ChevronDown else RoomIcons.ChevronEnd, null, tint = roomColors().ink) },
            modifier = Modifier
                .testTag("custom_font_override_row")
                .semantics { stateDescription = openState }
        )
        if (!automatic) {
            RoomButton(
                lString(R.string.display_font_use_edition),
                { onArabicFontOptionChange(recommended) },
                Modifier.testTag("custom_font_reset_btn"),
                RoomButtonStyle.TEXT
            )
        }
        if (open) {
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup().testTag("font_family_carousel"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FONT_NAMES.forEach { (option, names) ->
                    RadioRow(preferences.arabicFontOption == option, { onArabicFontOptionChange(option) }, "font_card_${option.key}") {
                        Text(lString(names.first), style = RoomType.RowTitle, color = roomColors().ink)
                        Text(lString(names.second), style = RoomType.Small, color = roomColors().muted)
                        Specimen(quranDrawText(sample(preferences.scriptStyle), option), option)
                    }
                }
            }
        }
    }
}
