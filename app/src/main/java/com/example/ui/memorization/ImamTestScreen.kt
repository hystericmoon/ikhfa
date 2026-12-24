package com.example.ui.memorization

import com.example.ui.components.rememberQuranDrawText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Ayah
import com.example.data.EveryAyahAudioPlayer
import com.example.data.QuranRepository
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.ui.LocalBottomDockClearance
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassScreenCanvas
import com.example.ui.components.GlassTopBar
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import kotlin.random.Random

/**
 * Verse-Start Prompt ("Imam Test" / Random Ayat Quiz):
 * Picks a random ayah from Juz 30, any Juz, or user's memorized ayat, shows/plays the opening
 * prompt words, and launches live Hide-Mode recitation to continue the next 3-5 ayat!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImamTestScreen(
    quranRepository: QuranRepository,
    audioPlayer: EveryAyahAudioPlayer,
    preferences: ReaderPreferences,
    memorizedPairs: Set<Pair<Int, Int>>,
    onLaunchRecitePrompt: (surah: Int, startAyah: Int, endAyah: Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    var selectedJuz by rememberSaveable { mutableIntStateOf(30) } // 0 = Memorized Only, 1..30 = Juz
    var promptWordCount by rememberSaveable { mutableIntStateOf(3) }
    var continueAyatCount by rememberSaveable { mutableIntStateOf(3) }
    var allAyat by remember { mutableStateOf<List<Ayah>>(emptyList()) }
    var surahMap by remember { mutableStateOf<Map<Int, SurahInfo>>(emptyMap()) }
    // Saved as numbers so the prompt survives a trip to Recite and back
    var promptSurah by rememberSaveable { mutableIntStateOf(0) }
    var promptAyah by rememberSaveable { mutableIntStateOf(0) }
    val currentPromptAyah = remember(allAyat, promptSurah, promptAyah) {
        allAyat.firstOrNull { it.surah == promptSurah && it.ayah == promptAyah }
    }
    var revealAnswer by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        surahMap = quranRepository.getSurahs().associateBy { it.number }
        allAyat = quranRepository.getAllAyat()
    }

    val pickRandomPrompt: () -> Unit = {
        val pool = when {
            selectedJuz == 0 && memorizedPairs.isNotEmpty() ->
                allAyat.filter { (it.surah to it.ayah) in memorizedPairs }
            selectedJuz in 1..30 ->
                allAyat.filter { it.juz == selectedJuz }
            else -> allAyat
        }
        if (pool.isNotEmpty()) {
            val picked = pool[Random.nextInt(pool.size)]
            promptSurah = picked.surah
            promptAyah = picked.ayah
            revealAnswer = false
        }
    }

    LaunchedEffect(allAyat, selectedJuz) {
        if (allAyat.isNotEmpty() && promptSurah == 0) {
            pickRandomPrompt()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioPlayer.stop()
        }
    }

    GlassScreenCanvas { backdrop, tokens ->
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = lString(R.string.imam_test_title),
                onNavigateBack = {
                    audioPlayer.stop()
                    onNavigateBack()
                },
                backIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                backContentDescription = lString(R.string.cd_back),
                backTestTag = "imam_test_back_btn",
                backdrop = backdrop,
                tokens = tokens
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val bottomDockClearance = LocalBottomDockClearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = if (bottomDockClearance > 0.dp) bottomDockClearance + 20.dp else navBarBottom + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "imam_desc") {
                        Text(
                            text = lString(R.string.imam_test_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.mutedInk
                        )
                    }

                    // Scope selector: Memorized / Juz 30..1
                    item(key = "imam_scope") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = lString(R.string.imam_test_scope_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.primaryInk
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (memorizedPairs.isNotEmpty()) {
                                    item(key = "imam_scope_memorized") {
                                        GlassPillButton(
                                            text = lString(R.string.imam_test_memorized_only),
                                            selected = selectedJuz == 0,
                                            onClick = {
                                                selectedJuz = 0
                                                pickRandomPrompt()
                                            },
                                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                items((30 downTo 1).toList(), key = { "imam_juz_$it" }) { j ->
                                    GlassPillButton(
                                        text = lString(R.string.filter_juz_label, j),
                                        selected = selectedJuz == j,
                                        onClick = {
                                            selectedJuz = j
                                            pickRandomPrompt()
                                        },
                                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Prompt length & response range customization
                    item(key = "imam_custom") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(2, 3, 4).forEach { words ->
                                GlassPillButton(
                                    text = lString(R.string.imam_test_prompt_words, words),
                                    selected = promptWordCount == words,
                                    onClick = { promptWordCount = words },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            listOf(2, 3, 5).forEach { span ->
                                GlassPillButton(
                                    text = lString(R.string.imam_test_continue_ayat, span),
                                    selected = continueAyatCount == span,
                                    onClick = { continueAyatCount = span },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Active Prompt Card
                    currentPromptAyah?.let { prompt ->
                        val surah = surahMap[prompt.surah]
                        val openingText = prompt.displayWords.take(promptWordCount).joinToString(" ") + " …"
                        val endAyah = minOf(prompt.ayah + continueAyatCount - 1, surah?.ayahCount ?: prompt.ayah)

                        item(key = "imam_prompt_card") {
                            GlassCard(
                                cornerRadius = 30.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("imam_prompt_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    GlassPillBadge(
                                        text = lString(R.string.imam_test_continue_from),
                                        highlighted = true
                                    )

                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = rememberQuranDrawText(
                                                QuranScriptFormatter.format(
                                                    if (revealAnswer) prompt.displayText else openingText,
                                                    preferences.scriptStyle
                                                ),
                                                preferences.arabicFontOption,
                                                preferences.scriptStyle
                                            ),
                                            fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                                            fontSize = preferences.arabicFontSizeSp.sp,
                                            lineHeight = (preferences.arabicFontSizeSp * 2.0f).sp,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Normal,
                                                letterSpacing = 0.sp,
                                                localeList = LocaleList("ar")
                                            ),
                                            color = tokens.cardPrimaryInk,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    if (revealAnswer && surah != null) {
                                        GlassPillBadge(
                                            text = "${surah.transliteration} · ${surah.number}:${prompt.ayah}"
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GlassPillButton(
                                            text = lString(R.string.imam_test_hear_prompt),
                                            leadingIcon = Icons.Filled.PlayArrow,
                                            selected = true,
                                            onClick = {
                                                audioPlayer.playSingleAyahOnce(
                                                    surah = prompt.surah,
                                                    ayah = prompt.ayah,
                                                    maxDurationMs = 3_000L
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )

                                        GlassPillButton(
                                            text = if (revealAnswer) lString(R.string.imam_test_hide_ref)
                                            else lString(R.string.imam_test_reveal_ref),
                                            onClick = { revealAnswer = !revealAnswer },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    GlassPillButton(
                                        text = lString(R.string.imam_test_recite_continue),
                                        leadingIcon = Icons.Filled.Mic,
                                        emphasized = true,
                                        onClick = {
                                            audioPlayer.stop()
                                            onLaunchRecitePrompt(prompt.surah, prompt.ayah, endAyah)
                                        },
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "imam_test_recite_btn"
                                    )

                                    GlassPillButton(
                                        text = lString(R.string.imam_test_another_prompt),
                                        leadingIcon = Icons.Outlined.Casino,
                                        onClick = pickRandomPrompt,
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "imam_test_next_random_btn"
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
