package com.example.align

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AlignerStrictness
import com.example.data.AssetQuranRepository
import com.example.data.Ayah
import com.example.data.AyahTranslation
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HideMode
import com.example.data.TranslationMeta
import com.example.data.TranslationRepository
import com.example.data.TranslationUpdateResult
import com.example.memorization.MemorizationDatabase
import com.example.memorization.MemorizationRepository
import com.example.recognition.RecognitionErrorType
import com.example.recognition.RecognitionStatus
import com.example.recognition.RecognizedWord
import com.example.recognition.StatusAwareRecognitionEngine
import com.example.ui.recite.ReciteViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecitationSelfTest {

    private val mainDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context
    private lateinit var quranRepo: AssetQuranRepository
    private lateinit var db: MemorizationDatabase
    private lateinit var memRepo: MemorizationRepository

    private class FakeRecognitionEngine : StatusAwareRecognitionEngine {
        private val _words = MutableSharedFlow<RecognizedWord>(extraBufferCapacity = 256)
        override val words: Flow<RecognizedWord> = _words.asSharedFlow()

        private val _status = MutableStateFlow<RecognitionStatus>(RecognitionStatus.Idle)
        override val status: StateFlow<RecognitionStatus> = _status.asStateFlow()

        private val _audioLevel = MutableStateFlow(0f)
        override val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

        var startCount = 0
        var stopCount = 0

        override fun start() {
            startCount++
            _status.value = RecognitionStatus.Listening
        }

        override fun stop() {
            stopCount++
            _status.value = RecognitionStatus.Idle
        }

        fun emitPhrase(phrase: String) {
            val now = System.currentTimeMillis()
            phrase.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { tok ->
                _words.tryEmit(RecognizedWord(tok, now, isFinal = true))
            }
        }

        fun emitError(type: RecognitionErrorType, detail: String? = null) {
            _status.value = RecognitionStatus.Error(type, detail)
        }
    }

    private class NoOpTranslationRepository : TranslationRepository {
        override suspend fun getAvailableTranslations(): List<TranslationMeta> = emptyList()
        override suspend fun getTranslationMeta(key: String): TranslationMeta? = null
        override suspend fun getSurahTranslations(key: String, surah: Int): Map<Int, AyahTranslation> = emptyMap()
        override suspend fun getAyahTranslation(key: String, surah: Int, ayah: Int): AyahTranslation? = null
        override suspend fun checkAndUpdateTranslation(key: String): TranslationUpdateResult =
            TranslationUpdateResult.UpToDate("1.0")
        override suspend fun maybeRunWeeklyWifiUpdate(
            activeKey: String,
            lastCheckedMillis: Long,
            onChecked: suspend (Long) -> Unit
        ) = Unit
    }

    @Before
    fun setup() {
        Dispatchers.setMain(mainDispatcher)
        context = ApplicationProvider.getApplicationContext()
        quranRepo = AssetQuranRepository(context)
        db = Room.inMemoryDatabaseBuilder(context, MemorizationDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        memRepo = MemorizationRepository(db.memorizationDao())
    }

    @After
    fun teardown() {
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun buildExpected(surah: Int, startAyah: Int, endAyah: Int): List<ExpectedWord> {
        val ayat = quranRepo.getAyatForSurah(surah).filter { it.ayah in startAyah..endAyah }
        val expected = mutableListOf<ExpectedWord>()
        var idx = 0
        for (ayah: Ayah in ayat) {
            val count = minOf(ayah.displayWords.size, ayah.matchWords.size)
            for (w in 0 until count) {
                expected.add(
                    ExpectedWord(
                        surah = ayah.surah,
                        ayah = ayah.ayah,
                        wordIndexInAyah = w,
                        globalIndex = idx++,
                        displayWord = ayah.displayWords[w],
                        matchWord = ayah.matchWords[w]
                    )
                )
            }
        }
        return expected
    }

    @Test
    fun `live Gemini transcript of Al-Fatihah 1-7 completes at 100 percent accuracy`() = runBlocking {
        val expected = buildExpected(1, 1, 7)
        val liveChunks = listOf(
            "بسم الله الرحمن الرحيم",
            "الحمد لله رب العالمين",
            "الرحمن الرحيم",
            "مالك يوم الدين",
            "إيَاكَ نَعْبُدُ وَإيَاكَ نَسْتَعِينُ",
            "اهدنا الصراط المستقيم",
            "صراط الذين أنعمت عليهم غير المغضوب عليهم",
            "ولا الضالين"
        )

        for (strictness in AlignerStrictness.entries) {
            val aligner = RecitationAligner(expected, matchThreshold = strictness.matchThreshold)
            liveChunks.forEach { aligner.processSpokenText(it) }
            val snap = aligner.snapshot()
            println("Fatihah [$strictness]: correct=${snap.correctCount}/${snap.totalWords}, skipped=${snap.skippedCount}, wrong=${snap.wrongCount}, complete=${snap.isComplete}")
            assertTrue("Expected complete for $strictness", snap.isComplete)
            assertEquals("Zero wrong for $strictness", 0, snap.wrongCount)
            assertEquals("100% accuracy for $strictness", 100, snap.accuracyPercent)
        }
    }

    @Test
    fun `live Gemini transcript of Bismillah plus Al-Ikhlas 112 completes cleanly`() = runBlocking {
        val expected = buildExpected(112, 1, 4)
        val liveChunks = listOf(
            "بسم الله الرحمن الرحيم",
            "قل هو الله أحد",
            "الله الصمد",
            "لم يلد ولم يولد",
            "ولم يكن له كفوا أحد"
        )
        for (strictness in AlignerStrictness.entries) {
            val aligner = RecitationAligner(expected, matchThreshold = strictness.matchThreshold)
            liveChunks.forEach { aligner.processSpokenText(it) }
            val snap = aligner.snapshot()
            println("Ikhlas [$strictness]: correct=${snap.correctCount}/${snap.totalWords}, skipped=${snap.skippedCount}, wrong=${snap.wrongCount}, complete=${snap.isComplete}")
            assertTrue(snap.isComplete)
            assertEquals(15, snap.correctCount)
            assertEquals(0, snap.wrongCount)
        }
    }

    @Test
    fun `inspect live Gemini transcript alignment of Ayat al-Kursi 2-255 across strictness levels`() = runBlocking {
        val expected = buildExpected(2, 255, 255)
        val liveChunks = listOf(
            "الله لا إله إلا هو الحي القيوم",
            "الله لا إله إلا هو الحي القيوم لا تأخذه سنة ولا نوم",
            "له ما في السماوات وما في الأرض",
            "من ذا الذي يشفع عنده إلا بإذنه",
            "بإذنه يعلم ما بين أيديهم وما خلفهم ولا يحيطون",
            "يطون بشيء من علمه إلا بما",
            "شاء وسع كرسي السموات والارض",
            "ولا يؤوده حفظهما وهو العلي العظيم",
            "الم"
        )
        for (strictness in AlignerStrictness.entries) {
            val aligner = RecitationAligner(expected, matchThreshold = strictness.matchThreshold)
            liveChunks.forEach { aligner.processSpokenText(it) }
            val snap = aligner.snapshot()
            val mistakes = snap.mistakes.map { "${it.displayWord}:${it.status}" }
            println("Kursi [$strictness]: correct=${snap.correctCount}/${snap.totalWords}, skipped=${snap.skippedCount}, wrong=${snap.wrongCount}, acc=${snap.accuracyPercent}%, mistakes=$mistakes")
            assertEquals(50, snap.totalWords)
            if (strictness != AlignerStrictness.STRICT) {
                assertEquals(50, snap.correctCount)
                assertEquals(0, snap.wrongCount)
            } else {
                // Only clipped "كرسي" vs "كرسيه" differs in Strict; السماوات & يئوده now match 100%
                assertTrue("Expected >= 49 correct in Strict, got ${snap.correctCount}", snap.correctCount >= 49)
                assertEquals(0, snap.wrongCount)
            }
        }
    }

    @Test
    fun `Al-Kafirun split ya-ayyuha and repeated lines align cleanly`() = runBlocking {
        val expected = buildExpected(109, 1, 6)
        val aligner = RecitationAligner(expected, AlignerStrictness.BALANCED.matchThreshold)
        val spoken = listOf(
            "قل يا أيها الكافرون",
            "لا أعبد ما تعبدون",
            "ولا أنتم عابدون ما أعبد",
            "ولا أنا عابد ما عبدتم",
            "ولا أنتم عابدون ما أعبد",
            "لكم دينكم ولي دين"
        )
        spoken.forEach { aligner.processSpokenText(it) }
        val snap = aligner.snapshot()
        println("Kafirun: correct=${snap.correctCount}/${snap.totalWords}, skipped=${snap.skippedCount}, wrong=${snap.wrongCount}")
        assertTrue(snap.isComplete)
        assertEquals(0, snap.wrongCount)
    }

    @Test
    fun `late mic start missing first word of Taawwudh or Bismillah check`() = runBlocking {
        val expected = buildExpected(112, 1, 4)
        val aligner = RecitationAligner(expected, AlignerStrictness.BALANCED.matchThreshold)
        // Suppose user started speaking slightly before tapping Start so engine missed "بسم"
        aligner.processSpokenText("بالله من الشيطان الرجيم الله الرحمن الرحيم")
        aligner.processSpokenText("قل هو الله أحد الله الصمد لم يلد ولم يولد ولم يكن له كفوا أحد")
        val snap = aligner.snapshot()
        assertTrue(snap.isComplete)
        assertEquals(15, snap.correctCount)
        assertEquals(0, snap.wrongCount)

        // Ensure Ayat al-Kursi's opening "الله" is NEVER eaten as clipped Bismillah
        val kursi = buildExpected(2, 255, 255)
        val kursiAligner = RecitationAligner(kursi, AlignerStrictness.STRICT.matchThreshold)
        kursiAligner.processSpokenText("الله لا إله إلا هو")
        assertEquals(5, kursiAligner.snapshot().cursor)
        assertEquals(WordStatus.CORRECT, kursiAligner.snapshot().words[0].status)

        // Ensure skipping "قل هو" and saying "الله أحد" does NOT eat "الله"
        val ikhlas2 = RecitationAligner(expected, AlignerStrictness.BALANCED.matchThreshold)
        ikhlas2.processSpokenText("الله أحد")
        assertEquals(WordStatus.SKIPPED, ikhlas2.snapshot().words[0].status)
        assertEquals(WordStatus.SKIPPED, ikhlas2.snapshot().words[1].status)
        assertEquals(WordStatus.CORRECT, ikhlas2.snapshot().words[2].status)
        assertEquals(WordStatus.CORRECT, ikhlas2.snapshot().words[3].status)
    }

    @Test
    fun `GeminiRecognitionEngine suppresses NO_SPEECH sentinel and keeps Arabic words`() {
        assertEquals(
            emptyList<String>(),
            com.example.recognition.GeminiRecognitionEngine.parseTranscriptTokens("NO_SPEECH")
        )
        assertEquals(
            emptyList<String>(),
            com.example.recognition.GeminiRecognitionEngine.parseTranscriptTokens("  no_speech  ")
        )
        assertEquals(
            listOf("بسم", "الله"),
            com.example.recognition.GeminiRecognitionEngine.parseTranscriptTokens("بسم الله")
        )
    }

    @Test
    fun `ReciteViewModel full session flow records to Room and handles peek, reset, and error`() = runBlocking {
        val engine = FakeRecognitionEngine()
        val audioPlayer = EveryAyahAudioPlayer(context)
        val vm = ReciteViewModel(
            surahNumber = 112,
            initialStartAyah = 1,
            initialEndAyah = 4,
            initialHideMode = HideMode.HIDE_UPCOMING,
            alignerStrictness = AlignerStrictness.BALANCED,
            hesitationThresholdSeconds = 4,
            initialHandsFreeWhisper = false,
            activeTranslationKey = "",
            quranRepository = quranRepo,
            translationRepository = NoOpTranslationRepository(),
            memorizationRepository = memRepo,
            audioPlayer = audioPlayer,
            recognitionEngine = engine
        )

        val loaded = withTimeout(5_000) {
            vm.uiState.first { !it.isLoading && it.snapshot != null }
        }
        assertFalse(loaded.isLoading)
        assertEquals(112, loaded.surah?.number)
        assertEquals(15, loaded.snapshot?.totalWords)

        // Peek word 0 -> hintsUsed = 1
        vm.peekWord(0)
        assertEquals(1, vm.uiState.value.snapshot?.hintsUsed)

        // Start reciting -> emit opening Bismillah + all 4 ayat
        vm.startReciting()
        assertEquals(1, engine.startCount)
        assertTrue(vm.uiState.value.recognitionStatus is RecognitionStatus.Listening)

        engine.emitPhrase("بسم الله الرحمن الرحيم")
        withTimeout(2_000) {
            kotlinx.coroutines.delay(50)
        }
        assertEquals(0, vm.uiState.value.snapshot?.cursor)

        engine.emitPhrase("قل هو الله أحد الله الصمد")
        val midState = withTimeout(5_000) {
            vm.uiState.first { (it.snapshot?.cursor ?: 0) == 6 }
        }
        assertEquals(6, midState.snapshot?.cursor)
        assertFalse(midState.showSummary)

        engine.emitPhrase("لم يلد ولم يولد ولم يكن له كفوا أحد")
        val finished = withTimeout(5_000) {
            vm.uiState.first { it.showSummary }
        }

        assertTrue("Expected summary after full recitation", finished.showSummary)
        assertTrue("Expected engine stopped on completion", engine.stopCount >= 1)
        assertEquals(15, finished.snapshot?.correctCount)
        assertEquals(100, finished.snapshot?.accuracyPercent)

        val sessions = memRepo.allSessions.first { it.isNotEmpty() }
        assertEquals(1, sessions.size)
        assertEquals(112, sessions.first().surah)
        assertEquals(100, sessions.first().accuracyPercent)

        // Advance Smart Fade pass resets session and bumps level
        vm.advanceSmartFadePass()
        val nextPass = withTimeout(5_000) {
            vm.uiState.first { it.hideMode == HideMode.SMART_FADE && !it.showSummary }
        }
        assertEquals(HideMode.SMART_FADE, nextPass.hideMode)
        assertEquals(3, nextPass.smartFadeLevel)
        assertFalse(nextPass.showSummary)
        assertEquals(0, nextPass.snapshot?.cursor)

        // Error propagation check
        vm.startReciting()
        engine.emitError(RecognitionErrorType.TIMEOUT, "Timed out")
        val errored = withTimeout(5_000) {
            vm.uiState.first { it.recognitionStatus is RecognitionStatus.Error }
        }
        assertTrue(errored.recognitionStatus is RecognitionStatus.Error)

        vm.stopReciting()
        audioPlayer.release()
    }

    private suspend fun reciteAnNasEndWithAHeldLastWord(engine: FakeRecognitionEngine): ReciteViewModel {
        val vm = ReciteViewModel(
            surahNumber = 114,
            initialStartAyah = 5,
            initialEndAyah = 6,
            initialHideMode = HideMode.HIDE_UPCOMING,
            alignerStrictness = AlignerStrictness.BALANCED,
            hesitationThresholdSeconds = 4,
            initialHandsFreeWhisper = false,
            activeTranslationKey = "",
            quranRepository = quranRepo,
            translationRepository = NoOpTranslationRepository(),
            memorizationRepository = memRepo,
            audioPlayer = EveryAyahAudioPlayer(context),
            recognitionEngine = engine
        )
        withTimeout(5_000) { vm.uiState.first { !it.isLoading && it.snapshot != null } }
        vm.startReciting()
        // "من الجنة" goes unheard, and "والناس" sounds like the "الناس" just recited.
        engine.emitPhrase("الذي يوسوس في صدور الناس والناس")
        withTimeout(5_000) { vm.uiState.first { (it.snapshot?.cursor ?: 0) == 5 } }
        assertFalse(vm.uiState.value.snapshot!!.isComplete)
        return vm
    }

    @Test
    fun `stopping completes a recitation whose last word was held back`() = runBlocking {
        val vm = reciteAnNasEndWithAHeldLastWord(FakeRecognitionEngine())

        vm.stopReciting()

        val done = withTimeout(5_000) { vm.uiState.first { it.showSummary } }
        assertTrue(done.snapshot!!.isComplete)
        assertEquals(2, done.snapshot!!.skippedCount)
        assertEquals(6, done.snapshot!!.correctCount)
    }

    @Test
    fun `the engine stopping on silence completes it too`() = runBlocking {
        val engine = FakeRecognitionEngine()
        val vm = reciteAnNasEndWithAHeldLastWord(engine)

        engine.stop()

        val done = withTimeout(5_000) { vm.uiState.first { it.showSummary } }
        assertTrue(done.snapshot!!.isComplete)
    }
}
