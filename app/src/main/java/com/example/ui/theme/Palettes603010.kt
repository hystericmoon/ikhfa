package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.AppColorPalette

/**
 * Tri-color visual summary representing the 60:30:10 color rule for any palette:
 * - [dominant60]: 60% calm background / surface canvas
 * - [secondary30]: 30% structural primary hue (headers, active nav, buttons, frames)
 * - [accent10]: 10% crisp accent highlight (badges, streaks, focus cues, progress)
 */
data class PaletteSwatch603010(
    val dominant60: Color,
    val secondary30: Color,
    val accent10: Color
)

/**
 * Helper to construct a balanced 60:30:10 Material 3 Light [ColorScheme] with
 * guaranteed readable surface ladder, harmonious 30% primary/secondary structural chrome,
 * and distinct 10% accent tokens on tertiary.
 */
private fun buildLight603010(
    // 60% Dominant neutral surface canvas
    bg60: Color,
    surfaceLowest60: Color,
    surfaceLow60: Color,
    surfaceMid60: Color,
    surfaceHigh60: Color,
    surfaceVariant60: Color,
    onBg: Color,
    onSurfaceVariant: Color,
    outline: Color,
    outlineVariant: Color,
    // 30% Structural primary hue + harmonious secondary chrome (nav indicators, chips, tonal buttons)
    primary30: Color,
    onPrimary30: Color,
    primaryContainer30: Color,
    onPrimaryContainer30: Color,
    secondary30: Color,
    onSecondary30: Color,
    secondaryContainer30: Color,
    onSecondaryContainer30: Color,
    // 10% Crisp accent color (mapped to tertiary so it never overwhelms menus or navigation)
    accent10: Color,
    onAccent10: Color,
    accentContainer10: Color,
    onAccentContainer10: Color
): ColorScheme = lightColorScheme(
    primary = primary30,
    onPrimary = onPrimary30,
    primaryContainer = primaryContainer30,
    onPrimaryContainer = onPrimaryContainer30,
    secondary = secondary30,
    onSecondary = onSecondary30,
    secondaryContainer = secondaryContainer30,
    onSecondaryContainer = onSecondaryContainer30,
    tertiary = accent10,
    onTertiary = onAccent10,
    tertiaryContainer = accentContainer10,
    onTertiaryContainer = onAccentContainer10,
    background = bg60,
    onBackground = onBg,
    surface = bg60,
    onSurface = onBg,
    surfaceVariant = surfaceVariant60,
    onSurfaceVariant = onSurfaceVariant,
    surfaceContainerLowest = surfaceLowest60,
    surfaceContainerLow = surfaceLow60,
    surfaceContainer = surfaceMid60,
    surfaceContainerHigh = surfaceHigh60,
    surfaceContainerHighest = surfaceVariant60,
    outline = outline,
    outlineVariant = outlineVariant,
    error = LightError,
    onError = LightOnError
)

/**
 * Helper to construct a balanced 60:30:10 Material 3 Dark [ColorScheme] with
 * deep glare-free 60% surfaces, structured 30% primary/secondary chrome, and luminous 10% accent on tertiary.
 */
private fun buildDark603010(
    // 60% Dominant dark neutral surface canvas
    bg60: Color,
    surfaceLowest60: Color,
    surfaceLow60: Color,
    surfaceMid60: Color,
    surfaceHigh60: Color,
    surfaceVariant60: Color,
    onBg: Color,
    onSurfaceVariant: Color,
    outline: Color,
    outlineVariant: Color,
    // 30% Structural primary hue + harmonious secondary chrome (nav indicators, chips, tonal buttons)
    primary30: Color,
    onPrimary30: Color,
    primaryContainer30: Color,
    onPrimaryContainer30: Color,
    secondary30: Color,
    onSecondary30: Color,
    secondaryContainer30: Color,
    onSecondaryContainer30: Color,
    // 10% Crisp accent color (mapped to tertiary)
    accent10: Color,
    onAccent10: Color,
    accentContainer10: Color,
    onAccentContainer10: Color
): ColorScheme = darkColorScheme(
    primary = primary30,
    onPrimary = onPrimary30,
    primaryContainer = primaryContainer30,
    onPrimaryContainer = onPrimaryContainer30,
    secondary = secondary30,
    onSecondary = onSecondary30,
    secondaryContainer = secondaryContainer30,
    onSecondaryContainer = onSecondaryContainer30,
    tertiary = accent10,
    onTertiary = onAccent10,
    tertiaryContainer = accentContainer10,
    onTertiaryContainer = onAccentContainer10,
    background = bg60,
    onBackground = onBg,
    surface = bg60,
    onSurface = onBg,
    surfaceVariant = surfaceVariant60,
    onSurfaceVariant = onSurfaceVariant,
    surfaceContainerLowest = surfaceLowest60,
    surfaceContainerLow = surfaceLow60,
    surfaceContainer = surfaceMid60,
    surfaceContainerHigh = surfaceHigh60,
    surfaceContainerHighest = surfaceVariant60,
    outline = outline,
    outlineVariant = outlineVariant,
    error = DarkError,
    onError = DarkOnError
)

// ============================================================================
// 6 DEEP 60:30:10 PALETTES (LIGHT & DARK)
// ============================================================================

// 0. Ikhfa Indigo, the brand palette and the default
// Light: 60% cool paper | 30% nun indigo | 10% dot gold (deepened so it holds as text)
internal val IkhfaIndigoLightScheme = buildLight603010(
    bg60 = Color(0xFFF6F7FC),
    surfaceLowest60 = Color(0xFFFFFFFF),
    surfaceLow60 = Color(0xFFECEEF8),
    surfaceMid60 = Color(0xFFE4E7F4),
    surfaceHigh60 = Color(0xFFDCDFF0),
    surfaceVariant60 = Color(0xFFD3D7EB),
    onBg = Color(0xFF16182A),
    onSurfaceVariant = Color(0xFF4A4E68),
    outline = Color(0xFF777B96),
    outlineVariant = Color(0xFFD0D4E8),
    primary30 = Color(0xFF39459A),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFDEE2FF),
    onPrimaryContainer30 = Color(0xFF1B2566),
    secondary30 = Color(0xFF545A7E),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFE2E4F5),
    onSecondaryContainer30 = Color(0xFF1A1E3C),
    accent10 = Color(0xFF7A5C00),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF8E7AE),
    onAccentContainer10 = Color(0xFF2A1F00)
)

// Dark: 60% night indigo | 30% pale periwinkle | 10% dot gold
internal val IkhfaIndigoDarkScheme = buildDark603010(
    bg60 = Color(0xFF101222),
    surfaceLowest60 = Color(0xFF0A0C19),
    surfaceLow60 = Color(0xFF191C30),
    surfaceMid60 = Color(0xFF20243C),
    surfaceHigh60 = Color(0xFF292D49),
    surfaceVariant60 = Color(0xFF333858),
    onBg = Color(0xFFE7E8F6),
    onSurfaceVariant = Color(0xFFB9BDD4),
    outline = Color(0xFF8B8FAA),
    outlineVariant = Color(0xFF30354F),
    primary30 = Color(0xFFB9C3FF),
    onPrimary30 = Color(0xFF1B2566),
    primaryContainer30 = Color(0xFF323D80),
    onPrimaryContainer30 = Color(0xFFDEE2FF),
    secondary30 = Color(0xFFC3C6E0),
    onSecondary30 = Color(0xFF2B2F48),
    secondaryContainer30 = Color(0xFF393E5E),
    onSecondaryContainer30 = Color(0xFFE0E2F9),
    accent10 = Color(0xFFDDBA4E),
    onAccent10 = Color(0xFF2C2200),
    accentContainer10 = Color(0xFF46380A),
    onAccentContainer10 = Color(0xFFF9E5A6)
)

// 1. Obsidian & Gold
// Light: 60% warm alabaster stone | 30% deep obsidian charcoal-slate | 10% burnished amber-gold
internal val ObsidianGoldLightScheme = buildLight603010(
    bg60 = Color(0xFFF6F5F2),
    surfaceLowest60 = Color(0xFFFFFFFF),
    surfaceLow60 = Color(0xFFEFEDE8),
    surfaceMid60 = Color(0xFFE7E4DD),
    surfaceHigh60 = Color(0xFFDFDBD2),
    surfaceVariant60 = Color(0xFFD6D1C7),
    onBg = Color(0xFF17181A),
    onSurfaceVariant = Color(0xFF4A4D52),
    outline = Color(0xFF72767C),
    outlineVariant = Color(0xFFD1CCC2),
    primary30 = Color(0xFF232931),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFDCE1E8),
    onPrimaryContainer30 = Color(0xFF12161B),
    secondary30 = Color(0xFF464E59),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFE3E7ED),
    onSecondaryContainer30 = Color(0xFF1A2028),
    accent10 = Color(0xFF8C6214),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF7E5BE),
    onAccentContainer10 = Color(0xFF2D1E02)
)

// Dark: 60% deep obsidian charcoal | 30% warm sovereign gold | 10% brushed steel-platinum
internal val ObsidianGoldDarkScheme = buildDark603010(
    bg60 = Color(0xFF101214),
    surfaceLowest60 = Color(0xFF0A0C0E),
    surfaceLow60 = Color(0xFF171A1E),
    surfaceMid60 = Color(0xFF1E2228),
    surfaceHigh60 = Color(0xFF272C33),
    surfaceVariant60 = Color(0xFF30363F),
    onBg = Color(0xFFF1F2F4),
    onSurfaceVariant = Color(0xFFB3B8C0),
    outline = Color(0xFF6B727D),
    outlineVariant = Color(0xFF2E343D),
    primary30 = Color(0xFFD6B25E),
    onPrimary30 = Color(0xFF241A02),
    primaryContainer30 = Color(0xFF3E3114),
    onPrimaryContainer30 = Color(0xFFF7E3AE),
    secondary30 = Color(0xFFB8C4D0),
    onSecondary30 = Color(0xFF1B242D),
    secondaryContainer30 = Color(0xFF2B333D),
    onSecondaryContainer30 = Color(0xFFDFE6EE),
    accent10 = Color(0xFF9EB5CC),
    onAccent10 = Color(0xFF0E1D2B),
    accentContainer10 = Color(0xFF233242),
    onAccentContainer10 = Color(0xFFDCE9F5)
)

// 2. Cedar Forest
// Light: 60% warm birch-stone | 30% deep cedar-pine green | 10% saddle bronze-amber
internal val CedarForestLightScheme = buildLight603010(
    bg60 = Color(0xFFF4F6F3),
    surfaceLowest60 = Color(0xFFFCFDFA),
    surfaceLow60 = Color(0xFFEBEFE9),
    surfaceMid60 = Color(0xFFE1E8DF),
    surfaceHigh60 = Color(0xFFD7E0D5),
    surfaceVariant60 = Color(0xFFCDD8CA),
    onBg = Color(0xFF151E18),
    onSurfaceVariant = Color(0xFF45544A),
    outline = Color(0xFF6C7D72),
    outlineVariant = Color(0xFFCAD5C8),
    primary30 = Color(0xFF1E4D38),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFCDE5D8),
    onPrimaryContainer30 = Color(0xFF0A2418),
    secondary30 = Color(0xFF3D6250),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFD8E8DF),
    onSecondaryContainer30 = Color(0xFF122B1E),
    accent10 = Color(0xFF8A5220),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF5DFC6),
    onAccentContainer10 = Color(0xFF2F1804)
)

// Dark: 60% deep pine-slate | 30% crisp cedar-emerald | 10% warm copper-amber
internal val CedarForestDarkScheme = buildDark603010(
    bg60 = Color(0xFF0D1410),
    surfaceLowest60 = Color(0xFF080D0A),
    surfaceLow60 = Color(0xFF141E18),
    surfaceMid60 = Color(0xFF1B2820),
    surfaceHigh60 = Color(0xFF233329),
    surfaceVariant60 = Color(0xFF2C3E33),
    onBg = Color(0xFFEBF3ED),
    onSurfaceVariant = Color(0xFFA7B8AD),
    outline = Color(0xFF5D7064),
    outlineVariant = Color(0xFF293A30),
    primary30 = Color(0xFF86CEA9),
    onPrimary30 = Color(0xFF08291A),
    primaryContainer30 = Color(0xFF19422F),
    onPrimaryContainer30 = Color(0xFFD0F2DF),
    secondary30 = Color(0xFF9DC4B0),
    onSecondary30 = Color(0xFF0F2B1E),
    secondaryContainer30 = Color(0xFF233B2F),
    onSecondaryContainer30 = Color(0xFFD5EDE0),
    accent10 = Color(0xFFE0A972),
    onAccent10 = Color(0xFF2E1804),
    accentContainer10 = Color(0xFF472C12),
    onAccentContainer10 = Color(0xFFFCE3C8)
)

// 3. Atlas Navy
// Light: 60% cool mist-ivory | 30% maritime atlas navy | 10% burnt rust-ochre
internal val AtlasNavyLightScheme = buildLight603010(
    bg60 = Color(0xFFF4F6FA),
    surfaceLowest60 = Color(0xFFFCFDFE),
    surfaceLow60 = Color(0xFFEAEEF5),
    surfaceMid60 = Color(0xFFE0E6F0),
    surfaceHigh60 = Color(0xFFD6DFEB),
    surfaceVariant60 = Color(0xFFCCD6E5),
    onBg = Color(0xFF141B26),
    onSurfaceVariant = Color(0xFF465164),
    outline = Color(0xFF6B778C),
    outlineVariant = Color(0xFFC9D3E3),
    primary30 = Color(0xFF1B3B6F),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFD5E2F7),
    onPrimaryContainer30 = Color(0xFF0A1D3D),
    secondary30 = Color(0xFF3F577C),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFDDE6F5),
    onSecondaryContainer30 = Color(0xFF11223D),
    accent10 = Color(0xFF9A4E1F),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF7DFCF),
    onAccentContainer10 = Color(0xFF361604)
)

// Dark: 60% abyssal maritime navy | 30% crisp steel sapphire | 10% warm ochre-gold
internal val AtlasNavyDarkScheme = buildDark603010(
    bg60 = Color(0xFF0C121D),
    surfaceLowest60 = Color(0xFF080C14),
    surfaceLow60 = Color(0xFF131B2B),
    surfaceMid60 = Color(0xFF1A253A),
    surfaceHigh60 = Color(0xFF23304A),
    surfaceVariant60 = Color(0xFF2C3B59),
    onBg = Color(0xFFECF1F9),
    onSurfaceVariant = Color(0xFFA7B3C9),
    outline = Color(0xFF5D6B85),
    outlineVariant = Color(0xFF27344E),
    primary30 = Color(0xFF96BCFA),
    onPrimary30 = Color(0xFF0B1F3F),
    primaryContainer30 = Color(0xFF1A3561),
    onPrimaryContainer30 = Color(0xFFDCE8FC),
    secondary30 = Color(0xFFA9BDE0),
    onSecondary30 = Color(0xFF142542),
    secondaryContainer30 = Color(0xFF253654),
    onSecondaryContainer30 = Color(0xFFDCE6FA),
    accent10 = Color(0xFFE8A979),
    onAccent10 = Color(0xFF331603),
    accentContainer10 = Color(0xFF4B2912),
    onAccentContainer10 = Color(0xFFFCE2CE)
)

// 4. Desert Slate
// Light: 60% warm sandstone parchment | 30% espresso-umber slate | 10% terracotta copper
internal val DesertSlateLightScheme = buildLight603010(
    bg60 = Color(0xFFF7F4EF),
    surfaceLowest60 = Color(0xFFFFFDF9),
    surfaceLow60 = Color(0xFFEFEAE2),
    surfaceMid60 = Color(0xFFE6E0D5),
    surfaceHigh60 = Color(0xFFDDD5C8),
    surfaceVariant60 = Color(0xFFD4CBB9),
    onBg = Color(0xFF211B16),
    onSurfaceVariant = Color(0xFF574C42),
    outline = Color(0xFF7D7065),
    outlineVariant = Color(0xFFD6CCBE),
    primary30 = Color(0xFF4F3B2F),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFE8DBD2),
    onPrimaryContainer30 = Color(0xFF24170F),
    secondary30 = Color(0xFF6B5648),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFECE2DA),
    onSecondaryContainer30 = Color(0xFF291D16),
    accent10 = Color(0xFF9E4427),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF9DDD2),
    onAccentContainer10 = Color(0xFF3A1205)
)

// Dark: 60% volcanic basalt charcoal | 30% warm walnut-sand | 10% burnt copper
internal val DesertSlateDarkScheme = buildDark603010(
    bg60 = Color(0xFF151210),
    surfaceLowest60 = Color(0xFF0E0C0A),
    surfaceLow60 = Color(0xFF1E1A17),
    surfaceMid60 = Color(0xFF27221E),
    surfaceHigh60 = Color(0xFF322B26),
    surfaceVariant60 = Color(0xFF3C342E),
    onBg = Color(0xFFF3EDE7),
    onSurfaceVariant = Color(0xFFBEB2A6),
    outline = Color(0xFF776B60),
    outlineVariant = Color(0xFF3B332C),
    primary30 = Color(0xFFD8BA9F),
    onPrimary30 = Color(0xFF2B1C10),
    primaryContainer30 = Color(0xFF473527),
    onPrimaryContainer30 = Color(0xFFF5E5D6),
    secondary30 = Color(0xFFC9B5A3),
    onSecondary30 = Color(0xFF2D2016),
    secondaryContainer30 = Color(0xFF3D3127),
    onSecondaryContainer30 = Color(0xFFF0E4D8),
    accent10 = Color(0xFFEE9E80),
    onAccent10 = Color(0xFF381205),
    accentContainer10 = Color(0xFF542516),
    onAccentContainer10 = Color(0xFFFCE0D5)
)

// 5. Royal Teal
// Light: 60% crisp mineral-white | 30% deep petrol-teal | 10% antique brass-gold
internal val RoyalTealLightScheme = buildLight603010(
    bg60 = Color(0xFFF2F7F7),
    surfaceLowest60 = Color(0xFFFBFEFE),
    surfaceLow60 = Color(0xFFE7F0F0),
    surfaceMid60 = Color(0xFFDBE8E8),
    surfaceHigh60 = Color(0xFFCFE0E0),
    surfaceVariant60 = Color(0xFFC4D7D8),
    onBg = Color(0xFF101F21),
    onSurfaceVariant = Color(0xFF415659),
    outline = Color(0xFF667F82),
    outlineVariant = Color(0xFFC3D5D6),
    primary30 = Color(0xFF0E545B),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFC5E8EC),
    onPrimaryContainer30 = Color(0xFF042529),
    secondary30 = Color(0xFF2D656B),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFD4EAEC),
    onSecondaryContainer30 = Color(0xFF082B2F),
    accent10 = Color(0xFF8A6518),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF5E6BF),
    onAccentContainer10 = Color(0xFF2E2003)
)

// Dark: 60% deep ocean-slate | 30% luminous cyan-teal | 10% warm antique brass
internal val RoyalTealDarkScheme = buildDark603010(
    bg60 = Color(0xFF0B1416),
    surfaceLowest60 = Color(0xFF070E0F),
    surfaceLow60 = Color(0xFF121E21),
    surfaceMid60 = Color(0xFF19292D),
    surfaceHigh60 = Color(0xFF21353A),
    surfaceVariant60 = Color(0xFF2A4147),
    onBg = Color(0xFFEAF4F5),
    onSurfaceVariant = Color(0xFFA2BAC0),
    outline = Color(0xFF5A7378),
    outlineVariant = Color(0xFF253A3F),
    primary30 = Color(0xFF7CD4DC),
    onPrimary30 = Color(0xFF04272B),
    primaryContainer30 = Color(0xFF124248),
    onPrimaryContainer30 = Color(0xFFCCF2F5),
    secondary30 = Color(0xFF94C6CC),
    onSecondary30 = Color(0xFF0A2B30),
    secondaryContainer30 = Color(0xFF1C3C40),
    onSecondaryContainer30 = Color(0xFFD2EEF1),
    accent10 = Color(0xFFE4C06E),
    onAccent10 = Color(0xFF2B1F03),
    accentContainer10 = Color(0xFF433412),
    onAccentContainer10 = Color(0xFFFAECC6)
)

// ============================================================================
// 5 SOFT 60:30:10 PALETTES (LIGHT & DARK)
// ============================================================================

// 6. Rose Quartz
// Light: 60% blush-ivory silk | 30% dusty rose-mauve | 10% warm champagne-gold
internal val RoseQuartzLightScheme = buildLight603010(
    bg60 = Color(0xFFFCF6F7),
    surfaceLowest60 = Color(0xFFFFFCFD),
    surfaceLow60 = Color(0xFFF5EAEB),
    surfaceMid60 = Color(0xFFEDE0E2),
    surfaceHigh60 = Color(0xFFE5D5D8),
    surfaceVariant60 = Color(0xFFDECACE),
    onBg = Color(0xFF26181C),
    onSurfaceVariant = Color(0xFF5E474E),
    outline = Color(0xFF856B73),
    outlineVariant = Color(0xFFE0CDD1),
    primary30 = Color(0xFF943C5A),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFFAD9E4),
    onPrimaryContainer30 = Color(0xFF3C0E20),
    secondary30 = Color(0xFF7A4C5C),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFF3DFE6),
    onSecondaryContainer30 = Color(0xFF361522),
    accent10 = Color(0xFF8C6120),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF6E4C6),
    onAccentContainer10 = Color(0xFF2F1E04)
)

// Dark: 60% deep plum-velvet | 30% soft rose-blush | 10% rose-champagne gold
internal val RoseQuartzDarkScheme = buildDark603010(
    bg60 = Color(0xFF171013),
    surfaceLowest60 = Color(0xFF100B0D),
    surfaceLow60 = Color(0xFF21171B),
    surfaceMid60 = Color(0xFF2B1F24),
    surfaceHigh60 = Color(0xFF36272D),
    surfaceVariant60 = Color(0xFF413037),
    onBg = Color(0xFFF6ECF0),
    onSurfaceVariant = Color(0xFFC7B1B9),
    outline = Color(0xFF806A72),
    outlineVariant = Color(0xFF402F36),
    primary30 = Color(0xFFF2A7BF),
    onPrimary30 = Color(0xFF3D0E20),
    primaryContainer30 = Color(0xFF5C2237),
    onPrimaryContainer30 = Color(0xFFFDDCE6),
    secondary30 = Color(0xFFDAB4C1),
    onSecondary30 = Color(0xFF381824),
    secondaryContainer30 = Color(0xFF4A2B36),
    onSecondaryContainer30 = Color(0xFFF7E1E8),
    accent10 = Color(0xFFE5BF85),
    onAccent10 = Color(0xFF2E1D04),
    accentContainer10 = Color(0xFF473215),
    onAccentContainer10 = Color(0xFFFAE9CD)
)

// 7. Lavender Mist
// Light: 60% pearl-lilac white | 30% soft royal amethyst | 10% warm honey-amber
internal val LavenderMistLightScheme = buildLight603010(
    bg60 = Color(0xFFF8F6FC),
    surfaceLowest60 = Color(0xFFFEFDFF),
    surfaceLow60 = Color(0xFFF0EBF8),
    surfaceMid60 = Color(0xFFE7E0F3),
    surfaceHigh60 = Color(0xFFDDD4ED),
    surfaceVariant60 = Color(0xFFD4C9E7),
    onBg = Color(0xFF1C1726),
    onSurfaceVariant = Color(0xFF524A64),
    outline = Color(0xFF79708C),
    outlineVariant = Color(0xFFD6CEE6),
    primary30 = Color(0xFF614294),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFE6DCFA),
    onPrimaryContainer30 = Color(0xFF231144),
    secondary30 = Color(0xFF5E4E7B),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFEAE3F7),
    onSecondaryContainer30 = Color(0xFF24173B),
    accent10 = Color(0xFF8D5B1C),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF7E2C3),
    onAccentContainer10 = Color(0xFF301B03)
)

// Dark: 60% twilight indigo-plum | 30% soft wisteria-lavender | 10% warm peach-gold
internal val LavenderMistDarkScheme = buildDark603010(
    bg60 = Color(0xFF12101A),
    surfaceLowest60 = Color(0xFF0C0A12),
    surfaceLow60 = Color(0xFF1B1726),
    surfaceMid60 = Color(0xFF241F33),
    surfaceHigh60 = Color(0xFF2E2840),
    surfaceVariant60 = Color(0xFF39324E),
    onBg = Color(0xFFF1EEF8),
    onSurfaceVariant = Color(0xFFB9B1CC),
    outline = Color(0xFF726A85),
    outlineVariant = Color(0xFF362F4A),
    primary30 = Color(0xFFC9B3F7),
    onPrimary30 = Color(0xFF241046),
    primaryContainer30 = Color(0xFF3E2966),
    onPrimaryContainer30 = Color(0xFFEBE2FC),
    secondary30 = Color(0xFFBEB2D9),
    onSecondary30 = Color(0xFF24193B),
    secondaryContainer30 = Color(0xFF362B4D),
    onSecondaryContainer30 = Color(0xFFEAE3FA),
    accent10 = Color(0xFFE8BC82),
    onAccent10 = Color(0xFF2F1B03),
    accentContainer10 = Color(0xFF473014),
    onAccentContainer10 = Color(0xFFFBE6C8)
)

// 8. Peach Blossom
// Light: 60% warm cream-petal | 30% coral-terracotta rose | 10% serene eucalyptus-sage
internal val PeachBlossomLightScheme = buildLight603010(
    bg60 = Color(0xFFFDF7F4),
    surfaceLowest60 = Color(0xFFFFFDFA),
    surfaceLow60 = Color(0xFFF6ECE7),
    surfaceMid60 = Color(0xFFEEE1DA),
    surfaceHigh60 = Color(0xFFE6D6CD),
    surfaceVariant60 = Color(0xFFDECBC1),
    onBg = Color(0xFF271B17),
    onSurfaceVariant = Color(0xFF604C45),
    outline = Color(0xFF877068),
    outlineVariant = Color(0xFFE2D0C7),
    primary30 = Color(0xFFA84733),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFFCDCD3),
    onPrimaryContainer30 = Color(0xFF3F130A),
    secondary30 = Color(0xFF855246),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFF6E2DC),
    onSecondaryContainer30 = Color(0xFF3A1912),
    accent10 = Color(0xFF2F6653),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFD0ECE1),
    onAccentContainer10 = Color(0xFF0C2A20)
)

// Dark: 60% warm cocoa-mahogany | 30% soft apricot-coral | 10% luminous eucalyptus-mint
internal val PeachBlossomDarkScheme = buildDark603010(
    bg60 = Color(0xFF17110F),
    surfaceLowest60 = Color(0xFF100C0A),
    surfaceLow60 = Color(0xFF221916),
    surfaceMid60 = Color(0xFF2C211D),
    surfaceHigh60 = Color(0xFF372A25),
    surfaceVariant60 = Color(0xFF42332E),
    onBg = Color(0xFFF6EEEA),
    onSurfaceVariant = Color(0xFFC8B5AE),
    outline = Color(0xFF816E67),
    outlineVariant = Color(0xFF40322D),
    primary30 = Color(0xFFF5AB96),
    onPrimary30 = Color(0xFF401309),
    primaryContainer30 = Color(0xFF61281B),
    onPrimaryContainer30 = Color(0xFFFEE0D7),
    secondary30 = Color(0xFFDFB7AC),
    onSecondary30 = Color(0xFF3A1B13),
    secondaryContainer30 = Color(0xFF4D2D24),
    onSecondaryContainer30 = Color(0xFFFAE3DC),
    accent10 = Color(0xFF8FD4BC),
    onAccent10 = Color(0xFF0A2B20),
    accentContainer10 = Color(0xFF1C4537),
    onAccentContainer10 = Color(0xFFD3F3E7)
)

// 9. Jade Pearl
// Light: 60% porcelain-mint ivory | 30% serene celadon-jade | 10% warm coral-rose
internal val JadePearlLightScheme = buildLight603010(
    bg60 = Color(0xFFF4FAF8),
    surfaceLowest60 = Color(0xFFFCFFFE),
    surfaceLow60 = Color(0xFFE9F3F0),
    surfaceMid60 = Color(0xFFDFECE8),
    surfaceHigh60 = Color(0xFFD4E4DF),
    surfaceVariant60 = Color(0xFFC9DCD6),
    onBg = Color(0xFF13221E),
    onSurfaceVariant = Color(0xFF425953),
    outline = Color(0xFF688079),
    outlineVariant = Color(0xFFC7DBD4),
    primary30 = Color(0xFF1E6B5C),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFC9EDE4),
    onPrimaryContainer30 = Color(0xFF072B24),
    secondary30 = Color(0xFF3C6A60),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFD6ECE6),
    onSecondaryContainer30 = Color(0xFF0F2E27),
    accent10 = Color(0xFFA04457),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFFBDCE2),
    onAccentContainer10 = Color(0xFF3E0F1B)
)

// Dark: 60% deep sea-glass dark | 30% luminous seafoam-jade | 10% soft coral-rose
internal val JadePearlDarkScheme = buildDark603010(
    bg60 = Color(0xFF0D1614),
    surfaceLowest60 = Color(0xFF080F0E),
    surfaceLow60 = Color(0xFF14211E),
    surfaceMid60 = Color(0xFF1C2C28),
    surfaceHigh60 = Color(0xFF243833),
    surfaceVariant60 = Color(0xFF2D443F),
    onBg = Color(0xFFEBF5F2),
    onSurfaceVariant = Color(0xFFA5BCB6),
    outline = Color(0xFF5E756F),
    outlineVariant = Color(0xFF293E39),
    primary30 = Color(0xFF83D9C7),
    onPrimary30 = Color(0xFF062C25),
    primaryContainer30 = Color(0xFF15473D),
    onPrimaryContainer30 = Color(0xFFCEF5EC),
    secondary30 = Color(0xFF9BCBC0),
    onSecondary30 = Color(0xFF0D2E27),
    secondaryContainer30 = Color(0xFF1F4039),
    onSecondaryContainer30 = Color(0xFFD4F1EA),
    accent10 = Color(0xFFF2A7B5),
    onAccent10 = Color(0xFF3D0F1A),
    accentContainer10 = Color(0xFF5D2330),
    onAccentContainer10 = Color(0xFFFDDCE3)
)

// 10. Sakura Cream
// Light: 60% warm almond-cream | 30% berry-burgundy rose | 10% muted gold-ochre
internal val SakuraCreamLightScheme = buildLight603010(
    bg60 = Color(0xFFFAF5F2),
    surfaceLowest60 = Color(0xFFFFFCFA),
    surfaceLow60 = Color(0xFFF2E9E4),
    surfaceMid60 = Color(0xFFE9DDD7),
    surfaceHigh60 = Color(0xFFE0D1CA),
    surfaceVariant60 = Color(0xFFD7C6BE),
    onBg = Color(0xFF25191A),
    onSurfaceVariant = Color(0xFF5E4A4C),
    outline = Color(0xFF846E70),
    outlineVariant = Color(0xFFDECBC7),
    primary30 = Color(0xFF8A2E4B),
    onPrimary30 = Color(0xFFFFFFFF),
    primaryContainer30 = Color(0xFFF9D7E1),
    onPrimaryContainer30 = Color(0xFF38091A),
    secondary30 = Color(0xFF764A58),
    onSecondary30 = Color(0xFFFFFFFF),
    secondaryContainer30 = Color(0xFFF2DFE5),
    onSecondaryContainer30 = Color(0xFF34131E),
    accent10 = Color(0xFF876018),
    onAccent10 = Color(0xFFFFFFFF),
    accentContainer10 = Color(0xFFF4E4BF),
    onAccentContainer10 = Color(0xFF2C1E03)
)

// Dark: 60% dark mulberry-espresso | 30% sakura blossom pink | 10% soft champagne-gold
internal val SakuraCreamDarkScheme = buildDark603010(
    bg60 = Color(0xFF160F12),
    surfaceLowest60 = Color(0xFF0F0A0C),
    surfaceLow60 = Color(0xFF21171B),
    surfaceMid60 = Color(0xFF2B1E23),
    surfaceHigh60 = Color(0xFF36262C),
    surfaceVariant60 = Color(0xFF422F36),
    onBg = Color(0xFFF6ECEF),
    onSurfaceVariant = Color(0xFFC8B2B8),
    outline = Color(0xFF806A70),
    outlineVariant = Color(0xFF402E34),
    primary30 = Color(0xFFF4A4BC),
    onPrimary30 = Color(0xFF3B0919),
    primaryContainer30 = Color(0xFF5A1D31),
    onPrimaryContainer30 = Color(0xFFFDDCE6),
    secondary30 = Color(0xFFD8B3BF),
    onSecondary30 = Color(0xFF361621),
    secondaryContainer30 = Color(0xFF4A2833),
    onSecondaryContainer30 = Color(0xFFF8E1E8),
    accent10 = Color(0xFFE4C178),
    onAccent10 = Color(0xFF2B1D03),
    accentContainer10 = Color(0xFF443312),
    onAccentContainer10 = Color(0xFFFAECC8)
)

/**
 * Returns the exact 60:30:10 swatch colors for any [AppColorPalette] in Light or Dark mode,
 * derived directly from its active [ColorScheme] tokens so swatches never drift from reality.
 */
fun AppColorPalette.swatch603010(dark: Boolean): PaletteSwatch603010 {
    val scheme = resolveColorScheme(this, dark)
    return PaletteSwatch603010(
        dominant60 = scheme.background,
        secondary30 = scheme.primary,
        accent10 = scheme.tertiary
    )
}
