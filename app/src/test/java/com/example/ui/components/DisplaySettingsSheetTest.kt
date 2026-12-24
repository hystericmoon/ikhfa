package com.example.ui.components

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.IkhfaAppGraph
import com.example.align.TajweedRule
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.MushafDisplayStyle
import com.example.data.ReaderPreferences
import com.example.data.ReadingSurfacePreset
import com.example.data.ScriptStyle
import com.example.ui.components.display.DisplayPreviewAyah
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.theme.IkhfaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class DisplaySettingsSheetTest {

    @get:Rule
    val rule = createComposeRule()

    private var prefs by mutableStateOf(ReaderPreferences())
    private val calls = mutableListOf<Pair<String, Any?>>()

    private fun open(
        initial: ReaderPreferences = ReaderPreferences(),
        ayat: List<DisplayPreviewAyah> = emptyList()
    ) {
        prefs = initial
        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT) {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    fun said(name: String, value: Any?) { calls.add(name to value) }
                    DisplaySettingsSheet(
                        preferences = prefs,
                        onFontSizeChange = { said("size", it); prefs = prefs.copy(arabicFontSizeSp = it) },
                        onArabicFontOptionChange = { said("font", it); prefs = prefs.copy(arabicFontOption = it) },
                        onScriptStyleChange = { said("script", it); prefs = prefs.copy(scriptStyle = it) },
                        onReadingSurfaceChange = { said("surface", it); prefs = prefs.copy(readingSurface = it) },
                        onMushafDisplayStyleChange = { said("mushaf", it); prefs = prefs.copy(mushafDisplayStyle = it) },
                        onLineHeightChange = { said("line", it); prefs = prefs.copy(arabicLineHeightMultiplier = it) },
                        onTranslationFontSizeChange = { said("translationSize", it); prefs = prefs.copy(translationFontSizeSp = it) },
                        onWordSpacingChange = { said("spacing", it); prefs = prefs.copy(wordSpacingDp = it) },
                        onAyahNumberStyleChange = { said("number", it); prefs = prefs.copy(ayahNumberStyle = it) },
                        onTajweedColorsChange = { said("tajweed", it); prefs = prefs.copy(tajweedColorsEnabled = it) },
                        onTajweedRuleToggle = { rule, on ->
                            said("rule", rule to on)
                            if (rule == TajweedRule.GHUNNAH) prefs = prefs.copy(tajweedGhunnahEnabled = on)
                        },
                        onShowLatinTransliterationChange = { said("latin", it); prefs = prefs.copy(showLatinTransliteration = it) },
                        onOpenTranslationSettings = { said("openTranslation", null) },
                        onMutashabihatAlertsChange = { said("similar", it); prefs = prefs.copy(mutashabihatAlertsEnabled = it) },
                        onKeepScreenOnChange = { said("screenOn", it); prefs = prefs.copy(keepScreenOn = it) },
                        previewAyat = ayat,
                        onDismiss = { said("close", null) }
                    )
                }
            }
        }
    }

    private fun tag(tag: String): SemanticsNodeInteraction = rule.onNodeWithTag(tag)

    private fun press(tag: String) {
        tag(tag).performScrollTo().performClick()
    }

    private fun tab(tag: String) {
        tag(tag).performClick()
        rule.waitForIdle()
    }

    private fun slide(tag: String, to: Float) {
        tag(tag).performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(to) }
        rule.waitForIdle()
    }

    private fun last(name: String): Any? = calls.last { it.first == name }.second

    /** Layout of the first word in the preview. */
    private fun previewWord(): TextLayoutResult {
        rule.waitForIdle()
        val node = rule.onAllNodes(hasAnyAncestor(hasTestTag("display_sticky_live_preview")), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .first { SemanticsActions.GetTextLayoutResult in it.config }
        val out = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(out)
        return out.first()
    }

    private fun previewColoredSpans(): Int {
        rule.waitForIdle()
        return rule.onAllNodes(hasAnyAncestor(hasTestTag("display_sticky_live_preview")), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { it.config.getOrElse(SemanticsProperties.Text) { emptyList() } }
            .sumOf { text -> text.spanStyles.count { it.item.color != Color.Unspecified } }
    }

    @Test
    fun closeIsOneControl() {
        open()
        tag("appearance_close_button").assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).performClick()
        assertEquals(listOf<Pair<String, Any?>>("close" to null), calls)
        rule.onNodeWithTag("appearance_nav_close_button").assertDoesNotExist()
    }

    @Test
    fun fourTabsSelectAndShowTheirOwnOptions() {
        open()
        tag("display_tab_font_script").assertIsSelected()
        tag("font_size_slider").assertExists()
        tab("display_tab_layout")
        tag("display_tab_layout").assertIsSelected()
        tag("surface_preset_app_theme").assertExists()
        rule.onNodeWithTag("font_size_slider").assertDoesNotExist()
        tab("display_tab_tajweed")
        tag("sheet_tajweed_switch").assertExists()
        tab("display_tab_reading")
        tag("sheet_keep_screen_switch").assertExists()
        tag("display_sticky_live_preview").assertIsDisplayed()
    }

    @Test
    fun textSizeStepsSlidesAndChangesThePreview() {
        open()
        val before = previewWord().layoutInput.style.fontSize.value
        press("font_increase_button")
        assertEquals(32f, last("size"))
        press("font_decrease_button")
        assertEquals(30f, last("size"))
        slide("font_size_slider", 41f)
        assertEquals(42f, last("size"))
        assertNotEquals(before, previewWord().layoutInput.style.fontSize.value)
        rule.onNode(hasText("42 sp")).assertExists()
    }

    @Test
    fun editionsAndFontsAreRadioRows() {
        open()
        press("script_style_${ScriptStyle.INDO_PAK.key}")
        assertEquals(ScriptStyle.INDO_PAK, last("script"))
        tag("script_style_${ScriptStyle.INDO_PAK.key}").assertIsSelected()
        for (style in listOf(ScriptStyle.UTHMANI, ScriptStyle.UTHMANI_REGULAR, ScriptStyle.SHEMERLY, ScriptStyle.LPMQ)) {
            tag("script_style_${style.key}").assertExists()
        }

        rule.onNodeWithTag("font_card_${ArabicFontOption.AMIRI_QURAN.key}").assertDoesNotExist()
        press("custom_font_override_row")
        ArabicFontOption.entries.forEach { tag("font_card_${it.key}").assertExists() }
        press("font_card_${ArabicFontOption.AMIRI_QURAN.key}")
        assertEquals(ArabicFontOption.AMIRI_QURAN, last("font"))
        press("custom_font_reset_btn")
        assertEquals(prefs.scriptStyle.recommendedFont(), last("font"))
    }

    @Test
    fun tajweedScriptStyleShowsAsUthmani() {
        open(ReaderPreferences(scriptStyle = ScriptStyle.TAJWEED))
        tag("script_style_${ScriptStyle.UTHMANI.key}").assertIsSelected()
    }

    @Test
    fun pageOptionsKeepTheirValuesAndSurfaceChangesThePreview() {
        open()
        val ink = previewWord().layoutInput.style.color
        tab("display_tab_layout")
        press("surface_preset_${ReadingSurfacePreset.TRUE_BLACK_OLED.key}")
        assertEquals(ReadingSurfacePreset.TRUE_BLACK_OLED, last("surface"))
        assertNotEquals(ink, previewWord().layoutInput.style.color)

        press("sheet_mushaf_15line_switch")
        assertEquals(MushafDisplayStyle.FLOW, last("mushaf"))
        press("sheet_mushaf_15line_switch")
        assertEquals(MushafDisplayStyle.FIXED_15_LINE, last("mushaf"))

        press("line_height_slider_plus")
        assertEquals(2.2f, last("line"))
        slide("line_height_slider", 1.93f)
        assertEquals(1.95f, last("line"))
        press("word_spacing_slider_minus")
        assertEquals(7f, last("spacing"))
        slide("word_spacing_slider", 11.6f)
        assertEquals(12f, last("spacing"))

        press("ayah_num_western")
        assertEquals(AyahNumberStyle.WESTERN, last("number"))
        rule.onNode(hasText("(1)") and hasAnyAncestor(hasTestTag("display_sticky_live_preview")), useUnmergedTree = true)
            .assertExists()
        press("ayah_num_arabic_indic")
        assertEquals(AyahNumberStyle.ARABIC_INDIC, last("number"))
    }

    @Test
    fun tajweedSwitchRulesAndExplanation() {
        open()
        assertEquals(0, previewColoredSpans())
        tab("display_tab_tajweed")
        tag("tajweed_rule_chip_ghunnah").assertIsNotEnabled()
        press("sheet_tajweed_switch")
        assertEquals(true, last("tajweed"))
        tag("tajweed_rule_chip_ghunnah").assertIsEnabled()
        assertTrue("Preview shows rule colors", previewColoredSpans() > 0)

        TajweedRule.entries.forEach {
            val name = it.name.lowercase()
            tag("tajweed_rule_chip_$name").assertExists()
            tag("tajweed_rule_info_$name").assertExists()
        }
        press("tajweed_rule_chip_ghunnah")
        assertEquals(TajweedRule.GHUNNAH to false, last("rule"))

        rule.onNodeWithTag("tajweed_rule_legend_card").assertDoesNotExist()
        press("tajweed_rule_info_madd")
        tag("tajweed_rule_legend_card").assertExists()
        press("tajweed_rule_info_madd")
        rule.onNodeWithTag("tajweed_rule_legend_card").assertDoesNotExist()
    }

    @Test
    fun translationOptionsKeepTheirValues() {
        open()
        tab("display_tab_reading")
        press("sheet_translation_settings_shortcut")
        assertEquals("openTranslation", calls.last().first)
        press("translation_size_slider_plus")
        assertEquals(15f, last("translationSize"))
        slide("translation_size_slider", 18.4f)
        assertEquals(18f, last("translationSize"))
        press("sheet_latin_transliteration_switch")
        assertEquals(true, last("latin"))
        tag("display_preview_latin_sample").assertExists()
        press("sheet_mutashabihat_switch")
        assertEquals(false, last("similar"))
        press("sheet_keep_screen_switch")
        assertEquals(false, last("screenOn"))
    }

    @Test
    fun translationOffDisablesTheSizeUnlessLatinUsesIt() {
        open(ReaderPreferences(selectedTranslationKey = ""))
        rule.onNodeWithTag("display_preview_translation", useUnmergedTree = true).assertDoesNotExist()
        tab("display_tab_reading")
        tag("translation_size_slider_plus").performScrollTo().assertIsNotEnabled()
        rule.onNode(hasText("Translation is off, so there is no text to resize.")).assertExists()
        press("sheet_latin_transliteration_switch")
        tag("translation_size_slider_plus").assertIsEnabled()
    }

    private fun everyTabOpensWithThePreviewInTheList() {
        open()
        rule.waitForIdle()
        val start = tag("display_options").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        assertEquals("Opens at the top", 0f, start)
        for (name in listOf("display_tab_layout", "display_tab_tajweed", "display_tab_reading", "display_tab_font_script")) {
            tab(name)
            tag("display_sticky_live_preview").assertExists()
        }
        // The preview is the first thing in the options, so it can be scrolled away.
        rule.onNode(hasTestTag("display_sticky_live_preview") and hasAnyAncestor(hasTestTag("display_options")))
            .assertExists()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-xhdpi")
    fun landscapeScrollsThePreviewAway() = everyTabOpensWithThePreviewInTheList()

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi", fontScale = 2f)
    fun hugeTextScrollsThePreviewAway() = everyTabOpensWithThePreviewInTheList()

    @Test
    fun previewShowsTheGivenAyahWithItsTranslation() {
        val ayah = runBlocking {
            IkhfaAppGraph.get(ApplicationProvider.getApplicationContext<Context>())
                .quranRepository.getAyatForSurah(2).first { it.ayah == 255 }
        }
        open(ayat = listOf(DisplayPreviewAyah(ayah, "Given translation", null)))
        rule.onNode(hasText("Given translation"), useUnmergedTree = true).assertExists()
        assertEquals(ayah.displayWords.first().length, previewWord().layoutInput.text.length)
    }
}
