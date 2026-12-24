package com.example.ui.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.surahlist.SurahListScreen
import com.example.ui.surahlist.SurahListViewModel

/** The surah list (track A). */
internal fun NavGraphBuilder.quranRoutes(shell: AppShell) {
    with(shell) {
        // Surah list.
        composable(route = IkhfaRoutes.ROUTE_SURAH_LIST) {
            val listViewModel: SurahListViewModel = viewModel(
                factory = remember(quranRepository, memorizationRepository) {
                    SurahListViewModel.Factory(quranRepository, memorizationRepository)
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
                onStopAudio = { audioPlayer.stop() },
                onResumeReading = resumeReading,
                onToggleQueue = { quranQueueSelectMode = !quranQueueSelectMode },
                onOpenDisplay = { showAppearanceSheet = true }
            )
        }
    }
}
