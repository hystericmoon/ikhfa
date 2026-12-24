package com.example.ui

import com.example.data.Ayah
import com.example.ui.search.UnifiedSearchViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchFacetBrowseTest {

    private fun ayah(surah: Int, number: Int, juz: Int) =
        Ayah(surah = surah, ayah = number, juz = juz, displayWords = emptyList(), matchWords = emptyList())

    // Juz 2 starts mid-surah (2:142), so it contains no ayah numbered 1
    private val ayat = listOf(
        ayah(1, 1, 1),
        ayah(2, 1, 1),
        ayah(2, 142, 2),
        ayah(2, 143, 2),
        ayah(3, 1, 3)
    )

    private fun browse(juz: Int?) =
        UnifiedSearchViewModel.facetBrowseAyat(ayat, juz).map { it.surah to it.ayah }

    @Test
    fun juzFilter_takesFirstAyahPerSurahWithinThatJuz() {
        assertEquals(listOf(2 to 142), browse(2))
        assertEquals(listOf(1 to 1, 2 to 1), browse(1))
    }

    @Test
    fun withoutJuzFilter_takesOpeningAyahOfEachSurah() {
        assertEquals(listOf(1 to 1, 2 to 1, 3 to 1), browse(null))
    }
}
