package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared palette-reactive tokens derived identically to [com.example.ui.home.BentoHomeScreen].
 * Respects [LocalGlassTunerState] (`Glass` vs `Frosted Glass`, `System / Light / Dark`, all 10 palettes).
 */
@Immutable
data class GlassChromeTokens(
    val bgStyle: PaperBackgroundStyle,
    val grainAlpha: Float,
    val showWatermark: Boolean,
    val isDarkCanvas: Boolean,
    val primaryInk: Color,
    val mutedInk: Color,
    val hairlineInk: Color,
    val cardUseLightInk: Boolean,
    val cardPrimaryInk: Color,
    val cardMutedInk: Color,
    val cardHairlineInk: Color,
    val buttonFill: Color,
    val buttonContent: Color,
    val buttonBorder: Color,
    val pillFill: Color,
    val pillBorder: Color,
    val activeFill: Color,
    val activeContent: Color,
    val activeBorder: Color,
    val accentInk: Color
)

@Composable
fun rememberGlassChromeTokens(): GlassChromeTokens {
    val colorScheme = MaterialTheme.colorScheme
    val inkColors = rememberIkhfaInkColors(colorScheme)
    val tuner = LocalGlassTunerState.current
    val bgStyle = tuner?.backgroundStyle ?: PaperBackgroundStyle.CLEAN_PAPER
    val grainAlpha = tuner?.grainAlpha ?: 0.45f
    val showWatermark = tuner?.showWatermark ?: false
    val useLightInk = inkColors.isDark || bgStyle == PaperBackgroundStyle.NOIR_MIST
    val cardUseLightInk = tuner?.cardUsesLightInk(useLightInk) ?: useLightInk

    return remember(
        colorScheme.primary,
        colorScheme.primaryContainer,
        colorScheme.onPrimaryContainer,
        inkColors,
        bgStyle,
        grainAlpha,
        showWatermark,
        useLightInk,
        cardUseLightInk
    ) {
        val primaryInk = if (useLightInk) Color.White else inkColors.ink
        val mutedInk = if (useLightInk) Color.White.copy(alpha = 0.78f) else inkColors.inkMuted
        val hairlineInk = if (useLightInk) Color.White.copy(alpha = 0.16f) else inkColors.inkRule

        val cardPrimaryInk = if (cardUseLightInk) Color.White else Color(0xFF141619)
        val cardMutedInk = if (cardUseLightInk) {
            Color.White.copy(alpha = 0.78f)
        } else {
            Color(0xFF141619).copy(alpha = 0.68f)
        }
        val cardHairlineInk = if (cardUseLightInk) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color(0xFF141619).copy(alpha = 0.14f)
        }
        val buttonFill = if (cardUseLightInk) {
            Color.White.copy(alpha = 0.12f)
        } else {
            // Raised, not grey: a grey fill reads as a disabled control.
            Color.White.copy(alpha = 0.70f)
        }
        val buttonContent = if (cardUseLightInk) Color.White else Color(0xFF141619)
        val buttonBorder = if (cardUseLightInk) {
            Color.White.copy(alpha = 0.32f)
        } else {
            colorScheme.primary.copy(alpha = 0.42f)
        }
        val pillFill = if (cardUseLightInk) {
            Color.Black.copy(alpha = 0.26f)
        } else {
            lerp(Color.Black, colorScheme.primary, 0.25f).copy(alpha = 0.11f)
        }
        val pillBorder = if (cardUseLightInk) {
            Color.White.copy(alpha = 0.14f)
        } else {
            colorScheme.primary.copy(alpha = 0.16f)
        }
        val activeFill = if (cardUseLightInk) {
            colorScheme.primary.copy(alpha = 0.34f)
        } else {
            colorScheme.primary.copy(alpha = 0.18f)
        }
        val activeContent = if (cardUseLightInk) Color.White else Color(0xFF141619)
        val activeBorder = if (cardUseLightInk) {
            colorScheme.primary.copy(alpha = 0.65f)
        } else {
            colorScheme.primary.copy(alpha = 0.42f)
        }
        val accentInk = if (cardUseLightInk) {
            lerp(colorScheme.primary, Color.White, 0.42f)
        } else {
            colorScheme.primary
        }

        GlassChromeTokens(
            bgStyle = bgStyle,
            grainAlpha = grainAlpha,
            showWatermark = showWatermark,
            isDarkCanvas = useLightInk,
            primaryInk = primaryInk,
            mutedInk = mutedInk,
            hairlineInk = hairlineInk,
            cardUseLightInk = cardUseLightInk,
            cardPrimaryInk = cardPrimaryInk,
            cardMutedInk = cardMutedInk,
            cardHairlineInk = cardHairlineInk,
            buttonFill = buttonFill,
            buttonContent = buttonContent,
            buttonBorder = buttonBorder,
            pillFill = pillFill,
            pillBorder = pillBorder,
            activeFill = activeFill,
            activeContent = activeContent,
            activeBorder = activeBorder,
            accentInk = accentInk
        )
    }
}

/**
 * Full-screen canvas hosting [PaperGrainBackground] recorded into a live [OpticalGlassBackdrop]
 * and provided via [LocalPaperGlassBackdrop] so every nested [OpticalGlassSurface] refracts live.
 */
@Composable
fun GlassScreenCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(backdrop: OpticalGlassBackdrop, tokens: GlassChromeTokens) -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val paperBackdrop = rememberOpticalGlassBackdrop()

    Box(modifier = modifier.fillMaxSize()) {
        PaperGrainBackground(
            style = tokens.bgStyle,
            grainAlpha = tokens.grainAlpha,
            showWatermark = tokens.showWatermark,
            modifier = Modifier
                .fillMaxSize()
                .opticalGlassBackdropSource(paperBackdrop)
        )
        CompositionLocalProvider(LocalPaperGlassBackdrop provides paperBackdrop) {
            content(paperBackdrop, tokens)
        }
    }
}

/**
 * Sticky transparent top bar over [PaperGrainBackground] matching [BentoStickyTopBar]:
 * 40.dp CRYSTAL circular glass orbs for back/actions and a crisp hairline divider.
 */
@Composable
fun GlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    backContentDescription: String = "Back",
    backTestTag: String? = null,
    backdrop: OpticalGlassBackdrop? = LocalPaperGlassBackdrop.current,
    tokens: GlassChromeTokens = rememberGlassChromeTokens(),
    showDivider: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onNavigateBack != null) {
                    GlassHeaderOrbButton(
                        icon = backIcon,
                        contentDescription = backContentDescription,
                        onClick = onNavigateBack,
                        backdrop = backdrop,
                        iconTint = tokens.cardPrimaryInk,
                        testTag = backTestTag
                    )
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = tokens.primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    content = actions
                )
            }
            if (showDivider) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = tokens.hairlineInk
                )
            }
        }
    }
}

/**
 * 40.dp CRYSTAL optical-glass circular orb button inside a guaranteed >= 48.dp touch target.
 */
@Composable
fun GlassHeaderOrbButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    orbSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    iconTint: Color? = null,
    accentTint: Color? = null,
    backdrop: OpticalGlassBackdrop? = LocalPaperGlassBackdrop.current,
    testTag: String? = null
) {
    val tokens = rememberGlassChromeTokens()
    val tint = (iconTint ?: tokens.cardPrimaryInk).copy(alpha = if (enabled) 1f else 0.42f)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tint),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
            .let { if (testTag != null) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        OpticalGlassSurface(
            shape = CircleShape,
            cornerRadius = orbSize / 2,
            preset = OpticalGlassPreset.CRYSTAL,
            accentTint = accentTint,
            backdrop = backdrop,
            modifier = Modifier.size(orbSize)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Circular translucent orb button placed INSIDE a VELLUM glass card (matching BentoQuranHeroCard's
 * 44.dp resume orb) — >= 48.dp touch target, Black@30% on dark / theme-tinted 14% on light.
 */
@Composable
fun GlassInnerOrbButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    orbSize: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    testTag: String? = null
) {
    val tokens = rememberGlassChromeTokens()
    val fill = if (active) tokens.activeFill else tokens.buttonFill
    val content = if (active) tokens.activeContent else tokens.buttonContent
    val border = if (active) tokens.activeBorder else tokens.buttonBorder
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = content),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
            .let { if (testTag != null) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = fill.copy(alpha = if (enabled) fill.alpha else fill.alpha * 0.45f),
            contentColor = content.copy(alpha = if (enabled) 1f else 0.42f),
            border = BorderStroke(0.9.dp, border),
            modifier = Modifier.size(orbSize)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Primary content card built on [OpticalGlassSurface] ([OpticalGlassPreset.VELLUM]) with [SquircleShape].
 * Scales corners gracefully (default 28.dp; use 24.dp for compact rows, 32.dp for hero cards).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    preset: OpticalGlassPreset = OpticalGlassPreset.VELLUM,
    accentTint: Color? = null,
    borderTint: Color? = null,
    backdrop: OpticalGlassBackdrop? = LocalPaperGlassBackdrop.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(cornerRadius) { SquircleShape(cornerRadius) }
    val tokens = rememberGlassChromeTokens()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glassCardScale"
    )

    OpticalGlassSurface(
        shape = shape,
        cornerRadius = cornerRadius,
        preset = preset,
        accentTint = accentTint,
        borderTint = borderTint,
        backdrop = backdrop,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        if (onClick != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = tokens.cardPrimaryInk),
                        role = Role.Button,
                        onClick = onClick
                    ),
                content = content
            )
        } else {
            content()
        }
    }
}

/**
 * Non-interactive translucent pill badge matching [BentoLiveItemPill].
 */
@Composable
fun GlassPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    highlighted: Boolean = false,
    tintColor: Color? = null
) {
    val tokens = rememberGlassChromeTokens()
    val bg = when {
        tintColor != null -> tintColor.copy(alpha = if (tokens.cardUseLightInk) 0.24f else 0.14f)
        highlighted -> tokens.activeFill
        else -> tokens.pillFill
    }
    val border = when {
        tintColor != null -> tintColor.copy(alpha = if (tokens.cardUseLightInk) 0.45f else 0.30f)
        highlighted -> tokens.activeBorder
        else -> tokens.pillBorder
    }
    val contentColor = when {
        highlighted -> tokens.activeContent
        else -> tokens.cardPrimaryInk
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(0.8.dp, border),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive translucent pill button / toggle chip with guaranteed >= 48.dp touch target,
 * soft 999.dp pill geometry, translucent fill, and hairline border.
 */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    selected: Boolean = false,
    emphasized: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    testTag: String? = null
) {
    val tokens = rememberGlassChromeTokens()
    val colorScheme = MaterialTheme.colorScheme
    val fill = when {
        emphasized -> colorScheme.primary.copy(alpha = if (enabled) 0.90f else 0.38f)
        selected -> tokens.activeFill
        else -> tokens.buttonFill
    }
    val contentColor = when {
        emphasized -> colorScheme.onPrimary.copy(alpha = if (enabled) 1f else 0.6f)
        selected -> tokens.activeContent
        else -> tokens.buttonContent.copy(alpha = if (enabled) 1f else 0.42f)
    }
    val borderColor = when {
        emphasized -> colorScheme.primary.copy(alpha = 0.50f)
        selected -> tokens.activeBorder
        else -> tokens.buttonBorder
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        color = fill,
        contentColor = contentColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { this.selected = selected }
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected || emphasized) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Optical liquid-glass search bar matching Home's locked [FloatingLiquidGlassSearchPill] look.
 */
@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearContentDescription: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null,
    clearTestTag: String? = null,
    backdrop: OpticalGlassBackdrop? = LocalPaperGlassBackdrop.current
) {
    val tokens = rememberGlassChromeTokens()
    val tuner = LocalGlassTunerState.current
    val searchSpec = tuner?.toSearchSpec(tokens.isDarkCanvas) ?: OpticalGlassSpec(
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
        isDarkGlass = tokens.isDarkCanvas,
        tintColorOverride = GlassTintTone.BLACK.color
    )

    OpticalGlassSurface(
        shape = RoundedCornerShape(999.dp),
        cornerRadius = 26.dp,
        preset = OpticalGlassPreset.CRYSTAL,
        backdrop = backdrop,
        specOverride = searchSpec,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = tokens.cardPrimaryInk,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = tokens.cardMutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = tokens.cardPrimaryInk,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(tokens.accentInk),
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (inputTestTag != null) it.testTag(inputTestTag) else it }
                )
            }
            if (query.isNotEmpty()) {
                GlassInnerOrbButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = clearContentDescription,
                    onClick = { onQueryChange("") },
                    orbSize = 34.dp,
                    iconSize = 16.dp,
                    testTag = clearTestTag
                )
            }
        }
    }
}
