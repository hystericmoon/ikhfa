package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.AppThemeMode
import com.example.data.PaletteCategory
import com.example.ui.home.contrastOf
import com.example.ui.localization.lString
import com.example.ui.room.RoomIcons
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
 * The eleven palettes as two-tone gems with their names, grouped under Deep and Soft. Each gem takes
 * both colours from its own palette, in the light or dark form that is showing. The chosen one has a
 * ring and a check.
 */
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
    // Wide enough for the longest word of a name at this text size.
    val cell = 76.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(modifier.fillMaxWidth().testTag("palette_gems")) {
        // Three to a row on a phone, not four: the groups of six and five then fill their rows evenly.
        val fit = (maxWidth / cell).toInt()
        val columns = if (fit >= 6) 6 else if (fit >= 3) 3 else 2
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PaletteCategory.entries.forEach { category ->
                val deep = category == PaletteCategory.DEEP
                Text(
                    lString(if (deep) R.string.palette_cat_deep else R.string.palette_cat_soft),
                    style = RoomType.Small,
                    color = colors.muted,
                    modifier = Modifier
                        .padding(top = if (deep) 0.dp else 10.dp)
                        .testTag(if (deep) "palette_cat_deep" else "palette_cat_soft")
                )
                AppColorPalette.byCategory(category).chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { palette ->
                            PaletteGem(palette, dark, palette == selectedPalette, Modifier.weight(1f)) {
                                onSelectPalette(palette)
                            }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteGem(
    palette: AppColorPalette,
    dark: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit
) {
    val scheme = resolveColorScheme(palette, dark)
    val first = scheme.primary
    val second = scheme.tertiaryContainer
    val colors = roomColors()
    val name = paletteDisplayName(palette)
    // A colour that hardly shows on the paper gets an edge, so the gem keeps its shape.
    val faint = contrastOf(first, colors.ground) < 3f || contrastOf(second, colors.ground) < 3f
    Column(
        modifier
            .clip(RoundedCornerShape(17.dp))
            .testTag("palette_opt_${palette.key}")
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = name }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(52.dp)) {
            Canvas(Modifier.matchParentSize()) {
                val side = 27.dp.toPx()
                drawGem(first, center, side)
                rotate(33f, center) {
                    clipRect(left = center.x) {
                        drawRoundRect(
                            second,
                            topLeft = Offset(center.x - side / 2, center.y - side / 2),
                            size = Size(side, side),
                            cornerRadius = CornerRadius(side * 0.16f)
                        )
                    }
                }
                if (faint) drawGem(colors.outline, center, side, stroke = 1.dp.toPx())
                if (selected) drawGem(colors.ink, center, side + 11.dp.toPx(), stroke = 3.dp.toPx())
            }
            if (selected) {
                Icon(
                    RoomIcons.Check,
                    null,
                    Modifier.align(Alignment.TopEnd).size(20.dp).background(colors.accent, CircleShape).padding(3.dp),
                    tint = colors.onAccent
                )
            }
        }
        // The cell already says the name.
        Text(
            name,
            style = RoomType.Small.copy(fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal),
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}
        )
    }
}
