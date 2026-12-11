package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.AlignerStrictness
import com.example.data.AppColorPalette
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.ConcealmentStyle
import com.example.data.HideMode
import com.example.data.ReaderLayoutMode
import com.example.data.ReaderPreferences
import com.example.data.ReciterOption
import com.example.data.RecognitionEngineMode
import com.example.data.TranslationKeys
import com.example.data.TranslationMeta
import com.example.data.TranslationUpdateResult
import com.example.ui.BackupOperationState
import com.example.ui.components.AboutTranslationSheet
import com.example.ui.components.ColorPalettePickerSection
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.TajweedLegendRow
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.theme.LocalTajweedColors
import com.example.update.AppUpdateUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

private val REMINDER_PRESETS = listOf(
    5 to 30,
    7 to 0,
    13 to 0,
    19 to 30,
    21 to 0
)

private val SPEED_PRESETS = listOf(0.75f, 0.9f, 1.0f, 1.25f, 1.5f)
private val PAUSE_PRESETS = listOf(0f, 0.5f, 1.0f, 1.5f)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: ReaderPreferences,
    availableTranslations: List<TranslationMeta>,
    isCheckingUpdates: Boolean,
    lastUpdateResult: TranslationUpdateResult?,
    appUpdateState: AppUpdateUiState,
    backupState: BackupOperationState,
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
    onConcealmentStyleChange: (ConcealmentStyle) -> Unit,
    onAlignerStrictnessChange: (AlignerStrictness) -> Unit,
    onHesitationThresholdChange: (Int) -> Unit,
    onHapticFeedbackChange: (Boolean) -> Unit,
    onHandsFreeWhisperChange: (Boolean) -> Unit,
    onRecognitionEngineModeChange: (RecognitionEngineMode) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPauseToRepeatFactorChange: (Float) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onTranslationChange: (String) -> Unit,
    onCheckTranslationUpdates: () -> Unit,
    onAutoUpdateEnabledChange: (Boolean) -> Unit,
    onAutoUpdateWifiOnlyChange: (Boolean) -> Unit,
    onCheckAppUpdates: () -> Unit,
    onStartAppUpdate: () -> Unit,
    onCompleteAppUpdate: () -> Unit,
    onOpenPlayStore: () -> Unit,
    onReciterChange: (ReciterOption) -> Unit,
    onDefaultHideModeChange: (HideMode) -> Unit,
    onDailyReminderChange: (Boolean, Int, Int) -> Unit,
    onExportBackup: (suspend (String) -> Unit) -> Unit,
    onImportBackup: (suspend () -> String) -> Unit,
    onOpenAboutApp: () -> Unit
) {
    val context = LocalContext.current
    var aboutTranslationMeta by remember { mutableStateOf<TranslationMeta?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onDailyReminderChange(true, preferences.dailyReminderHour, preferences.dailyReminderMinute)
        }
    }

    // Zero-permission SAF JSON backup export
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup { json ->
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }
        }
    }

    // Zero-permission SAF JSON backup import (capped at 5 MB to guard against oversized files)
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackup {
                withContext(Dispatchers.IO) {
                    val maxBytes = 5 * 1024 * 1024
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = stream.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > maxBytes) {
                                error("Backup file exceeds 5 MB limit")
                            }
                            out.write(buf, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    } ?: error("Cannot read selected file")
                }
            }
        }
    }

    val activeMeta = availableTranslations.firstOrNull { it.key == preferences.selectedTranslationKey }
    val tajweedColors = LocalTajweedColors.current
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = lString(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val chipColors = ikhfaFilterChipColors()
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("settings_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Visual Theme, 5 Palettes & Language
                item(key = "settings_theme_palette") {
                    SettingsSectionCard(title = lString(R.string.setting_theme_and_palette)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                AppThemeMode.SYSTEM to R.string.theme_system,
                                AppThemeMode.LIGHT to R.string.theme_light,
                                AppThemeMode.DARK to R.string.theme_dark
                            ).forEach { (mode, res) ->
                                val selected = preferences.themeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(lString(res)) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = chipColors,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = lString(R.string.setting_color_palette),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        ColorPalettePickerSection(
                            selectedPalette = preferences.colorPalette,
                            themeMode = preferences.themeMode,
                            onSelectPalette = onColorPaletteChange
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = lString(R.string.setting_language),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AppLanguage.ENGLISH to R.string.language_en,
                                AppLanguage.INDONESIAN to R.string.language_id
                            ).forEach { (lang, res) ->
                                val selected = preferences.language == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = { onLanguageChange(lang) },
                                    label = { Text(lString(res)) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = chipColors,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }

                // 2. Deep Typography & Mushaf Reading Customization
                item(key = "settings_typography") {
                    SettingsSectionCard(title = lString(R.string.setting_typography_section)) {
                        val sampleText = lString(R.string.setting_font_sample)
                        val previewAnnotated = remember(sampleText, preferences.tajweedColorsEnabled, tajweedColors) {
                            buildTajweedAnnotatedString(
                                text = sampleText,
                                enabled = preferences.tajweedColorsEnabled,
                                colors = tajweedColors
                            )
                        }

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.background,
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

                        Spacer(modifier = Modifier.height(12.dp))

                        // Font family
                        Text(
                            text = lString(R.string.setting_arabic_font_family),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ArabicFontOption.AMIRI_QURAN to R.string.font_amiri_quran,
                                ArabicFontOption.AMIRI_CLASSIC to R.string.font_amiri_classic
                            ).forEach { (opt, res) ->
                                FilterChip(
                                    selected = preferences.arabicFontOption == opt,
                                    onClick = { onArabicFontOptionChange(opt) },
                                    label = { Text(lString(res)) },
                                    colors = chipColors,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Arabic Font Size
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lString(R.string.setting_arabic_font_size), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                lString(R.string.setting_font_size_value, preferences.arabicFontSizeSp.roundToInt()),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { onFontSizeChange(preferences.arabicFontSizeSp - 2f) },
                                enabled = preferences.arabicFontSizeSp > ReaderPreferences.MIN_ARABIC_FONT_SP,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = lString(R.string.cd_decrease_font))
                            }
                            Slider(
                                value = preferences.arabicFontSizeSp,
                                onValueChange = { onFontSizeChange((it / 2f).roundToInt() * 2f) },
                                valueRange = ReaderPreferences.MIN_ARABIC_FONT_SP..ReaderPreferences.MAX_ARABIC_FONT_SP,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalIconButton(
                                onClick = { onFontSizeChange(preferences.arabicFontSizeSp + 2f) },
                                enabled = preferences.arabicFontSizeSp < ReaderPreferences.MAX_ARABIC_FONT_SP,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = lString(R.string.cd_increase_font))
                            }
                        }

                        SettingsSliderItem(
                            label = lString(R.string.setting_line_height),
                            valueLabel = String.format("%.2f×", preferences.arabicLineHeightMultiplier),
                            value = preferences.arabicLineHeightMultiplier,
                            range = ReaderPreferences.MIN_LINE_HEIGHT..ReaderPreferences.MAX_LINE_HEIGHT,
                            onValueChange = { onLineHeightChange((it * 20f).roundToInt() / 20f) }
                        )

                        SettingsSliderItem(
                            label = lString(R.string.setting_word_spacing),
                            valueLabel = "${preferences.wordSpacingDp.roundToInt()} dp",
                            value = preferences.wordSpacingDp,
                            range = ReaderPreferences.MIN_WORD_SPACING_DP..ReaderPreferences.MAX_WORD_SPACING_DP,
                            onValueChange = { onWordSpacingChange(it.roundToInt().toFloat()) }
                        )

                        SettingsSliderItem(
                            label = lString(R.string.setting_translation_font_size),
                            valueLabel = "${preferences.translationFontSizeSp.roundToInt()} sp",
                            value = preferences.translationFontSizeSp,
                            range = ReaderPreferences.MIN_TRANSLATION_FONT_SP..ReaderPreferences.MAX_TRANSLATION_FONT_SP,
                            onValueChange = { onTranslationFontSizeChange(it.roundToInt().toFloat()) }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Reader Layout & Ayah Numeral Style
                        Text(
                            text = lString(R.string.setting_reader_layout),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

                        Spacer(modifier = Modifier.height(10.dp))

                        SettingsSwitchRow(
                            title = lString(R.string.setting_tajweed_colors),
                            subtitle = lString(R.string.setting_tajweed_colors_desc),
                            checked = preferences.tajweedColorsEnabled,
                            onCheckedChange = onTajweedColorsChange,
                            testTag = "settings_tajweed_switch"
                        )
                        if (preferences.tajweedColorsEnabled) {
                            TajweedLegendRow(modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
                        }

                        SettingsSwitchRow(
                            title = lString(R.string.setting_mutashabihat_alerts),
                            subtitle = lString(R.string.setting_mutashabihat_alerts_desc),
                            checked = preferences.mutashabihatAlertsEnabled,
                            onCheckedChange = onMutashabihatAlertsChange,
                            testTag = "settings_mutashabihat_switch"
                        )

                        SettingsSwitchRow(
                            title = lString(R.string.setting_keep_screen_on),
                            subtitle = lString(R.string.setting_keep_screen_on_desc),
                            checked = preferences.keepScreenOn,
                            onCheckedChange = onKeepScreenOnChange,
                            testTag = "settings_keep_screen_switch"
                        )
                    }
                }

                // 3. Recitation, Hide Mode & Aligner Customization
                item(key = "settings_recitation") {
                    SettingsSectionCard(title = lString(R.string.setting_recitation_studio)) {
                        Text(
                            text = lString(R.string.setting_default_hide_mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                HideMode.SHOW_ALL to R.string.hide_mode_show_all,
                                HideMode.HIDE_UPCOMING to R.string.hide_mode_upcoming,
                                HideMode.HIDE_WHOLE_AYAH to R.string.hide_mode_whole_ayah,
                                HideMode.FIRST_LETTER_ONLY to R.string.hide_mode_first_letter,
                                HideMode.SMART_FADE to R.string.hide_mode_smart_fade,
                                HideMode.TRANSITION_DRILL to R.string.hide_mode_transitions
                            ).forEach { (mode, res) ->
                                val selected = preferences.defaultHideMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onDefaultHideModeChange(mode) },
                                    label = { Text(lString(res)) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = chipColors,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = lString(R.string.setting_concealment_style),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ConcealmentStyle.PILL to R.string.conceal_pill,
                                ConcealmentStyle.UNDERLINE to R.string.conceal_underline,
                                ConcealmentStyle.GHOST to R.string.conceal_ghost
                            ).forEach { (style, res) ->
                                FilterChip(
                                    selected = preferences.concealmentStyle == style,
                                    onClick = { onConcealmentStyleChange(style) },
                                    label = { Text(lString(res)) },
                                    colors = chipColors,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = lString(R.string.setting_aligner_strictness),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AlignerStrictness.LENIENT to R.string.strictness_lenient,
                                AlignerStrictness.BALANCED to R.string.strictness_balanced,
                                AlignerStrictness.STRICT to R.string.strictness_strict
                            ).forEach { (strictness, res) ->
                                FilterChip(
                                    selected = preferences.alignerStrictness == strictness,
                                    onClick = { onAlignerStrictnessChange(strictness) },
                                    label = { Text(lString(res)) },
                                    colors = chipColors,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSliderItem(
                            label = lString(R.string.setting_hesitation_threshold),
                            valueLabel = "${preferences.hesitationThresholdSeconds}s",
                            value = preferences.hesitationThresholdSeconds.toFloat(),
                            range = 2f..6f,
                            onValueChange = { onHesitationThresholdChange(it.roundToInt()) }
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsSwitchRow(
                            title = lString(R.string.setting_haptic_feedback),
                            subtitle = lString(R.string.setting_haptic_feedback_desc),
                            checked = preferences.hapticFeedbackEnabled,
                            onCheckedChange = onHapticFeedbackChange,
                            testTag = "settings_haptic_switch"
                        )

                        SettingsSwitchRow(
                            title = lString(R.string.setting_hands_free_whisper),
                            subtitle = lString(R.string.setting_hands_free_whisper_desc),
                            checked = preferences.handsFreeWhisperEnabled,
                            onCheckedChange = onHandsFreeWhisperChange,
                            testTag = "settings_whisper_switch"
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = lString(R.string.setting_recognition_engine),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TranslationRadioRow(
                            title = lString(R.string.engine_gemini_title),
                            subtitle = lString(R.string.engine_gemini_desc),
                            selected = preferences.recognitionEngineMode == RecognitionEngineMode.GEMINI_CLOUD,
                            onSelect = { onRecognitionEngineModeChange(RecognitionEngineMode.GEMINI_CLOUD) },
                            testTag = "engine_opt_gemini"
                        )
                        TranslationRadioRow(
                            title = lString(R.string.engine_offline_title),
                            subtitle = lString(R.string.engine_offline_desc),
                            selected = preferences.recognitionEngineMode == RecognitionEngineMode.ON_DEVICE_OFFLINE,
                            onSelect = { onRecognitionEngineModeChange(RecognitionEngineMode.ON_DEVICE_OFFLINE) },
                            testTag = "engine_opt_offline"
                        )
                    }
                }

                // 4. Listen & Shadow-Recite Audio (6 Verified Reciters + Speed + Pause Gap)
                item(key = "settings_reciter_audio") {
                    SettingsSectionCard(title = lString(R.string.setting_reciter)) {
                        ReciterOption.entries.forEach { reciter ->
                            TranslationRadioRow(
                                title = reciter.displayName,
                                subtitle = reciter.styleLabel,
                                selected = preferences.selectedReciter == reciter,
                                onSelect = { onReciterChange(reciter) },
                                testTag = "reciter_opt_${reciter.id}"
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = lString(R.string.setting_playback_speed),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SPEED_PRESETS.forEach { spd ->
                                val selected = kotlin.math.abs(preferences.playbackSpeed - spd) < 0.03f
                                FilterChip(
                                    selected = selected,
                                    onClick = { onPlaybackSpeedChange(spd) },
                                    label = { Text("${spd}×") },
                                    colors = chipColors,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = lString(R.string.setting_pause_to_repeat),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PAUSE_PRESETS.forEach { factor ->
                                val selected = kotlin.math.abs(preferences.pauseToRepeatFactor - factor) < 0.05f
                                val label = if (factor <= 0f) {
                                    lString(R.string.listen_pause_off)
                                } else {
                                    "${factor}×"
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { onPauseToRepeatFactorChange(factor) },
                                    label = { Text(label) },
                                    colors = chipColors,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }

                // 5. QuranEnc Translations & Updater
                item(key = "settings_translations") {
                    SettingsSectionCard(title = lString(R.string.translation_section_title)) {
                        TranslationRadioRow(
                            title = lString(R.string.translation_off),
                            subtitle = null,
                            selected = preferences.selectedTranslationKey.isBlank(),
                            onSelect = { onTranslationChange(TranslationKeys.OFF) },
                            testTag = "translation_opt_off"
                        )

                        availableTranslations.forEach { meta ->
                            TranslationRadioRow(
                                title = meta.title,
                                subtitle = "${meta.publisher} · ${meta.source} · v${meta.version}",
                                selected = preferences.selectedTranslationKey == meta.key,
                                onSelect = { onTranslationChange(meta.key) },
                                testTag = "translation_opt_${meta.key}"
                            )
                        }

                        if (activeMeta != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(10.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { aboutTranslationMeta = activeMeta },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_about_translation_btn")
                                ) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lString(R.string.translation_about_btn))
                                }

                                OutlinedButton(
                                    onClick = onCheckTranslationUpdates,
                                    enabled = !isCheckingUpdates,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_check_updates_btn")
                                ) {
                                    if (isCheckingUpdates) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(lString(R.string.translation_checking_updates))
                                    } else {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(lString(R.string.translation_check_updates))
                                    }
                                }
                            }

                            if (lastUpdateResult != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                val msg = when (lastUpdateResult) {
                                    is TranslationUpdateResult.UpToDate ->
                                        lString(R.string.translation_up_to_date, lastUpdateResult.version)
                                    is TranslationUpdateResult.Updated ->
                                        lString(R.string.translation_updated, lastUpdateResult.oldVersion, lastUpdateResult.newVersion)
                                    is TranslationUpdateResult.Failed ->
                                        lString(R.string.translation_update_failed, lastUpdateResult.reason)
                                }
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (lastUpdateResult is TranslationUpdateResult.Failed) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = lString(R.string.translation_weekly_wifi_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 6. Optional Daily Review Reminder
                item(key = "settings_reminder") {
                    SettingsSectionCard(title = lString(R.string.setting_daily_reminder)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lString(
                                    R.string.setting_daily_reminder_desc,
                                    preferences.dailyReminderHour,
                                    preferences.dailyReminderMinute
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = preferences.dailyReminderEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!granted) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            return@Switch
                                        }
                                    }
                                    onDailyReminderChange(
                                        enable,
                                        preferences.dailyReminderHour,
                                        preferences.dailyReminderMinute
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("daily_reminder_switch")
                            )
                        }

                        if (preferences.dailyReminderEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                REMINDER_PRESETS.forEach { (h, m) ->
                                    val selected = preferences.dailyReminderHour == h && preferences.dailyReminderMinute == m
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onDailyReminderChange(true, h, m) },
                                        label = { Text(String.format("%02d:%02d", h, m)) },
                                        leadingIcon = if (selected) {
                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        colors = chipColors,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. Built-In Auto-Update (Google Play In-App Updates + Content Refresh)
                item(key = "settings_auto_update") {
                    SettingsSectionCard(title = lString(R.string.setting_auto_update_title)) {
                        Text(
                            text = lString(
                                R.string.setting_app_version_info,
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = lString(R.string.setting_auto_update_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        SettingsSwitchRow(
                            title = lString(R.string.setting_auto_update_toggle),
                            subtitle = lString(R.string.setting_auto_update_toggle_desc),
                            checked = preferences.autoUpdateEnabled,
                            onCheckedChange = onAutoUpdateEnabledChange,
                            testTag = "settings_auto_update_switch"
                        )

                        if (preferences.autoUpdateEnabled) {
                            SettingsSwitchRow(
                                title = lString(R.string.setting_auto_update_wifi_only),
                                subtitle = lString(R.string.setting_auto_update_wifi_only_desc),
                                checked = preferences.autoUpdateWifiOnly,
                                onCheckedChange = onAutoUpdateWifiOnlyChange,
                                testTag = "settings_auto_update_wifi_switch"
                            )
                        }

                        if (preferences.lastAppUpdateCheckMillis > 0L) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val formattedTime = remember(preferences.lastAppUpdateCheckMillis) {
                                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                    .format(Date(preferences.lastAppUpdateCheckMillis))
                            }
                            Text(
                                text = lString(R.string.setting_update_last_checked, formattedTime),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Live update status indicator
                        when (appUpdateState) {
                            AppUpdateUiState.Idle -> Unit
                            AppUpdateUiState.Checking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = lString(R.string.update_status_checking),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            is AppUpdateUiState.UpToDate -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = lString(R.string.update_status_up_to_date, appUpdateState.versionName),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            is AppUpdateUiState.UpdateAvailable -> {
                                val baseMsg = lString(R.string.update_status_available, appUpdateState.availableVersionCode)
                                val displayMsg = appUpdateState.availableVersionName?.let { ver ->
                                    "v$ver — $baseMsg"
                                } ?: baseMsg
                                Text(
                                    text = displayMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            is AppUpdateUiState.Downloading -> {
                                val pct = (appUpdateState.progressFraction * 100f).roundToInt()
                                Text(
                                    text = lString(R.string.update_banner_downloading_title, pct),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ExpressiveWavyLinearProgress(
                                    progress = appUpdateState.progressFraction,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            AppUpdateUiState.DownloadedReadyToInstall -> {
                                Text(
                                    text = lString(R.string.update_banner_ready_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            AppUpdateUiState.Installing -> {
                                Text(
                                    text = lString(R.string.update_banner_installing_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            is AppUpdateUiState.StoreUnavailable -> {
                                Text(
                                    text = lString(R.string.update_status_store_unavailable),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            is AppUpdateUiState.Error -> {
                                Text(
                                    text = lString(R.string.update_status_error, appUpdateState.message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onCheckAppUpdates,
                                enabled = appUpdateState !is AppUpdateUiState.Checking &&
                                    appUpdateState !is AppUpdateUiState.Downloading &&
                                    appUpdateState !is AppUpdateUiState.Installing,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_check_app_update_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(lString(R.string.update_action_check_now))
                            }

                            when (appUpdateState) {
                                is AppUpdateUiState.UpdateAvailable -> {
                                    FilledTonalButton(
                                        onClick = onStartAppUpdate,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("settings_download_update_btn")
                                    ) {
                                        Text(lString(R.string.update_action_download))
                                    }
                                }
                                AppUpdateUiState.DownloadedReadyToInstall -> {
                                    FilledTonalButton(
                                        onClick = onCompleteAppUpdate,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("settings_install_update_btn")
                                    ) {
                                        Text(lString(R.string.update_action_restart_install))
                                    }
                                }
                                is AppUpdateUiState.StoreUnavailable -> {
                                    OutlinedButton(
                                        onClick = onOpenPlayStore,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("settings_open_play_store_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(lString(R.string.update_action_open_store))
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }

                // 8. Local JSON Backup & Restore (SAF, zero permissions, zero accounts)
                item(key = "settings_backup") {
                    SettingsSectionCard(title = lString(R.string.setting_backup_title)) {
                        Text(
                            text = lString(R.string.setting_backup_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportBackupLauncher.launch("ikhfa_backup.json") },
                                enabled = backupState !is BackupOperationState.Busy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_export_backup_btn")
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(lString(R.string.backup_export_btn))
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                                enabled = backupState !is BackupOperationState.Busy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_import_backup_btn")
                            ) {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(lString(R.string.backup_import_btn))
                            }
                        }

                        when (backupState) {
                            BackupOperationState.Idle -> Unit
                            BackupOperationState.Busy -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            }
                            is BackupOperationState.ExportSuccess -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = lString(R.string.backup_export_success),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is BackupOperationState.ImportSuccess -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = lString(
                                        R.string.backup_import_success,
                                        backupState.result.memorizationCount,
                                        backupState.result.sessionCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is BackupOperationState.Failed -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = lString(R.string.backup_failed, backupState.message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // 8. About Ikhfa & Attributions
                item(key = "settings_about") {
                    OutlinedButton(
                        onClick = onOpenAboutApp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_about_app_btn")
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(lString(R.string.setting_about_app))
                    }
                }
            }
        }
    }

    aboutTranslationMeta?.let { meta ->
        AboutTranslationSheet(
            meta = meta,
            onDismiss = { aboutTranslationMeta = null }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSliderItem(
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
                style = MaterialTheme.typography.labelLarge,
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
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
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
private fun TranslationRadioRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onSelect: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onSelect)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
