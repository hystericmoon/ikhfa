package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.localization.lString
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Represents one contextual destination inside a hub's dynamic bottom dock or tablet NavigationRail.
 */
data class DockDestination(
    val id: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

enum class MemorizationHubTab { TODAY, PLANS, WEAK_SPOTS, MASTERY_MAP }
enum class PracticeHubTab { RECITE_STUDIO, COMMUTE_MODE, SALAH_PREP }
enum class HadithHubTab { LIBRARY, SAVED, TOPICS }
enum class SettingsHubTab { STYLE_PROFILES, RECITATION, OFFLINE_AUDIO, SYSTEM }

/**
 * Floating liquid-glass contextual bottom dock (Material 3 Expressive) used inside inner hubs on `< 600.dp`.
 */
@Composable
fun FloatingLiquidGlassBottomDock(
    destinations: List<DockDestination>,
    selectedId: String,
    hazeState: HazeState,
    onSelect: (DockDestination) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: OpticalGlassBackdrop? = LocalContentGlassBackdrop.current
) {
    if (destinations.isEmpty()) return

    val colorScheme = MaterialTheme.colorScheme
    val dockShape = RoundedCornerShape(999.dp)
    // Lists scroll under the dock: the calm reading glass keeps its labels legible.
    val tuner = LocalGlassTunerState.current ?: remember { GlassTunerState() }
    val dockSpec = tuner.toReaderChromeSpec(
        isDarkSurface = colorScheme.surface.luminance() < 0.5f,
        chromeColor = colorScheme.surfaceContainerLow
    ).copy(elevationDp = 6.dp, borderWidthDp = 1.dp, borderAlpha = tuner.borderAlpha)

    OpticalGlassSurface(
        shape = dockShape,
        cornerRadius = 32.dp,
        preset = OpticalGlassPreset.CRYSTAL,
        backdrop = backdrop,
        hazeState = hazeState,
        specOverride = dockSpec,
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .testTag("floating_bottom_nav_dock")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val isSelected = dest.id == selectedId
                val label = lString(dest.labelRes)
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.primaryContainer else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockPillColor"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockContentColor"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.06f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "dockIconScale"
                )

                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = colorScheme.primary),
                            role = Role.Tab,
                            onClick = { onSelect(dest) }
                        )
                        .semantics {
                            selected = isSelected
                            contentDescription = label
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag(dest.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tablet (`>= 600.dp`) side NavigationRail mirroring the active hub's contextual destinations.
 */
@Composable
fun ContextualNavigationRail(
    destinations: List<DockDestination>,
    selectedId: String,
    onSelect: (DockDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    if (destinations.isEmpty()) return

    val colorScheme = MaterialTheme.colorScheme
    NavigationRail(
        modifier = modifier
            .fillMaxHeight()
            .testTag("contextual_navigation_rail"),
        containerColor = colorScheme.surfaceContainerLow
    ) {
        Spacer(modifier = Modifier.weight(1f))
        destinations.forEach { dest ->
            val isSelected = dest.id == selectedId
            val label = lString(dest.labelRes)
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelect(dest) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = label
                    )
                },
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = colorScheme.onPrimaryContainer,
                    selectedTextColor = colorScheme.onPrimaryContainer,
                    indicatorColor = colorScheme.primaryContainer,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(dest.testTag)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

/**
 * Bottom-docked floating liquid-glass Search pill on the Bento Home screen.
 * Keeps Home strictly tab-free while providing instant thumb-zone universal search & filter access.
 */
@Composable
fun FloatingLiquidGlassSearchPill(
    hazeState: HazeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: OpticalGlassBackdrop? = LocalContentGlassBackdrop.current,
    applyBottomPadding: Boolean = true
) {
    val colorScheme = MaterialTheme.colorScheme
    val inkColors = rememberIkhfaInkColors(colorScheme)
    val tuner = LocalGlassTunerState.current
    val searchSpec = tuner?.toSearchSpec(inkColors.isDark) ?: OpticalGlassSpec(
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
        isDarkGlass = inkColors.isDark,
        tintColorOverride = GlassTintTone.BLACK.color
    )
    val searchUseLightInk = when {
        searchSpec.tintColorOverride == GlassTintTone.WHITE.color && searchSpec.tintAlpha >= 0.42f -> false
        searchSpec.tintColorOverride == GlassTintTone.BLACK.color && searchSpec.tintAlpha >= 0.42f -> true
        else -> inkColors.isDark
    }
    val searchPrimaryInk = if (searchUseLightInk) Color.White else Color(0xFF141619)
    val searchMutedInk = if (searchUseLightInk) Color.White.copy(alpha = 0.78f) else Color(0xFF141619).copy(alpha = 0.68f)
    val filterBgColor = if (searchUseLightInk) {
        Color.Black.copy(alpha = 0.30f)
    } else {
        androidx.compose.ui.graphics.lerp(Color.Black, colorScheme.primary, 0.25f).copy(alpha = 0.14f)
    }
    val filterContentColor = if (searchUseLightInk) Color.White else Color(0xFF141619)
    val pillShape = RoundedCornerShape(999.dp)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "homeSearchPillScale"
    )
    val searchCd = lString(R.string.home_search_pill_cd)

    OpticalGlassSurface(
        shape = pillShape,
        cornerRadius = 28.dp,
        preset = OpticalGlassPreset.CRYSTAL,
        backdrop = backdrop,
        hazeState = hazeState,
        specOverride = searchSpec,
        modifier = modifier
            .then(
                if (applyBottomPadding) {
                    Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                } else {
                    Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                }
            )
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("home_floating_search_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = colorScheme.primary),
                    role = Role.Button,
                    onClick = onClick
                )
                .semantics {
                    contentDescription = searchCd
                }
                .heightIn(min = 56.dp)
                .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = searchPrimaryInk,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = lString(R.string.home_search_pill_placeholder),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = searchMutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = filterBgColor,
                contentColor = filterContentColor
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = lString(R.string.home_search_pill_filter),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
