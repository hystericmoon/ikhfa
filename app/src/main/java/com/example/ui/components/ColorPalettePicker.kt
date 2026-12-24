package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.AppThemeMode
import com.example.data.PaletteCategory
import com.example.ui.localization.lString
import com.example.ui.theme.resolveColorScheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun paletteDisplayName(palette: AppColorPalette): String = when (palette) {
    AppColorPalette.IKHFA_INDIGO -> lString(R.string.palette_ikhfa_indigo)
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
 * Swipeable lo-fi app wireframe gallery for Deep (6) and Soft (5) 60:30:10 palettes.
 * Each card previews how the Reader screen itself looks in Light or Dark mode.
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
            value = PaletteCategory.DEEP,
            label = lString(R.string.palette_cat_deep),
            testTag = "palette_cat_deep",
            icon = Icons.Filled.Check.takeIf { activeCategory == PaletteCategory.DEEP }
        ),
        ExpressiveToggleOption(
            value = PaletteCategory.SOFT,
            label = lString(R.string.palette_cat_soft),
            testTag = "palette_cat_soft",
            icon = Icons.Filled.Check.takeIf { activeCategory == PaletteCategory.SOFT }
        )
    )

    Column(modifier = modifier.fillMaxWidth()) {
        ExpressiveConnectedToggleGroup(
            options = categoryOptions,
            selected = activeCategory,
            onSelect = { category ->
                activeCategory = category
                if (selectedPalette.category != category) {
                    onSelectPalette(AppColorPalette.byCategory(category).first())
                }
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = lString(R.string.palette_swipe_caption),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        val palettes = AppColorPalette.byCategory(activeCategory)
        val coroutineScope = rememberCoroutineScope()

        key(activeCategory) {
            val initialIdx = palettes.indexOf(selectedPalette).coerceAtLeast(0)
            val pagerState = rememberPagerState(
                initialPage = initialIdx,
                pageCount = { palettes.size }
            )

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage }
                    .distinctUntilChanged()
                    .collect { page ->
                        val palette = palettes.getOrNull(page)
                        if (palette != null && palette != selectedPalette) {
                            onSelectPalette(palette)
                        }
                    }
            }

            LaunchedEffect(selectedPalette) {
                val targetIdx = palettes.indexOf(selectedPalette)
                if (targetIdx >= 0 && targetIdx != pagerState.currentPage && !pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage(targetIdx)
                }
            }

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 44.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("palette_wireframe_pager")
            ) { page ->
                val palette = palettes[page]
                val scheme = resolveColorScheme(palette, isDarkPreview)
                WireframeAppPreviewCard(
                    palette = palette,
                    label = paletteDisplayName(palette),
                    scheme = scheme,
                    selected = selectedPalette == palette,
                    onClick = {
                        onSelectPalette(palette)
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(page)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                palettes.forEachIndexed { idx, _ ->
                    val isCurrent = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (isCurrent) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrent) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun WireframeAppPreviewCard(
    palette: AppColorPalette,
    label: String,
    scheme: ColorScheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = scheme.background,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) scheme.primary else scheme.outlineVariant
        ),
        tonalElevation = if (selected) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("palette_opt_${palette.key}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Lo-Fi Top App Bar (Back + 3 utility dots: Page View, Display, Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WireBar(widthFraction = 0.08f, height = 5.dp, color = scheme.onSurface.copy(alpha = 0.7f))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    WireDot(size = 6.dp, color = scheme.primary)
                    WireDot(size = 6.dp, color = scheme.onSurfaceVariant.copy(alpha = 0.55f))
                    WireDot(size = 6.dp, color = scheme.onSurfaceVariant.copy(alpha = 0.55f))
                }
            }

            // Lo-Fi Surah Header Banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(scheme.surfaceContainerLow)
                        .border(0.75.dp, scheme.outlineVariant, RoundedCornerShape(4.dp))
                )
                WireBar(widthFraction = 0.38f, height = 10.dp, color = scheme.onSurface.copy(alpha = 0.88f))
                WireBar(widthFraction = 0.52f, height = 5.dp, color = scheme.onSurfaceVariant.copy(alpha = 0.65f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirePill(width = 44.dp, bg = scheme.surfaceContainerLow, dot = scheme.primary, border = scheme.outlineVariant)
                    WirePill(width = 52.dp, bg = scheme.tertiaryContainer, dot = scheme.tertiary, border = scheme.tertiary.copy(alpha = 0.35f))
                }
            }

            // Lo-Fi Ayah Surface Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = scheme.surfaceContainerLowest,
                border = BorderStroke(0.75.dp, scheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(scheme.primaryContainer)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(scheme.tertiaryContainer)
                            )
                            WireDot(size = 6.dp, color = scheme.primary)
                        }
                    }
                    // RTL Arabic wireframe lines
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        WireBar(widthFraction = 0.86f, height = 7.dp, color = scheme.onSurface.copy(alpha = 0.85f))
                        WireBar(widthFraction = 0.55f, height = 7.dp, color = scheme.onSurface.copy(alpha = 0.85f))
                    }
                    // Translation wireframe line
                    WireBar(widthFraction = 0.72f, height = 4.dp, color = scheme.onSurfaceVariant.copy(alpha = 0.55f))
                }
            }

            // Lo-Fi Floating Glass Dock (Listen · Recite · Commute)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = scheme.surfaceContainerHigh,
                    border = BorderStroke(0.75.dp, scheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WireDot(size = 8.dp, color = scheme.onSurface.copy(alpha = 0.75f))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(scheme.primary)
                        )
                        WireDot(size = 8.dp, color = scheme.onSurface.copy(alpha = 0.75f))
                    }
                }
            }

            // Palette Title + 60:30:10 Signature Dots + Selected Checkmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(scheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    WireDot(size = 9.dp, color = scheme.surfaceContainerLow, border = scheme.outlineVariant)
                    WireDot(size = 9.dp, color = scheme.primary)
                    WireDot(size = 9.dp, color = scheme.tertiary)
                }
            }
        }
    }
}

@Composable
private fun WireBar(widthFraction: Float, height: androidx.compose.ui.unit.Dp, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(color)
    )
}

@Composable
private fun WireDot(size: androidx.compose.ui.unit.Dp, color: Color, border: Color? = null) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .then(if (border != null) Modifier.border(0.75.dp, border, CircleShape) else Modifier)
    )
}

@Composable
private fun WirePill(width: androidx.compose.ui.unit.Dp, bg: Color, dot: Color, border: Color) {
    Row(
        modifier = Modifier
            .width(width)
            .height(12.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.75.dp, border, CircleShape)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        WireDot(size = 5.dp, color = dot)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(dot.copy(alpha = 0.65f))
        )
    }
}
