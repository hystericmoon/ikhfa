package com.example.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Neutral glass tint tone.
 */
enum class GlassTintTone(val label: String, val color: Color) {
    BLACK("Dark", Color(0xFF0E1014)),
    WHITE("White", Color(0xFFFFFFFF))
}

/**
 * 2 baked subthemes tied automatically to the app's Light / Dark theme:
 * - [GLASS]: Clear zero-tint optical glass
 * - [FROSTED_GLASS]: `darkFrosted` (75%, shadow 8dp) on Dark theme, `whiteFrosted` (50%, shadow 0dp) on Light theme
 */
enum class GlassLookPreset(val label: String) {
    GLASS("Glass"),
    FROSTED_GLASS("Frosted Glass")
}

/**
 * Background surface styles backing the optical glass engine.
 */
enum class PaperBackgroundStyle(val label: String) {
    CLEAN_PAPER("Clean"),
    SOFT_WASH("Wash"),
    BOLD_MESH("Bold"),
    GEO_ART("Art"),
    MONO_PAPER("Paper"),
    NOIR_MIST("Noir"),
    WARM_SILK("Silk")
}

/**
 * Persistent state driving the baked `Glass` and `Frosted Glass` subthemes.
 * All optical parameters are locked to the user's final dialed values.
 */
@Stable
class GlassTunerState {
    var activeLookPreset by mutableStateOf(GlassLookPreset.GLASS)

    // Locked final optical parameters (shared across Glass, darkFrosted, whiteFrosted)
    val refractionDp: Float = 25f
    val frost: Float = 0.72f
    val dispersion: Float = 0.39f
    val bevelDp: Float = 35f
    val rimLight: Float = 0.31f
    val sheen: Float = 0.00f
    val cornerRadiusDp: Float = 61f
    val borderWidthDp: Float = 0.2f
    val borderAlpha: Float = 0.35f
    val shadowDp: Float = 8f

    // Locked pure fine grain (zero paper texture/fibers, zero watermark icons)
    val grainAlpha: Float = 0.45f
    val backgroundStyle: PaperBackgroundStyle = PaperBackgroundStyle.CLEAN_PAPER
    val showWatermark: Boolean = false

    // Appearance sheet visibility
    var showPanel by mutableStateOf(false)

    var onSettingsChanged: ((GlassLookPreset) -> Unit)? = null

    fun applyLookPreset(preset: GlassLookPreset) {
        activeLookPreset = preset
        onSettingsChanged?.invoke(preset)
    }

    fun effectiveCardTone(isDarkSurface: Boolean): GlassTintTone =
        if (isDarkSurface) GlassTintTone.BLACK else GlassTintTone.WHITE

    fun cardUsesLightInk(isDarkSurface: Boolean): Boolean = isDarkSurface

    fun toSpec(basePreset: OpticalGlassPreset, isDarkSurface: Boolean): OpticalGlassSpec {
        val isChrome = basePreset == OpticalGlassPreset.CRYSTAL
        val cardTone = effectiveCardTone(isDarkSurface)
        val isDarkGlass = cardTone == GlassTintTone.BLACK

        // darkFrosted: tint=75%, shadow=8dp | whiteFrosted: tint=50%, shadow=0dp | GLASS: tint=0%, shadow=8dp
        val cardTintAlpha = when {
            activeLookPreset == GlassLookPreset.FROSTED_GLASS && isDarkGlass -> 0.75f
            activeLookPreset == GlassLookPreset.FROSTED_GLASS -> 0.50f
            else -> 0.00f
        }
        val cardShadowDp = when {
            activeLookPreset == GlassLookPreset.FROSTED_GLASS && !isDarkGlass -> 0.dp
            else -> shadowDp.dp
        }

        return OpticalGlassSpec(
            refractionDp = refractionDp.dp,
            frost = if (isChrome) (frost * 0.45f).coerceAtLeast(0.04f) else frost,
            dispersion = if (isChrome) (dispersion * 1.15f).coerceAtMost(0.9f) else dispersion,
            bevelDp = bevelDp.dp,
            tintAlpha = if (isChrome) (cardTintAlpha * 0.78f).coerceAtMost(0.65f) else cardTintAlpha,
            elevationDp = cardShadowDp,
            borderWidthDp = borderWidthDp.dp,
            borderAlpha = borderAlpha,
            rimLight = rimLight,
            sheen = sheen,
            isDarkGlass = isDarkGlass,
            tintColorOverride = cardTone.color
        )
    }

    /**
     * Calm glass for chrome floating over Quran text (reader header, bottom bar, player).
     *
     * The reading surface's own tone over a blur, with a very slight lens in the outer 10dp. No
     * dispersion, magnification or sheen; the bar draws its own rim. The tint alphas keep text
     * legible over solid ink on every reading surface (see ReaderGlassContrastTest). [menu] is an
     * open panel; [opaque] is the solid bar.
     */
    fun toReaderChromeSpec(
        isDarkSurface: Boolean,
        chromeColor: Color,
        opaque: Boolean = false,
        menu: Boolean = false
    ): OpticalGlassSpec = OpticalGlassSpec(
        refractionDp = 4.dp,
        // Below 0.35 the shader magnifies its centre; the real blur is [blurDp].
        frost = 0.36f,
        dispersion = 0f,
        bevelDp = 10.dp,
        tintAlpha = when {
            opaque -> 1f
            activeLookPreset == GlassLookPreset.FROSTED_GLASS -> READER_FROSTED_TINT_ALPHA
            menu -> READER_MENU_TINT_ALPHA
            else -> READER_GLASS_TINT_ALPHA
        },
        elevationDp = 6.dp,
        borderWidthDp = 0.dp,
        borderAlpha = 0f,
        rimLight = 0f,
        sheen = 0f,
        isDarkGlass = isDarkSurface,
        tintColorOverride = chromeColor,
        fallbackKeepsTintAlpha = true,
        blurDp = if (menu) 14.dp else 13.dp
    )

    // Locked Search pill spec: BLACK@0% / f=0.64 / r=12dp / p=0.19 / b=6dp / rim=0.51 / bdr=0% / sh=0dp
    fun toSearchSpec(isDarkSurface: Boolean): OpticalGlassSpec = OpticalGlassSpec(
        refractionDp = 12.dp,
        frost = 0.64f,
        dispersion = 0.19f,
        bevelDp = 6.dp,
        tintAlpha = 0.00f,
        elevationDp = 0.dp,
        borderWidthDp = 0.dp,
        borderAlpha = 0.00f,
        rimLight = 0.51f,
        sheen = 0.00f,
        isDarkGlass = isDarkSurface,
        tintColorOverride = GlassTintTone.BLACK.color
    )
}

internal const val READER_GLASS_TINT_ALPHA = 0.85f
internal const val READER_MENU_TINT_ALPHA = 0.89f
internal const val READER_FROSTED_TINT_ALPHA = 0.95f

private const val GLASS_PREFS_NAME = "ikhfa_glass_style_prefs"
private const val KEY_GLASS_PRESET = "active_look_preset"

@Composable
fun rememberGlassTunerState(): GlassTunerState {
    val context = LocalContext.current
    return remember(context) {
        val prefs = context.getSharedPreferences(GLASS_PREFS_NAME, Context.MODE_PRIVATE)
        GlassTunerState().apply {
            val savedName = prefs.getString(KEY_GLASS_PRESET, null)
            activeLookPreset = when (savedName) {
                GlassLookPreset.FROSTED_GLASS.name, "TINT_75" -> GlassLookPreset.FROSTED_GLASS
                else -> GlassLookPreset.GLASS
            }
            onSettingsChanged = { preset ->
                prefs.edit().putString(KEY_GLASS_PRESET, preset.name).apply()
            }
        }
    }
}

val LocalGlassTunerState = compositionLocalOf<GlassTunerState?> { null }
