package com.example.ui.shell

import android.content.Context
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.ActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import com.example.data.AudioDownloadManager
import com.example.data.AudioPlaybackState
import com.example.data.BatchAudioDownloadState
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
import com.example.data.TranslationMeta
import com.example.data.TranslationRepository
import com.example.data.TranslationUpdateResult
import com.example.data.UserPreferencesRepository
import com.example.data.WordTimingRepository
import com.example.data.hadithbooks.HadithBooksSource
import com.example.memorization.MemorizationRepository
import com.example.memorization.ReviewQueueItem
import com.example.recognition.RecognitionEngine
import com.example.recognition.TajweedCoachEngine
import com.example.ui.BackupOperationState
import com.example.ui.PreferencesViewModel
import com.example.ui.components.HadithHubTab
import com.example.ui.components.MemorizationHubTab
import com.example.ui.components.PracticeHubTab
import com.example.ui.components.SettingsHubTab
import com.example.ui.home.JuzStrength
import com.example.ui.navigation.IkhfaRoutes
import com.example.update.AppUpdateController
import com.example.update.AppUpdateUiState

/**
 * What the route files need from the app: repositories, the state shared between screens and the
 * ways back. Changing state is read through [State], so a route always sees the current value.
 */
@Stable
internal class AppShell(
    val navController: NavHostController,
    val appContext: Context,
    val quranRepository: QuranRepository,
    val madinahLineLayoutRepository: MadinahLineLayoutRepository?,
    val translationRepository: TranslationRepository,
    val latinTransliterationRepository: LatinTransliterationRepository,
    val hadithRepository: HadithRepository,
    val hadithBooksRepository: HadithBooksSource,
    val tafsirRepository: TafsirRepository,
    val memorizationRepository: MemorizationRepository,
    val mutashabihatRepository: MutashabihatRepository,
    val preferencesRepository: UserPreferencesRepository,
    val preferencesViewModel: PreferencesViewModel,
    val audioPlayer: EveryAyahAudioPlayer,
    val wordTimingRepository: WordTimingRepository? = null,
    val audioDownloadManager: AudioDownloadManager,
    val tajweedCoachEngine: TajweedCoachEngine,
    val appUpdateController: AppUpdateController,
    val recognitionEngineFactory: (RecognitionEngineMode) -> RecognitionEngine,
    val playUpdateLauncher: ManagedActivityResultLauncher<IntentSenderRequest, ActivityResult>,
    preferences: State<ReaderPreferences>,
    availableTranslations: State<List<TranslationMeta>>,
    isCheckingUpdates: State<Boolean>,
    lastUpdateResult: State<TranslationUpdateResult?>,
    appUpdateState: State<AppUpdateUiState>,
    backupState: State<BackupOperationState>,
    audioDownloadState: State<BatchAudioDownloadState>,
    audioPlayerState: State<AudioPlaybackState>,
    allSurahs: State<List<SurahInfo>>,
    surahByNumber: State<Map<Int, SurahInfo>>,
    dueReviewQueue: State<List<ReviewQueueItem>>,
    effectiveStreakDays: State<Int>,
    offlineHadithCount: State<Int>,
    homeJuzStrengths: State<List<JuzStrength>>,
    quranQueueSelectMode: MutableState<Boolean>,
    memorizationTab: MutableState<MemorizationHubTab>,
    practiceTab: MutableState<PracticeHubTab>,
    hadithTab: MutableState<HadithHubTab>,
    settingsTab: MutableState<SettingsHubTab>,
    showAppearanceSheet: MutableState<Boolean>,
    showAboutDialog: MutableState<Boolean>,
    val navigateBack: () -> Unit,
    val navigateBackToHome: () -> Unit
) {
    val preferences by preferences
    val availableTranslations by availableTranslations
    val isCheckingUpdates by isCheckingUpdates
    val lastUpdateResult by lastUpdateResult
    val appUpdateState by appUpdateState
    val backupState by backupState
    val audioDownloadState by audioDownloadState
    val audioPlayerState by audioPlayerState
    val allSurahs by allSurahs
    val surahByNumber by surahByNumber
    val dueReviewQueue by dueReviewQueue
    val effectiveStreakDays by effectiveStreakDays
    val offlineHadithCount by offlineHadithCount
    val homeJuzStrengths by homeJuzStrengths

    var quranQueueSelectMode by quranQueueSelectMode
    var memorizationTab by memorizationTab
    var practiceTab by practiceTab
    var hadithTab by hadithTab
    var settingsTab by settingsTab
    var showAppearanceSheet by showAppearanceSheet
    var showAboutDialog by showAboutDialog

    /** Opens the Reader where reading stopped. */
    val resumeReading: () -> Unit = {
        this.quranQueueSelectMode = false
        val bookmark = this.preferences.bookmark
        navController.navigate(
            IkhfaRoutes.readerRoute(
                surahNumber = bookmark?.surahNumber ?: 1,
                initialAyah = bookmark?.ayahNumber ?: 1
            )
        )
    }
}
