package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.align.TajweedRule
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.MushafDisplayStyle
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.ReadingSurfacePreset
import com.example.data.ScriptStyle
import com.example.data.TranslationKeys
import com.example.data.TranslationMeta
import com.example.ui.localization.lString
import com.example.ui.theme.LocalTajweedColors
import com.example.ui.theme.resolveReadingSurfaceColors
import kotlin.math.roundToInt

private enum class DisplaySettingsTab {
    FONT_AND_SCRIPT,
    LAYOUT_AND_SPACING,
    READING
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DisplaySettingsSheet(
    preferences: ReaderPreferences,
    availableTranslations: List<TranslationMeta> = emptyList(),
    onFontSizeChange: (Float) -> Unit,
    onArabicFontOptionChange: (ArabicFontOption) -> Unit,
    onScriptStyleChange: (ScriptStyle) -> Unit,
    onReadingSurfaceChange: (ReadingSurfacePreset) -> Unit,
    onMushafDisplayStyleChange: (MushafDisplayStyle) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onWordSpacingChange: (Float) -> Unit,
    onAyahNumberStyleChange: (AyahNumberStyle) -> Unit,
    onTajweedColorsChange: (Boolean) -> Unit,
    onTajweedRuleToggle: (TajweedRule, Boolean) -> Unit,
    onShowLatinTransliterationChange: (Boolean) -> Unit = {},
    onTranslationChange: (String) -> Unit = {},
    onMutashabihatAlertsChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tajweedColors = LocalTajweedColors.current
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
    val surfaceColors = resolveReadingSurfaceColors(preferences.readingSurface)
    val enabledRules = remember(
        preferences.tajweedMaddEnabled,
        preferences.tajweedGhunnahEnabled,
        preferences.tajweedQalqalahEnabled,
        preferences.tajweedIkhfaEnabled,
        preferences.tajweedIdghamEnabled
    ) {
        enabledTajweedRules(preferences)
    }

    var activeTab by rememberSaveable { mutableStateOf(DisplaySettingsTab.FONT_AND_SCRIPT) }
    val bodyScrollState = rememberScrollState()
    LaunchedEffect(activeTab) {
        bodyScrollState.scrollTo(0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lString(R.string.sheet_appearance_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("appearance_close_button")
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Sticky Live Quran Preview (pinned above tabs so every tweak is visible live)
            val rawSample = lString(R.string.setting_font_sample)
            val previewWords = remember(rawSample, preferences.scriptStyle) {
                rawSample
                    .trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .map { w -> QuranScriptFormatter.formatWord(w, preferences.scriptStyle) }
            }
            val ayahMarkerText = remember(preferences.ayahNumberStyle) {
                formatArabicAyahMarker(1, preferences.ayahNumberStyle)
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = surfaceColors.pageBackground,
                border = BorderStroke(1.dp, surfaceColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("display_sticky_live_preview")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(
                                space = preferences.wordSpacingDp.dp,
                                alignment = Alignment.CenterHorizontally
                            ),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            previewWords.forEachIndexed { idx, wordText ->
                                val styledWord = remember(
                                    wordText,
                                    preferences.tajweedColorsEnabled,
                                    enabledRules,
                                    tajweedColors
                                ) {
                                    buildTajweedAnnotatedString(
                                        text = wordText,
                                        enabled = preferences.tajweedColorsEnabled,
                                        colors = tajweedColors,
                                        enabledRules = enabledRules
                                    )
                                }
                                if (idx == previewWords.lastIndex) {
                                    // Keep ayah numeral marker attached to the last word
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = styledWord,
                                            fontFamily = arabicFontFamily,
                                            fontSize = preferences.arabicFontSizeSp.sp,
                                            lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.Normal,
                                                letterSpacing = 0.sp,
                                                localeList = LocaleList("ar")
                                            ),
                                            color = surfaceColors.primaryInk
                                        )
                                        Text(
                                            text = ayahMarkerText,
                                            fontFamily = arabicFontFamily,
                                            fontSize = (preferences.arabicFontSizeSp * 0.80f).sp,
                                            lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.Normal,
                                                letterSpacing = 0.sp,
                                                localeList = LocaleList("ar")
                                            ),
                                            color = surfaceColors.ornamentAccent
                                        )
                                    }
                                } else {
                                    Text(
                                        text = styledWord,
                                        fontFamily = arabicFontFamily,
                                        fontSize = preferences.arabicFontSizeSp.sp,
                                        lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = surfaceColors.primaryInk
                                    )
                                }
                            }
                        }
                    }

                    if (preferences.showLatinTransliteration) {
                        Text(
                            text = lString(R.string.setting_latin_sample),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (preferences.translationFontSizeSp - 0.5f).coerceAtLeast(11.5f).sp,
                                lineHeight = (preferences.translationFontSizeSp * 1.35f).sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = surfaceColors.ornamentAccent,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("display_preview_latin_sample")
                        )
                    }

                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = surfaceColors.hairlineBorder.copy(alpha = 0.65f)
                    )

                    val previewTranslationSample = if (preferences.selectedTranslationKey == TranslationKeys.INDONESIAN_KEMENAG) {
                        lString(R.string.setting_translation_sample_kemenag)
                    } else {
                        lString(R.string.setting_translation_sample)
                    }

                    Text(
                        text = previewTranslationSample,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = preferences.translationFontSizeSp.sp,
                            lineHeight = (preferences.translationFontSizeSp * 1.4f).sp
                        ),
                        color = surfaceColors.secondaryInk,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pinned 3-Tab Switcher
            ExpressiveConnectedToggleGroup(
                options = listOf(
                    ExpressiveToggleOption(
                        value = DisplaySettingsTab.FONT_AND_SCRIPT,
                        label = lString(R.string.display_tab_font_script),
                        testTag = "display_tab_font_script"
                    ),
                    ExpressiveToggleOption(
                        value = DisplaySettingsTab.LAYOUT_AND_SPACING,
                        label = lString(R.string.display_tab_layout),
                        testTag = "display_tab_layout"
                    ),
                    ExpressiveToggleOption(
                        value = DisplaySettingsTab.READING,
                        label = lString(R.string.display_tab_reading),
                        testTag = "display_tab_reading"
                    )
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Scrollable Tab Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(bodyScrollState)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                val chipColors = ikhfaFilterChipColors()

                when (activeTab) {
                    DisplaySettingsTab.FONT_AND_SCRIPT -> {
                        // 1. Arabic Font Size
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lString(R.string.setting_arabic_font_size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = lString(
                                    R.string.setting_font_size_value,
                                    preferences.arabicFontSizeSp.roundToInt()
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { onFontSizeChange(preferences.arabicFontSizeSp - 2f) },
                                enabled = preferences.arabicFontSizeSp > ReaderPreferences.MIN_ARABIC_FONT_SP,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("font_decrease_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = lString(R.string.cd_decrease_font)
                                )
                            }

                            Slider(
                                value = preferences.arabicFontSizeSp,
                                onValueChange = { value ->
                                    val snapped = (value / 2f).roundToInt() * 2f
                                    onFontSizeChange(snapped)
                                },
                                valueRange = ReaderPreferences.MIN_ARABIC_FONT_SP..ReaderPreferences.MAX_ARABIC_FONT_SP,
                                steps = ((ReaderPreferences.MAX_ARABIC_FONT_SP - ReaderPreferences.MIN_ARABIC_FONT_SP) / 2f).toInt() - 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("font_size_slider")
                            )

                            FilledTonalIconButton(
                                onClick = { onFontSizeChange(preferences.arabicFontSizeSp + 2f) },
                                enabled = preferences.arabicFontSizeSp < ReaderPreferences.MAX_ARABIC_FONT_SP,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("font_increase_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = lString(R.string.cd_increase_font)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 2. Arabic Font Family (1 full-width card per row)
                        Text(
                            text = lString(R.string.setting_arabic_font_family),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(R.string.setting_arabic_font_preview_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val fontEntries = listOf(
                            Triple(ArabicFontOption.KFGQPC_HAFS, R.string.font_kfgqpc_hafs, R.string.font_kfgqpc_hafs_sub),
                            Triple(ArabicFontOption.AMIRI_QURAN, R.string.font_amiri_quran, R.string.font_amiri_quran_sub),
                            Triple(ArabicFontOption.SCHEHERAZADE_NEW, R.string.font_scheherazade, R.string.font_scheherazade_sub),
                            Triple(ArabicFontOption.NOTO_NASKH_ARABIC, R.string.font_noto_naskh, R.string.font_noto_naskh_sub),
                            Triple(ArabicFontOption.INDOPAK_NASTALIQ, R.string.font_indopak_nastaliq, R.string.font_indopak_nastaliq_sub),
                            Triple(ArabicFontOption.AMIRI_CLASSIC, R.string.font_amiri_classic, R.string.font_amiri_classic_sub)
                        )
                        val cardSample = remember(preferences.scriptStyle) {
                            "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"
                                .split(" ")
                                .joinToString(" ") { QuranScriptFormatter.formatWord(it, preferences.scriptStyle) }
                        }
                        val previewFontSize = preferences.arabicFontSizeSp.coerceIn(22f, 34f)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            fontEntries.forEach { (option, titleRes, subRes) ->
                                val selected = preferences.arabicFontOption == option
                                Surface(
                                    onClick = { onArabicFontOptionChange(option) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("font_card_${option.key}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = lString(titleRes),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = lString(subRes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = cardSample,
                                                fontFamily = resolveArabicFontFamily(option),
                                                fontSize = previewFontSize.sp,
                                                lineHeight = (previewFontSize * 1.72f).sp,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Normal,
                                                    letterSpacing = 0.sp,
                                                    localeList = LocaleList("ar")
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Start,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 3. Combined Arabic Text Style & Tajweed Color Rules section
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = lString(R.string.setting_script_and_tajweed_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = lString(R.string.setting_script_style_desc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        ScriptStyle.UTHMANI to R.string.script_style_uthmani,
                                        ScriptStyle.UTHMANI_REGULAR to R.string.script_style_uthmani_regular,
                                        ScriptStyle.INDO_PAK to R.string.script_style_indopak,
                                        ScriptStyle.LPMQ to R.string.script_style_lpmq,
                                        ScriptStyle.TAJWEED to R.string.script_style_tajweed
                                    ).forEach { (style, res) ->
                                        val sel = preferences.scriptStyle == style
                                        FilterChip(
                                            selected = sel,
                                            onClick = { onScriptStyleChange(style) },
                                            label = { Text(lString(res)) },
                                            leadingIcon = if (sel) {
                                                {
                                                    Icon(
                                                        Icons.Filled.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            colors = chipColors,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("script_style_${style.key}")
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )

                                SheetToggleRow(
                                    label = lString(R.string.setting_tajweed_colors),
                                    checked = preferences.tajweedColorsEnabled,
                                    onCheckedChange = onTajweedColorsChange,
                                    testTag = "sheet_tajweed_switch"
                                )
                                if (preferences.tajweedColorsEnabled) {
                                    TajweedRuleSelectorAndLegend(
                                        preferences = preferences,
                                        onRuleToggle = onTajweedRuleToggle
                                    )
                                }
                            }
                        }
                    }

                    DisplaySettingsTab.LAYOUT_AND_SPACING -> {
                        // 1. Reading Surface Presets (1 full-width card per row)
                        Text(
                            text = lString(R.string.setting_reading_surface),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(R.string.setting_reading_surface_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val surfacePresets = listOf(
                            Triple(
                                ReadingSurfacePreset.APP_THEME,
                                R.string.surface_app_theme,
                                MaterialTheme.colorScheme.background to MaterialTheme.colorScheme.onBackground
                            ),
                            Triple(
                                ReadingSurfacePreset.WARM_MUSHAF_IVORY,
                                R.string.surface_warm_ivory,
                                Color(0xFFFAF5E8) to Color(0xFF1E1A13)
                            ),
                            Triple(
                                ReadingSurfacePreset.AGED_PARCHMENT,
                                R.string.surface_aged_parchment,
                                Color(0xFFF0E3C6) to Color(0xFF2B1F12)
                            ),
                            Triple(
                                ReadingSurfacePreset.TRUE_BLACK_OLED,
                                R.string.surface_true_black_oled,
                                Color(0xFF000000) to Color(0xFFF3EFE8)
                            )
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            surfacePresets.forEach { (preset, labelRes, swatchPair) ->
                                val selected = preferences.readingSurface == preset
                                Surface(
                                    onClick = { onReadingSurfaceChange(preset) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("surface_preset_${preset.key}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(swatchPair.first)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        ) {
                                            Text(
                                                text = "أ",
                                                color = swatchPair.second,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Normal,
                                                letterSpacing = 0.sp
                                            )
                                        }
                                        Text(
                                            text = lString(labelRes),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        // 2. True 15-Line Madinah Mushaf layout toggle
                        SheetToggleRow(
                            label = lString(R.string.setting_mushaf_15_line),
                            checked = preferences.mushafDisplayStyle == MushafDisplayStyle.FIXED_15_LINE,
                            onCheckedChange = { fixed ->
                                onMushafDisplayStyleChange(
                                    if (fixed) MushafDisplayStyle.FIXED_15_LINE else MushafDisplayStyle.FLOW
                                )
                            },
                            testTag = "sheet_mushaf_15line_switch"
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        // 3. Spacing & Translation Size sliders
                        LabeledSliderRow(
                            label = lString(R.string.setting_line_height),
                            valueLabel = String.format("%.2f×", preferences.arabicLineHeightMultiplier),
                            value = preferences.arabicLineHeightMultiplier,
                            range = ReaderPreferences.MIN_LINE_HEIGHT..ReaderPreferences.MAX_LINE_HEIGHT,
                            onValueChange = { onLineHeightChange((it * 20f).roundToInt() / 20f) }
                        )

                        LabeledSliderRow(
                            label = lString(R.string.setting_word_spacing),
                            valueLabel = "${preferences.wordSpacingDp.roundToInt()} dp",
                            value = preferences.wordSpacingDp,
                            range = ReaderPreferences.MIN_WORD_SPACING_DP..ReaderPreferences.MAX_WORD_SPACING_DP,
                            onValueChange = { onWordSpacingChange(it.roundToInt().toFloat()) }
                        )

                        LabeledSliderRow(
                            label = lString(R.string.setting_translation_font_size),
                            valueLabel = "${preferences.translationFontSizeSp.roundToInt()} sp",
                            value = preferences.translationFontSizeSp,
                            range = ReaderPreferences.MIN_TRANSLATION_FONT_SP..ReaderPreferences.MAX_TRANSLATION_FONT_SP,
                            onValueChange = { onTranslationFontSizeChange(it.roundToInt().toFloat()) }
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        // 4. Ayah Numeral Style
                        Text(
                            text = lString(R.string.setting_ayah_numeral_style),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = preferences.ayahNumberStyle == AyahNumberStyle.ARABIC_INDIC,
                                onClick = { onAyahNumberStyleChange(AyahNumberStyle.ARABIC_INDIC) },
                                label = { Text(lString(R.string.ayah_num_arabic_indic)) },
                                leadingIcon = if (preferences.ayahNumberStyle == AyahNumberStyle.ARABIC_INDIC) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = chipColors,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ayah_num_arabic_indic")
                            )
                            FilterChip(
                                selected = preferences.ayahNumberStyle == AyahNumberStyle.WESTERN,
                                onClick = { onAyahNumberStyleChange(AyahNumberStyle.WESTERN) },
                                label = { Text(lString(R.string.ayah_num_western)) },
                                leadingIcon = if (preferences.ayahNumberStyle == AyahNumberStyle.WESTERN) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = chipColors,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ayah_num_western")
                            )
                        }
                    }

                    DisplaySettingsTab.READING -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SheetToggleRow(
                                    label = lString(R.string.setting_latin_transliteration),
                                    checked = preferences.showLatinTransliteration,
                                    onCheckedChange = onShowLatinTransliterationChange,
                                    testTag = "sheet_latin_transliteration_switch"
                                )
                                Text(
                                    text = lString(R.string.setting_latin_transliteration_desc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                SheetToggleRow(
                                    label = lString(R.string.setting_mutashabihat_alerts),
                                    checked = preferences.mutashabihatAlertsEnabled,
                                    onCheckedChange = onMutashabihatAlertsChange,
                                    testTag = "sheet_mutashabihat_switch"
                                )
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                SheetToggleRow(
                                    label = lString(R.string.setting_keep_screen_on),
                                    checked = preferences.keepScreenOn,
                                    onCheckedChange = onKeepScreenOnChange,
                                    testTag = "sheet_keep_screen_switch"
                                )
                            }
                        }

                        if (availableTranslations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = lString(R.string.translation_section_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SheetTranslationOptionCard(
                                    title = lString(R.string.translation_off),
                                    subtitle = null,
                                    selected = preferences.selectedTranslationKey.isBlank(),
                                    onClick = { onTranslationChange(TranslationKeys.OFF) },
                                    testTag = "sheet_translation_opt_off"
                                )
                                availableTranslations.forEach { meta ->
                                    SheetTranslationOptionCard(
                                        title = meta.title,
                                        subtitle = "${meta.publisher} · ${meta.source}",
                                        selected = preferences.selectedTranslationKey == meta.key,
                                        onClick = { onTranslationChange(meta.key) },
                                        testTag = "sheet_translation_opt_${meta.key}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TajweedRuleSelectorAndLegend(
    preferences: ReaderPreferences,
    onRuleToggle: (TajweedRule, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTajweedColors.current
    var inspectedRule by remember { mutableStateOf<TajweedRule?>(null) }

    val rules = listOf(
        Triple(TajweedRule.MADD, preferences.tajweedMaddEnabled, R.string.tajweed_madd),
        Triple(TajweedRule.GHUNNAH, preferences.tajweedGhunnahEnabled, R.string.tajweed_ghunnah),
        Triple(TajweedRule.QALQALAH, preferences.tajweedQalqalahEnabled, R.string.tajweed_qalqalah),
        Triple(TajweedRule.IKHFA, preferences.tajweedIkhfaEnabled, R.string.tajweed_ikhfa),
        Triple(TajweedRule.IDGHAM, preferences.tajweedIdghamEnabled, R.string.tajweed_idgham)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = lString(R.string.tajweed_tap_rule_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            rules.forEach { (rule, isEnabled, labelRes) ->
                val ruleColor = tajweedColorFor(rule, colors)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isEnabled) {
                        ruleColor.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = if (inspectedRule == rule) 1.5.dp else 1.dp,
                        color = if (isEnabled) ruleColor else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .testTag("tajweed_rule_chip_${rule.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clickable(role = Role.Checkbox) {
                                    onRuleToggle(rule, !isEnabled)
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isEnabled) ruleColor else MaterialTheme.colorScheme.outline)
                            )
                            Text(
                                text = lString(labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isEnabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = {
                                inspectedRule = if (inspectedRule == rule) null else rule
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("tajweed_rule_info_${rule.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = lString(R.string.tajweed_rule_info_cd, lString(labelRes)),
                                tint = ruleColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Tap-for-rule explanation & Quranic example card
        inspectedRule?.let { rule ->
            val ruleColor = tajweedColorFor(rule, colors)
            val (titleRes, descRes, exampleArabic) = when (rule) {
                TajweedRule.MADD -> Triple(R.string.tajweed_madd, R.string.tajweed_madd_desc, "وَلَا ٱلضَّآلِّينَ")
                TajweedRule.GHUNNAH -> Triple(R.string.tajweed_ghunnah, R.string.tajweed_ghunnah_desc, "إِنَّ ٱللَّهَ")
                TajweedRule.QALQALAH -> Triple(R.string.tajweed_qalqalah, R.string.tajweed_qalqalah_desc, "قُلْ هُوَ ٱللَّهُ أَحَدٌ")
                TajweedRule.IKHFA -> Triple(R.string.tajweed_ikhfa, R.string.tajweed_ikhfa_desc, "مِن قَبْلُ")
                TajweedRule.IDGHAM -> Triple(R.string.tajweed_idgham, R.string.tajweed_idgham_desc, "مَن يَعْمَلْ")
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = ruleColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, ruleColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tajweed_rule_legend_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lString(titleRes),
                            style = MaterialTheme.typography.titleSmall,
                            color = ruleColor
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = exampleArabic,
                                fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Text(
                        text = lString(descRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun TajweedLegendRow(modifier: Modifier = Modifier) {
    val colors = LocalTajweedColors.current
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        LegendDotLabel(colors.ghunnah, lString(R.string.tajweed_ghunnah))
        LegendDotLabel(colors.qalqalah, lString(R.string.tajweed_qalqalah))
        LegendDotLabel(colors.madd, lString(R.string.tajweed_madd))
        LegendDotLabel(colors.ikhfa, lString(R.string.tajweed_ikhfa))
        LegendDotLabel(colors.idgham, lString(R.string.tajweed_idgham))
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SheetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}

@Composable
private fun SheetTranslationOptionCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
