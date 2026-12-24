package com.example.ui.hadithbooks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.R
import com.example.data.AppLanguage
import com.example.data.hadithbooks.HadithEntry
import com.example.data.hadithbooks.HadithSnippet
import com.example.data.hadithbooks.HadithSnippets
import com.example.data.hadithbooks.HadithTextNormalizer.Column as TextColumn
import com.example.data.hadithbooks.shownGrade
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChromeTokens
import com.example.ui.components.rememberGlassChromeTokens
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

/** Matches are bold as well as coloured, so colour is never the only cue. */
internal fun highlighted(snippet: HadithSnippet, tokens: GlassChromeTokens): AnnotatedString =
    buildAnnotatedString {
        append(snippet.text)
        snippet.highlights.forEach {
            addStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = tokens.accentInk), it.first, it.last + 1)
        }
    }

/** The grade as the source words it, with its grader; weak ones carry a warning icon too. */
@Composable
internal fun GradeLine(text: String, weak: Boolean, modifier: Modifier = Modifier) {
    val tokens = rememberGlassChromeTokens()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (weak) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.cardPrimaryInk
        )
    }
}

/** A hadith in a list: one TalkBack node, the whole card opens it. */
@Composable
fun HadithEntryCard(entry: HadithEntry, words: List<String>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = rememberGlassChromeTokens()
    val indonesian = LocalAppLanguage.current == AppLanguage.INDONESIAN
    val snippet = HadithSnippets.of(entry, words, indonesian)
    GlassCard(
        cornerRadius = 24.dp,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("hadithbook_hit_${entry.bookKey}_${entry.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = citationLabel(entry),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.cardPrimaryInk
            )
            if (snippet != null) {
                if (snippet.otherLanguage) {
                    Text(
                        text = languageName(snippet.column),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.cardMutedInk
                    )
                }
                val arabic = snippet.column == TextColumn.ARABIC
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = highlighted(snippet, tokens),
                        style = if (arabic) {
                            MaterialTheme.typography.bodyLarge.copy(localeList = LocaleList("ar"))
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        textAlign = TextAlign.Start,
                        color = tokens.cardPrimaryInk,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            entry.grades.shownGrade()?.let { GradeLine("${it.grade} · ${it.grader}", it.isWeak) }
        }
    }
}
