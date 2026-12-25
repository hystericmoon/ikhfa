package com.example.ui.hadithbooks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomType
import com.example.ui.room.sliceEnds
import com.example.ui.room.sliceShape
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GroupPlace
import com.example.ui.glass.InGlass
import com.example.ui.glass.glass
import com.example.ui.glass.joinsBottom
import com.example.ui.glass.joinsTop
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.example.ui.room.roomColors
import com.example.R
import com.example.data.AppLanguage
import com.example.data.hadithbooks.HadithEntry
import com.example.data.hadithbooks.HadithSnippet
import com.example.data.hadithbooks.HadithSnippets
import com.example.data.hadithbooks.HadithTextNormalizer.Column as TextColumn
import com.example.data.hadithbooks.shownGrade
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lString

@Composable
@ReadOnlyComposable
internal fun bookName(bookKey: String): String = lString(
    when (bookKey) {
        "bukhari" -> R.string.hadithbook_name_bukhari
        "muslim" -> R.string.hadithbook_name_muslim
        "abudawud" -> R.string.hadithbook_name_abudawud
        "tirmidhi" -> R.string.hadithbook_name_tirmidhi
        "nasai" -> R.string.hadithbook_name_nasai
        else -> R.string.hadithbook_name_ibnmajah
    }
)

@Composable
@ReadOnlyComposable
internal fun bookShortName(bookKey: String): String = lString(
    when (bookKey) {
        "bukhari" -> R.string.hadithbook_short_bukhari
        "muslim" -> R.string.hadithbook_short_muslim
        "abudawud" -> R.string.hadithbook_short_abudawud
        "tirmidhi" -> R.string.hadithbook_short_tirmidhi
        "nasai" -> R.string.hadithbook_short_nasai
        else -> R.string.hadithbook_short_ibnmajah
    }
)

@Composable
@ReadOnlyComposable
internal fun citationLabel(entry: HadithEntry): String {
    val book = bookShortName(entry.bookKey)
    val citation = entry.citation
    val resources = LocalLocalizedResources.current
    return if (citation != null) {
        resources.getString(R.string.hadithbooks_citation, book, citation)
    } else {
        resources.getString(R.string.hadithbooks_citation_intro, book, entry.hadithNumber)
    }
}

/** Chapter titles stay in the source's English; only the untitled ones get words of ours. */
@Composable
@ReadOnlyComposable
internal fun chapterTitle(bookKey: String, number: Int, title: String): String {
    val introduction = number == 0 && (bookKey == "muslim" || bookKey == "ibnmajah")
    return when {
        introduction && (title.isBlank() || title == "Introduction") -> lString(R.string.hadithbooks_chapter_intro)
        introduction -> lString(R.string.hadithbooks_chapter_intro) + " · " + title
        title.isBlank() -> lString(R.string.hadithbooks_chapter_other)
        else -> title
    }
}

@Composable
@ReadOnlyComposable
internal fun languageName(column: TextColumn): String = lString(
    when (column) {
        TextColumn.ARABIC -> R.string.hadithbooks_lang_arabic
        TextColumn.ENGLISH -> R.string.hadithbooks_lang_english
        TextColumn.INDONESIAN -> R.string.hadithbooks_lang_indonesian
    }
)

/** The one match mark: a gold wash and bold, so colour is never the only cue. */
internal fun highlighted(snippet: HadithSnippet, gold: Color): AnnotatedString =
    buildAnnotatedString {
        append(snippet.text)
        snippet.highlights.forEach {
            addStyle(SpanStyle(background = gold.copy(alpha = .34f), fontWeight = FontWeight.Bold), it.first, it.last + 1)
        }
    }

/** The grade as the source words it, with its grader; weak ones carry a mark too. */
@Composable
internal fun GradeLine(text: String, weak: Boolean, modifier: Modifier = Modifier) {
    val colors = roomColors()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (weak) Icon(RoomIcons.Info, null, Modifier.size(18.dp), tint = colors.ink)
        Text(text = text, style = RoomType.Small, color = colors.muted)
    }
}

/**
 * One row's slice of a sheet of glass, holding its own content. [modifier] goes on the slice
 * itself, inside its corners, so a press stays within them.
 */
@Composable
internal fun GlassSlice(
    place: GroupPlace,
    modifier: Modifier = Modifier,
    spacing: Dp = 6.dp,
    side: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxWidth().glass(GlassRole.CARD, 28.dp, place.joinsTop, place.joinsBottom)) {
        InGlass {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(sliceShape(place))
                    .then(modifier)
                    .padding(sliceEnds(place))
                    .padding(horizontal = side, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content
            )
        }
    }
}

/** A hadith in a list: one TalkBack node, the whole row opens it. [place] joins it to its sheet. */
@Composable
fun HadithEntryCard(
    entry: HadithEntry,
    words: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    place: GroupPlace? = null,
    side: Dp = 20.dp
) {
    val indonesian = LocalAppLanguage.current == AppLanguage.INDONESIAN
    val snippet = HadithSnippets.of(entry, words, indonesian)
    val row = modifier
        .testTag("hadithbook_hit_${entry.bookKey}_${entry.id}")
        .clickable(role = Role.Button, onClick = onClick)
        .semantics(mergeDescendants = true) {}
    GlassSlice(place ?: GroupPlace.ONLY, row, side = side) {
        val colors = roomColors()
        Text(
            text = citationLabel(entry),
            style = RoomType.Small.copy(fontWeight = FontWeight.Bold),
            color = colors.ink
        )
        if (snippet != null) {
            if (snippet.otherLanguage) {
                Text(text = languageName(snippet.column), style = RoomType.Action, color = colors.muted)
            }
            val arabic = snippet.column == TextColumn.ARABIC
            CompositionLocalProvider(
                LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Text(
                    text = highlighted(snippet, colors.gold),
                    style = if (arabic) {
                        RoomType.RowTitle.copy(fontWeight = FontWeight.Normal, lineHeight = 30.sp, localeList = LocaleList("ar"))
                    } else {
                        RoomType.Body
                    },
                    textAlign = TextAlign.Start,
                    color = colors.ink,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        entry.grades.shownGrade()?.let { GradeLine("${it.grade} · ${it.grader}", it.isWeak) }
    }
}
