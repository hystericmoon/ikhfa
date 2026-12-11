package com.example.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.align.PageAnchorAnalyzer
import com.example.align.PageAnchorZone
import com.example.data.Ayah
import com.example.data.MushafPageContent
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.ui.components.ExpressiveConnectedToggleGroup
import com.example.ui.components.ExpressiveToggleOption
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.tajweedColors

private enum class PageAnchorViewMode {
    READ,
    HIGHLIGHT,
    RECALL
}

/**
 * Authentic 604-page Madani Mushaf Page View with continuous RTL verse flow,
 * Memory Palace Page-Anchor landmarks (Top / Middle / Bottom), interactive word tapping,
 * Tajweed toggle support, Juz & Hizb header, page jump dialog, and one-tap "Recite this page".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MushafPageView(
    page: MushafPageContent,
    surahMap: Map<Int, SurahInfo>,
    preferences: ReaderPreferences,
    playingSurah: Int?,
    playingAyah: Int?,
    bottomPaddingDp: androidx.compose.ui.unit.Dp,
    onNavigatePage: (Int) -> Unit,
    onTapWord: (Ayah, Int) -> Unit,
    onRecitePage: (surah: Int, startAyah: Int, endAyah: Int) -> Unit,
    onPlayPageAudio: (surah: Int, startAyah: Int, endAyah: Int) -> Unit
) {
    var showJumpDialog by rememberSaveable { mutableStateOf(false) }
    var anchorMode by rememberSaveable { mutableStateOf(PageAnchorViewMode.READ) }
    var peekedWordIndices by remember { mutableStateOf(emptySet<Int>()) }

    LaunchedEffect(page.pageNumber, anchorMode) {
        peekedWordIndices = emptySet()
    }

    val tColors = tajweedColors
    val fontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    val ayatGroupedBySurah = remember(page.ayat) {
        val groups = mutableListOf<Pair<Int, MutableList<Ayah>>>()
        for (a in page.ayat) {
            val last = groups.lastOrNull()
            if (last != null && last.first == a.surah) {
                last.second.add(a)
            } else {
                groups.add(a.surah to mutableListOf(a))
            }
        }
        groups
    }

    val totalWordsOnPage = remember(page.ayat) {
        page.ayat.sumOf { it.displayWords.size }
    }
    val pageAnchors = remember(totalWordsOnPage) {
        PageAnchorAnalyzer.computeAnchors(totalWordsOnPage = totalWordsOnPage, anchorWidth = 3)
    }

    val primarySurahGroup = ayatGroupedBySurah.firstOrNull()
    val peekWordCd = lString(R.string.cd_peek_hidden_word)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("mushaf_page_view"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPaddingDp + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mushaf Page Header (Page / Juz / Hizb + Jump + Memory Palace Anchor Mode + Recite Page)
        item(key = "mushaf_header_${page.pageNumber}") {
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
                        Text(
                            text = lString(R.string.mushaf_page_meta, page.pageNumber, page.juz, page.hizb),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { showJumpDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mushaf_jump_page_btn")
                        ) {
                            Text(lString(R.string.mushaf_jump_page))
                        }
                    }

                    // Material 3 Expressive Connected Toggle Group for Memory Palace Page Anchors
                    ExpressiveConnectedToggleGroup(
                        options = listOf(
                            ExpressiveToggleOption(
                                value = PageAnchorViewMode.READ,
                                label = lString(R.string.mushaf_anchor_read),
                                icon = Icons.Outlined.MenuBook,
                                testTag = "mushaf_mode_read"
                            ),
                            ExpressiveToggleOption(
                                value = PageAnchorViewMode.HIGHLIGHT,
                                label = lString(R.string.mushaf_anchor_highlight),
                                icon = Icons.Outlined.BookmarkAdded,
                                testTag = "mushaf_mode_highlight"
                            ),
                            ExpressiveToggleOption(
                                value = PageAnchorViewMode.RECALL,
                                label = lString(R.string.mushaf_anchor_recall),
                                icon = Icons.Outlined.Psychology,
                                testTag = "mushaf_mode_recall"
                            )
                        ),
                        selected = anchorMode,
                        onSelect = { anchorMode = it }
                    )

                    if (anchorMode != PageAnchorViewMode.READ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                AnchorLegendChip(
                                    label = lString(R.string.mushaf_anchor_top),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                AnchorLegendChip(
                                    label = lString(R.string.mushaf_anchor_mid),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                AnchorLegendChip(
                                    label = lString(R.string.mushaf_anchor_end),
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            if (anchorMode == PageAnchorViewMode.RECALL && peekedWordIndices.isNotEmpty()) {
                                TextButton(
                                    onClick = { peekedWordIndices = emptySet() },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(lString(R.string.mushaf_anchor_reset_peeks))
                                }
                            }
                        }
                    }

                    if (primarySurahGroup != null) {
                        val sNum = primarySurahGroup.first
                        val startA = primarySurahGroup.second.first().ayah
                        val endA = primarySurahGroup.second.last().ayah
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onRecitePage(sNum, startA, endA) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("mushaf_recite_page_btn")
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lString(R.string.mushaf_recite_page),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = { onPlayPageAudio(sNum, startA, endA) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lString(R.string.reader_listen_btn),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Authentic Mushaf Framed Page Card
        item(key = "mushaf_body_${page.pageNumber}") {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    var runningPageWordIdx = 0

                    ayatGroupedBySurah.forEach { (surahNum, surahAyat) ->
                        val surahInfo = surahMap[surahNum]
                        val startsAtAyah1 = surahAyat.firstOrNull()?.ayah == 1

                        if (startsAtAyah1 && surahInfo != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = surahInfo.arabicName,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 26.sp,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Normal,
                                                letterSpacing = 0.sp,
                                                localeList = LocaleList("ar")
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Text(
                                        text = "${surahInfo.number}. ${surahInfo.transliteration}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!surahInfo.bismillah.isNullOrBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = surahInfo.bismillah,
                                        fontFamily = fontFamily,
                                        fontSize = (preferences.arabicFontSizeSp * 0.88f).sp,
                                        lineHeight = (preferences.arabicFontSizeSp * 1.85f).sp,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Continuous RTL Mushaf Flow of words + ayah ornaments + Memory Palace Anchors
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(preferences.wordSpacingDp.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                surahAyat.forEach { ayah ->
                                    val isPlayingThis = playingSurah == ayah.surah && playingAyah == ayah.ayah
                                    ayah.displayWords.forEachIndexed { wIdx, word ->
                                        val globalPageIdx = runningPageWordIdx++
                                        val zone = if (anchorMode != PageAnchorViewMode.READ) {
                                            pageAnchors.zoneOf(globalPageIdx)
                                        } else {
                                            null
                                        }
                                        val isHiddenInRecall = anchorMode == PageAnchorViewMode.RECALL &&
                                            !PageAnchorAnalyzer.isWordVisibleInAnchorDrill(
                                                wordIndexOnPage = globalPageIdx,
                                                anchors = pageAnchors,
                                                peekedIndices = peekedWordIndices
                                            )

                                        if (isHiddenInRecall) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .clip(MaterialTheme.shapes.small)
                                                    .clickable(role = Role.Button) {
                                                        peekedWordIndices = peekedWordIndices + globalPageIdx
                                                    }
                                                    .semantics { contentDescription = peekWordCd }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "•••",
                                                        fontSize = (preferences.arabicFontSizeSp * 0.65f).sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        } else {
                                            val styled = remember(word, preferences.tajweedColorsEnabled, tColors) {
                                                buildTajweedAnnotatedString(
                                                    text = word,
                                                    enabled = preferences.tajweedColorsEnabled,
                                                    colors = tColors
                                                )
                                            }
                                            val anchorBg = when (zone) {
                                                PageAnchorZone.TOP -> MaterialTheme.colorScheme.primaryContainer
                                                PageAnchorZone.MIDDLE -> MaterialTheme.colorScheme.secondaryContainer
                                                PageAnchorZone.BOTTOM -> MaterialTheme.colorScheme.tertiaryContainer
                                                null -> androidx.compose.ui.graphics.Color.Transparent
                                            }
                                            val anchorTextColor = when {
                                                zone == PageAnchorZone.TOP -> MaterialTheme.colorScheme.onPrimaryContainer
                                                zone == PageAnchorZone.MIDDLE -> MaterialTheme.colorScheme.onSecondaryContainer
                                                zone == PageAnchorZone.BOTTOM -> MaterialTheme.colorScheme.onTertiaryContainer
                                                isPlayingThis -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }

                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = anchorBg,
                                                modifier = Modifier
                                                    .clip(MaterialTheme.shapes.small)
                                                    .clickable { onTapWord(ayah, wIdx) }
                                            ) {
                                                Text(
                                                    text = styled,
                                                    fontFamily = fontFamily,
                                                    fontSize = preferences.arabicFontSizeSp.sp,
                                                    lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontWeight = FontWeight.Normal,
                                                        letterSpacing = 0.sp,
                                                        localeList = LocaleList("ar")
                                                    ),
                                                    color = anchorTextColor,
                                                    modifier = Modifier.padding(horizontal = if (zone != null) 6.dp else 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = formatArabicAyahMarker(ayah.ayah, preferences.ayahNumberStyle),
                                        fontFamily = fontFamily,
                                        fontSize = (preferences.arabicFontSizeSp * 0.85f).sp,
                                        lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "${page.pageNumber} / 604",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Previous / Next Mushaf Page navigation (RTL book ergonomics: Next page advances forward)
        item(key = "mushaf_nav_${page.pageNumber}") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onNavigatePage((page.pageNumber - 1).coerceAtLeast(1)) },
                    enabled = page.pageNumber > 1,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_prev_page_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.mushaf_prev_page),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { onNavigatePage((page.pageNumber + 1).coerceAtMost(604)) },
                    enabled = page.pageNumber < 604,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_next_page_btn")
                ) {
                    Text(
                        text = lString(R.string.mushaf_next_page),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showJumpDialog) {
        var pageInput by rememberSaveable { mutableStateOf(page.pageNumber.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text(lString(R.string.mushaf_jump_page_title)) },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
                    label = { Text("1–604") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = (pageInput.toIntOrNull() ?: page.pageNumber).coerceIn(1, 604)
                        showJumpDialog = false
                        onNavigatePage(target)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showJumpDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun AnchorLegendChip(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
