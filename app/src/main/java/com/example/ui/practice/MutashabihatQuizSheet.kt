package com.example.ui.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Ayah
import com.example.data.MutashabihTrapKind
import com.example.data.MutashabihTrapPair
import com.example.data.MutashabihatTrapsRepository
import com.example.data.QuranRepository
import com.example.data.SurahInfo
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomEmpty
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.theme.AmiriQuranFontFamily

/** Interactive Confusable Verses (Mutashabihat) quiz sheet backed by `mutashabihat_traps.json.gz`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MutashabihatQuizSheet(
    trapsRepository: MutashabihatTrapsRepository,
    quranRepository: QuranRepository,
    surahMap: Map<Int, SurahInfo>,
    onReadAyah: (surah: Int, ayah: Int) -> Unit,
    onReciteAyah: (surah: Int, ayah: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = roomColors()
    var filterIndex by remember { mutableIntStateOf(0) } // 0=All, 1=Endings, 2=Openings
    var allTraps by remember { mutableStateOf<List<MutashabihTrapPair>?>(null) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedChoice by remember { mutableIntStateOf(-1) }
    var scoreCorrect by remember { mutableIntStateOf(0) }
    var scoreTotal by remember { mutableIntStateOf(0) }
    var loadedPair by remember { mutableStateOf<Pair<Ayah?, Ayah?>>(null to null) }

    LaunchedEffect(trapsRepository) {
        allTraps = trapsRepository.getAllTraps()
    }

    val filteredTraps = remember(allTraps, filterIndex) {
        val base = allTraps.orEmpty()
        when (filterIndex) {
            1 -> base.filter { it.kind == MutashabihTrapKind.ENDING }
            2 -> base.filter { it.kind == MutashabihTrapKind.OPENING }
            else -> base
        }
    }

    val currentTrap = filteredTraps.getOrNull(
        if (filteredTraps.isEmpty()) 0 else currentIndex % filteredTraps.size
    )

    // Deterministic swap so correct option alternates cleanly
    val correctChoiceIndex = (currentIndex % 2)

    LaunchedEffect(currentTrap) {
        selectedChoice = -1
        if (currentTrap == null) {
            loadedPair = null to null
        } else {
            val a1 = quranRepository.getAyatForSurah(currentTrap.surah1).firstOrNull { it.ayah == currentTrap.ayah1 }
            val a2 = quranRepository.getAyatForSurah(currentTrap.surah2).firstOrNull { it.ayah == currentTrap.ayah2 }
            loadedPair = a1 to a2
        }
    }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.trap_quiz_title),
        action = if (currentTrap != null && selectedChoice >= 0) {
            {
                RoomButton(
                    text = lString(R.string.trap_quiz_next),
                    onClick = { currentIndex++ },
                    modifier = Modifier.fillMaxWidth().testTag("trap_quiz_next_btn")
                )
            }
        } else null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RoomChoice(
                options = listOf(
                    lString(R.string.trap_filter_all),
                    lString(R.string.trap_filter_ending),
                    lString(R.string.trap_filter_opening)
                ),
                selected = filterIndex,
                onSelect = {
                    filterIndex = it
                    currentIndex = 0
                },
                testTags = listOf("trap_filter_all", "trap_filter_ending", "trap_filter_opening")
            )

            if (scoreTotal > 0) {
                Text(
                    text = lString(R.string.trap_quiz_score, scoreCorrect, scoreTotal),
                    style = RoomType.Small,
                    color = colors.accent
                )
            }

            when {
                allTraps == null -> RoomLoading()
                currentTrap == null -> RoomEmpty(
                    title = lString(R.string.trap_quiz_empty),
                    message = lString(R.string.trap_card_body)
                )
                else -> {
                    val (ayah1, ayah2) = loadedPair
                    if (ayah1 == null || ayah2 == null) {
                        RoomLoading()
                    } else {
                        val surah1Name = surahMap[ayah1.surah]?.transliteration ?: "Surah ${ayah1.surah}"
                        val surah2Name = surahMap[ayah2.surah]?.transliteration ?: "Surah ${ayah2.surah}"
                        val answered = selectedChoice >= 0
                        val kindText = when (currentTrap.kind) {
                            MutashabihTrapKind.ENDING -> lString(R.string.trap_kind_ending)
                            MutashabihTrapKind.OPENING -> lString(R.string.trap_kind_opening)
                            MutashabihTrapKind.INTERIOR -> lString(R.string.trap_kind_interior)
                        }

                        Text(
                            text = lString(R.string.trap_quiz_prompt, kindText),
                            style = RoomType.Body,
                            color = colors.ink
                        )

                        // Reference wording card (highlights differing words once answered)
                        val highlighted = remember(ayah1, currentTrap.diffIndices1, answered, colors.accent) {
                            buildAnnotatedString {
                                ayah1.displayWords.forEachIndexed { idx, word ->
                                    if (idx > 0) append(' ')
                                    if (answered && idx in currentTrap.diffIndices1) {
                                        pushStyle(
                                            SpanStyle(
                                                color = colors.accent,
                                                fontWeight = FontWeight.Bold,
                                                textDecoration = TextDecoration.Underline
                                            )
                                        )
                                        append(word)
                                        pop()
                                    } else {
                                        append(word)
                                    }
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = highlighted,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 26.sp,
                                lineHeight = 46.sp,
                                color = colors.ink,
                                textAlign = TextAlign.Center,
                                style = RoomType.Body.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.lifted)
                                    .padding(16.dp)
                            )
                        }

                        val optionA = if (correctChoiceIndex == 0) {
                            "$surah1Name ${ayah1.surah}:${ayah1.ayah}"
                        } else {
                            "$surah2Name ${ayah2.surah}:${ayah2.ayah}"
                        }
                        val optionB = if (correctChoiceIndex == 1) {
                            "$surah1Name ${ayah1.surah}:${ayah1.ayah}"
                        } else {
                            "$surah2Name ${ayah2.surah}:${ayah2.ayah}"
                        }

                        RoomButton(
                            text = optionA,
                            onClick = {
                                if (!answered) {
                                    selectedChoice = 0
                                    scoreTotal++
                                    if (correctChoiceIndex == 0) scoreCorrect++
                                }
                            },
                            style = if (answered && correctChoiceIndex == 0) RoomButtonStyle.PRIMARY else RoomButtonStyle.SECONDARY,
                            icon = if (answered && correctChoiceIndex == 0) RoomIcons.Check else null,
                            modifier = Modifier.fillMaxWidth().testTag("trap_choice_0")
                        )
                        RoomButton(
                            text = optionB,
                            onClick = {
                                if (!answered) {
                                    selectedChoice = 1
                                    scoreTotal++
                                    if (correctChoiceIndex == 1) scoreCorrect++
                                }
                            },
                            style = if (answered && correctChoiceIndex == 1) RoomButtonStyle.PRIMARY else RoomButtonStyle.SECONDARY,
                            icon = if (answered && correctChoiceIndex == 1) RoomIcons.Check else null,
                            modifier = Modifier.fillMaxWidth().testTag("trap_choice_1")
                        )

                        if (answered) {
                            val isRight = selectedChoice == correctChoiceIndex
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.lifted)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isRight) lString(R.string.trap_quiz_correct)
                                    else lString(R.string.trap_quiz_compare_note, surah2Name, ayah2.ayah),
                                    style = RoomType.RowTitle,
                                    color = if (isRight) colors.accent else colors.ink
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = ayah2.displayText,
                                        fontFamily = AmiriQuranFontFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 40.sp,
                                        color = colors.muted,
                                        textAlign = TextAlign.Right,
                                        style = RoomType.Small.copy(
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RoomButtonRow {
                                        RoomButton(
                                            text = lString(R.string.trap_action_read),
                                            onClick = {
                                                onDismiss()
                                                onReadAyah(ayah1.surah, ayah1.ayah)
                                            },
                                            style = RoomButtonStyle.SECONDARY,
                                            icon = RoomIcons.Tafsir
                                        )
                                        RoomButton(
                                            text = lString(R.string.trap_action_recite),
                                            onClick = {
                                                onDismiss()
                                                onReciteAyah(ayah1.surah, ayah1.ayah)
                                            },
                                            style = RoomButtonStyle.SECONDARY,
                                            icon = RoomIcons.Mic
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
}
