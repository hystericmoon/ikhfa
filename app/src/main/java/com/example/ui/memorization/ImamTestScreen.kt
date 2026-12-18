package com.example.ui.memorization

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import kotlin.random.Random

/**
 * Verse-Start Prompt ("Imam Test" / Random Ayat Quiz):
 * Picks a random ayah from Juz 30, any Juz, or user's memorized ayat, shows/plays the opening
 * prompt words, and launches live Hide-Mode recitation to continue the next 3-5 ayat!
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var currentPromptAyah by remember { mutableStateOf<Ayah?>(null) }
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
            currentPromptAyah = pool[Random.nextInt(pool.size)]
            revealAnswer = false
        }
    }

    LaunchedEffect(allAyat, selectedJuz) {
        if (allAyat.isNotEmpty() && currentPromptAyah == null) {
            pickRandomPrompt()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioPlayer.stop()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            audioPlayer.stop()
                            onNavigateBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("imam_test_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = lString(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = lString(R.string.imam_test_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Scope selector: Memorized / Juz 30..1
                item(key = "imam_scope") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = lString(R.string.imam_test_scope_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (memorizedPairs.isNotEmpty()) {
                                item(key = "imam_scope_memorized") {
                                    FilterChip(
                                        selected = selectedJuz == 0,
                                        onClick = {
                                            selectedJuz = 0
                                            currentPromptAyah = null
                                        },
                                        label = { Text(lString(R.string.imam_test_memorized_only)) },
                                        colors = ikhfaFilterChipColors(),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                            items((30 downTo 1).toList(), key = { "imam_juz_$it" }) { j ->
                                FilterChip(
                                    selected = selectedJuz == j,
                                    onClick = {
                                        selectedJuz = j
                                        currentPromptAyah = null
                                    },
                                    label = { Text(lString(R.string.filter_juz_label, j)) },
                                    colors = ikhfaFilterChipColors(),
                                    modifier = Modifier.minimumInteractiveComponentSize()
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
                            FilterChip(
                                selected = promptWordCount == words,
                                onClick = { promptWordCount = words },
                                label = { Text(lString(R.string.imam_test_prompt_words, words)) },
                                colors = ikhfaFilterChipColors(),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        listOf(2, 3, 5).forEach { span ->
                            FilterChip(
                                selected = continueAyatCount == span,
                                onClick = { continueAyatCount = span },
                                label = { Text(lString(R.string.imam_test_continue_ayat, span)) },
                                colors = ikhfaFilterChipColors(),
                                modifier = Modifier.minimumInteractiveComponentSize()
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
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("imam_prompt_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = lString(R.string.imam_test_continue_from),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = QuranScriptFormatter.format(
                                            if (revealAnswer) prompt.displayText else openingText,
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
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (revealAnswer && surah != null) {
                                    Text(
                                        text = "${surah.transliteration} · ${surah.number}:${prompt.ayah}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            audioPlayer.playSingleAyahOnce(
                                                surah = prompt.surah,
                                                ayah = prompt.ayah,
                                                maxDurationMs = 3_000L
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = lString(R.string.imam_test_hear_prompt),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { revealAnswer = !revealAnswer },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = if (revealAnswer) lString(R.string.imam_test_hide_ref)
                                            else lString(R.string.imam_test_reveal_ref),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        audioPlayer.stop()
                                        onLaunchRecitePrompt(prompt.surah, prompt.ayah, endAyah)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("imam_test_recite_btn")
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = lString(R.string.imam_test_recite_continue),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = pickRandomPrompt,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("imam_test_next_random_btn")
                                ) {
                                    Icon(Icons.Outlined.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = lString(R.string.imam_test_another_prompt),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
