package com.example.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.AppThemeMode
import com.example.data.AudioDownloadManager
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HadithRepository
import com.example.data.LatinTransliterationRepository
import com.example.data.MadinahLineLayoutRepository
import com.example.data.MutashabihatRepository
import com.example.data.QuranRepository
import com.example.data.RecognitionEngineMode
import com.example.data.SurahInfo
import com.example.data.TafsirRepository
import com.example.data.TranslationRepository
import com.example.data.UserPreferencesRepository
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import com.example.puzzle.PuzzleProgressRepository
import com.example.puzzle.PuzzleProgressSnapshot
import com.example.puzzle.SurahPuzzleEngine
import com.example.recognition.RecognitionEngine
import com.example.recognition.TajweedCoachEngine
import com.example.ui.components.AboutDialog
import com.example.ui.components.AppUpdateBanner
import com.example.ui.components.DisplaySettingsSheet
import com.example.update.AppUpdateController
import com.example.ui.hadith.HadithScreen
import com.example.ui.hadith.HadithViewModel
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.localization.lString
import com.example.ui.memorization.ImamTestScreen
import com.example.ui.memorization.MasteryMapScreen
import com.example.ui.memorization.MemorizationScreen
import com.example.ui.memorization.MemorizationViewModel
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.onboarding.OnboardingScreen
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

/**
 * Extra bottom clearance needed by scrollable content on the 4 top-level tabs so items scroll
 * cleanly behind and above the floating liquid-glass pill dock (plus system navigation bar).
 */
val LocalBottomDockClearance = compositionLocalOf { 0.dp }

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_TABS = listOf(
    TopLevelTab(
        route = IkhfaRoutes.ROUTE_SURAH_LIST,
        labelRes = R.string.nav_read,
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_tab_read"
    ),
    TopLevelTab(
        route = IkhfaRoutes.ROUTE_HADITH,
        labelRes = R.string.nav_hadith,
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        testTag = "nav_tab_hadith"
    ),
    TopLevelTab(
        route = IkhfaRoutes.ROUTE_REVIEW,
        labelRes = R.string.nav_review,
        selectedIcon = Icons.Filled.Schedule,
        unselectedIcon = Icons.Outlined.Schedule,
        testTag = "nav_tab_review"
    ),
    TopLevelTab(
        route = IkhfaRoutes.ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
)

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
    onDarkThemeChanged: (Boolean) -> Unit = {}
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
    val preferences by preferencesViewModel.preferences.collectAsStateWithLifecycle()
    val availableTranslations by preferencesViewModel.availableTranslations.collectAsStateWithLifecycle()
    val isCheckingUpdates by preferencesViewModel.isCheckingTranslationUpdates.collectAsStateWithLifecycle()
    val lastUpdateResult by preferencesViewModel.lastUpdateResult.collectAsStateWithLifecycle()
    val backupState by preferencesViewModel.backupState.collectAsStateWithLifecycle()
    val audioDownloadState by audioDownloadManager.state.collectAsStateWithLifecycle()
    val allMemorization by memorizationRepository.allMemorization.collectAsStateWithLifecycle(initialValue = emptyMap())
    val puzzleProgress by puzzleProgressRepository.progress.collectAsStateWithLifecycle(initialValue = PuzzleProgressSnapshot())
    val appUpdateState by appUpdateController.uiState.collectAsStateWithLifecycle()
    val appUpdateBannerDismissed by appUpdateController.bannerDismissed.collectAsStateWithLifecycle()

    var allSurahs by remember { mutableStateOf<List<SurahInfo>>(emptyList()) }
    LaunchedEffect(quranRepository) {
        allSurahs = runCatching { quranRepository.getSurahs() }.getOrDefault(emptyList())
    }
    val juz30PuzzleStars = remember(allSurahs, puzzleProgress) {
        allSurahs.filter { it.number in SurahPuzzleEngine.JUZ_30_SURAH_RANGE }
            .sumOf { surah ->
                val stages = SurahPuzzleEngine.computeStages(surah.number, surah.ayahCount)
                puzzleProgress.starsForSurah(surah.number, stages.size)
            }
    }
    LaunchedEffect(preferences.audioDownloadWifiOnly) {
        audioDownloadManager.setWifiOnly(preferences.audioDownloadWifiOnly)
    }
    val audioPlayerState by audioPlayer.state.collectAsStateWithLifecycle()
    var wasDownloadingSurah by remember { mutableStateOf(false) }
    LaunchedEffect(audioPlayerState.downloadProgress) {
        val isDownloadingNow = audioPlayerState.downloadProgress != null
        if (wasDownloadingSurah && !isDownloadingNow) {
            audioDownloadManager.refreshStorageStats()
        }
        wasDownloadingSurah = isDownloadingNow
    }

    val playUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { _ ->
        // InstallStateUpdatedListener in AppUpdateController receives download/cancel/install progress
    }

    // Automatic built-in update check on launch (respects user toggle, Wi-Fi preference & 12h cooldown)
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

    // Keep audio player defaults synced synchronously without coroutine overhead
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
            val showTopLevelNav = currentRoute in setOf(
                IkhfaRoutes.ROUTE_SURAH_LIST,
                IkhfaRoutes.ROUTE_HADITH,
                IkhfaRoutes.ROUTE_REVIEW,
                IkhfaRoutes.ROUTE_SETTINGS
            )

            // Deep-link from Home Screen Widget into Review tab (cold launch and warm onNewIntent)
            var handledWidgetTick by rememberSaveable { mutableStateOf(0) }
            LaunchedEffect(openReviewRequestTick) {
                if (openReviewRequestTick > handledWidgetTick) {
                    handledWidgetTick = openReviewRequestTick
                    navController.navigate(IkhfaRoutes.ROUTE_REVIEW) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            val navigateToTab: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (showTopLevelNav && useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            val railColors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TOP_LEVEL_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    colors = railColors,
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = lString(tab.labelRes)
                                        )
                                    },
                                    label = { Text(lString(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    val bottomDockClearance = if (showTopLevelNav && !useNavRail) {
                        navBarsBottom + 90.dp
                    } else {
                        navBarsBottom + 16.dp
                    }
                    val dockHazeState = rememberHazeState()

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
                                LocalBottomDockClearance provides bottomDockClearance
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .hazeSource(state = dockHazeState)
                                ) {
                                    NavHost(
                                        navController = navController,
                                        startDestination = IkhfaRoutes.ROUTE_SURAH_LIST
                                    ) {
                                        composable(route = IkhfaRoutes.ROUTE_SURAH_LIST) {
                                            val listViewModel: SurahListViewModel = viewModel(
                                                factory = remember(quranRepository) {
                                                    SurahListViewModel.Factory(quranRepository)
                                                }
                                            )
                                            SurahListScreen(
                                                viewModel = listViewModel,
                                                bookmark = preferences.bookmark,
                                                audioState = audioPlayerState,
                                                onOpenSurah = { surahNumber, initialAyah ->
                                                    navController.navigate(
                                                        IkhfaRoutes.readerRoute(surahNumber, initialAyah)
                                                    )
                                                },
                                                onClearBookmark = preferencesViewModel::clearBookmark,
                                                onOpenUnifiedSearch = {
                                                    navController.navigate(IkhfaRoutes.ROUTE_SEARCH)
                                                },
                                                onOpenAppearance = { showAppearanceSheet = true },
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
                                        onOpenHadithLibrary = {
                                            navigateToTab(IkhfaRoutes.ROUTE_HADITH)
                                        },
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }

                                composable(route = IkhfaRoutes.ROUTE_HADITH) {
                                    val hadithViewModel: HadithViewModel = viewModel(
                                        factory = remember(hadithRepository, preferences.language) {
                                            HadithViewModel.Factory(hadithRepository, preferences.language)
                                        }
                                    )
                                    HadithScreen(
                                        viewModel = hadithViewModel,
                                        preferences = preferences,
                                        recognitionEngineFactory = {
                                            recognitionEngineFactory(preferences.recognitionEngineMode)
                                        }
                                    )
                                }

                                composable(route = IkhfaRoutes.ROUTE_REVIEW) {
                                    val memViewModel: MemorizationViewModel = viewModel(
                                        factory = remember(quranRepository, memorizationRepository) {
                                            MemorizationViewModel.Factory(quranRepository, memorizationRepository)
                                        }
                                    )
                                    MemorizationScreen(
                                        viewModel = memViewModel,
                                        preferences = preferences,
                                        onUpdateDailyGoal = preferencesViewModel::setDailyGoal,
                                        onActivateStreakShield = preferencesViewModel::activateStreakShield,
                                        onStartReviewRecite = { surah, start, end ->
                                            navController.navigate(
                                                IkhfaRoutes.reciteRoute(surah, start, end)
                                            )
                                        },
                                        onOpenCommuteReview = { surah, start, end ->
                                            audioPlayer.stop()
                                            navController.navigate(
                                                IkhfaRoutes.commuteRoute(surah, start, end)
                                            )
                                        },
                                        onOpenImamTest = {
                                            navController.navigate(IkhfaRoutes.ROUTE_IMAM_TEST)
                                        },
                                        onOpenMasteryMap = {
                                            navController.navigate(IkhfaRoutes.ROUTE_MASTERY_MAP)
                                        },
                                        juz30PuzzleStars = juz30PuzzleStars,
                                        onOpenSurahPuzzle = {
                                            audioPlayer.stop()
                                            navController.navigate(IkhfaRoutes.ROUTE_SURAH_PUZZLE)
                                        }
                                    )
                                }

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
                                                    preferencesViewModel.preferences.value.selectedTranslationKey
                                                }
                                            )
                                        }
                                    )
                                    SurahPuzzleScreen(
                                        viewModel = puzzleViewModel,
                                        audioPlayer = audioPlayer,
                                        preferences = preferences,
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }

                                composable(route = IkhfaRoutes.ROUTE_MASTERY_MAP) {
                                    val mapViewModel: MemorizationViewModel = viewModel(
                                        factory = remember(quranRepository, memorizationRepository) {
                                            MemorizationViewModel.Factory(quranRepository, memorizationRepository)
                                        }
                                    )
                                    MasteryMapScreen(
                                        viewModel = mapViewModel,
                                        streakShieldUsedEpochDay = preferences.streakShieldUsedEpochDay,
                                        onOpenReader = { s, a ->
                                            navController.navigate(IkhfaRoutes.readerRoute(s, a))
                                        },
                                        onOpenRecite = { s, start, end ->
                                            audioPlayer.stop()
                                            navController.navigate(IkhfaRoutes.reciteRoute(s, start, end))
                                        },
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }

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
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }

                                val renderSettings: @Composable ((() -> Unit)?) -> Unit = { onBack ->
                                    SettingsScreen(
                                        preferences = preferences,
                                        availableTranslations = availableTranslations,
                                        isCheckingUpdates = isCheckingUpdates,
                                        lastUpdateResult = lastUpdateResult,
                                        appUpdateState = appUpdateState,
                                        backupState = backupState,
                                        audioDownloadState = audioDownloadState,
                                        surahs = allSurahs,
                                        onApplyStudyProfile = preferencesViewModel::applyStudyProfile,
                                        onClearStudyProfile = preferencesViewModel::clearStudyProfile,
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
                                        onNavigateBack = onBack
                                    )
                                }

                                composable(route = IkhfaRoutes.ROUTE_SETTINGS) {
                                    renderSettings(null)
                                }

                                composable(route = IkhfaRoutes.ROUTE_READER_SETTINGS) {
                                    renderSettings { navController.popBackStack() }
                                }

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
                                        onNavigateBack = { navController.popBackStack() },
                                        onNavigateToSurah = { nextSurah ->
                                            navController.navigate(IkhfaRoutes.readerRoute(nextSurah, 1)) {
                                                popUpTo(IkhfaRoutes.ROUTE_SURAH_LIST) { inclusive = false }
                                            }
                                        },
                                        onJumpToSurahAyah = { targetSurah, targetAyah ->
                                            navController.navigate(IkhfaRoutes.readerRoute(targetSurah, targetAyah)) {
                                                popUpTo(IkhfaRoutes.ROUTE_SURAH_LIST) { inclusive = false }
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
                                            navController.navigate(IkhfaRoutes.ROUTE_READER_SETTINGS)
                                        }
                                    )
                                }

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
                                        onNavigateBack = { navController.popBackStack() },
                                        onJumpToAyah = { surah, ayah ->
                                            navController.navigate(IkhfaRoutes.readerRoute(surah, ayah)) {
                                                popUpTo(IkhfaRoutes.ROUTE_SURAH_LIST) { inclusive = false }
                                            }
                                        }
                                    )
                                }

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
                                                initialHideMode = com.example.data.HideMode.HIDE_UPCOMING,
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
                                            defaultHideMode = com.example.data.HideMode.HIDE_UPCOMING,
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
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                            }
                                }
                            }

                            if (showTopLevelNav && !useNavRail) {
                                FloatingLiquidGlassBottomDock(
                                    tabs = TOP_LEVEL_TABS,
                                    currentRoute = currentRoute,
                                    hazeState = dockHazeState,
                                    isDark = isDark,
                                    onSelectTab = navigateToTab,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                )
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
                    onTranslationChange = preferencesViewModel::setSelectedTranslationKey,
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

@Composable
private fun FloatingLiquidGlassBottomDock(
    tabs: List<TopLevelTab>,
    currentRoute: String?,
    hazeState: HazeState,
    isDark: Boolean,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dockShape = RoundedCornerShape(999.dp)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val bgColor = MaterialTheme.colorScheme.background

    val glassStyle = remember(surfaceColor, bgColor, isDark) {
        HazeStyle(
            backgroundColor = bgColor,
            tint = HazeTint(
                color = if (!isDark) {
                    surfaceColor.copy(alpha = 0.56f)
                } else {
                    surfaceColor.copy(alpha = 0.60f)
                }
            ),
            blurRadius = 22.dp,
            noiseFactor = 0.04f
        )
    }

    val specularBorder = remember(isDark) {
        Brush.verticalGradient(
            colors = if (!isDark) {
                listOf(
                    Color.White.copy(alpha = 0.88f),
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.60f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.20f)
                )
            }
        )
    }

    Row(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = dockShape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.18f)
            )
            .clip(dockShape)
            .hazeEffect(
                state = hazeState,
                style = glassStyle
            )
            .border(
                width = 1.dp,
                brush = specularBorder,
                shape = dockShape
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("floating_bottom_nav_dock"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val pillColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.90f else 0.92f)
                } else {
                    Color.Transparent
                },
                label = "dock_tab_pill_${tab.route}"
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "dock_tab_content_${tab.route}"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillColor)
                    .clickable(
                        role = Role.Tab,
                        onClick = { onSelectTab(tab.route) }
                    )
                    .padding(horizontal = 4.dp, vertical = 8.dp)
                    .testTag(tab.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = lString(tab.labelRes),
                    tint = contentColor,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = lString(tab.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
