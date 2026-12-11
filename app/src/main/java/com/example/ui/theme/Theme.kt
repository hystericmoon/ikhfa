package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppColorPalette
import com.example.data.AppThemeMode

private val PaperLightScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError
)

private val PaperDarkScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError
)

private val SepiaLightScheme = PaperLightScheme.copy(
    primary = Color(0xFF6D4C2D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFECDAC5),
    onPrimaryContainer = Color(0xFF2D1B0B),
    secondary = Color(0xFF7B5D42),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE0D0),
    onSecondaryContainer = Color(0xFF2E1E0F),
    tertiary = Color(0xFF3E5E58),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9EAE6),
    onTertiaryContainer = Color(0xFF122C28),
    background = Color(0xFFF6EFE2),
    surface = Color(0xFFF6EFE2),
    surfaceContainerLowest = Color(0xFFFCF8F0),
    surfaceContainerLow = Color(0xFFEFE6D5),
    surfaceContainer = Color(0xFFE7DCC7),
    surfaceContainerHigh = Color(0xFFDFD2BA),
    onBackground = Color(0xFF241B12),
    onSurface = Color(0xFF241B12),
    onSurfaceVariant = Color(0xFF5C4E3E),
    outlineVariant = Color(0xFFD8CBB6)
)

private val SepiaDarkScheme = PaperDarkScheme.copy(
    primary = Color(0xFFDAB68C),
    onPrimary = Color(0xFF2E1B0A),
    primaryContainer = Color(0xFF47311B),
    onPrimaryContainer = Color(0xFFF6E3CA),
    secondary = Color(0xFFCBB194),
    onSecondary = Color(0xFF2D2011),
    secondaryContainer = Color(0xFF3E3021),
    onSecondaryContainer = Color(0xFFF2E3D0),
    tertiary = Color(0xFF8FC4BA),
    onTertiary = Color(0xFF0E2B26),
    tertiaryContainer = Color(0xFF1F423C),
    onTertiaryContainer = Color(0xFFD5F0EA),
    background = Color(0xFF17130E),
    surface = Color(0xFF17130E),
    surfaceContainerLowest = Color(0xFF120F0B),
    surfaceContainerLow = Color(0xFF201B14),
    surfaceContainer = Color(0xFF29231B),
    surfaceContainerHigh = Color(0xFF342C22),
    onBackground = Color(0xFFF3E9DA),
    onSurface = Color(0xFFF3E9DA),
    onSurfaceVariant = Color(0xFFBBA992),
    outlineVariant = Color(0xFF3D3327)
)

private val SageLightScheme = PaperLightScheme.copy(
    primary = Color(0xFF2A594B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4EAE2),
    onPrimaryContainer = Color(0xFF0E2B22),
    secondary = Color(0xFF44695D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCEBE5),
    onSecondaryContainer = Color(0xFF122C24),
    tertiary = Color(0xFF8C5A3C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5E5D9),
    onTertiaryContainer = Color(0xFF3E2212),
    background = Color(0xFFF4F7F4),
    surface = Color(0xFFF4F7F4),
    surfaceContainerLowest = Color(0xFFFBFCFB),
    surfaceContainerLow = Color(0xFFEBF1EC),
    surfaceContainer = Color(0xFFE1EAE3),
    surfaceContainerHigh = Color(0xFFD7E2D9),
    onBackground = Color(0xFF17201C),
    onSurface = Color(0xFF17201C),
    onSurfaceVariant = Color(0xFF4B5952),
    outlineVariant = Color(0xFFCFDBD3)
)

private val SageDarkScheme = PaperDarkScheme.copy(
    primary = Color(0xFF94D1BC),
    onPrimary = Color(0xFF0A2A20),
    primaryContainer = Color(0xFF1C3F34),
    onPrimaryContainer = Color(0xFFD6F2E8),
    secondary = Color(0xFFA6C8BC),
    onSecondary = Color(0xFF112C23),
    secondaryContainer = Color(0xFF223C33),
    onSecondaryContainer = Color(0xFFD8EEE6),
    tertiary = Color(0xFFE0B088),
    onTertiary = Color(0xFF3B210E),
    tertiaryContainer = Color(0xFF4B301E),
    onTertiaryContainer = Color(0xFFFCE2CD),
    background = Color(0xFF0F1412),
    surface = Color(0xFF0F1412),
    surfaceContainerLowest = Color(0xFF0B0F0D),
    surfaceContainerLow = Color(0xFF161E1B),
    surfaceContainer = Color(0xFF1E2824),
    surfaceContainerHigh = Color(0xFF26332E),
    onBackground = Color(0xFFECF3EF),
    onSurface = Color(0xFFECF3EF),
    onSurfaceVariant = Color(0xFFA7B8B0),
    outlineVariant = Color(0xFF2D3C36)
)

private val PureLightScheme = PaperLightScheme.copy(
    primary = Color(0xFF1E3A4C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E6F0),
    onPrimaryContainer = Color(0xFF0C1E2A),
    secondary = Color(0xFF3E5566),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1EAF0),
    onSecondaryContainer = Color(0xFF12232F),
    tertiary = Color(0xFF8A5D3B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5E6D9),
    onTertiaryContainer = Color(0xFF38200D),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F6F7),
    surfaceContainer = Color(0xFFECEEEF),
    surfaceContainerHigh = Color(0xFFE2E5E7),
    onBackground = Color(0xFF101214),
    onSurface = Color(0xFF101214),
    onSurfaceVariant = Color(0xFF4C5258),
    outlineVariant = Color(0xFFDADEE2)
)

// True AMOLED pitch-black dark theme for minimal glare & OLED power savings
private val PureDarkScheme = PaperDarkScheme.copy(
    primary = Color(0xFFA3D2E5),
    onPrimary = Color(0xFF08202B),
    primaryContainer = Color(0xFF17313D),
    onPrimaryContainer = Color(0xFFDCEFF7),
    secondary = Color(0xFFB3C7D1),
    onSecondary = Color(0xFF14252E),
    secondaryContainer = Color(0xFF1F3038),
    onSecondaryContainer = Color(0xFFDCE8EE),
    tertiary = Color(0xFFE0B48F),
    onTertiary = Color(0xFF361F0C),
    tertiaryContainer = Color(0xFF472F1C),
    onTertiaryContainer = Color(0xFFFBE4D0),
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF101214),
    surfaceContainer = Color(0xFF181B1E),
    surfaceContainerHigh = Color(0xFF22262A),
    onBackground = Color(0xFFF6F7F8),
    onSurface = Color(0xFFF6F7F8),
    onSurfaceVariant = Color(0xFFAFB6BC),
    outlineVariant = Color(0xFF272C30)
)

private val MidnightLightScheme = PaperLightScheme.copy(
    primary = Color(0xFF334766),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBE4F2),
    onPrimaryContainer = Color(0xFF142136),
    secondary = Color(0xFF4D5F7D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E8F3),
    onSecondaryContainer = Color(0xFF172338),
    tertiary = Color(0xFF94652A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF7E6CF),
    onTertiaryContainer = Color(0xFF341F06),
    background = Color(0xFFF5F7FA),
    surface = Color(0xFFF5F7FA),
    surfaceContainerLowest = Color(0xFFFCFDFF),
    surfaceContainerLow = Color(0xFFECF0F6),
    surfaceContainer = Color(0xFFE2E8F0),
    surfaceContainerHigh = Color(0xFFD8E0EC),
    onBackground = Color(0xFF171C26),
    onSurface = Color(0xFF171C26),
    onSurfaceVariant = Color(0xFF4E5768),
    outlineVariant = Color(0xFFD1D9E6)
)

private val MidnightDarkScheme = PaperDarkScheme.copy(
    primary = Color(0xFFA4BFE6),
    onPrimary = Color(0xFF10223A),
    primaryContainer = Color(0xFF213452),
    onPrimaryContainer = Color(0xFFDFEAF8),
    secondary = Color(0xFFB3C3DC),
    onSecondary = Color(0xFF19263B),
    secondaryContainer = Color(0xFF26344B),
    onSecondaryContainer = Color(0xFFE0E8F5),
    tertiary = Color(0xFFE6BE86),
    onTertiary = Color(0xFF321E05),
    tertiaryContainer = Color(0xFF473114),
    onTertiaryContainer = Color(0xFFFAE8CC),
    background = Color(0xFF0E131D),
    surface = Color(0xFF0E131D),
    surfaceContainerLowest = Color(0xFF0A0E16),
    surfaceContainerLow = Color(0xFF151C2B),
    surfaceContainer = Color(0xFF1C2538),
    surfaceContainerHigh = Color(0xFF253047),
    onBackground = Color(0xFFEDF1F7),
    onSurface = Color(0xFFEDF1F7),
    onSurfaceVariant = Color(0xFFA9B3C4),
    outlineVariant = Color(0xFF2B364C)
)

val IkhfaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

internal fun resolveColorScheme(palette: AppColorPalette, dark: Boolean): ColorScheme = when (palette) {
    // Classic Editorial (5)
    AppColorPalette.PAPER -> if (dark) PaperDarkScheme else PaperLightScheme
    AppColorPalette.SEPIA -> if (dark) SepiaDarkScheme else SepiaLightScheme
    AppColorPalette.SAGE -> if (dark) SageDarkScheme else SageLightScheme
    AppColorPalette.PURE -> if (dark) PureDarkScheme else PureLightScheme
    AppColorPalette.MIDNIGHT -> if (dark) MidnightDarkScheme else MidnightLightScheme

    // Masculine 60:30:10 (5)
    AppColorPalette.OBSIDIAN_GOLD -> if (dark) ObsidianGoldDarkScheme else ObsidianGoldLightScheme
    AppColorPalette.CEDAR_FOREST -> if (dark) CedarForestDarkScheme else CedarForestLightScheme
    AppColorPalette.ATLAS_NAVY -> if (dark) AtlasNavyDarkScheme else AtlasNavyLightScheme
    AppColorPalette.DESERT_SLATE -> if (dark) DesertSlateDarkScheme else DesertSlateLightScheme
    AppColorPalette.ROYAL_TEAL -> if (dark) RoyalTealDarkScheme else RoyalTealLightScheme

    // Feminine 60:30:10 (5)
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
    colorPalette: AppColorPalette = AppColorPalette.PAPER,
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
