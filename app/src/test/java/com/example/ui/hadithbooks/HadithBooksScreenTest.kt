package com.example.ui.hadithbooks

import android.content.Context
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.ReaderPreferences
import com.example.data.hadithbooks.HadithBooksFixtures
import com.example.data.hadithbooks.HadithBooksFixtures.Row
import com.example.data.hadithbooks.HadithBooksRepository
import com.example.data.hadithbooks.HadithTransfer
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.navigation.ContextualDockCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class HadithBooksScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val root = File(
        ApplicationProvider.getApplicationContext<Context>().filesDir, "books-ui-${System.nanoTime()}"
    )

    @After
    fun tearDown() {
        scope.cancel()
        root.deleteRecursively()
    }

    private fun waitForTag(tag: String) = rule.waitUntil(15_000) {
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun `shelf to search to detail`() {
        val fixture = HadithBooksFixtures.fixture(
            "bukhari",
            listOf(Row("1", "نص", "sample text one", ""), Row("2", "نص", "sample text two", "contoh dua"))
        )
        val repository = HadithBooksRepository(
            root, File(root, "downloads"),
            { url -> HadithTransfer { HadithBooksFixtures.fetch(listOf(fixture))(url) } }, scope, listOf(fixture.book)
        )
        runBlocking { repository.states.first { it != null } }
        val viewModel = HadithBooksViewModel(repository, SavedStateHandle())
        rule.setContent {
            ProvideLocalizedStrings(AppLanguage.INDONESIAN) {
                MaterialTheme { HadithBooksScreen(viewModel, ReaderPreferences(), onNavigateBack = {}) }
            }
        }

        waitForTag("hadithbook_download_bukhari")
        rule.onNodeWithTag("hadithbook_download_bukhari").performClick()
        // Robolectric's default network is metered mobile data, so a confirmation comes first.
        waitForTag("hadithbooks_confirm")
        rule.onNodeWithTag("hadithbooks_confirm").performClick()
        waitForTag("hadithbook_remove_bukhari")
        waitForTag("hadith_search_btn")
        rule.onNodeWithTag("hadith_search_btn").performClick()
        waitForTag("hadithbooks_search_input")
        rule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("hadithbooks_search_input")))
            .performTextInput("text one")
        waitForTag("hadithbook_hit_bukhari_1")
        rule.onNodeWithTag("hadithbook_hit_bukhari_1").performClick()

        waitForTag("hadithbooks_detail")
        rule.onNodeWithTag("hadithbooks_missing_translation").assertIsDisplayed()
        rule.onNodeWithTag("hadithbooks_translation").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Kembali").performClick()
        waitForTag("hadithbook_hit_bukhari_1")
    }

    @Test
    fun `hadith dock has four tabs with six books second`() {
        assertEquals(
            listOf("dock_hadith_library", "dock_hadith_books", "dock_hadith_saved", "dock_hadith_topics"),
            ContextualDockCatalog.hadithDock.map { it.testTag }
        )
    }
}
