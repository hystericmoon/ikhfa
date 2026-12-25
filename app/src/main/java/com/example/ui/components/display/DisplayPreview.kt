package com.example.ui.components.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Ayah
import com.example.data.FootnoteParser
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.TranslationKeys
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.enabledTajweedRules
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.rememberDrawnWidthRoom
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.localization.lString
import com.example.ui.reader.resolveMushafEditionPalette
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.theme.LocalTajweedColors
import com.example.ui.theme.resolveReadingSurfaceColors

/** One ayah for the live preview, with its texts as the reader would show them. */
@Immutable
data class DisplayPreviewAyah(val ayah: Ayah, val translation: String?, val latin: String?)

private class PreviewLines(
    val number: Int,
    val words: List<String>,
    val latin: String?,
    val translation: String?
)

/**
 * The reading surface in small: the same colours, word drawing, fonts, line height and word
 * spacing as the reader. The Quran text itself is never changed here.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DisplayPreview(
    preferences: ReaderPreferences,
    ayat: List<DisplayPreviewAyah>,
    modifier: Modifier = Modifier,
    /** False when the preview is itself inside a scrolling list. */
    scrolls: Boolean = true
) {
    val surface = resolveReadingSurfaceColors(preferences.readingSurface)
    val palette = remember(preferences.scriptStyle, surface) {
        resolveMushafEditionPalette(preferences.scriptStyle, surface)
    }
    val tajweed = LocalTajweedColors.current
    val rules = enabledTajweedRules(preferences)
    val font = resolveArabicFontFamily(preferences.arabicFontOption)
    val translationOn = preferences.selectedTranslationKey.isNotBlank()
    val isAppDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val lines = if (ayat.isNotEmpty()) {
        ayat.map {
            PreviewLines(
                it.ayah.ayah,
                QuranScriptFormatter.formatDisplayWords(it.ayah, preferences.scriptStyle),
                it.latin,
                it.translation
            )
        }
    } else {
        val sample = lString(R.string.setting_font_sample)
        listOf(
            PreviewLines(
                1,
                sample.trim().split(" ").filter { it.isNotBlank() }
                    .map { QuranScriptFormatter.formatWord(it, preferences.scriptStyle) },
                lString(R.string.setting_latin_sample),
                lString(
                    if (preferences.selectedTranslationKey == TranslationKeys.INDONESIAN_KEMENAG) {
                        R.string.setting_translation_sample_kemenag
                    } else {
                        R.string.setting_translation_sample
                    }
                )
            )
        )
    }

    val arabicStyle = MaterialTheme.typography.bodyLarge.copy(
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
        localeList = LocaleList("ar")
    )
    val size = preferences.arabicFontSizeSp
    val lineHeight = (size * preferences.arabicLineHeightMultiplier).sp
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier
            .fillMaxWidth()
            // Only the frame is glass: the page itself is opaque, with no tint over the text.
            .glass(GlassRole.CARD, 24.dp)
            .clip(shape)
            .background(surface.canvasBackground)
            .testTag("display_sticky_live_preview")
            .then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        lines.forEach { line ->
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(preferences.wordSpacingDp.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
                ) {
                    val word: @Composable (String) -> Unit = { text ->
                        val room = rememberDrawnWidthRoom()
                        Text(
                            text = buildTajweedAnnotatedString(
                                text = text,
                                enabled = preferences.tajweedColorsEnabled,
                                colors = tajweed,
                                enabledRules = rules,
                                font = preferences.arabicFontOption
                            ),
                            fontFamily = font,
                            fontSize = size.sp,
                            lineHeight = lineHeight,
                            style = arabicStyle,
                            color = surface.primaryInk,
                            onTextLayout = room.onTextLayout,
                            modifier = Modifier.padding(horizontal = 2.dp).then(room.modifier)
                        )
                    }
                    line.words.dropLast(1).forEach { word(it) }
                    // The number stays beside the last word.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        line.words.lastOrNull()?.let { word(it) }
                        Text(
                            text = formatArabicAyahMarker(line.number, preferences.ayahNumberStyle, preferences.arabicFontOption),
                            fontFamily = font,
                            fontSize = (size * 0.8f).sp,
                            lineHeight = lineHeight,
                            style = arabicStyle,
                            color = palette.medallionColor,
                            modifier = Modifier.padding(horizontal = 4.dp).testTag("display_preview_ayah_number")
                        )
                    }
                }
            }
            if (preferences.showLatinTransliteration && !line.latin.isNullOrBlank()) {
                val latinSize = (preferences.translationFontSizeSp - 0.5f).coerceAtLeast(12f)
                Text(
                    text = line.latin,
                    style = RoomType.Body.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontStyle = FontStyle.Italic,
                        fontSize = latinSize.sp,
                        lineHeight = (latinSize * 1.45f).sp
                    ),
                    color = surface.ornamentAccent,
                    modifier = Modifier.fillMaxWidth().testTag("display_preview_latin_sample")
                )
            }
            if (translationOn && !line.translation.isNullOrBlank()) {
                Text(
                    text = footnoted(line.translation, roomColors().accent.takeIf { surface.isDark == isAppDark } ?: surface.ornamentAccent),
                    style = RoomType.Body.copy(
                        fontSize = preferences.translationFontSizeSp.sp,
                        lineHeight = (preferences.translationFontSizeSp * 1.42f).sp
                    ),
                    color = surface.secondaryInk,
                    modifier = Modifier.fillMaxWidth().testTag("display_preview_translation")
                )
            }
        }
    }
}

/** [text] unchanged, with its footnote markers raised as the reader raises them. */
private fun footnoted(text: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    FootnoteParser.findMarkers(text).forEach {
        addStyle(
            SpanStyle(color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, baselineShift = BaselineShift.Superscript),
            it.startIndex,
            it.endIndex
        )
    }
}
