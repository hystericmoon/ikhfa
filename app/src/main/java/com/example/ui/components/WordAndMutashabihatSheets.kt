package com.example.ui.components

import com.example.data.ScriptStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.align.MutashabihMatch
import com.example.align.TajweedAnalyzer
import com.example.align.TajweedRule
import com.example.align.WordOccurrenceResult
import com.example.data.ArabicFontOption
import com.example.data.Ayah
import com.example.memorization.WordHeatmapEntity
import com.example.ui.localization.lString
import com.example.ui.theme.tajweedColors

data class WordInspectionRequest(
    val ayah: Ayah,
    val wordIndex: Int
)

/**
 * Word-by-word inspector sheet showing Uthmani & Simple-Clean script, detected Tajweed rules,
 * personal mistake/peek/hesitation history, audio playback, and similar-verse shortcut.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordInspectorSheet(
    request: WordInspectionRequest,
    arabicFontOption: ArabicFontOption,
    heatmap: WordHeatmapEntity?,
    similarCount: Int,
    wordOccurrences: WordOccurrenceResult? = null,
    surahNameLookup: (Int) -> String = { "Surah $it" },
    onJumpToAyah: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    onPlayAyahAudio: () -> Unit,
    onOpenMutashabihat: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tColors = tajweedColors
    val displayWord = request.ayah.displayWords.getOrElse(request.wordIndex) { "" }
    val matchWord = request.ayah.matchWords.getOrElse(request.wordIndex) { "" }
    val tajweedRules = remember(displayWord) { TajweedAnalyzer.detectRulesInWord(displayWord) }
    val styledWord = remember(displayWord, tColors, arabicFontOption) {
        buildTajweedAnnotatedString(displayWord, enabled = true, colors = tColors, font = arabicFontOption)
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${request.ayah.surah}:${request.ayah.ayah} · ${lString(R.string.word_inspector_title, request.wordIndex + 1)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            // Hero Arabic word with Tajweed coloring
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = styledWord,
                            fontFamily = resolveArabicFontFamily(arabicFontOption),
                            fontSize = 44.sp,
                            lineHeight = 72.sp,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                localeList = LocaleList("ar")
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${lString(R.string.word_inspector_simple_label)}: $matchWord",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Detected Tajweed rules in this word
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = lString(R.string.word_inspector_tajweed_heading),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (tajweedRules.isEmpty()) {
                    Text(
                        text = lString(R.string.word_inspector_no_tajweed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tajweedRules.forEach { rule ->
                            val color = tajweedColorFor(rule, tColors)
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Text(
                                        text = tajweedRuleLabel(rule),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Personal Mistake / Hesitation history for this word
            if (heatmap != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = lString(R.string.word_inspector_history_heading),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lString(
                                R.string.word_inspector_history_stats,
                                heatmap.wrongCount + heatmap.skipCount,
                                heatmap.peekCount,
                                heatmap.hesitationCount,
                                heatmap.cleanStreak
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlayAyahAudio,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.word_inspector_listen_ayah),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (similarCount > 0) {
                    OutlinedButton(
                        onClick = onOpenMutashabihat,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lString(R.string.mutashabihat_pill, similarCount),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Cross-Verse Quranic Word Occurrence Finder
            if (wordOccurrences != null && wordOccurrences.totalOccurrences > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lString(
                            R.string.word_occurrence_heading,
                            wordOccurrences.totalOccurrences
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (wordOccurrences.hits.isEmpty()) {
                        Text(
                            text = lString(R.string.word_occurrence_unique_here),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val arabicFont = resolveArabicFontFamily(arabicFontOption)
                        wordOccurrences.hits.take(10).forEach { hit ->
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onJumpToAyah(hit.surah, hit.ayah)
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${surahNameLookup(hit.surah)} · ${hit.surah}:${hit.ayah}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = lString(R.string.summary_jump_to_ayah),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    val startIdx = (hit.wordIndex - 3).coerceAtLeast(0)
                                    val endIdx = (hit.wordIndex + 4).coerceAtMost(hit.displayWords.size)
                                    val snippetWords = hit.displayWords.subList(startIdx, endIdx)
                                    val highlightOffset = hit.wordIndex - startIdx
                                    HighlightedDiffVerse(
                                        words = snippetWords,
                                        diffIndices = setOf(highlightOffset),
                                        fontFamily = arabicFont,
                                        arabicFontOption = arabicFontOption
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Side-by-side Mutashabihat (Similar Verses) comparison sheet highlighting exact differing words.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MutashabihatComparisonSheet(
    sourceAyah: Ayah,
    sourceSurahName: String,
    matches: List<MutashabihMatch>,
    surahNameLookup: (Int) -> String,
    arabicFontOption: ArabicFontOption,
    onJumpToAyah: (surah: Int, ayah: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fontFamily = resolveArabicFontFamily(arabicFontOption)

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lString(R.string.mutashabihat_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$sourceSurahName ${sourceAyah.surah}:${sourceAyah.ayah}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            Text(
                text = lString(R.string.mutashabihat_diff_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            matches.forEach { match ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${surahNameLookup(match.targetSurah)} (${match.targetSurah}:${match.targetAyah})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = lString(R.string.mutashabihat_similarity_pct, match.similarityPercent),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onJumpToAyah(match.targetSurah, match.targetAyah)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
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

                        // Current verse with differing words highlighted
                        Text(
                            text = "$sourceSurahName ${sourceAyah.surah}:${sourceAyah.ayah}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HighlightedDiffVerse(
                            words = sourceAyah.displayWords,
                            diffIndices = match.differingIndicesInSource,
                            fontFamily = fontFamily,
                            arabicFontOption = arabicFontOption
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Similar verse with differing words highlighted
                        Text(
                            text = "${surahNameLookup(match.targetSurah)} ${match.targetSurah}:${match.targetAyah}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HighlightedDiffVerse(
                            words = match.targetDisplayWords,
                            diffIndices = match.differingIndicesInTarget,
                            fontFamily = fontFamily,
                            arabicFontOption = arabicFontOption
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HighlightedDiffVerse(
    words: List<String>,
    diffIndices: Set<Int>,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    arabicFontOption: ArabicFontOption
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            words.forEachIndexed { idx, word ->
                val isDiff = idx in diffIndices
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (isDiff) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ) {
                    Text(
                        text = rememberQuranDrawText(word, arabicFontOption, ScriptStyle.UTHMANI),
                        fontFamily = fontFamily,
                        fontSize = 22.sp,
                        lineHeight = 38.sp,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        textDecoration = if (isDiff) TextDecoration.Underline else TextDecoration.None,
                        color = if (isDiff) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun tajweedRuleLabel(rule: TajweedRule): String = when (rule) {
    TajweedRule.GHUNNAH -> lString(R.string.tajweed_ghunnah)
    TajweedRule.QALQALAH -> lString(R.string.tajweed_qalqalah)
    TajweedRule.MADD -> lString(R.string.tajweed_madd)
    TajweedRule.IKHFA -> lString(R.string.tajweed_ikhfa)
    TajweedRule.IDGHAM -> lString(R.string.tajweed_idgham)
}
