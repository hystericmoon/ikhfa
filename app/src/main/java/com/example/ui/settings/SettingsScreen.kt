package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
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
import com.example.data.SurahInfo
import com.example.data.TranslationMeta
import com.example.data.TranslationUpdateResult
import com.example.ui.BackupOperationState
import com.example.ui.components.AboutTranslationSheet
import com.example.ui.components.SettingsHubTab
import com.example.ui.localization.lString
import com.example.ui.room.Room
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomTab
import com.example.update.AppUpdateUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorPaletteChange: (AppColorPalette) -> Unit,
    onGlassEnabledChange: (Boolean) -> Unit,
    onConcealmentStyleChange: (ConcealmentStyle) -> Unit,
    onAlignerStrictnessChange: (AlignerStrictness) -> Unit,
    onHesitationThresholdChange: (Int) -> Unit,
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
    onRefreshAudioStorage: () -> Unit,
    onDefaultHideModeChange: (HideMode) -> Unit,
    onDailyReminderChange: (Boolean, Int, Int) -> Unit,
    onExportBackup: (suspend (String) -> Unit) -> Unit,
    onImportBackup: (suspend () -> String) -> Unit,
    onOpenAboutApp: () -> Unit,
    activeTab: SettingsHubTab = SettingsHubTab.STYLE_PROFILES,
    onOpenDisplaySettings: (() -> Unit)? = null,
    onNavigateBack: (() -> Unit)? = null,
    onSelectTab: (SettingsHubTab) -> Unit = {},
    hasWordTimings: (String) -> Boolean = { false }
) {
    val context = LocalContext.current
    var aboutTranslationMeta by remember { mutableStateOf<TranslationMeta?>(null) }
    var reminderPermissionDenied by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(activeTab) {
        if (activeTab == SettingsHubTab.OFFLINE_AUDIO) {
            onRefreshAudioStorage()
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderPermissionDenied = false
            onDailyReminderChange(true, preferences.dailyReminderHour, preferences.dailyReminderMinute)
        } else {
            reminderPermissionDenied = true
        }
    }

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

    val title = lString(R.string.settings_title)
    val tabs = listOf(
        RoomTab(lString(R.string.settings_tab_look), "settings_tab_look"),
        RoomTab(lString(R.string.settings_tab_reciting), "settings_tab_reciting"),
        RoomTab(lString(R.string.settings_tab_audio), "settings_tab_audio"),
        RoomTab(lString(R.string.settings_tab_app), "settings_tab_app")
    )
    val category = lString(
        when (activeTab) {
            SettingsHubTab.STYLE_PROFILES -> R.string.settings_cat_appearance
            SettingsHubTab.RECITATION -> R.string.settings_cat_recitation
            SettingsHubTab.OFFLINE_AUDIO -> R.string.settings_cat_audio
            SettingsHubTab.SYSTEM -> R.string.settings_cat_system
        }
    )

    RoomScaffold(
        room = Room.NEUTRAL,
        title = title,
        onBack = onNavigateBack,
        status = category,
        tabs = tabs,
        selectedTab = activeTab.ordinal,
        onTabSelected = { onSelectTab(SettingsHubTab.entries[it]) }
    ) { page ->
        val visible = page == activeTab.ordinal
        when (SettingsHubTab.entries[page]) {
            SettingsHubTab.STYLE_PROFILES -> LookTab(
                visible = visible,
                preferences = preferences,
                onThemeModeChange = onThemeModeChange,
                onColorPaletteChange = onColorPaletteChange,
                onGlassEnabledChange = onGlassEnabledChange,
                onLanguageChange = onLanguageChange,
                onOpenDisplaySettings = onOpenDisplaySettings
            )
            SettingsHubTab.RECITATION -> RecitingTab(
                visible = visible,
                preferences = preferences,
                onDefaultHideModeChange = onDefaultHideModeChange,
                onConcealmentStyleChange = onConcealmentStyleChange,
                onAlignerStrictnessChange = onAlignerStrictnessChange,
                onHesitationThresholdChange = onHesitationThresholdChange,
                onMistakeFeedbackStyleChange = onMistakeFeedbackStyleChange,
                onReciteAutoScrollChange = onReciteAutoScrollChange,
                onHandsFreeWhisperChange = onHandsFreeWhisperChange,
                onRecognitionEngineModeChange = onRecognitionEngineModeChange
            )
            SettingsHubTab.OFFLINE_AUDIO -> AudioTab(
                visible = visible,
                preferences = preferences,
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
                onQuerySurahStorage = onQuerySurahStorage,
                onPlaybackSpeedChange = onPlaybackSpeedChange,
                onPauseToRepeatFactorChange = onPauseToRepeatFactorChange,
                hasWordTimings = hasWordTimings
            )
            SettingsHubTab.SYSTEM -> AppTab(
                visible = visible,
                preferences = preferences,
                availableTranslations = availableTranslations,
                isCheckingUpdates = isCheckingUpdates,
                lastUpdateResult = lastUpdateResult,
                appUpdateState = appUpdateState,
                backupState = backupState,
                reminderPermissionDenied = reminderPermissionDenied,
                onReminderToggle = { enable ->
                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        reminderPermissionDenied = false
                        onDailyReminderChange(enable, preferences.dailyReminderHour, preferences.dailyReminderMinute)
                    }
                },
                onReminderTime = { hour, minute -> onDailyReminderChange(true, hour, minute) },
                onTranslationChange = onTranslationChange,
                onAboutTranslation = { aboutTranslationMeta = it },
                onCheckTranslationUpdates = onCheckTranslationUpdates,
                onAutoUpdateEnabledChange = onAutoUpdateEnabledChange,
                onAutoUpdateWifiOnlyChange = onAutoUpdateWifiOnlyChange,
                onCheckAppUpdates = onCheckAppUpdates,
                onStartAppUpdate = onStartAppUpdate,
                onCompleteAppUpdate = onCompleteAppUpdate,
                onOpenPlayStore = onOpenPlayStore,
                onExport = { exportBackupLauncher.launch("ikhfa_backup.json") },
                onImport = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                onOpenAboutApp = onOpenAboutApp
            )
        }
    }

    aboutTranslationMeta?.let { meta ->
        AboutTranslationSheet(meta = meta, onDismiss = { aboutTranslationMeta = null })
    }
}
