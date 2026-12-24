package com.example.ui.shell

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.IkhfaAppGraph
import com.example.R
import com.example.data.AppLanguage
import com.example.data.AudioPlaybackState
import com.example.data.BatchAudioDownloadState
import com.example.data.DataStoreUserPreferencesRepository
import com.example.data.ReaderPreferences
import com.example.recognition.OnDeviceRecognitionEngine
import com.example.ui.BackupOperationState
import com.example.ui.IkhfaApp
import com.example.ui.LocalBottomDockClearance
import com.example.ui.PreferencesViewModel
import com.example.ui.components.HadithHubTab
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.MemorizationHubTab
import com.example.ui.components.PracticeHubTab
import com.example.ui.components.SettingsHubTab
import com.example.ui.components.rememberGlassTunerState
import com.example.ui.home.JuzStrength
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.theme.IkhfaTheme
import com.example.update.AppUpdateUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.compose.ui.unit.dp

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class AppShellTest {

    @get:Rule
    val rule = createComposeRule()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun str(id: Int): String = ctx.getString(id)

    private fun assertNoDockOrRail() {
        rule.onNodeWithTag("floating_bottom_nav_dock").assertDoesNotExist()
        rule.onNodeWithTag("contextual_navigation_rail").assertDoesNotExist()
    }

    private fun waitForTag(tag: String, timeoutMs: Long = 5_000) {
        rule.waitUntil(timeoutMs) {
            rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForText(text: String, timeoutMs: Long = 5_000) {
        rule.waitUntil(timeoutMs) {
            rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private class Harness(
        val quranQueue: MutableState<Boolean> = mutableStateOf(false),
        val memTab: MutableState<MemorizationHubTab> = mutableStateOf(MemorizationHubTab.TODAY),
        val practiceTab: MutableState<PracticeHubTab> = mutableStateOf(PracticeHubTab.RECITE_STUDIO),
        val hadithTab: MutableState<HadithHubTab> = mutableStateOf(HadithHubTab.LIBRARY),
        val settingsTab: MutableState<SettingsHubTab> = mutableStateOf(SettingsHubTab.STYLE_PROFILES)
    ) {
        lateinit var nav: NavHostController
    }

    @Composable
    private fun ShellHost(startRoute: String, harness: Harness) {
        val context = ctx
        val graph = remember(context) { IkhfaAppGraph.get(context) }
        val prefsVm: PreferencesViewModel = viewModel(
            factory = remember(context, graph) {
                PreferencesViewModel.Factory(
                    appContext = context,
                    preferencesRepository = graph.preferencesRepository,
                    translationRepository = graph.translationRepository,
                    memorizationRepository = graph.memorizationRepository
                )
            }
        )
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) {}
        val navController = rememberNavController()
        harness.nav = navController
        val allSurahsState = remember { mutableStateOf(emptyList<com.example.data.SurahInfo>()) }
        LaunchedEffect(graph.quranRepository) {
            allSurahsState.value = runCatching { graph.quranRepository.getSurahs() }.getOrDefault(emptyList())
        }
        val surahByNumberState = remember(allSurahsState.value) {
            mutableStateOf(allSurahsState.value.associateBy { it.number })
        }
        val prefsState = remember {
            mutableStateOf(ReaderPreferences(onboardingCompleted = true, language = AppLanguage.ENGLISH))
        }
        val shell = remember(navController, context) {
            AppShell(
                navController = navController,
                appContext = context,
                quranRepository = graph.quranRepository,
                madinahLineLayoutRepository = graph.madinahLineLayoutRepository,
                translationRepository = graph.translationRepository,
                latinTransliterationRepository = graph.latinTransliterationRepository,
                hadithRepository = graph.hadithRepository,
                hadithBooksRepository = graph.hadithBooksRepository,
                tafsirRepository = graph.tafsirRepository,
                memorizationRepository = graph.memorizationRepository,
                mutashabihatRepository = graph.mutashabihatRepository,
                preferencesRepository = graph.preferencesRepository,
                preferencesViewModel = prefsVm,
                audioPlayer = graph.audioPlayer,
                audioDownloadManager = graph.audioDownloadManager,
                tajweedCoachEngine = graph.tajweedCoachEngine,
                appUpdateController = graph.appUpdateController,
                recognitionEngineFactory = { OnDeviceRecognitionEngine(context, preferOffline = true) },
                playUpdateLauncher = launcher,
                preferences = prefsState,
                availableTranslations = mutableStateOf(emptyList()),
                isCheckingUpdates = mutableStateOf(false),
                lastUpdateResult = mutableStateOf(null),
                appUpdateState = mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Idle),
                backupState = mutableStateOf<BackupOperationState>(BackupOperationState.Idle),
                audioDownloadState = mutableStateOf(BatchAudioDownloadState()),
                audioPlayerState = mutableStateOf(AudioPlaybackState()),
                allSurahs = allSurahsState,
                surahByNumber = surahByNumberState,
                dueReviewQueue = mutableStateOf(emptyList()),
                effectiveStreakDays = mutableStateOf(0),
                offlineHadithCount = mutableStateOf(0),
                homeJuzStrengths = mutableStateOf(List(30) { JuzStrength.UNTOUCHED }),
                quranQueueSelectMode = harness.quranQueue,
                memorizationTab = harness.memTab,
                practiceTab = harness.practiceTab,
                hadithTab = harness.hadithTab,
                settingsTab = harness.settingsTab,
                showAppearanceSheet = mutableStateOf(false),
                showAboutDialog = mutableStateOf(false),
                navigateBack = { navController.popBackStack() },
                navigateBackToHome = { navController.popBackStack(IkhfaRoutes.ROUTE_HOME, false) }
            )
        }
        IkhfaTheme {
            ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                CompositionLocalProvider(
                    LocalBottomDockClearance provides 16.dp,
                    LocalGlassTunerState provides rememberGlassTunerState()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = startRoute,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        homeRoute(shell)
                        quranRoutes(shell)
                        readerRoutes(shell)
                        practiceRoutes(shell)
                        hadithRoutes(shell)
                        settingsRoutes(shell)
                    }
                }
            }
        }
    }

    @Test
    fun everyMemorizationTabStateReachesItsScreen() {
        val harness = Harness()
        rule.setContent { ShellHost(IkhfaRoutes.ROUTE_REVIEW, harness) }

        val expectedTags = mapOf(
            MemorizationHubTab.TODAY to "daily_goal_shield_card",
            MemorizationHubTab.PLANS to "add_pace_plan_btn",
            MemorizationHubTab.WEAK_SPOTS to "memorization_screen_list",
            MemorizationHubTab.MASTERY_MAP to "mastery_map_list"
        )
        MemorizationHubTab.entries.forEach { tab ->
            rule.runOnUiThread { harness.memTab.value = tab }
            waitForTag(expectedTags.getValue(tab))
            rule.onNodeWithTag(expectedTags.getValue(tab)).assertIsDisplayed()
            assertNoDockOrRail()
        }
    }

    @Test
    fun everyPracticeTabStateReachesItsScreen() {
        val harness = Harness()
        rule.setContent { ShellHost(IkhfaRoutes.ROUTE_PRACTICE, harness) }

        val expectedTags = mapOf(
            PracticeHubTab.RECITE_STUDIO to "practice_start_recite_btn",
            PracticeHubTab.COMMUTE_MODE to "practice_start_commute_btn",
            PracticeHubTab.SALAH_PREP to "add_salah_preset_btn"
        )
        PracticeHubTab.entries.forEach { tab ->
            rule.runOnUiThread { harness.practiceTab.value = tab }
            waitForTag(expectedTags.getValue(tab))
            rule.onNodeWithTag(expectedTags.getValue(tab)).assertIsDisplayed()
            assertNoDockOrRail()
        }
    }

    @Test
    fun everyHadithTabStateReachesItsScreen() {
        val harness = Harness()
        rule.setContent { ShellHost(IkhfaRoutes.ROUTE_HADITH, harness) }

        rule.runOnUiThread { harness.hadithTab.value = HadithHubTab.LIBRARY }
        waitForText(str(R.string.hadith_category_starter))
        // The Essentials tab carries the same word, so look for the heading in the list.
        val essentialsHeading = hasText(str(R.string.hadith_category_starter)) and hasAnyAncestor(hasTestTag("hadith_list"))
        rule.onNode(essentialsHeading).assertIsDisplayed()
        assertNoDockOrRail()

        rule.runOnUiThread { harness.hadithTab.value = HadithHubTab.BOOKS }
        waitForTag("hadithbook_row_bukhari")
        rule.onNodeWithTag("hadithbook_row_bukhari").assertIsDisplayed()
        assertNoDockOrRail()

        rule.runOnUiThread { harness.hadithTab.value = HadithHubTab.TOPICS }
        waitForTag("hadith_topics_list")
        rule.onNodeWithTag("hadith_topics_list").assertIsDisplayed()
        assertNoDockOrRail()

        rule.runOnUiThread { harness.hadithTab.value = HadithHubTab.SAVED }
        rule.waitUntil(5_000) {
            rule.onAllNodes(essentialsHeading).fetchSemanticsNodes().isEmpty()
        }
        rule.onNodeWithContentDescription("Back").assertIsDisplayed()
        assertNoDockOrRail()
    }

    @Test
    fun everySettingsTabStateReachesBothSettingsRoutes() {
        val harness = Harness()
        rule.setContent { ShellHost(IkhfaRoutes.ROUTE_SETTINGS, harness) }

        val expected = mapOf(
            SettingsHubTab.STYLE_PROFILES to str(R.string.settings_cat_appearance),
            SettingsHubTab.RECITATION to str(R.string.settings_cat_recitation),
            SettingsHubTab.OFFLINE_AUDIO to str(R.string.settings_cat_audio),
            SettingsHubTab.SYSTEM to str(R.string.settings_cat_system)
        )
        SettingsHubTab.entries.forEach { tab ->
            rule.runOnUiThread { harness.settingsTab.value = tab }
            waitForText(expected.getValue(tab))
            rule.onAllNodesWithText(expected.getValue(tab)).onFirst().assertIsDisplayed()
            assertNoDockOrRail()
        }

        rule.runOnUiThread {
            harness.settingsTab.value = SettingsHubTab.SYSTEM
            harness.nav.navigate(IkhfaRoutes.ROUTE_READER_SETTINGS)
        }
        waitForText(str(R.string.settings_cat_system))
        assertEquals(IkhfaRoutes.ROUTE_READER_SETTINGS, harness.nav.currentDestination?.route)
        assertNoDockOrRail()
    }

    @Test
    fun quranQueueSelectStateReachesSurahListScreen() {
        val harness = Harness()
        rule.setContent { ShellHost(IkhfaRoutes.ROUTE_SURAH_LIST, harness) }

        waitForTag("surah_list_bookmarks_btn")
        assertNoDockOrRail()

        rule.runOnUiThread { harness.quranQueue.value = true }
        waitForTag("queue_selection_action_bar")
        rule.onNodeWithTag("queue_selection_action_bar").assertIsDisplayed()
        assertNoDockOrRail()
    }

    @Test
    fun homeSearchButtonOpensSearchAndNoRouteShowsADock() {
        val graph = IkhfaAppGraph.get(ctx)
        runBlocking {
            val prefs = DataStoreUserPreferencesRepository(ctx)
            prefs.setOnboardingCompleted(true)
            prefs.setAutoUpdateEnabled(false)
            prefs.setLanguage(AppLanguage.ENGLISH)
        }

        rule.setContent {
            IkhfaApp(
                appContext = ctx,
                quranRepository = graph.quranRepository,
                madinahLineLayoutRepository = graph.madinahLineLayoutRepository,
                translationRepository = graph.translationRepository,
                latinTransliterationRepository = graph.latinTransliterationRepository,
                hadithRepository = graph.hadithRepository,
                tafsirRepository = graph.tafsirRepository,
                memorizationRepository = graph.memorizationRepository,
                mutashabihatRepository = graph.mutashabihatRepository,
                preferencesRepository = graph.preferencesRepository,
                audioPlayer = graph.audioPlayer,
                audioDownloadManager = graph.audioDownloadManager,
                tajweedCoachEngine = graph.tajweedCoachEngine,
                appUpdateController = graph.appUpdateController,
                recognitionEngineFactory = { OnDeviceRecognitionEngine(ctx, preferOffline = true) },
                hadithBooksRepository = graph.hadithBooksRepository
            )
        }

        waitForTag("bento_home_screen")
        assertNoDockOrRail()

        // Home search button opens Unified Search.
        rule.onNodeWithTag("home_floating_search_pill").performClick()
        waitForTag("unified_search_results")
        assertNoDockOrRail()

        // Back to Home, then open Settings and confirm no dock/rail.
        rule.onNodeWithTag("unified_search_back_btn").performClick()
        waitForTag("bento_home_screen")
        rule.onNodeWithTag("home_settings_button").performClick()
        waitForTag("settings_list")
        assertNoDockOrRail()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w900dp-h1280dp-xhdpi")
    fun tabletLayoutShowsNoNavigationRailOrDock() {
        val harness = Harness()
        rule.setContent { ShellHost(IkhfaRoutes.ROUTE_HOME, harness) }
        waitForTag("bento_home_screen")
        assertNoDockOrRail()

        listOf(
            IkhfaRoutes.ROUTE_SURAH_LIST,
            IkhfaRoutes.ROUTE_REVIEW,
            IkhfaRoutes.ROUTE_PRACTICE,
            IkhfaRoutes.hadithRoute(),
            IkhfaRoutes.ROUTE_SETTINGS,
            IkhfaRoutes.ROUTE_SEARCH,
            IkhfaRoutes.readerRoute(1, 1)
        ).forEach { route ->
            rule.runOnUiThread { harness.nav.navigate(route) }
            rule.waitForIdle()
            assertNoDockOrRail()
        }
    }
}
