package com.example

import android.content.Context
import com.example.data.AcousticContourRepository
import com.example.data.AssetAcousticContourRepository
import com.example.data.AssetConceptSearchRepository
import com.example.data.AssetLatinTransliterationRepository
import com.example.data.AssetMutashabihatTrapsRepository
import com.example.data.AssetQuranHadithLinkRepository
import com.example.data.AssetQuranRepository
import com.example.data.AssetSurahSectionRepository
import com.example.data.AssetWordMeaningRepository
import com.example.data.AssetWordTimingRepository
import com.example.data.AudioDownloadManager
import com.example.data.ConceptSearchRepository
import com.example.data.MutashabihatTrapsRepository
import com.example.data.QuranHadithLinkRepository
import com.example.data.SurahSectionRepository
import com.example.data.WordMeaningRepository
import com.example.data.WordTimingRepository
import com.example.data.AudioServiceBridge
import com.example.data.DataStoreUserPreferencesRepository
import com.example.data.DefaultMadinahLineLayoutRepository
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HadithRepository
import com.example.data.MadinahLineLayoutRepository
import com.example.data.MutashabihatRepository
import com.example.data.QuranEncTranslationRepository
import com.example.data.TafsirRepository
import com.example.data.hadithbooks.HadithBooksRepository
import com.example.data.hadithbooks.hadithTransfer
import com.example.memorization.MemorizationDatabase
import com.example.memorization.MemorizationRepository
import com.example.recognition.GeminiTajweedCoachEngine
import com.example.recognition.TajweedCoachEngine
import com.example.update.AppUpdateController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Process-wide owner of the app's repositories and controllers, so that Activity recreation
 * does not rebuild them or cut off playback and downloads. Members are lazy so that a broadcast
 * receiver only pays for what it uses.
 */
class IkhfaAppGraph private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    val quranRepository: AssetQuranRepository by lazy { AssetQuranRepository(appContext) }
    val madinahLineLayoutRepository: MadinahLineLayoutRepository by lazy {
        DefaultMadinahLineLayoutRepository(appContext, httpClient)
    }
    val translationRepository by lazy { QuranEncTranslationRepository(appContext, httpClient) }
    val latinTransliterationRepository by lazy { AssetLatinTransliterationRepository(appContext) }
    val hadithRepository by lazy { HadithRepository(appContext, httpClient) }
    val hadithBooksRepository by lazy {
        // Outside Android's backup: it can be downloaded again and would blow the backup quota.
        HadithBooksRepository(
            directory = File(appContext.noBackupFilesDir, "hadith_books"),
            downloadDirectory = File(appContext.noBackupFilesDir, "hadith_books/downloads"),
            fetch = { url -> httpClient.hadithTransfer(url) },
            scope = scope
        )
    }
    val tafsirRepository by lazy { TafsirRepository(appContext, httpClient) }
    val memorizationRepository by lazy {
        MemorizationRepository(MemorizationDatabase.getInstance(appContext).memorizationDao())
    }
    val mutashabihatRepository by lazy { MutashabihatRepository(quranRepository) }
    val preferencesRepository by lazy { DataStoreUserPreferencesRepository(appContext) }
    val audioPlayer: EveryAyahAudioPlayer by lazy {
        loadSurahNames()
        EveryAyahAudioPlayer(appContext, httpClient)
    }
    val wordTimingRepository: WordTimingRepository by lazy {
        AssetWordTimingRepository(appContext)
    }
    val acousticContourRepository: AcousticContourRepository by lazy {
        AssetAcousticContourRepository(appContext)
    }
    val mutashabihatTrapsRepository: MutashabihatTrapsRepository by lazy {
        AssetMutashabihatTrapsRepository(appContext)
    }
    val conceptSearchRepository: ConceptSearchRepository by lazy {
        AssetConceptSearchRepository(appContext)
    }
    val wordMeaningRepository: WordMeaningRepository by lazy {
        AssetWordMeaningRepository(appContext)
    }
    val quranHadithLinkRepository: QuranHadithLinkRepository by lazy {
        AssetQuranHadithLinkRepository(appContext)
    }
    val surahSectionRepository: SurahSectionRepository by lazy {
        AssetSurahSectionRepository(appContext)
    }
    val audioDownloadManager by lazy { AudioDownloadManager(appContext, quranRepository, httpClient) }
    val tajweedCoachEngine: TajweedCoachEngine by lazy { GeminiTajweedCoachEngine(appContext, httpClient) }
    val appUpdateController by lazy { AppUpdateController(appContext, httpClient = httpClient) }

    private fun loadSurahNames() {
        scope.launch {
            runCatching {
                val surahs = quranRepository.getSurahs()
                val surahNames = surahs.associate { it.number to it.transliteration }
                val arabicNames = surahs.associate { it.number to it.arabicName }
                AudioServiceBridge.surahNameProvider = { num -> surahNames[num] ?: "Surah $num" }
                AudioServiceBridge.surahArabicNameProvider = { num -> arabicNames[num].orEmpty() }
            }
        }
    }

    companion object {
        @Volatile
        private var instance: IkhfaAppGraph? = null

        fun get(context: Context): IkhfaAppGraph =
            instance ?: synchronized(this) {
                instance ?: IkhfaAppGraph(context.applicationContext).also { instance = it }
            }
    }
}
