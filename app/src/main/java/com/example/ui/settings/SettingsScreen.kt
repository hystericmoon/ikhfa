package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.BatchAudioDownloadState
import com.example.data.ConcealmentStyle
import com.example.data.HideMode
import com.example.data.MistakeFeedbackStyle
import com.example.data.ReaderPreferences
import com.example.data.ReciterOption
import com.example.data.RecognitionEngineMode
import com.example.data.StudyProfile
import com.example.data.SurahInfo
import com.example.data.TranslationKeys
import com.example.data.TranslationMeta
import com.example.data.TranslationUpdateResult
import com.example.ui.BackupOperationState
import com.example.ui.components.AboutTranslationSheet
import com.example.ui.components.ColorPalettePickerSection
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors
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
    audioDownloadState: BatchAudioDownloadState,
    surahs: List<SurahInfo>,
    onApplyStudyProfile: (StudyProfile) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorPaletteChange: (AppColorPalette) -> Unit,
    onConcealmentStyleChange: (ConcealmentStyle) -> Unit,
    onAlignerStrictnessChange: (AlignerStrictness) -> Unit,
    onHesitationThresholdChange: (Int) -> Unit,
    onHapticFeedbackChange: (Boolean) -> Unit,
    onMistakeFeedbackStyleChange: (MistakeFeedbackStyle) -> Unit,
    onReciteAutoScrollChange: (Boolean) -> Unit,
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
    onAudioDownloadWifiOnlyChange: (Boolean) -> Unit,
    onDownloadWholeQuran: (ReciterOption) -> Unit,
    onDownloadJuz: (ReciterOption, Int) -> Unit,
    onDownloadSurah: (ReciterOption, Int, Int) -> Unit,
    onPauseAudioDownload: () -> Unit,
    onResumeAudioDownload: () -> Unit,
    onCancelAudioDownload: () -> Unit,
    onClearReciterCache: (ReciterOption) -> Unit,
    onClearSurahCache: (ReciterOption, Int) -> Unit,
    onQuerySurahStorage: suspend (ReciterOption, Int) -> Pair<Int, Long>,
    onDefaultHideModeChange: (HideMode) -> Unit,
    onDailyReminderChange: (Boolean, Int, Int) -> Unit,
    onExportBackup: (suspend (String) -> Unit) -> Unit,
    onImportBackup: (suspend () -> String) -> Unit,
    onOpenAboutApp: () -> Unit,
    onNavigateBack: (() -> Unit)? = null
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = lString(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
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
                // 0. 1-Tap Study Profiles (Commute Mode, Deep Hifz, Night Read)
                item(key = "settings_study_profiles") {
                    SettingsSectionCard(title = lString(R.string.setting_study_profiles)) {
                        Text(
                            text = lString(R.string.setting_study_profiles_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val profileItems = listOf(
                            Triple(
                                StudyProfile.COMMUTE_MODE,
                                Icons.Outlined.DirectionsCar,
                                R.string.profile_commute_title to R.string.profile_commute_desc
                            ),
                            Triple(
                                StudyProfile.DEEP_HIFZ,
                                Icons.Outlined.MenuBook,
                                R.string.profile_deep_hifz_title to R.string.profile_deep_hifz_desc
                            ),
                            Triple(
                                StudyProfile.NIGHT_READ,
                                Icons.Outlined.Bedtime,
                                R.string.profile_night_read_title to R.string.profile_night_read_desc
                            )
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            profileItems.forEach { (profile, icon, titleDesc) ->
                                val selected = preferences.activeStudyProfile == profile
                                Surface(
                                    onClick = { onApplyStudyProfile(profile) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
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
                                        .testTag("study_profile_${profile.key}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lString(titleDesc.first),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = lString(titleDesc.second),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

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

                // 2. Recitation, Hide Mode & Aligner Customization
                item(key = "settings_recitation") {
                    SettingsSectionCard(title = lString(R.string.setting_recitation_studio)) {
                        Text(
                            text = lString(R.string.setting_default_hide_mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(R.string.setting_default_hide_mode_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val arabicFont = resolveArabicFontFamily(preferences.arabicFontOption)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple(HideMode.SHOW_ALL, R.string.hide_mode_show_all, R.string.hide_mode_show_all_desc),
                                Triple(HideMode.HIDE_UPCOMING, R.string.hide_mode_upcoming, R.string.hide_mode_upcoming_desc),
                                Triple(HideMode.HIDE_WHOLE_AYAH, R.string.hide_mode_whole_ayah, R.string.hide_mode_whole_ayah_desc),
                                Triple(HideMode.FIRST_LETTER_ONLY, R.string.hide_mode_first_letter, R.string.hide_mode_first_letter_desc),
                                Triple(HideMode.SMART_FADE, R.string.hide_mode_smart_fade, R.string.hide_mode_smart_fade_desc),
                                Triple(HideMode.TRANSITION_DRILL, R.string.hide_mode_transitions, R.string.hide_mode_transitions_desc)
                            ).forEach { (mode, titleRes, descRes) ->
                                HideModeVisualOptionCard(
                                    mode = mode,
                                    concealmentStyle = preferences.concealmentStyle,
                                    arabicFontFamily = arabicFont,
                                    title = lString(titleRes),
                                    description = lString(descRes),
                                    selected = preferences.defaultHideMode == mode,
                                    onClick = { onDefaultHideModeChange(mode) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = lString(R.string.setting_concealment_style),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(R.string.setting_concealment_style_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple(ConcealmentStyle.PILL, R.string.conceal_pill, R.string.conceal_pill_desc),
                                Triple(ConcealmentStyle.UNDERLINE, R.string.conceal_underline, R.string.conceal_underline_desc),
                                Triple(ConcealmentStyle.GHOST, R.string.conceal_ghost, R.string.conceal_ghost_desc)
                            ).forEach { (style, titleRes, descRes) ->
                                ConcealmentStyleVisualCard(
                                    style = style,
                                    arabicFontFamily = arabicFont,
                                    title = lString(titleRes),
                                    description = lString(descRes),
                                    selected = preferences.concealmentStyle == style,
                                    onClick = { onConcealmentStyleChange(style) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = lString(R.string.setting_aligner_strictness),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(R.string.setting_aligner_strictness_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple(AlignerStrictness.LENIENT, R.string.strictness_lenient, R.string.strictness_lenient_desc),
                                Triple(AlignerStrictness.BALANCED, R.string.strictness_balanced, R.string.strictness_balanced_desc),
                                Triple(AlignerStrictness.STRICT, R.string.strictness_strict, R.string.strictness_strict_desc)
                            ).forEach { (strictness, titleRes, descRes) ->
                                TranslationRadioRow(
                                    title = lString(titleRes),
                                    subtitle = lString(descRes),
                                    selected = preferences.alignerStrictness == strictness,
                                    onSelect = { onAlignerStrictnessChange(strictness) },
                                    testTag = "strictness_opt_${strictness.key}"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSliderItem(
                            label = lString(R.string.setting_hesitation_threshold),
                            caption = lString(R.string.setting_hesitation_threshold_desc),
                            valueLabel = "${preferences.hesitationThresholdSeconds}s",
                            value = preferences.hesitationThresholdSeconds.toFloat(),
                            range = 2f..6f,
                            onValueChange = { onHesitationThresholdChange(it.roundToInt()) }
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = lString(R.string.setting_mistake_feedback),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(R.string.setting_mistake_feedback_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                MistakeFeedbackStyle.VIBRATION_ONLY to R.string.feedback_vibration_only,
                                MistakeFeedbackStyle.SOFT_TONE to R.string.feedback_soft_tone,
                                MistakeFeedbackStyle.SILENT_HIGHLIGHT to R.string.feedback_silent_highlight
                            ).forEach { (style, labelRes) ->
                                val selected = preferences.mistakeFeedbackStyle == style
                                FilterChip(
                                    selected = selected,
                                    onClick = { onMistakeFeedbackStyleChange(style) },
                                    label = { Text(lString(labelRes)) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = chipColors,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("mistake_feedback_${style.key}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsSwitchRow(
                            title = lString(R.string.setting_recite_auto_scroll),
                            subtitle = lString(R.string.setting_recite_auto_scroll_desc),
                            checked = preferences.reciteAutoScrollEnabled,
                            onCheckedChange = onReciteAutoScrollChange,
                            testTag = "settings_recite_autoscroll_switch"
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

                // 4. Whole-Quran Offline Audio & Reciter Manager + Playback Speed & Pause Gap
                item(key = "settings_reciter_audio") {
                    SettingsSectionCard(title = lString(R.string.audio_mgr_title)) {
                        AudioStorageManagerSection(
                            selectedReciter = preferences.selectedReciter,
                            wifiOnly = preferences.audioDownloadWifiOnly,
                            downloadState = audioDownloadState,
                            surahs = surahs,
                            onSelectReciter = onReciterChange,
                            onWifiOnlyChange = onAudioDownloadWifiOnlyChange,
                            onDownloadWholeQuran = onDownloadWholeQuran,
                            onDownloadJuz = onDownloadJuz,
                            onDownloadSurah = onDownloadSurah,
                            onPauseDownload = onPauseAudioDownload,
                            onResumeDownload = onResumeAudioDownload,
                            onCancelDownload = onCancelAudioDownload,
                            onClearReciterCache = onClearReciterCache,
                            onClearSurahCache = onClearSurahCache,
                            onQuerySurahStorage = onQuerySurahStorage
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = lString(R.string.setting_playback_speed),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(R.string.setting_playback_speed_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SPEED_PRESETS.forEach { spd ->
                                val selected = kotlin.math.abs(preferences.playbackSpeed - spd) < 0.03f
                                CompactOptionTile(
                                    title = "${spd}×",
                                    selected = selected,
                                    onClick = { onPlaybackSpeedChange(spd) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = lString(R.string.setting_pause_to_repeat),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(R.string.setting_pause_to_repeat_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val pauseOptions = listOf(
                            0f to (lString(R.string.listen_pause_off) to lString(R.string.pause_gap_off_desc)),
                            0.5f to ("0.5×" to lString(R.string.pause_gap_short_desc)),
                            1.0f to ("1.0×" to lString(R.string.pause_gap_full_desc)),
                            1.5f to ("1.5×" to lString(R.string.pause_gap_long_desc))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pauseOptions.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { (factor, titleAndDesc) ->
                                        val selected = kotlin.math.abs(preferences.pauseToRepeatFactor - factor) < 0.05f
                                        CompactOptionTile(
                                            title = titleAndDesc.first,
                                            subtitle = titleAndDesc.second,
                                            selected = selected,
                                            onClick = { onPauseToRepeatFactorChange(factor) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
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
                                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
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
    onValueChange: (Float) -> Unit,
    caption: String? = null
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
        if (!caption.isNullOrBlank()) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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

private enum class MiniTokenVisual {
    VISIBLE,
    CORRECT,
    HIDDEN,
    FIRST_LETTER,
    DIMMED
}

@Composable
private fun HideModeVisualOptionCard(
    mode: HideMode,
    concealmentStyle: ConcealmentStyle,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val sampleWords = listOf(
        "بِسْمِ" to "ب…",
        "ٱللَّهِ" to "ا…",
        "ٱلرَّحْمَٰنِ" to "ا…",
        "ٱلرَّحِيمِ" to "ا…"
    )
    val states = when (mode) {
        HideMode.SHOW_ALL -> listOf(
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.VISIBLE
        )
        HideMode.HIDE_UPCOMING -> listOf(
            MiniTokenVisual.CORRECT,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN
        )
        HideMode.HIDE_WHOLE_AYAH -> listOf(
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN
        )
        HideMode.FIRST_LETTER_ONLY -> listOf(
            MiniTokenVisual.FIRST_LETTER,
            MiniTokenVisual.FIRST_LETTER,
            MiniTokenVisual.FIRST_LETTER,
            MiniTokenVisual.FIRST_LETTER
        )
        HideMode.SMART_FADE -> listOf(
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.HIDDEN
        )
        HideMode.TRANSITION_DRILL -> listOf(
            MiniTokenVisual.DIMMED,
            MiniTokenVisual.DIMMED,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN
        )
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hide_mode_opt_${mode.key}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SelectionIndicatorDot(selected = selected)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live mini RTL preview of how the ayah looks during recitation
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        sampleWords.forEachIndexed { idx, (word, firstLetter) ->
                            MiniArabicPreviewToken(
                                word = word,
                                firstLetter = firstLetter,
                                state = states[idx],
                                concealmentStyle = concealmentStyle,
                                arabicFontFamily = arabicFontFamily
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniArabicPreviewToken(
    word: String,
    firstLetter: String,
    state: MiniTokenVisual,
    concealmentStyle: ConcealmentStyle,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily
) {
    val statusColors = recitationStatusColors
    when (state) {
        MiniTokenVisual.HIDDEN -> {
            val label = when (concealmentStyle) {
                ConcealmentStyle.PILL -> "━━"
                ConcealmentStyle.UNDERLINE -> "____"
                ConcealmentStyle.GHOST -> word
            }
            val bg = when (concealmentStyle) {
                ConcealmentStyle.PILL -> statusColors.hiddenPillContainer
                ConcealmentStyle.UNDERLINE -> MaterialTheme.colorScheme.background
                ConcealmentStyle.GHOST -> statusColors.hiddenPillContainer.copy(alpha = 0.4f)
            }
            val borderColor = if (concealmentStyle == ConcealmentStyle.UNDERLINE) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                statusColors.hiddenPillBorder
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(bg)
                    .border(0.75.dp, borderColor, RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = label,
                    fontFamily = arabicFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (concealmentStyle == ConcealmentStyle.GHOST) Modifier.alpha(0.18f) else Modifier
                )
            }
        }
        MiniTokenVisual.FIRST_LETTER -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusColors.hiddenPillContainer)
                    .border(0.75.dp, statusColors.hiddenPillBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = firstLetter,
                    fontFamily = arabicFontFamily,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        MiniTokenVisual.CORRECT -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusColors.correctContainer)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = word,
                    fontFamily = arabicFontFamily,
                    fontSize = 14.sp,
                    color = statusColors.correctText
                )
            }
        }
        MiniTokenVisual.VISIBLE,
        MiniTokenVisual.DIMMED -> {
            Text(
                text = word,
                fontFamily = arabicFontFamily,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .alpha(if (state == MiniTokenVisual.DIMMED) 0.42f else 1f)
            )
        }
    }
}

@Composable
private fun ConcealmentStyleVisualCard(
    style: ConcealmentStyle,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.testTag("conceal_opt_${style.key}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniArabicPreviewToken(
                word = "ٱللَّهِ",
                firstLetter = "ا…",
                state = MiniTokenVisual.HIDDEN,
                concealmentStyle = style,
                arabicFontFamily = arabicFontFamily
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactOptionTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SelectionIndicatorDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            )
            .border(
                width = 1.5.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(12.dp)
            )
        }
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
