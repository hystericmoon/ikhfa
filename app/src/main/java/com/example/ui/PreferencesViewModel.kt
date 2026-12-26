package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.align.TajweedRule
import com.example.data.AlignerStrictness
import com.example.data.AppColorPalette
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.ConcealmentStyle
import com.example.data.DailyGoalType
import com.example.data.HideMode
import com.example.data.MistakeFeedbackStyle
import com.example.data.MushafDisplayStyle
import com.example.data.ReaderLayoutMode
import com.example.data.ReaderPreferences
import com.example.data.ReadingSurfacePreset
import com.example.data.ReciterOption
import com.example.data.RecognitionEngineMode
import com.example.data.ScriptStyle
import com.example.data.StudyProfile
import com.example.data.TranslationMeta
import com.example.data.TranslationRepository
import com.example.data.TranslationUpdateResult
import com.example.data.UserPreferencesRepository
import com.example.memorization.BackupImportResult
import com.example.memorization.DailyReminderScheduler
import com.example.memorization.MemorizationRepository
import com.example.widget.IkhfaWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BackupOperationState {
    data object Idle : BackupOperationState
    data object Busy : BackupOperationState
    data class ExportSuccess(val byteCount: Int) : BackupOperationState
    data class ImportSuccess(val result: BackupImportResult) : BackupOperationState
    data class Failed(val message: String) : BackupOperationState
}

class PreferencesViewModel(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val translationRepository: TranslationRepository,
    private val memorizationRepository: MemorizationRepository
) : ViewModel() {

    /** Null until DataStore has emitted the stored preferences. */
    val preferences: StateFlow<ReaderPreferences?> = preferencesRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    private val _availableTranslations = MutableStateFlow<List<TranslationMeta>>(emptyList())
    val availableTranslations: StateFlow<List<TranslationMeta>> = _availableTranslations.asStateFlow()

    private val _isCheckingTranslationUpdates = MutableStateFlow(false)
    val isCheckingTranslationUpdates: StateFlow<Boolean> = _isCheckingTranslationUpdates.asStateFlow()

    private val _lastUpdateResult = MutableStateFlow<TranslationUpdateResult?>(null)
    val lastUpdateResult: StateFlow<TranslationUpdateResult?> = _lastUpdateResult.asStateFlow()

    private val _backupState = MutableStateFlow<BackupOperationState>(BackupOperationState.Idle)
    val backupState: StateFlow<BackupOperationState> = _backupState.asStateFlow()

    init {
        refreshTranslationsMeta()
        runWeeklySilentUpdateIfDue()
        syncDailyReminderIfEnabled()
    }

    private fun syncDailyReminderIfEnabled() {
        viewModelScope.launch {
            runCatching {
                val prefs = preferencesRepository.preferences.first()
                if (prefs.dailyReminderEnabled) {
                    DailyReminderScheduler.scheduleDailyReminder(
                        appContext,
                        prefs.dailyReminderHour,
                        prefs.dailyReminderMinute
                    )
                }
            }
        }
    }

    private fun refreshTranslationsMeta() {
        viewModelScope.launch {
            runCatching {
                _availableTranslations.value = translationRepository.getAvailableTranslations()
            }
        }
    }

    private fun runWeeklySilentUpdateIfDue() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            if (prefs.selectedTranslationKey.isNotBlank()) {
                translationRepository.maybeRunWeeklyWifiUpdate(
                    activeKey = prefs.selectedTranslationKey,
                    lastCheckedMillis = prefs.lastTranslationCheckMillis,
                    onChecked = { ts -> preferencesRepository.setLastTranslationCheckMillis(ts) }
                )
                refreshTranslationsMeta()
            }
        }
    }

    fun checkForTranslationUpdates() {
        val activeKey = preferences.value?.selectedTranslationKey ?: return
        if (activeKey.isBlank() || _isCheckingTranslationUpdates.value) return
        viewModelScope.launch {
            _isCheckingTranslationUpdates.value = true
            _lastUpdateResult.value = null
            val result = translationRepository.checkAndUpdateTranslation(activeKey)
            preferencesRepository.setLastTranslationCheckMillis(System.currentTimeMillis())
            _lastUpdateResult.value = result
            _isCheckingTranslationUpdates.value = false
            refreshTranslationsMeta()
        }
    }

    fun clearUpdateResult() {
        _lastUpdateResult.value = null
    }

    fun setArabicFontSize(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setArabicFontSize(sizeSp) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setColorPalette(palette: AppColorPalette) {
        viewModelScope.launch { preferencesRepository.setColorPalette(palette) }
    }

    fun setGlassEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGlassEnabled(enabled) }
    }

    fun setArabicFontOption(option: ArabicFontOption) {
        viewModelScope.launch { preferencesRepository.setArabicFontOption(option) }
    }

    fun setScriptStyle(style: ScriptStyle) {
        viewModelScope.launch { preferencesRepository.setScriptStyle(style) }
    }

    fun setReadingSurface(preset: ReadingSurfacePreset) {
        viewModelScope.launch { preferencesRepository.setReadingSurface(preset) }
    }

    fun setMushafDisplayStyle(style: MushafDisplayStyle) {
        viewModelScope.launch { preferencesRepository.setMushafDisplayStyle(style) }
    }

    fun setArabicLineHeightMultiplier(multiplier: Float) {
        viewModelScope.launch { preferencesRepository.setArabicLineHeightMultiplier(multiplier) }
    }

    fun setTranslationFontSize(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setTranslationFontSize(sizeSp) }
    }

    fun setWordSpacingDp(spacingDp: Float) {
        viewModelScope.launch { preferencesRepository.setWordSpacingDp(spacingDp) }
    }

    fun setReaderLayoutMode(mode: ReaderLayoutMode) {
        viewModelScope.launch { preferencesRepository.setReaderLayoutMode(mode) }
    }

    fun setAyahNumberStyle(style: AyahNumberStyle) {
        viewModelScope.launch { preferencesRepository.setAyahNumberStyle(style) }
    }

    fun setTajweedColorsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setTajweedColorsEnabled(enabled) }
    }

    fun setTajweedRuleEnabled(rule: TajweedRule, enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setTajweedRuleEnabled(rule.name, enabled) }
    }

    fun setMutashabihatAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setMutashabihatAlertsEnabled(enabled) }
    }

    fun setShowFootnotes(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowFootnotes(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setKeepScreenOn(enabled) }
    }

    fun setConcealmentStyle(style: ConcealmentStyle) {
        viewModelScope.launch { preferencesRepository.setConcealmentStyle(style) }
    }

    fun setAlignerStrictness(strictness: AlignerStrictness) {
        viewModelScope.launch { preferencesRepository.setAlignerStrictness(strictness) }
    }

    fun setHesitationThresholdSeconds(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setHesitationThresholdSeconds(seconds) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun setMistakeFeedbackStyle(style: MistakeFeedbackStyle) {
        viewModelScope.launch { preferencesRepository.setMistakeFeedbackStyle(style) }
    }

    fun setReciteAutoScrollEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReciteAutoScrollEnabled(enabled) }
    }

    fun setHandsFreeWhisperEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHandsFreeWhisperEnabled(enabled) }
    }

    fun setRecognitionEngineMode(mode: RecognitionEngineMode) {
        viewModelScope.launch { preferencesRepository.setRecognitionEngineMode(mode) }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { preferencesRepository.setPlaybackSpeed(speed) }
    }

    fun setPauseToRepeatFactor(factor: Float) {
        viewModelScope.launch { preferencesRepository.setPauseToRepeatFactor(factor) }
    }

    fun setAudioDownloadWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch { preferencesRepository.setAudioDownloadWifiOnly(wifiOnly) }
    }

    fun applyStudyProfile(profile: StudyProfile) {
        viewModelScope.launch {
            if (preferences.value?.activeStudyProfile == profile) {
                preferencesRepository.clearStudyProfile()
            } else {
                preferencesRepository.applyStudyProfile(profile)
            }
        }
    }

    fun clearStudyProfile() {
        viewModelScope.launch { preferencesRepository.clearStudyProfile() }
    }

    fun clearBookmark() {
        viewModelScope.launch { preferencesRepository.clearBookmark() }
    }

    fun toggleSavedBookmark(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch { preferencesRepository.toggleSavedBookmark(surahNumber, ayahNumber) }
    }

    fun removeSavedBookmark(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch { preferencesRepository.removeSavedBookmark(surahNumber, ayahNumber) }
    }

    fun setDailyGoal(type: DailyGoalType, target: Int) {
        viewModelScope.launch { preferencesRepository.setDailyGoal(type, target) }
    }

    fun activateStreakShield() {
        viewModelScope.launch {
            val today = memorizationRepository.currentEpochDay()
            preferencesRepository.setStreakShieldUsedEpochDay(today)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun setSelectedTranslationKey(key: String) {
        viewModelScope.launch {
            preferencesRepository.setSelectedTranslationKey(key)
            _lastUpdateResult.value = null
        }
    }

    fun setShowLatinTransliteration(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowLatinTransliteration(enabled) }
    }

    fun setDefaultHideMode(mode: HideMode) {
        viewModelScope.launch { preferencesRepository.setDefaultHideMode(mode) }
    }

    fun setSelectedReciter(reciter: ReciterOption) {
        viewModelScope.launch { preferencesRepository.setSelectedReciter(reciter) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { preferencesRepository.setOnboardingCompleted(true) }
    }

    fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyReminder(enabled, hour, minute)
            if (enabled) {
                DailyReminderScheduler.scheduleDailyReminder(appContext, hour, minute)
            } else {
                DailyReminderScheduler.cancelDailyReminder(appContext)
            }
        }
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoUpdateEnabled(enabled) }
    }

    fun setAutoUpdateWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoUpdateWifiOnly(wifiOnly) }
    }

    fun recordAppUpdateCheckMillis(timestampMillis: Long = System.currentTimeMillis()) {
        viewModelScope.launch { preferencesRepository.setLastAppUpdateCheckMillis(timestampMillis) }
    }

    fun exportBackupToWriter(writeJson: suspend (String) -> Unit) {
        viewModelScope.launch {
            _backupState.value = BackupOperationState.Busy
            runCatching {
                val json = memorizationRepository.exportBackupJson()
                writeJson(json)
                json.toByteArray(Charsets.UTF_8).size
            }.onSuccess { bytes ->
                _backupState.value = BackupOperationState.ExportSuccess(bytes)
            }.onFailure { err ->
                _backupState.value = BackupOperationState.Failed(err.message ?: "Export error")
            }
        }
    }

    fun importBackupFromReader(readJson: suspend () -> String) {
        viewModelScope.launch {
            _backupState.value = BackupOperationState.Busy
            runCatching {
                val json = readJson()
                val res = memorizationRepository.importBackupJson(json)
                IkhfaWidgetProvider.requestUpdate(appContext)
                res
            }.onSuccess { res ->
                _backupState.value = BackupOperationState.ImportSuccess(res)
            }.onFailure { err ->
                _backupState.value = BackupOperationState.Failed(err.message ?: "Import error")
            }
        }
    }

    fun clearBackupStatus() {
        _backupState.value = BackupOperationState.Idle
    }

    class Factory(
        private val appContext: Context,
        private val preferencesRepository: UserPreferencesRepository,
        private val translationRepository: TranslationRepository,
        private val memorizationRepository: MemorizationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PreferencesViewModel(
                appContext = appContext,
                preferencesRepository = preferencesRepository,
                translationRepository = translationRepository,
                memorizationRepository = memorizationRepository
            ) as T
        }
    }
}
