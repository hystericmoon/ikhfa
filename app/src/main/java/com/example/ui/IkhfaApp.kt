package com.example.ui

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppThemeMode
import com.example.data.AudioDownloadManager
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HadithRepository
import com.example.data.hadithbooks.HadithBooksSource
import com.example.IkhfaAppGraph
import com.example.ui.hadithbooks.HadithBooksScreen
import com.example.ui.hadithbooks.HadithBooksViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.HideMode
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
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import com.example.memorization.SpacedRepetition
import com.example.memorization.localEpochDay
import com.example.puzzle.PuzzleProgressRepository
import com.example.puzzle.PuzzleProgressSnapshot
import com.example.puzzle.SurahPuzzleEngine
import com.example.recognition.RecognitionEngine
import com.example.recognition.TajweedCoachEngine
import com.example.ui.components.AboutDialog
import com.example.ui.components.AppUpdateBanner
import com.example.ui.components.ContextualNavigationRail
import com.example.ui.components.DisplaySettingsSheet
import com.example.ui.components.DockDestination
import com.example.ui.components.FloatingLiquidGlassBottomDock
import com.example.ui.components.FloatingLiquidGlassSearchPill
import com.example.ui.components.GlassTunerPanel
import com.example.ui.components.HadithHubTab
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.MemorizationHubTab
import com.example.ui.components.PracticeHubTab
import com.example.ui.components.SettingsHubTab
import com.example.ui.components.opticalGlassBackdropSource
import com.example.ui.components.rememberGlassTunerState
import com.example.ui.components.rememberOpticalGlassBackdrop
import com.example.ui.hadith.HadithScreen
import com.example.ui.hadith.HadithViewModel
import com.example.ui.home.BentoHomeScreen
import com.example.ui.home.BentoHomeUiState
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.memorization.ImamTestScreen
import com.example.ui.memorization.MemorizationScreen
import com.example.ui.memorization.MemorizationViewModel
import com.example.ui.navigation.ActiveHub
import com.example.ui.navigation.ContextualDockCatalog
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.practice.PracticeHubScreen
import com.example.ui.puzzle.SurahPuzzleScreen
import com.example.ui.puzzle.SurahPuzzleViewModel
import com.example.ui.reader.ReaderScreen
import com.example.ui.reader.ReaderViewModel
import com.example.ui.recite.CommuteMurajaahScreen
import com.example.ui.recite.ReciteScreen
import com.example.ui.recite.ReciteViewModel
import com.example.ui.search.UnifiedSearchScreen
import com.example.ui.search.UnifiedSearchViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.surahlist.SurahListScreen
import com.example.ui.surahlist.SurahListViewModel
import com.example.ui.theme.IkhfaTheme
import com.example.update.AppUpdateController
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Extra bottom clearance needed by scrollable content inside hubs so items scroll
 * cleanly behind and above the floating liquid-glass contextual dock (plus system navigation bar).
 */
val LocalBottomDockClearance = compositionLocalOf { 0.dp }

@Composable
fun IkhfaApp(
    appContext: Context,
    quranRepository: QuranRepository,
    madinahLineLayoutRepository: MadinahLineLayoutRepository? = null,
    translationRepository: TranslationRepository,
    latinTransliterationRepository: LatinTransliterationRepository,
    puzzleProgressRepository: PuzzleProgressRepository,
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
    val audioDownloadState by audioDownloadManager.state.collectAsStateWithLifecycle()
    val allMemorization by memorizationRepository.allMemorization.collectAsStateWithLifecycle(initialValue = emptyMap())
    val todayEpochDay = localEpochDay()
    val dueReviewQueue by remember(memorizationRepository) {
        memorizationRepository.observeDueReviewQueue()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val allSessions by memorizationRepository.allSessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val bookmarkedHadithIds by hadithRepository.bookmarkedIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val puzzleProgress by puzzleProgressRepository.progress.collectAsStateWithLifecycle(initialValue = PuzzleProgressSnapshot())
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
    val juz30PuzzleStars = remember(allSurahs, puzzleProgress) {
        allSurahs.filter { it.number in SurahPuzzleEngine.JUZ_30_SURAH_RANGE }
            .sumOf { surah ->
                val stages = SurahPuzzleEngine.computeStages(surah.number, surah.ayahCount)
                puzzleProgress.starsForSurah(surah.number, stages.size)
            }
    }
    val effectiveStreakDays = remember(allSessions, preferences.streakShieldUsedEpochDay, todayEpochDay) {
        val activeDays = allSessions.mapTo(HashSet()) { localEpochDay(it.completedAtMillis) }
        SpacedRepetition.calculateStreakDaysWithShield(
            activeEpochDays = activeDays,
            todayEpochDay = todayEpochDay,
            shieldEpochDay = preferences.streakShieldUsedEpochDay
        )
    }

    LaunchedEffect(preferences.audioDownloadWifiOnly) {
        audioDownloadManager.setWifiOnly(preferences.audioDownloadWifiOnly)
    }
    val audioPlayerState by audioPlayer.state.collectAsStateWithLifecycle()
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

    var showAppearanceSheet by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }

    IkhfaTheme(
        themeMode = preferences.themeMode,
        colorPalette = preferences.colorPalette
    ) {
        ProvideLocalizedStrings(language = preferences.language) {
            if (!preferences.onboardingCompleted) {
                OnboardingScreen(
                    onFinished = { preferencesViewModel.completeOnboarding() }
                )
                return@ProvideLocalizedStrings
            }

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route

            // Contextual hub tab states
            var quranQueueSelectMode by rememberSaveable { mutableStateOf(false) }
            var memorizationTab by rememberSaveable { mutableStateOf(MemorizationHubTab.TODAY) }
            var practiceTab by rememberSaveable { mutableStateOf(PracticeHubTab.RECITE_STUDIO) }
            var hadithTab by rememberSaveable { mutableStateOf(HadithHubTab.LIBRARY) }
            var settingsTab by rememberSaveable { mutableStateOf(SettingsHubTab.STYLE_PROFILES) }
            var isPuzzleGameplayActive by rememberSaveable { mutableStateOf(false) }

            val activeHub = ContextualDockCatalog.resolveActiveHub(
                currentRoute = currentRoute,
                isPuzzleGameplayActive = isPuzzleGameplayActive
            )
            val isOnHome = currentRoute == null || currentRoute == IkhfaRoutes.ROUTE_HOME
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

            val selectedDockId: String = when (activeHub) {
                ActiveHub.QURAN -> when {
                    showAppearanceSheet -> ContextualDockCatalog.QURAN_STYLE
                    quranQueueSelectMode -> ContextualDockCatalog.QURAN_QUEUE
                    else -> ContextualDockCatalog.QURAN_SURAHS
                }
                ActiveHub.MEMORIZATION -> memorizationTab.name
                ActiveHub.PRACTICE -> practiceTab.name
                ActiveHub.GAMES -> if (currentRoute == IkhfaRoutes.ROUTE_IMAM_TEST) {
                    ContextualDockCatalog.GAMES_IMAM_TEST
                } else {
                    ContextualDockCatalog.GAMES_PUZZLE
                }
                ActiveHub.HADITH -> hadithTab.name
                ActiveHub.SETTINGS -> settingsTab.name
                null -> ""
            }

            val onSelectContextualDock: (DockDestination) -> Unit = { dest ->
                when (activeHub) {
                    ActiveHub.QURAN -> when (dest.id) {
                        ContextualDockCatalog.QURAN_SURAHS -> {
                            quranQueueSelectMode = false
                        }
                        ContextualDockCatalog.QURAN_READER -> {
                            quranQueueSelectMode = false
                            val bm = preferences.bookmark
                            navController.navigate(
                                IkhfaRoutes.readerRoute(
                                    surahNumber = bm?.surahNumber ?: 1,
                                    initialAyah = bm?.ayahNumber ?: 1
                                )
                            )
                        }
                        ContextualDockCatalog.QURAN_QUEUE -> {
                            quranQueueSelectMode = !quranQueueSelectMode
                        }
                        ContextualDockCatalog.QURAN_STYLE -> {
                            showAppearanceSheet = true
                        }
                    }
                    ActiveHub.MEMORIZATION -> {
                        memorizationTab = MemorizationHubTab.valueOf(dest.id)
                    }
                    ActiveHub.PRACTICE -> {
                        practiceTab = PracticeHubTab.valueOf(dest.id)
                    }
                    ActiveHub.GAMES -> when (dest.id) {
                        ContextualDockCatalog.GAMES_PUZZLE -> {
                            if (currentRoute != IkhfaRoutes.ROUTE_SURAH_PUZZLE) {
                                audioPlayer.stop()
                                navController.navigate(IkhfaRoutes.ROUTE_SURAH_PUZZLE) {
                                    popUpTo(IkhfaRoutes.ROUTE_HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        }
                        ContextualDockCatalog.GAMES_IMAM_TEST -> {
                            if (currentRoute != IkhfaRoutes.ROUTE_IMAM_TEST) {
                                audioPlayer.stop()
                                navController.navigate(IkhfaRoutes.ROUTE_IMAM_TEST) {
                                    popUpTo(IkhfaRoutes.ROUTE_HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                    ActiveHub.HADITH -> {
                        hadithTab = HadithHubTab.valueOf(dest.id)
                    }
                    ActiveHub.SETTINGS -> {
                        settingsTab = SettingsHubTab.valueOf(dest.id)
                    }
                    null -> Unit
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp
                val dockDestinations = activeHub?.let { ContextualDockCatalog.destinationsFor(it) }.orEmpty()

                Row(modifier = Modifier.fillMaxSize()) {
                    if (activeHub != null && useNavRail) {
                        ContextualNavigationRail(
                            destinations = dockDestinations,
                            selectedId = selectedDockId,
                            onSelect = onSelectContextualDock
                        )
                    }

                    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    val showFloatingDock = activeHub != null && !useNavRail
                    val bottomDockClearance = if (showFloatingDock || isOnHome) {
                        navBarsBottom + 92.dp
                    } else {
                        navBarsBottom + 16.dp
                    }
                    val dockHazeState = rememberHazeState()
                    val contentGlassBackdrop = rememberOpticalGlassBackdrop()

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            CompositionLocalProvider(
                                LocalBottomDockClearance provides bottomDockClearance,
                                LocalGlassTunerState provides glassTunerState
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .opticalGlassBackdropSource(contentGlassBackdrop)
                                        // API 33+ samples contentGlassBackdrop instead.
                                        .then(
                                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                                Modifier.hazeSource(state = dockHazeState)
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    NavHost(
                                        navController = navController,
                                        startDestination = IkhfaRoutes.ROUTE_HOME
                                    ) {
                                        // 1. Bento Home (Start Destination — NO bottom nav tabs)
                                        composable(route = IkhfaRoutes.ROUTE_HOME) {
                                            val bm = preferences.bookmark
                                            val bmSurahName = bm?.let { surahByNumber[it.surahNumber]?.transliteration }
                                            BentoHomeScreen(
                                                uiState = BentoHomeUiState(
                                                    lastReadSurahNumber = bm?.surahNumber,
                                                    lastReadSurahName = bmSurahName,
                                                    lastReadAyah = bm?.ayahNumber,
                                                    dueReviewCount = dueReviewQueue.size,
                                                    streakDays = effectiveStreakDays,
                                                    activeHideMode = preferences.defaultHideMode,
                                                    whisperHintsEnabled = preferences.handsFreeWhisperEnabled,
                                                    juz30PuzzleStars = juz30PuzzleStars,
                                                    savedHadithCount = bookmarkedHadithIds.size,
                                                    offlineHadithCount = offlineHadithCount
                                                ),
                                                onOpenQuranHub = {
                                                    quranQueueSelectMode = false
                                                    navController.navigate(IkhfaRoutes.ROUTE_SURAH_LIST) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onResumeReading = {
                                                    navController.navigate(
                                                        IkhfaRoutes.readerRoute(
                                                            surahNumber = bm?.surahNumber ?: 1,
                                                            initialAyah = bm?.ayahNumber ?: 1
                                                        )
                                                    )
                                                },
                                                onOpenMemorizationHub = {
                                                    memorizationTab = MemorizationHubTab.TODAY
                                                    navController.navigate(IkhfaRoutes.ROUTE_REVIEW) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onOpenPracticeHub = {
                                                    practiceTab = PracticeHubTab.RECITE_STUDIO
                                                    navController.navigate(IkhfaRoutes.ROUTE_PRACTICE) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onOpenGamesHub = {
                                                    audioPlayer.stop()
                                                    navController.navigate(IkhfaRoutes.ROUTE_SURAH_PUZZLE) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onOpenHadithHub = {
                                                    hadithTab = HadithHubTab.LIBRARY
                                                    navController.navigate(IkhfaRoutes.hadithRoute()) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onOpenSettingsHub = {
                                                    settingsTab = SettingsHubTab.STYLE_PROFILES
                                                    navController.navigate(IkhfaRoutes.ROUTE_SETTINGS) {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            )
                                        }

                                        // 2. Quran Hub (Surah List + Contextual Dock: Surahs · Resume · Queue · Style)
                                        composable(route = IkhfaRoutes.ROUTE_SURAH_LIST) {
                                            val listViewModel: SurahListViewModel = viewModel(
                                                factory = remember(quranRepository) {
                                                    SurahListViewModel.Factory(quranRepository)
                                                }
                                            )
                                            SurahListScreen(
                                                viewModel = listViewModel,
                                                audioState = audioPlayerState,
                                                savedBookmarks = preferences.savedBookmarks,
                                                lastReadBookmark = preferences.bookmark,
                                                isQueueSelectMode = quranQueueSelectMode,
                                                onQueueSelectModeChange = { quranQueueSelectMode = it },
                                                onNavigateBack = navigateBackToHome,
                                                onOpenSurah = { surahNumber, initialAyah ->
                                                    navController.navigate(
                                                        IkhfaRoutes.readerRoute(surahNumber, initialAyah)
                                                    )
                                                },
                                                onRemoveSavedBookmark = preferencesViewModel::removeSavedBookmark,
                                                onPlaySurahQueue = { queue, loopMode ->
                                                    audioPlayer.playSurahQueue(
                                                        queue = queue,
                                                        loopMode = loopMode
                                                    )
                                                },
                                                onToggleAudioPlayPause = { audioPlayer.togglePlayPause() },
                                                onPreviousSurah = { audioPlayer.previousSurah() },
                                                onNextSurah = { audioPlayer.nextSurah() },
                                                onCycleLoopMode = { audioPlayer.cycleLoopMode() },
                                                onStopAudio = { audioPlayer.stop() }
                                            )
                                        }

                                        // 3. Super-Advanced Universal Search & Multi-Facet Filter
                                        composable(route = IkhfaRoutes.ROUTE_SEARCH) {
                                            val searchViewModel: UnifiedSearchViewModel = viewModel(
                                                key = "search_${preferences.selectedTranslationKey}_${preferences.language.code}",
                                                factory = remember(
                                                    quranRepository,
                                                    translationRepository,
                                                    hadithRepository,
                                                    memorizationRepository,
                                                    preferences.selectedTranslationKey,
                                                    preferences.language
                                                ) {
                                                    UnifiedSearchViewModel.Factory(
                                                        quranRepository = quranRepository,
                                                        translationRepository = translationRepository,
                                                        hadithRepository = hadithRepository,
                                                        hadithBooks = hadithBooksRepository,
                                                        memorizationRepository = memorizationRepository,
                                                        activeTranslationKey = preferences.selectedTranslationKey,
                                                        language = preferences.language
                                                    )
                                                }
                                            )
                                            UnifiedSearchScreen(
                                                viewModel = searchViewModel,
                                                preferences = preferences,
                                                onOpenReader = { s, a ->
                                                    navController.navigate(IkhfaRoutes.readerRoute(s, a))
                                                },
                                                onOpenRecite = { s, start, end ->
                                                    audioPlayer.stop()
                                                    navController.navigate(IkhfaRoutes.reciteRoute(s, start, end))
                                                },
                                                onOpenHadith = { hadithId ->
                                                    hadithTab = HadithHubTab.LIBRARY
                                                    navController.navigate(IkhfaRoutes.hadithRoute(hadithId))
                                                },
                                                onOpenBookHadith = { ref ->
                                                    hadithTab = HadithHubTab.BOOKS
                                                    navController.navigate(IkhfaRoutes.bookHadithRoute(ref))
                                                },
                                                onSeeAllBookHits = { query ->
                                                    hadithTab = HadithHubTab.BOOKS
                                                    navController.navigate(IkhfaRoutes.bookSearchRoute(query))
                                                },
                                                onNavigateBack = navigateBack
                                            )
                                        }

                                        // 4. Hadith Hub (Contextual Dock: Library · Saved · Topics) + direct detail open
                                        composable(
                                            route = IkhfaRoutes.ROUTE_HADITH,
                                            arguments = listOf(
                                                navArgument(IkhfaRoutes.ARG_HADITH_ID) {
                                                    type = NavType.StringType
                                                    nullable = true
                                                    defaultValue = null
                                                },
                                                navArgument(IkhfaRoutes.ARG_BOOK_HADITH) {
                                                    type = NavType.StringType
                                                    nullable = true
                                                    defaultValue = null
                                                },
                                                navArgument(IkhfaRoutes.ARG_BOOK_QUERY) {
                                                    type = NavType.StringType
                                                    nullable = true
                                                    defaultValue = null
                                                }
                                            )
                                        ) { entry ->
                                            val booksViewModel: HadithBooksViewModel = viewModel(
                                                factory = remember(hadithBooksRepository) {
                                                    viewModelFactory {
                                                        initializer {
                                                            HadithBooksViewModel(hadithBooksRepository, createSavedStateHandle())
                                                        }
                                                    }
                                                }
                                            )
                                            val bookRef = entry.arguments?.getString(IkhfaRoutes.ARG_BOOK_HADITH)
                                            val bookQuery = entry.arguments?.getString(IkhfaRoutes.ARG_BOOK_QUERY)
                                            var openedFromOutside by rememberSaveable(entry.id) { mutableStateOf(false) }
                                            LaunchedEffect(booksViewModel, bookRef, bookQuery) {
                                                if (!openedFromOutside && (bookRef != null || bookQuery != null)) {
                                                    openedFromOutside = true
                                                    booksViewModel.openFromOutside(bookRef, bookQuery)
                                                }
                                            }
                                            val requestedHadithId = entry.arguments?.getString(IkhfaRoutes.ARG_HADITH_ID)
                                            var consumedHadithId by rememberSaveable(entry.id) { mutableStateOf<String?>(null) }
                                            val pendingHadithId = requestedHadithId?.takeIf { it != consumedHadithId }

                                            val hadithViewModel: HadithViewModel = viewModel(
                                                factory = remember(hadithRepository, preferences.language) {
                                                    HadithViewModel.Factory(hadithRepository, preferences.language)
                                                }
                                            )
                                            if (hadithTab == HadithHubTab.BOOKS) HadithBooksScreen(
                                                viewModel = booksViewModel,
                                                preferences = preferences,
                                                onNavigateBack = navigateBack
                                            ) else HadithScreen(
                                                viewModel = hadithViewModel,
                                                preferences = preferences,
                                                recognitionEngineFactory = {
                                                    recognitionEngineFactory(preferences.recognitionEngineMode)
                                                },
                                                activeTab = hadithTab,
                                                onSelectTab = { hadithTab = it },
                                                initialHadithId = pendingHadithId,
                                                onInitialHadithConsumed = { consumedHadithId = requestedHadithId },
                                                onNavigateBack = navigateBack
                                            )
                                        }

                                        // 5. Memorization & Map Hub (Contextual Dock: Today · Plans · Weak · Map)
                                        composable(route = IkhfaRoutes.ROUTE_REVIEW) {
                                            val memViewModel: MemorizationViewModel = viewModel(
                                                factory = remember(quranRepository, memorizationRepository) {
                                                    MemorizationViewModel.Factory(quranRepository, memorizationRepository)
                                                }
                                            )
                                            MemorizationScreen(
                                                viewModel = memViewModel,
                                                preferences = preferences,
                                                activeTab = memorizationTab,
                                                onUpdateDailyGoal = preferencesViewModel::setDailyGoal,
                                                onActivateStreakShield = preferencesViewModel::activateStreakShield,
                                                onStartReviewRecite = { surah, start, end ->
                                                    audioPlayer.stop()
                                                    navController.navigate(
                                                        IkhfaRoutes.reciteRoute(surah, start, end)
                                                    )
                                                },
                                                onOpenReader = { surah, ayah ->
                                                    navController.navigate(
                                                        IkhfaRoutes.readerRoute(surah, ayah)
                                                    )
                                                },
                                                onNavigateBack = navigateBackToHome
                                            )
                                        }

                                        // 6. Practice & Recite Hub (Contextual Dock: Recite · Commute · Salah)
                                        composable(route = IkhfaRoutes.ROUTE_PRACTICE) {
                                            val memViewModel: MemorizationViewModel = viewModel(
                                                factory = remember(quranRepository, memorizationRepository) {
                                                    MemorizationViewModel.Factory(quranRepository, memorizationRepository)
                                                }
                                            )
                                            PracticeHubScreen(
                                                activeTab = practiceTab,
                                                surahs = allSurahs,
                                                preferences = preferences,
                                                memorizationViewModel = memViewModel,
                                                onStartRecite = { surah, start, end ->
                                                    audioPlayer.stop()
                                                    navController.navigate(
                                                        IkhfaRoutes.reciteRoute(surah, start, end)
                                                    )
                                                },
                                                onStartCommute = { surah, start, end ->
                                                    audioPlayer.stop()
                                                    navController.navigate(
                                                        IkhfaRoutes.commuteRoute(surah, start, end)
                                                    )
                                                },
                                                onNavigateBack = navigateBackToHome
                                            )
                                        }

                                        // 7. Games & Test Hub: Juz 30 Surah Puzzle (dock hides during active gameplay)
                                        composable(route = IkhfaRoutes.ROUTE_SURAH_PUZZLE) {
                                            val puzzleViewModel: SurahPuzzleViewModel = viewModel(
                                                factory = remember(
                                                    quranRepository,
                                                    translationRepository,
                                                    latinTransliterationRepository,
                                                    puzzleProgressRepository,
                                                    audioPlayer
                                                ) {
                                                    SurahPuzzleViewModel.Factory(
                                                        quranRepository = quranRepository,
                                                        translationRepository = translationRepository,
                                                        latinTransliterationRepository = latinTransliterationRepository,
                                                        puzzleProgressRepository = puzzleProgressRepository,
                                                        audioPlayer = audioPlayer,
                                                        activeTranslationKeyProvider = {
                                                            preferencesViewModel.preferences.value?.selectedTranslationKey.orEmpty()
                                                        }
                                                    )
                                                }
                                            )
                                            SurahPuzzleScreen(
                                                viewModel = puzzleViewModel,
                                                audioPlayer = audioPlayer,
                                                preferences = preferences,
                                                onNavigateBack = navigateBackToHome,
                                                onGameplayActiveChanged = { active ->
                                                    isPuzzleGameplayActive = active
                                                }
                                            )
                                        }

                                        // 7b. Games & Test Hub: Imam Test
                                        composable(route = IkhfaRoutes.ROUTE_IMAM_TEST) {
                                            val memorizedPairs = remember(allMemorization) {
                                                allMemorization.entries
                                                    .filter { it.value != MemorizationStatus.NOT_STARTED }
                                                    .map { it.key }
                                                    .toSet()
                                            }
                                            ImamTestScreen(
                                                quranRepository = quranRepository,
                                                audioPlayer = audioPlayer,
                                                preferences = preferences,
                                                memorizedPairs = memorizedPairs,
                                                onLaunchRecitePrompt = { surah, start, end ->
                                                    audioPlayer.stop()
                                                    navController.navigate(IkhfaRoutes.reciteRoute(surah, start, end))
                                                },
                                                onNavigateBack = navigateBackToHome
                                            )
                                        }

                                        // 8. Settings & Style Hub (Contextual Dock: Style · Recite · Audio · System)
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

                                        // Full-screen Mushaf / Quran Reader (unobstructed — no bottom dock)
                                        composable(
                                            route = IkhfaRoutes.ROUTE_READER,
                                            arguments = listOf(
                                                navArgument(IkhfaRoutes.ARG_SURAH_NUMBER) { type = NavType.IntType },
                                                navArgument(IkhfaRoutes.ARG_INITIAL_AYAH) {
                                                    type = NavType.IntType
                                                    defaultValue = 1
                                                }
                                            )
                                        ) { entry ->
                                            val surahNumber = entry.arguments?.getInt(IkhfaRoutes.ARG_SURAH_NUMBER) ?: 1
                                            val initialAyah = entry.arguments?.getInt(IkhfaRoutes.ARG_INITIAL_AYAH) ?: 1

                                            val readerViewModel: ReaderViewModel = viewModel(
                                                key = "reader_${surahNumber}_$initialAyah",
                                                factory = remember(
                                                    surahNumber,
                                                    initialAyah,
                                                    quranRepository,
                                                    madinahLineLayoutRepository,
                                                    translationRepository,
                                                    latinTransliterationRepository,
                                                    memorizationRepository,
                                                    mutashabihatRepository,
                                                    preferencesRepository
                                                ) {
                                                    ReaderViewModel.Factory(
                                                        surahNumber = surahNumber,
                                                        initialAyah = initialAyah,
                                                        quranRepository = quranRepository,
                                                        madinahLineLayoutRepository = madinahLineLayoutRepository,
                                                        translationRepository = translationRepository,
                                                        latinTransliterationRepository = latinTransliterationRepository,
                                                        memorizationRepository = memorizationRepository,
                                                        mutashabihatRepository = mutashabihatRepository,
                                                        preferencesRepository = preferencesRepository
                                                    )
                                                }
                                            )

                                            ReaderScreen(
                                                viewModel = readerViewModel,
                                                audioPlayer = audioPlayer,
                                                tafsirRepository = tafsirRepository,
                                                tajweedCoachEngine = tajweedCoachEngine,
                                                preferences = preferences,
                                                onToggleLayoutMode = preferencesViewModel::setReaderLayoutMode,
                                                onToggleMushafDisplayStyle = preferencesViewModel::setMushafDisplayStyle,
                                                onPlaybackSpeedChange = preferencesViewModel::setPlaybackSpeed,
                                                onPauseGapChange = preferencesViewModel::setPauseToRepeatFactor,
                                                onNavigateBack = navigateBack,
                                                onNavigateToSurah = { nextSurah ->
                                                    navController.navigate(IkhfaRoutes.readerRoute(nextSurah, 1)) {
                                                        popUpTo(IkhfaRoutes.ROUTE_READER) { inclusive = true }
                                                    }
                                                },
                                                onJumpToSurahAyah = { targetSurah, targetAyah ->
                                                    navController.navigate(IkhfaRoutes.readerRoute(targetSurah, targetAyah)) {
                                                        popUpTo(IkhfaRoutes.ROUTE_READER) { inclusive = true }
                                                    }
                                                },
                                                onOpenRecite = { surah, start, end ->
                                                    audioPlayer.stop()
                                                    navController.navigate(IkhfaRoutes.reciteRoute(surah, start, end))
                                                },
                                                onOpenCommuteMode = { surah, start, end ->
                                                    audioPlayer.stop()
                                                    navController.navigate(IkhfaRoutes.commuteRoute(surah, start, end))
                                                },
                                                onOpenAppearance = { showAppearanceSheet = true },
                                                onOpenSettings = {
                                                    settingsTab = SettingsHubTab.STYLE_PROFILES
                                                    navController.navigate(IkhfaRoutes.ROUTE_READER_SETTINGS)
                                                }
                                            )
                                        }

                                        // Full-screen Recite Studio
                                        composable(
                                            route = IkhfaRoutes.ROUTE_RECITE,
                                            arguments = listOf(
                                                navArgument(IkhfaRoutes.ARG_SURAH_NUMBER) { type = NavType.IntType },
                                                navArgument(IkhfaRoutes.ARG_START_AYAH) {
                                                    type = NavType.IntType
                                                    defaultValue = 1
                                                },
                                                navArgument(IkhfaRoutes.ARG_END_AYAH) {
                                                    type = NavType.IntType
                                                    defaultValue = -1
                                                }
                                            )
                                        ) { entry ->
                                            val surahNumber = entry.arguments?.getInt(IkhfaRoutes.ARG_SURAH_NUMBER) ?: 1
                                            val startAyah = entry.arguments?.getInt(IkhfaRoutes.ARG_START_AYAH) ?: 1
                                            val endAyah = entry.arguments?.getInt(IkhfaRoutes.ARG_END_AYAH) ?: -1

                                            val reciteViewModel: ReciteViewModel = viewModel(
                                                key = "recite_${surahNumber}_${startAyah}_${endAyah}_${preferences.recognitionEngineMode.key}",
                                                factory = remember(
                                                    surahNumber,
                                                    startAyah,
                                                    endAyah,
                                                    preferences.defaultHideMode,
                                                    preferences.alignerStrictness,
                                                    preferences.hesitationThresholdSeconds,
                                                    preferences.handsFreeWhisperEnabled,
                                                    preferences.selectedTranslationKey,
                                                    preferences.recognitionEngineMode
                                                ) {
                                                    ReciteViewModel.Factory(
                                                        surahNumber = surahNumber,
                                                        initialStartAyah = startAyah,
                                                        initialEndAyah = endAyah,
                                                        initialHideMode = preferences.defaultHideMode,
                                                        alignerStrictness = preferences.alignerStrictness,
                                                        hesitationThresholdSeconds = preferences.hesitationThresholdSeconds,
                                                        initialHandsFreeWhisper = preferences.handsFreeWhisperEnabled,
                                                        activeTranslationKey = preferences.selectedTranslationKey,
                                                        quranRepository = quranRepository,
                                                        translationRepository = translationRepository,
                                                        memorizationRepository = memorizationRepository,
                                                        audioPlayer = audioPlayer,
                                                        recognitionEngine = recognitionEngineFactory(preferences.recognitionEngineMode)
                                                    )
                                                }
                                            )

                                            LaunchedEffect(
                                                reciteViewModel,
                                                preferences.defaultHideMode,
                                                preferences.alignerStrictness,
                                                preferences.hesitationThresholdSeconds,
                                                preferences.handsFreeWhisperEnabled,
                                                preferences.selectedTranslationKey
                                            ) {
                                                reciteViewModel.syncLivePreferences(
                                                    defaultHideMode = preferences.defaultHideMode,
                                                    strictness = preferences.alignerStrictness,
                                                    hesitationSeconds = preferences.hesitationThresholdSeconds,
                                                    handsFreeWhisper = preferences.handsFreeWhisperEnabled,
                                                    translationKey = preferences.selectedTranslationKey
                                                )
                                            }

                                            ReciteScreen(
                                                viewModel = reciteViewModel,
                                                preferences = preferences,
                                                onNavigateBack = navigateBack,
                                                onJumpToAyah = { surah, ayah ->
                                                    navController.navigate(IkhfaRoutes.readerRoute(surah, ayah))
                                                }
                                            )
                                        }

                                        // Full-screen Eyes-Closed Commute Mode
                                        composable(
                                            route = IkhfaRoutes.ROUTE_COMMUTE,
                                            arguments = listOf(
                                                navArgument(IkhfaRoutes.ARG_SURAH_NUMBER) { type = NavType.IntType },
                                                navArgument(IkhfaRoutes.ARG_START_AYAH) {
                                                    type = NavType.IntType
                                                    defaultValue = 1
                                                },
                                                navArgument(IkhfaRoutes.ARG_END_AYAH) {
                                                    type = NavType.IntType
                                                    defaultValue = -1
                                                }
                                            )
                                        ) { entry ->
                                            val surahNumber = entry.arguments?.getInt(IkhfaRoutes.ARG_SURAH_NUMBER) ?: 67
                                            val startAyah = entry.arguments?.getInt(IkhfaRoutes.ARG_START_AYAH) ?: 1
                                            val endAyah = entry.arguments?.getInt(IkhfaRoutes.ARG_END_AYAH) ?: -1

                                            val commuteViewModel: ReciteViewModel = viewModel(
                                                key = "commute_${surahNumber}_${startAyah}_${endAyah}_${preferences.recognitionEngineMode.key}",
                                                factory = remember(
                                                    surahNumber,
                                                    startAyah,
                                                    endAyah,
                                                    preferences.alignerStrictness,
                                                    preferences.hesitationThresholdSeconds,
                                                    preferences.selectedTranslationKey,
                                                    preferences.recognitionEngineMode
                                                ) {
                                                    ReciteViewModel.Factory(
                                                        surahNumber = surahNumber,
                                                        initialStartAyah = startAyah,
                                                        initialEndAyah = endAyah,
                                                        initialHideMode = HideMode.HIDE_UPCOMING,
                                                        alignerStrictness = preferences.alignerStrictness,
                                                        hesitationThresholdSeconds = preferences.hesitationThresholdSeconds,
                                                        initialHandsFreeWhisper = true,
                                                        activeTranslationKey = preferences.selectedTranslationKey,
                                                        quranRepository = quranRepository,
                                                        translationRepository = translationRepository,
                                                        memorizationRepository = memorizationRepository,
                                                        audioPlayer = audioPlayer,
                                                        recognitionEngine = recognitionEngineFactory(preferences.recognitionEngineMode)
                                                    )
                                                }
                                            )

                                            LaunchedEffect(
                                                commuteViewModel,
                                                preferences.alignerStrictness,
                                                preferences.hesitationThresholdSeconds,
                                                preferences.selectedTranslationKey
                                            ) {
                                                commuteViewModel.syncLivePreferences(
                                                    defaultHideMode = HideMode.HIDE_UPCOMING,
                                                    strictness = preferences.alignerStrictness,
                                                    hesitationSeconds = preferences.hesitationThresholdSeconds,
                                                    handsFreeWhisper = true,
                                                    translationKey = preferences.selectedTranslationKey
                                                )
                                            }

                                            CommuteMurajaahScreen(
                                                viewModel = commuteViewModel,
                                                audioPlayer = audioPlayer,
                                                preferences = preferences,
                                                onNavigateBack = navigateBack
                                            )
                                        }
                                    }
                                }
                            }

                            // Home: bottom-docked floating liquid-glass Search pill (NO bottom nav tabs)
                            if (isOnHome && !glassTunerState.showPanel) {
                                CompositionLocalProvider(
                                    LocalGlassTunerState provides glassTunerState
                                ) {
                                    FloatingLiquidGlassSearchPill(
                                        hazeState = dockHazeState,
                                        backdrop = contentGlassBackdrop,
                                        onClick = {
                                            navController.navigate(IkhfaRoutes.ROUTE_SEARCH) {
                                                launchSingleTop = true
                                            }
                                        },
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                }
                            }

                            // Inner Hubs (< 600.dp): Dynamic Contextual Liquid-Glass Bottom Dock
                            if (showFloatingDock && !glassTunerState.showPanel) {
                                CompositionLocalProvider(
                                    LocalGlassTunerState provides glassTunerState
                                ) {
                                    FloatingLiquidGlassBottomDock(
                                        destinations = dockDestinations,
                                        selectedId = selectedDockId,
                                        hazeState = dockHazeState,
                                        backdrop = contentGlassBackdrop,
                                        onSelect = onSelectContextualDock,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                }
                            }

                            if (glassTunerState.showPanel) {
                                Column(
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (isOnHome) {
                                        CompositionLocalProvider(
                                            LocalGlassTunerState provides glassTunerState
                                        ) {
                                            FloatingLiquidGlassSearchPill(
                                                hazeState = dockHazeState,
                                                backdrop = contentGlassBackdrop,
                                                applyBottomPadding = false,
                                                onClick = {
                                                    navController.navigate(IkhfaRoutes.ROUTE_SEARCH) {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    GlassTunerPanel(
                                        tuner = glassTunerState,
                                        themeMode = preferences.themeMode,
                                        colorPalette = preferences.colorPalette,
                                        onThemeModeChange = preferencesViewModel::setThemeMode,
                                        onColorPaletteChange = preferencesViewModel::setColorPalette,
                                        onDismiss = { glassTunerState.showPanel = false }
                                    )
                                }
                            }

                            AppUpdateBanner(
                                state = appUpdateState,
                                dismissed = appUpdateBannerDismissed,
                                onStartUpdate = {
                                    appUpdateController.startFlexibleUpdate(playUpdateLauncher)
                                },
                                onCompleteUpdate = {
                                    appUpdateController.completeDownloadedUpdate()
                                },
                                onDismiss = { appUpdateController.dismissBanner() },
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }
                    }
                }
            }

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
}
