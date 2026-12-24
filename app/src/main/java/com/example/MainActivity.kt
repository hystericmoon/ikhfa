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
import com.example.data.RecognitionEngineMode
import com.example.recognition.GeminiBackend
import com.example.recognition.GeminiRecognitionEngine
import com.example.recognition.OnDeviceRecognitionEngine
import com.example.recognition.configureAppCheck
import com.example.ui.IkhfaApp
import com.example.widget.IkhfaWidgetProvider

class MainActivity : ComponentActivity() {

    private lateinit var graph: IkhfaAppGraph
    private var openReviewRequestTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        graph = IkhfaAppGraph.get(this)
        // Locals so that nothing retained by ViewModels captures this Activity.
        val appContext = applicationContext
        val httpClient = graph.httpClient

        // IkhfaApp remembers which tick it handled across recreation, so the tick must survive too.
        openReviewRequestTick = savedInstanceState?.getInt(KEY_REVIEW_TICK) ?: 0
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory &&
            intent.getBooleanExtra(IkhfaWidgetProvider.EXTRA_OPEN_REVIEW, false)
        ) {
            openReviewRequestTick = 1
        }

        setContent {
            IkhfaApp(
                appContext = appContext,
                quranRepository = graph.quranRepository,
                madinahLineLayoutRepository = graph.madinahLineLayoutRepository,
                translationRepository = graph.translationRepository,
                latinTransliterationRepository = graph.latinTransliterationRepository,
                puzzleProgressRepository = graph.puzzleProgressRepository,
                hadithRepository = graph.hadithRepository,
                hadithBooksRepository = graph.hadithBooksRepository,
                tafsirRepository = graph.tafsirRepository,
                memorizationRepository = graph.memorizationRepository,
                mutashabihatRepository = graph.mutashabihatRepository,
                preferencesRepository = graph.preferencesRepository,
                audioPlayer = graph.audioPlayer,
                audioDownloadManager = graph.audioDownloadManager,
                tajweedCoachEngine = graph.tajweedCoachEngine,
                appUpdateController = graph.appUpdateController,
                recognitionEngineFactory = { mode ->
                    when (mode) {
                        RecognitionEngineMode.GEMINI_CLOUD -> {
                            if (GeminiBackend.isGeminiAvailable(appContext)) {
                                GeminiRecognitionEngine(appContext, httpClient)
                            } else {
                                OnDeviceRecognitionEngine(appContext, preferOffline = false)
                            }
                        }
                        RecognitionEngineMode.ON_DEVICE_OFFLINE ->
                            OnDeviceRecognitionEngine(appContext, preferOffline = true)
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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_REVIEW_TICK, openReviewRequestTick)
    }

    override fun onResume() {
        super.onResume()
        if (::graph.isInitialized) {
            graph.appUpdateController.onActivityResumed()
        }
    }

    override fun onStop() {
        super.onStop()
        IkhfaWidgetProvider.requestUpdate(applicationContext)
    }

    override fun onDestroy() {
        // The graph outlives the Activity: recreation keeps playback and downloads running.
        if (isFinishing && ::graph.isInitialized) {
            graph.audioPlayer.stop()
        }
        super.onDestroy()
    }

    private companion object {
        const val KEY_REVIEW_TICK = "open_review_request_tick"
    }
}
