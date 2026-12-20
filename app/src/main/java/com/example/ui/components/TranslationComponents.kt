package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import com.example.R
import com.example.data.AyahTranslation
import com.example.data.FootnoteEntry
import com.example.data.FootnoteParser
import com.example.data.TranslationMeta
import com.example.ui.localization.lString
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
            style = MaterialTheme.typography.bodyMedium.copy(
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
    translationFontSizeSp: Float = 14.5f
) {
    val context = LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val footnoteEntries = remember(translation.footnotes) {
        FootnoteParser.parseFootnotes(translation.footnotes)
    }
    val markers = remember(translation.text) {
        FootnoteParser.findMarkers(translation.text)
    }

    // Build annotated text preserving EVERY character of translation.text unmodified,
    // styling [1], [2] markers as tappable superscript links.
    val annotatedText = remember(translation.text, markers, footnoteEntries, primaryColor) {
        buildAnnotatedString {
            if (markers.isEmpty() || footnoteEntries.isEmpty()) {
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
                .padding(top = 6.dp)
        ) {
            Text(
                text = annotatedText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    localeList = translationLocale,
                    fontSize = translationFontSizeSp.sp,
                    lineHeight = (translationFontSizeSp * 1.42f).sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )

            // Accessible >=48dp touch targets for every footnote marker in this ayah
            if (footnoteEntries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    footnoteEntries.forEach { entry ->
                        val cdText = lString(R.string.cd_open_footnote, entry.number)
                        Surface(
                            onClick = {
                                onOpenFootnote(translation.ayah, footnoteEntries, entry.number)
                            },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .semantics { contentDescription = cdText }
                                .testTag("footnote_btn_${translation.ayah}_${entry.number}")
                        ) {
                            Text(
                                text = "[${entry.number}]",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (showAttribution) {
                Spacer(modifier = Modifier.height(6.dp))

                // Mandatory QuranEnc attribution under translation (deduplicated publisher)
                val (titleLine, captionLine) = formatTranslationAttributionLines(
                    title = meta.title,
                    publisher = meta.publisher,
                    source = meta.source,
                    version = meta.version,
                    sourcePrefix = lString(R.string.translation_source_prefix)
                )
                Text(
                    text = listOfNotNull(titleLine.takeIf { it.isNotBlank() }, captionLine).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            if (showFullFooterActions) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = { onOpenAboutTranslation(meta) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("about_translation_btn_${translation.ayah}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = lString(R.string.translation_about_btn),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(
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
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("report_translation_btn_${translation.ayah}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = lString(R.string.translation_report_issue),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
 * Single Surah-level QuranEnc attribution and feedback card rendered cleanly once at the end
 * of a Surah instead of repeating action buttons on every verse.
 */
@Composable
fun SurahTranslationFooterCard(
    meta: TranslationMeta,
    surahNumber: Int,
    onOpenAboutTranslation: (TranslationMeta) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sourcePrefix = lString(R.string.translation_source_prefix)
    val (titleLine, captionLine) = formatTranslationAttributionLines(
        title = meta.title,
        publisher = meta.publisher,
        source = meta.source,
        version = meta.version,
        sourcePrefix = sourcePrefix
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("surah_translation_footer_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = titleLine,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (captionLine != null) {
                    Text(
                        text = captionLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onOpenAboutTranslation(meta) },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("about_translation_btn_surah")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = lString(R.string.translation_about_btn),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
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
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("report_translation_btn_surah")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = lString(R.string.translation_report_issue_short),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val localeList = remember(meta?.language) {
        LocaleList(if (meta?.language == "id" || meta?.language == "in") "id" else "en")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SquircleShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lString(R.string.footnotes_all_title, ayahNumber),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(lString(R.string.action_close))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                entries.forEach { entry ->
                    val highlighted = entry.number == selectedNumber
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (highlighted) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = entry.body,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                localeList = localeList,
                                lineHeight = 23.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                if (meta != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = lString(
                            R.string.translation_source_line,
                            meta.title,
                            meta.publisher,
                            meta.source,
                            meta.version
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formattedDate = remember(meta.lastUpdate) {
        if (meta.lastUpdate > 0L) {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(meta.lastUpdate * 1000L))
        } else {
            "—"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SquircleShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lString(R.string.about_translation_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = meta.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = lString(R.string.about_translation_publisher, meta.publisher),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = lString(R.string.about_translation_version, meta.version, meta.source),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = lString(R.string.about_translation_updated, formattedDate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // Keep translation's own info text completely intact
            Text(
                text = meta.description,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
