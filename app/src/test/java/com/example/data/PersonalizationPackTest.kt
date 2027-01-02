package com.example.data

import com.example.memorization.SpacedRepetition
import com.example.recognition.GeminiRecognitionEngine
import com.example.ui.reader.resolveMushafPagePrimaryRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizationPackTest {

    @Test
    fun reciterOptions_containsTwentyCuratedUniqueReciters() {
        val entries = ReciterOption.entries
        assertEquals(20, entries.size)
        assertEquals(11, entries.count { !it.isMp3QuranSource })
        assertEquals(9, entries.count { it.isMp3QuranSource })
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        assertEquals(entries.size, entries.map { it.everyAyahFolder }.toSet().size)

        entries.forEach { reciter ->
            assertTrue(reciter.everyAyahFolder.isNotBlank())
            assertFalse(reciter.everyAyahFolder.contains(" "))
            assertEquals(reciter, ReciterOption.fromId(reciter.id))
            if (reciter.isMp3QuranSource) {
                assertTrue(reciter.mp3QuranReadId!! > 0)
                assertTrue(reciter.mp3QuranServerUrl!!.endsWith("/"))
            }
        }

        // Legacy removed reciter IDs fall back safely to Alafasy; re-added reciters resolve to themselves
        assertEquals(ReciterOption.ALAFASY, ReciterOption.fromId("abdul_basit"))
        assertEquals(ReciterOption.SAAD_AL_GHAMDI, ReciterOption.fromId("saad_al_ghamdi"))
        assertEquals(ReciterOption.ALI_JABER, ReciterOption.fromId("ali_jaber"))
    }

    @Test
    fun mp3QuranTimingParser_parsesValidWindowsAndBuildsUrls() {
        val sample = """
            [{"ayah":1,"start_time":0,"end_time":9238},{"ayah":2,"start_time":9449,"end_time":14427},{"ayah":3,"start_time":500,"end_time":500}]
        """.trimIndent()
        val parsed = EveryAyahAudioPlayer.parseMp3QuranTimingJson(sample)
        assertEquals(2, parsed.size)
        assertEquals(AyahTimingWindow(1, 0L, 9238L), parsed[1])
        assertEquals(AyahTimingWindow(2, 9449L, 14427L), parsed[2])
        assertNull(parsed[3])
        assertTrue(EveryAyahAudioPlayer.parseMp3QuranTimingJson("").isEmpty())
        assertTrue(EveryAyahAudioPlayer.parseMp3QuranTimingJson("not json").isEmpty())

        val buayjaan = ReciterOption.ABDULLAH_AL_BUAYJAAN
        assertEquals(
            "https://cdn.mp3quran.net/audio/abdullah-buaijan/r1/001.mp3",
            EveryAyahAudioPlayer.buildMp3QuranSurahUrl(buayjaan, 1)
        )
        assertEquals(
            "https://www.mp3quran.net/api/v3/ayat_timing?surah=1&read=58",
            EveryAyahAudioPlayer.buildMp3QuranTimingUrl(buayjaan, 1)
        )
    }

    @Test
    fun arabicFontOptions_allSixRoundTripByKey() {
        val entries = ArabicFontOption.entries
        assertEquals(6, entries.size)
        entries.forEach { font ->
            assertEquals(font, ArabicFontOption.fromKey(font.key))
        }
    }

    @Test
    fun scriptFormatter_preservesOneToOneWordCountsAcrossAllScriptStyles() {
        val sampleAyah = Ayah(
            surah = 1,
            ayah = 1,
            juz = 1,
            displayWords = listOf("بِسۡمِ", "ٱللَّهِ", "ٱلرَّحۡمَٰنِ", "ٱلرَّحِيمِ"),
            matchWords = listOf("بسم", "الله", "الرحمن", "الرحيم")
        )

        assertEquals(6, ScriptStyle.entries.size)
        ScriptStyle.entries.forEach { style ->
            assertEquals(style, ScriptStyle.fromKey(style.key))
            val formatted = QuranScriptFormatter.formatDisplayWords(sampleAyah, style)
            assertEquals(sampleAyah.displayWords.size, formatted.size)
            assertEquals(sampleAyah.matchWords.size, formatted.size)
            assertTrue(formatted.all { it.isNotBlank() })
        }

        // Legacy simple_imlai key migrates cleanly to LPMQ (Rasm Imla'i / Iqro')
        assertEquals(ScriptStyle.LPMQ, ScriptStyle.fromKey("simple_imlai"))

        // Indo-Pak converts Uthmani sukun (U+06E1) -> Jazm sukun (U+0652) and Alif Wasla -> Alif
        val indoPakFirst = QuranScriptFormatter.formatWord("بِسۡمِ", ScriptStyle.INDO_PAK)
        assertTrue(indoPakFirst.contains('\u0652'))
        assertFalse(indoPakFirst.contains('\u06E1'))

        // Usmani Regular converts Alif Wasla & Uthmani sukun while keeping classic Uthmani spelling
        val regular = QuranScriptFormatter.formatWord("ٱلرَّحۡمَٰنِ", ScriptStyle.UTHMANI_REGULAR)
        assertFalse(regular.contains('\u0671'))
        assertFalse(regular.contains('\u06E1'))
        assertTrue(regular.contains('\u0652'))

        // LPMQ uses Indonesian standard sukun & clear Alif while retaining fathah berdiri (dagger alif)
        val lpmq = QuranScriptFormatter.formatWord("ٱلرَّحۡمَٰنِ", ScriptStyle.LPMQ)
        assertFalse(lpmq.contains('\u0671'))
        assertFalse(lpmq.contains('\u06E1'))
        assertTrue(lpmq.contains('\u0670'))

        // Tajweed preserves Uthmani text intact for color-coded rule highlighting
        assertEquals("ٱلرَّحۡمَٰنِ", QuranScriptFormatter.formatWord("ٱلرَّحۡمَٰنِ", ScriptStyle.TAJWEED))
    }

    @Test
    fun sajdahIndex_hasAllFifteenAuthenticQuranicSajdahVerses() {
        assertEquals(15, QuranScriptFormatter.SAJDAH_AYAHS.size)
        assertTrue(QuranScriptFormatter.isSajdahAyah(7, 206))
        assertTrue(QuranScriptFormatter.isSajdahAyah(32, 15))
        assertTrue(QuranScriptFormatter.isSajdahAyah(96, 19))
        assertFalse(QuranScriptFormatter.isSajdahAyah(1, 1))
    }

    @Test
    fun madinahLines_partitionsStandardPageIntoFifteenLines() {
        val sampleAyat = (1..15).map { idx ->
            Ayah(
                surah = 2,
                ayah = idx + 5,
                juz = 1,
                displayWords = listOf("وَمِنَ", "ٱلنَّاسِ", "مَن", "يَقُولُ", "ءَامَنَّا", "بِٱللَّهِ"),
                matchWords = listOf("ومن", "الناس", "من", "يقول", "امنا", "بالله")
            )
        }
        val page = MushafPageContent(pageNumber = 3, juz = 1, hizb = 1, ayat = sampleAyat)
        val lines = QuranScriptFormatter.partitionIntoMadinahLines(
            page = page,
            surahMap = emptyMap(),
            scriptStyle = ScriptStyle.UTHMANI
        )
        assertEquals(15, lines.size)
        val totalWordTokens = lines.filterIsInstance<QuranScriptFormatter.MushafLineItem.TextLine>()
            .sumOf { line -> line.tokens.count { it is QuranScriptFormatter.MushafLineToken.Word } }
        assertEquals(sampleAyat.sumOf { it.displayWords.size }, totalWordTokens)
    }

    @Test
    fun studyProfiles_resolveDistinctCuratedConfigurations() {
        val commute = QuranScriptFormatter.resolveStudyProfile(StudyProfile.COMMUTE_MODE)
        val deepHifz = QuranScriptFormatter.resolveStudyProfile(StudyProfile.DEEP_HIFZ)
        val nightRead = QuranScriptFormatter.resolveStudyProfile(StudyProfile.NIGHT_READ)

        assertTrue(commute.handsFreeWhisperEnabled)
        assertEquals(MistakeFeedbackStyle.SOFT_TONE, commute.mistakeFeedbackStyle)

        assertEquals(ArabicFontOption.KFGQPC_HAFS, deepHifz.fontOption)
        assertEquals(MushafDisplayStyle.FIXED_15_LINE, deepHifz.mushafDisplayStyle)
        assertEquals(AlignerStrictness.STRICT, deepHifz.strictness)
        assertEquals(ReadingSurfacePreset.APP_THEME, deepHifz.readingSurface)

        assertEquals(ReadingSurfacePreset.TRUE_BLACK_OLED, nightRead.readingSurface)
        assertEquals(AppThemeMode.DARK, nightRead.themeMode)
        assertEquals(MistakeFeedbackStyle.SILENT_HIGHLIGHT, nightRead.mistakeFeedbackStyle)
    }

    @Test
    fun dailyGoalProgress_computesAyatPagesAndMinutesCorrectly() {
        val (ayatAchieved, ayatFraction) = QuranScriptFormatter.computeDailyGoalProgress(
            goalType = DailyGoalType.AYAT,
            goalTarget = 20,
            todayAyatCount = 10,
            todayDurationSeconds = 300L
        )
        assertEquals(10, ayatAchieved)
        assertEquals(0.5f, ayatFraction, 0.001f)

        val (pagesAchieved, pagesFraction) = QuranScriptFormatter.computeDailyGoalProgress(
            goalType = DailyGoalType.PAGES,
            goalTarget = 2,
            todayAyatCount = 16,
            todayDurationSeconds = 600L
        )
        assertEquals(2, pagesAchieved)
        assertEquals(1.0f, pagesFraction, 0.001f)

        val (minutesAchieved, minutesFraction) = QuranScriptFormatter.computeDailyGoalProgress(
            goalType = DailyGoalType.MINUTES,
            goalTarget = 20,
            todayAyatCount = 5,
            todayDurationSeconds = 600L
        )
        assertEquals(10, minutesAchieved)
        assertEquals(0.5f, minutesFraction, 0.001f)
    }

    @Test
    fun streakShield_freezesOneMissedDayAndEnforcesSevenDayCooldown() {
        val today = 20_000L
        // User practiced 3 days in a row before today, took a rest day today with shield -> streak preserved at 3
        val days = setOf(today - 1, today - 2, today - 3)
        val shieldedStreak = SpacedRepetition.calculateStreakDaysWithShield(
            activeEpochDays = days,
            todayEpochDay = today,
            shieldEpochDay = today
        )
        assertEquals(3, shieldedStreak)
        assertTrue(SpacedRepetition.isStreakShieldActiveToday(shieldUsedEpochDay = today, todayEpochDay = today))
        assertFalse(SpacedRepetition.isStreakShieldReady(shieldUsedEpochDay = today, todayEpochDay = today))
        assertFalse(SpacedRepetition.isStreakShieldReady(shieldUsedEpochDay = today, todayEpochDay = today + 6))
        assertTrue(SpacedRepetition.isStreakShieldReady(shieldUsedEpochDay = today, todayEpochDay = today + 7))

        // User used shield yesterday (gap day) and practiced today + 2 days ago -> 3 active days bridged safely
        val bridgedDays = setOf(today, today - 2, today - 3)
        val bridgedStreak = SpacedRepetition.calculateStreakDaysWithShield(
            activeEpochDays = bridgedDays,
            todayEpochDay = today,
            shieldEpochDay = today - 1
        )
        assertEquals(3, bridgedStreak)
    }

    @Test
    fun formatByteSize_formatsBytesKbMbAndGbCleanly() {
        assertEquals("0 MB", AudioDownloadManager.formatByteSize(0L))
        assertEquals("512 KB", AudioDownloadManager.formatByteSize(512L * 1024L))
        assertEquals("12.5 MB", AudioDownloadManager.formatByteSize((12.5 * 1024 * 1024).toLong()))
        assertEquals("1.50 GB", AudioDownloadManager.formatByteSize((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun resolveMushafPagePrimaryRange_returnsFirstSurahRangeOrNullForEmptyPage() {
        val emptyPage = MushafPageContent(pageNumber = 1, juz = 1, hizb = 1, ayat = emptyList())
        assertNull(resolveMushafPagePrimaryRange(emptyPage))

        val fatihaAyat = (1..7).map { a ->
            Ayah(
                surah = 1,
                ayah = a,
                juz = 1,
                displayWords = listOf("بسم"),
                matchWords = listOf("بسم")
            )
        }
        val page1 = MushafPageContent(pageNumber = 1, juz = 1, hizb = 1, ayat = fatihaAyat)
        assertEquals(Triple(1, 1, 7), resolveMushafPagePrimaryRange(page1))

        val multiSurahPage = MushafPageContent(
            pageNumber = 604,
            juz = 30,
            hizb = 60,
            ayat = listOf(
                Ayah(surah = 112, ayah = 1, juz = 30, displayWords = listOf("قل"), matchWords = listOf("قل")),
                Ayah(surah = 112, ayah = 4, juz = 30, displayWords = listOf("أحد"), matchWords = listOf("احد")),
                Ayah(surah = 113, ayah = 1, juz = 30, displayWords = listOf("قل"), matchWords = listOf("قل"))
            )
        )
        assertEquals(Triple(112, 1, 4), resolveMushafPagePrimaryRange(multiSurahPage))
    }

    @Test
    fun savedBookmarks_roundTripDeduplicateAndSortByNewest() {
        val input = listOf(
            ReadingBookmark(surahNumber = 2, ayahNumber = 255, updatedAtMillis = 1_000L),
            ReadingBookmark(surahNumber = 18, ayahNumber = 10, updatedAtMillis = 3_000L),
            ReadingBookmark(surahNumber = 2, ayahNumber = 255, updatedAtMillis = 500L),
            ReadingBookmark(surahNumber = 67, ayahNumber = 1, updatedAtMillis = 2_000L)
        )
        val encoded = DataStoreUserPreferencesRepository.encodeSavedBookmarks(input)
        val parsed = DataStoreUserPreferencesRepository.parseSavedBookmarks(encoded)

        assertEquals(3, parsed.size)
        assertEquals(18 to 10, parsed[0].surahNumber to parsed[0].ayahNumber)
        assertEquals(67 to 1, parsed[1].surahNumber to parsed[1].ayahNumber)
        assertEquals(2 to 255, parsed[2].surahNumber to parsed[2].ayahNumber)

        val prefs = ReaderPreferences(savedBookmarks = parsed)
        assertTrue(prefs.isAyahBookmarked(18, 10))
        assertTrue(prefs.isAyahBookmarked(2, 255))
        assertFalse(prefs.isAyahBookmarked(1, 1))
    }

    @Test
    fun geminiQuotaClassifier_detectsQuotaAndRateLimitFailuresOnly() {
        assertTrue(GeminiRecognitionEngine.isQuotaOrRateLimitFailure(RuntimeException("HTTP 429 Too Many Requests")))
        assertTrue(GeminiRecognitionEngine.isQuotaOrRateLimitFailure(RuntimeException("RESOURCE_EXHAUSTED: quota exceeded")))
        assertTrue(GeminiRecognitionEngine.isQuotaOrRateLimitFailure(IllegalStateException("Rate limit hit for project")))
        assertTrue(
            GeminiRecognitionEngine.isQuotaOrRateLimitFailure(
                RuntimeException("wrapper", IllegalStateException("429 quota"))
            )
        )
        assertFalse(GeminiRecognitionEngine.isQuotaOrRateLimitFailure(RuntimeException("HTTP 500 Internal Server Error")))
        assertFalse(GeminiRecognitionEngine.isQuotaOrRateLimitFailure(RuntimeException("Network unreachable")))
    }
}
