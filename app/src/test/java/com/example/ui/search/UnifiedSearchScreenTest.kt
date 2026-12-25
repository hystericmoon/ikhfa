package com.example.ui.search

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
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

    private val read = mutableListOf<Pair<Int, Int>>()
    private val recited = mutableListOf<Triple<Int, Int, Int>>()

    private fun screen(visible: MutableState<Boolean> = mutableStateOf(true)): UnifiedSearchViewModel {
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
            // Holds what rememberSaveable keeps while the screen is away, as navigation does.
            val kept = rememberSaveableStateHolder()
            ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                MaterialTheme {
                    if (visible.value) kept.SaveableStateProvider("search") {
                        UnifiedSearchScreen(
                            viewModel = viewModel,
                            preferences = ReaderPreferences(),
                            onOpenReader = { s, a -> read += s to a },
                            onOpenRecite = { s, a, b -> recited += Triple(s, a, b) },
                            onOpenHadith = {},
                            onNavigateBack = {}
                        )
                    }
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
        rule.onNodeWithTag("search_filter_button").assertContentDescriptionEquals("Filters, 2 on")
        rule.onNodeWithTag("search_active_juz").assertContentDescriptionEquals("Remove filter: Juz 30")

        rule.onNodeWithTag("search_scope_hadith").performClick()
        rule.onNodeWithTag("search_scope_hadith").assertIsSelected()
        rule.onNodeWithTag("search_filter_button").assertContentDescriptionEquals("Filters, 1 on")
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

    private fun field() = rule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("unified_search_input")))

    private fun search(viewModel: UnifiedSearchViewModel, query: String) {
        field().performTextInput(query)
        rule.waitUntil(30_000) {
            rule.waitForIdle()
            viewModel.uiState.value.run { !isIndexing && !isSearching && quranHits.isNotEmpty() }
        }
    }

    @Test
    fun `scopes are tabs with one selected`() {
        screen()
        val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        SearchScope.entries.forEach { rule.onNodeWithTag("search_scope_${it.name.lowercase()}").assert(tab) }
        rule.onNodeWithTag("search_scope_all").assertIsSelected()
        rule.onNodeWithTag("search_scope_notes").performClick().assertIsSelected()
        rule.onNodeWithTag("search_scope_all").assertIsNotSelected()
    }

    @Test
    fun `the field takes focus once, not again after coming back`() {
        val visible = mutableStateOf(true)
        screen(visible)
        rule.waitForIdle()
        field().assertIsFocused()
        visible.value = false
        rule.waitForIdle()
        visible.value = true
        rule.waitForIdle()
        field().assertIsNotFocused()
    }

    @Test
    fun `a chip removes its filter`() {
        val viewModel = screen()
        viewModel.setJuzFilter(30)
        waitForTag("search_active_juz")
        rule.onNodeWithTag("search_active_juz").performClick()
        rule.waitForIdle()
        assertEquals(false, exists("search_active_juz"))
        assertEquals(null, viewModel.uiState.value.filters.selectedJuz)
    }

    @Test
    fun `a result reads when tapped and recites from its mic`() {
        val viewModel = screen()
        search(viewModel, "2:255")
        waitForTag("search_quran_hit_2_255")
        rule.onNode(hasText("Quran (1)")).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        // 20dp a side on this 411dp window, so an ayah breaks into the lines it always did.
        rule.onNodeWithTag("search_quran_text", useUnmergedTree = true)
            .assertWidthIsEqualTo(371.dp)
        rule.onNodeWithTag("search_quran_hit_2_255").performClick()
        assertEquals(listOf(2 to 255), read)
        rule.onNodeWithContentDescription("Recite Al-Baqara 2:255").performClick()
        assertEquals(listOf(Triple(2, 255, 255)), recited)
        assertEquals(1, read.size)
    }

    @Test
    fun `topics open and say so`() {
        screen()
        waitForTag("topic_card_patience")
        val card = rule.onNodeWithTag("topic_card_patience")
        card.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
        card.performClick()
        waitForTag("search_quran_hit_2_153")
        card.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
        // Inside a topic an ayah starts 12dp further in.
        rule.onAllNodesWithTag("search_quran_text", useUnmergedTree = true)[0].assertWidthIsEqualTo(359.dp)
    }

    @Test
    fun `the field survives scrolling and the title brings it back`() {
        val viewModel = screen()
        search(viewModel, "patience")
        repeat(3) { rule.onNodeWithTag("unified_search_results").performTouchInput { swipeUp() } }
        rule.waitForIdle()
        assertEquals(false, field().isDisplayed())
        rule.onNode(hasText("Search") and hasClickAction()).performClick()
        rule.waitForIdle()
        field().assertIsDisplayed()
        field().performTextInput("x")
        rule.waitForIdle()
        field().assertIsFocused().assertIsDisplayed()
    }
}
