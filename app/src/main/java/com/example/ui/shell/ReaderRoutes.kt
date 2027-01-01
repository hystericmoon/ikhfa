package com.example.ui.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.ui.components.SettingsHubTab
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.reader.ReaderScreen
import com.example.ui.reader.ReaderViewModel

/** The Reader and Mushaf page (track B). */
internal fun NavGraphBuilder.readerRoutes(shell: AppShell) {
    with(shell) {
        // Reader and Mushaf page.
        composable(
            route = IkhfaRoutes.ROUTE_READER,
            arguments = listOf(
                navArgument(IkhfaRoutes.ARG_SURAH_NUMBER) { type = NavType.IntType },
                navArgument(IkhfaRoutes.ARG_INITIAL_AYAH) {
                    type = NavType.IntType
                    defaultValue = 1
                },
                navArgument(IkhfaRoutes.ARG_LAYOUT_SWITCH) {
                    type = NavType.BoolType
                    defaultValue = false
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
                    preferencesRepository,
                    wordTimingRepository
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
                        preferencesRepository = preferencesRepository,
                        wordTimingRepository = wordTimingRepository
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
                openedByLayoutSwitch =
                    entry.arguments?.getBoolean(IkhfaRoutes.ARG_LAYOUT_SWITCH) ?: false,
                onSwitchToListAt = { targetSurah, targetAyah ->
                    navController.navigate(
                        IkhfaRoutes.readerRoute(targetSurah, targetAyah, layoutSwitch = true)
                    ) {
                        popUpTo(IkhfaRoutes.ROUTE_READER) { inclusive = true }
                    }
                },
                onOpenAppearance = { showAppearanceSheet = true },
                onOpenSettings = {
                    settingsTab = SettingsHubTab.STYLE_PROFILES
                    navController.navigate(IkhfaRoutes.ROUTE_READER_SETTINGS)
                },
                onOpenBookHadith = { ref ->
                    navController.navigate(IkhfaRoutes.bookHadithRoute(ref))
                }
            )
        }
    }
}
