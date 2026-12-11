package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import com.example.align.TajweedAnalyzer
import com.example.align.TajweedRule
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.TajweedColors

private val ARABIC_INDIC_DIGITS = charArrayOf(
    '٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'
)

/**
 * Formats an ayah number into traditional Arabic-Indic digits with the
 * Quranic end-of-ayah ornament (U+06DD), or clean Western style based on user preference.
 */
fun formatArabicAyahMarker(
    ayahNumber: Int,
    style: AyahNumberStyle = AyahNumberStyle.ARABIC_INDIC
): String {
    if (style == AyahNumberStyle.WESTERN) {
        return "($ayahNumber)"
    }
    val digits = ayahNumber.toString().map { ch ->
        if (ch in '0'..'9') ARABIC_INDIC_DIGITS[ch - '0'] else ch
    }.joinToString("")
    return "\u06DD$digits"
}

fun resolveArabicFontFamily(option: ArabicFontOption): FontFamily = when (option) {
    ArabicFontOption.AMIRI_QURAN -> AmiriQuranFontFamily
    ArabicFontOption.AMIRI_CLASSIC -> AmiriFontFamily
}

fun tajweedColorFor(rule: TajweedRule, colors: TajweedColors): Color = when (rule) {
    TajweedRule.GHUNNAH -> colors.ghunnah
    TajweedRule.QALQALAH -> colors.qalqalah
    TajweedRule.MADD -> colors.madd
    TajweedRule.IKHFA -> colors.ikhfa
    TajweedRule.IDGHAM -> colors.idgham
}

/**
 * Renders unmodified Uthmani text with optional WCAG AA-safe Tajweed rule highlights.
 */
fun buildTajweedAnnotatedString(
    text: String,
    enabled: Boolean,
    colors: TajweedColors
): AnnotatedString = buildAnnotatedString {
    append(text)
    if (enabled && text.isNotEmpty()) {
        val spans = TajweedAnalyzer.analyze(text)
        for (span in spans) {
            if (span.start in text.indices && span.endExclusive <= text.length && span.start < span.endExclusive) {
                addStyle(
                    style = SpanStyle(color = tajweedColorFor(span.rule, colors)),
                    start = span.start,
                    end = span.endExclusive
                )
            }
        }
    }
}
