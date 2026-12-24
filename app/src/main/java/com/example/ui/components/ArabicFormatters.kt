package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import com.example.align.TajweedAnalyzer
import com.example.align.TajweedRule
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.ReaderPreferences
import com.example.data.ScriptStyle
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.IndoPakNastaliqFontFamily
import com.example.ui.theme.KfgqpcUthmanicHafsFontFamily
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.theme.TajweedColors

private val ARABIC_INDIC_DIGITS = charArrayOf(
    '٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'
)

/**
 * Formats an ayah number into traditional Arabic-Indic digits with the
 * Quranic end-of-ayah ornament (U+06DD), or clean Western style based on user preference.
 *
 * The digits of [ArabicFontOption.KFGQPC_HAFS] already carry the ornament, so for that [font]
 * only the digits are returned; adding U+06DD would draw a second, empty ornament.
 */
fun formatArabicAyahMarker(
    ayahNumber: Int,
    style: AyahNumberStyle = AyahNumberStyle.ARABIC_INDIC,
    font: ArabicFontOption? = null
): String {
    if (style == AyahNumberStyle.WESTERN) {
        return "($ayahNumber)"
    }
    val digits = ayahNumber.toString().map { ch ->
        if (ch in '0'..'9') ARABIC_INDIC_DIGITS[ch - '0'] else ch
    }.joinToString("")
    return if (font == ArabicFontOption.KFGQPC_HAFS) digits else "\u06DD$digits"
}

/**
 * The text to hand to a text composable for Quran words in [font].
 *
 * KFGQPC Uthmanic Hafs follows King Fahd Complex encoding while the bundled text follows Tanzil:
 * the font draws U+06E1 as the sukun and U+0652 as the silent-letter circle, and has only a
 * placeholder disc for U+06DF and U+06EB. U+06E3 (only 52:37) has no glyph in the font and is
 * left as it is.
 *
 * Draw-time only: never store, match, search or share the result. It preserves length, so
 * character offsets (Tajweed spans) stay valid. It is NOT idempotent (a second pass would turn
 * silent circles into sukun marks), so apply it exactly once, to the original text.
 *
 * [style] is the script the [text] is in: pass [ScriptStyle.UTHMANI] for raw ayah words,
 * whatever the reader's preference is.
 */
fun quranDrawText(text: String, font: ArabicFontOption, style: ScriptStyle): String {
    val rawTanzil = style == ScriptStyle.UTHMANI ||
        style == ScriptStyle.SHEMERLY ||
        style == ScriptStyle.TAJWEED
    if (font != ArabicFontOption.KFGQPC_HAFS || !rawTanzil) return text
    val chars = CharArray(text.length) { i ->
        when (val ch = text[i]) {
            '\u0652' -> '\u06E1'
            '\u06DF' -> '\u0652'
            '\u06EB' -> '\u06EC'
            else -> ch
        }
    }
    return String(chars)
}

@Composable
fun rememberQuranDrawText(text: String, font: ArabicFontOption, style: ScriptStyle): String =
    remember(text, font, style) { quranDrawText(text, font, style) }

/**
 * [quranDrawText] for hard-coded sample lines that carry their own U+06DD ayah markers,
 * which are dropped for the font whose digits already include the ornament.
 */
fun quranSampleDrawText(sample: String, font: ArabicFontOption, style: ScriptStyle): String {
    val text = if (font == ArabicFontOption.KFGQPC_HAFS) sample.replace("\u06DD", "") else sample
    return quranDrawText(text, font, style)
}

fun resolveArabicFontFamily(option: ArabicFontOption): FontFamily = when (option) {
    ArabicFontOption.AMIRI_QURAN -> AmiriQuranFontFamily
    ArabicFontOption.AMIRI_CLASSIC -> AmiriFontFamily
    ArabicFontOption.KFGQPC_HAFS -> KfgqpcUthmanicHafsFontFamily
    ArabicFontOption.SCHEHERAZADE_NEW -> ScheherazadeNewFontFamily
    ArabicFontOption.NOTO_NASKH_ARABIC -> NotoNaskhArabicFontFamily
    ArabicFontOption.INDOPAK_NASTALIQ -> IndoPakNastaliqFontFamily
}

fun enabledTajweedRules(preferences: ReaderPreferences): Set<TajweedRule> = buildSet {
    if (preferences.tajweedMaddEnabled) add(TajweedRule.MADD)
    if (preferences.tajweedGhunnahEnabled) add(TajweedRule.GHUNNAH)
    if (preferences.tajweedQalqalahEnabled) add(TajweedRule.QALQALAH)
    if (preferences.tajweedIkhfaEnabled) add(TajweedRule.IKHFA)
    if (preferences.tajweedIdghamEnabled) add(TajweedRule.IDGHAM)
}

fun tajweedColorFor(rule: TajweedRule, colors: TajweedColors): Color = when (rule) {
    TajweedRule.GHUNNAH -> colors.ghunnah
    TajweedRule.QALQALAH -> colors.qalqalah
    TajweedRule.MADD -> colors.madd
    TajweedRule.IKHFA -> colors.ikhfa
    TajweedRule.IDGHAM -> colors.idgham
}

/**
 * Renders Arabic display text with optional WCAG AA-safe Tajweed rule highlights,
 * filtered to the user's selected [enabledRules].
 *
 * Rules are analysed on the original [text]; when [font] is given, the drawn characters are
 * then adapted with [quranDrawText].
 */
fun buildTajweedAnnotatedString(
    text: String,
    enabled: Boolean,
    colors: TajweedColors,
    enabledRules: Set<TajweedRule> = TajweedRule.entries.toSet(),
    font: ArabicFontOption? = null,
    scriptStyle: ScriptStyle = ScriptStyle.UTHMANI
): AnnotatedString = buildAnnotatedString {
    append(if (font == null) text else quranDrawText(text, font, scriptStyle))
    if (enabled && enabledRules.isNotEmpty() && text.isNotEmpty()) {
        val spans = TajweedAnalyzer.analyze(text)
        for (span in spans) {
            if (span.rule in enabledRules &&
                span.start in text.indices &&
                span.endExclusive <= text.length &&
                span.start < span.endExclusive
            ) {
                addStyle(
                    style = SpanStyle(color = tajweedColorFor(span.rule, colors)),
                    start = span.start,
                    end = span.endExclusive
                )
            }
        }
    }
}
