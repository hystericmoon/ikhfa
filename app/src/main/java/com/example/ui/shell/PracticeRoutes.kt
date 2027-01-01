package com.example.ui.shell

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.data.HideMode
import com.example.ui.memorization.MemorizationScreen
import com.example.ui.memorization.MemorizationViewModel
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.practice.PracticeHubScreen
import com.example.ui.recite.CommuteMurajaahScreen
import com.example.ui.recite.ReciteScreen
import com.example.ui.recite.ReciteViewModel
import kotlinx.coroutines.flow.map

/** Memorize, map, Practice, Recite and Commute (track C). */
internal fun NavGraphBuilder.practiceRoutes(shell: AppShell) {
    with(shell) {
        // Memorize and map.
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
                onSelectTab = { memorizationTab = it },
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

        // Practice.
        composable(route = IkhfaRoutes.ROUTE_PRACTICE) {
            val memViewModel: MemorizationViewModel = viewModel(
                factory = remember(quranRepository, memorizationRepository) {
                    MemorizationViewModel.Factory(quranRepository, memorizationRepository)
                }
            )
            PracticeHubScreen(
                activeTab = practiceTab,
                onSelectTab = { practiceTab = it },
                surahs = allSurahs,
                preferences = preferences,
                memorizationViewModel = memViewModel,
                onChangeHideMode = preferencesViewModel::setDefaultHideMode,
                onToggleWhisperHints = preferencesViewModel::setHandsFreeWhisperEnabled,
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
                onOpenReader = { surah, ayah ->
                    navController.navigate(IkhfaRoutes.readerRoute(surah, ayah))
                },
                onNavigateBack = navigateBackToHome
            )
        }

        // Recite session.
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
                    preferences.recognitionEngineMode,
                    wordTimingRepository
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
                        recognitionEngine = recognitionEngineFactory(preferences.recognitionEngineMode),
                        wordTimingRepository = wordTimingRepository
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

        // Commute.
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
                    preferences.recognitionEngineMode,
                    wordTimingRepository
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
                        recognitionEngine = recognitionEngineFactory(preferences.recognitionEngineMode),
                        wordTimingRepository = wordTimingRepository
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
