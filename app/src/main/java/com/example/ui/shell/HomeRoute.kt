package com.example.ui.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.data.hadithbooks.HadithBookState
import com.example.ui.components.MemorizationHubTab
import com.example.ui.components.PracticeHubTab
import com.example.ui.components.SettingsHubTab
import com.example.ui.hadith.defaultHadithTab
import com.example.ui.home.BentoHomeScreen
import com.example.ui.home.BentoHomeUiState
import com.example.ui.home.juzStrengths
import com.example.ui.navigation.IkhfaRoutes

/** Home. No bottom bar; its search button is part of the screen. */
internal fun NavGraphBuilder.homeRoute(shell: AppShell) {
    with(shell) {
        // Start destination.
        composable(route = IkhfaRoutes.ROUTE_HOME) {
            val bm = preferences.bookmark
            val bookStates by hadithBooksRepository.states.collectAsStateWithLifecycle()
            val downloadedBooks = hadithBooksRepository.catalog.indices
                .filter { bookStates?.get(hadithBooksRepository.catalog[it].key) is HadithBookState.Ready }
                .toSet()
            val bmSurahName = bm?.let { surahByNumber[it.surahNumber]?.transliteration }
            BentoHomeScreen(
                uiState = BentoHomeUiState(
                    lastReadSurahNumber = bm?.surahNumber,
                    lastReadSurahName = bmSurahName,
                    lastReadAyah = bm?.ayahNumber,
                    dueReviewCount = dueReviewQueue.size,
                    firstDueReview = dueReviewQueue.firstOrNull(),
                    firstDueSurahName = dueReviewQueue.firstOrNull()
                        ?.let { surahByNumber[it.surah]?.transliteration },
                    streakDays = effectiveStreakDays,
                    offlineHadithCount = offlineHadithCount,
                    juzStrengths = homeJuzStrengths,
                    downloadedBooks = downloadedBooks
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
                onStartReview = { surah, start, end ->
                    audioPlayer.stop()
                    navController.navigate(
                        IkhfaRoutes.reciteRoute(surah, start, end)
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
                onOpenHadithHub = {
                    hadithTab = defaultHadithTab(hadithBooksRepository.states.value)
                    navController.navigate(IkhfaRoutes.hadithRoute()) {
                        launchSingleTop = true
                    }
                },
                onOpenSearch = {
                    navController.navigate(IkhfaRoutes.ROUTE_SEARCH) {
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
    }
}
