package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AssetQuranRepository
import com.example.ui.surahlist.SurahListViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Ikhfa`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ikhfa", appName)
    }

    @Test
    fun `bundled Tanzil JSON loads all 114 surahs 30 juzs and 6236 aligned ayat`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AssetQuranRepository(context)

        val surahs = repo.getSurahs()
        val juzs = repo.getJuzs()

        assertEquals(114, surahs.size)
        assertEquals(30, juzs.size)

        // Verify all 4 naming languages are present on every surah
        surahs.forEach { surah ->
            assertTrue("Missing arabicName for ${surah.number}", surah.arabicName.isNotBlank())
            assertTrue("Missing transliteration for ${surah.number}", surah.transliteration.isNotBlank())
            assertTrue("Missing englishName for ${surah.number}", surah.englishName.isNotBlank())
            assertTrue("Missing indonesianName for ${surah.number}", surah.indonesianName.isNotBlank())
        }

        // Verify Bismillah rules (none on Surah 1 where it is Ayah 1, none on Surah 9, present on Surah 2 & 112)
        assertNull(repo.getSurah(1)?.bismillah)
        assertNotNull(repo.getSurah(2)?.bismillah)
        assertNull(repo.getSurah(9)?.bismillah)
        assertNotNull(repo.getSurah(112)?.bismillah)

        // Verify all 6,236 ayat have matching displayWords and matchWords counts
        var totalAyat = 0
        for (surah in surahs) {
            val ayat = repo.getAyatForSurah(surah.number)
            assertEquals("Ayah count mismatch for surah ${surah.number}", surah.ayahCount, ayat.size)
            for (ayah in ayat) {
                assertEquals(
                    "Word count mismatch at ${ayah.surah}:${ayah.ayah}",
                    ayah.displayWords.size,
                    ayah.matchWords.size
                )
                assertTrue(ayah.displayWords.isNotEmpty())
            }
            totalAyat += ayat.size
        }
        assertEquals(6236, totalAyat)
    }

    @Test
    fun `surah search and juz filter work across languages and numbers`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AssetQuranRepository(context)
        val surahs = repo.getSurahs()

        // Search by Indonesian name ("Sapi Betina" -> Al-Baqarah)
        val byId = SurahListViewModel.filterSurahs(surahs, "Sapi Betina", null)
        assertEquals(listOf(2), byId.map { it.number })

        // Search by English name ("The Opening" -> Al-Fatihah)
        val byEn = SurahListViewModel.filterSurahs(surahs, "The Opening", null)
        assertEquals(listOf(1), byEn.map { it.number })

        // Search by Arabic name ("الإخلاص" -> 112)
        val byAr = SurahListViewModel.filterSurahs(surahs, "الإخلاص", null)
        assertEquals(listOf(112), byAr.map { it.number })

        // Search by surah number ("36" -> Ya-Sin)
        val byNum = SurahListViewModel.filterSurahs(surahs, "36", null)
        assertEquals(listOf(36), byNum.map { it.number })

        // Filter by Juz 30 (Surahs 78..114 = 37 surahs)
        val juz30 = SurahListViewModel.filterSurahs(surahs, "", 30)
        assertEquals(37, juz30.size)
        assertEquals(78, juz30.first().number)
        assertEquals(114, juz30.last().number)
    }
}
