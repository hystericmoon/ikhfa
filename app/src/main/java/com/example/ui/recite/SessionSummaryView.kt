package com.example.ui.recite

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.align.AlignmentSnapshot
import com.example.align.RecitationMistake
import com.example.align.SmartFadePlanner
import com.example.align.WordStatus
import com.example.data.ArabicFontOption
import com.example.data.AyahTranslation
import com.example.data.FootnoteEntry
import com.example.data.HideMode
import com.example.data.QuranScriptFormatter
import com.example.data.ScriptStyle
import com.example.data.SurahInfo
import com.example.data.TranslationMeta
import com.example.ui.components.AyahTranslationBlock
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionSummaryView(
    surah: SurahInfo,
    startAyah: Int,
    endAyah: Int,
    hideMode: HideMode,
    smartFadeLevel: Int,
    hesitationCount: Int,
    snapshot: AlignmentSnapshot,
    elapsedSeconds: Long,
    translations: Map<Int, AyahTranslation>,
    translationMeta: TranslationMeta?,
    translationFontSizeSp: Float,
    arabicFontOption: ArabicFontOption = ArabicFontOption.AMIRI_QURAN,
    scriptStyle: ScriptStyle = ScriptStyle.UTHMANI,
    onContinueNextRange: (() -> Unit)? = null,
    onJumpToAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onNextFadePass: () -> Unit,
    onPracticeAgain: () -> Unit,
    onBackToReader: () -> Unit,
    onOpenFootnote: (ayah: Int, entries: List<FootnoteEntry>, selectedNumber: String) -> Unit,
    onOpenAboutTranslation: (TranslationMeta) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusColors = recitationStatusColors
    val formattedDuration = String.format(
        Locale.US,
        "%02d:%02d",
        elapsedSeconds / 60,
        elapsedSeconds % 60
    )

    val mistakesByAyah = snapshot.mistakes.groupBy { it.ayah }.toSortedMap()

    val shareTitle = lString(R.string.tasmi_share_chooser)
    val buildTasmiReport = {
        buildString {
            appendLine("Ikhfa (إخفاء) — Tasmi' Recitation Report")
            appendLine("Surah: ${surah.transliteration} (${surah.arabicName})")
            appendLine("Passage: Ayat $startAyah–$endAyah")
            appendLine("Accuracy: ${snapshot.accuracyPercent}%  |  Duration: $formattedDuration")
            appendLine(
                "Correct: ${snapshot.correctCount} · Skipped: ${snapshot.skippedCount} · Wrong: ${snapshot.wrongCount} · Hints: ${snapshot.hintsUsed} · Hesitations: $hesitationCount"
            )
            if (mistakesByAyah.isEmpty()) {
                appendLine("\nMistakes: None — clean recitation!")
            } else {
                appendLine("\nMistakes to review:")
                mistakesByAyah.forEach { (ayahNum, list) ->
                    val words = list.joinToString(" ، ") { "${it.displayWord} (${it.status.name.lowercase()})" }
                    appendLine("• ${surah.number}:$ayahNum — $words")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag("session_summary_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = navBarBottom + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "summary_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = lString(R.string.summary_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${surah.transliteration} · ${lString(R.string.recite_range_label, startAyah, endAyah)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Teacher / Partner Tasmi' Sheet Share button
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Ikhfa Tasmi' Report — ${surah.transliteration}")
                            putExtra(Intent.EXTRA_TEXT, buildTasmiReport())
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, shareTitle))
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("summary_share_tasmi_btn")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.tasmi_share_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item(key = "summary_metrics") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    label = lString(R.string.summary_accuracy),
                    value = "${snapshot.accuracyPercent}%",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MetricCard(
                    label = lString(R.string.summary_duration),
                    value = formattedDuration,
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MetricCard(
                    label = lString(R.string.summary_hints),
                    value = snapshot.hintsUsed.toString(),
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        item(key = "summary_counts") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusCountPill(
                    icon = Icons.Filled.CheckCircle,
                    text = lString(R.string.summary_correct_label, snapshot.correctCount),
                    containerColor = statusColors.correctContainer,
                    contentColor = statusColors.correctText
                )
                StatusCountPill(
                    icon = Icons.Filled.SkipNext,
                    text = lString(R.string.summary_skipped_label, snapshot.skippedCount),
                    containerColor = statusColors.skippedContainer,
                    contentColor = statusColors.skippedText
                )
                StatusCountPill(
                    icon = Icons.Filled.Close,
                    text = lString(R.string.summary_wrong_label, snapshot.wrongCount),
                    containerColor = statusColors.wrongContainer,
                    contentColor = statusColors.wrongText
                )
                if (hesitationCount > 0) {
                    StatusCountPill(
                        icon = Icons.Outlined.HourglassTop,
                        text = lString(R.string.summary_hesitations_label, hesitationCount),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Continue remaining ayat when reciting a partial Surah range
        if (endAyah < surah.ayahCount && onContinueNextRange != null) {
            item(key = "continue_remaining_ayat") {
                FilledTonalButton(
                    onClick = onContinueNextRange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("summary_continue_remaining_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lString(R.string.summary_continue_remaining, endAyah + 1, surah.ayahCount),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Smart Fade next-pass prompt
        if (hideMode == HideMode.SMART_FADE && smartFadeLevel < SmartFadePlanner.MAX_LEVEL) {
            item(key = "smart_fade_next_pass") {
                FilledTonalButton(
                    onClick = onNextFadePass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("summary_next_fade_btn")
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(lString(R.string.smart_fade_next_pass_btn, smartFadeLevel + 1))
                }
            }
        }

        item(key = "mistakes_heading") {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = lString(R.string.summary_mistakes_heading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (mistakesByAyah.isEmpty()) {
            item(key = "no_mistakes") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = statusColors.correctContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = statusColors.correctText
                        )
                        Text(
                            text = lString(R.string.summary_no_mistakes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = statusColors.correctText
                        )
                    }
                }
            }
        } else {
            items(
                items = mistakesByAyah.entries.toList(),
                key = { it.key }
            ) { (ayahNum, ayahMistakes) ->
                MistakeAyahCard(
                    surahNumber = surah.number,
                    ayahNumber = ayahNum,
                    mistakes = ayahMistakes,
                    arabicFontOption = arabicFontOption,
                    scriptStyle = scriptStyle,
                    translation = translations[ayahNum],
                    translationMeta = translationMeta,
                    translationFontSizeSp = translationFontSizeSp,
                    onJumpToAyah = { onJumpToAyah(surah.number, ayahNum) },
                    onOpenFootnote = onOpenFootnote,
                    onOpenAboutTranslation = onOpenAboutTranslation
                )
            }
        }

        item(key = "summary_actions") {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onPracticeAgain,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("summary_practice_again_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.summary_practice_again),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onBackToReader,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("summary_back_to_reader_btn")
                ) {
                    Text(
                        text = lString(R.string.summary_back_to_reader),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                icon?.invoke()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusCountPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MistakeAyahCard(
    surahNumber: Int,
    ayahNumber: Int,
    mistakes: List<RecitationMistake>,
    arabicFontOption: ArabicFontOption,
    scriptStyle: ScriptStyle,
    translation: AyahTranslation?,
    translationMeta: TranslationMeta?,
    translationFontSizeSp: Float,
    onJumpToAyah: () -> Unit,
    onOpenFootnote: (ayah: Int, entries: List<FootnoteEntry>, selectedNumber: String) -> Unit,
    onOpenAboutTranslation: (TranslationMeta) -> Unit
) {
    val statusColors = recitationStatusColors
    val arabicFontFamily = resolveArabicFontFamily(arabicFontOption)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mistake_ayah_card_$ayahNumber")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$surahNumber:$ayahNumber · ${lString(R.string.reader_ayah_label, ayahNumber)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onJumpToAyah,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("jump_to_ayah_$ayahNumber")
                ) {
                    Text(lString(R.string.summary_jump_to_ayah))
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    mistakes.forEach { mistake ->
                        val isWrong = mistake.status == WordStatus.WRONG
                        val bg = if (isWrong) statusColors.wrongContainer else statusColors.skippedContainer
                        val fg = if (isWrong) statusColors.wrongText else statusColors.skippedText
                        val icon = if (isWrong) Icons.Filled.Close else Icons.Filled.SkipNext
                        val statusLabel = if (isWrong) {
                            lString(R.string.recite_word_status_wrong)
                        } else {
                            lString(R.string.recite_word_status_skipped)
                        }

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = bg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = QuranScriptFormatter.format(mistake.displayWord, scriptStyle),
                                    fontFamily = arabicFontFamily,
                                    fontSize = 22.sp,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        letterSpacing = 0.sp,
                                        localeList = LocaleList("ar")
                                    ),
                                    color = fg
                                )
                                Icon(
                                    imageVector = icon,
                                    contentDescription = statusLabel,
                                    tint = fg,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (translation != null && translationMeta != null) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                AyahTranslationBlock(
                    translation = translation,
                    meta = translationMeta,
                    onOpenFootnote = onOpenFootnote,
                    onOpenAboutTranslation = onOpenAboutTranslation,
                    showAttribution = false,
                    showFullFooterActions = false,
                    translationFontSizeSp = translationFontSizeSp
                )
            }
        }
    }
}
