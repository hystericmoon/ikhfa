package com.example.ui.room

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertTrue
import org.robolectric.annotation.GraphicsMode
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.home.JuzStrength
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.theme.IkhfaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp")
class RoomPartsTest {

    @get:Rule
    val rule = createComposeRule()

    private fun show(content: @Composable () -> Unit) {
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        rule.setContent {
            CompositionLocalProvider(LocalLocalizedResources provides resources) {
                IkhfaTheme { content() }
            }
        }
    }

    private fun role(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private var tab by mutableIntStateOf(0)
    private var backs = 0
    private lateinit var header: RoomHeaderState

    private fun showRoom() = show {
        header = rememberRoomHeaderState()
        RoomScaffold(
            room = Room.QURAN,
            title = "Quran",
            onBack = { backs++ },
            status = "Last read Al-Baqara 2:255",
            signature = { Box(Modifier.fillMaxWidth().height(80.dp).testTag("signature")) },
            tabs = listOf(RoomTab("Surahs", "tab_a"), RoomTab("Saved", "tab_b"), RoomTab("Queue", "tab_c")),
            selectedTab = tab,
            onTabSelected = { tab = it },
            headerState = header
        ) { page ->
            LazyColumn(Modifier.fillMaxSize().testTag("list_$page")) {
                items(60) { Text("Page $page row $it", Modifier.height(48.dp)) }
            }
        }
    }

    @Test
    fun tabsAreTabsAndOneIsSelected() {
        showRoom()
        rule.onNodeWithTag("tab_a").assert(role(Role.Tab)).assertIsSelected().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithTag("tab_b").assert(role(Role.Tab)).assertIsNotSelected()
    }

    @Test
    fun tabClicksAndSwipesAgree() {
        showRoom()
        rule.onNodeWithTag("tab_b").performClick()
        rule.waitForIdle()
        assertEquals(1, tab)
        rule.onNodeWithText("Page 1 row 0").assertIsDisplayed()
        rule.onNodeWithTag("list_1").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(2, tab)
        rule.onNodeWithTag("tab_c").assertIsSelected()
        rule.onNodeWithText("Page 2 row 0").assertIsDisplayed()
        // A tab set from outside moves the pages too.
        tab = 0
        rule.waitForIdle()
        rule.onNodeWithText("Page 0 row 0").assertIsDisplayed()
        assertEquals(0, tab)
    }

    @Test
    fun theHeaderCollapsesOnScrollAndTabsStillWork() {
        showRoom()
        rule.onNodeWithTag("signature").assertIsDisplayed()
        assertEquals(0f, header.collapsedFraction)
        rule.onNodeWithTag("list_0").performTouchInput { swipeUp() }
        rule.waitForIdle()
        assertEquals(1f, header.collapsedFraction)
        rule.onNodeWithTag("signature").assertDoesNotExist()
        // The title moves to the icon row, once.
        rule.onNodeWithText("Quran").assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
        rule.onNodeWithTag("tab_b").performClick()
        rule.waitForIdle()
        assertEquals(1, tab)
        rule.onNodeWithTag("list_1").performTouchInput { swipeDown() }
        rule.waitForIdle()
        assertEquals(0f, header.collapsedFraction)
        rule.onNodeWithTag("signature").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h320dp-land")
    fun aTallHeaderCanBePushedAwayInLandscape() {
        show {
            header = rememberRoomHeaderState()
            RoomScaffold(
                room = Room.MEMORIZE,
                title = "Memorize",
                onBack = {},
                largeTitle = false,
                signature = { Box(Modifier.fillMaxWidth().height(400.dp).testTag("flower")) },
                tabs = listOf(RoomTab("Today", "tab_a"), RoomTab("Map", "tab_b")),
                headerState = header
            ) { Text("Nothing to scroll") }
        }
        rule.onNodeWithTag("flower").performTouchInput { swipeUp() }
        rule.waitForIdle()
        assertEquals(1f, header.collapsedFraction)
        rule.onNodeWithTag("tab_a").assertIsDisplayed()
        rule.onNodeWithText("Nothing to scroll").assertIsDisplayed()
    }

    @Test
    fun theWholeSwitchRowIsOneSwitch() {
        var on by mutableStateOf(false)
        show { RoomSwitchRow("Card motion", on, { on = it }, Modifier.testTag("row"), supporting = "Pictures drift") }
        rule.onNodeWithTag("row").assert(role(Role.Switch)).assertIsOff().performClick().assertIsOn()
        assertEquals(true, on)
    }

    @Test
    fun aGemSwitchOnItsOwnIsASwitch() {
        var on by mutableStateOf(true)
        show { GemSwitch(on, { on = it }, Modifier.testTag("switch")) }
        rule.onNodeWithTag("switch").assert(role(Role.Switch)).assertIsOn().performClick().assertIsOff()
    }

    @Test
    fun theJuzStripIsOneSlider() {
        var juz by mutableIntStateOf(1)
        show { JuzStrip(List(30) { JuzStrength.UNTOUCHED }, juz, { juz = it }) }
        val strip = rule.onNodeWithTag("juz_strip")
        strip.assertContentDescriptionEquals("Jump to juz")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Juz 1"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(1f, 1f..30f, 28)))
            .assertHeightIsAtLeast(48.dp)
        strip.performSemanticsAction(SemanticsActions.SetProgress) { it(18f) }
        assertEquals(18, juz)
        strip.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Juz 18"))
        strip.performTouchInput { click(centerRight.copy(x = centerRight.x - 1f)) }
        assertEquals(30, juz)
        strip.performTouchInput { swipeRight(startX = 1f, endX = width / 2f) }
        assertEquals(16, juz)
    }

    @Test
    fun gemNumbersSpeakTheirState() {
        show {
            androidx.compose.foundation.layout.Column {
                GemNumber(1, GemState.NOT_STARTED, Modifier.testTag("a"))
                GemNumber(2, GemState.LEARNING, Modifier.testTag("b"))
                GemNumber(3, GemState.KNOWN, Modifier.testTag("c"))
            }
        }
        rule.onNodeWithTag("a").assertContentDescriptionEquals("1, Not started")
        rule.onNodeWithTag("b").assertContentDescriptionEquals("2, Learning")
        rule.onNodeWithTag("c").assertContentDescriptionEquals("3, Known")
    }

    private fun top(text: String) = with(rule.density) { rule.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y.toDp().value }

    private fun showGlassRoom(rows: Int = 60) = show {
        header = rememberRoomHeaderState()
        RoomScaffold(
            room = Room.QURAN,
            title = "Quran",
            onBack = {},
            status = "114 surahs",
            tabs = listOf(RoomTab("Surah", "tab_a"), RoomTab("Juz", "tab_b")),
            headerState = header
        ) {
            LazyColumn(Modifier.fillMaxSize().testTag("list")) {
                items(rows) { Text("row $it", Modifier.height(48.dp)) }
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun theTitlePanelRestsBelowTheDrawingAndCollapsesToTheTabs() {
        showGlassRoom()
        // The panel rests at 262dp; its title is 18dp inside it.
        assertEquals(280f, top("Quran"), 4f)
        val tabsAtRest = top("Surah")
        rule.onNodeWithTag("list").performTouchInput { swipeUp(startY = bottom - 1f, endY = top + 1f) }
        rule.waitForIdle()
        assertEquals(1f, header.collapsedFraction)
        // The title is in the icon row, once, and the tabs stay under it.
        rule.onNodeWithText("Quran").assertIsDisplayed()
        assert(top("Quran") < 60f)
        assert(top("Surah") < 120f && top("Surah") < tabsAtRest)
        rule.onNodeWithText("114 surahs").assertDoesNotExist()
        rule.onNodeWithTag("tab_a").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h470dp")
    fun aShortWindowHasNoSpaceForTheDrawing() {
        showGlassRoom(rows = 3)
        assert(top("Quran") < 110f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp")
    fun aShorterWindowHasLessSpaceForTheDrawing() {
        showGlassRoom(rows = 3)
        assert(top("Quran") in 120f..230f) { top("Quran") }
    }

    @Test
    fun iconButtonsAndChoicesKeepFullTargets() {
        show {
            androidx.compose.foundation.layout.Column {
                RoomIconButton(RoomIcons.Save, "Saved", {}, Modifier.testTag("icon"))
                RoomRow("Al-Faatiha", Modifier.testTag("row"), onClick = {}, place = com.example.ui.glass.GroupPlace.ONLY)
                RoomFloatBar("Continue", "Al-Baqara 2:255", {}, Modifier.testTag("bar"))
            }
        }
        rule.onNodeWithTag("icon").assert(role(Role.Button)).assertHeightIsAtLeast(48.dp)
        rule.onNodeWithTag("row").assert(role(Role.Button)).assertHeightIsAtLeast(72.dp)
        rule.onNodeWithText("Al-Baqara 2:255").assert(role(Role.Button)).assertHeightIsAtLeast(72.dp)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun choicesSplitNoWordAtDoubleText() {
        val sets = listOf(
            listOf("English", "Indonesia"),
            listOf("Arab-Indic", "Western"),
            listOf("5 ayat", "10 ayat"),
            listOf("20 ayat", "Belum dulu")
        )
        show {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                // As narrow as the card of a 360dp phone.
                Column(Modifier.width(288.dp)) { sets.forEach { RoomChoice(it, 0, {}) } }
            }
        }
        sets.flatten().forEach { label ->
            val results = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText(label, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            val text = results.single()
            (0 until text.lineCount - 1).forEach { line ->
                val before = label[text.getLineEnd(line) - 1]
                assertTrue("$label is split after line $line", before.isWhitespace() || before == '-')
            }
        }
    }

    @Test
    fun tabRowsUseTheFewestRowsAndTheNarrowestWidest() {
        assertEquals(listOf(4), tabRows(listOf(100, 100, 100, 100), 400))
        assertEquals(listOf(2, 2), tabRows(listOf(100, 100, 100, 100), 300))
        assertEquals(listOf(2, 3), tabRows(listOf(150, 150, 80, 80, 80), 320))
        assertEquals(listOf(3, 2), tabRows(listOf(80, 80, 80, 150, 150), 320))
        assertEquals(listOf(2, 2, 1), tabRows(listOf(100, 100, 100, 100, 100), 220))
        assertEquals(null, tabRows(listOf(100, 301, 100), 300))
    }

    private var picked by mutableIntStateOf(0)

    private fun showLongTabs(scale: Float) = show {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = scale)) {
            RoomTabs(
                listOf("Display", "Reciting", "Offline audio", "Application").mapIndexed { i, it -> RoomTab(it, "tab_$i") },
                picked,
                { picked = it },
                Modifier.testTag("tabs")
            )
        }
    }

    private fun tabBounds() = List(4) { rule.onNodeWithTag("tab_$it").fetchSemanticsNode().boundsInRoot }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun tabsWrapIntoTwoRowsWithLargeText() {
        showLongTabs(2f)
        val room = rule.onNodeWithTag("tabs").fetchSemanticsNode().boundsInRoot
        repeat(4) { rule.onNodeWithTag("tab_$it").assertIsDisplayed().assertHeightIsAtLeast(48.dp) }
        val bounds = tabBounds()
        bounds.forEach { assertTrue("$it outside $room", it.left >= room.left && it.right <= room.right) }
        assertEquals(2, bounds.map { it.top }.distinct().size)
        rule.onNodeWithTag("tab_3").performClick().assertIsSelected()
        assertEquals(3, picked)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun tabsStayOnOneRowAtNormalText() {
        showLongTabs(1f)
        assertEquals(1, tabBounds().map { it.top }.distinct().size)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [36], qualifiers = "w640dp-h360dp-land")
    fun tabsKeepOneRowInAShortWindow() {
        showLongTabs(2f)
        assertEquals(1, tabBounds().map { it.top }.distinct().size)
    }
}
