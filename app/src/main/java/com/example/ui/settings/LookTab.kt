package com.example.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.ReaderPreferences
import com.example.ui.components.ColorPalettePickerSection
import com.example.ui.components.paletteDisplayName
import com.example.ui.glass.GroupPlace
import com.example.ui.localization.lString
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.roomColors
import com.example.ui.theme.BrandGold
import com.example.ui.theme.resolveColorScheme

@Composable
internal fun LookTab(
    visible: Boolean,
    preferences: ReaderPreferences,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorPaletteChange: (AppColorPalette) -> Unit,
    onGlassEnabledChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenDisplaySettings: (() -> Unit)?
) {
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }
    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }

    val themeLabel = lString(
        when (preferences.themeMode) {
            AppThemeMode.LIGHT -> R.string.theme_light
            AppThemeMode.DARK -> R.string.theme_dark
            AppThemeMode.SYSTEM -> R.string.theme_system
        }
    )
    val themeSummary = if (preferences.glassEnabled) {
        "$themeLabel · ${lString(R.string.setting_glass)}"
    } else {
        themeLabel
    }
    val paletteSummary = paletteDisplayName(preferences.colorPalette)
    val languageSummary = lString(
        if (preferences.language == AppLanguage.ENGLISH) R.string.language_en else R.string.language_id
    )

    SettingsList(visible) {
        item(key = "theme") {
            AccordionSettingsCard(
                title = lString(R.string.setting_theme),
                summary = themeSummary,
                expanded = expandedSection == "theme",
                onToggle = { toggleSection("theme") },
                headerTestTag = "settings_accordion_theme"
            ) {
                ThemeScenes(preferences.themeMode, preferences.colorPalette, onThemeModeChange)
                RoomSwitchRow(
                    title = lString(R.string.setting_glass),
                    supporting = lString(R.string.setting_glass_desc),
                    checked = preferences.glassEnabled,
                    onCheckedChange = onGlassEnabledChange,
                    modifier = Modifier.padding(top = 8.dp).testTag("settings_glass_switch")
                )
            }
        }
        item(key = "palette") {
            AccordionSettingsCard(
                title = lString(R.string.setting_color_title),
                summary = paletteSummary,
                expanded = expandedSection == "palette",
                onToggle = { toggleSection("palette") },
                headerTestTag = "settings_accordion_palette"
            ) {
                ColorPalettePickerSection(preferences.colorPalette, preferences.themeMode, onColorPaletteChange)
            }
        }
        item(key = "language") {
            AccordionSettingsCard(
                title = lString(R.string.setting_language),
                summary = languageSummary,
                expanded = expandedSection == "language",
                onToggle = { toggleSection("language") },
                headerTestTag = "settings_accordion_language"
            ) {
                val languages = AppLanguage.entries
                RoomChoice(
                    options = languages.map {
                        lString(if (it == AppLanguage.ENGLISH) R.string.language_en else R.string.language_id)
                    },
                    selected = languages.indexOf(preferences.language),
                    onSelect = { onLanguageChange(languages[it]) },
                    testTags = languages.map { "language_opt_${it.code}" }
                )
            }
        }
        if (onOpenDisplaySettings != null) {
            item(key = "reading_display") {
                RoomRow(
                    title = lString(R.string.settings_reading_display),
                    modifier = Modifier.testTag("settings_open_display_sheet_card"),
                    supporting = lString(R.string.settings_reading_display_desc),
                    onClick = onOpenDisplaySettings,
                    trailing = { Icon(RoomIcons.ChevronEnd, null, Modifier.size(22.dp), tint = roomColors().ink) },
                    place = GroupPlace.ONLY
                )
            }
        }
    }
}

/** Three drawn scenes from the chosen palette's own light and dark colours. */
@Composable
private fun ThemeScenes(selected: AppThemeMode, palette: AppColorPalette, onSelect: (AppThemeMode) -> Unit) {
    val light = resolveColorScheme(palette, false)
    val dark = resolveColorScheme(palette, true)
    val modes = listOf(
        AppThemeMode.LIGHT to R.string.theme_light,
        AppThemeMode.DARK to R.string.theme_dark,
        AppThemeMode.SYSTEM to R.string.theme_system
    )
    val stacked = largeText()

    @Composable
    fun scene(mode: AppThemeMode, modifier: Modifier) {
        val colors = roomColors()
        val on = mode == selected
        Canvas(
            modifier
                .aspectRatio(0.82f)
                .border(
                    if (on) 3.dp else 1.dp,
                    if (on) colors.accent else colors.outline,
                    RoundedCornerShape(20.dp)
                )
                .padding(5.dp)
                .clip(RoundedCornerShape(15.dp))
        ) {
            when (mode) {
                AppThemeMode.LIGHT -> drawScene(light)
                AppThemeMode.DARK -> drawScene(dark)
                AppThemeMode.SYSTEM -> {
                    drawScene(light)
                    val half = Path().apply {
                        moveTo(size.width, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    clipPath(half) { drawScene(dark) }
                }
            }
        }
    }

    @Composable
    fun label(mode: AppThemeMode, res: Int, modifier: Modifier) {
        val on = mode == selected
        Text(
            lString(res),
            style = RoomType.Body.copy(fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Normal),
            color = roomColors().ink,
            textAlign = TextAlign.Center,
            modifier = modifier
        )
    }

    fun Modifier.choice(mode: AppThemeMode) = this
        .testTag("theme_opt_${mode.key}")
        .selectable(mode == selected, role = Role.RadioButton) { onSelect(mode) }

    if (stacked) {
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            modes.forEach { (mode, res) ->
                Row(
                    Modifier.fillMaxWidth().choice(mode),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    scene(mode, Modifier.width(72.dp))
                    label(mode, res, Modifier.weight(1f, fill = false))
                    if (mode == selected) Icon(RoomIcons.Check, null, Modifier.size(24.dp), tint = roomColors().accent)
                }
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            modes.forEach { (mode, res) ->
                Column(Modifier.weight(1f).choice(mode), horizontalAlignment = Alignment.CenterHorizontally) {
                    // On a wide screen full width would make the pictures taller than the window.
                    scene(mode, Modifier.widthIn(max = 120.dp).fillMaxWidth())
                    label(mode, res, Modifier.padding(top = 6.dp, bottom = 4.dp))
                }
            }
        }
    }
}

/** A Home card in miniature: paper, a card with the brand dot, a line under it. */
private fun DrawScope.drawScene(scheme: ColorScheme) {
    val w = size.width
    val h = size.height
    drawRect(scheme.background)
    drawRoundRect(
        scheme.primaryContainer,
        topLeft = Offset(w * 0.14f, h * 0.13f),
        size = Size(w * 0.72f, h * 0.5f),
        cornerRadius = CornerRadius(w * 0.12f)
    )
    drawGem(BrandGold, Offset(w / 2, h * 0.38f), w * 0.19f)
    drawRoundRect(
        scheme.surfaceContainerHighest,
        topLeft = Offset(w * 0.14f, h * 0.73f),
        size = Size(w * 0.72f, h * 0.13f),
        cornerRadius = CornerRadius(h * 0.065f)
    )
}
