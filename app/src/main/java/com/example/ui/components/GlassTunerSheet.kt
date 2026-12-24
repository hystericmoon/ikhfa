package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.AppThemeMode
import com.example.data.PaletteCategory
import com.example.ui.localization.lString
import com.example.ui.theme.resolveColorScheme

/**
 * Clean final Appearance sheet (zero raw parameters):
 * - Subtheme: `Glass` | `Frosted Glass` (darkFrosted on Dark theme, whiteFrosted on Light theme)
 * - Theme: `System` | `Light` | `Dark`
 * - Editorial color palette swatches (Masculine & Feminine)
 */
@Composable
fun GlassTunerPanel(
    tuner: GlassTunerState,
    themeMode: AppThemeMode,
    colorPalette: AppColorPalette,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorPaletteChange: (AppColorPalette) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkBg = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val closeCd = lString(R.string.appearance_sheet_close_cd)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(SquircleShape(28.dp))
            .background(Color(0xF0121417))
            .border(1.dp, Color.White.copy(alpha = 0.16f), SquircleShape(28.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = lString(R.string.appearance_sheet_title),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = closeCd,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Subtheme: Glass | Frosted Glass (automatically uses darkFrosted or whiteFrosted per theme)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassLookPreset.entries.forEach { preset ->
                val active = tuner.activeLookPreset == preset
                val swatchBrush = when (preset) {
                    GlassLookPreset.GLASS -> Brush.linearGradient(
                        if (active) listOf(Color(0x30141619), Color(0x0E141619))
                        else listOf(Color(0x55FFFFFF), Color(0x16FFFFFF))
                    )
                    GlassLookPreset.FROSTED_GLASS -> {
                        if (isDarkBg) {
                            Brush.linearGradient(listOf(Color(0xFF2B2E33), Color(0xFF0E1014)))
                        } else {
                            Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE5E1DC)))
                        }
                    }
                }
                val swatchBorder = when {
                    preset == GlassLookPreset.GLASS && active -> Color(0xFF141619).copy(alpha = 0.42f)
                    preset == GlassLookPreset.GLASS -> Color.White.copy(alpha = 0.78f)
                    active -> Color.Black.copy(alpha = 0.22f)
                    else -> Color.White.copy(alpha = 0.35f)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SquircleShape(14.dp))
                        .background(if (active) Color.White else Color.White.copy(alpha = 0.10f))
                        .border(
                            width = 1.dp,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.14f),
                            shape = SquircleShape(14.dp)
                        )
                        .clickable { tuner.applyLookPreset(preset) }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatchBrush)
                            .border(1.1.dp, swatchBorder, CircleShape)
                    )
                    Text(
                        text = lString(
                            when (preset) {
                                GlassLookPreset.GLASS -> R.string.glass_look_glass
                                GlassLookPreset.FROSTED_GLASS -> R.string.glass_look_frosted
                            }
                        ),
                        color = if (active) Color(0xFF141619) else Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Theme Mode: System | Light | Dark
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                AppThemeMode.SYSTEM to lString(R.string.theme_system),
                AppThemeMode.LIGHT to lString(R.string.theme_light),
                AppThemeMode.DARK to lString(R.string.theme_dark)
            ).forEach { (mode, label) ->
                val active = themeMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color.White else Color.Transparent)
                        .clickable { onThemeModeChange(mode) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) Color(0xFF141619) else Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Editorial Color Palettes (Masculine & Feminine)
        PaletteCategory.entries.forEach { category ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppColorPalette.byCategory(category).forEach { palette ->
                    val active = colorPalette == palette
                    val swatchColor = resolveColorScheme(palette, isDarkBg).primary
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color.White else Color.White.copy(alpha = 0.12f))
                            .clickable { onColorPaletteChange(palette) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = 1.dp,
                                    color = if (active) Color.Black.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                        )
                        Text(
                            text = paletteDisplayName(palette),
                            color = if (active) Color(0xFF141619) else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
