package com.example.ui.components.display

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AyahNumberStyle
import com.example.data.MushafDisplayStyle
import com.example.data.ReaderPreferences
import com.example.data.ReadingSurfacePreset
import com.example.ui.localization.lString
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.theme.ReadingSurfaceColors
import com.example.ui.theme.readingSurfaceColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val SURFACES = listOf(
    ReadingSurfacePreset.APP_THEME to R.string.display_surface_app,
    ReadingSurfacePreset.WARM_MUSHAF_IVORY to R.string.display_surface_ivory,
    ReadingSurfacePreset.AGED_PARCHMENT to R.string.display_surface_parchment,
    ReadingSurfacePreset.TRUE_BLACK_OLED to R.string.display_surface_black
)

@Composable
internal fun PageTab(
    preferences: ReaderPreferences,
    onReadingSurfaceChange: (ReadingSurfacePreset) -> Unit,
    onMushafDisplayStyleChange: (MushafDisplayStyle) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onWordSpacingChange: (Float) -> Unit,
    onAyahNumberStyleChange: (AyahNumberStyle) -> Unit
) {
    val colors = roomColors()
    val scheme = MaterialTheme.colorScheme
    OptionCard(lString(R.string.display_surface_heading)) {
        Text(lString(R.string.display_surface_note), style = RoomType.Small, color = roomColors().muted)
        val columns = if (LocalConfiguration.current.screenWidthDp >= 600) 4 else 2
        Column(
            Modifier.fillMaxWidth().padding(top = 12.dp).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SURFACES.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (preset, label) ->
                        SurfacePage(
                            colors = readingSurfaceColors(preset, scheme),
                            label = lString(label),
                            selected = preferences.readingSurface == preset,
                            onSelect = { onReadingSurfaceChange(preset) },
                            tag = "surface_preset_${preset.key}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

    }

    OptionCard {
        RoomSwitchRow(
            title = lString(R.string.display_15_line),
            supporting = lString(R.string.display_15_line_note),
            checked = preferences.mushafDisplayStyle == MushafDisplayStyle.FIXED_15_LINE,
            onCheckedChange = { fixed ->
                onMushafDisplayStyleChange(if (fixed) MushafDisplayStyle.FIXED_15_LINE else MushafDisplayStyle.FLOW)
            },
            modifier = Modifier.testTag("sheet_mushaf_15line_switch")
        )
    }

    val height = preferences.arabicLineHeightMultiplier
    fun snapHeight(v: Float) = (v * 20f).roundToInt() / 20f
    val heightRange = ReaderPreferences.MIN_LINE_HEIGHT..ReaderPreferences.MAX_LINE_HEIGHT
    OptionCard(spacing = 18.dp) {
        Stepper(
            label = lString(R.string.display_line_height),
            valueText = lString(R.string.display_line_height_value, height),
            value = height,
            range = heightRange,
            onSlide = { onLineHeightChange(snapHeight(it)) },
            onMinus = { onLineHeightChange(snapHeight(height - 0.05f).coerceIn(heightRange)) },
            onPlus = { onLineHeightChange(snapHeight(height + 0.05f).coerceIn(heightRange)) },
            minusLabel = lString(R.string.display_line_height_less),
            plusLabel = lString(R.string.display_line_height_more),
            tag = "line_height_slider"
        )

        val spacing = preferences.wordSpacingDp
        val spacingRange = ReaderPreferences.MIN_WORD_SPACING_DP..ReaderPreferences.MAX_WORD_SPACING_DP
        Stepper(
            label = lString(R.string.display_word_spacing),
            valueText = lString(R.string.display_word_spacing_value, spacing.roundToInt()),
            value = spacing,
            range = spacingRange,
            onSlide = { onWordSpacingChange(it.roundToInt().toFloat()) },
            onMinus = { onWordSpacingChange((ceil(spacing) - 1f).coerceIn(spacingRange)) },
            onPlus = { onWordSpacingChange((floor(spacing) + 1f).coerceIn(spacingRange)) },
            minusLabel = lString(R.string.display_word_spacing_less),
            plusLabel = lString(R.string.display_word_spacing_more),
            tag = "word_spacing_slider"
        )
    }

    OptionCard(lString(R.string.display_number_heading), spacing = 8.dp) {
        val styles = listOf(AyahNumberStyle.ARABIC_INDIC, AyahNumberStyle.WESTERN)
        RoomChoice(
            options = listOf(lString(R.string.ayah_num_arabic_indic), lString(R.string.ayah_num_western)),
            selected = styles.indexOf(preferences.ayahNumberStyle),
            onSelect = { onAyahNumberStyleChange(styles[it]) },
            testTags = listOf("ayah_num_arabic_indic", "ayah_num_western")
        )
    }
}

/** A small drawn page in the surface's own colours. */
@Composable
private fun SurfacePage(
    colors: ReadingSurfaceColors,
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val room = roomColors()
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .testTag(tag)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .widthIn(max = 180.dp)
                .fillMaxWidth()
                .aspectRatio(1.25f)
                .clip(shape)
                .background(colors.canvasBackground)
                .border(if (selected) 3.dp else 1.5.dp, if (selected) room.accent else room.outline, shape)
                .padding(14.dp)
        ) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1.4f).align(Alignment.Center)) {
                val bar = size.height * 0.09f
                drawRoundRect(
                    colors.ornamentAccent,
                    Offset(0f, 0f),
                    Size(size.width, size.height * 0.24f),
                    CornerRadius(bar),
                    style = Stroke(2.dp.toPx())
                )
                listOf(1f, 0.86f, 0.94f, 0.6f).forEachIndexed { i, part ->
                    val y = size.height * (0.36f + i * 0.17f)
                    drawRoundRect(
                        colors.primaryInk,
                        Offset(size.width * (1f - part), y),
                        Size(size.width * part, bar),
                        CornerRadius(bar / 2)
                    )
                }
            }
        }
        Row(
            Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) Icon(RoomIcons.Check, null, Modifier.size(18.dp), tint = room.accent)
            Text(
                label,
                style = if (selected) RoomType.Button else RoomType.Body,
                color = room.ink,
                textAlign = TextAlign.Center
            )
        }
    }
}
