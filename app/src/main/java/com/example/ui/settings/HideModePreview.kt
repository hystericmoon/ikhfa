package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArabicFontOption
import com.example.data.ConcealmentStyle
import com.example.data.HideMode
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.room.roomColors
import com.example.ui.theme.recitationStatusColors

private val ArabicSample = TextStyle(localeList = LocaleList("ar"))

internal enum class MiniTokenVisual {
    VISIBLE,
    CORRECT,
    HIDDEN,
    FIRST_LETTER,
    DIMMED
}

/** The small drawn example of a hide mode. A picture only: nothing in it is read out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HideModeExample(
    mode: HideMode,
    concealmentStyle: ConcealmentStyle,
    arabicFontFamily: FontFamily,
    arabicFontOption: ArabicFontOption
) {
    val sampleWords = listOf(
        "بِسْمِ" to "ب…",
        "ٱللَّهِ" to "ا…",
        "ٱلرَّحْمَٰنِ" to "ا…",
        "ٱلرَّحِيمِ" to "ا…"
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .glass(GlassRole.TRACK, 16.dp)
                .clearAndSetSemantics {}
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            itemVerticalAlignment = Alignment.CenterVertically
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

@Composable
internal fun MiniArabicPreviewToken(
    word: String,
    firstLetter: String,
    state: MiniTokenVisual,
    concealmentStyle: ConcealmentStyle,
    arabicFontFamily: FontFamily,
    arabicFontOption: ArabicFontOption
) {
    val colors = roomColors()
    val statusColors = recitationStatusColors
    val pill = RoundedCornerShape(999.dp)
    when (state) {
        MiniTokenVisual.HIDDEN -> {
            val label = when (concealmentStyle) {
                ConcealmentStyle.PILL -> "━━"
                ConcealmentStyle.UNDERLINE -> " "
                ConcealmentStyle.GHOST -> word
            }
            val bg = if (concealmentStyle == ConcealmentStyle.PILL) colors.lifted else Color.Transparent
            // Underline is a blank line, so it has no pill around it.
            val shape = if (concealmentStyle == ConcealmentStyle.UNDERLINE) {
                Modifier.drawBehind {
                    val line = 2.dp.toPx()
                    drawRect(colors.outline, Offset(0f, size.height - line), Size(size.width, line))
                }
            } else {
                Modifier.clip(pill).background(bg).border(1.dp, colors.outline, pill)
            }
            Box(
                modifier = shape.widthIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rememberQuranDrawText(label, arabicFontOption),
                    fontFamily = arabicFontFamily,
                    style = ArabicSample,
                    fontSize = 15.sp,
                    color = colors.muted,
                    modifier = if (concealmentStyle == ConcealmentStyle.GHOST) Modifier.alpha(0.18f) else Modifier
                )
            }
        }
        MiniTokenVisual.FIRST_LETTER -> {
            Box(
                modifier = Modifier
                    .clip(pill)
                    .background(colors.lifted)
                    .border(1.dp, colors.hairline, pill)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = rememberQuranDrawText(firstLetter, arabicFontOption),
                    fontFamily = arabicFontFamily,
                    style = ArabicSample,
                    fontSize = 17.sp,
                    color = colors.muted
                )
            }
        }
        MiniTokenVisual.CORRECT -> {
            Box(
                modifier = Modifier
                    .clip(pill)
                    .background(statusColors.correctContainer)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = rememberQuranDrawText(word, arabicFontOption),
                    fontFamily = arabicFontFamily,
                    style = ArabicSample,
                    fontSize = 18.sp,
                    color = statusColors.correctText
                )
            }
        }
        MiniTokenVisual.VISIBLE,
        MiniTokenVisual.DIMMED -> {
            Text(
                text = rememberQuranDrawText(word, arabicFontOption),
                fontFamily = arabicFontFamily,
                style = ArabicSample,
                fontSize = 18.sp,
                color = colors.ink,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .alpha(if (state == MiniTokenVisual.DIMMED) 0.42f else 1f)
            )
        }
    }
}
