package com.example.ui.components.display

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArabicFontOption
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.room.LocalRoomColors
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomSlider
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.roomColors

/** RoomIcons has no minus. */
private val MinusIcon: ImageVector = ImageVector.Builder("Minus", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(androidx.compose.ui.graphics.Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
        moveTo(5f, 12f)
        lineTo(19f, 12f)
    }
}.build()

/** One group of options: a card of glass, its parts spaced by [spacing]. */
@Composable
internal fun OptionCard(title: String? = null, spacing: Dp = 0.dp, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            if (title != null) {
                Text(title, style = RoomType.Heading, color = roomColors().ink, modifier = Modifier.semantics { heading() })
            }
            content()
        }
    }
}

/** A named value with minus, a slider and plus. */
@Composable
internal fun Stepper(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onSlide: (Float) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusLabel: String,
    plusLabel: String,
    tag: String,
    modifier: Modifier = Modifier,
    minusTag: String = "${tag}_minus",
    plusTag: String = "${tag}_plus",
    steps: Int = 0,
    enabled: Boolean = true
) {
    val colors = roomColors()
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(label, style = RoomType.Heading, color = colors.ink, modifier = Modifier.weight(1f).clearAndSetSemantics {})
            Text(valueText, style = RoomType.Heading, color = if (enabled) colors.ink else colors.muted, modifier = Modifier.testTag("${tag}_value"))
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RoomIconButton(MinusIcon, minusLabel, onMinus, Modifier.testTag(minusTag), enabled = enabled && value > range.start)
            RoomSlider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onSlide,
                label = label,
                valueRange = range,
                steps = steps,
                valueText = valueText,
                enabled = enabled,
                modifier = Modifier.weight(1f).testTag(tag)
            )
            RoomIconButton(RoomIcons.Add, plusLabel, onPlus, Modifier.testTag(plusTag), enabled = enabled && value < range.endInclusive)
        }
    }
}

/** One of a set: an outlined gem that fills, and the chosen row raised on its own glass and outlined. */
@Composable
internal fun RadioRow(
    selected: Boolean,
    onSelect: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = roomColors()
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (selected) Modifier.glass(GlassRole.THUMB, 20.dp).border(2.dp, colors.accent, shape)
                else Modifier
            )
            .clip(shape)
            .testTag(tag)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(Modifier.padding(top = 3.dp).size(20.dp)) {
            if (selected) drawGem(colors.accent, center, size.minDimension)
            else drawGem(colors.outline, center, size.minDimension, stroke = 1.8.dp.toPx())
        }
        // The raised glass is only measured for the ink, so quiet text takes it too.
        CompositionLocalProvider(LocalRoomColors provides if (selected) colors.copy(muted = colors.ink) else colors) {
            Column(Modifier.weight(1f), content = content)
        }
    }
}

/** A decorative line of Quran text in [font], right to left, not read out. */
@Composable
internal fun Specimen(text: AnnotatedString, font: ArabicFontOption, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            fontFamily = resolveArabicFontFamily(font),
            fontSize = 26.sp,
            lineHeight = 48.sp,
            style = RoomType.Body.copy(fontFamily = resolveArabicFontFamily(font), localeList = LocaleList("ar")),
            color = roomColors().ink,
            textAlign = TextAlign.Start,
            // Tall marks rise above the line, so keep clear of the words over it.
            modifier = modifier.padding(top = 6.dp).fillMaxWidth().clearAndSetSemantics {}
        )
    }
}
