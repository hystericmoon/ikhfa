package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.AppThemeMode
import com.example.data.PaletteCategory
import com.example.ui.localization.lString
import com.example.ui.theme.swatch603010

@Composable
fun paletteDisplayName(palette: AppColorPalette): String = when (palette) {
    AppColorPalette.PAPER -> lString(R.string.palette_paper)
    AppColorPalette.SEPIA -> lString(R.string.palette_sepia)
    AppColorPalette.SAGE -> lString(R.string.palette_sage)
    AppColorPalette.PURE -> lString(R.string.palette_pure)
    AppColorPalette.MIDNIGHT -> lString(R.string.palette_midnight)
    AppColorPalette.OBSIDIAN_GOLD -> lString(R.string.palette_obsidian_gold)
    AppColorPalette.CEDAR_FOREST -> lString(R.string.palette_cedar_forest)
    AppColorPalette.ATLAS_NAVY -> lString(R.string.palette_atlas_navy)
    AppColorPalette.DESERT_SLATE -> lString(R.string.palette_desert_slate)
    AppColorPalette.ROYAL_TEAL -> lString(R.string.palette_royal_teal)
    AppColorPalette.ROSE_QUARTZ -> lString(R.string.palette_rose_quartz)
    AppColorPalette.LAVENDER_MIST -> lString(R.string.palette_lavender_mist)
    AppColorPalette.PEACH_BLOSSOM -> lString(R.string.palette_peach_blossom)
    AppColorPalette.JADE_PEARL -> lString(R.string.palette_jade_pearl)
    AppColorPalette.SAKURA_CREAM -> lString(R.string.palette_sakura_cream)
}

/**
 * Reusable 60:30:10 Color Palette Gallery organized by Masculine (5), Feminine (5),
 * and Classic (5) categories. Every swatch dynamically previews the current Light or Dark
 * mode using a proportional 60% / 30% / 10% tri-band color bar.
 */
@Composable
fun ColorPalettePickerSection(
    selectedPalette: AppColorPalette,
    themeMode: AppThemeMode,
    onSelectPalette: (AppColorPalette) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkPreview = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var activeCategory by rememberSaveable { mutableStateOf(selectedPalette.category) }
    LaunchedEffect(selectedPalette) {
        activeCategory = selectedPalette.category
    }

    val categoryOptions = listOf(
        ExpressiveToggleOption(
            value = PaletteCategory.MASCULINE,
            label = lString(R.string.palette_cat_masculine),
            testTag = "palette_cat_masculine"
        ),
        ExpressiveToggleOption(
            value = PaletteCategory.FEMININE,
            label = lString(R.string.palette_cat_feminine),
            testTag = "palette_cat_feminine"
        ),
        ExpressiveToggleOption(
            value = PaletteCategory.CLASSIC,
            label = lString(R.string.palette_cat_classic),
            testTag = "palette_cat_classic"
        )
    )

    Column(modifier = modifier.fillMaxWidth()) {
        ExpressiveConnectedToggleGroup(
            options = categoryOptions,
            selected = activeCategory,
            onSelect = { activeCategory = it }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = lString(R.string.palette_rule_603010_caption),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        val palettes = AppColorPalette.byCategory(activeCategory)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            palettes.chunked(2).forEach { rowPalettes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPalettes.forEach { palette ->
                        Palette603010Card(
                            palette = palette,
                            label = paletteDisplayName(palette),
                            isDarkPreview = isDarkPreview,
                            selected = selectedPalette == palette,
                            onClick = { onSelectPalette(palette) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowPalettes.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Palette603010Card(
    palette: AppColorPalette,
    label: String,
    isDarkPreview: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatch = palette.swatch603010(isDarkPreview)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("palette_opt_${palette.key}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Visual 60% / 30% / 10% proportional color bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(6.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight()
                        .background(swatch.dominant60)
                )
                Box(
                    modifier = Modifier
                        .weight(0.30f)
                        .fillMaxHeight()
                        .background(swatch.secondary30)
                )
                Box(
                    modifier = Modifier
                        .weight(0.10f)
                        .fillMaxHeight()
                        .background(swatch.accent10)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(swatch.accent10)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}
