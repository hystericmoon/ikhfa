package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.example.data.AppColorPalette
import com.example.data.AppThemeMode

val IkhfaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

internal fun resolveColorScheme(palette: AppColorPalette, dark: Boolean): ColorScheme = when (palette) {
    // Deep 60:30:10 (6)
    AppColorPalette.IKHFA_INDIGO -> if (dark) IkhfaIndigoDarkScheme else IkhfaIndigoLightScheme
    AppColorPalette.OBSIDIAN_GOLD -> if (dark) ObsidianGoldDarkScheme else ObsidianGoldLightScheme
    AppColorPalette.CEDAR_FOREST -> if (dark) CedarForestDarkScheme else CedarForestLightScheme
    AppColorPalette.ATLAS_NAVY -> if (dark) AtlasNavyDarkScheme else AtlasNavyLightScheme
    AppColorPalette.DESERT_SLATE -> if (dark) DesertSlateDarkScheme else DesertSlateLightScheme
    AppColorPalette.ROYAL_TEAL -> if (dark) RoyalTealDarkScheme else RoyalTealLightScheme

    // Soft 60:30:10 (5)
    AppColorPalette.ROSE_QUARTZ -> if (dark) RoseQuartzDarkScheme else RoseQuartzLightScheme
    AppColorPalette.LAVENDER_MIST -> if (dark) LavenderMistDarkScheme else LavenderMistLightScheme
    AppColorPalette.PEACH_BLOSSOM -> if (dark) PeachBlossomDarkScheme else PeachBlossomLightScheme
    AppColorPalette.JADE_PEARL -> if (dark) JadePearlDarkScheme else JadePearlLightScheme
    AppColorPalette.SAKURA_CREAM -> if (dark) SakuraCreamDarkScheme else SakuraCreamLightScheme
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IkhfaTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    colorPalette: AppColorPalette = AppColorPalette.IKHFA_INDIGO,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = resolveColorScheme(colorPalette, useDarkTheme)
    val statusColors = if (useDarkTheme) DarkRecitationStatusColors else LightRecitationStatusColors
    val tColors = if (useDarkTheme) DarkTajweedColors else LightTajweedColors

    CompositionLocalProvider(
        LocalRecitationColors provides statusColors,
        LocalTajweedColors provides tColors
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = IkhfaTypography,
            shapes = IkhfaShapes,
            content = content
        )
    }
}
