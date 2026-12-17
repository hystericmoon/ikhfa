package com.example.data

import com.example.ui.hadith.HadithCollectionFilter
import com.example.ui.hadith.HadithGradeFilter
import com.example.ui.hadith.HadithUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HadithSubcategoriesAndFilteringTest {

    @Test
    fun parseCategoriesListJson_splitsRootAndSubcategoriesByParentId() {
        val raw = """
            [
              {"id":"1","title":"The Noble Qur'an","hadeeths_count":"81","parent_id":null},
              {"id":"39","title":"Virtues of the Qur'an","hadeeths_count":"25","parent_id":"1"},
              {"id":"40","title":"Recitation Etiquette","hadeeths_count":"12","parent_id":"1"},
              {"id":"4","title":"Jurisprudence","hadeeths_count":"1150","parent_id":"null"},
              {"id":"55","title":"Prayer","hadeeths_count":"320","parent_id":"4"}
            ]
        """.trimIndent()

        val parsed = HadithRepository.parseCategoriesListJson(raw, AppLanguage.ENGLISH)
        assertEquals(5, parsed.size)

        val roots = parsed.filter { it.isRoot }
        assertEquals(listOf("1", "4"), roots.map { it.id })
        assertNull(roots[0].parentId)
        assertNull(roots[1].parentId)

        val quranSubs = parsed.filter { it.parentId == "1" }
        assertEquals(listOf("39", "40"), quranSubs.map { it.id })
        assertEquals(25, quranSubs[0].hadeethsCount)

        val fiqhSubs = parsed.filter { it.parentId == "4" }
        assertEquals(listOf("55"), fiqhSubs.map { it.id })
    }

    @Test
    fun parseListPageJson_tracksPaginationMetadataAndHasMore() {
        val page1Json = """
            {
              "data": [
                {"id":"101","title":"First hadith"},
                {"id":"102","title":"Second hadith"}
              ],
              "meta": {
                "current_page": "1",
                "last_page": 3,
                "total_items": 45,
                "per_page": "20"
              }
            }
        """.trimIndent()

        val page1 = HadithRepository.parseListPageJson(
            raw = page1Json,
            requestedPage = 1,
            localMetadataProvider = { id ->
                if (id == "101") {
                    HadithRepository.LocalHadithMetadata(
                        isOfflineCached = true,
                        attribution = "Narrated by Al-Bukhāri",
                        grade = "Authentic"
                    )
                } else {
                    HadithRepository.LocalHadithMetadata(isOfflineCached = false)
                }
            }
        )

        assertEquals(1, page1.currentPage)
        assertEquals(3, page1.lastPage)
        assertTrue(page1.hasMore)
        assertEquals(2, page1.items.size)
        assertTrue(page1.items[0].isOfflineCached)
        assertEquals("Narrated by Al-Bukhāri", page1.items[0].attribution)
        assertEquals("Authentic", page1.items[0].grade)
        assertFalse(page1.items[1].isOfflineCached)

        val lastPageJson = """
            {
              "data": [
                {"id":"145","title":"Final hadith"}
              ],
              "meta": {
                "current_page": "3",
                "last_page": 3
              }
            }
        """.trimIndent()

        val lastPage = HadithRepository.parseListPageJson(raw = lastPageJson, requestedPage = 3)
        assertEquals(3, lastPage.currentPage)
        assertEquals(3, lastPage.lastPage)
        assertFalse(lastPage.hasMore)
    }

    @Test
    fun hadithUiState_filtersByOfflineBookmarkedCollectionGradeAndSubcategory() {
        val categories = listOf(
            HadithCategory(id = "1", titleEn = "Quran", titleId = "Al-Qur'an", hadeethsCount = 81, parentId = null),
            HadithCategory(id = "39", titleEn = "Virtues", titleId = "Keutamaan", hadeethsCount = 25, parentId = "1"),
            HadithCategory(id = "4", titleEn = "Fiqh", titleId = "Fikih", hadeethsCount = 100, parentId = null)
        )
        val items = listOf(
            HadithSummary(
                id = "1",
                title = "Best of you learn Quran",
                isOfflineCached = true,
                attribution = "Narrated by Al-Bukhāri",
                grade = "Authentic"
            ),
            HadithSummary(
                id = "2",
                title = "Keep on reciting Quran",
                isOfflineCached = true,
                attribution = "Muttafaq 'alaih",
                grade = "Sahih"
            ),
            HadithSummary(
                id = "3",
                title = "Purity is half of faith",
                isOfflineCached = false,
                attribution = "Narrated by Muslim",
                grade = "Sahih"
            ),
            HadithSummary(
                id = "4",
                title = "Good character",
                isOfflineCached = true,
                attribution = "Narrated by At-Tirmidhi",
                grade = "Hasan"
            )
        )

        val baseState = HadithUiState(
            allCategories = categories,
            categories = categories.filter { it.isRoot },
            selectedCategoryId = "1",
            selectedSubcategoryId = "39",
            hadiths = items,
            bookmarkedIds = setOf("2", "3")
        )

        assertEquals("39", baseState.activeCategoryId)
        assertEquals(listOf("39"), baseState.subcategoriesForSelectedRoot.map { it.id })
        assertEquals(0, baseState.activeFilterCount)
        assertEquals(4, baseState.filteredHadiths.size)

        // Offline only
        val offlineState = baseState.copy(showOfflineOnly = true)
        assertEquals(1, offlineState.activeFilterCount)
        assertEquals(listOf("1", "2", "4"), offlineState.filteredHadiths.map { it.id })

        // Bukhari includes Al-Bukhāri (diacritic-normalized) and Muttafaq 'alaih (Agreed upon)
        val bukhariState = baseState.copy(collectionFilter = HadithCollectionFilter.BUKHARI)
        assertEquals(listOf("1", "2"), bukhariState.filteredHadiths.map { it.id })

        // Muslim includes Muslim and Muttafaq 'alaih
        val muslimState = baseState.copy(collectionFilter = HadithCollectionFilter.MUSLIM)
        assertEquals(listOf("2", "3"), muslimState.filteredHadiths.map { it.id })

        // Grade Hasan
        val hasanState = baseState.copy(gradeFilter = HadithGradeFilter.HASAN)
        assertEquals(listOf("4"), hasanState.filteredHadiths.map { it.id })

        // Combined: Offline + Bookmarked + Sahih
        val combined = baseState.copy(
            showOfflineOnly = true,
            showBookmarkedOnly = true,
            gradeFilter = HadithGradeFilter.SAHIH
        )
        assertEquals(3, combined.activeFilterCount)
        assertEquals(listOf("2"), combined.filteredHadiths.map { it.id })
    }
}
