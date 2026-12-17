package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.data.AssetLatinTransliterationRepository
import com.example.data.AssetQuranRepository
import com.example.data.AudioDownloadManager
import com.example.data.AudioServiceBridge
import com.example.data.DataStoreUserPreferencesRepository
import com.example.data.DefaultMadinahLineLayoutRepository
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HadithRepository
import com.example.data.MadinahLineLayoutRepository
import com.example.data.MutashabihatRepository
import com.example.data.QuranEncTranslationRepository
import com.example.data.RecognitionEngineMode
import com.example.data.TafsirRepository
import com.example.puzzle.DataStorePuzzleProgressRepository
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.example.memorization.MemorizationDatabase
import com.example.memorization.MemorizationRepository
import com.example.recognition.GeminiBackend
import com.example.recognition.GeminiRecognitionEngine
import com.example.recognition.GeminiTajweedCoachEngine
import com.example.recognition.OnDeviceRecognitionEngine
import com.example.recognition.TajweedCoachEngine
import com.example.recognition.configureAppCheck
import com.example.ui.IkhfaApp
import com.example.update.AppUpdateController
import com.example.widget.IkhfaWidgetProvider
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private lateinit var sharedHttpClient: OkHttpClient
    private lateinit var quranRepository: AssetQuranRepository
    private lateinit var madinahLineLayoutRepository: MadinahLineLayoutRepository
    private lateinit var translationRepository: QuranEncTranslationRepository
    private lateinit var latinTransliterationRepository: AssetLatinTransliterationRepository
    private lateinit var puzzleProgressRepository: DataStorePuzzleProgressRepository
    private lateinit var hadithRepository: HadithRepository
    private lateinit var tafsirRepository: TafsirRepository
    private lateinit var memorizationRepository: MemorizationRepository
    private lateinit var mutashabihatRepository: MutashabihatRepository
    private lateinit var preferencesRepository: DataStoreUserPreferencesRepository
    private lateinit var audioPlayer: EveryAyahAudioPlayer
    private lateinit var audioDownloadManager: AudioDownloadManager
    private lateinit var tajweedCoachEngine: TajweedCoachEngine
    private lateinit var appUpdateController: AppUpdateController
    private var openReviewRequestTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        sharedHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()

        quranRepository = AssetQuranRepository(applicationContext)
        madinahLineLayoutRepository = DefaultMadinahLineLayoutRepository(applicationContext, sharedHttpClient)
        translationRepository = QuranEncTranslationRepository(applicationContext, sharedHttpClient)
        latinTransliterationRepository = AssetLatinTransliterationRepository(applicationContext)
        puzzleProgressRepository = DataStorePuzzleProgressRepository(applicationContext)
        hadithRepository = HadithRepository(applicationContext, sharedHttpClient)
        tafsirRepository = TafsirRepository(applicationContext, sharedHttpClient)
        memorizationRepository = MemorizationRepository(
            MemorizationDatabase.getInstance(applicationContext).memorizationDao()
        )
        mutashabihatRepository = MutashabihatRepository(quranRepository)
        preferencesRepository = DataStoreUserPreferencesRepository(applicationContext)
        audioPlayer = EveryAyahAudioPlayer(applicationContext, sharedHttpClient)
        audioDownloadManager = AudioDownloadManager(applicationContext, quranRepository, sharedHttpClient)
        tajweedCoachEngine = GeminiTajweedCoachEngine(applicationContext, sharedHttpClient)
        appUpdateController = AppUpdateController(applicationContext, httpClient = sharedHttpClient)

        lifecycleScope.launch {
            runCatching {
                val surahs = quranRepository.getSurahs()
                val surahNames = surahs.associate { it.number to it.transliteration }
                val arabicNames = surahs.associate { it.number to it.arabicName }
                AudioServiceBridge.surahNameProvider = { num -> surahNames[num] ?: "Surah $num" }
                AudioServiceBridge.surahArabicNameProvider = { num -> arabicNames[num].orEmpty() }
            }
        }

        if (intent?.getBooleanExtra(IkhfaWidgetProvider.EXTRA_OPEN_REVIEW, false) == true) {
            openReviewRequestTick = 1
        }

        setContent {
            IkhfaApp(
                appContext = applicationContext,
                quranRepository = quranRepository,
                madinahLineLayoutRepository = madinahLineLayoutRepository,
                translationRepository = translationRepository,
                latinTransliterationRepository = latinTransliterationRepository,
                puzzleProgressRepository = puzzleProgressRepository,
                hadithRepository = hadithRepository,
                tafsirRepository = tafsirRepository,
                memorizationRepository = memorizationRepository,
                mutashabihatRepository = mutashabihatRepository,
                preferencesRepository = preferencesRepository,
                audioPlayer = audioPlayer,
                audioDownloadManager = audioDownloadManager,
                tajweedCoachEngine = tajweedCoachEngine,
                appUpdateController = appUpdateController,
                recognitionEngineFactory = { mode ->
                    when (mode) {
                        RecognitionEngineMode.GEMINI_CLOUD -> {
                            if (GeminiBackend.isGeminiAvailable(applicationContext)) {
                                GeminiRecognitionEngine(applicationContext, sharedHttpClient)
                            } else {
                                OnDeviceRecognitionEngine(applicationContext, preferOffline = false)
                            }
                        }
                        RecognitionEngineMode.ON_DEVICE_OFFLINE ->
                            OnDeviceRecognitionEngine(applicationContext, preferOffline = true)
                    }
                },
                openReviewRequestTick = openReviewRequestTick,
                onDarkThemeChanged = { isDark ->
                    val style = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = style,
                        navigationBarStyle = style
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(IkhfaWidgetProvider.EXTRA_OPEN_REVIEW, false)) {
            openReviewRequestTick += 1
        }
    }

    override fun onResume() {
        super.onResume()
        if (::appUpdateController.isInitialized) {
            appUpdateController.onActivityResumed()
        }
    }

    override fun onStop() {
        super.onStop()
        IkhfaWidgetProvider.requestUpdate(applicationContext)
    }

    override fun onDestroy() {
        if (::audioPlayer.isInitialized) {
            audioPlayer.release()
        }
        if (::appUpdateController.isInitialized) {
            appUpdateController.dispose()
        }
        super.onDestroy()
    }
}
