package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The dot of the brand nun. Decorative only: 2.4:1 on a light background. */
val BrandGold = Color(0xFFC9A227)

// Light editorial mushaf palette — warm paper, deep ink, calm slate-teal, muted terracotta
val LightBackground = Color(0xFFFAF8F4)
val LightSurface = Color(0xFFFAF8F4)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF5F2EC)
val LightSurfaceContainer = Color(0xFFEEEAE2)
val LightSurfaceContainerHigh = Color(0xFFE7E2D8)
val LightSurfaceVariant = Color(0xFFF0ECE4)

val LightOnBackground = Color(0xFF1C1B18)
val LightOnSurface = Color(0xFF1C1B18)
val LightOnSurfaceVariant = Color(0xFF55514B) // 7.5:1 contrast on LightBackground (WCAG AAA)

val LightPrimary = Color(0xFF2C4A52)          // 9.4:1 with white (WCAG AAA)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDCE7EA)
val LightOnPrimaryContainer = Color(0xFF132A30)

val LightSecondary = Color(0xFF466068)        // Harmonious slate-teal companion for chips/nav chrome
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE2ECEE)
val LightOnSecondaryContainer = Color(0xFF182E34)

val LightTertiary = Color(0xFF8C5A3C)         // 10% warm terracotta accent (5.6:1 on LightBackground)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFF5E5D9)
val LightOnTertiaryContainer = Color(0xFF3E2212)

val LightOutline = Color(0xFF857F76)
val LightOutlineVariant = Color(0xFFE0DBD1)
val LightError = Color(0xFFB3261E)
val LightOnError = Color(0xFFFFFFFF)

// Dark reading palette — low-glare warm obsidian, warm bone ink, soft mist slate, warm sand
val DarkBackground = Color(0xFF121210)
val DarkSurface = Color(0xFF121210)
val DarkSurfaceContainerLowest = Color(0xFF0E0E0C)
val DarkSurfaceContainerLow = Color(0xFF1A1916)
val DarkSurfaceContainer = Color(0xFF22211D)
val DarkSurfaceContainerHigh = Color(0xFF2C2A25)
val DarkSurfaceVariant = Color(0xFF262520)

val DarkOnBackground = Color(0xFFF2EFE9)      // 16.3:1 on DarkBackground (WCAG AAA)
val DarkOnSurface = Color(0xFFF2EFE9)
val DarkOnSurfaceVariant = Color(0xFFB6B0A6)  // 8.9:1 on DarkBackground (WCAG AAA)

val DarkPrimary = Color(0xFF9CC3CE)           // 10.1:1 with DarkOnPrimary (WCAG AAA)
val DarkOnPrimary = Color(0xFF0F2429)
val DarkPrimaryContainer = Color(0xFF223C43)
val DarkOnPrimaryContainer = Color(0xFFDCECF0)

val DarkSecondary = Color(0xFFB0C9D1)         // Harmonious cool slate companion for dark nav/chips
val DarkOnSecondary = Color(0xFF192E34)
val DarkSecondaryContainer = Color(0xFF283D43)
val DarkOnSecondaryContainer = Color(0xFFDCEBEE)

val DarkTertiary = Color(0xFFE0B088)          // 10% warm sand accent (9.5:1 on DarkBackground)
val DarkOnTertiary = Color(0xFF3B210E)
val DarkTertiaryContainer = Color(0xFF4B301E)
val DarkOnTertiaryContainer = Color(0xFFFCE2CD)

val DarkOutline = Color(0xFF7B766E)
val DarkOutlineVariant = Color(0xFF33312C)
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
