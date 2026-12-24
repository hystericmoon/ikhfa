package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.AppThemeMode
import com.example.data.PaletteCategory
import com.example.ui.home.contrastOf
import com.example.ui.localization.lString
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.roomColors
import com.example.ui.theme.resolveColorScheme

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
 * The eleven palettes as two-tone gems, grouped under Deep and Soft. Each gem takes both colours
 * from its own palette, in the light or dark form that is showing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPalettePickerSection(
    selectedPalette: AppColorPalette,
    themeMode: AppThemeMode,
    onSelectPalette: (AppColorPalette) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = roomColors()
    Column(modifier.fillMaxWidth().selectableGroup().testTag("palette_gems")) {
        PaletteCategory.entries.forEach { category ->
            val deep = category == PaletteCategory.DEEP
            Text(
                lString(if (deep) R.string.palette_cat_deep else R.string.palette_cat_soft),
                style = RoomType.Small,
                color = colors.muted,
                modifier = Modifier
                    .padding(top = if (deep) 0.dp else 10.dp, bottom = 2.dp)
                    .testTag(if (deep) "palette_cat_deep" else "palette_cat_soft")
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppColorPalette.byCategory(category).forEach { palette ->
                    PaletteGem(palette, dark, palette == selectedPalette) { onSelectPalette(palette) }
                }
            }
        }
    }
}

@Composable
private fun PaletteGem(palette: AppColorPalette, dark: Boolean, selected: Boolean, onSelect: () -> Unit) {
    val scheme = resolveColorScheme(palette, dark)
    val first = scheme.primary
    val second = scheme.tertiaryContainer
    val colors = roomColors()
    val name = paletteDisplayName(palette)
    // A colour that hardly shows on the paper gets an edge, so the gem keeps its shape.
    val faint = contrastOf(first, colors.ground) < 3f || contrastOf(second, colors.ground) < 3f
    Canvas(
        Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(17.dp))
            .testTag("palette_opt_${palette.key}")
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = name }
    ) {
        val side = 27.dp.toPx()
        drawGem(first, center, side)
        rotate(33f, center) {
            clipRect(left = center.x) {
                drawRoundRect(
                    second,
                    topLeft = androidx.compose.ui.geometry.Offset(center.x - side / 2, center.y - side / 2),
                    size = androidx.compose.ui.geometry.Size(side, side),
                    cornerRadius = CornerRadius(side * 0.16f)
                )
            }
        }
        if (faint) drawGem(colors.outline, center, side, stroke = 1.dp.toPx())
        if (selected) drawGem(colors.ink, center, side + 11.dp.toPx(), stroke = 3.dp.toPx())
    }
}
