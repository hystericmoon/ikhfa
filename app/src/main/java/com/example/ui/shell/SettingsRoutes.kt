package com.example.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.ui.components.AboutDialog
import com.example.ui.components.DisplaySettingsSheet
import com.example.ui.components.SettingsHubTab
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.settings.SettingsScreen

/** Settings, from Home and from the Reader (track E). */
internal fun NavGraphBuilder.settingsRoutes(shell: AppShell) {
    with(shell) {
        // One screen on two routes.
        val renderSettings: @Composable (SettingsHubTab, (() -> Unit)?) -> Unit = { tab, onBack ->
            SettingsScreen(
                preferences = preferences,
                availableTranslations = availableTranslations,
                isCheckingUpdates = isCheckingUpdates,
                lastUpdateResult = lastUpdateResult,
                appUpdateState = appUpdateState,
                backupState = backupState,
                audioDownloadState = audioDownloadState,
                surahs = allSurahs,
                onThemeModeChange = preferencesViewModel::setThemeMode,
                onColorPaletteChange = preferencesViewModel::setColorPalette,
                onConcealmentStyleChange = preferencesViewModel::setConcealmentStyle,
                onAlignerStrictnessChange = preferencesViewModel::setAlignerStrictness,
                onHesitationThresholdChange = preferencesViewModel::setHesitationThresholdSeconds,
                onMistakeFeedbackStyleChange = preferencesViewModel::setMistakeFeedbackStyle,
                onReciteAutoScrollChange = preferencesViewModel::setReciteAutoScrollEnabled,
                onHandsFreeWhisperChange = preferencesViewModel::setHandsFreeWhisperEnabled,
                onRecognitionEngineModeChange = preferencesViewModel::setRecognitionEngineMode,
                onPlaybackSpeedChange = preferencesViewModel::setPlaybackSpeed,
                onPauseToRepeatFactorChange = preferencesViewModel::setPauseToRepeatFactor,
                onLanguageChange = preferencesViewModel::setLanguage,
                onTranslationChange = preferencesViewModel::setSelectedTranslationKey,
                onCheckTranslationUpdates = preferencesViewModel::checkForTranslationUpdates,
                onAutoUpdateEnabledChange = preferencesViewModel::setAutoUpdateEnabled,
                onAutoUpdateWifiOnlyChange = preferencesViewModel::setAutoUpdateWifiOnly,
                onCheckAppUpdates = {
                    appUpdateController.checkForUpdate(
                        silent = false,
                        wifiOnly = false,
                        onChecked = { ts -> preferencesViewModel.recordAppUpdateCheckMillis(ts) }
                    )
                    preferencesViewModel.checkForTranslationUpdates()
                },
                onStartAppUpdate = {
                    appUpdateController.startFlexibleUpdate(playUpdateLauncher)
                },
                onCompleteAppUpdate = {
                    appUpdateController.completeDownloadedUpdate()
                },
                onOpenPlayStore = {
                    appUpdateController.openPlayStoreListing(appContext)
                },
                onReciterChange = preferencesViewModel::setSelectedReciter,
                onAudioDownloadWifiOnlyChange = { wifiOnly ->
                    preferencesViewModel.setAudioDownloadWifiOnly(wifiOnly)
                    audioDownloadManager.setWifiOnly(wifiOnly)
                },
                onDownloadWholeQuran = { reciter ->
                    audioDownloadManager.enqueueWholeQuran(reciter, preferences.audioDownloadWifiOnly)
                },
                onDownloadJuz = { reciter, juz ->
                    audioDownloadManager.enqueueJuz(reciter, juz, preferences.audioDownloadWifiOnly)
                },
                onDownloadSurah = { reciter, surahNum, ayahCount ->
                    audioDownloadManager.enqueueSurah(reciter, surahNum, ayahCount, preferences.audioDownloadWifiOnly)
                },
                onPauseAudioDownload = audioDownloadManager::pause,
                onResumeAudioDownload = audioDownloadManager::resume,
                onCancelAudioDownload = audioDownloadManager::cancel,
                onClearReciterCache = audioDownloadManager::clearReciterCache,
                onClearSurahCache = audioDownloadManager::clearSurahCache,
                onQuerySurahStorage = audioDownloadManager::getSurahStorageBytes,
                onRefreshAudioStorage = audioDownloadManager::refreshStorageStats,
                onDefaultHideModeChange = preferencesViewModel::setDefaultHideMode,
                onDailyReminderChange = preferencesViewModel::setDailyReminder,
                onExportBackup = preferencesViewModel::exportBackupToWriter,
                onImportBackup = preferencesViewModel::importBackupFromReader,
                onOpenAboutApp = { showAboutDialog = true },
                activeTab = tab,
                onSelectTab = { settingsTab = it },
                onOpenDisplaySettings = { showAppearanceSheet = true },
                onNavigateBack = onBack
            )
        }

        composable(route = IkhfaRoutes.ROUTE_SETTINGS) {
            renderSettings(settingsTab, navigateBackToHome)
        }

        composable(route = IkhfaRoutes.ROUTE_READER_SETTINGS) {
            renderSettings(settingsTab, navigateBack)
        }
    }
}

/** The reading display sheet and the About dialog, shown over whichever screen asked (track E). */
@Composable
internal fun AppSheets(shell: AppShell) {
    with(shell) {
        if (showAppearanceSheet) {
            DisplaySettingsSheet(
                preferences = preferences,
                availableTranslations = availableTranslations,
                onFontSizeChange = preferencesViewModel::setArabicFontSize,
                onArabicFontOptionChange = preferencesViewModel::setArabicFontOption,
                onScriptStyleChange = preferencesViewModel::setScriptStyle,
                onReadingSurfaceChange = preferencesViewModel::setReadingSurface,
                onMushafDisplayStyleChange = preferencesViewModel::setMushafDisplayStyle,
                onLineHeightChange = preferencesViewModel::setArabicLineHeightMultiplier,
                onTranslationFontSizeChange = preferencesViewModel::setTranslationFontSize,
                onWordSpacingChange = preferencesViewModel::setWordSpacingDp,
                onAyahNumberStyleChange = preferencesViewModel::setAyahNumberStyle,
                onTajweedColorsChange = preferencesViewModel::setTajweedColorsEnabled,
                onTajweedRuleToggle = preferencesViewModel::setTajweedRuleEnabled,
                onMutashabihatAlertsChange = preferencesViewModel::setMutashabihatAlertsEnabled,
                onShowLatinTransliterationChange = preferencesViewModel::setShowLatinTransliteration,
                onOpenTranslationSettings = {
                    showAppearanceSheet = false
                    settingsTab = SettingsHubTab.SYSTEM
                    val currentRoute = navController.currentBackStackEntry?.destination?.route
                    when {
                        currentRoute == IkhfaRoutes.ROUTE_SETTINGS ||
                            currentRoute == IkhfaRoutes.ROUTE_READER_SETTINGS -> Unit
                        currentRoute == IkhfaRoutes.ROUTE_READER -> {
                            navController.navigate(IkhfaRoutes.ROUTE_READER_SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                        else -> {
                            navController.navigate(IkhfaRoutes.ROUTE_SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                    }
                },
                onKeepScreenOnChange = preferencesViewModel::setKeepScreenOn,
                onDismiss = { showAppearanceSheet = false }
            )
        }

        if (showAboutDialog) {
            AboutDialog(
                translations = availableTranslations,
                onDismiss = { showAboutDialog = false }
            )
        }
    }
}
