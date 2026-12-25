package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The dot of the brand nun. Decorative only: 2.4:1 on a light background. */
val BrandGold = Color(0xFFC9A227)

// Error colours of every palette, light and dark.
val LightError = Color(0xFFB3261E)
val LightOnError = Color(0xFFFFFFFF)
val DarkError = Color(0xFFF2B8B5)
val DarkOnError = Color(0xFF601410)

/**
 * Semantic WCAG AA+ status tokens for Recite-along word feedback (always paired with icon/underline).
 */
@Immutable
data class RecitationStatusColors(
    val correctText: Color,
    val correctContainer: Color,
    val skippedText: Color,
    val skippedContainer: Color,
    val wrongText: Color,
    val wrongContainer: Color,
    val hiddenPillContainer: Color,
    val hiddenPillBorder: Color
)

/**
 * Calm, WCAG AA-safe Tajweed rule color tokens for Reader mode.
 */
@Immutable
data class TajweedColors(
    val ghunnah: Color,   // Shaddah on Noon/Meem (nasalization)
    val qalqalah: Color,  // Echoing letters (ق ط ب ج د with sukun)
    val madd: Color,      // Elongation (~ / dagger alef / maddah)
    val ikhfa: Color,     // Concealment (noon sakinah/tanween before ikhfa letters)
    val idgham: Color     // Merging (noon sakinah/tanween before ي ر م ل و ن)
)

val LightTajweedColors = TajweedColors(
    ghunnah = Color(0xFF8C4A08),
    qalqalah = Color(0xFF155E75),
    madd = Color(0xFF8F243C),
    ikhfa = Color(0xFF1F6346),
    idgham = Color(0xFF5B3B8C)
)

val DarkTajweedColors = TajweedColors(
    ghunnah = Color(0xFFF2B872),
    qalqalah = Color(0xFF7DD3E8),
    madd = Color(0xFFF59AB0),
    ikhfa = Color(0xFF84DFB7),
    idgham = Color(0xFFCBB2F5)
)

val LightRecitationStatusColors = RecitationStatusColors(
    correctText = Color(0xFF1B5E42),
    correctContainer = Color(0xFFE1F0E8),
    skippedText = Color(0xFF8A5000),
    skippedContainer = Color(0xFFFBECD5),
    wrongText = Color(0xFF9F1D18),
    wrongContainer = Color(0xFFFBE2E0),
    hiddenPillContainer = Color(0xFFEAE5DC),
    hiddenPillBorder = Color(0xFFC9C2B6)
)

val DarkRecitationStatusColors = RecitationStatusColors(
    correctText = Color(0xFF8ED6B3),
    correctContainer = Color(0xFF1A3327),
    skippedText = Color(0xFFF0C27B),
    skippedContainer = Color(0xFF3B2C16),
    wrongText = Color(0xFFF5A39E),
    wrongContainer = Color(0xFF3E1C1A),
    hiddenPillContainer = Color(0xFF2A2823),
    hiddenPillBorder = Color(0xFF47443C)
)

val LocalRecitationColors = staticCompositionLocalOf { LightRecitationStatusColors }
val LocalTajweedColors = staticCompositionLocalOf { LightTajweedColors }

val recitationStatusColors: RecitationStatusColors
    @Composable get() = LocalRecitationColors.current

val tajweedColors: TajweedColors
    @Composable get() = LocalTajweedColors.current
