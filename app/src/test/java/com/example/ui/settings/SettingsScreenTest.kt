package com.example.ui.settings

import com.example.ui.ProvideGlass
import com.example.ui.glass.GlassTier
import com.example.ui.glass.rememberGlassTier
import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.example.IkhfaAppGraph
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
import com.example.data.ReciterStorageStat
import com.example.data.RecognitionEngineMode
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.data.TranslationMeta
import com.example.data.TranslationUpdateResult
import com.example.ui.BackupOperationState
import com.example.ui.PreferencesViewModel
import com.example.ui.components.SettingsHubTab
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.theme.IkhfaTheme
import com.example.update.AppUpdateUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class SettingsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    /** Every callback the screen made, in order, as "name value". */
    private val calls = mutableListOf<String>()
    private val launched = mutableListOf<Any?>()
    private var permissionAnswer = true

    private var prefs by mutableStateOf(ReaderPreferences())
    private var tab by mutableStateOf(SettingsHubTab.STYLE_PROFILES)
    private var updateState by mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Idle)
    private var backup by mutableStateOf<BackupOperationState>(BackupOperationState.Idle)
    private var download by mutableStateOf(BatchAudioDownloadState())
    private var translations by mutableStateOf(listOf(meta("en_test", "Test English")))
    private var updateResult by mutableStateOf<TranslationUpdateResult?>(null)
    private var viewModel: PreferencesViewModel? = null

    private fun meta(key: String, title: String) =
        TranslationMeta(key, "en", title, "Publisher", "1.0", 0L, "About it")

    private val surahs = listOf(
        SurahInfo(1, "الفاتحة", "Al-Faatiha", "The Opening", "Pembukaan", 7, RevelationType.MECCAN, null, listOf(1), emptyMap()),
        SurahInfo(67, "الملك", "Al-Mulk", "The Sovereignty", "Kerajaan", 30, RevelationType.MECCAN, null, listOf(29), emptyMap())
    )

    private val registry = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                launched += input
                if (input == Manifest.permission.POST_NOTIFICATIONS) dispatchResult(requestCode, permissionAnswer)
            }
        }
    }

    private fun log(entry: String) { calls += entry }

    private fun show(start: SettingsHubTab = SettingsHubTab.STYLE_PROFILES) {
        tab = start
        rule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registry) {
                IkhfaTheme {
                    ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                        val vm = viewModel
                        SettingsScreen(
                            preferences = prefs,
                            availableTranslations = translations,
                            isCheckingUpdates = false,
                            lastUpdateResult = updateResult,
                            appUpdateState = updateState,
                            backupState = backup,
                            audioDownloadState = download,
                            surahs = surahs,
                            onThemeModeChange = { log("theme $it"); vm?.setThemeMode(it) },
                            onColorPaletteChange = { log("palette $it"); vm?.setColorPalette(it) },
                            onGlassEnabledChange = { log("glass $it"); vm?.setGlassEnabled(it) },
                            onConcealmentStyleChange = { log("conceal $it"); vm?.setConcealmentStyle(it) },
                            onAlignerStrictnessChange = { log("strictness $it"); vm?.setAlignerStrictness(it) },
                            onHesitationThresholdChange = { log("hesitation $it"); vm?.setHesitationThresholdSeconds(it) },
                            onMistakeFeedbackStyleChange = { log("feedback $it"); vm?.setMistakeFeedbackStyle(it) },
                            onReciteAutoScrollChange = { log("autoscroll $it"); vm?.setReciteAutoScrollEnabled(it) },
                            onHandsFreeWhisperChange = { log("whisper $it"); vm?.setHandsFreeWhisperEnabled(it) },
                            onRecognitionEngineModeChange = { log("engine $it"); vm?.setRecognitionEngineMode(it) },
                            onPlaybackSpeedChange = { log("speed $it"); vm?.setPlaybackSpeed(it) },
                            onPauseToRepeatFactorChange = { log("gap $it"); vm?.setPauseToRepeatFactor(it) },
                            onLanguageChange = { log("language $it"); vm?.setLanguage(it) },
                            onTranslationChange = { log("translation $it") },
                            onCheckTranslationUpdates = { log("checkTranslations") },
                            onAutoUpdateEnabledChange = { log("autoUpdate $it") },
                            onAutoUpdateWifiOnlyChange = { log("autoUpdateWifi $it") },
                            onCheckAppUpdates = { log("checkApp") },
                            onStartAppUpdate = { log("startUpdate") },
                            onCompleteAppUpdate = { log("completeUpdate") },
                            onOpenPlayStore = { log("openStore") },
                            onReciterChange = { log("reciter $it") },
                            onAudioDownloadWifiOnlyChange = { log("audioWifi $it") },
                            onDownloadWholeQuran = { log("whole $it") },
                            onDownloadJuz = { r, j -> log("juz $r $j") },
                            onDownloadSurah = { r, s, n -> log("surah $r $s $n") },
                            onPauseAudioDownload = { log("pause") },
                            onResumeAudioDownload = { log("resume") },
                            onCancelAudioDownload = { log("cancel") },
                            onClearReciterCache = { log("clearReciter $it") },
                            onClearSurahCache = { r, s -> log("clearSurah $r $s") },
                            onQuerySurahStorage = { _, s -> if (s == 1) 7 to 2048L else 0 to 0L },
                            onRefreshAudioStorage = { log("refreshStorage") },
                            onDefaultHideModeChange = { log("hideMode $it"); vm?.setDefaultHideMode(it) },
                            onDailyReminderChange = { e, h, m -> log("reminder $e $h $m") },
                            onExportBackup = { log("export") },
                            onImportBackup = { log("import") },
                            onOpenAboutApp = { log("about") },
                            activeTab = tab,
                            onSelectTab = { log("tab $it"); tab = it },
                            onOpenDisplaySettings = { log("display") },
                            onNavigateBack = { log("back") }
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun scrollTo(tag: String) {
        rule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag(tag))
        // Bring the control itself into view, not only the block that holds it.
        rule.onNodeWithTag(tag).performScrollTo()
    }

    private fun tap(tag: String) {
        scrollTo(tag)
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    private fun tapInSheet(tag: String) {
        rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun assertCall(tag: String, expected: String) {
        calls.clear()
        tap(tag)
        assertEquals(tag, listOf(expected), calls)
    }

    @Test
    fun lookControlsCallTheirOwnCallbackWithTheSameValue() {
        show()
        rule.onNodeWithTag("theme_opt_light").assertDoesNotExist()
        tap("settings_accordion_theme")
        listOf(
            "theme_opt_light" to "theme LIGHT",
            "theme_opt_dark" to "theme DARK",
            "theme_opt_system" to "theme SYSTEM",
            "settings_glass_switch" to "glass false"
        ).forEach { (tag, expected) -> assertCall(tag, expected) }
        tap("settings_accordion_language")
        listOf(
            "language_opt_in" to "language INDONESIAN",
            "language_opt_en" to "language ENGLISH"
        ).forEach { (tag, expected) -> assertCall(tag, expected) }
        assertCall("settings_open_display_sheet_card", "display")
        tap("settings_accordion_palette")
        AppColorPalette.entries.forEach { assertCall("palette_opt_${it.key}", "palette $it") }
        calls.clear()
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf("back"), calls)
    }

    @Test
    fun recitingControlsCallTheirOwnCallbackWithTheSameValue() {
        show(SettingsHubTab.RECITATION)
        rule.onNodeWithTag("hide_mode_opt_${HideMode.SHOW_ALL.key}").assertDoesNotExist()
        tap("settings_accordion_hide_mode")
        HideMode.entries.forEach { assertCall("hide_mode_opt_${it.key}", "hideMode $it") }
        tap("settings_accordion_concealment")
        ConcealmentStyle.entries.forEach { assertCall("conceal_opt_${it.key}", "conceal $it") }
        tap("settings_accordion_strictness")
        AlignerStrictness.entries.forEach { assertCall("strictness_opt_${it.key}", "strictness $it") }
        tap("settings_accordion_feedback")
        MistakeFeedbackStyle.entries.forEach { assertCall("mistake_feedback_${it.key}", "feedback $it") }
        val seconds = ReaderPreferences.DEFAULT_HESITATION_SEC
        tap("settings_accordion_hint_pause")
        assertCall("settings_hint_plus", "hesitation ${seconds + 1}")
        assertCall("settings_hint_minus", "hesitation ${seconds - 1}")
        calls.clear()
        scrollTo("settings_hint_slider")
        rule.onNodeWithTag("settings_hint_slider").performSemanticsAction(SemanticsActions.SetProgress) { it(6f) }
        rule.waitForIdle()
        assertTrue(calls.contains("hesitation 6"))
        assertCall("settings_recite_autoscroll_switch", "autoscroll ${!prefs.reciteAutoScrollEnabled}")
        assertCall("settings_whisper_switch", "whisper ${!prefs.handsFreeWhisperEnabled}")
        tap("settings_accordion_engine")
        assertCall("engine_opt_offline", "engine ON_DEVICE_OFFLINE")
        assertCall("engine_opt_gemini", "engine GEMINI_CLOUD")
    }

    @Test
    fun audioControlsCallTheirOwnCallbackWithTheSameValue() {
        Shadows.shadowOf(ctx as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val reciter = prefs.selectedReciter
        show(SettingsHubTab.OFFLINE_AUDIO)
        assertTrue(calls.contains("refreshStorage"))
        rule.onNodeWithTag("audio_mgr_wifi_only_switch").assertDoesNotExist()
        tap("settings_accordion_storage")
        assertCall("audio_mgr_wifi_only_switch", "audioWifi ${!prefs.audioDownloadWifiOnly}")
        tap("settings_accordion_downloads")
        assertCall("audio_mgr_download_whole_quran_btn", "whole $reciter")
        tap("settings_accordion_speed")
        listOf(0.75f, 0.9f, 1.0f, 1.25f, 1.5f).forEach { assertCall("speed_opt_$it", "speed $it") }
        tap("settings_accordion_gap")
        listOf(0f, 0.5f, 1.0f, 1.5f).forEach { assertCall("pause_opt_$it", "gap $it") }

        tap("settings_accordion_downloads")
        // Juz picker
        tap("audio_mgr_download_by_juz_btn")
        calls.clear()
        rule.onNodeWithTag("audio_mgr_juz_30").performScrollTo()
        tapInSheet("audio_mgr_juz_30")
        assertEquals(listOf("juz $reciter 30"), calls)

        // Surah picker: search, download one
        tap("audio_mgr_manage_by_surah_btn")
        rule.onNode(hasSetTextAction()).performTextInput("Mulk")
        rule.onNodeWithTag("clear_surah_cache_1").assertDoesNotExist()
        calls.clear()
        tapInSheet("download_surah_67")
        assertEquals(listOf("surah $reciter 67 30"), calls)

        // Reciter sheet
        tap("settings_reciter_row")
        rule.onNodeWithTag("settings_reciter_list").performScrollToNode(hasTestTag("reciter_opt_${reciter.id}"))
        rule.onNodeWithTag("reciter_opt_${reciter.id}").assertIsSelected()
        val other = ReciterOption.entries.first { it != reciter }
        rule.onNodeWithTag("settings_reciter_list").performScrollToNode(hasTestTag("reciter_opt_${other.id}"))
        calls.clear()
        tapInSheet("reciter_opt_${other.id}")
        assertEquals(listOf("reciter $other"), calls)
        rule.onNodeWithTag("settings_reciter_list").assertDoesNotExist()
    }

    @Test
    fun activeDownloadCanBePausedResumedAndCancelled() {
        download = BatchAudioDownloadState(isRunning = true, reciter = ReciterOption.ALAFASY, scopeLabel = "Juz 30", completedAyat = 3, totalAyat = 10)
        show(SettingsHubTab.OFFLINE_AUDIO)
        rule.onNodeWithText("Downloading · 3/10 ayat").assertIsDisplayed()
        assertCall("audio_mgr_pause_resume_btn", "pause")
        assertCall("audio_mgr_cancel_btn", "cancel")
        download = download.copy(isPaused = true)
        rule.waitForIdle()
        assertCall("audio_mgr_pause_resume_btn", "resume")
        download = download.copy(isPaused = false, isWaitingForWifi = true)
        rule.waitForIdle()
        rule.onNodeWithText(ctx.getString(R.string.audio_mgr_waiting_wifi)).assertExists()
    }

    @Test
    fun clearingCacheNeedsTheConfirm() {
        val reciter = prefs.selectedReciter
        download = BatchAudioDownloadState(storageStats = mapOf(reciter to ReciterStorageStat(reciter, 12, 4096L)))
        show(SettingsHubTab.OFFLINE_AUDIO)
        tap("settings_accordion_downloads")
        calls.clear()

        tap("clear_reciter_cache_${reciter.id}")
        assertTrue(calls.isEmpty())
        rule.onNodeWithText("Cancel").performClick()
        assertTrue(calls.isEmpty())

        tap("clear_reciter_cache_${reciter.id}")
        rule.onNodeWithText("Clear cache").performClick()
        assertEquals(listOf("clearReciter $reciter"), calls)

        calls.clear()
        tap("audio_mgr_manage_by_surah_btn")
        tapInSheet("clear_surah_cache_1")
        assertTrue(calls.isEmpty())
        rule.onNodeWithText("Clear cache").performClick()
        assertEquals(listOf("clearSurah $reciter 1"), calls)
    }

    @Test
    fun appControlsCallTheirOwnCallbackWithTheSameValue() {
        Shadows.shadowOf(ctx as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        prefs = ReaderPreferences(selectedTranslationKey = "en_test", dailyReminderEnabled = false)
        show(SettingsHubTab.SYSTEM)
        rule.onNodeWithTag("translation_opt_off").assertDoesNotExist()
        tap("settings_accordion_translation")
        assertCall("translation_opt_off", "translation ${com.example.data.TranslationKeys.OFF}")
        assertCall("translation_opt_en_test", "translation en_test")
        assertCall("settings_check_updates_btn", "checkTranslations")
        assertCall("settings_about_app_btn", "about")
        tap("settings_accordion_reminder")
        assertCall("daily_reminder_switch", "reminder true ${prefs.dailyReminderHour} ${prefs.dailyReminderMinute}")
        tap("settings_accordion_updates")
        assertCall("settings_auto_update_switch", "autoUpdate ${!prefs.autoUpdateEnabled}")
        assertCall("settings_check_app_update_btn", "checkApp")

        prefs = prefs.copy(dailyReminderEnabled = true, autoUpdateEnabled = true)
        rule.waitForIdle()
        assertCall("settings_auto_update_wifi_switch", "autoUpdateWifi ${!prefs.autoUpdateWifiOnly}")

        listOf(
            AppUpdateUiState.UpdateAvailable(9, true, null) to ("settings_download_update_btn" to "startUpdate"),
            AppUpdateUiState.DownloadedReadyToInstall to ("settings_install_update_btn" to "completeUpdate"),
            AppUpdateUiState.StoreUnavailable("1.0", 1, 0L) to ("settings_open_play_store_btn" to "openStore")
        ).forEach { (state, action) ->
            updateState = state
            rule.waitForIdle()
            assertCall(action.first, action.second)
        }

        tap("settings_accordion_reminder")
        listOf(5 to 30, 7 to 0, 13 to 0, 19 to 30, 21 to 0).forEach { (h, m) ->
            assertCall("reminder_opt_${h}_$m", "reminder true $h $m")
        }

        tap("settings_accordion_backup")
        launched.clear()
        tap("settings_export_backup_btn")
        tap("settings_import_backup_btn")
        assertEquals("ikhfa_backup.json", launched[0])
        assertEquals(listOf("application/json", "text/*"), (launched[1] as Array<*>).toList())

        tap("settings_accordion_translation")
        tap("settings_about_translation_btn")
        // The button has the same words, so look for the sheet's heading.
        rule.onNode(hasText(ctx.getString(R.string.about_translation_title)) and isHeading()).assertIsDisplayed()
    }

    @Test
    fun deniedReminderPermissionSaysWhatToDoAndLeavesItOff() {
        permissionAnswer = false
        show(SettingsHubTab.SYSTEM)
        tap("settings_accordion_reminder")
        calls.clear()
        tap("daily_reminder_switch")
        assertTrue(calls.isEmpty())
        rule.onNodeWithText(ctx.getString(R.string.settings_reminder_permission_denied)).assertExists()
    }

    @Test
    fun longTranslationListOpensInASheet() {
        translations = (1..7).map { meta("t$it", "Translation $it") }
        prefs = ReaderPreferences(selectedTranslationKey = "t2")
        show(SettingsHubTab.SYSTEM)
        tap("settings_accordion_translation")
        rule.onNodeWithTag("translation_opt_t2").assertDoesNotExist()
        tap("settings_translation_row")
        rule.onNodeWithTag("translation_opt_t2").assertIsSelected()
        calls.clear()
        tapInSheet("translation_opt_t7")
        assertEquals(listOf("translation t7"), calls)
    }

    @Test
    fun updateAndBackupStatusesAreSaidInWords() {
        show(SettingsHubTab.SYSTEM)
        tap("settings_accordion_updates")
        listOf(
            AppUpdateUiState.Checking to ctx.getString(R.string.update_status_checking),
            AppUpdateUiState.UpToDate("2.0", 2, 0L) to ctx.getString(R.string.update_status_up_to_date, "2.0"),
            AppUpdateUiState.Downloading(5L, 10L) to ctx.getString(R.string.update_banner_downloading_title, 50),
            AppUpdateUiState.Installing to ctx.getString(R.string.update_banner_installing_desc),
            AppUpdateUiState.Error("offline") to ctx.getString(R.string.update_status_error, "offline")
        ).forEach { (state, text) ->
            updateState = state
            rule.waitForIdle()
            rule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_check_app_update_btn"))
            rule.onNodeWithText(text).assertExists()
        }
        tap("settings_accordion_backup")
        backup = BackupOperationState.Failed("disk full")
        rule.waitForIdle()
        rule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_export_backup_btn"))
        rule.onNodeWithText(ctx.getString(R.string.backup_failed, "disk full")).assertExists()
    }

    @Test
    fun tabsSelectAndSwipeAndOnlyAudioRefreshesStorage() {
        show()
        rule.onNodeWithTag("settings_tab_look").assertIsSelected()
        calls.clear()
        rule.onNodeWithTag("settings_tab_reciting").performClick()
        rule.waitForIdle()
        assertEquals(listOf("tab RECITATION"), calls)
        rule.onNodeWithTag("settings_tab_reciting").assertIsSelected()
        rule.onNodeWithTag("settings_tab_look").assertIsNotSelected()
        rule.onNodeWithText(ctx.getString(R.string.settings_cat_recitation)).assertIsDisplayed()
        // The Audio page is composed beside this one, but has not been opened.
        assertTrue("refreshStorage" !in calls)

        calls.clear()
        rule.onNodeWithTag("settings_list").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(listOf("tab OFFLINE_AUDIO", "refreshStorage"), calls)
        assertEquals(1, rule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().size)
    }

    @Test
    fun selectedChoicesAreSpokenAndBigEnough() {
        prefs = ReaderPreferences(themeMode = AppThemeMode.DARK, colorPalette = AppColorPalette.JADE_PEARL, language = AppLanguage.ENGLISH)
        show()
        rule.onNodeWithText(ctx.getString(R.string.palette_jade_pearl)).assertExists()
        tap("settings_accordion_theme")
        rule.onNodeWithTag("theme_opt_dark").assertIsSelected()
        rule.onNodeWithTag("theme_opt_light").assertIsNotSelected()
        tap("settings_accordion_palette")
        scrollTo("palette_opt_jade_pearl")
        rule.onNodeWithTag("palette_opt_jade_pearl").assertIsSelected()
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        rule.onNodeWithContentDescription(ctx.getString(R.string.palette_jade_pearl)).assertExists()
        tap("settings_accordion_language")
        scrollTo("language_opt_en")
        rule.onNodeWithTag("language_opt_en").assertIsSelected()
    }

    @Test
    fun glassIsOnByDefaultAndSwitchingItOffMakesTheAppSolid() {
        prefs = ReaderPreferences()
        assertTrue(prefs.glassEnabled)
        var tier: GlassTier? = null
        rule.setContent { ProvideGlass(prefs) { tier = rememberGlassTier() } }
        rule.waitForIdle()
        assertEquals(GlassTier.LENS, tier)
        prefs = prefs.copy(glassEnabled = false)
        rule.waitForIdle()
        assertEquals(GlassTier.SOLID, tier)
    }

    /** The same stored key and value as before, through the same view model calls the route makes. */
    @Test
    fun choicesAreStoredUnderTheSameKeys() {
        val graph = IkhfaAppGraph.get(ctx)
        viewModel = PreferencesViewModel(ctx, graph.preferencesRepository, graph.translationRepository, graph.memorizationRepository)
        val method = Class.forName("com.example.data.UserPreferencesRepositoryKt")
            .getDeclaredMethod("getIkhfaDataStore", Context::class.java)
            .apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val store = method.invoke(null, ctx) as DataStore<Preferences>
        fun stored(key: String, value: Any) {
            fun read() = runBlocking { store.data.first().asMap().entries.firstOrNull { it.key.name == key }?.value }
            runCatching {
                rule.waitUntil(5_000) {
                    org.robolectric.shadows.ShadowLooper.idleMainLooper()
                    read() == value
                }
            }
            assertEquals(key, value, read())
        }
        prefs = ReaderPreferences()
        show()

        tap("settings_accordion_theme")
        tap("theme_opt_dark"); stored("theme_mode", "dark")
        tap("settings_glass_switch"); stored("glass_enabled", false)
        tap("settings_accordion_palette")
        tap("palette_opt_obsidian_gold"); stored("color_palette", "obsidian_gold")
        tap("settings_accordion_language")
        tap("language_opt_in"); stored("app_language", "in")

        tab = SettingsHubTab.RECITATION
        rule.waitForIdle()
        tap("settings_accordion_hide_mode")
        tap("hide_mode_opt_smart_fade"); stored("default_hide_mode", "smart_fade")
        tap("settings_accordion_concealment")
        tap("conceal_opt_ghost"); stored("concealment_style", "ghost")
        tap("settings_accordion_strictness")
        tap("strictness_opt_strict"); stored("aligner_strictness", "strict")
        tap("settings_accordion_hint_pause")
        tap("settings_hint_plus"); stored("hesitation_threshold_sec", ReaderPreferences.DEFAULT_HESITATION_SEC + 1)
        tap("settings_accordion_feedback")
        tap("mistake_feedback_soft_tone"); stored("mistake_feedback_style", MistakeFeedbackStyle.SOFT_TONE.key)
        tap("settings_recite_autoscroll_switch"); stored("recite_auto_scroll_enabled", false)
        tap("settings_whisper_switch"); stored("hands_free_whisper_enabled", true)
        tap("settings_accordion_engine")
        tap("engine_opt_offline"); stored("recognition_engine_mode", RecognitionEngineMode.ON_DEVICE_OFFLINE.key)

        tab = SettingsHubTab.OFFLINE_AUDIO
        rule.waitForIdle()
        tap("settings_accordion_speed")
        tap("speed_opt_1.25"); stored("playback_speed", 1.25f)
        tap("settings_accordion_gap")
        tap("pause_opt_1.5"); stored("pause_to_repeat_factor", 1.5f)
    }
}
