package com.example.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.example.IkhfaAppGraph
import com.example.data.AppThemeMode
import com.example.data.AudioDownloadManager
import com.example.data.DailyGoalType
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HadithRepository
import com.example.data.LatinTransliterationRepository
import com.example.data.MadinahLineLayoutRepository
import com.example.data.MutashabihatRepository
import com.example.data.QuranRepository
import com.example.data.ReaderPreferences
import com.example.data.RecognitionEngineMode
import com.example.data.SurahInfo
import com.example.data.TafsirRepository
import com.example.data.TranslationRepository
import com.example.data.UserPreferencesRepository
import com.example.data.hadithbooks.HadithBooksSource
import com.example.memorization.MemorizationRepository
import com.example.memorization.SpacedRepetition
import com.example.memorization.localEpochDay
import com.example.recognition.RecognitionEngine
import com.example.recognition.TajweedCoachEngine
import com.example.ui.components.AppUpdateBanner
import com.example.ui.components.HadithHubTab
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.MemorizationHubTab
import com.example.ui.components.PracticeHubTab
import com.example.ui.components.SettingsHubTab
import com.example.ui.components.UpdateBannerLayout
import com.example.ui.components.rememberGlassTunerState
import com.example.ui.glass.LocalGlassEnabled
import com.example.ui.home.JuzStrength
import com.example.ui.home.juzStrengths
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.shell.AppSheets
import com.example.ui.shell.AppShell
import com.example.ui.shell.hadithRoutes
import com.example.ui.shell.homeRoute
import com.example.ui.shell.practiceRoutes
import com.example.ui.shell.quranRoutes
import com.example.ui.shell.readerRoutes
import com.example.ui.shell.settingsRoutes
import com.example.ui.theme.IkhfaTheme
import com.example.update.AppUpdateController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * Extra bottom clearance needed by scrollable content inside hubs so items scroll
 * cleanly behind and above the floating liquid-glass contextual dock (plus system navigation bar).
 */
val LocalBottomDockClearance = compositionLocalOf { 0.dp }

/** The Glass switch in Settings, for everything under the app root. */
@Composable
internal fun ProvideGlass(preferences: ReaderPreferences, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGlassEnabled provides preferences.glassEnabled, content = content)
}

@Composable
fun IkhfaApp(
    appContext: Context,
    quranRepository: QuranRepository,
    madinahLineLayoutRepository: MadinahLineLayoutRepository? = null,
    translationRepository: TranslationRepository,
    latinTransliterationRepository: LatinTransliterationRepository,
    hadithRepository: HadithRepository,
    tafsirRepository: TafsirRepository,
    memorizationRepository: MemorizationRepository,
    mutashabihatRepository: MutashabihatRepository,
    preferencesRepository: UserPreferencesRepository,
    audioPlayer: EveryAyahAudioPlayer,
    audioDownloadManager: AudioDownloadManager,
    tajweedCoachEngine: TajweedCoachEngine,
    appUpdateController: AppUpdateController,
    recognitionEngineFactory: (RecognitionEngineMode) -> RecognitionEngine,
    openReviewRequestTick: Int = 0,
    onDarkThemeChanged: (Boolean) -> Unit = {},
    hadithBooksRepository: HadithBooksSource = IkhfaAppGraph.get(appContext).hadithBooksRepository
) {
    val preferencesViewModel: PreferencesViewModel = viewModel(
        factory = remember(appContext, preferencesRepository, translationRepository, memorizationRepository) {
            PreferencesViewModel.Factory(
                appContext = appContext,
                preferencesRepository = preferencesRepository,
                translationRepository = translationRepository,
                memorizationRepository = memorizationRepository
            )
        }
    )
    val loadedPreferences = preferencesViewModel.preferences.collectAsStateWithLifecycle()
    if (loadedPreferences.value == null) {
        // Composing on defaults would flash Onboarding (and run effects) before DataStore has emitted.
        IkhfaTheme {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
        }
        return
    }
    // Delegated so preference reads stay scoped to where they happen, not captured by value.
    val preferences by remember(loadedPreferences) {
        derivedStateOf { loadedPreferences.value ?: ReaderPreferences() }
    }
    val availableTranslations by preferencesViewModel.availableTranslations.collectAsStateWithLifecycle()
    val isCheckingUpdates by preferencesViewModel.isCheckingTranslationUpdates.collectAsStateWithLifecycle()
    val lastUpdateResult by preferencesViewModel.lastUpdateResult.collectAsStateWithLifecycle()
    val backupState by preferencesViewModel.backupState.collectAsStateWithLifecycle()
    val audioDownloadStateHolder = audioDownloadManager.state.collectAsStateWithLifecycle()
    // The Memorize card's rosette: counted off the main thread, once per change.
    val homeJuzStrengths by remember(memorizationRepository) {
        memorizationRepository.allEntities.map(::juzStrengths).flowOn(Dispatchers.Default)
    }.collectAsStateWithLifecycle(initialValue = List(30) { JuzStrength.UNTOUCHED })
    val todayEpochDay = localEpochDay()
    val dueReviewQueue by remember(memorizationRepository) {
        memorizationRepository.observeDueReviewQueue()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val allSessions by memorizationRepository.allSessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val appUpdateState by appUpdateController.uiState.collectAsStateWithLifecycle()
    val appUpdateBannerDismissed by appUpdateController.bannerDismissed.collectAsStateWithLifecycle()

    var allSurahs by remember { mutableStateOf<List<SurahInfo>>(emptyList()) }
    LaunchedEffect(quranRepository) {
        allSurahs = runCatching { quranRepository.getSurahs() }.getOrDefault(emptyList())
    }
    var offlineHadithCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(hadithRepository, preferences.language) {
        offlineHadithCount = runCatching {
            hadithRepository.getAllLocalHadiths(preferences.language).size
        }.getOrDefault(0)
    }

    val surahByNumber = remember(allSurahs) { allSurahs.associateBy { it.number } }
    val effectiveStreakDays = remember(allSessions, preferences.streakShieldUsedEpochDay, todayEpochDay) {
        val activeDays = allSessions.mapTo(HashSet()) { it.epochDay }
        SpacedRepetition.calculateStreakDaysWithShield(
            activeEpochDays = activeDays,
            todayEpochDay = todayEpochDay,
            shieldEpochDay = preferences.streakShieldUsedEpochDay
        )
    }

    LaunchedEffect(preferences.audioDownloadWifiOnly) {
        audioDownloadManager.setWifiOnly(preferences.audioDownloadWifiOnly)
    }
    val audioPlayerStateHolder = audioPlayer.state.collectAsStateWithLifecycle()
    LaunchedEffect(audioPlayer, audioDownloadManager) {
        var wasDownloading = false
        audioPlayer.state
            .map { it.downloadProgress != null }
            .distinctUntilChanged()
            .collect { isDownloading ->
                if (wasDownloading && !isDownloading) {
                    audioDownloadManager.refreshStorageStats()
                }
                wasDownloading = isDownloading
            }
    }

    val playUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { _ -> }

    var startupUpdateChecked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(
        preferences.onboardingCompleted,
        preferences.autoUpdateEnabled,
        preferences.autoUpdateWifiOnly,
        preferences.lastAppUpdateCheckMillis
    ) {
        if (!startupUpdateChecked &&
            preferences.onboardingCompleted &&
            preferences.autoUpdateEnabled &&
            AppUpdateController.isAutoCheckDue(preferences.lastAppUpdateCheckMillis)
        ) {
            startupUpdateChecked = true
            appUpdateController.checkForUpdate(
                silent = true,
                wifiOnly = preferences.autoUpdateWifiOnly,
                onChecked = { ts -> preferencesViewModel.recordAppUpdateCheckMillis(ts) }
            )
        }
    }

    val lastAudioSync = remember { arrayOfNulls<Any>(3) }
    SideEffect {
        if (lastAudioSync[0] != preferences.selectedReciter) {
            lastAudioSync[0] = preferences.selectedReciter
            audioPlayer.setReciter(preferences.selectedReciter)
        }
        if (lastAudioSync[1] != preferences.playbackSpeed) {
            lastAudioSync[1] = preferences.playbackSpeed
            audioPlayer.setPlaybackSpeed(preferences.playbackSpeed)
        }
        if (lastAudioSync[2] != preferences.pauseToRepeatFactor) {
            lastAudioSync[2] = preferences.pauseToRepeatFactor
            audioPlayer.setPauseToRepeatFactor(preferences.pauseToRepeatFactor)
        }
    }

    val isDark = when (preferences.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    SideEffect {
        onDarkThemeChanged(isDark)
    }

    val showAppearanceSheetState = rememberSaveable { mutableStateOf(false) }
    val showAboutDialogState = rememberSaveable { mutableStateOf(false) }

    IkhfaTheme(
        themeMode = preferences.themeMode,
        colorPalette = preferences.colorPalette
    ) {
        ProvideLocalizedStrings(language = preferences.language) {
            ProvideGlass(preferences) glass@{
                if (!preferences.onboardingCompleted) {
                    OnboardingScreen(
                        onFinished = { preferencesViewModel.completeOnboarding() },
                        onDailyGoalChosen = { preferencesViewModel.setDailyGoal(DailyGoalType.AYAT, it) }
                    )
                    return@glass
                }

                val navController = rememberNavController()

                // Contextual hub tab states
                val queueSelectState = rememberSaveable { mutableStateOf(false) }
                val memorizationTabState = rememberSaveable { mutableStateOf(MemorizationHubTab.TODAY) }
                val practiceTabState = rememberSaveable { mutableStateOf(PracticeHubTab.RECITE_STUDIO) }
                val hadithTabState = rememberSaveable { mutableStateOf(HadithHubTab.LIBRARY) }
                val settingsTabState = rememberSaveable { mutableStateOf(SettingsHubTab.STYLE_PROFILES) }
                var memorizationTab by memorizationTabState

                val glassTunerState = rememberGlassTunerState()

                val navigateBackToHome: () -> Unit = {
                    val popped = navController.popBackStack(IkhfaRoutes.ROUTE_HOME, inclusive = false)
                    if (!popped) {
                        navController.navigate(IkhfaRoutes.ROUTE_HOME) {
                            launchSingleTop = true
                        }
                    }
                }

                // A second tap while the pop transition runs must not pop again and empty the NavHost.
                val navigateBack: () -> Unit = {
                    val current = navController.currentBackStackEntry
                    if (current?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
                        if (navController.previousBackStackEntry == null) {
                            navigateBackToHome()
                        } else {
                            navController.popBackStack()
                        }
                    }
                }

                // Deep-link from Home Screen Widget into Memorization Today with Back returning to Home
                var handledWidgetTick by rememberSaveable { mutableIntStateOf(0) }
                LaunchedEffect(openReviewRequestTick) {
                    if (openReviewRequestTick > handledWidgetTick) {
                        // On a cold start this can run before NavHost has set its graph.
                        navController.currentBackStackEntryFlow.first()
                        handledWidgetTick = openReviewRequestTick
                        memorizationTab = MemorizationHubTab.TODAY
                        navController.navigate(IkhfaRoutes.ROUTE_REVIEW) {
                            popUpTo(IkhfaRoutes.ROUTE_HOME) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                }

                val preferencesState = rememberUpdatedState(preferences)
                val availableTranslationsState = rememberUpdatedState(availableTranslations)
                val isCheckingUpdatesState = rememberUpdatedState(isCheckingUpdates)
                val lastUpdateResultState = rememberUpdatedState(lastUpdateResult)
                val appUpdateStateState = rememberUpdatedState(appUpdateState)
                val backupStateState = rememberUpdatedState(backupState)
                val allSurahsState = rememberUpdatedState(allSurahs)
                val surahByNumberState = rememberUpdatedState(surahByNumber)
                val dueReviewQueueState = rememberUpdatedState(dueReviewQueue)
                val effectiveStreakDaysState = rememberUpdatedState(effectiveStreakDays)
                val offlineHadithCountState = rememberUpdatedState(offlineHadithCount)
                val homeJuzStrengthsState = rememberUpdatedState(homeJuzStrengths)
                // The routes keep this one instance; what changes is read through State.
                val shell = remember(navController, appContext) {
                    AppShell(
                        navController = navController,
                        appContext = appContext,
                        quranRepository = quranRepository,
                        madinahLineLayoutRepository = madinahLineLayoutRepository,
                        translationRepository = translationRepository,
                        latinTransliterationRepository = latinTransliterationRepository,
                        hadithRepository = hadithRepository,
                        hadithBooksRepository = hadithBooksRepository,
                        tafsirRepository = tafsirRepository,
                        memorizationRepository = memorizationRepository,
                        mutashabihatRepository = mutashabihatRepository,
                        preferencesRepository = preferencesRepository,
                        preferencesViewModel = preferencesViewModel,
                        audioPlayer = audioPlayer,
                        audioDownloadManager = audioDownloadManager,
                        tajweedCoachEngine = tajweedCoachEngine,
                        appUpdateController = appUpdateController,
                        recognitionEngineFactory = recognitionEngineFactory,
                        playUpdateLauncher = playUpdateLauncher,
                        preferences = preferencesState,
                        availableTranslations = availableTranslationsState,
                        isCheckingUpdates = isCheckingUpdatesState,
                        lastUpdateResult = lastUpdateResultState,
                        appUpdateState = appUpdateStateState,
                        backupState = backupStateState,
                        audioDownloadState = audioDownloadStateHolder,
                        audioPlayerState = audioPlayerStateHolder,
                        allSurahs = allSurahsState,
                        surahByNumber = surahByNumberState,
                        dueReviewQueue = dueReviewQueueState,
                        effectiveStreakDays = effectiveStreakDaysState,
                        offlineHadithCount = offlineHadithCountState,
                        homeJuzStrengths = homeJuzStrengthsState,
                        quranQueueSelectMode = queueSelectState,
                        memorizationTab = memorizationTabState,
                        practiceTab = practiceTabState,
                        hadithTab = hadithTabState,
                        settingsTab = settingsTabState,
                        showAppearanceSheet = showAppearanceSheetState,
                        showAboutDialog = showAboutDialogState,
                        navigateBack = navigateBack,
                        navigateBackToHome = navigateBackToHome
                    )
                }

                val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    UpdateBannerLayout(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        banner = {
                            AppUpdateBanner(
                                state = appUpdateState,
                                dismissed = appUpdateBannerDismissed,
                                onStartUpdate = {
                                    appUpdateController.startFlexibleUpdate(playUpdateLauncher)
                                },
                                onCompleteUpdate = {
                                    appUpdateController.completeDownloadedUpdate()
                                },
                                onDismiss = { appUpdateController.dismissBanner() }
                            )
                        }
                    ) {
                        CompositionLocalProvider(
                            LocalBottomDockClearance provides navBarsBottom + 16.dp,
                            LocalGlassTunerState provides glassTunerState
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = IkhfaRoutes.ROUTE_HOME,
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

                AppSheets(shell)
            }
        }
    }
}
