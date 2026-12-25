package com.example.ui.components.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.align.TajweedRule
import com.example.data.ReaderPreferences
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.enabledTajweedRules
import com.example.ui.components.rememberDrawnWidthRoom
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.localization.lString
import com.example.ui.room.GemSwitch
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.theme.LocalTajweedColors

private class Rule(
    val rule: TajweedRule,
    val name: Int,
    /** Names the colored letters, so color is never the only clue. */
    val line: Int,
    val about: Int,
    val sample: String,
    val example: String
)

private val RULES = listOf(
    Rule(TajweedRule.MADD, R.string.tajweed_madd, R.string.display_madd_line, R.string.tajweed_madd_desc, "ٱلضَّآلِّينَ", "وَلَا ٱلضَّآلِّينَ"),
    Rule(TajweedRule.GHUNNAH, R.string.tajweed_ghunnah, R.string.display_ghunnah_line, R.string.tajweed_ghunnah_desc, "إِنَّ", "إِنَّ ٱللَّهَ"),
    Rule(TajweedRule.QALQALAH, R.string.tajweed_qalqalah, R.string.display_qalqalah_line, R.string.tajweed_qalqalah_desc, "خَلَقْنَا", "قُلْ هُوَ ٱللَّهُ أَحَدٌ"),
    Rule(TajweedRule.IKHFA, R.string.tajweed_ikhfa, R.string.display_ikhfa_line, R.string.tajweed_ikhfa_desc, "مِن قَبْلُ", "مِن قَبْلُ"),
    Rule(TajweedRule.IDGHAM, R.string.tajweed_idgham, R.string.display_idgham_line, R.string.tajweed_idgham_desc, "مَن يَعْمَلْ", "مَن يَعْمَلْ")
)

@Composable
internal fun TajweedTab(
    preferences: ReaderPreferences,
    onTajweedColorsChange: (Boolean) -> Unit,
    onTajweedRuleToggle: (TajweedRule, Boolean) -> Unit
) {
    val colors = roomColors()
    val tajweed = LocalTajweedColors.current
    val enabled = enabledTajweedRules(preferences)
    val on = preferences.tajweedColorsEnabled
    val font = resolveArabicFontFamily(preferences.arabicFontOption)
    var openRule by rememberSaveable { mutableStateOf<TajweedRule?>(null) }

    OptionCard {
        RoomSwitchRow(
            title = lString(R.string.display_tajweed_colors),
            supporting = lString(if (on) R.string.display_tajweed_on_note else R.string.display_tajweed_off_note),
            checked = on,
            onCheckedChange = onTajweedColorsChange,
            modifier = Modifier.testTag("sheet_tajweed_switch")
        )
    }

    RULES.forEach { item ->
        val name = lString(item.name)
        val checked = item.rule in enabled
        val open = openRule == item.rule
        OptionCard {
            val colors = roomColors()
            Row(
                Modifier
                    .fillMaxWidth()
                    .testTag("tajweed_rule_chip_${item.rule.name.lowercase()}")
                    .toggleable(checked, enabled = on, role = Role.Switch) { onTajweedRuleToggle(item.rule, it) }
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(name, style = RoomType.RowTitle, color = if (on) colors.ink else colors.muted)
                    Text(lString(item.line), style = RoomType.Small, color = colors.muted)
                }
                GemSwitch(checked, onCheckedChange = null, enabled = on)
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val room = rememberDrawnWidthRoom()
                    Text(
                        text = buildTajweedAnnotatedString(
                            text = item.sample,
                            enabled = true,
                            colors = tajweed,
                            enabledRules = setOf(item.rule),
                            font = preferences.arabicFontOption
                        ),
                        fontFamily = font,
                        fontSize = 30.sp,
                        lineHeight = 56.sp,
                        style = RoomType.Body.copy(fontFamily = font, localeList = LocaleList("ar")),
                        color = colors.ink,
                        onTextLayout = room.onTextLayout,
                        modifier = Modifier
                            .testTag("tajweed_rule_sample_${item.rule.name.lowercase()}")
                            .clearAndSetSemantics {}
                            .then(room.modifier)
                    )
                }
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                val state = lString(if (open) R.string.display_state_open else R.string.display_state_closed)
                RoomIconButton(
                    RoomIcons.Info,
                    lString(R.string.tajweed_rule_info_cd, name),
                    { openRule = if (open) null else item.rule },
                    Modifier
                        .testTag("tajweed_rule_info_${item.rule.name.lowercase()}")
                        .semantics { stateDescription = state }
                )
            }
            if (open) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .glass(GlassRole.TRACK, 20.dp)
                        .testTag("tajweed_rule_legend_card")
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(lString(item.about), style = RoomType.Body, color = colors.ink)
                    Text(lString(R.string.display_tajweed_example), style = RoomType.Small, color = colors.muted)
                    Specimen(rememberQuranDrawText(item.example, preferences.arabicFontOption), preferences.arabicFontOption)
                }
            }
        }
    }
}
