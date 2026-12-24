package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.ReadingSurfacePreset

data class ReadingSurfaceColors(
    val canvasBackground: Color,
    val pageBackground: Color,
    val chromeBackground: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val hairlineBorder: Color,
    val ornamentAccent: Color,
    val bannerBackground: Color,
    val isDark: Boolean
)

@Composable
fun resolveReadingSurfaceColors(preset: ReadingSurfacePreset): ReadingSurfaceColors =
    readingSurfaceColors(preset, MaterialTheme.colorScheme)

/** [resolveReadingSurfaceColors] without a composition, so contrast can be tested for every palette. */
internal fun readingSurfaceColors(preset: ReadingSurfacePreset, cs: ColorScheme): ReadingSurfaceColors {
    return when (preset) {
        ReadingSurfacePreset.APP_THEME -> ReadingSurfaceColors(
            canvasBackground = cs.background,
            pageBackground = cs.surfaceContainerLowest,
            chromeBackground = cs.surfaceContainerLow,
            primaryInk = cs.onSurface,
            secondaryInk = cs.onSurfaceVariant,
            hairlineBorder = cs.outlineVariant,
            ornamentAccent = cs.primary,
            bannerBackground = cs.surfaceContainerLow,
            isDark = cs.background.red < 0.25f && cs.background.green < 0.25f && cs.background.blue < 0.25f
        )

        ReadingSurfacePreset.WARM_MUSHAF_IVORY -> ReadingSurfaceColors(
            canvasBackground = Color(0xFFF3ECD8),
            pageBackground = Color(0xFFFAF5E8),
            chromeBackground = Color(0xFFF0E7D0),
            primaryInk = Color(0xFF1E1A13),
            secondaryInk = Color(0xFF5D5343),
            hairlineBorder = Color(0xFFD8CCB0),
            ornamentAccent = Color(0xFF285C3B),
            bannerBackground = Color(0xFFEFE5CA),
            isDark = false
        )

        ReadingSurfacePreset.AGED_PARCHMENT -> ReadingSurfaceColors(
            canvasBackground = Color(0xFFE6D7B6),
            pageBackground = Color(0xFFF0E3C6),
            chromeBackground = Color(0xFFE2CFA8),
            primaryInk = Color(0xFF2B1F12),
            secondaryInk = Color(0xFF66533C),
            hairlineBorder = Color(0xFFC5AF84),
            ornamentAccent = Color(0xFF7D4E21),
            bannerBackground = Color(0xFFE4D1AA),
            isDark = false
        )

        ReadingSurfacePreset.TRUE_BLACK_OLED -> ReadingSurfaceColors(
            canvasBackground = Color(0xFF000000),
            pageBackground = Color(0xFF000000),
            chromeBackground = Color(0xFF0C0C0C),
            primaryInk = Color(0xFFF3EFE8),
            secondaryInk = Color(0xFFA6A198),
            hairlineBorder = Color(0xFF232323),
            ornamentAccent = Color(0xFF6AD4A5),
            bannerBackground = Color(0xFF101010),
            isDark = true
        )
    }
}
