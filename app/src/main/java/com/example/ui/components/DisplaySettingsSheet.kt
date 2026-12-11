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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.ReaderLayoutMode
import com.example.data.ReaderPreferences
import com.example.ui.localization.lString
import com.example.ui.theme.LocalTajweedColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DisplaySettingsSheet(
    preferences: ReaderPreferences,
    onFontSizeChange: (Float) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorPaletteChange: (AppColorPalette) -> Unit,
    onArabicFontOptionChange: (ArabicFontOption) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onWordSpacingChange: (Float) -> Unit,
    onReaderLayoutModeChange: (ReaderLayoutMode) -> Unit,
    onAyahNumberStyleChange: (AyahNumberStyle) -> Unit,
    onTajweedColorsChange: (Boolean) -> Unit,
    onMutashabihatAlertsChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tajweedColors = LocalTajweedColors.current
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lString(R.string.sheet_appearance_title),
                    style = MaterialTheme.typography.titleLarge,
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

            Spacer(modifier = Modifier.height(12.dp))

            // Live Uthmani Arabic preview with Tajweed & typography
            val sampleText = lString(R.string.setting_font_sample)
            val previewAnnotated = remember(sampleText, preferences.tajweedColorsEnabled, tajweedColors) {
                buildTajweedAnnotatedString(
                    text = sampleText,
                    enabled = preferences.tajweedColorsEnabled,
                    colors = tajweedColors
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = previewAnnotated,
                        fontFamily = arabicFontFamily,
                        fontSize = preferences.arabicFontSizeSp.sp,
                        lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. 60:30:10 Color Palettes (Masculine, Feminine, Classic — Light & Dark)
            Text(
                text = lString(R.string.setting_color_palette),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            ColorPalettePickerSection(
                selectedPalette = preferences.colorPalette,
                themeMode = preferences.themeMode,
                onSelectPalette = onColorPaletteChange
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Theme Mode
            Text(
                text = lString(R.string.setting_theme),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectableOptionPill(
                    label = lString(R.string.theme_system),
                    icon = Icons.Filled.BrightnessAuto,
                    selected = preferences.themeMode == AppThemeMode.SYSTEM,
                    onClick = { onThemeModeChange(AppThemeMode.SYSTEM) },
                    testTag = "theme_option_system"
                )
                SelectableOptionPill(
                    label = lString(R.string.theme_light),
                    icon = Icons.Filled.LightMode,
                    selected = preferences.themeMode == AppThemeMode.LIGHT,
                    onClick = { onThemeModeChange(AppThemeMode.LIGHT) },
                    testTag = "theme_option_light"
                )
                SelectableOptionPill(
                    label = lString(R.string.theme_dark),
                    icon = Icons.Filled.DarkMode,
                    selected = preferences.themeMode == AppThemeMode.DARK,
                    onClick = { onThemeModeChange(AppThemeMode.DARK) },
                    testTag = "theme_option_dark"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // 3. Arabic Font Size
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

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Arabic Font Family & Layout & Ayah Number Style
            Text(
                text = lString(R.string.setting_arabic_font_family),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            val chipColors = ikhfaFilterChipColors()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferences.arabicFontOption == ArabicFontOption.AMIRI_QURAN,
                    onClick = { onArabicFontOptionChange(ArabicFontOption.AMIRI_QURAN) },
                    label = { Text(lString(R.string.font_amiri_quran)) },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                FilterChip(
                    selected = preferences.arabicFontOption == ArabicFontOption.AMIRI_CLASSIC,
                    onClick = { onArabicFontOptionChange(ArabicFontOption.AMIRI_CLASSIC) },
                    label = { Text(lString(R.string.font_amiri_classic)) },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Line Height slider
            LabeledSliderRow(
                label = lString(R.string.setting_line_height),
                valueLabel = String.format("%.2f×", preferences.arabicLineHeightMultiplier),
                value = preferences.arabicLineHeightMultiplier,
                range = ReaderPreferences.MIN_LINE_HEIGHT..ReaderPreferences.MAX_LINE_HEIGHT,
                onValueChange = { onLineHeightChange((it * 20f).roundToInt() / 20f) }
            )

            // Word spacing slider
            LabeledSliderRow(
                label = lString(R.string.setting_word_spacing),
                valueLabel = "${preferences.wordSpacingDp.roundToInt()} dp",
                value = preferences.wordSpacingDp,
                range = ReaderPreferences.MIN_WORD_SPACING_DP..ReaderPreferences.MAX_WORD_SPACING_DP,
                onValueChange = { onWordSpacingChange(it.roundToInt().toFloat()) }
            )

            // Translation font size slider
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

            // Reader Layout & Ayah Numeral Style
            Text(
                text = lString(R.string.setting_reader_layout),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferences.readerLayoutMode == ReaderLayoutMode.AYAH_BY_AYAH,
                    onClick = { onReaderLayoutModeChange(ReaderLayoutMode.AYAH_BY_AYAH) },
                    label = { Text(lString(R.string.layout_ayah_by_ayah)) },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                FilterChip(
                    selected = preferences.readerLayoutMode == ReaderLayoutMode.MUSHAF_PAGE,
                    onClick = { onReaderLayoutModeChange(ReaderLayoutMode.MUSHAF_PAGE) },
                    label = { Text(lString(R.string.layout_mushaf_page)) },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferences.ayahNumberStyle == AyahNumberStyle.ARABIC_INDIC,
                    onClick = { onAyahNumberStyleChange(AyahNumberStyle.ARABIC_INDIC) },
                    label = { Text(lString(R.string.ayah_num_arabic_indic)) },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                FilterChip(
                    selected = preferences.ayahNumberStyle == AyahNumberStyle.WESTERN,
                    onClick = { onAyahNumberStyleChange(AyahNumberStyle.WESTERN) },
                    label = { Text(lString(R.string.ayah_num_western)) },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Toggles: Tajweed, Mutashabihat, Keep Screen On
            SheetToggleRow(
                label = lString(R.string.setting_tajweed_colors),
                checked = preferences.tajweedColorsEnabled,
                onCheckedChange = onTajweedColorsChange,
                testTag = "sheet_tajweed_switch"
            )
            if (preferences.tajweedColorsEnabled) {
                TajweedLegendRow(modifier = Modifier.padding(bottom = 8.dp))
            }
            SheetToggleRow(
                label = lString(R.string.setting_mutashabihat_alerts),
                checked = preferences.mutashabihatAlertsEnabled,
                onCheckedChange = onMutashabihatAlertsChange,
                testTag = "sheet_mutashabihat_switch"
            )
            SheetToggleRow(
                label = lString(R.string.setting_keep_screen_on),
                checked = preferences.keepScreenOn,
                onCheckedChange = onKeepScreenOnChange,
                testTag = "sheet_keep_screen_switch"
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // App Language Section (EN / ID)
            Text(
                text = lString(R.string.setting_language),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectableOptionPill(
                    label = lString(R.string.language_en),
                    icon = Icons.Outlined.Language,
                    selected = preferences.language == AppLanguage.ENGLISH,
                    onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                    testTag = "language_option_en"
                )
                SelectableOptionPill(
                    label = lString(R.string.language_id),
                    icon = Icons.Outlined.Language,
                    selected = preferences.language == AppLanguage.INDONESIAN,
                    onClick = { onLanguageChange(AppLanguage.INDONESIAN) },
                    testTag = "language_option_id"
                )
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
fun PaletteSwatchPill(
    palette: AppColorPalette,
    label: String,
    swatchColor: Color,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("palette_opt_${palette.key}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(2.dp, accentColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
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
private fun SelectableOptionPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(containerColor)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = containerColor,
            border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Filled.Check else icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor
                )
            }
        }
    }
}
