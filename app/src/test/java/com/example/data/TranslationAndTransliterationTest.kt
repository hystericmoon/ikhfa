package com.example.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TranslationAndTransliterationTest {

    @Test
    fun `kemenag RI official translation loads all 6236 ayahs offline with attribution and EQuran parser`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val translationRepo = QuranEncTranslationRepository(context)

        val available = translationRepo.getAvailableTranslations()
        val kemenagMeta = available.firstOrNull { it.key == TranslationKeys.INDONESIAN_KEMENAG }
        assertNotNull("Kemenag RI translation must be listed in translations_index.json", kemenagMeta)
        assertEquals("id", kemenagMeta!!.language)
        assertTrue(kemenagMeta.title.contains("Kemenag", ignoreCase = true))
        assertTrue(kemenagMeta.publisher.contains("Lajnah", ignoreCase = true))

        // Default translation for Indonesian should be Kemenag RI
        assertEquals(TranslationKeys.INDONESIAN_KEMENAG, AppLanguage.INDONESIAN.defaultTranslationKey())

        // Verify all 6,236 ayahs are bundled offline
        val allKemenag = translationRepo.getAllTranslationsFlat(TranslationKeys.INDONESIAN_KEMENAG)
        assertEquals(6236, allKemenag.size)
        assertTrue(allKemenag.all { it.text.isNotBlank() })

        // Spot-check Al-Fatihah 1:1 and Al-Asr 103:1
        val fatihah = translationRepo.getSurahTranslations(TranslationKeys.INDONESIAN_KEMENAG, 1)
        assertEquals(7, fatihah.size)
        assertTrue(fatihah[1]!!.text.contains("Allah", ignoreCase = true))

        val alAsr = translationRepo.getSurahTranslations(TranslationKeys.INDONESIAN_KEMENAG, 103)
        assertEquals(3, alAsr.size)
        assertTrue(alAsr[1]!!.text.contains("masa", ignoreCase = true))

        // Verify report-issue URL routes to EQuran.id for Kemenag RI
        assertEquals(
            "https://equran.id/surat/103",
            FootnoteParser.reportIssueUrl(TranslationKeys.INDONESIAN_KEMENAG, 103, 1, "id")
        )

        // Verify EQuran.id fallback JSON parser works cleanly
        val sampleEquranJson = """
            {
              "code": 200,
              "data": {
                "nomor": 103,
                "ayat": [
                  { "nomorAyat": 1, "teksIndonesia": "Demi masa," },
                  { "nomorAyat": 2, "teksIndonesia": "sesungguhnya manusia benar-benar berada dalam kerugian," },
                  { "nomorAyat": 3, "teksIndonesia": "kecuali orang-orang yang beriman dan beramal saleh." }
                ]
              }
            }
        """.trimIndent()
        val parsed = QuranEncTranslationRepository.parseEquranSurahTranslations(sampleEquranJson, 103)
        assertEquals(3, parsed.size)
        assertEquals("Demi masa,", parsed[1]?.text)
    }

    @Test
    fun `latin transliteration loads all 6236 ayahs offline across all 114 surahs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val latinRepo = AssetLatinTransliterationRepository(context)

        var totalAyat = 0
        for (surah in 1..114) {
            val map = latinRepo.getSurahTransliterations(surah)
            assertTrue("Surah $surah missing Latin transliteration", map.isNotEmpty())
            totalAyat += map.size
        }
        assertEquals(6236, totalAyat)

        val basmalah = latinRepo.getAyahTransliteration(1, 1)
        assertNotNull(basmalah)
        assertTrue(basmalah!!.contains("Bismill", ignoreCase = true))

        val alAsr1 = latinRepo.getAyahTransliteration(103, 1)
        assertNotNull(alAsr1)
        assertTrue(alAsr1!!.isNotBlank())
    }

    @Test
    fun `ReaderPreferences persists showLatinTransliteration and Kemenag translation`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = DataStoreUserPreferencesRepository(context)

        // Default showLatinTransliteration should be false
        assertFalse(prefsRepo.preferences.first().showLatinTransliteration)

        prefsRepo.setShowLatinTransliteration(true)
        assertTrue(prefsRepo.preferences.first().showLatinTransliteration)

        prefsRepo.setSelectedTranslationKey(TranslationKeys.INDONESIAN_KEMENAG)
        assertEquals(TranslationKeys.INDONESIAN_KEMENAG, prefsRepo.preferences.first().selectedTranslationKey)

        prefsRepo.setShowLatinTransliteration(false)
        assertFalse(prefsRepo.preferences.first().showLatinTransliteration)
    }
}
