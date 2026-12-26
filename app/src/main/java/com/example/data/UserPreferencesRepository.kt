package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ikhfaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ikhfa_reader_prefs"
)

interface UserPreferencesRepository {
    val preferences: Flow<ReaderPreferences>
    suspend fun setArabicFontSize(sizeSp: Float)
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setColorPalette(palette: AppColorPalette)
    suspend fun setGlassEnabled(enabled: Boolean)
    suspend fun setArabicFontOption(option: ArabicFontOption)
    suspend fun setScriptStyle(style: ScriptStyle)
    suspend fun setReadingSurface(preset: ReadingSurfacePreset)
    suspend fun setMushafDisplayStyle(style: MushafDisplayStyle)
    suspend fun setArabicLineHeightMultiplier(multiplier: Float)
    suspend fun setTranslationFontSize(sizeSp: Float)
    suspend fun setWordSpacingDp(spacingDp: Float)
    suspend fun setReaderLayoutMode(mode: ReaderLayoutMode)
    suspend fun setAyahNumberStyle(style: AyahNumberStyle)
    suspend fun setTajweedColorsEnabled(enabled: Boolean)
    suspend fun setTajweedRuleEnabled(ruleKey: String, enabled: Boolean)
    suspend fun setMutashabihatAlertsEnabled(enabled: Boolean)
    suspend fun setShowFootnotes(enabled: Boolean)
    suspend fun setKeepScreenOn(enabled: Boolean)
    suspend fun setConcealmentStyle(style: ConcealmentStyle)
    suspend fun setAlignerStrictness(strictness: AlignerStrictness)
    suspend fun setHesitationThresholdSeconds(seconds: Int)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean)
    suspend fun setMistakeFeedbackStyle(style: MistakeFeedbackStyle)
    suspend fun setReciteAutoScrollEnabled(enabled: Boolean)
    suspend fun setHandsFreeWhisperEnabled(enabled: Boolean)
    suspend fun setRecognitionEngineMode(mode: RecognitionEngineMode)
    suspend fun setPlaybackSpeed(speed: Float)
    suspend fun setPauseToRepeatFactor(factor: Float)
    suspend fun setAudioDownloadWifiOnly(wifiOnly: Boolean)
    suspend fun applyStudyProfile(profile: StudyProfile)
    suspend fun clearStudyProfile()
    suspend fun setDailyGoal(type: DailyGoalType, target: Int)
    suspend fun setStreakShieldUsedEpochDay(epochDay: Long)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun saveBookmark(surahNumber: Int, ayahNumber: Int)
    suspend fun clearBookmark()
    suspend fun toggleSavedBookmark(surahNumber: Int, ayahNumber: Int): Boolean
    suspend fun removeSavedBookmark(surahNumber: Int, ayahNumber: Int)
    suspend fun setSelectedTranslationKey(key: String)
    suspend fun setShowLatinTransliteration(enabled: Boolean)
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

            val savedBookmarks = if (prefs.contains(KEY_SAVED_BOOKMARKS)) {
                parseSavedBookmarks(prefs[KEY_SAVED_BOOKMARKS].orEmpty())
            } else {
                listOfNotNull(bookmark)
            }

            val translationKey = if (prefs.contains(KEY_TRANSLATION_KEY)) {
                prefs[KEY_TRANSLATION_KEY].orEmpty()
            } else {
                language.defaultTranslationKey()
            }

            val hapticEnabled = prefs[KEY_HAPTIC_FEEDBACK] ?: true
            val feedbackStyle = prefs[KEY_MISTAKE_FEEDBACK_STYLE]?.let {
                MistakeFeedbackStyle.fromKey(it)
            } ?: if (hapticEnabled) {
                MistakeFeedbackStyle.VIBRATION_ONLY
            } else {
                MistakeFeedbackStyle.SILENT_HIGHLIGHT
            }

            ReaderPreferences(
                arabicFontSizeSp = fontSize,
                themeMode = theme,
                colorPalette = AppColorPalette.fromKey(prefs[KEY_COLOR_PALETTE]),
                arabicFontOption = ArabicFontOption.fromKey(prefs[KEY_ARABIC_FONT_OPTION]),
                scriptStyle = ScriptStyle.fromKey(prefs[KEY_SCRIPT_STYLE]),
                readingSurface = ReadingSurfacePreset.fromKey(prefs[KEY_READING_SURFACE]),
                mushafDisplayStyle = MushafDisplayStyle.fromKey(prefs[KEY_MUSHAF_DISPLAY_STYLE]),
                arabicLineHeightMultiplier = (prefs[KEY_LINE_HEIGHT] ?: ReaderPreferences.DEFAULT_LINE_HEIGHT)
                    .coerceIn(ReaderPreferences.MIN_LINE_HEIGHT, ReaderPreferences.MAX_LINE_HEIGHT),
                translationFontSizeSp = (prefs[KEY_TRANSLATION_FONT_SP] ?: ReaderPreferences.DEFAULT_TRANSLATION_FONT_SP)
                    .coerceIn(ReaderPreferences.MIN_TRANSLATION_FONT_SP, ReaderPreferences.MAX_TRANSLATION_FONT_SP),
                wordSpacingDp = (prefs[KEY_WORD_SPACING_DP] ?: ReaderPreferences.DEFAULT_WORD_SPACING_DP)
                    .coerceIn(ReaderPreferences.MIN_WORD_SPACING_DP, ReaderPreferences.MAX_WORD_SPACING_DP),
                readerLayoutMode = ReaderLayoutMode.fromKey(prefs[KEY_READER_LAYOUT]),
                ayahNumberStyle = AyahNumberStyle.fromKey(prefs[KEY_AYAH_NUMBER_STYLE]),
                tajweedColorsEnabled = prefs[KEY_TAJWEED_COLORS] ?: false,
                tajweedMaddEnabled = prefs[KEY_TAJWEED_MADD] ?: true,
                tajweedGhunnahEnabled = prefs[KEY_TAJWEED_GHUNNAH] ?: true,
                tajweedQalqalahEnabled = prefs[KEY_TAJWEED_QALQALAH] ?: true,
                tajweedIkhfaEnabled = prefs[KEY_TAJWEED_IKHFA] ?: true,
                tajweedIdghamEnabled = prefs[KEY_TAJWEED_IDGHAM] ?: true,
                mutashabihatAlertsEnabled = prefs[KEY_MUTASHABIHAT_ALERTS] ?: true,
                showFootnotes = prefs[KEY_SHOW_FOOTNOTES] ?: true,
                keepScreenOn = prefs[KEY_KEEP_SCREEN_ON] ?: true,
                concealmentStyle = ConcealmentStyle.fromKey(prefs[KEY_CONCEALMENT_STYLE]),
                alignerStrictness = AlignerStrictness.fromKey(prefs[KEY_ALIGNER_STRICTNESS]),
                hesitationThresholdSeconds = (prefs[KEY_HESITATION_SEC] ?: ReaderPreferences.DEFAULT_HESITATION_SEC)
                    .coerceIn(2, 6),
                hapticFeedbackEnabled = hapticEnabled,
                mistakeFeedbackStyle = feedbackStyle,
                reciteAutoScrollEnabled = prefs[KEY_RECITE_AUTO_SCROLL] ?: true,
                handsFreeWhisperEnabled = prefs[KEY_HANDS_FREE_WHISPER] ?: false,
                recognitionEngineMode = RecognitionEngineMode.fromKey(prefs[KEY_RECOGNITION_ENGINE]),
                playbackSpeed = (prefs[KEY_PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.75f, 1.5f),
                pauseToRepeatFactor = (prefs[KEY_PAUSE_REPEAT_FACTOR] ?: 0f).coerceIn(0f, 1.5f),
                audioDownloadWifiOnly = prefs[KEY_AUDIO_DOWNLOAD_WIFI_ONLY] ?: true,
                activeStudyProfile = StudyProfile.fromKey(prefs[KEY_ACTIVE_STUDY_PROFILE]),
                dailyGoalType = DailyGoalType.fromKey(prefs[KEY_DAILY_GOAL_TYPE]),
                dailyGoalTarget = (prefs[KEY_DAILY_GOAL_TARGET] ?: ReaderPreferences.DEFAULT_DAILY_GOAL_AYAT)
                    .coerceIn(1, 500),
                streakShieldUsedEpochDay = prefs[KEY_STREAK_SHIELD_EPOCH_DAY] ?: 0L,
                language = language,
                bookmark = bookmark,
                savedBookmarks = savedBookmarks,
                selectedTranslationKey = translationKey,
                showLatinTransliteration = prefs[KEY_SHOW_LATIN_TRANSLITERATION] ?: false,
                defaultHideMode = HideMode.fromKey(prefs[KEY_DEFAULT_HIDE_MODE]),
                selectedReciter = ReciterOption.fromId(prefs[KEY_SELECTED_RECITER]),
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                dailyReminderEnabled = prefs[KEY_REMINDER_ENABLED] ?: false,
                dailyReminderHour = prefs[KEY_REMINDER_HOUR] ?: 7,
                dailyReminderMinute = prefs[KEY_REMINDER_MINUTE] ?: 0,
                lastTranslationCheckMillis = prefs[KEY_LAST_TRANSLATION_CHECK] ?: 0L,
                autoUpdateEnabled = prefs[KEY_AUTO_UPDATE_ENABLED] ?: true,
                autoUpdateWifiOnly = prefs[KEY_AUTO_UPDATE_WIFI_ONLY] ?: true,
                lastAppUpdateCheckMillis = prefs[KEY_LAST_APP_UPDATE_CHECK] ?: 0L,
                glassEnabled = prefs[KEY_GLASS_ENABLED] ?: true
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
        context.ikhfaDataStore.edit {
            it[KEY_THEME_MODE] = mode.key
            it[KEY_READING_SURFACE] = ReadingSurfacePreset.APP_THEME.key
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setColorPalette(palette: AppColorPalette) {
        context.ikhfaDataStore.edit {
            it[KEY_COLOR_PALETTE] = palette.key
            it[KEY_READING_SURFACE] = ReadingSurfacePreset.APP_THEME.key
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setGlassEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_GLASS_ENABLED] = enabled }
    }

    override suspend fun setArabicFontOption(option: ArabicFontOption) {
        context.ikhfaDataStore.edit {
            it[KEY_ARABIC_FONT_OPTION] = option.key
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setScriptStyle(style: ScriptStyle) {
        context.ikhfaDataStore.edit { prefs ->
            val previous = ScriptStyle.fromKey(prefs[KEY_SCRIPT_STYLE])
            prefs[KEY_SCRIPT_STYLE] = style.key
            // Pair Madani/Shemerly (Rasm Uthmani) with KFGQPC Hafs and Indo-Pak / Rasm Imla'i with their native fonts
            prefs[KEY_ARABIC_FONT_OPTION] = style.recommendedFont().key
            when {
                style == ScriptStyle.TAJWEED -> prefs[KEY_TAJWEED_COLORS] = true
                previous == ScriptStyle.TAJWEED -> prefs[KEY_TAJWEED_COLORS] = false
            }
            prefs.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setReadingSurface(preset: ReadingSurfacePreset) {
        context.ikhfaDataStore.edit {
            it[KEY_READING_SURFACE] = preset.key
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setMushafDisplayStyle(style: MushafDisplayStyle) {
        context.ikhfaDataStore.edit {
            it[KEY_MUSHAF_DISPLAY_STYLE] = style.key
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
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
        context.ikhfaDataStore.edit {
            it[KEY_READER_LAYOUT] = mode.key
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setAyahNumberStyle(style: AyahNumberStyle) {
        context.ikhfaDataStore.edit { it[KEY_AYAH_NUMBER_STYLE] = style.key }
    }

    override suspend fun setTajweedColorsEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { prefs ->
            prefs[KEY_TAJWEED_COLORS] = enabled
            if (!enabled && ScriptStyle.fromKey(prefs[KEY_SCRIPT_STYLE]) == ScriptStyle.TAJWEED) {
                prefs[KEY_SCRIPT_STYLE] = ScriptStyle.UTHMANI.key
            }
            prefs.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setTajweedRuleEnabled(ruleKey: String, enabled: Boolean) {
        val prefKey = when (ruleKey.uppercase()) {
            "MADD" -> KEY_TAJWEED_MADD
            "GHUNNAH" -> KEY_TAJWEED_GHUNNAH
            "QALQALAH" -> KEY_TAJWEED_QALQALAH
            "IKHFA" -> KEY_TAJWEED_IKHFA
            "IDGHAM" -> KEY_TAJWEED_IDGHAM
            else -> return
        }
        context.ikhfaDataStore.edit { it[prefKey] = enabled }
    }

    override suspend fun setMutashabihatAlertsEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_MUTASHABIHAT_ALERTS] = enabled }
    }

    override suspend fun setShowFootnotes(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_SHOW_FOOTNOTES] = enabled }
    }

    override suspend fun setKeepScreenOn(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_KEEP_SCREEN_ON] = enabled }
    }

    override suspend fun setConcealmentStyle(style: ConcealmentStyle) {
        context.ikhfaDataStore.edit { it[KEY_CONCEALMENT_STYLE] = style.key }
    }

    override suspend fun setAlignerStrictness(strictness: AlignerStrictness) {
        context.ikhfaDataStore.edit {
            it[KEY_ALIGNER_STRICTNESS] = strictness.key
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setHesitationThresholdSeconds(seconds: Int) {
        context.ikhfaDataStore.edit { it[KEY_HESITATION_SEC] = seconds.coerceIn(2, 6) }
    }

    override suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit {
            it[KEY_HAPTIC_FEEDBACK] = enabled
            it[KEY_MISTAKE_FEEDBACK_STYLE] = if (enabled) {
                MistakeFeedbackStyle.VIBRATION_ONLY.key
            } else {
                MistakeFeedbackStyle.SILENT_HIGHLIGHT.key
            }
        }
    }

    override suspend fun setMistakeFeedbackStyle(style: MistakeFeedbackStyle) {
        context.ikhfaDataStore.edit {
            it[KEY_MISTAKE_FEEDBACK_STYLE] = style.key
            it[KEY_HAPTIC_FEEDBACK] = style == MistakeFeedbackStyle.VIBRATION_ONLY
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setReciteAutoScrollEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_RECITE_AUTO_SCROLL] = enabled }
    }

    override suspend fun setHandsFreeWhisperEnabled(enabled: Boolean) {
        context.ikhfaDataStore.edit {
            it[KEY_HANDS_FREE_WHISPER] = enabled
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setRecognitionEngineMode(mode: RecognitionEngineMode) {
        context.ikhfaDataStore.edit { it[KEY_RECOGNITION_ENGINE] = mode.key }
    }

    override suspend fun setPlaybackSpeed(speed: Float) {
        context.ikhfaDataStore.edit {
            it[KEY_PLAYBACK_SPEED] = speed.coerceIn(0.75f, 1.5f)
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setPauseToRepeatFactor(factor: Float) {
        context.ikhfaDataStore.edit {
            it[KEY_PAUSE_REPEAT_FACTOR] = factor.coerceIn(0f, 1.5f)
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setAudioDownloadWifiOnly(wifiOnly: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_AUDIO_DOWNLOAD_WIFI_ONLY] = wifiOnly }
    }

    override suspend fun applyStudyProfile(profile: StudyProfile) {
        val spec = QuranScriptFormatter.resolveStudyProfile(profile)
        context.ikhfaDataStore.edit { prefs ->
            prefs[KEY_ACTIVE_STUDY_PROFILE] = profile.key
            prefs[KEY_SELECTED_RECITER] = spec.reciter.id
            prefs[KEY_ARABIC_FONT_OPTION] = spec.fontOption.key
            prefs[KEY_DEFAULT_HIDE_MODE] = spec.hideMode.key
            prefs[KEY_ALIGNER_STRICTNESS] = spec.strictness.key
            prefs[KEY_THEME_MODE] = spec.themeMode.key
            prefs[KEY_READING_SURFACE] = spec.readingSurface.key
            prefs[KEY_READER_LAYOUT] = spec.readerLayoutMode.key
            prefs[KEY_MUSHAF_DISPLAY_STYLE] = spec.mushafDisplayStyle.key
            prefs[KEY_TAJWEED_COLORS] = spec.tajweedColorsEnabled
            if (!spec.tajweedColorsEnabled && ScriptStyle.fromKey(prefs[KEY_SCRIPT_STYLE]) == ScriptStyle.TAJWEED) {
                prefs[KEY_SCRIPT_STYLE] = ScriptStyle.UTHMANI.key
            }
            prefs[KEY_HANDS_FREE_WHISPER] = spec.handsFreeWhisperEnabled
            prefs[KEY_PAUSE_REPEAT_FACTOR] = spec.pauseToRepeatFactor
            prefs[KEY_PLAYBACK_SPEED] = spec.playbackSpeed
            prefs[KEY_MISTAKE_FEEDBACK_STYLE] = spec.mistakeFeedbackStyle.key
            prefs[KEY_HAPTIC_FEEDBACK] = spec.mistakeFeedbackStyle == MistakeFeedbackStyle.VIBRATION_ONLY
        }
    }

    override suspend fun clearStudyProfile() {
        context.ikhfaDataStore.edit { prefs ->
            prefs.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setDailyGoal(type: DailyGoalType, target: Int) {
        context.ikhfaDataStore.edit { prefs ->
            prefs[KEY_DAILY_GOAL_TYPE] = type.key
            prefs[KEY_DAILY_GOAL_TARGET] = target.coerceIn(1, 500)
        }
    }

    override suspend fun setStreakShieldUsedEpochDay(epochDay: Long) {
        context.ikhfaDataStore.edit { it[KEY_STREAK_SHIELD_EPOCH_DAY] = epochDay }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        context.ikhfaDataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.code
            val currentTrans = prefs[KEY_TRANSLATION_KEY]
            if (currentTrans == null ||
                currentTrans == TranslationKeys.ENGLISH_ROWWAD ||
                currentTrans == TranslationKeys.INDONESIAN_COMPLEX ||
                currentTrans == TranslationKeys.INDONESIAN_KEMENAG
            ) {
                prefs[KEY_TRANSLATION_KEY] = language.defaultTranslationKey()
            }
        }
    }

    override suspend fun saveBookmark(surahNumber: Int, ayahNumber: Int) {
        context.ikhfaDataStore.edit { prefs ->
            writeLastRead(prefs, surahNumber, ayahNumber, System.currentTimeMillis())
        }
    }

    override suspend fun clearBookmark() {
        context.ikhfaDataStore.edit { prefs ->
            prefs.remove(KEY_BOOKMARK_SURAH)
            prefs.remove(KEY_BOOKMARK_AYAH)
            prefs.remove(KEY_BOOKMARK_UPDATED_AT)
        }
    }

    override suspend fun toggleSavedBookmark(surahNumber: Int, ayahNumber: Int): Boolean {
        var added = false
        context.ikhfaDataStore.edit { prefs ->
            val existing = readCurrentBookmarks(prefs).toMutableList()
            val idx = existing.indexOfFirst { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
            if (idx >= 0) {
                existing.removeAt(idx)
                added = false
            } else {
                val now = System.currentTimeMillis()
                existing.add(0, ReadingBookmark(surahNumber = surahNumber, ayahNumber = ayahNumber, updatedAtMillis = now))
                prefs[KEY_BOOKMARK_SURAH] = surahNumber
                prefs[KEY_BOOKMARK_AYAH] = ayahNumber
                prefs[KEY_BOOKMARK_UPDATED_AT] = now
                added = true
            }
            prefs[KEY_SAVED_BOOKMARKS] = encodeSavedBookmarks(existing)
        }
        return added
    }

    override suspend fun removeSavedBookmark(surahNumber: Int, ayahNumber: Int) {
        context.ikhfaDataStore.edit { prefs ->
            val updated = readCurrentBookmarks(prefs).filterNot {
                it.surahNumber == surahNumber && it.ayahNumber == ayahNumber
            }
            prefs[KEY_SAVED_BOOKMARKS] = encodeSavedBookmarks(updated)
        }
    }

    override suspend fun setSelectedTranslationKey(key: String) {
        context.ikhfaDataStore.edit { it[KEY_TRANSLATION_KEY] = key }
    }

    override suspend fun setShowLatinTransliteration(enabled: Boolean) {
        context.ikhfaDataStore.edit { it[KEY_SHOW_LATIN_TRANSLITERATION] = enabled }
    }

    override suspend fun setDefaultHideMode(mode: HideMode) {
        context.ikhfaDataStore.edit {
            it[KEY_DEFAULT_HIDE_MODE] = mode.key
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
    }

    override suspend fun setSelectedReciter(reciter: ReciterOption) {
        context.ikhfaDataStore.edit {
            it[KEY_SELECTED_RECITER] = reciter.id
            it.remove(KEY_ACTIVE_STUDY_PROFILE)
        }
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

    internal companion object {
        val KEY_ARABIC_FONT_SP = floatPreferencesKey("arabic_font_sp")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_COLOR_PALETTE = stringPreferencesKey("color_palette")
        private val KEY_GLASS_ENABLED = booleanPreferencesKey("glass_enabled")
        val KEY_ARABIC_FONT_OPTION = stringPreferencesKey("arabic_font_option")
        val KEY_SCRIPT_STYLE = stringPreferencesKey("script_style")
        val KEY_READING_SURFACE = stringPreferencesKey("reading_surface")
        val KEY_MUSHAF_DISPLAY_STYLE = stringPreferencesKey("mushaf_display_style")
        val KEY_LINE_HEIGHT = floatPreferencesKey("arabic_line_height")
        val KEY_TRANSLATION_FONT_SP = floatPreferencesKey("translation_font_sp")
        val KEY_WORD_SPACING_DP = floatPreferencesKey("word_spacing_dp")
        val KEY_READER_LAYOUT = stringPreferencesKey("reader_layout_mode")
        val KEY_AYAH_NUMBER_STYLE = stringPreferencesKey("ayah_number_style")
        val KEY_TAJWEED_COLORS = booleanPreferencesKey("tajweed_colors_enabled")
        val KEY_TAJWEED_MADD = booleanPreferencesKey("tajweed_madd_enabled")
        val KEY_TAJWEED_GHUNNAH = booleanPreferencesKey("tajweed_ghunnah_enabled")
        val KEY_TAJWEED_QALQALAH = booleanPreferencesKey("tajweed_qalqalah_enabled")
        val KEY_TAJWEED_IKHFA = booleanPreferencesKey("tajweed_ikhfa_enabled")
        val KEY_TAJWEED_IDGHAM = booleanPreferencesKey("tajweed_idgham_enabled")
        val KEY_MUTASHABIHAT_ALERTS = booleanPreferencesKey("mutashabihat_alerts_enabled")
        val KEY_SHOW_FOOTNOTES = booleanPreferencesKey("show_footnotes")
        val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val KEY_CONCEALMENT_STYLE = stringPreferencesKey("concealment_style")
        val KEY_ALIGNER_STRICTNESS = stringPreferencesKey("aligner_strictness")
        val KEY_HESITATION_SEC = intPreferencesKey("hesitation_threshold_sec")
        val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
        val KEY_MISTAKE_FEEDBACK_STYLE = stringPreferencesKey("mistake_feedback_style")
        val KEY_RECITE_AUTO_SCROLL = booleanPreferencesKey("recite_auto_scroll_enabled")
        val KEY_HANDS_FREE_WHISPER = booleanPreferencesKey("hands_free_whisper_enabled")
        val KEY_RECOGNITION_ENGINE = stringPreferencesKey("recognition_engine_mode")
        val KEY_PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val KEY_PAUSE_REPEAT_FACTOR = floatPreferencesKey("pause_to_repeat_factor")
        val KEY_AUDIO_DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("audio_download_wifi_only")
        val KEY_ACTIVE_STUDY_PROFILE = stringPreferencesKey("active_study_profile")
        val KEY_DAILY_GOAL_TYPE = stringPreferencesKey("daily_goal_type")
        val KEY_DAILY_GOAL_TARGET = intPreferencesKey("daily_goal_target")
        val KEY_STREAK_SHIELD_EPOCH_DAY = longPreferencesKey("streak_shield_epoch_day")
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_BOOKMARK_SURAH = intPreferencesKey("bookmark_surah")
        val KEY_BOOKMARK_AYAH = intPreferencesKey("bookmark_ayah")
        val KEY_BOOKMARK_UPDATED_AT = longPreferencesKey("bookmark_updated_at")
        val KEY_SAVED_BOOKMARKS = stringPreferencesKey("saved_quran_bookmarks")
        val KEY_TRANSLATION_KEY = stringPreferencesKey("selected_translation_key")
        val KEY_SHOW_LATIN_TRANSLITERATION = booleanPreferencesKey("show_latin_transliteration")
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

        private fun readCurrentBookmarks(prefs: Preferences): List<ReadingBookmark> {
            return if (prefs.contains(KEY_SAVED_BOOKMARKS)) {
                parseSavedBookmarks(prefs[KEY_SAVED_BOOKMARKS].orEmpty())
            } else {
                val s = prefs[KEY_BOOKMARK_SURAH]
                val a = prefs[KEY_BOOKMARK_AYAH]
                if (s != null && a != null && s in 1..114 && a >= 1) {
                    listOf(ReadingBookmark(s, a, prefs[KEY_BOOKMARK_UPDATED_AT] ?: 0L))
                } else {
                    emptyList()
                }
            }
        }

        internal fun writeLastRead(prefs: MutablePreferences, surahNumber: Int, ayahNumber: Int, nowMillis: Long) {
            // Without a saved list, the last-read position doubles as the one legacy bookmark:
            // freeze that list first so moving the position doesn't replace or invent bookmarks.
            if (!prefs.contains(KEY_SAVED_BOOKMARKS)) {
                prefs[KEY_SAVED_BOOKMARKS] = encodeSavedBookmarks(readCurrentBookmarks(prefs))
            }
            prefs[KEY_BOOKMARK_SURAH] = surahNumber
            prefs[KEY_BOOKMARK_AYAH] = ayahNumber
            prefs[KEY_BOOKMARK_UPDATED_AT] = nowMillis
        }

        internal fun parseSavedBookmarks(raw: String): List<ReadingBookmark> {
            if (raw.isBlank()) return emptyList()
            val seen = LinkedHashSet<Pair<Int, Int>>()
            val parsed = mutableListOf<ReadingBookmark>()
            raw.split("|").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size >= 2) {
                    val surah = parts[0].toIntOrNull()
                    val ayah = parts[1].toIntOrNull()
                    val ts = parts.getOrNull(2)?.toLongOrNull() ?: 0L
                    if (surah != null && ayah != null && surah in 1..114 && ayah >= 1 && seen.add(surah to ayah)) {
                        parsed.add(ReadingBookmark(surahNumber = surah, ayahNumber = ayah, updatedAtMillis = ts))
                    }
                }
            }
            return parsed.sortedByDescending { it.updatedAtMillis }
        }

        internal fun encodeSavedBookmarks(bookmarks: List<ReadingBookmark>): String {
            return bookmarks
                .distinctBy { it.surahNumber to it.ayahNumber }
                .sortedByDescending { it.updatedAtMillis }
                .joinToString("|") { "${it.surahNumber}:${it.ayahNumber}:${it.updatedAtMillis}" }
        }
    }
}
