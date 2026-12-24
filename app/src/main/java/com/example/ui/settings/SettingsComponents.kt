package com.example.ui.settings

import com.example.ui.components.rememberQuranDrawText
import com.example.data.ScriptStyle
import com.example.data.ArabicFontOption
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConcealmentStyle
import com.example.data.HideMode
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.theme.recitationStatusColors

@Composable
internal fun SettingsCategoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    badgeText: String? = null
) {
    val tokens = rememberGlassChromeTokens()
    GlassCard(
        cornerRadius = 26.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = tokens.activeFill,
                border = BorderStroke(0.9.dp, tokens.activeBorder),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tokens.accentInk,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                FlowRow(
                    itemVerticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.cardPrimaryInk
                    )
                    if (!badgeText.isNullOrBlank()) {
                        GlassPillBadge(
                            text = badgeText,
                            highlighted = true
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.cardMutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = tokens.cardMutedInk,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    GlassCard(
        cornerRadius = 28.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.cardPrimaryInk
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
internal fun SettingsSliderItem(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    caption: String? = null
) {
    val tokens = rememberGlassChromeTokens()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = tokens.cardPrimaryInk
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.accentInk
            )
        }
        if (!caption.isNullOrBlank()) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.cardMutedInk
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private enum class MiniTokenVisual {
    VISIBLE,
    CORRECT,
    HIDDEN,
    FIRST_LETTER,
    DIMMED
}

@Composable
internal fun HideModeVisualOptionCard(
    mode: HideMode,
    concealmentStyle: ConcealmentStyle,
    arabicFontFamily: FontFamily,
    arabicFontOption: ArabicFontOption,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    val sampleWords = listOf(
        "بِسْمِ" to "ب…",
        "ٱللَّهِ" to "ا…",
        "ٱلرَّحْمَٰنِ" to "ا…",
        "ٱلرَّحِيمِ" to "ا…"
    )
    val states = when (mode) {
        HideMode.SHOW_ALL -> listOf(
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.VISIBLE
        )
        HideMode.HIDE_UPCOMING -> listOf(
            MiniTokenVisual.CORRECT,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN
        )
        HideMode.HIDE_WHOLE_AYAH -> listOf(
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN
        )
        HideMode.FIRST_LETTER_ONLY -> listOf(
            MiniTokenVisual.FIRST_LETTER,
            MiniTokenVisual.FIRST_LETTER,
            MiniTokenVisual.FIRST_LETTER,
            MiniTokenVisual.FIRST_LETTER
        )
        HideMode.SMART_FADE -> listOf(
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.VISIBLE,
            MiniTokenVisual.HIDDEN
        )
        HideMode.TRANSITION_DRILL -> listOf(
            MiniTokenVisual.DIMMED,
            MiniTokenVisual.DIMMED,
            MiniTokenVisual.HIDDEN,
            MiniTokenVisual.HIDDEN
        )
    }

    Surface(
        onClick = onClick,
        shape = SquircleShape(20.dp),
        color = if (selected) tokens.activeFill else tokens.pillFill,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 0.9.dp,
            color = if (selected) tokens.activeBorder else tokens.pillBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hide_mode_opt_${mode.key}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SelectionIndicatorDot(selected = selected)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.cardPrimaryInk
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.cardMutedInk
                    )
                }
            }

            Surface(
                shape = SquircleShape(14.dp),
                color = tokens.buttonFill.copy(alpha = tokens.buttonFill.alpha * 0.65f),
                border = BorderStroke(0.75.dp, tokens.cardHairlineInk),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        sampleWords.forEachIndexed { idx, (word, firstLetter) ->
                            MiniArabicPreviewToken(
                                word = word,
                                firstLetter = firstLetter,
                                state = states[idx],
                                concealmentStyle = concealmentStyle,
                                arabicFontFamily = arabicFontFamily,
                                arabicFontOption = arabicFontOption
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniArabicPreviewToken(
    word: String,
    firstLetter: String,
    state: MiniTokenVisual,
    concealmentStyle: ConcealmentStyle,
    arabicFontFamily: FontFamily,
    arabicFontOption: ArabicFontOption
) {
    val tokens = rememberGlassChromeTokens()
    val statusColors = recitationStatusColors
    when (state) {
        MiniTokenVisual.HIDDEN -> {
            val label = when (concealmentStyle) {
                ConcealmentStyle.PILL -> "━━"
                ConcealmentStyle.UNDERLINE -> "____"
                ConcealmentStyle.GHOST -> word
            }
            val bg = when (concealmentStyle) {
                ConcealmentStyle.PILL -> tokens.pillFill
                ConcealmentStyle.UNDERLINE -> Color.Transparent
                ConcealmentStyle.GHOST -> tokens.pillFill.copy(alpha = tokens.pillFill.alpha * 0.45f)
            }
            val borderColor = if (concealmentStyle == ConcealmentStyle.UNDERLINE) {
                tokens.cardHairlineInk
            } else {
                tokens.pillBorder
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(bg)
                    .border(0.75.dp, borderColor, RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = rememberQuranDrawText(label, arabicFontOption, ScriptStyle.UTHMANI),
                    fontFamily = arabicFontFamily,
                    fontSize = 12.sp,
                    color = tokens.cardMutedInk,
                    modifier = if (concealmentStyle == ConcealmentStyle.GHOST) Modifier.alpha(0.18f) else Modifier
                )
            }
        }
        MiniTokenVisual.FIRST_LETTER -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(tokens.pillFill)
                    .border(0.75.dp, tokens.pillBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = rememberQuranDrawText(firstLetter, arabicFontOption, ScriptStyle.UTHMANI),
                    fontFamily = arabicFontFamily,
                    fontSize = 13.sp,
                    color = tokens.cardMutedInk
                )
            }
        }
        MiniTokenVisual.CORRECT -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(statusColors.correctContainer)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = rememberQuranDrawText(word, arabicFontOption, ScriptStyle.UTHMANI),
                    fontFamily = arabicFontFamily,
                    fontSize = 14.sp,
                    color = statusColors.correctText
                )
            }
        }
        MiniTokenVisual.VISIBLE,
        MiniTokenVisual.DIMMED -> {
            Text(
                text = rememberQuranDrawText(word, arabicFontOption, ScriptStyle.UTHMANI),
                fontFamily = arabicFontFamily,
                fontSize = 14.sp,
                color = tokens.cardPrimaryInk,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .alpha(if (state == MiniTokenVisual.DIMMED) 0.42f else 1f)
            )
        }
    }
}

@Composable
internal fun ConcealmentStyleVisualCard(
    style: ConcealmentStyle,
    arabicFontFamily: FontFamily,
    arabicFontOption: ArabicFontOption,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberGlassChromeTokens()
    Surface(
        onClick = onClick,
        shape = SquircleShape(20.dp),
        color = if (selected) tokens.activeFill else tokens.pillFill,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 0.9.dp,
            color = if (selected) tokens.activeBorder else tokens.pillBorder
        ),
        modifier = modifier.testTag("conceal_opt_${style.key}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniArabicPreviewToken(
                word = "ٱللَّهِ",
                firstLetter = "ا…",
                state = MiniTokenVisual.HIDDEN,
                concealmentStyle = style,
                arabicFontFamily = arabicFontFamily,
                arabicFontOption = arabicFontOption
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.cardPrimaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.cardMutedInk,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CompactOptionTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val tokens = rememberGlassChromeTokens()
    Surface(
        onClick = onClick,
        shape = SquircleShape(18.dp),
        color = if (selected) tokens.activeFill else tokens.pillFill,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 0.9.dp,
            color = if (selected) tokens.activeBorder else tokens.pillBorder
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = tokens.cardPrimaryInk,
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.cardMutedInk,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun SelectionIndicatorDot(selected: Boolean) {
    val tokens = rememberGlassChromeTokens()
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
            )
            .border(
                width = 1.5.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else tokens.cardMutedInk,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val tokens = rememberGlassChromeTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = tokens.cardPrimaryInk
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.cardMutedInk
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}

@Composable
internal fun TranslationRadioRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onSelect: () -> Unit,
    testTag: String
) {
    val tokens = rememberGlassChromeTokens()
    Surface(
        onClick = onSelect,
        shape = SquircleShape(18.dp),
        color = if (selected) tokens.activeFill else tokens.pillFill,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) tokens.activeBorder else tokens.pillBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onSelect,
                colors = RadioButtonDefaults.colors(
                    selectedColor = tokens.accentInk,
                    unselectedColor = tokens.cardMutedInk
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = tokens.cardPrimaryInk
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.cardMutedInk
                    )
                }
            }
        }
    }
}
