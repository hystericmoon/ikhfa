package com.example.ui.search

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.IkhfaAppGraph
import com.example.data.AppLanguage
import com.example.data.ReaderPreferences
import com.example.ui.hadith.HadithGradeFilter
import com.example.ui.localization.ProvideLocalizedStrings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class UnifiedSearchScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun exists(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun waitForTag(tag: String) = rule.waitUntil(30_000) { exists(tag) }

    private fun screen(): UnifiedSearchViewModel {
        val graph = IkhfaAppGraph.get(ApplicationProvider.getApplicationContext<Context>())
        val viewModel = UnifiedSearchViewModel(
            quranRepository = graph.quranRepository,
            translationRepository = graph.translationRepository,
            hadithRepository = graph.hadithRepository,
            memorizationRepository = graph.memorizationRepository,
            activeTranslationKey = "",
            language = AppLanguage.ENGLISH
        )
        rule.setContent {
            ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                MaterialTheme {
                    UnifiedSearchScreen(
                        viewModel = viewModel,
                        preferences = ReaderPreferences(),
                        onOpenReader = { _, _ -> },
                        onOpenRecite = { _, _, _ -> },
                        onOpenHadith = {},
                        onNavigateBack = {}
                    )
                }
            }
        }
        waitForTag("search_scope_all")
        return viewModel
    }

    @Test
    fun `filters only count and show where they apply`() {
        val viewModel = screen()
        rule.onNodeWithTag("search_scope_all").assertIsSelected()
        rule.onNodeWithTag("search_filter_button").assertContentDescriptionEquals("Filters")

        viewModel.setJuzFilter(30)
        viewModel.setHadithGradeFilter(HadithGradeFilter.SAHIH)
        waitForTag("search_active_grade")
        rule.onNodeWithTag("search_filter_button").assertContentDescriptionEquals("Filters, 2 active")
        rule.onNodeWithTag("search_active_juz").assertContentDescriptionEquals("Remove filter: Juz 30")

        rule.onNodeWithTag("search_scope_hadith").performClick()
        rule.onNodeWithTag("search_scope_hadith").assertIsSelected()
        rule.onNodeWithTag("search_filter_button").assertContentDescriptionEquals("Filters, 1 active")
        assertEquals(false, exists("search_active_juz"))
        assertEquals("kept for later", 30, viewModel.uiState.value.filters.selectedJuz)

        rule.onNodeWithTag("search_scope_notes").performClick()
        assertEquals(false, exists("search_facets_row"))
        assertEquals(false, viewModel.uiState.value.activeFilters.hasAnyFilter)

        rule.onNodeWithTag("search_scope_quran").performClick()
        rule.onNodeWithTag("search_active_juz").performClick()
        assertEquals(null, viewModel.uiState.value.filters.selectedJuz)
        assertEquals(HadithGradeFilter.SAHIH, viewModel.uiState.value.filters.hadithGradeFilter)
    }

    @Test
    fun `the sheet offers the scope's groups and clears them`() {
        val viewModel = screen()
        rule.onNodeWithTag("search_scope_hadith").performClick()
        rule.onNodeWithTag("search_filter_button").performClick()
        waitForTag("search_filter_sheet")
        assertEquals(false, exists("search_facet_juz"))
        rule.onNodeWithTag("search_clear_filters_btn").assertIsNotEnabled()
        rule.onNodeWithTag("search_filter_show").assertTextEquals("Show results")

        rule.onNodeWithTag("search_facet_sahih").performScrollTo().performClick()
        rule.onNodeWithTag("search_facet_sahih").assertIsSelected().performClick()
        rule.onNodeWithTag("search_facet_sahih").assertIsSelected()
        rule.onNodeWithTag("search_facet_grade_any").assertIsNotSelected()
        rule.waitUntil(30_000) {
            // Reading the view model does not run the main looper, which delivers the loaded corpus.
            rule.waitForIdle()
            viewModel.uiState.value.run { !isSearching && hadithHits.isNotEmpty() }
        }
        val count = viewModel.uiState.value.hadithHits.size
        rule.onNodeWithTag("search_filter_show")
            .assertTextEquals(if (count == 1) "Show 1 result" else "Show $count results")

        rule.onNodeWithTag("search_clear_filters_btn").assertIsEnabled().performClick()
        assertEquals(HadithGradeFilter.ALL, viewModel.uiState.value.filters.hadithGradeFilter)
        rule.onNodeWithTag("search_filter_show").performClick()
        rule.waitUntil(15_000) { !exists("search_filter_sheet") }
    }
}
