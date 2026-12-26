package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AyahTranslation
import com.example.data.FootnoteEntry
import com.example.data.FootnoteParser
import com.example.data.TranslationMeta
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import java.text.DateFormat
import java.util.Date

/**
 * Displays ayah-by-ayah Latin transliteration in LTR neatly beneath the Arabic ayah
 * and above the Indonesian/English translation.
 */
@Composable
fun AyahLatinTransliterationBlock(
    latinText: String,
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 14f,
    textColor: Color = MaterialTheme.colorScheme.primary
) {
    if (latinText.isBlank()) return
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = latinText,
            style = RoomType.Body.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.45f).sp,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Normal
            ),
            color = textColor,
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 2.dp)
        )
    }
}

/**
 * Displays an unmodified QuranEnc.com verse translation in LTR with proper locale for TalkBack,
 * tappable superscript footnote markers, >=48dp accessible footnote buttons, mandatory attribution,
 * "About this translation", and "Report an issue" link.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AyahTranslationBlock(
    translation: AyahTranslation,
    meta: TranslationMeta,
    onOpenFootnote: (ayah: Int, entries: List<FootnoteEntry>, selectedNumber: String) -> Unit,
    onOpenAboutTranslation: (TranslationMeta) -> Unit,
    modifier: Modifier = Modifier,
    showAttribution: Boolean = true,
    showFullFooterActions: Boolean = false,
    showFootnotes: Boolean = true,
    translationFontSizeSp: Float = 14.5f
) {
    val context = LocalContext.current
    val colors = roomColors()
    val primaryColor = colors.accent
    val footnoteEntries = remember(translation.footnotes, showFootnotes) {
        if (showFootnotes) FootnoteParser.parseFootnotes(translation.footnotes) else emptyList()
    }
    val markers = remember(translation.text) {
        FootnoteParser.findMarkers(translation.text)
    }

    // Build annotated text preserving EVERY character of translation.text unmodified when footnotes
    // are shown, styling [1], [2] markers as tappable superscript links. When hidden, strip markers.
    val annotatedText = remember(translation.text, markers, footnoteEntries, primaryColor, showFootnotes) {
        buildAnnotatedString {
            if (!showFootnotes && markers.isNotEmpty()) {
                val stripped = buildString {
                    var lastIdx = 0
                    for (marker in markers) {
                        if (marker.startIndex > lastIdx) {
                            append(translation.text.substring(lastIdx, marker.startIndex))
                        }
                        lastIdx = marker.endIndex
                    }
                    if (lastIdx < translation.text.length) {
                        append(translation.text.substring(lastIdx))
                    }
                }.replace(Regex(" {2,}"), " ").trim()
                append(stripped)
            } else if (markers.isEmpty() || footnoteEntries.isEmpty()) {
                append(translation.text)
            } else {
                var lastIdx = 0
                for (marker in markers) {
                    if (marker.startIndex > lastIdx) {
                        append(translation.text.substring(lastIdx, marker.startIndex))
                    }
                    val markerSlice = translation.text.substring(marker.startIndex, marker.endIndex)
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "footnote_${marker.number}",
                            linkInteractionListener = {
                                onOpenFootnote(translation.ayah, footnoteEntries, marker.number)
                            }
                        )
                    ) {
                        withStyle(
                            SpanStyle(
                                color = primaryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                baselineShift = BaselineShift.Superscript
                            )
                        ) {
                            append(markerSlice)
                        }
                    }
                    lastIdx = marker.endIndex
                }
                if (lastIdx < translation.text.length) {
                    append(translation.text.substring(lastIdx))
                }
            }
        }
    }

    val translationLocale = remember(meta.language) {
        LocaleList(if (meta.language == "id" || meta.language == "in") "id" else "en")
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = annotatedText,
                style = RoomType.Body.copy(
                    localeList = translationLocale,
                    fontSize = translationFontSizeSp.sp,
                    lineHeight = (translationFontSizeSp * 1.42f).sp
                ),
                color = colors.muted,
                modifier = Modifier.fillMaxWidth()
            )

            // Accessible >=48dp touch targets for every footnote marker in this ayah
            if (showFootnotes && footnoteEntries.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    footnoteEntries.forEach { entry ->
                        val cdText = lString(R.string.cd_open_footnote, entry.number)
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.button)
                                .clickable(role = Role.Button) {
                                    onOpenFootnote(translation.ayah, footnoteEntries, entry.number)
                                }
                                .semantics { contentDescription = cdText }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("footnote_btn_${translation.ayah}_${entry.number}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "[${entry.number}]",
                                style = RoomType.Action,
                                color = colors.accent
                            )
                        }
                    }
                }
            }

            if (showAttribution) {
                val (titleLine, captionLine) = formatTranslationAttributionLines(
                    title = meta.title,
                    publisher = meta.publisher,
                    source = meta.source,
                    version = meta.version,
                    sourcePrefix = lString(R.string.translation_source_prefix)
                )
                Text(
                    text = listOfNotNull(titleLine.takeIf { it.isNotBlank() }, captionLine).joinToString(" · "),
                    style = RoomType.Small,
                    color = colors.muted
                )
            }

            if (showFullFooterActions) {
                RoomButtonRow {
                    RoomButton(
                        text = lString(R.string.translation_about_btn),
                        onClick = { onOpenAboutTranslation(meta) },
                        style = RoomButtonStyle.TEXT,
                        icon = RoomIcons.Info,
                        modifier = Modifier.testTag("about_translation_btn_${translation.ayah}")
                    )
                    RoomButton(
                        text = lString(R.string.translation_report_issue),
                        onClick = {
                            val url = FootnoteParser.reportIssueUrl(
                                translationKey = meta.key,
                                surah = translation.surah,
                                ayah = translation.ayah,
                                language = meta.language
                            )
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        style = RoomButtonStyle.TEXT,
                        modifier = Modifier.testTag("report_translation_btn_${translation.ayah}")
                    )
                }
            }
        }
    }
}

/**
 * Formats QuranEnc attribution into a clean primary title line and a concise metadata caption,
 * omitting redundant publisher repetition when [title] already contains [publisher].
 */
fun formatTranslationAttributionLines(
    title: String,
    publisher: String,
    source: String,
    version: String,
    sourcePrefix: String = "Source"
): Pair<String, String?> {
    val cleanTitle = title.trim()
    val cleanPublisher = publisher.trim()
    val cleanSource = source.trim()
    val cleanVersion = version.trim()

    val includePublisher = cleanPublisher.isNotBlank() &&
        !cleanTitle.contains(cleanPublisher, ignoreCase = true)

    val captionParts = listOfNotNull(
        cleanPublisher.takeIf { includePublisher },
        cleanSource.takeIf { it.isNotBlank() }?.let { "$sourcePrefix: $it" },
        cleanVersion.takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("v", ignoreCase = true)) it else "v$it"
        }
    )

    val caption = captionParts.joinToString(" · ").takeIf { it.isNotBlank() }
    return cleanTitle to caption
}

/**
 * Single Surah-level QuranEnc attribution and feedback block rendered once at the end of a Surah.
 */
@Composable
fun SurahTranslationFooterCard(
    meta: TranslationMeta,
    surahNumber: Int,
    onOpenAboutTranslation: (TranslationMeta) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = roomColors()
    val sourcePrefix = lString(R.string.translation_source_prefix)
    val (titleLine, captionLine) = formatTranslationAttributionLines(
        title = meta.title,
        publisher = meta.publisher,
        source = meta.source,
        version = meta.version,
        sourcePrefix = sourcePrefix
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.lifted)
            .padding(16.dp)
            .testTag("surah_translation_footer_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = titleLine,
                style = RoomType.Button,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (captionLine != null) {
                Text(
                    text = captionLine,
                    style = RoomType.Small,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HorizontalDivider(color = colors.hairline)

        RoomButtonRow {
            RoomButton(
                text = lString(R.string.translation_about_btn),
                onClick = { onOpenAboutTranslation(meta) },
                style = RoomButtonStyle.TEXT,
                icon = RoomIcons.Info,
                modifier = Modifier.testTag("about_translation_btn_surah")
            )
            RoomButton(
                text = lString(R.string.translation_report_issue_short),
                onClick = {
                    val url = FootnoteParser.reportIssueUrl(
                        translationKey = meta.key,
                        surah = surahNumber,
                        ayah = 1,
                        language = meta.language
                    )
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                },
                style = RoomButtonStyle.TEXT,
                modifier = Modifier.testTag("report_translation_btn_surah")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootnoteBottomSheet(
    ayahNumber: Int,
    entries: List<FootnoteEntry>,
    selectedNumber: String,
    meta: TranslationMeta?,
    onDismiss: () -> Unit
) {
    val localeList = remember(meta?.language) {
        LocaleList(if (meta?.language == "id" || meta?.language == "in") "id" else "en")
    }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.footnotes_all_title, ayahNumber)
    ) {
        val colors = roomColors()

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                entries.forEach { entry ->
                    val highlighted = entry.number == selectedNumber
                    val shape = RoundedCornerShape(18.dp)
                    Text(
                        text = entry.body,
                        style = RoomType.Body.copy(
                            localeList = localeList,
                            lineHeight = 23.sp
                        ),
                        color = colors.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.lifted)
                            .border(
                                width = if (highlighted) 2.dp else 1.dp,
                                color = if (highlighted) colors.accent else colors.hairline,
                                shape = shape
                            )
                            .padding(16.dp)
                    )
                }

                if (meta != null) {
                    Text(
                        text = lString(
                            R.string.translation_source_line,
                            meta.title,
                            meta.publisher,
                            meta.source,
                            meta.version
                        ),
                        style = RoomType.Small,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutTranslationSheet(
    meta: TranslationMeta,
    onDismiss: () -> Unit
) {
    val formattedDate = remember(meta.lastUpdate) {
        if (meta.lastUpdate > 0L) {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(meta.lastUpdate * 1000L))
        } else {
            "—"
        }
    }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.about_translation_title)
    ) {
        val colors = roomColors()

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = meta.title,
                style = RoomType.RowTitle,
                color = colors.ink
            )
            Text(
                text = lString(R.string.about_translation_publisher, meta.publisher),
                style = RoomType.Body,
                color = colors.muted
            )
            Text(
                text = lString(R.string.about_translation_version, meta.version, meta.source),
                style = RoomType.Small,
                color = colors.accent
            )
            Text(
                text = lString(R.string.about_translation_updated, formattedDate),
                style = RoomType.Small,
                color = colors.muted
            )

            HorizontalDivider(
                color = colors.hairline,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Keep translation's own info text completely intact
            Text(
                text = meta.description,
                style = RoomType.Body.copy(lineHeight = 23.sp),
                color = colors.ink
            )
        }
    }
}
