package com.example

import com.example.data.AppLanguage
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.surahlist.SurahListViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class Phase1UnitTest {

    private val sampleSurahs = listOf(
        SurahInfo(
            number = 1,
            arabicName = "الفاتحة",
            transliteration = "Al-Faatiha",
            englishName = "The Opening",
            indonesianName = "Pembukaan",
            ayahCount = 7,
            revelationType = RevelationType.MECCAN,
            bismillah = null,
            juzNumbers = listOf(1),
            juzStartAyahs = mapOf(1 to 1)
        ),
        SurahInfo(
            number = 2,
            arabicName = "البقرة",
            transliteration = "Al-Baqara",
            englishName = "The Cow",
            indonesianName = "Sapi Betina",
            ayahCount = 286,
            revelationType = RevelationType.MEDINAN,
            bismillah = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            juzNumbers = listOf(1, 2, 3),
            juzStartAyahs = mapOf(1 to 1, 2 to 142, 3 to 253)
        ),
        SurahInfo(
            number = 112,
            arabicName = "الإخلاص",
            transliteration = "Al-Ikhlaas",
            englishName = "Sincerity",
            indonesianName = "Ikhlas",
            ayahCount = 4,
            revelationType = RevelationType.MECCAN,
            bismillah = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            juzNumbers = listOf(30),
            juzStartAyahs = mapOf(30 to 1)
        )
    )

    @Test
    fun `search matches surah number Arabic transliteration English and Indonesian`() {
        assertEquals(listOf(2), SurahListViewModel.filterSurahs(sampleSurahs, "Sapi Betina", null).map { it.number })
        assertEquals(listOf(1), SurahListViewModel.filterSurahs(sampleSurahs, "The Opening", null).map { it.number })
        assertEquals(listOf(112), SurahListViewModel.filterSurahs(sampleSurahs, "الإخلاص", null).map { it.number })
        assertEquals(listOf(112), SurahListViewModel.filterSurahs(sampleSurahs, "112", null).map { it.number })
        assertEquals(listOf(2), SurahListViewModel.filterSurahs(sampleSurahs, "baqara", null).map { it.number })
    }

    @Test
    fun `juz filter returns matching surahs and exact start ayah`() {
        val juz2 = SurahListViewModel.filterSurahs(sampleSurahs, "", 2)
        assertEquals(listOf(2), juz2.map { it.number })
        assertEquals(142, juz2.first().startAyahForJuz(2))
        assertEquals(1, juz2.first().startAyahForJuz(null))

        val juz30 = SurahListViewModel.filterSurahs(sampleSurahs, "", 30)
        assertEquals(listOf(112), juz30.map { it.number })
    }

    @Test
    fun `localized surah meaning respects Indonesian and English`() {
        val baqarah = sampleSurahs[1]
        assertEquals("Sapi Betina", baqarah.localizedMeaning(AppLanguage.INDONESIAN))
        assertEquals("The Cow", baqarah.localizedMeaning(AppLanguage.ENGLISH))
    }

    @Test
    fun `arabic ayah marker formats Arabic-Indic digits with end-of-ayah ornament`() {
        assertEquals("\u06DD١", formatArabicAyahMarker(1))
        assertEquals("\u06DD٢٥٥", formatArabicAyahMarker(255))
        assertEquals("\u06DD٢٨٦", formatArabicAyahMarker(286))
    }
}
