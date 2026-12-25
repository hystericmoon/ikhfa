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

/** Small low seen, only in 52:37. The Hafs font has a placeholder disc for it. */
private const val SMALL_LOW_SEEN = '\u06E3'

/** Four rare Madinah marks that IndoPak Nastaliq draws wrong or out of place (52:37, 11:41, 12:11, 41:44). */
private val INDOPAK_FALLBACK_SIGNS = setOf('\u06E3', '\u06EA', '\u06EB', '\u06EC')

/**
 * Maps Quran words to the code points [font] draws them with. Length-preserving, so character
 * offsets (Tajweed spans) stay valid.
 *
 * KFGQPC Uthmanic Hafs follows King Fahd Complex encoding while the app's text follows Tanzil:
 * the font draws U+06E1 as the sukun and U+0652 as the silent-letter circle, and has only a
 * placeholder disc for U+06DF, U+06EB and U+06E3. It writes iqlab as a single vowel mark plus
 * the small meem, where Tanzil keeps the tanween. A word holding U+06E3 is left unmapped, because
 * [quranDrawText] draws it in a Tanzil-encoded font.
 *
 * IndoPak Nastaliq draws wrong signs for U+06E5 (small waw) and U+06E6 (small yeh), so they are
 * swapped for U+0657 (inverted damma) and U+0656 (subscript alef), matching `toIndoPakDisplay`.
 * It also draws a floating blob for U+06E0 (rectangular zero), so U+06E0 is mapped to U+06DF
 * (blank in that font, matching Indo-Pak print). Words holding [INDOPAK_FALLBACK_SIGNS] are left
 * unmapped because [quranDrawText] draws them in [AmiriQuranFontFamily].
 *
 * NOT idempotent (a second pass would turn silent circles into sukun marks).
 */
internal fun quranDrawChars(text: String, font: ArabicFontOption): String {
    if (font == ArabicFontOption.INDOPAK_NASTALIQ) {
        if ('\u06E5' !in text && '\u06E6' !in text && '\u06E0' !in text) return text
        val foreign = wordsContaining(text, INDOPAK_FALLBACK_SIGNS)
        val chars = text.toCharArray()
        for (i in chars.indices) {
            if (foreign.any { i in it }) continue
            when (chars[i]) {
                '\u06E5' -> chars[i] = '\u0657'
                '\u06E6' -> chars[i] = '\u0656'
                '\u06E0' -> chars[i] = '\u06DF'
            }
        }
        return String(chars)
    }
    if (font != ArabicFontOption.KFGQPC_HAFS) return text
    val chars = text.toCharArray()
    val foreign = wordsContaining(text, setOf(SMALL_LOW_SEEN))
    for (i in chars.indices) {
        if (foreign.any { i in it }) continue
        when (chars[i]) {
            '\u0652' -> chars[i] = '\u06E1'
            '\u06DF' -> chars[i] = '\u0652'
            '\u06EB' -> chars[i] = '\u06EC'
            // Iqlab: before the small meem the Madinah print has one vowel mark, not a tanween,
            // and this font only positions the meem for that form.
            '\u064B', '\u064C', '\u064D' ->
                if (text.getOrNull(i + 1) == '\u06E2' || text.getOrNull(i + 1) == '\u06ED') chars[i] += 3
        }
    }
    return String(chars)
}

private fun wordsContaining(text: String, targets: Set<Char>): List<IntRange> {
    if (text.none { it in targets }) return emptyList()
    return Regex("\\S+").findAll(text).filter { m -> m.value.any { it in targets } }.map { it.range }.toList()
}

/**
 * The text to hand to a text composable for Quran words in [font].
 *
 * Draw-time only: never store, match, search or share the result, and apply it exactly once, to
 * the original text.
 */
fun quranDrawText(text: String, font: ArabicFontOption): AnnotatedString = buildAnnotatedString {
    append(quranDrawChars(text, font))
    when (font) {
        ArabicFontOption.KFGQPC_HAFS -> {
            wordsContaining(text, setOf(SMALL_LOW_SEEN)).forEach {
                addStyle(SpanStyle(fontFamily = AmiriQuranFontFamily), it.first, it.last + 1)
            }
        }
        ArabicFontOption.INDOPAK_NASTALIQ -> {
            wordsContaining(text, INDOPAK_FALLBACK_SIGNS).forEach {
                addStyle(SpanStyle(fontFamily = AmiriQuranFontFamily), it.first, it.last + 1)
            }
        }
        else -> Unit
    }
}

@Composable
fun rememberQuranDrawText(text: String, font: ArabicFontOption): AnnotatedString =
    remember(text, font) { quranDrawText(text, font) }

/**
 * [quranDrawText] for hard-coded sample lines that carry their own U+06DD ayah markers,
 * which are dropped for the font whose digits already include the ornament.
 */
fun quranSampleDrawText(sample: String, font: ArabicFontOption): AnnotatedString {
    val text = if (font == ArabicFontOption.KFGQPC_HAFS) sample.replace("\u06DD", "") else sample
    return quranDrawText(text, font)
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
    font: ArabicFontOption? = null
): AnnotatedString = buildAnnotatedString {
    if (font == null) append(text) else append(quranDrawText(text, font))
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
