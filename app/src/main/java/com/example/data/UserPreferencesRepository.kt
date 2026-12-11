package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.ikhfaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ikhfa_reader_prefs"
)

interface UserPreferencesRepository {
    val preferences: Flow<ReaderPreferences>
    suspend fun setArabicFontSize(sizeSp: Float)
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setColorPalette(palette: AppColorPalette)
    suspend fun setArabicFontOption(option: ArabicFontOption)
    suspend fun setArabicLineHeightMultiplier(multiplier: Float)
    suspend fun setTranslationFontSize(sizeSp: Float)
    suspend fun setWordSpacingDp(spacingDp: Float)
    suspend fun setReaderLayoutMode(mode: ReaderLayoutMode)
    suspend fun setAyahNumberStyle(style: AyahNumberStyle)
    suspend fun setTajweedColorsEnabled(enabled: Boolean)
    suspend fun setMutashabihatAlertsEnabled(enabled: Boolean)
    suspend fun setKeepScreenOn(enabled: Boolean)
    suspend fun setConcealmentStyle(style: ConcealmentStyle)
    suspend fun setAlignerStrictness(strictness: AlignerStrictness)
    suspend fun setHesitationThresholdSeconds(seconds: Int)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean)
    suspend fun setHandsFreeWhisperEnabled(enabled: Boolean)
    suspend fun setRecognitionEngineMode(mode: RecognitionEngineMode)
    suspend fun setPlaybackSpeed(speed: Float)
    suspend fun setPauseToRepeatFactor(factor: Float)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun saveBookmark(surahNumber: Int, ayahNumber: Int)
    suspend fun clearBookmark()
    suspend fun setSelectedTranslationKey(key: String)
    suspend fun setDefaultHideMode(mode: HideMode)
    suspend fun setSelectedReciter(reciter: ReciterOption)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int)
    suspend fun setLastTranslationCheckMillis(timestampMillis: Long)
    suspend fun setAutoUpdateEnabled(enabled: Boolean)
    suspend fun setAutoUpdateWifiOnly(wifiOnly: Boolean)
    suspend fun setLastAppUpdateCheckMillis(timestampMillis: Long)
}

class DataStoreUserPreferencesRepository(
    private val context: Context
) : UserPreferencesRepository {

    private val defaultLanguage: AppLanguage
        get() = AppLanguage.fromCode(Locale.getDefault().language)

    override val preferences: Flow<ReaderPreferences> =
        context.ikhfaDataStore.data.map { prefs ->
            val fontSize = (prefs[KEY_ARABIC_FONT_SP] ?: ReaderPreferences.DEFAULT_ARABIC_FONT_SP)
                .coerceIn(ReaderPreferences.MIN_ARABIC_FONT_SP, ReaderPreferences.MAX_ARABIC_FONT_SP)
            val theme = AppThemeMode.fromKey(prefs[KEY_THEME_MODE])
            val language = prefs[KEY_LANGUAGE]?.let { AppLanguage.fromCode(it) } ?: defaultLanguage
            val bookmarkSurah = prefs[KEY_BOOKMARK_SURAH]
            val bookmarkAyah = prefs[KEY_BOOKMARK_AYAH]
            val bookmark = if (bookmarkSurah != null && bookmarkAyah != null &&
                bookmarkSurah in 1..114 && bookmarkAyah >= 1
            ) {
                ReadingBookmark(
                    surahNumber = bookmarkSurah,
                    ayahNumber = bookmarkAyah,
                    updatedAtMillis = prefs[KEY_BOOKMARK_UPDATED_AT] ?: 0L
                )
            } else {
                null
            }

            val translationKey = if (prefs.contains(KEY_TRANSLATION_KEY)) {
                prefs[KEY_TRANSLATION_KEY].orEmpty()
            } else {
                language.defaultTranslationKey()
            }

            ReaderPreferences(
                arabicFontSizeSp = fontSize,
                themeMode = theme,
                colorPalette = AppColorPalette.fromKey(prefs[KEY_COLOR_PALETTE]),
                arabicFontOption = ArabicFontOption.fromKey(prefs[KEY_ARABIC_FONT_OPTION]),
                arabicLineHeightMultiplier = (prefs[KEY_LINE_HEIGHT] ?: ReaderPreferences.DEFAULT_LINE_HEIGHT)
                    .coerceIn(ReaderPreferences.MIN_LINE_HEIGHT, ReaderPreferences.MAX_LINE_HEIGHT),
                translationFontSizeSp = (prefs[KEY_TRANSLATION_FONT_SP] ?: ReaderPreferences.DEFAULT_TRANSLATION_FONT_SP)
                    .coerceIn(ReaderPreferences.MIN_TRANSLATION_FONT_SP, ReaderPreferences.MAX_TRANSLATION_FONT_SP),
                wordSpacingDp = (prefs[KEY_WORD_SPACING_DP] ?: ReaderPreferences.DEFAULT_WORD_SPACING_DP)
                    .coerceIn(ReaderPreferences.MIN_WORD_SPACING_DP, ReaderPreferences.MAX_WORD_SPACING_DP),
                readerLayoutMode = ReaderLayoutMode.fromKey(prefs[KEY_READER_LAYOUT]),
                ayahNumberStyle = AyahNumberStyle.fromKey(prefs[KEY_AYAH_NUMBER_STYLE]),
                tajweedColorsEnabled = prefs[KEY_TAJWEED_COLORS] ?: false,
                mutashabihatAlertsEnabled = prefs[KEY_MUTASHABIHAT_ALERTS] ?: true,
                keepScreenOn = prefs[KEY_KEEP_SCREEN_ON] ?: true,
                concealmentStyle = ConcealmentStyle.fromKey(prefs[KEY_CONCEALMENT_STYLE]),
                alignerStrictness = AlignerStrictness.fromKey(prefs[KEY_ALIGNER_STRICTNESS]),
                hesitationThresholdSeconds = (prefs[KEY_HESITATION_SEC] ?: ReaderPreferences.DEFAULT_HESITATION_SEC)
                    .coerceIn(2, 6),
                hapticFeedbackEnabled = prefs[KEY_HAPTIC_FEEDBACK] ?: true,
                handsFreeWhisperEnabled = prefs[KEY_HANDS_FREE_WHISPER] ?: false,
                recognitionEngineMode = RecognitionEngineMode.fromKey(prefs[KEY_RECOGNITION_ENGINE]),
                playbackSpeed = (prefs[KEY_PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.75f, 1.5f),
                pauseToRepeatFactor = (prefs[KEY_PAUSE_REPEAT_FACTOR] ?: 0f).coerceIn(0f, 1.5f),
                language = language,
                bookmark = bookmark,
                selectedTranslationKey = translationKey,
                defaultHideMode = HideMode.fromKey(prefs[KEY_DEFAULT_HIDE_MODE]),
                selectedReciter = ReciterOption.fromId(prefs[KEY_SELECTED_RECITER]),
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                dailyReminderEnabled = prefs[KEY_REMINDER_ENABLED] ?: false,
                dailyReminderHour = prefs[KEY_REMINDER_HOUR] ?: 7,
                dailyReminderMinute = prefs[KEY_REMINDER_MINUTE] ?: 0,
                lastTranslationCheckMillis = prefs[KEY_LAST_TRANSLATION_CHECK] ?: 0L,
                autoUpdateEnabled = prefs[KEY_AUTO_UPDATE_ENABLED] ?: true,
                autoUpdateWifiOnly = prefs[KEY_AUTO_UPDATE_WIFI_ONLY] ?: true,
                lastAppUpdateCheckMillis = prefs[KEY_LAST_APP_UPDATE_CHECK] ?: 0L
            )
        }

    override suspend fun setArabicFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(
            ReaderPreferences.MIN_ARABIC_FONT_SP,
            ReaderPreferences.MAX_ARABIC_FONT_SP
        )
        context.ikhfaDataStore.edit { it[KEY_ARABIC_FONT_SP] = clamped }
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        context.ikhfaDataStore.edit { it[KEY_THEME_MODE] = mode.key }
    }

    override suspend fun setColorPalette(palette: AppColorPalette) {
        context.ikhfaDataStore.edit { it[KEY_COLOR_PALETTE] = palette.key }
    }

    override suspend fun setArabicFontOption(option: ArabicFontOption) {
        context.ikhfaDataStore.edit { it[KEY_ARABIC_FONT_OPTION] = option.key }
    }

    override suspend fun setArabicLineHeightMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(
            ReaderPreferences.MIN_LINE_HEIGHT,
            ReaderPreferences.MAX_LINE_HEIGHT
        )
        context.ikhfaDataStore.edit { it[KEY_LINE_HEIGHT] = clamped }
    }

    override suspend fun setTranslationFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(
            ReaderPreferences.MIN_TRANSLATION_FONT_SP,
            ReaderPreferences.MAX_TRANSLATION_FONT_SP
        )
        context.ikhfaDataStore.edit { it[KEY_TRANSLATION_FONT_SP] = clamped }
    }

    override suspend fun setWordSpacingDp(spacingDp: Float) {
        val clamped = spacingDp.coerceIn(
            ReaderPreferences.MIN_WORD_SPACING_DP,
            ReaderPreferences.MAX_WORD_SPACING_DP
        )
        context.ikhfaDataStore.edit { it[KEY_WORD_SPACING_DP] = clamped }
    }

    override suspend fun setReaderLayoutMode(mode: ReaderLayoutMode) {
        context.ikhfaDataStore.edit { it[KEY_READER_LAYOUT] = mode.key }
    }

    override suspend fun setAyahNumberStyle(style: AyahNumberStyle) {
        context.ikhfaDataStore.edit { it[KEY_AYAH_NUMBER_STYLE] = style.key }
    }

    override suspend fun setTajweedColorsEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_TAJWEED_COLORS] = enabled }
    }

    override suspend fun setMutashabihatAlertsEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_MUTASHABIHAT_ALERTS] = enabled }
    }

    override suspend fun setKeepScreenOn(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_KEEP_SCREEN_ON] = enabled }
    }

    override suspend fun setConcealmentStyle(style: ConcealmentStyle) {
        context.ikhfaDataStore.edit { it[KEY_CONCEALMENT_STYLE] = style.key }
    }

    override suspend fun setAlignerStrictness(strictness: AlignerStrictness) {
        context.ikhfaDataStore.edit { it[KEY_ALIGNER_STRICTNESS] = strictness.key }
    }

    override suspend fun setHesitationThresholdSeconds(seconds: Int) {
        context.ikhfaDataStore.edit { it[KEY_HESITATION_SEC] = seconds.coerceIn(2, 6) }
    }

    override suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_HAPTIC_FEEDBACK] = enabled }
    }

    override suspend fun setHandsFreeWhisperEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_HANDS_FREE_WHISPER] = enabled }
    }

    override suspend fun setRecognitionEngineMode(mode: RecognitionEngineMode) {
        context.ikhfaDataStore.edit { it[KEY_RECOGNITION_ENGINE] = mode.key }
    }

    override suspend fun setPlaybackSpeed(speed: Float) {
        context.ikhfaDataStore.edit { it[KEY_PLAYBACK_SPEED] = speed.coerceIn(0.75f, 1.5f) }
    }

    override suspend fun setPauseToRepeatFactor(factor: Float) {
        context.ikhfaDataStore.edit { it[KEY_PAUSE_REPEAT_FACTOR] = factor.coerceIn(0f, 1.5f) }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        context.ikhfaDataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.code
            val currentTrans = prefs[KEY_TRANSLATION_KEY]
            if (currentTrans == null ||
                currentTrans == TranslationKeys.ENGLISH_ROWWAD ||
                currentTrans == TranslationKeys.INDONESIAN_COMPLEX
            ) {
                prefs[KEY_TRANSLATION_KEY] = language.defaultTranslationKey()
            }
        }
    }

    override suspend fun saveBookmark(surahNumber: Int, ayahNumber: Int) {
        context.ikhfaDataStore.edit { prefs ->
            prefs[KEY_BOOKMARK_SURAH] = surahNumber
            prefs[KEY_BOOKMARK_AYAH] = ayahNumber
            prefs[KEY_BOOKMARK_UPDATED_AT] = System.currentTimeMillis()
        }
    }

    override suspend fun clearBookmark() {
        context.ikhfaDataStore.edit { prefs ->
            prefs.remove(KEY_BOOKMARK_SURAH)
            prefs.remove(KEY_BOOKMARK_AYAH)
            prefs.remove(KEY_BOOKMARK_UPDATED_AT)
        }
    }

    override suspend fun setSelectedTranslationKey(key: String) {
        context.ikhfaDataStore.edit { it[KEY_TRANSLATION_KEY] = key }
    }

    override suspend fun setDefaultHideMode(mode: HideMode) {
        context.ikhfaDataStore.edit { it[KEY_DEFAULT_HIDE_MODE] = mode.key }
    }

    override suspend fun setSelectedReciter(reciter: ReciterOption) {
        context.ikhfaDataStore.edit { it[KEY_SELECTED_RECITER] = reciter.id }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.ikhfaDataStore.edit { prefs ->
            prefs[KEY_REMINDER_ENABLED] = enabled
            prefs[KEY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[KEY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    override suspend fun setLastTranslationCheckMillis(timestampMillis: Long) {
        context.ikhfaDataStore.edit { it[KEY_LAST_TRANSLATION_CHECK] = timestampMillis }
    }

    override suspend fun setAutoUpdateEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_AUTO_UPDATE_ENABLED] = enabled }
    }

    override suspend fun setAutoUpdateWifiOnly(wifiOnly: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_AUTO_UPDATE_WIFI_ONLY] = wifiOnly }
    }

    override suspend fun setLastAppUpdateCheckMillis(timestampMillis: Long) {
        context.ikhfaDataStore.edit { it[KEY_LAST_APP_UPDATE_CHECK] = timestampMillis }
    }

    private companion object {
        val KEY_ARABIC_FONT_SP = floatPreferencesKey("arabic_font_sp")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_COLOR_PALETTE = stringPreferencesKey("color_palette")
        val KEY_ARABIC_FONT_OPTION = stringPreferencesKey("arabic_font_option")
        val KEY_LINE_HEIGHT = floatPreferencesKey("arabic_line_height")
        val KEY_TRANSLATION_FONT_SP = floatPreferencesKey("translation_font_sp")
        val KEY_WORD_SPACING_DP = floatPreferencesKey("word_spacing_dp")
        val KEY_READER_LAYOUT = stringPreferencesKey("reader_layout_mode")
        val KEY_AYAH_NUMBER_STYLE = stringPreferencesKey("ayah_number_style")
        val KEY_TAJWEED_COLORS = booleanPreferencesKey("tajweed_colors_enabled")
        val KEY_MUTASHABIHAT_ALERTS = booleanPreferencesKey("mutashabihat_alerts_enabled")
        val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val KEY_CONCEALMENT_STYLE = stringPreferencesKey("concealment_style")
        val KEY_ALIGNER_STRICTNESS = stringPreferencesKey("aligner_strictness")
        val KEY_HESITATION_SEC = intPreferencesKey("hesitation_threshold_sec")
        val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
        val KEY_HANDS_FREE_WHISPER = booleanPreferencesKey("hands_free_whisper_enabled")
        val KEY_RECOGNITION_ENGINE = stringPreferencesKey("recognition_engine_mode")
        val KEY_PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val KEY_PAUSE_REPEAT_FACTOR = floatPreferencesKey("pause_to_repeat_factor")
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_BOOKMARK_SURAH = intPreferencesKey("bookmark_surah")
        val KEY_BOOKMARK_AYAH = intPreferencesKey("bookmark_ayah")
        val KEY_BOOKMARK_UPDATED_AT = longPreferencesKey("bookmark_updated_at")
        val KEY_TRANSLATION_KEY = stringPreferencesKey("selected_translation_key")
        val KEY_DEFAULT_HIDE_MODE = stringPreferencesKey("default_hide_mode")
        val KEY_SELECTED_RECITER = stringPreferencesKey("selected_reciter")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val KEY_REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val KEY_REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val KEY_LAST_TRANSLATION_CHECK = longPreferencesKey("last_translation_check_ms")
        val KEY_AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
        val KEY_AUTO_UPDATE_WIFI_ONLY = booleanPreferencesKey("auto_update_wifi_only")
        val KEY_LAST_APP_UPDATE_CHECK = longPreferencesKey("last_app_update_check_ms")
    }
}
