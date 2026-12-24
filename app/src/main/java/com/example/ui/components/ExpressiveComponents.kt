package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class ExpressiveToggleOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val testTag: String? = null
)

/**
 * Material 3 Expressive Connected Button Group using [ToggleButton] and
 * [ButtonGroupDefaults] morphing connected shapes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ExpressiveConnectedToggleGroup(
    options: List<ExpressiveToggleOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, opt ->
            val isChecked = opt.value == selected
            val shapes = when {
                options.size == 1 -> ToggleButtonDefaults.shapes()
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val tokens = rememberGlassChromeTokens()
            ToggleButton(
                checked = isChecked,
                onCheckedChange = { onSelect(opt.value) },
                shapes = shapes,
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = tokens.buttonFill,
                    contentColor = tokens.cardMutedInk,
                    checkedContainerColor = tokens.activeFill,
                    checkedContentColor = tokens.activeContent
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .semantics { role = Role.RadioButton }
                    .let { base -> if (opt.testTag != null) base.testTag(opt.testTag) else base }
            ) {
                if (opt.icon != null) {
                    Icon(
                        imageVector = opt.icon,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = opt.label,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

/**
 * Material 3 Expressive morphing [ContainedLoadingIndicator] with optional caption.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingBox(
    caption: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberGlassChromeTokens()
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ContainedLoadingIndicator()
            if (!caption.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.mutedInk
                )
            }
        }
    }
}

/**
 * Material 3 Expressive animated [LinearWavyProgressIndicator].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveWavyLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = rememberGlassChromeTokens().cardHairlineInk
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "expressive_wavy_linear"
    )
    LinearWavyProgressIndicator(
        progress = { animated },
        color = color,
        trackColor = trackColor,
        modifier = modifier,
        stopSize = 0.dp
    )
}

/**
 * Material 3 Expressive animated [CircularWavyProgressIndicator].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveWavyCircularProgress(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = rememberGlassChromeTokens().cardHairlineInk
) {
    if (progress == null) {
        CircularWavyProgressIndicator(
            color = color,
            trackColor = trackColor,
            modifier = modifier
        )
    } else {
        val animated by animateFloatAsState(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
            label = "expressive_wavy_circular"
        )
        CircularWavyProgressIndicator(
            progress = { animated },
            color = color,
            trackColor = trackColor,
            modifier = modifier
        )
    }
}

/**
 * Palette-coherent translucent FilterChip colors harmonized with Ikhfa's optical glass system.
 */
@Composable
fun ikhfaFilterChipColors(): SelectableChipColors {
    val tokens = rememberGlassChromeTokens()
    return FilterChipDefaults.filterChipColors(
        containerColor = tokens.pillFill,
        labelColor = tokens.cardPrimaryInk,
        iconColor = tokens.cardMutedInk,
        selectedContainerColor = tokens.activeFill,
        selectedLabelColor = tokens.activeContent,
        selectedLeadingIconColor = tokens.activeContent,
        selectedTrailingIconColor = tokens.activeContent
    )
}

