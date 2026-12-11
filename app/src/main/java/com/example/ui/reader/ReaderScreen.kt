package com.example.ui.reader

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pending
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Ayah
import com.example.data.AyahTranslation
import com.example.data.EveryAyahAudioPlayer
import com.example.data.FootnoteEntry
import com.example.data.ReaderLayoutMode
import com.example.data.ReaderPreferences
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.data.TafsirRepository
import com.example.data.TranslationMeta
import com.example.memorization.AyahNoteEntity
import com.example.memorization.MemorizationStatus
import com.example.recognition.TajweedCoachEngine
import com.example.ui.components.AboutTranslationSheet
import com.example.ui.components.AyahNoteSheet
import com.example.ui.components.AyahTranslationBlock
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.FootnoteBottomSheet
import com.example.ui.components.MutashabihatComparisonSheet
import com.example.ui.components.SurahTranslationFooterCard
import com.example.ui.components.TafsirBottomSheet
import com.example.ui.components.VoiceCompareSheet
import com.example.ui.components.WordInspectionRequest
import com.example.ui.components.WordInspectorSheet
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.recitationStatusColors
import com.example.ui.theme.tajweedColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    audioPlayer: EveryAyahAudioPlayer,
    tafsirRepository: TafsirRepository,
    tajweedCoachEngine: TajweedCoachEngine,
    preferences: ReaderPreferences,
    onToggleLayoutMode: (ReaderLayoutMode) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPauseGapChange: (Float) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToSurah: (Int) -> Unit,
    onJumpToSurahAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenCommuteMode: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val mutashabihatState by viewModel.mutashabihatSheetState.collectAsStateWithLifecycle()
    val wordOccurrences by viewModel.wordOccurrences.collectAsStateWithLifecycle()
    val audioState by audioPlayer.state.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val localizedResources = LocalLocalizedResources.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var activeFootnoteSheet by remember { mutableStateOf<Triple<Int, List<FootnoteEntry>, String>?>(null) }
    var activeAboutTranslation by remember { mutableStateOf<TranslationMeta?>(null) }
    var activeWordInspection by remember { mutableStateOf<WordInspectionRequest?>(null) }
    var activeTafsirAyah by remember { mutableStateOf<Ayah?>(null) }
    var activeVoiceCompareAyah by remember { mutableStateOf<Ayah?>(null) }
    var activeNoteAyah by remember { mutableStateOf<Ayah?>(null) }
    var showMarkSurahDialog by rememberSaveable { mutableStateOf(false) }

    // Keep screen awake while reading if enabled in preferences
    DisposableEffect(preferences.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (preferences.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(preferences.selectedTranslationKey) {
        viewModel.syncTranslationKey(preferences.selectedTranslationKey)
    }

    val successState = uiState as? ReaderUiState.Success

    LaunchedEffect(successState?.surah?.number, successState?.initialAyah) {
        if (successState != null && successState.initialAyah > 1) {
            listState.scrollToItem(index = successState.initialAyah)
        }
    }

    val currentVisibleJuz by remember(successState) {
        derivedStateOf {
            val state = successState ?: return@derivedStateOf null
            val ayahIndex = (listState.firstVisibleItemIndex - 1)
                .coerceIn(0, (state.ayat.size - 1).coerceAtLeast(0))
            state.ayat.getOrNull(ayahIndex)?.juz ?: state.surah.juzNumbers.firstOrNull()
        }
    }

    val isAudioActive = audioState.surah != null
    val isMushafMode = preferences.readerLayoutMode == ReaderLayoutMode.MUSHAF_PAGE

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = lString(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                title = {
                    if (successState != null) {
                        Column {
                            Text(
                                text = if (isMushafMode && successState.activeMushafPage != null) {
                                    lString(R.string.mushaf_page_title, successState.activeMushafPage.pageNumber)
                                } else {
                                    successState.surah.transliteration
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meaning = successState.surah.localizedMeaning(language)
                            val showMeaning = meaning.isNotBlank() &&
                                !meaning.equals(successState.surah.transliteration, ignoreCase = true)
                            val juzLabel = currentVisibleJuz?.let { lString(R.string.reader_juz_badge, it) }
                            val subtitleText = listOfNotNull(
                                meaning.takeIf { showMeaning },
                                juzLabel
                            ).joinToString(" · ")
                            if (subtitleText.isNotEmpty()) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    // Toggle between Ayah-by-Ayah View and 604-Page Madani Mushaf View
                    IconButton(
                        onClick = {
                            onToggleLayoutMode(
                                if (isMushafMode) ReaderLayoutMode.AYAH_BY_AYAH else ReaderLayoutMode.MUSHAF_PAGE
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reader_toggle_mushaf_btn")
                    ) {
                        Icon(
                            imageVector = if (isMushafMode) Icons.Outlined.ViewAgenda else Icons.Outlined.AutoStories,
                            contentDescription = lString(R.string.cd_toggle_mushaf_view),
                            tint = if (isMushafMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (successState != null) {
                        IconButton(
                            onClick = {
                                onOpenRecite(
                                    successState.surah.number,
                                    1,
                                    minOf(7, successState.surah.ayahCount)
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reader_recite_icon_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = lString(R.string.cd_recite_surah),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenAppearance,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("appearance_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FormatSize,
                            contentDescription = lString(R.string.cd_appearance),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onOpenAbout,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("about_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = lString(R.string.cd_about),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (isAudioActive && successState != null) {
                val playingSurahInfo = audioState.surah?.let { successState.surahMap[it] } ?: successState.surah
                ListenPlayerBar(
                    audioState = audioState,
                    surahName = playingSurahInfo.transliteration,
                    maxAyahInSurah = playingSurahInfo.ayahCount,
                    onTogglePlayPause = { audioPlayer.togglePlayPause() },
                    onPrevAyah = { audioPlayer.previousAyah() },
                    onNextAyah = { audioPlayer.nextAyah() },
                    onStop = { audioPlayer.stop() },
                    onCycleRepeat = { audioPlayer.setRepeatPerAyah(it) },
                    onToggleLoopRange = { audioPlayer.setLoopRange(it) },
                    onCycleSpeed = { spd ->
                        audioPlayer.setPlaybackSpeed(spd)
                        onPlaybackSpeedChange(spd)
                    },
                    onCyclePauseGap = { gap ->
                        audioPlayer.setPauseToRepeatFactor(gap)
                        onPauseGapChange(gap)
                    },
                    onApplyRange = { start, end ->
                        audioPlayer.playRange(playingSurahInfo.number, start, end)
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = uiState) {
                is ReaderUiState.Loading -> {
                    ExpressiveLoadingBox(
                        caption = lString(R.string.loading_quran),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                    )
                }

                is ReaderUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = lString(R.string.error_loading_quran),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadSurah() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reader_retry_button")
                        ) {
                            Text(lString(R.string.action_retry))
                        }
                    }
                }

                is ReaderUiState.Success -> {
                    val navBarBottom = if (isAudioActive) {
                        16.dp
                    } else {
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 104.dp
                    }

                    if (isMushafMode && state.activeMushafPage != null) {
                        MushafPageView(
                            page = state.activeMushafPage,
                            surahMap = state.surahMap,
                            preferences = preferences,
                            playingSurah = audioState.surah,
                            playingAyah = audioState.currentAyah,
                            bottomPaddingDp = navBarBottom,
                            onNavigatePage = viewModel::navigateMushafPage,
                            onTapWord = { ayah, wIdx ->
                                activeWordInspection = WordInspectionRequest(ayah, wIdx)
                                viewModel.inspectWordOccurrences(ayah, wIdx)
                            },
                            onRecitePage = { sNum, startA, endA ->
                                audioPlayer.stop()
                                onOpenRecite(sNum, startA, endA)
                            },
                            onPlayPageAudio = { sNum, startA, endA ->
                                audioPlayer.playRange(sNum, startA, endA)
                            }
                        )
                    } else {
                        val activeBookmark = preferences.bookmark
                        val cachedCount = remember(
                            state.surah.number,
                            preferences.selectedReciter,
                            audioState.downloadProgress
                        ) {
                            audioPlayer.countCachedAyat(
                                preferences.selectedReciter,
                                state.surah.number,
                                state.surah.ayahCount
                            )
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                                .testTag("reader_ayah_list"),
                            contentPadding = PaddingValues(bottom = navBarBottom)
                        ) {
                            item(key = "surah_header_${state.surah.number}") {
                                SurahOpeningHeader(
                                    surah = state.surah,
                                    preferences = preferences,
                                    cachedAudioCount = cachedCount,
                                    downloadProgress = audioState.downloadProgress,
                                    onReciteClick = {
                                        onOpenRecite(
                                            state.surah.number,
                                            1,
                                            minOf(7, state.surah.ayahCount)
                                        )
                                    },
                                    onCommuteClick = {
                                        audioPlayer.stop()
                                        onOpenCommuteMode(
                                            state.surah.number,
                                            1,
                                            minOf(7, state.surah.ayahCount)
                                        )
                                    },
                                    onListenClick = {
                                        audioPlayer.playRange(
                                            surah = state.surah.number,
                                            startAyah = 1,
                                            endAyah = state.surah.ayahCount
                                        )
                                    },
                                    onDownloadClick = {
                                        audioPlayer.downloadSurahForOffline(
                                            surah = state.surah.number,
                                            ayahCount = state.surah.ayahCount,
                                            reciter = preferences.selectedReciter
                                        )
                                    },
                                    onMarkSurahClick = { showMarkSurahDialog = true }
                                )
                            }

                            items(
                                items = state.ayat,
                                key = { "${it.surah}:${it.ayah}" }
                            ) { ayah ->
                                val isBookmarked = activeBookmark != null &&
                                    activeBookmark.surahNumber == ayah.surah &&
                                    activeBookmark.ayahNumber == ayah.ayah
                                val isPlayingThisAyah = audioState.surah == ayah.surah &&
                                    audioState.currentAyah == ayah.ayah
                                val memStatus = state.memorizationStatuses[ayah.ayah]
                                    ?: MemorizationStatus.NOT_STARTED
                                val similarCount = if (preferences.mutashabihatAlertsEnabled) {
                                    state.similarCountsByAyah[ayah.ayah] ?: 0
                                } else {
                                    0
                                }

                                AyahReaderItem(
                                    ayah = ayah,
                                    preferences = preferences,
                                    isBookmarked = isBookmarked,
                                    isPlayingAudio = isPlayingThisAyah,
                                    memorizationStatus = memStatus,
                                    similarCount = similarCount,
                                    ayahNote = state.ayahNotes[ayah.ayah],
                                    translation = state.translations[ayah.ayah],
                                    translationMeta = state.translationMeta,
                                    onTapWord = { wordIdx ->
                                        activeWordInspection = WordInspectionRequest(ayah, wordIdx)
                                        viewModel.inspectWordOccurrences(ayah, wordIdx)
                                    },
                                    onOpenMutashabihat = { viewModel.openMutashabihatForAyah(ayah) },
                                    onPlayClick = {
                                        audioPlayer.playSingleAyah(
                                            surah = ayah.surah,
                                            ayah = ayah.ayah,
                                            totalAyatInSurah = state.surah.ayahCount
                                        )
                                    },
                                    onMemorizationCycle = {
                                        viewModel.cycleAyahMemorization(ayah, memStatus)
                                    },
                                    onBookmarkClick = {
                                        viewModel.bookmarkAyah(ayah.ayah)
                                        val savedMsg = localizedResources.getString(
                                            R.string.reader_bookmark_saved,
                                            state.surah.transliteration,
                                            ayah.ayah
                                        )
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = savedMsg,
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    },
                                    onOpenTafsir = { activeTafsirAyah = ayah },
                                    onOpenVoiceCompare = {
                                        audioPlayer.stop()
                                        activeVoiceCompareAyah = ayah
                                    },
                                    onOpenNote = { activeNoteAyah = ayah },
                                    onOpenFootnote = { ayahNum, entries, num ->
                                        activeFootnoteSheet = Triple(ayahNum, entries, num)
                                    },
                                    onOpenAboutTranslation = { meta -> activeAboutTranslation = meta }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }

                            if (state.translationMeta != null && state.translations.isNotEmpty()) {
                                item(key = "surah_translation_attribution_${state.surah.number}") {
                                    SurahTranslationFooterCard(
                                        meta = state.translationMeta,
                                        surahNumber = state.surah.number,
                                        onOpenAboutTranslation = { meta -> activeAboutTranslation = meta }
                                    )
                                }
                            }

                            item(key = "surah_footer_${state.surah.number}") {
                                SurahFooterNavigation(
                                    hasPrevious = state.hasPreviousSurah,
                                    hasNext = state.hasNextSurah,
                                    onPrevious = { onNavigateToSurah(state.surah.number - 1) },
                                    onNext = { onNavigateToSurah(state.surah.number + 1) }
                                )
                            }
                        }
                    }

                    // Material 3 Expressive HorizontalFloatingToolbar when Listen bar is collapsed
                    if (!isAudioActive) {
                        val toolbarNavPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        HorizontalFloatingToolbar(
                            expanded = true,
                            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                                toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                toolbarContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = toolbarNavPadding + 16.dp)
                                .shadow(6.dp, FloatingToolbarDefaults.ContainerShape)
                                .testTag("reader_floating_toolbar"),
                            content = {
                                IconButton(
                                    onClick = {
                                        audioPlayer.playRange(
                                            surah = state.surah.number,
                                            startAyah = 1,
                                            endAyah = state.surah.ayahCount
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = lString(R.string.reader_listen_btn)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onOpenRecite(
                                            state.surah.number,
                                            1,
                                            minOf(7, state.surah.ayahCount)
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = lString(R.string.reader_recite_btn)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        audioPlayer.stop()
                                        onOpenCommuteMode(
                                            state.surah.number,
                                            1,
                                            minOf(7, state.surah.ayahCount)
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("toolbar_commute_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Headphones,
                                        contentDescription = lString(R.string.commute_mode_short)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onToggleLayoutMode(
                                            if (isMushafMode) ReaderLayoutMode.AYAH_BY_AYAH else ReaderLayoutMode.MUSHAF_PAGE
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isMushafMode) Icons.Outlined.ViewAgenda else Icons.Outlined.AutoStories,
                                        contentDescription = lString(R.string.cd_toggle_mushaf_view)
                                    )
                                }
                                IconButton(
                                    onClick = onOpenAppearance,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FormatSize,
                                        contentDescription = lString(R.string.cd_appearance)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    activeFootnoteSheet?.let { (ayahNum, entries, selectedNum) ->
        FootnoteBottomSheet(
            ayahNumber = ayahNum,
            entries = entries,
            selectedNumber = selectedNum,
            meta = successState?.translationMeta,
            onDismiss = { activeFootnoteSheet = null }
        )
    }

    activeAboutTranslation?.let { meta ->
        AboutTranslationSheet(
            meta = meta,
            onDismiss = { activeAboutTranslation = null }
        )
    }

    activeWordInspection?.let { req ->
        val heatmap = successState?.wordHeatmaps?.get(req.ayah.ayah to req.wordIndex)
        val simCount = successState?.similarCountsByAyah?.get(req.ayah.ayah) ?: 0
        val surahMap = successState?.surahMap.orEmpty()
        WordInspectorSheet(
            request = req,
            arabicFontOption = preferences.arabicFontOption,
            heatmap = heatmap,
            similarCount = simCount,
            wordOccurrences = wordOccurrences,
            surahNameLookup = { s -> surahMap[s]?.transliteration ?: "Surah $s" },
            onJumpToAyah = onJumpToSurahAyah,
            onPlayAyahAudio = {
                audioPlayer.playSingleAyahOnce(req.ayah.surah, req.ayah.ayah)
            },
            onOpenMutashabihat = {
                activeWordInspection = null
                viewModel.clearWordOccurrences()
                viewModel.openMutashabihatForAyah(req.ayah)
            },
            onDismiss = {
                activeWordInspection = null
                viewModel.clearWordOccurrences()
            }
        )
    }

    mutashabihatState?.let { (sourceAyah, matches) ->
        val surahMap = successState?.surahMap.orEmpty()
        MutashabihatComparisonSheet(
            sourceAyah = sourceAyah,
            sourceSurahName = surahMap[sourceAyah.surah]?.transliteration ?: "Surah ${sourceAyah.surah}",
            matches = matches,
            surahNameLookup = { s -> surahMap[s]?.transliteration ?: "Surah $s" },
            arabicFontOption = preferences.arabicFontOption,
            onJumpToAyah = onJumpToSurahAyah,
            onDismiss = viewModel::dismissMutashabihat
        )
    }

    activeTafsirAyah?.let { ayah ->
        val sName = successState?.surahMap?.get(ayah.surah)?.transliteration ?: "Surah ${ayah.surah}"
        TafsirBottomSheet(
            ayah = ayah,
            surahLabel = sName,
            tafsirRepository = tafsirRepository,
            preferences = preferences,
            onDismiss = { activeTafsirAyah = null }
        )
    }

    activeVoiceCompareAyah?.let { ayah ->
        val sName = successState?.surahMap?.get(ayah.surah)?.transliteration ?: "Surah ${ayah.surah}"
        VoiceCompareSheet(
            ayah = ayah,
            surahLabel = sName,
            audioPlayer = audioPlayer,
            tajweedCoachEngine = tajweedCoachEngine,
            preferences = preferences,
            onDismiss = { activeVoiceCompareAyah = null }
        )
    }

    activeNoteAyah?.let { ayah ->
        val sName = successState?.surahMap?.get(ayah.surah)?.transliteration ?: "Surah ${ayah.surah}"
        AyahNoteSheet(
            ayah = ayah,
            surahLabel = sName,
            existingNote = successState?.ayahNotes?.get(ayah.ayah),
            arabicFontOption = preferences.arabicFontOption,
            onSave = { text, tag -> viewModel.saveAyahNote(ayah.ayah, text, tag) },
            onDelete = { viewModel.deleteAyahNote(ayah.ayah) },
            onDismiss = { activeNoteAyah = null }
        )
    }

    if (showMarkSurahDialog && successState != null) {
        MarkSurahStatusDialog(
            surahName = successState.surah.transliteration,
            onSelect = { status ->
                showMarkSurahDialog = false
                viewModel.setWholeSurahMemorization(status)
            },
            onDismiss = { showMarkSurahDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SurahOpeningHeader(
    surah: SurahInfo,
    preferences: ReaderPreferences,
    cachedAudioCount: Int,
    downloadProgress: Pair<Int, Int>?,
    onReciteClick: () -> Unit,
    onCommuteClick: () -> Unit,
    onListenClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onMarkSurahClick: () -> Unit
) {
    val language = LocalAppLanguage.current
    val revelationLabel = when (surah.revelationType) {
        RevelationType.MECCAN -> lString(R.string.revelation_meccan)
        RevelationType.MEDINAN -> lString(R.string.revelation_medinan)
    }

    val meaning = surah.localizedMeaning(language)
    val subtitleLine = if (meaning.isNotBlank() && !meaning.equals(surah.transliteration, ignoreCase = true)) {
        "${surah.transliteration} — $meaning"
    } else {
        surah.transliteration
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = "${surah.number} · $revelationLabel · ${lString(R.string.surah_ayah_count, surah.ayahCount)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = surah.arabicName,
                fontFamily = AmiriFontFamily,
                fontSize = 32.sp,
                lineHeight = 42.sp,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                    localeList = LocaleList("ar")
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = subtitleLine,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            var reciteSplitMenuExpanded by remember { mutableStateOf(false) }
            Box {
                SplitButtonLayout(
                    leadingButton = {
                        SplitButtonDefaults.LeadingButton(
                            onClick = onReciteClick,
                            modifier = Modifier.testTag("header_recite_btn")
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lString(R.string.reader_recite_btn))
                        }
                    },
                    trailingButton = {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (reciteSplitMenuExpanded) 180f else 0f,
                            label = "split_chevron_rot"
                        )
                        SplitButtonDefaults.TrailingButton(
                            checked = reciteSplitMenuExpanded,
                            onCheckedChange = { reciteSplitMenuExpanded = it },
                            modifier = Modifier.testTag("header_recite_split_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = lString(R.string.cd_recite_options),
                                modifier = Modifier
                                    .size(SplitButtonDefaults.TrailingIconSize)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }
                )
                DropdownMenu(
                    expanded = reciteSplitMenuExpanded,
                    onDismissRequest = { reciteSplitMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(lString(R.string.reader_recite_btn)) },
                        leadingIcon = { Icon(Icons.Filled.Mic, contentDescription = null) },
                        onClick = {
                            reciteSplitMenuExpanded = false
                            onReciteClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(lString(R.string.commute_mode_title)) },
                        leadingIcon = { Icon(Icons.Filled.Headphones, contentDescription = null) },
                        onClick = {
                            reciteSplitMenuExpanded = false
                            onCommuteClick()
                        }
                    )
                }
            }

            FilledTonalButton(
                onClick = onListenClick,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.testTag("header_listen_btn")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(lString(R.string.reader_listen_btn))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                onClick = onMarkSurahClick,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("header_mark_surah_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = lString(R.string.reader_mark_surah),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                onClick = onDownloadClick,
                enabled = downloadProgress == null,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.testTag("header_download_audio_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = lString(R.string.cd_download_surah_audio),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (downloadProgress != null) {
                            lString(R.string.reader_downloading_audio, downloadProgress.first, downloadProgress.second)
                        } else {
                            lString(R.string.reader_cached_count, cachedAudioCount, surah.ayahCount)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (!surah.bismillah.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            val bismillahSize = (preferences.arabicFontSizeSp * 0.92f).coerceIn(22f, 40f)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = surah.bismillah,
                    fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                    fontSize = bismillahSize.sp,
                    lineHeight = (bismillahSize * 1.75f).sp,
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

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahReaderItem(
    ayah: Ayah,
    preferences: ReaderPreferences,
    isBookmarked: Boolean,
    isPlayingAudio: Boolean,
    memorizationStatus: MemorizationStatus,
    similarCount: Int,
    ayahNote: AyahNoteEntity?,
    translation: AyahTranslation?,
    translationMeta: TranslationMeta?,
    onTapWord: (Int) -> Unit,
    onOpenMutashabihat: () -> Unit,
    onPlayClick: () -> Unit,
    onMemorizationCycle: () -> Unit,
    onBookmarkClick: () -> Unit,
    onOpenTafsir: () -> Unit,
    onOpenVoiceCompare: () -> Unit,
    onOpenNote: () -> Unit,
    onOpenFootnote: (ayah: Int, entries: List<FootnoteEntry>, selectedNumber: String) -> Unit,
    onOpenAboutTranslation: (TranslationMeta) -> Unit
) {
    val statusColors = recitationStatusColors
    val tColors = tajweedColors
    val fontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
    val containerColor = when {
        isPlayingAudio -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        isBookmarked -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> MaterialTheme.colorScheme.background
    }

    val (memIcon, memLabel, memTint) = when (memorizationStatus) {
        MemorizationStatus.MEMORIZED -> Triple(
            Icons.Filled.CheckCircle,
            lString(R.string.status_memorized),
            statusColors.correctText
        )
        MemorizationStatus.MEMORIZING -> Triple(
            Icons.Outlined.Pending,
            lString(R.string.status_memorizing),
            MaterialTheme.colorScheme.secondary
        )
        MemorizationStatus.NOT_STARTED -> Triple(
            Icons.Outlined.RadioButtonUnchecked,
            lString(R.string.status_not_started),
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    val memCd = lString(R.string.cd_memorization_status, ayah.ayah)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("ayah_item_${ayah.ayah}")
    ) {
        // Uncrowded Top Metadata & Primary Controls Row (3 actions max on right so Juz NEVER wraps)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (isBookmarked) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ) {
                    Text(
                        text = "${ayah.surah}:${ayah.ayah}",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                        color = if (isBookmarked) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = lString(R.string.reader_juz_badge, ayah.juz),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                if (isBookmarked) {
                    Text(
                        text = "· ${lString(R.string.reader_bookmarked_badge)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    onClick = onMemorizationCycle,
                    shape = MaterialTheme.shapes.small,
                    color = if (memorizationStatus == MemorizationStatus.MEMORIZED) {
                        statusColors.correctContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .semantics { contentDescription = "$memCd: $memLabel" }
                        .testTag("memorization_ayah_${ayah.ayah}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = memIcon,
                            contentDescription = null,
                            tint = memTint,
                            modifier = Modifier.size(16.dp)
                        )
                        if (memorizationStatus != MemorizationStatus.NOT_STARTED) {
                            Text(
                                text = memLabel,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                color = memTint
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onPlayClick,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("play_ayah_${ayah.ayah}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = lString(R.string.cd_play_ayah, ayah.ayah),
                        tint = if (isPlayingAudio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onBookmarkClick,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("bookmark_ayah_${ayah.ayah}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) {
                            lString(R.string.cd_bookmarked_ayah, ayah.ayah)
                        } else {
                            lString(R.string.cd_bookmark_ayah, ayah.ayah)
                        },
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Hero RTL Uthmani Arabic words — tappable for Word Inspector, optional WCAG Tajweed coloring
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(preferences.wordSpacingDp.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ayah.displayWords.forEachIndexed { wIdx, word ->
                    val styled = remember(word, preferences.tajweedColorsEnabled, tColors) {
                        buildTajweedAnnotatedString(
                            text = word,
                            enabled = preferences.tajweedColorsEnabled,
                            colors = tColors
                        )
                    }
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
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .clickable { onTapWord(wIdx) }
                            .padding(horizontal = 2.dp)
                    )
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

        // Quieter LTR QuranEnc translation below the Arabic hero (when enabled in Reader)
        if (translation != null && translationMeta != null) {
            AyahTranslationBlock(
                translation = translation,
                meta = translationMeta,
                onOpenFootnote = onOpenFootnote,
                onOpenAboutTranslation = onOpenAboutTranslation,
                showAttribution = false,
                showFullFooterActions = false,
                translationFontSizeSp = preferences.translationFontSizeSp
            )
        }

        // Pinned Personal Mnemonic / Tadabbur Note Card
        if (ayahNote != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                onClick = onOpenNote,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.StickyNote2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (ayahNote.tag == "TADABBUR") {
                                lString(R.string.ayah_note_tag_tadabbur)
                            } else {
                                lString(R.string.ayah_note_tag_mnemonic)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = ayahNote.noteText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Clean, clearly labeled Study Actions Strip (Tafsir, Voice, Note, Similar)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val tafsirCd = lString(R.string.cd_open_tafsir, ayah.ayah)
            AyahStudyActionChip(
                icon = Icons.Outlined.MenuBook,
                label = lString(R.string.reader_action_tafsir),
                contentDescription = tafsirCd,
                highlighted = false,
                onClick = onOpenTafsir,
                testTag = "tafsir_ayah_${ayah.ayah}"
            )
            val voiceCd = lString(R.string.cd_voice_compare_ayah, ayah.ayah)
            AyahStudyActionChip(
                icon = Icons.Outlined.GraphicEq,
                label = lString(R.string.reader_action_voice),
                contentDescription = voiceCd,
                highlighted = false,
                onClick = onOpenVoiceCompare,
                testTag = "voice_compare_ayah_${ayah.ayah}"
            )
            val noteCd = lString(R.string.cd_ayah_note, ayah.ayah)
            AyahStudyActionChip(
                icon = if (ayahNote != null) Icons.Filled.StickyNote2 else Icons.Outlined.EditNote,
                label = lString(R.string.reader_action_note),
                contentDescription = noteCd,
                highlighted = ayahNote != null,
                onClick = onOpenNote,
                testTag = "note_ayah_${ayah.ayah}"
            )
            if (similarCount > 0) {
                AyahStudyActionChip(
                    icon = Icons.Outlined.CompareArrows,
                    label = lString(R.string.mutashabihat_pill, similarCount),
                    contentDescription = lString(R.string.mutashabihat_pill, similarCount),
                    highlighted = true,
                    onClick = onOpenMutashabihat,
                    testTag = "mutashabihat_pill_${ayah.ayah}"
                )
            }
        }
    }
}

@Composable
private fun AyahStudyActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                softWrap = false,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MarkSurahStatusDialog(
    surahName: String,
    onSelect: (MemorizationStatus) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${lString(R.string.reader_mark_surah)} · $surahName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSelect(MemorizationStatus.MEMORIZING) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.status_memorizing))
                }
                Button(
                    onClick = { onSelect(MemorizationStatus.MEMORIZED) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.status_memorized))
                }
                TextButton(
                    onClick = { onSelect(MemorizationStatus.NOT_STARTED) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.status_not_started))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(lString(R.string.action_close))
            }
        }
    )
}

@Composable
private fun SurahFooterNavigation(
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (hasPrevious) {
            OutlinedButton(
                onClick = onPrevious,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("prev_surah_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = lString(R.string.cd_previous_surah),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = lString(R.string.reader_prev_surah_btn),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        if (hasNext) {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("next_surah_button")
            ) {
                Text(
                    text = lString(R.string.reader_next_surah_btn),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = lString(R.string.cd_next_surah),
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
