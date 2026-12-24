package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Optical material presets matching the Ikhfa WebGL2 prototype:
 * - [CRYSTAL]: Clear magnifying lens with crisp bevel bending & prism rim (pills, dock, orbs)
 * - [VELLUM]: Frosted translucent tracing-paper glass with readable ink contrast (cards)
 * - [OBSIDIAN]: Smoked dark glass with gleaming cool/warm bevel edges
 */
enum class OpticalGlassPreset {
    CRYSTAL,
    VELLUM,
    OBSIDIAN
}

@Immutable
data class OpticalGlassSpec(
    val refractionDp: Dp,
    val frost: Float,
    val dispersion: Float,
    val bevelDp: Dp,
    val tintAlpha: Float,
    val elevationDp: Dp,
    val borderWidthDp: Dp = 1.dp,
    val borderAlpha: Float = 0.34f,
    val rimLight: Float = 0.44f,
    val sheen: Float = 0.08f,
    val isDarkGlass: Boolean = false,
    val tintColorOverride: Color? = null,
    /** Use [tintAlpha] on the Haze and solid fallbacks too, for chrome whose contrast depends on it. */
    val fallbackKeepsTintAlpha: Boolean = false,
    /** A true Gaussian blur applied before the shader; [frost]'s 12 taps alone leave text readable. */
    val blurDp: Dp = 0.dp
)

fun OpticalGlassPreset.defaultSpec(isDarkSurface: Boolean): OpticalGlassSpec = when (this) {
    OpticalGlassPreset.CRYSTAL -> OpticalGlassSpec(
        refractionDp = 16.dp,
        frost = if (isDarkSurface) 0.30f else 0.14f,
        dispersion = 0.38f,
        bevelDp = 18.dp,
        tintAlpha = if (isDarkSurface) 0.20f else 0.18f,
        elevationDp = if (isDarkSurface) 14.dp else 12.dp,
        borderWidthDp = 1.dp,
        borderAlpha = if (isDarkSurface) 0.36f else 0.85f,
        rimLight = if (isDarkSurface) 0.56f else 0.82f,
        sheen = 0.08f
    )
    OpticalGlassPreset.VELLUM -> OpticalGlassSpec(
        refractionDp = 25.dp,
        frost = 0.72f,
        dispersion = 0.39f,
        bevelDp = 35.dp,
        tintAlpha = 0.00f,
        elevationDp = 8.dp,
        borderWidthDp = 0.2.dp,
        borderAlpha = 0.35f,
        rimLight = 0.31f,
        sheen = 0.00f,
        isDarkGlass = isDarkSurface,
        tintColorOverride = if (isDarkSurface) Color(0xFF0E1014) else Color.White
    )
    OpticalGlassPreset.OBSIDIAN -> OpticalGlassSpec(
        refractionDp = 16.dp,
        frost = 0.42f,
        dispersion = 0.34f,
        bevelDp = 20.dp,
        tintAlpha = 0.62f,
        elevationDp = 14.dp,
        borderWidthDp = 1.dp,
        borderAlpha = 0.38f,
        rimLight = 0.56f,
        sheen = 0.08f,
        isDarkGlass = true
    )
}

/**
 * The body tint for the paths without the AGSL shader (haze frost, or a plain fill), which add
 * their own opacity on top of the spec.
 *
 * At that opacity the tone has to agree with [isDarkGlass], because the ink on the surface is
 * chosen from it: a spec that asks for a zero-alpha black tint on light glass (the search pill)
 * would otherwise become a near-black fill under dark ink. Custom tint colors are kept.
 */
internal fun fallbackGlassTint(
    tint: Color,
    isDarkGlass: Boolean,
    isDarkBg: Boolean,
    blurred: Boolean
): Color {
    val tone = when {
        !isDarkGlass && tint == GlassTintTone.BLACK.color -> GlassTintTone.WHITE.color
        isDarkGlass && tint == GlassTintTone.WHITE.color -> GlassTintTone.BLACK.color
        else -> tint
    }
    val alpha = when {
        isDarkGlass -> if (blurred) 0.78f else 0.84f
        isDarkBg -> if (blurred) 0.68f else 0.62f
        else -> if (blurred) 0.74f else 0.76f
    }
    return tone.copy(alpha = alpha)
}

/**
 * Tint for reading chrome without the shader. Before Android 12 nothing can blur, and sharp text
 * showing through a bar competes with its labels, so there the bar is solid.
 */
internal fun chromeFallbackTint(tint: Color, tintAlpha: Float, sdkInt: Int): Color =
    tint.copy(alpha = if (sdkInt >= Build.VERSION_CODES.S) tintAlpha else 1f)

/**
 * Shared backdrop layer recorded from a sibling background/content container
 * so floating optical-glass chrome can refract live scrolling ink & paper washes
 * without ever causing recursive layer draws.
 */
@Stable
class OpticalGlassBackdrop(
    val layer: GraphicsLayer
) {
    var originInRoot by mutableStateOf(Offset.Zero)
    var hasRecorded by mutableStateOf(false)
}

@Composable
fun rememberOpticalGlassBackdrop(): OpticalGlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { OpticalGlassBackdrop(layer) }
}

/**
 * Records this container's drawn output into [backdrop] so sibling glass surfaces
 * can sample and refract it with the AGSL optical shader on Android 13+.
 * Never attach an [OpticalGlassSurface] referencing [backdrop] as a descendant of this node.
 */
fun Modifier.opticalGlassBackdropSource(
    backdrop: OpticalGlassBackdrop
): Modifier = this
    .onGloballyPositioned { coords ->
        backdrop.originInRoot = coords.positionInRoot()
    }
    .drawWithContent {
        if (size.width > 0f && size.height > 0f) {
            backdrop.layer.record {
                this@drawWithContent.drawContent()
            }
            backdrop.hasRecorded = true
            drawLayer(backdrop.layer)
        } else {
            drawContent()
        }
    }

val LocalContentGlassBackdrop = compositionLocalOf<OpticalGlassBackdrop?> { null }
val LocalPaperGlassBackdrop = compositionLocalOf<OpticalGlassBackdrop?> { null }

/**
 * Real optical liquid-glass AGSL shader (Android 13+ / API 33+):
 * - Rounded-box SDF bevel refraction bending background ink & grain inward
 * - Per-channel RGB chromatic dispersion concentrated on the curved rim
 * - 12-tap golden-angle spiral frost blur (heavier near edge, clearer inside)
 * - Thickness shading band, top-left cool key specular, warm bottom-right bounce & diagonal sheen
 * - Crisp Fresnel outer lip hairline
 */
private const val OPTICAL_GLASS_AGSL = """
uniform shader uContent;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uRefract;
uniform float uFrost;
uniform float uDisp;
uniform float uBevel;
uniform float3 uTintColor;
uniform float uTintAlpha;
uniform float uRimLight;
uniform float uSheen;
uniform float uDarkBg;
uniform float uDarkGlass;

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    float2 qPos = max(q, 0.0);
    // Superellipse (n = 4) outer distance matching SquircleShape so corners align pixel-perfectly
    float s4 = qPos.x * qPos.x;
    float t4 = qPos.y * qPos.y;
    float lp = pow(max(s4 * s4 + t4 * t4, 0.000001), 0.25);
    return lp + min(max(q.x, q.y), 0.0) - r;
}

float2 boxGrad(float2 p, float2 b, float r) {
    float e = 1.5;
    float dx = sdRoundBox(p + float2(e, 0.0), b, r) - sdRoundBox(p - float2(e, 0.0), b, r);
    float dy = sdRoundBox(p + float2(0.0, e), b, r) - sdRoundBox(p - float2(0.0, e), b, r);
    float2 g = float2(dx, dy);
    float l = length(g);
    return l > 0.0001 ? g / l : float2(0.0, -1.0);
}

half3 sampleFrost(float2 coord, float sigma) {
    float2 maxC = max(uSize - float2(1.0), float2(1.0));
    if (sigma <= 0.05) {
        return uContent.eval(clamp(coord, float2(1.0), maxC)).rgb;
    }
    half3 acc = half3(0.0);
    float total = 0.0;
    float rad = sigma * 14.0;
    for (int i = 0; i < 12; i++) {
        float fi = float(i);
        float r = sqrt((fi + 0.5) / 12.0) * rad;
        float a = fi * 2.39996323;
        float2 ofs = float2(cos(a), sin(a)) * r;
        float w = exp(-0.5 * (r / max(rad, 0.001)) * (r / max(rad, 0.001)) * 2.2);
        acc += uContent.eval(clamp(coord + ofs, float2(1.0), maxC)).rgb * w;
        total += w;
    }
    return acc / max(total, 0.0001);
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float2 p = fragCoord - halfSize;
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float d = sdRoundBox(p, halfSize, r);

    float2 grad = boxGrad(p, halfSize, r);
    float bevelW = max(uBevel, 4.0);
    float edgeDepth = clamp(-d / bevelW, 0.0, 1.0);
    float rimSlope = pow(max(1.0 - edgeDepth, 0.0001), 2.15);

    // Subtle convex center magnification for crystal lenses
    float2 magOfs = float2(0.0);
    if (uFrost < 0.35) {
        float lensFalloff = smoothstep(0.0, 1.0, clamp(-d / max(bevelW * 1.4, 1.0), 0.0, 1.0));
        magOfs = -p * 0.032 * lensFalloff * (1.0 - uFrost * 2.4);
    }

    // Perimeter bevel refraction pulling pixels inward along negative SDF normal
    float2 bend = -grad * uRefract * (rimSlope * 1.25 + (1.0 - edgeDepth) * 0.14) + magOfs;
    float localFrost = mix(uFrost * 1.15 + 0.08 * step(0.05, uFrost), uFrost * 0.55, edgeDepth);

    // Per-channel RGB chromatic dispersion along the curved rim
    float localSplit = uDisp * (0.16 + 1.40 * rimSlope);
    // Skip the two extra 12-tap passes wherever the split is sub-pixel (flat interior, or no dispersion)
    float3 refracted = float3(sampleFrost(fragCoord + bend, localFrost));
    float2 split = bend * localSplit;
    if (dot(split, split) > 0.0625) {
        refracted.r = sampleFrost(fragCoord + bend + split, localFrost).r;
        refracted.b = sampleFrost(fragCoord + bend - split, localFrost).b;
    }

    // Slight crown-glass vibrancy boost
    float luma = dot(refracted, float3(0.299, 0.587, 0.114));
    refracted = mix(float3(luma), refracted, 1.08);

    // Glass body tint
    float3 body = mix(refracted, uTintColor, uTintAlpha);

    // Restrained edge depth so light & frosted cards never show a puffy grey seam under the top bevel
    float innerBand = smoothstep(0.0, 0.18, edgeDepth) * (1.0 - smoothstep(0.18, 0.78, edgeDepth));
    float bandStrength = uDarkGlass > 0.5 ? 0.18 : 0.0;
    body *= mix(1.0, 0.90, innerBand * bandStrength);

    // Key light (top-left) + warm bounce (bottom-right) specular
    // Heavily softened on light/frosted glass so the top edge never blows out into a white strip
    float2 keyDir = normalize(float2(-0.46, -0.89));
    float keyDot = clamp(dot(grad, keyDir), 0.0, 1.0);
    float botDot = clamp(dot(grad, -keyDir), 0.0, 1.0);
    float innerRim = smoothstep(2.5, 0.0, max(-d, 0.0));
    float topSpec = pow(max(keyDot, 0.0001), 2.8) * (0.18 * rimSlope + 0.34 * innerRim);
    float botSpec = pow(max(botDot, 0.0001), 3.0) * (0.10 * rimSlope + 0.22 * innerRim);

    // Diagonal glass sheen
    float2 sheenDir = normalize(float2(0.74, -0.67));
    float diag = abs(dot(p, sheenDir));
    float sheenRadius = max(min(uSize.x, uSize.y) * 0.42, 48.0);
    float sheen = exp(-(diag * diag) / (sheenRadius * sheenRadius)) * uSheen;

    float3 coolRim = float3(0.95, 0.98, 1.0);
    float3 warmBounce = float3(1.0, 0.95, 0.86);
    float specScale = uDarkGlass > 0.5 ? 0.55 : (1.0 - uTintAlpha * 0.72) * 0.42;
    body += coolRim * (topSpec * uRimLight * specScale + sheen);
    body += warmBounce * botSpec * (uRimLight * specScale * 0.52);

    // Subtle single outer Fresnel lip (avoids doubling white-on-white over light cards)
    float crispRim = smoothstep(1.6, 0.3, abs(d + 0.8));
    float lipScale = uDarkGlass > 0.5 ? 0.18 : 0.26 * (1.0 - uTintAlpha * 0.60);
    float lipAlpha = crispRim * (uRimLight * lipScale) * (0.35 + 0.65 * max(keyDot, botDot));
    float3 lipColor = uDarkGlass > 0.5 ? float3(0.36, 0.38, 0.40) : float3(1.0);
    body = mix(body, lipColor, clamp(lipAlpha, 0.0, uDarkGlass > 0.5 ? 0.24 : 0.32));

    // Tiny subtle dark outer edge hairline for definition on bright paper
    float outerInk = smoothstep(1.2, 0.0, abs(d - 0.35)) * (uDarkBg > 0.5 ? 0.25 : 0.10);
    body = mix(body, float3(0.08, 0.07, 0.06), outerInk);

    return half4(clamp(body, 0.0, 1.0), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildOpticalGlassRenderEffect(
    size: IntSize,
    cornerRadiusPx: Float,
    refractionPx: Float,
    frost: Float,
    dispersion: Float,
    bevelPx: Float,
    tintColor: Color,
    tintAlpha: Float,
    rimLight: Float,
    sheen: Float,
    isDarkBg: Boolean,
    isDarkGlass: Boolean,
    blurPx: Float
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    val shader = RuntimeShader(OPTICAL_GLASS_AGSL).apply {
        setFloatUniform("uSize", size.width.toFloat(), size.height.toFloat())
        setFloatUniform("uCornerRadius", cornerRadiusPx)
        setFloatUniform("uRefract", refractionPx)
        setFloatUniform("uFrost", frost)
        setFloatUniform("uDisp", dispersion)
        setFloatUniform("uBevel", bevelPx)
        setFloatUniform("uTintColor", tintColor.red, tintColor.green, tintColor.blue)
        setFloatUniform("uTintAlpha", tintAlpha)
        setFloatUniform("uRimLight", rimLight)
        setFloatUniform("uSheen", sheen)
        setFloatUniform("uDarkBg", if (isDarkBg) 1f else 0f)
        setFloatUniform("uDarkGlass", if (isDarkGlass) 1f else 0f)
    }
    val glass = AndroidRenderEffect.createRuntimeShaderEffect(shader, "uContent")
    if (blurPx > 0f) {
        val blur = AndroidRenderEffect.createBlurEffect(blurPx, blurPx, android.graphics.Shader.TileMode.CLAMP)
        AndroidRenderEffect.createChainEffect(glass, blur).asComposeRenderEffect()
    } else {
        glass.asComposeRenderEffect()
    }
}.getOrNull()

/**
 * Reusable liquid-glass surface that renders:
 * - **Android 13+ (API 33+) with a [backdrop]**: real AGSL bevel refraction, RGB dispersion,
 *   variable frost, thickness shading, and dual-light specular rim over live pixels.
 * - **API 24–32 (or when [backdrop] is unavailable / in previews)**: polished Haze frost +
 *   specular rim border + diagonal sheen + dual shadows.
 */
@Composable
fun OpticalGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadius: Dp = 24.dp,
    preset: OpticalGlassPreset = OpticalGlassPreset.VELLUM,
    accentTint: Color? = null,
    borderTint: Color? = null,
    backdrop: OpticalGlassBackdrop? = null,
    hazeState: HazeState? = null,
    specOverride: OpticalGlassSpec? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDarkBg = colorScheme.surface.luminance() < 0.5f
    val tuner = LocalGlassTunerState.current
    val spec = specOverride
        ?: tuner?.toSpec(preset, isDarkBg)
        ?: remember(preset, isDarkBg) { preset.defaultSpec(isDarkBg) }
    val density = LocalDensity.current
    val isInspection = LocalInspectionMode.current

    val effectiveTint = remember(spec.tintColorOverride, accentTint, spec.isDarkGlass, isDarkBg, colorScheme.surfaceContainerLow) {
        when {
            spec.tintColorOverride != null -> spec.tintColorOverride
            spec.isDarkGlass -> Color(0xFF0E1014)
            accentTint != null -> accentTint
            isDarkBg -> Color(0xFF121316) // smoked crystal glass keeps white ink razor sharp!
            else -> Color(0xFFFFFCF6)
        }
    }

    val borderBrush = remember(isDarkBg, spec.isDarkGlass, spec.borderAlpha, borderTint, colorScheme.outlineVariant, colorScheme.primary) {
        val topHighlight = when {
            borderTint != null -> borderTint.copy(alpha = (spec.borderAlpha * 1.4f).coerceAtMost(1f))
            spec.isDarkGlass -> Color.White.copy(alpha = (spec.borderAlpha * 0.24f).coerceIn(0f, 0.24f))
            isDarkBg -> Color.White.copy(alpha = (spec.borderAlpha * 0.58f).coerceIn(0f, 0.64f))
            else -> colorScheme.primary.copy(alpha = 0.14f)
        }
        val bottomEdge = when {
            borderTint != null -> borderTint.copy(alpha = (spec.borderAlpha * 0.45f).coerceAtMost(1f))
            spec.isDarkGlass -> Color.Black.copy(alpha = 0.52f)
            isDarkBg -> Color.White.copy(alpha = (spec.borderAlpha * 0.18f).coerceIn(0f, 0.22f))
            else -> colorScheme.primary.copy(alpha = 0.10f)
        }
        Brush.verticalGradient(colors = listOf(topHighlight, bottomEdge))
    }

    val sheenBrush = remember(isDarkBg, spec.sheen) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (spec.sheen * 0.6f).coerceIn(0f, 0.25f)),
                Color.Transparent,
                Color(0xFFFFF2DD).copy(alpha = (spec.sheen * 0.25f).coerceIn(0f, 0.12f))
            )
        )
    }

    val canUseAgsl = !isInspection &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        backdrop != null

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var nodeOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val renderEffect = if (canUseAgsl && boxSize.width > 0 && boxSize.height > 0) {
        val cornerPx = with(density) { cornerRadius.toPx() }
        val refractPx = with(density) { spec.refractionDp.toPx() }
        val bevelPx = with(density) { spec.bevelDp.toPx() }
        val blurPx = with(density) { spec.blurDp.toPx() }
        remember(boxSize, cornerPx, refractPx, spec, bevelPx, blurPx, effectiveTint, isDarkBg) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                buildOpticalGlassRenderEffect(
                    size = boxSize,
                    cornerRadiusPx = cornerPx,
                    refractionPx = refractPx,
                    frost = spec.frost,
                    dispersion = spec.dispersion,
                    bevelPx = bevelPx,
                    tintColor = effectiveTint,
                    tintAlpha = spec.tintAlpha,
                    rimLight = spec.rimLight,
                    sheen = spec.sheen,
                    isDarkBg = isDarkBg,
                    isDarkGlass = spec.isDarkGlass,
                    blurPx = blurPx
                )
            } else {
                null
            }
        }
    } else {
        null
    }

    // On the AGSL path no haze source is recorded; the unmeasured first frame draws the plain tint.
    val hazeStyle = if (hazeState != null && !canUseAgsl) {
        val fallbackTint = if (spec.fallbackKeepsTintAlpha) {
            chromeFallbackTint(effectiveTint, spec.tintAlpha, Build.VERSION.SDK_INT)
        } else {
            fallbackGlassTint(effectiveTint, spec.isDarkGlass, isDarkBg, blurred = true)
        }
        val hazeBackground = if (spec.fallbackKeepsTintAlpha) effectiveTint else colorScheme.surfaceContainerLow
        remember(fallbackTint, hazeBackground, spec.frost, spec.blurDp) {
            HazeStyle(
                backgroundColor = hazeBackground,
                tint = HazeTint(color = fallbackTint),
                blurRadius = when {
                    spec.blurDp > 0.dp -> spec.blurDp
                    spec.frost < 0.25f -> 18.dp
                    else -> 24.dp
                },
                noiseFactor = 0.04f
            )
        }
    } else {
        null
    }

    val fallbackBgModifier = when {
        renderEffect != null -> Modifier
        hazeState != null && hazeStyle != null -> Modifier.hazeEffect(state = hazeState, style = hazeStyle)
        else -> Modifier.background(
            color = if (spec.fallbackKeepsTintAlpha) {
                chromeFallbackTint(effectiveTint, spec.tintAlpha, sdkInt = 0)
            } else {
                fallbackGlassTint(effectiveTint, spec.isDarkGlass, isDarkBg, blurred = false)
            }
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = spec.elevationDp,
                shape = shape,
                ambientColor = Color(0xFF1A1610).copy(alpha = if (isDarkBg) 0.42f else 0.16f),
                spotColor = Color(0xFF1A1610).copy(alpha = if (isDarkBg) 0.50f else 0.20f)
            )
            .clip(shape)
            .onSizeChanged { boxSize = it }
            .onGloballyPositioned { nodeOriginInRoot = it.positionInRoot() }
            .then(fallbackBgModifier)
    ) {
        // Real AGSL optical refraction backdrop layer (Android 13+)
        if (renderEffect != null && backdrop != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        this.renderEffect = renderEffect
                        clip = true
                    }
                    .drawBehind {
                        if (backdrop.hasRecorded &&
                            backdrop.layer.size.width > 0 &&
                            backdrop.layer.size.height > 0
                        ) {
                            val relX = nodeOriginInRoot.x - backdrop.originInRoot.x
                            val relY = nodeOriginInRoot.y - backdrop.originInRoot.y
                            translate(left = -relX, top = -relY) {
                                drawLayer(backdrop.layer)
                            }
                        } else {
                            drawRect(color = effectiveTint.copy(alpha = spec.tintAlpha))
                        }
                    }
            )
        }

        // Subtle diagonal sheen & crisp adjustable squircle bevel rim
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(brush = sheenBrush)
                .then(
                    if (spec.borderWidthDp > 0.dp && spec.borderAlpha > 0f) {
                        Modifier.border(width = spec.borderWidthDp, brush = borderBrush, shape = shape)
                    } else {
                        Modifier
                    }
                )
        )

        content()
    }
}
