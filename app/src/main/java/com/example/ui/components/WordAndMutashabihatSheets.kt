package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.IkhfaAppGraph
import com.example.data.RootFamilyHit
import com.example.data.WordMeaningEntry
import com.example.ui.localization.LocalAppLanguage
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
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
import com.example.ui.room.Gem
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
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
    onPlayWordAudio: (() -> Unit)? = null,
    onOpenMutashabihat: () -> Unit,
    onDismiss: () -> Unit
) {
    val tColors = tajweedColors
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val appGraph = remember(context) { IkhfaAppGraph.get(context.applicationContext) }
    val displayWord = request.ayah.displayWords.getOrElse(request.wordIndex) { "" }
    val matchWord = request.ayah.matchWords.getOrElse(request.wordIndex) { "" }
    val tajweedRules = remember(displayWord) { TajweedAnalyzer.detectRulesInWord(displayWord) }
    val styledWord = remember(displayWord, tColors, arabicFontOption) {
        buildTajweedAnnotatedString(displayWord, enabled = true, colors = tColors, font = arabicFontOption)
    }
    var wordMeaning by remember { mutableStateOf<WordMeaningEntry?>(null) }
    var rootFamily by remember { mutableStateOf<List<RootFamilyHit>>(emptyList()) }
    LaunchedEffect(request.ayah.surah, request.ayah.ayah, request.wordIndex) {
        val entry = runCatching {
            appGraph.wordMeaningRepository.getWordMeaning(request.ayah.surah, request.ayah.ayah, request.wordIndex)
        }.getOrNull()
        wordMeaning = entry
        rootFamily = if (!entry?.root.isNullOrBlank()) {
            runCatching {
                appGraph.wordMeaningRepository.getRootFamily(entry.root, maxHits = 12)
                    .filterNot { it.surah == request.ayah.surah && it.ayah == request.ayah.ayah }
            }.getOrDefault(emptyList())
        } else emptyList()
    }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.word_inspector_title, request.wordIndex + 1),
        action = {
            if (similarCount > 0) {
                RoomButtonRow {
                    RoomButton(
                        text = lString(R.string.word_inspector_listen_ayah),
                        onClick = onPlayAyahAudio,
                        icon = RoomIcons.Play
                    )
                    RoomButton(
                        text = lString(R.string.mutashabihat_pill, similarCount),
                        onClick = onOpenMutashabihat,
                        style = RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.Tafsir
                    )
                }
            } else {
                RoomButton(
                    text = lString(R.string.word_inspector_listen_ayah),
                    onClick = onPlayAyahAudio,
                    icon = RoomIcons.Play,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) {
        val colors = roomColors()

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "${request.ayah.surah}:${request.ayah.ayah}",
                style = RoomType.Small,
                color = colors.muted
            )

            // Hero Arabic word with Tajweed coloring
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.lifted)
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = styledWord,
                        fontFamily = resolveArabicFontFamily(arabicFontOption),
                        fontSize = 44.sp,
                        lineHeight = 72.sp,
                        style = RoomType.Title.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = "${lString(R.string.word_inspector_simple_label)}: $matchWord",
                    style = RoomType.Small,
                    color = colors.muted
                )
                wordMeaning?.localizedMeaning(language)?.takeIf { it.isNotBlank() }?.let { gloss ->
                    Text(
                        text = gloss,
                        style = RoomType.RowTitle,
                        color = colors.accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp).testTag("word_inspector_meaning_text")
                    )
                }
                wordMeaning?.root?.takeIf { it.isNotBlank() }?.let { root ->
                    Text(
                        text = lString(R.string.word_inspector_root_label, root),
                        style = RoomType.Small,
                        color = colors.muted,
                        modifier = Modifier.testTag("word_inspector_root_text")
                    )
                }
                if (onPlayWordAudio != null) {
                    RoomButton(
                        text = lString(R.string.word_inspector_listen_word),
                        onClick = onPlayWordAudio,
                        style = RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.Play,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .testTag("word_inspector_play_word_btn")
                    )
                }
            }

            // Detected Tajweed rules in this word
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = lString(R.string.word_inspector_tajweed_heading),
                    style = RoomType.RowTitle,
                    color = colors.ink
                )
                if (tajweedRules.isEmpty()) {
                    Text(
                        text = lString(R.string.word_inspector_no_tajweed),
                        style = RoomType.Small,
                        color = colors.muted
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tajweedRules.forEach { rule ->
                            val ruleColor = tajweedColorFor(rule, tColors)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.lifted)
                                    .border(1.dp, colors.hairline, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Gem(size = 10.dp, color = ruleColor)
                                Text(
                                    text = tajweedRuleLabel(rule),
                                    style = RoomType.Small,
                                    color = colors.ink
                                )
                            }
                        }
                    }
                }
            }

            // Personal mistake / hesitation history for this word
            if (heatmap != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.lifted)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = lString(R.string.word_inspector_history_heading),
                        style = RoomType.Button,
                        color = colors.ink
                    )
                    Text(
                        text = lString(
                            R.string.word_inspector_history_stats,
                            heatmap.wrongCount + heatmap.skipCount,
                            heatmap.peekCount,
                            heatmap.hesitationCount,
                            heatmap.cleanStreak
                        ),
                        style = RoomType.Small,
                        color = colors.muted
                    )
                }
            }

            // Root-family related verses (lit up when word_meanings_roots.json.gz is bundled)
            if (rootFamily.isNotEmpty() && !wordMeaning?.root.isNullOrBlank()) {
                HorizontalDivider(color = colors.hairline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lString(R.string.word_inspector_root_family_heading, wordMeaning!!.root!!),
                        style = RoomType.RowTitle,
                        color = colors.ink
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rootFamily.take(8).forEach { hit ->
                            RoomButton(
                                text = "${surahNameLookup(hit.surah)} ${hit.surah}:${hit.ayah}",
                                onClick = {
                                    onDismiss()
                                    onJumpToAyah(hit.surah, hit.ayah)
                                },
                                style = RoomButtonStyle.SECONDARY
                            )
                        }
                    }
                }
            }

            // Cross-verse Quranic word occurrence finder
            if (wordOccurrences != null && wordOccurrences.totalOccurrences > 0) {
                HorizontalDivider(color = colors.hairline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lString(
                            R.string.word_occurrence_heading,
                            wordOccurrences.totalOccurrences
                        ),
                        style = RoomType.RowTitle,
                        color = colors.ink
                    )
                    if (wordOccurrences.hits.isEmpty()) {
                        Text(
                            text = lString(R.string.word_occurrence_unique_here),
                            style = RoomType.Small,
                            color = colors.muted
                        )
                    } else {
                        val arabicFont = resolveArabicFontFamily(arabicFontOption)
                        wordOccurrences.hits.take(10).forEach { hit ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.lifted)
                                    .clickable(role = Role.Button) {
                                        onDismiss()
                                        onJumpToAyah(hit.surah, hit.ayah)
                                    }
                                    .heightIn(min = 56.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${surahNameLookup(hit.surah)} · ${hit.surah}:${hit.ayah}",
                                        style = RoomType.Action,
                                        color = colors.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = RoomIcons.ChevronEnd,
                                        contentDescription = lString(R.string.summary_jump_to_ayah),
                                        tint = colors.muted,
                                        modifier = Modifier.size(18.dp)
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

/**
 * Side-by-side Mutashabihat (Similar Verses) comparison sheet highlighting exact differing words.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val fontFamily = resolveArabicFontFamily(arabicFontOption)

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.mutashabihat_sheet_title)
    ) {
        val colors = roomColors()

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$sourceSurahName ${sourceAyah.surah}:${sourceAyah.ayah}",
                    style = RoomType.Button,
                    color = colors.ink
                )
                Text(
                    text = lString(R.string.mutashabihat_diff_hint),
                    style = RoomType.Small,
                    color = colors.muted
                )
            }

            matches.forEachIndexed { index, match ->
                if (index > 0) HorizontalDivider(color = colors.hairline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.lifted)
                        .padding(16.dp),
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
                                style = RoomType.RowTitle,
                                color = colors.ink
                            )
                            Text(
                                text = lString(R.string.mutashabihat_similarity_pct, match.similarityPercent),
                                style = RoomType.Small,
                                color = colors.accent
                            )
                        }
                        RoomButton(
                            text = lString(R.string.summary_jump_to_ayah),
                            onClick = {
                                onDismiss()
                                onJumpToAyah(match.targetSurah, match.targetAyah)
                            },
                            style = RoomButtonStyle.TEXT,
                            icon = RoomIcons.ChevronEnd
                        )
                    }

                    Text(
                        text = "$sourceSurahName ${sourceAyah.surah}:${sourceAyah.ayah}",
                        style = RoomType.Small,
                        color = colors.muted
                    )
                    HighlightedDiffVerse(
                        words = sourceAyah.displayWords,
                        diffIndices = match.differingIndicesInSource,
                        fontFamily = fontFamily,
                        arabicFontOption = arabicFontOption
                    )

                    HorizontalDivider(color = colors.hairline)

                    Text(
                        text = "${surahNameLookup(match.targetSurah)} ${match.targetSurah}:${match.targetAyah}",
                        style = RoomType.Small,
                        color = colors.muted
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HighlightedDiffVerse(
    words: List<String>,
    diffIndices: Set<Int>,
    fontFamily: FontFamily,
    arabicFontOption: ArabicFontOption
) {
    val colors = roomColors()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            words.forEachIndexed { idx, word ->
                val isDiff = idx in diffIndices
                val chipModifier = if (isDiff) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.gold.copy(alpha = 0.34f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                } else {
                    Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                }
                Text(
                    text = rememberQuranDrawText(word, arabicFontOption),
                    fontFamily = fontFamily,
                    fontSize = 22.sp,
                    lineHeight = 38.sp,
                    style = RoomType.Body.copy(
                        fontWeight = if (isDiff) FontWeight.Bold else FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    textDecoration = if (isDiff) TextDecoration.Underline else TextDecoration.None,
                    color = colors.ink,
                    modifier = chipModifier
                )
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
