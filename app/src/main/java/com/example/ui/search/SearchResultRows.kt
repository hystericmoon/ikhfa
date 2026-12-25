package com.example.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GroupPlace
import com.example.ui.hadithbooks.GlassSlice
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomColors
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomType
import com.example.ui.room.atLeast
import com.example.ui.room.roomColors

// Results of one section are slices of one sheet of glass. Each starts with where it is from.

// The list's sides and a card's own padding add up to 20dp, so an ayah breaks into the same lines as
// it did before the glass. Cards use less of each than elsewhere; headings stay 16dp in.
internal val SearchGutter = 8.dp
internal val SearchCardSide = 12.dp
internal val SearchInset = 8.dp

/** A section heading. RoomHeading cannot tag its action, so this one is our own. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchHeading(
    text: String,
    actionLabel: String? = null,
    actionTag: String = "",
    onAction: () -> Unit = {}
) {
    val colors = roomColors()
    FlowRow(
        Modifier.fillMaxWidth().padding(start = SearchInset, end = SearchInset, top = 20.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = RoomType.Heading, color = colors.ink, modifier = Modifier.semantics { heading() })
        if (actionLabel != null) {
            RoomButton(actionLabel, onAction, Modifier.testTag(actionTag), RoomButtonStyle.TEXT)
        }
    }
}

@Composable
internal fun QuietLine(text: String) {
    Text(text, style = RoomType.Body, color = roomColors().muted)
}

/** [text] with the gold mark, bold as well so it does not rest on colour. */
@Composable
private fun marked(text: String, query: String, colors: RoomColors, excerpt: Boolean = false): AnnotatedString =
    remember(text, query, colors.gold, excerpt) {
        var ranges = SearchHighlights.ranges(text, query)
        var shown = text
        if (excerpt) SearchHighlights.excerpt(text, ranges).let { shown = it.first; ranges = it.second }
        buildAnnotatedString {
            append(shown)
            val mark = SpanStyle(background = colors.gold.copy(alpha = .34f), fontWeight = FontWeight.Bold)
            ranges.forEach { addStyle(mark, it.first, it.last + 1) }
        }
    }

/**
 * The ayah exactly as it is drawn everywhere else. A match is painted behind it, from the laid out
 * text, so nothing about the letters, their measure or their justification changes.
 */
@Composable
private fun QuranText(hit: QuranSearchHit, query: String, preferences: ReaderPreferences) {
    val colors = roomColors()
    val text = rememberQuranDrawText(
        QuranScriptFormatter.format(hit.arabicText, preferences.scriptStyle),
        preferences.arabicFontOption
    )
    val ranges = remember(text, query, hit.matchWords) {
        SearchHighlights.quranRanges(hit.matchWords, text.text, query)
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val wash = colors.gold.copy(alpha = .34f)
    val line = remember(colors) { atLeast(colors.gold, colors.ground, colors.ink) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
            fontSize = 22.sp,
            lineHeight = 40.sp,
            textAlign = TextAlign.Right,
            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                localeList = LocaleList("ar")
            ),
            color = colors.ink,
            onTextLayout = { layout = it },
            modifier = Modifier.fillMaxWidth().testTag("search_quran_text").drawBehind {
                val result = layout ?: return@drawBehind
                val radius = CornerRadius(6.dp.toPx())
                val underline = 2.dp.toPx()
                ranges.forEach { range ->
                    val end = minOf(range.last + 1, result.layoutInput.text.length)
                    // A word can only be on one line, but a font may report it in pieces.
                    (range.first until end).groupBy { result.getLineForOffset(it) }.forEach { (row, offsets) ->
                        val boxes = offsets.map { result.getBoundingBox(it) }
                        val left = boxes.minOf { it.left }
                        val right = boxes.maxOf { it.right }
                        val top = result.getLineTop(row) + 2.dp.toPx()
                        val bottom = result.getLineBottom(row) - underline
                        if (right > left) {
                            drawRoundRect(wash, Offset(left, top), Size(right - left, bottom - top), radius)
                            drawRect(line, Offset(left, bottom - underline), Size(right - left, underline))
                        }
                    }
                }
            }
        )
    }
}

/** One ayah. The row reads it; the mic at the end recites it. No [place]: it lies inside a topic. */
@Composable
internal fun QuranResult(
    hit: QuranSearchHit,
    query: String,
    preferences: ReaderPreferences,
    actions: SearchActions,
    place: GroupPlace?
) {
    val reference = "${hit.surahName} ${hit.surah}:${hit.ayah}"
    val recite = lString(R.string.search_recite_result_cd, reference)
    val read = lString(R.string.nav_read)
    val juz = lString(R.string.search_juz_suffix, hit.juz)
    val onRead = { actions.onOpenReader(hit.surah, hit.ayah) }
    val onRecite = { actions.onOpenRecite(hit.surah, hit.ayah, hit.ayah) }
    val row = Modifier
        .testTag("search_quran_hit_${hit.surah}_${hit.ayah}")
        .clickable(onClickLabel = read, role = Role.Button, onClick = onRead)
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction(read) { onRead(); true },
                CustomAccessibilityAction(recite) { onRecite(); true }
            )
        }
    val body: @Composable ColumnScope.() -> Unit = {
        val colors = roomColors()
        val source = remember(reference, juz, colors.muted) {
            buildAnnotatedString {
                append(reference)
                withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = colors.muted)) { append(juz) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(source, style = RoomType.Body.copy(fontWeight = FontWeight.Bold), color = colors.ink, modifier = Modifier.weight(1f))
            RoomIconButton(RoomIcons.Mic, recite, onRecite, Modifier.testTag("search_recite_${hit.surah}_${hit.ayah}"))
        }
        QuranText(hit, query, preferences)
        if (!hit.translationText.isNullOrBlank()) {
            Text(
                marked(hit.translationText, query, colors, excerpt = true),
                style = RoomType.Body,
                color = colors.ink,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (place != null) {
        GlassSlice(place, row, side = SearchCardSide, content = body)
    } else {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).then(row).padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = body
        )
    }
}

/** A hadith from the essential collection: one node, the whole row opens it. */
@Composable
internal fun HadithResult(hit: HadithSearchHit, query: String, place: GroupPlace, onClick: () -> Unit) {
    val row = Modifier
        .testTag("search_hadith_hit_${hit.id}")
        .clickable(
            onClickLabel = lString(R.string.search_hadith_open_detail_hint),
            role = Role.Button,
            onClick = onClick
        )
        .semantics(mergeDescendants = true) {}
    GlassSlice(place, row, spacing = 4.dp, side = SearchCardSide) {
        val colors = roomColors()
        Text(marked(hit.title, query, colors), style = RoomType.Body.copy(fontWeight = FontWeight.Bold), color = colors.ink)
        val source = listOf(hit.attribution, hit.grade).filter { it.isNotBlank() }.joinToString(", ")
        if (source.isNotBlank()) Text(source, style = RoomType.Small, color = colors.muted)
        if (hit.translationSnippet.isNotBlank()) {
            Text(
                marked(hit.translationSnippet, query, colors, excerpt = true),
                style = RoomType.Body,
                color = colors.ink,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun NoteResult(note: NoteSearchHit, query: String, place: GroupPlace, onClick: () -> Unit) {
    val row = Modifier
        .testTag("search_note_hit_${note.surah}_${note.ayah}")
        .clickable(onClickLabel = lString(R.string.nav_read), role = Role.Button, onClick = onClick)
        .semantics(mergeDescendants = true) {}
    GlassSlice(place, row, spacing = 4.dp, side = SearchCardSide) {
        val colors = roomColors()
        Text(
            lString(R.string.search_note_on, "${note.surahName} ${note.surah}:${note.ayah}"),
            style = RoomType.Body.copy(fontWeight = FontWeight.Bold),
            color = colors.ink
        )
        Text(marked(note.noteText, query, colors), style = RoomType.Body, color = colors.ink)
    }
}

/** A curated topic. Opening it shows its first ayat underneath, as Quran results. */
@Composable
internal fun TopicRow(
    topic: CuratedTopicCollection,
    language: AppLanguage,
    expanded: Boolean,
    previews: List<QuranSearchHit>,
    preferences: ReaderPreferences,
    onToggle: () -> Unit,
    actions: SearchActions,
    place: GroupPlace
) {
    val state = lString(if (expanded) R.string.search_topic_expanded else R.string.search_topic_collapsed)
    GlassSlice(place, spacing = 0.dp, side = SearchCardSide) {
        val colors = roomColors()
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .testTag("topic_card_${topic.id}")
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics(mergeDescendants = true) {
                    stateDescription = state
                    if (expanded) collapse { onToggle(); true } else expand { onToggle(); true }
                }
                .heightIn(min = 56.dp)
                // Keeps the first and last line clear of the round corners.
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(topic.localizedTitle(language), style = RoomType.RowTitle, color = colors.ink)
                Text(topic.localizedSubtitle(language), style = RoomType.Small, color = colors.muted)
                Text(
                    lString(R.string.surah_ayah_count, topic.verses.size),
                    style = RoomType.Small.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink
                )
            }
            Icon(
                RoomIcons.ChevronDown,
                null,
                Modifier.size(24.dp).graphicsLayer { rotationZ = if (expanded) 180f else 0f },
                tint = colors.ink
            )
        }
        if (expanded) {
            Column(Modifier.padding(start = 12.dp)) {
                previews.forEach { hit -> QuranResult(hit, "", preferences, actions, place = null) }
            }
        }
    }
}
