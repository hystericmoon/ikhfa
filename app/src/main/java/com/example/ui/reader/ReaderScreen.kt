package com.example.ui.reader

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pending
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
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
import com.example.data.MushafDisplayStyle
import com.example.data.QuranScriptFormatter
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
import com.example.ui.components.AyahLatinTransliterationBlock
import com.example.ui.components.AyahNoteSheet
import com.example.ui.components.AyahTranslationBlock
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.FootnoteBottomSheet
import com.example.ui.components.GlassInnerOrbButton
import com.example.ui.components.GlassPillButton
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.LocalPaperGlassBackdrop
import com.example.ui.components.MutashabihatComparisonSheet
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.components.SavedBookmarksSheet
import com.example.ui.components.SquircleShape
import com.example.ui.components.SurahTranslationFooterCard
import com.example.ui.components.TafsirBottomSheet
import com.example.ui.components.VoiceCompareSheet
import com.example.ui.components.WordInspectionRequest
import com.example.ui.components.WordInspectorSheet
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.enabledTajweedRules
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.components.opticalGlassBackdropSource
import com.example.ui.components.rememberOpticalGlassBackdrop
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ReadingSurfaceColors
import com.example.ui.theme.recitationStatusColors
import com.example.ui.theme.resolveReadingSurfaceColors
import com.example.ui.theme.tajweedColors
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.delay
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Dispatchers
import com.example.data.AudioPlaybackState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.produceState

private const val READING_POSITION_SETTLE_MS = 800L

private data class ReaderAudio(
    val surah: Int?,
    val currentAyah: Int?,
    val downloadProgress: Pair<Int, Int>?
)

private fun AudioPlaybackState.toReaderAudio() = ReaderAudio(surah, currentAyah, downloadProgress)

/** Collects the full playback state here so its frequent updates only recompose the player bar. */
@Composable
private fun ReaderListenBar(
    audioPlayer: EveryAyahAudioPlayer,
    surahMap: Map<Int, SurahInfo>,
    readerSurah: SurahInfo,
    surfaceColors: ReadingSurfaceColors,
    backdrop: OpticalGlassBackdrop,
    hazeState: dev.chrisbanes.haze.HazeState,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPauseGapChange: (Float) -> Unit
) {
    val audioState by audioPlayer.state.collectAsStateWithLifecycle()
    val playingSurahInfo = audioState.surah?.let { surahMap[it] } ?: readerSurah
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
        },
        surfaceColors = surfaceColors,
        backdrop = backdrop,
        hazeState = hazeState
    )
}

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    audioPlayer: EveryAyahAudioPlayer,
    tafsirRepository: TafsirRepository,
    tajweedCoachEngine: TajweedCoachEngine,
    preferences: ReaderPreferences,
    onToggleLayoutMode: (ReaderLayoutMode) -> Unit,
    onToggleMushafDisplayStyle: (MushafDisplayStyle) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPauseGapChange: (Float) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToSurah: (Int) -> Unit,
    onJumpToSurahAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenCommuteMode: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val mutashabihatState by viewModel.mutashabihatSheetState.collectAsStateWithLifecycle()
    val wordOccurrences by viewModel.wordOccurrences.collectAsStateWithLifecycle()
    // Only what the screen renders: position ticks and shadow-pause countdowns stay in the player bar.
    val audioState by remember(audioPlayer) {
        audioPlayer.state.map { it.toReaderAudio() }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = audioPlayer.state.value.toReaderAudio())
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
    var activeMushafAyahTranslation by remember { mutableStateOf<Pair<Ayah, Int>?>(null) }
    var showBookmarksSheet by rememberSaveable { mutableStateOf(false) }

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
    // Saving "last read" emits new preferences; content gets an instance that only changes when it matters.
    val contentPreferences = preferences.copy(bookmark = null).let { current -> remember(current) { current } }

    val isAudioActive = audioState.surah != null
    val isMushafMode = preferences.readerLayoutMode == ReaderLayoutMode.MUSHAF_PAGE

    // Once per navigation entry: returning from Settings/Recite or rotating keeps the reading position.
    var scrolledToStartOf by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(successState?.surah?.number, successState?.initialAyah) {
        if (successState == null) return@LaunchedEffect
        val target = "${successState.surah.number}:${successState.initialAyah}"
        if (scrolledToStartOf == target) return@LaunchedEffect
        if (successState.initialAyah > 1) {
            listState.scrollToItem(index = successState.initialAyah)
        }
        scrolledToStartOf = target
    }

    val lastRead by rememberUpdatedState(preferences.bookmark)

    // Last read, ayah layout: the first visible ayah once scrolling has settled.
    LaunchedEffect(successState?.surah?.number, isMushafMode) {
        val state = successState ?: return@LaunchedEffect
        if (isMushafMode || state.ayat.isEmpty()) return@LaunchedEffect
        var userScrolled = false
        snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }
            .onEach { (scrolling, _) -> if (scrolling) userScrolled = true }
            .debounce(READING_POSITION_SETTLE_MS)
            .filter { (scrolling, _) -> !scrolling }
            .map { (_, index) -> (index - 1).coerceIn(0, state.ayat.lastIndex) }
            .distinctUntilChanged()
            .collect { ayahIndex ->
                // Merely opening the same surah must not move the stored position.
                if (userScrolled || lastRead?.surahNumber != state.surah.number) {
                    viewModel.saveReadingPosition(state.surah.number, state.ayat[ayahIndex].ayah)
                }
            }
    }

    // Last read, mushaf layout: the first ayah of the settled page (which may be another surah).
    val mushafPage = successState?.activeMushafPage
    var openedMushafPage by rememberSaveable { mutableStateOf(0) }
    var hasTurnedMushafPage by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(mushafPage?.pageNumber, isMushafMode) {
        val state = successState ?: return@LaunchedEffect
        if (!isMushafMode || mushafPage == null) return@LaunchedEffect
        if (openedMushafPage == 0) openedMushafPage = mushafPage.pageNumber
        if (mushafPage.pageNumber != openedMushafPage) hasTurnedMushafPage = true
        delay(READING_POSITION_SETTLE_MS)
        if (hasTurnedMushafPage) {
            mushafPage.ayat.firstOrNull()?.let { viewModel.saveReadingPosition(it.surah, it.ayah) }
        } else if (lastRead?.surahNumber != state.surah.number) {
            viewModel.saveReadingPosition(state.surah.number, state.initialAyah)
        }
    }

    LaunchedEffect(
        audioState.surah,
        audioState.currentAyah,
        isMushafMode,
        successState?.surah?.number
    ) {
        val state = successState ?: return@LaunchedEffect
        val playingSurah = audioState.surah ?: return@LaunchedEffect
        val playingAyah = audioState.currentAyah ?: return@LaunchedEffect
        if (isMushafMode || playingSurah != state.surah.number) return@LaunchedEffect

        val ayahIdx = state.ayat.indexOfFirst { it.ayah == playingAyah }
        if (ayahIdx < 0) return@LaunchedEffect
        val targetIndex = ayahIdx + 1 // +1 accounts for SurahOpeningHeader at index 0

        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
        val viewportBottom = layoutInfo.viewportEndOffset
        val needsScroll = itemInfo == null ||
            itemInfo.offset < 0 ||
            (itemInfo.offset > 80 && itemInfo.offset + itemInfo.size > viewportBottom - 160)
        if (needsScroll) {
            listState.animateScrollToItem(index = targetIndex)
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

    val isAtTopOfSurah by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 64
        }
    }
    var isHeaderExpanded by rememberSaveable { mutableStateOf(true) }
    var manualExpandedWhileScrolled by remember { mutableStateOf(false) }

    LaunchedEffect(isMushafMode) {
        isHeaderExpanded = true
        manualExpandedWhileScrolled = false
    }

    LaunchedEffect(isAtTopOfSurah, isMushafMode) {
        if (!isMushafMode) {
            if (isAtTopOfSurah) {
                isHeaderExpanded = true
                manualExpandedWhileScrolled = false
            } else if (!manualExpandedWhileScrolled) {
                isHeaderExpanded = false
            }
        }
    }

    LaunchedEffect(listState, isMushafMode) {
        if (isMushafMode) return@LaunchedEffect
        snapshotFlow { listState.isScrollInProgress && !isAtTopOfSurah }
            .collect { scrollingBelowTop ->
                if (scrollingBelowTop) {
                    manualExpandedWhileScrolled = false
                    isHeaderExpanded = false
                }
            }
    }

    val surfaceColors = resolveReadingSurfaceColors(preferences.readingSurface)
    val hazeState = rememberHazeState()
    val readerBackdrop = rememberOpticalGlassBackdrop()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    CompositionLocalProvider(LocalPaperGlassBackdrop provides readerBackdrop) {
    Scaffold(
        containerColor = surfaceColors.canvasBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (isAudioActive && successState != null) {
                ReaderListenBar(
                    audioPlayer = audioPlayer,
                    surahMap = successState.surahMap,
                    readerSurah = successState.surah,
                    surfaceColors = surfaceColors,
                    backdrop = readerBackdrop,
                    hazeState = hazeState,
                    onPlaybackSpeedChange = onPlaybackSpeedChange,
                    onPauseGapChange = onPauseGapChange
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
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
                        navBarInsetBottom + 104.dp
                    }
                    val bookmarkedKeys = remember(preferences.savedBookmarks) {
                        preferences.savedBookmarks.map { it.surahNumber to it.ayahNumber }.toSet()
                    }
                    val mushafBottomClearance = if (isAudioActive) 8.dp else navBarInsetBottom + 76.dp

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfaceColors.canvasBackground)
                            .opticalGlassBackdropSource(readerBackdrop)
                            // API 33+ samples readerBackdrop instead.
                            .then(
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    Modifier.hazeSource(hazeState)
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (isMushafMode && state.activeMushafPage != null) {
                            MushafPageView(
                                page = state.activeMushafPage,
                                surahMap = state.surahMap,
                                preferences = contentPreferences,
                                playingSurah = audioState.surah,
                                playingAyah = audioState.currentAyah,
                                topHeaderClearanceDp = 64.dp,
                                bottomPaddingDp = mushafBottomClearance,
                                isHeaderExpanded = isHeaderExpanded,
                                onToggleHeader = { isHeaderExpanded = !isHeaderExpanded },
                                loadPage = viewModel::loadMushafPage,
                                peekPage = viewModel::peekMushafPage,
                                loadPageLineMap = { viewModel.loadMushafPageLineMap(it, preferences.scriptStyle) },
                                peekPageLineMap = { viewModel.peekMushafPageLineMap(it, preferences.scriptStyle) },
                                bookmarkedAyahKeys = bookmarkedKeys,
                                notedAyahKeys = state.allAyahNotes.keys,
                                onNavigatePage = viewModel::navigateMushafPage,
                                onToggleMushafDisplayStyle = onToggleMushafDisplayStyle,
                                onTapWord = { ayah, wIdx ->
                                    activeWordInspection = WordInspectionRequest(ayah, wIdx)
                                    viewModel.inspectWordOccurrences(ayah, wIdx)
                                },
                                onBookmarkAyah = { ayah ->
                                    val isBookmarked = preferences.isAyahBookmarked(ayah.surah, ayah.ayah)
                                    val added = viewModel.toggleBookmarkForAyah(ayah.surah, ayah.ayah, isBookmarked)
                                    val surahName = state.surahMap[ayah.surah]?.transliteration ?: "Surah ${ayah.surah}"
                                    val feedbackMsg = if (added) {
                                        localizedResources.getString(R.string.reader_bookmark_saved, surahName, ayah.ayah)
                                    } else {
                                        localizedResources.getString(R.string.reader_bookmark_removed, surahName, ayah.ayah)
                                    }
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            message = feedbackMsg,
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                },
                                onOpenAyahNote = { ayah -> activeNoteAyah = ayah },
                                onShareAyah = { ayah ->
                                    val surahName = state.surahMap[ayah.surah]?.transliteration ?: "Surah ${ayah.surah}"
                                    val arabicText = QuranScriptFormatter.formatDisplayWords(ayah, preferences.scriptStyle)
                                        .joinToString(" ")
                                    val chooserTitle = localizedResources.getString(R.string.mushaf_ayah_share_chooser)
                                    coroutineScope.launch {
                                        val (_, trans, _) = viewModel.loadTranslationForAyah(
                                            surah = ayah.surah,
                                            ayahNumber = ayah.ayah,
                                            translationKey = preferences.selectedTranslationKey
                                        )
                                        val shareBody = buildString {
                                            append(arabicText)
                                            if (!trans?.text.isNullOrBlank()) {
                                                append("\n\n")
                                                append(trans?.text?.trim())
                                            }
                                            append("\n— $surahName ${ayah.surah}:${ayah.ayah}")
                                        }
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareBody)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
                                        }
                                    }
                                },
                                onOpenAyahTranslation = { ayah, wordIdx ->
                                    activeMushafAyahTranslation = ayah to wordIdx
                                },
                                onPlayFromAyah = { ayah ->
                                    val maxAyah = state.surahMap[ayah.surah]?.ayahCount ?: ayah.ayah
                                    audioPlayer.playRange(
                                        surah = ayah.surah,
                                        startAyah = ayah.ayah,
                                        endAyah = maxAyah
                                    )
                                }
                            )
                        } else {
                            // One file check per ayah, so off the main thread.
                            val cachedCount by produceState(
                                0,
                                state.surah.number,
                                preferences.selectedReciter,
                                audioState.downloadProgress
                            ) {
                                value = withContext(Dispatchers.IO) {
                                    audioPlayer.countCachedAyat(
                                        preferences.selectedReciter,
                                        state.surah.number,
                                        state.surah.ayahCount
                                    )
                                }
                            }

                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp)
                                    .testTag("reader_ayah_list"),
                                contentPadding = PaddingValues(
                                    top = statusBarTop + 68.dp,
                                    bottom = navBarBottom
                                )
                            ) {
                                item(key = "surah_header_${state.surah.number}") {
                                    SurahOpeningHeader(
                                        surah = state.surah,
                                        preferences = contentPreferences,
                                        surfaceColors = surfaceColors,
                                        cachedAudioCount = cachedCount,
                                        downloadProgress = audioState.downloadProgress,
                                        onDownloadClick = {
                                            audioPlayer.downloadSurahForOffline(
                                                surah = state.surah.number,
                                                ayahCount = state.surah.ayahCount,
                                                reciter = preferences.selectedReciter
                                            )
                                        },
                                        onSelectSurahStatus = { status ->
                                            viewModel.setWholeSurahMemorization(status)
                                        }
                                    )
                                }

                                items(
                                    items = state.ayat,
                                    key = { "${it.surah}:${it.ayah}" },
                                    contentType = { "ayah" }
                                ) { ayah ->
                                    val isBookmarked = preferences.isAyahBookmarked(ayah.surah, ayah.ayah)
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
                                        preferences = contentPreferences,
                                        surfaceColors = surfaceColors,
                                        isBookmarked = isBookmarked,
                                        isPlayingAudio = isPlayingThisAyah,
                                        memorizationStatus = memStatus,
                                        similarCount = similarCount,
                                        ayahNote = state.ayahNotes[ayah.ayah],
                                        latinTransliteration = state.latinTransliterations[ayah.ayah],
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
                                            val added = viewModel.toggleBookmark(ayah.ayah, isBookmarked)
                                            val feedbackMsg = if (added) {
                                                localizedResources.getString(
                                                    R.string.reader_bookmark_saved,
                                                    state.surah.transliteration,
                                                    ayah.ayah
                                                )
                                            } else {
                                                localizedResources.getString(
                                                    R.string.reader_bookmark_removed,
                                                    state.surah.transliteration,
                                                    ayah.ayah
                                                )
                                            }
                                            coroutineScope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(
                                                    message = feedbackMsg,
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
                                        color = surfaceColors.hairlineBorder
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
                    }

                    // Liquid-glass bottom toolbar: Mushaf (with RTL page arrows) OR Ayah-by-Ayah
                    if (!isAudioActive) {
                        if (isMushafMode && state.activeMushafPage != null) {
                            val activePage = state.activeMushafPage
                            val pageRange = resolveMushafPagePrimaryRange(activePage)
                                ?: Triple(state.surah.number, 1, state.surah.ayahCount)
                            val (targetSurah, targetStart, targetEnd) = pageRange
                            MushafDockedActionBar(
                                currentPage = activePage.pageNumber,
                                surfaceColors = surfaceColors,
                                backdrop = readerBackdrop,
                                hazeState = hazeState,
                                onNextPage = {
                                    if (activePage.pageNumber < 604) {
                                        viewModel.navigateMushafPage(activePage.pageNumber + 1)
                                    }
                                },
                                onPrevPage = {
                                    if (activePage.pageNumber > 1) {
                                        viewModel.navigateMushafPage(activePage.pageNumber - 1)
                                    }
                                },
                                onListen = {
                                    audioPlayer.playRange(
                                        surah = targetSurah,
                                        startAyah = targetStart,
                                        endAyah = targetEnd
                                    )
                                },
                                onRecite = {
                                    audioPlayer.stop()
                                    onOpenRecite(targetSurah, targetStart, targetEnd)
                                },
                                onCommute = {
                                    audioPlayer.stop()
                                    onOpenCommuteMode(targetSurah, targetStart, targetEnd)
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = navBarInsetBottom + 12.dp)
                            )
                        } else if (!isMushafMode) {
                            val tuner = LocalGlassTunerState.current
                            val toolbarSpec = tuner?.toReaderChromeSpec(
                                isDarkSurface = surfaceColors.isDark,
                                chromeColor = surfaceColors.chromeBackground
                            )
                            OpticalGlassSurface(
                                shape = RoundedCornerShape(999.dp),
                                cornerRadius = 32.dp,
                                preset = OpticalGlassPreset.CRYSTAL,
                                accentTint = surfaceColors.chromeBackground,
                                backdrop = readerBackdrop,
                                hazeState = hazeState,
                                specOverride = toolbarSpec,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = navBarInsetBottom + 14.dp)
                                    .testTag("reader_floating_toolbar")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DockActionItem(
                                        icon = Icons.Filled.PlayArrow,
                                        label = lString(R.string.reader_listen_btn),
                                        tint = surfaceColors.primaryInk,
                                        onClick = {
                                            audioPlayer.playRange(
                                                surah = state.surah.number,
                                                startAyah = 1,
                                                endAyah = state.surah.ayahCount
                                            )
                                        },
                                        modifier = Modifier.testTag("toolbar_listen_btn")
                                    )
                                    DockActionItem(
                                        icon = Icons.Filled.Mic,
                                        label = lString(R.string.reader_recite_btn),
                                        tint = surfaceColors.ornamentAccent,
                                        onClick = {
                                            audioPlayer.stop()
                                            onOpenRecite(
                                                state.surah.number,
                                                1,
                                                state.surah.ayahCount
                                            )
                                        },
                                        modifier = Modifier.testTag("toolbar_recite_btn")
                                    )
                                    DockActionItem(
                                        icon = Icons.Filled.Headphones,
                                        label = lString(R.string.reader_dock_commute),
                                        tint = surfaceColors.primaryInk,
                                        onClick = {
                                            audioPlayer.stop()
                                            onOpenCommuteMode(
                                                state.surah.number,
                                                1,
                                                state.surah.ayahCount
                                            )
                                        },
                                        modifier = Modifier.testTag("toolbar_commute_btn")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Collapsing Transparent Floating Liquid-Glass Top Header
            val activePage = successState?.activeMushafPage
            val activePageSurah = remember(activePage, successState?.surahMap) {
                activePage?.let { resolveMushafPagePrimaryRange(it)?.first }
                    ?.let { successState?.surahMap?.get(it) }
            }
            val headerTitle = when {
                successState == null -> ""
                isMushafMode && activePage != null -> activePageSurah?.transliteration ?: successState.surah.transliteration
                else -> successState.surah.transliteration
            }
            val headerSubtitle = when {
                successState == null -> ""
                isMushafMode && activePage != null ->
                    "${lString(R.string.mushaf_page_title, activePage.pageNumber)} · ${lString(R.string.reader_juz_badge, activePage.juz)}"
                else -> {
                    val meaning = successState.surah.localizedMeaning(language)
                    val showMeaning = meaning.isNotBlank() &&
                        !meaning.equals(successState.surah.transliteration, ignoreCase = true)
                    val juzLabel = currentVisibleJuz?.let { lString(R.string.reader_juz_badge, it) }
                    listOfNotNull(meaning.takeIf { showMeaning }, juzLabel).joinToString(" · ")
                }
            }

            FloatingReaderGlassHeader(
                expanded = isHeaderExpanded,
                title = headerTitle,
                subtitle = headerSubtitle,
                isMushafMode = isMushafMode,
                hasSavedBookmarks = preferences.savedBookmarks.isNotEmpty(),
                surfaceColors = surfaceColors,
                backdrop = readerBackdrop,
                hazeState = hazeState,
                onExpand = {
                    isHeaderExpanded = true
                    if (!isMushafMode && !isAtTopOfSurah) {
                        manualExpandedWhileScrolled = true
                    }
                },
                onNavigateBack = onNavigateBack,
                onToggleMushaf = {
                    onToggleLayoutMode(
                        if (isMushafMode) ReaderLayoutMode.AYAH_BY_AYAH else ReaderLayoutMode.MUSHAF_PAGE
                    )
                },
                onOpenBookmarks = { showBookmarksSheet = true },
                onOpenAppearance = onOpenAppearance,
                onOpenSettings = onOpenSettings,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxWidth()
                    .statusBarsPadding()
            )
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
        // Both maps are keyed by ayah number within this reader's surah only.
        val ownSurahState = successState?.takeIf { it.surah.number == req.ayah.surah }
        val heatmap = ownSurahState?.wordHeatmaps?.get(req.ayah.ayah to req.wordIndex)
        val simCount = ownSurahState?.similarCountsByAyah?.get(req.ayah.ayah) ?: 0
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
        val existingNote = successState?.allAyahNotes?.get(ayah.surah to ayah.ayah)
            ?: if (ayah.surah == successState?.surah?.number) successState.ayahNotes[ayah.ayah] else null
        AyahNoteSheet(
            ayah = ayah,
            surahLabel = sName,
            existingNote = existingNote,
            arabicFontOption = preferences.arabicFontOption,
            onSave = { text, tag -> viewModel.saveAyahNoteForAyah(ayah.surah, ayah.ayah, text, tag) },
            onDelete = { viewModel.deleteAyahNoteForAyah(ayah.surah, ayah.ayah) },
            onDismiss = { activeNoteAyah = null }
        )
    }

    activeMushafAyahTranslation?.let { (ayah, wordIdx) ->
        val sName = successState?.surahMap?.get(ayah.surah)?.transliteration ?: "Surah ${ayah.surah}"
        MushafAyahTranslationSheet(
            ayah = ayah,
            surahName = sName,
            preferences = preferences,
            loadTranslation = {
                viewModel.loadTranslationForAyah(
                    surah = ayah.surah,
                    ayahNumber = ayah.ayah,
                    translationKey = preferences.selectedTranslationKey
                )
            },
            onInspectWord = {
                activeMushafAyahTranslation = null
                activeWordInspection = WordInspectionRequest(ayah, wordIdx)
                viewModel.inspectWordOccurrences(ayah, wordIdx)
            },
            onOpenTafsir = {
                activeMushafAyahTranslation = null
                activeTafsirAyah = ayah
            },
            onPlayAyah = {
                audioPlayer.playSingleAyahOnce(ayah.surah, ayah.ayah)
            },
            onDismiss = { activeMushafAyahTranslation = null }
        )
    }

    if (showBookmarksSheet && successState != null) {
        SavedBookmarksSheet(
            savedBookmarks = preferences.savedBookmarks,
            lastReadBookmark = preferences.bookmark,
            surahLookup = { successState.surahMap[it] },
            onJumpToBookmark = { surahNum, ayahNum ->
                showBookmarksSheet = false
                onJumpToSurahAyah(surahNum, ayahNum)
            },
            onRemoveBookmark = { surahNum, ayahNum ->
                viewModel.removeSavedBookmark(surahNum, ayahNum)
            },
            onDismiss = { showBookmarksSheet = false }
        )
    }
}

@Composable
private fun FloatingReaderGlassHeader(
    expanded: Boolean,
    title: String,
    subtitle: String,
    isMushafMode: Boolean,
    hasSavedBookmarks: Boolean,
    surfaceColors: ReadingSurfaceColors,
    backdrop: OpticalGlassBackdrop,
    hazeState: dev.chrisbanes.haze.HazeState,
    onExpand: () -> Unit,
    onNavigateBack: () -> Unit,
    onToggleMushaf: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(999.dp)
    val tuner = LocalGlassTunerState.current
    val chromeSpec = tuner?.toReaderChromeSpec(
        isDarkSurface = surfaceColors.isDark,
        chromeColor = surfaceColors.chromeBackground
    )

    Box(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.95f, animationSpec = tween(180))) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.95f, animationSpec = tween(140)))
            },
            label = "readerHeaderTransition",
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
        ) { isExpanded ->
            if (isExpanded) {
                OpticalGlassSurface(
                    shape = pillShape,
                    cornerRadius = 28.dp,
                    preset = OpticalGlassPreset.CRYSTAL,
                    accentTint = surfaceColors.chromeBackground,
                    backdrop = backdrop,
                    hazeState = hazeState,
                    specOverride = chromeSpec,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_expanded_header_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reader_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = lString(R.string.cd_back),
                                tint = surfaceColors.primaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                        ) {
                            if (title.isNotEmpty()) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = surfaceColors.primaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (subtitle.isNotEmpty()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = surfaceColors.secondaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleMushaf,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reader_toggle_mushaf_btn")
                        ) {
                            Icon(
                                imageVector = if (isMushafMode) Icons.Outlined.ViewAgenda else Icons.Outlined.AutoStories,
                                contentDescription = lString(R.string.cd_toggle_mushaf_view),
                                tint = if (isMushafMode) surfaceColors.ornamentAccent else surfaceColors.primaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = onOpenBookmarks,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reader_bookmarks_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bookmarks,
                                contentDescription = lString(R.string.cd_open_saved_bookmarks),
                                tint = if (hasSavedBookmarks) surfaceColors.ornamentAccent else surfaceColors.primaryInk,
                                modifier = Modifier.size(20.dp)
                            )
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
                                tint = surfaceColors.primaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reader_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = lString(R.string.settings_title),
                                tint = surfaceColors.primaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onExpand)
                            .testTag("reader_collapsed_header_pill"),
                        contentAlignment = Alignment.Center
                    ) {
                        OpticalGlassSurface(
                            shape = CircleShape,
                            cornerRadius = 20.dp,
                            preset = OpticalGlassPreset.CRYSTAL,
                            accentTint = surfaceColors.chromeBackground,
                            backdrop = backdrop,
                            hazeState = hazeState,
                            specOverride = chromeSpec,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = lString(R.string.cd_expand_reader_header),
                                    tint = surfaceColors.primaryInk,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SurahOpeningHeader(
    surah: SurahInfo,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    cachedAudioCount: Int,
    downloadProgress: Pair<Int, Int>?,
    onDownloadClick: () -> Unit,
    onSelectSurahStatus: (MemorizationStatus) -> Unit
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
            color = surfaceColors.chromeBackground,
            border = BorderStroke(1.dp, surfaceColors.hairlineBorder)
        ) {
            Text(
                text = "${surah.number} · $revelationLabel · ${lString(R.string.surah_ayah_count, surah.ayahCount)}",
                style = MaterialTheme.typography.labelMedium,
                color = surfaceColors.secondaryInk,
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
                color = surfaceColors.primaryInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = subtitleLine,
            style = MaterialTheme.typography.bodySmall,
            color = surfaceColors.secondaryInk,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            var markMenuExpanded by remember { mutableStateOf(false) }
            Box {
                Surface(
                    onClick = { markMenuExpanded = true },
                    shape = MaterialTheme.shapes.large,
                    color = surfaceColors.chromeBackground,
                    border = BorderStroke(1.dp, surfaceColors.hairlineBorder),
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
                            tint = surfaceColors.ornamentAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = lString(R.string.reader_mark_surah),
                            style = MaterialTheme.typography.labelMedium,
                            color = surfaceColors.primaryInk
                        )
                    }
                }

                DropdownMenu(
                    expanded = markMenuExpanded,
                    onDismissRequest = { markMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(lString(R.string.status_memorizing)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Pending,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            markMenuExpanded = false
                            onSelectSurahStatus(MemorizationStatus.MEMORIZING)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mark_surah_memorizing_item")
                    )
                    DropdownMenuItem(
                        text = { Text(lString(R.string.status_memorized)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = recitationStatusColors.correctText,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            markMenuExpanded = false
                            onSelectSurahStatus(MemorizationStatus.MEMORIZED)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mark_surah_memorized_item")
                    )
                    DropdownMenuItem(
                        text = { Text(lString(R.string.status_not_started)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            markMenuExpanded = false
                            onSelectSurahStatus(MemorizationStatus.NOT_STARTED)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mark_surah_not_started_item")
                    )
                }
            }

            Surface(
                onClick = onDownloadClick,
                enabled = downloadProgress == null,
                shape = MaterialTheme.shapes.large,
                color = surfaceColors.chromeBackground,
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
                        tint = surfaceColors.ornamentAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (downloadProgress != null) {
                            lString(R.string.reader_downloading_audio, downloadProgress.first, downloadProgress.second)
                        } else {
                            lString(R.string.reader_cached_count, cachedAudioCount, surah.ayahCount)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = surfaceColors.ornamentAccent
                    )
                }
            }
        }

        if (!surah.bismillah.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            val bismillahSize = (preferences.arabicFontSizeSp * 0.92f).coerceIn(22f, 40f)
            val formattedBismillah = remember(surah.bismillah, preferences.scriptStyle) {
                surah.bismillah.split(" ").joinToString(" ") {
                    QuranScriptFormatter.formatWord(it, preferences.scriptStyle)
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = rememberQuranDrawText(formattedBismillah, preferences.arabicFontOption, preferences.scriptStyle),
                    fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                    fontSize = bismillahSize.sp,
                    lineHeight = (bismillahSize * 1.75f).sp,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    color = surfaceColors.primaryInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(thickness = 1.dp, color = surfaceColors.hairlineBorder)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahReaderItem(
    ayah: Ayah,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    isBookmarked: Boolean,
    isPlayingAudio: Boolean,
    memorizationStatus: MemorizationStatus,
    similarCount: Int,
    ayahNote: AyahNoteEntity?,
    latinTransliteration: String?,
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
    val enabledRules = remember(
        preferences.tajweedMaddEnabled,
        preferences.tajweedGhunnahEnabled,
        preferences.tajweedQalqalahEnabled,
        preferences.tajweedIkhfaEnabled,
        preferences.tajweedIdghamEnabled
    ) { enabledTajweedRules(preferences) }
    val formattedWords = remember(ayah, preferences.scriptStyle) {
        QuranScriptFormatter.formatDisplayWords(ayah, preferences.scriptStyle)
    }
    val isSajdah = remember(ayah.surah, ayah.ayah) {
        QuranScriptFormatter.isSajdahAyah(ayah.surah, ayah.ayah)
    }
    val containerColor = when {
        isPlayingAudio -> surfaceColors.ornamentAccent.copy(alpha = 0.12f)
        isBookmarked -> surfaceColors.chromeBackground
        else -> surfaceColors.canvasBackground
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
    val bodyLarge = MaterialTheme.typography.bodyLarge
    val arabicStyle = remember(bodyLarge) {
        bodyLarge.copy(
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.sp,
            localeList = LocaleList("ar")
        )
    }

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
                    color = surfaceColors.secondaryInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                if (isSajdah) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = surfaceColors.ornamentAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "۩ ${lString(R.string.mushaf_sajdah_badge)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaceColors.ornamentAccent,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (isBookmarked) {
                    Text(
                        text = "· ${lString(R.string.reader_bookmarked_badge)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaceColors.ornamentAccent,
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
                            lString(R.string.cd_remove_bookmark_ayah, ayah.ayah)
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

        // Hero RTL Arabic words — adapted for ScriptStyle, tappable for Word Inspector, filtered WCAG Tajweed coloring
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(preferences.wordSpacingDp.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                formattedWords.forEachIndexed { wIdx, word ->
                    val styled = remember(word, preferences.tajweedColorsEnabled, enabledRules, tColors, preferences.arabicFontOption, preferences.scriptStyle) {
                        buildTajweedAnnotatedString(
                            text = word,
                            enabled = preferences.tajweedColorsEnabled,
                            colors = tColors,
                            enabledRules = enabledRules,
                            font = preferences.arabicFontOption,
                            scriptStyle = preferences.scriptStyle
                        )
                    }
                    Text(
                        text = styled,
                        fontFamily = fontFamily,
                        fontSize = preferences.arabicFontSizeSp.sp,
                        lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                        style = arabicStyle,
                        color = surfaceColors.primaryInk,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .clickable { onTapWord(wIdx) }
                            .padding(horizontal = 2.dp)
                    )
                }
                Text(
                    text = formatArabicAyahMarker(ayah.ayah, preferences.ayahNumberStyle, preferences.arabicFontOption),
                    fontFamily = fontFamily,
                    fontSize = (preferences.arabicFontSizeSp * 0.85f).sp,
                    lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                    style = arabicStyle,
                    color = surfaceColors.ornamentAccent,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }

        // Optional LTR Latin transliteration neatly below Arabic hero and above translation
        if (preferences.showLatinTransliteration && !latinTransliteration.isNullOrBlank()) {
            AyahLatinTransliterationBlock(
                latinText = latinTransliteration,
                fontSizeSp = (preferences.translationFontSizeSp - 0.5f).coerceAtLeast(12f),
                textColor = surfaceColors.ornamentAccent,
                modifier = Modifier.testTag("latin_ayah_${ayah.ayah}")
            )
        }

        // Quieter LTR QuranEnc / Kemenag translation below the Arabic hero (when enabled in Reader)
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

@Composable
private fun MushafDockedActionBar(
    currentPage: Int,
    surfaceColors: ReadingSurfaceColors,
    backdrop: OpticalGlassBackdrop,
    hazeState: dev.chrisbanes.haze.HazeState,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    onListen: () -> Unit,
    onRecite: () -> Unit,
    onCommute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(999.dp)
    val tuner = LocalGlassTunerState.current
    val dockSpec = tuner?.toReaderChromeSpec(
        isDarkSurface = surfaceColors.isDark,
        chromeColor = surfaceColors.chromeBackground
    )

    // Authentic Quran RTL navigation: Next Page (<) on LEFT, Previous Page (>) on RIGHT
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        OpticalGlassSurface(
            shape = pillShape,
            cornerRadius = 32.dp,
            preset = OpticalGlassPreset.CRYSTAL,
            accentTint = surfaceColors.chromeBackground,
            backdrop = backdrop,
            hazeState = hazeState,
            specOverride = dockSpec,
            modifier = modifier
                .padding(horizontal = 12.dp)
                .testTag("reader_floating_toolbar")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNextPage,
                    enabled = currentPage < 604,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_next_page_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = lString(R.string.mushaf_next_page),
                        tint = if (currentPage < 604) surfaceColors.primaryInk else surfaceColors.hairlineBorder
                    )
                }
                DockActionItem(
                    icon = Icons.Filled.PlayArrow,
                    label = lString(R.string.reader_listen_btn),
                    tint = surfaceColors.primaryInk,
                    horizontalPadding = 10.dp,
                    onClick = onListen,
                    modifier = Modifier.testTag("toolbar_listen_btn")
                )
                DockActionItem(
                    icon = Icons.Filled.Mic,
                    label = lString(R.string.reader_recite_btn),
                    tint = surfaceColors.ornamentAccent,
                    horizontalPadding = 10.dp,
                    onClick = onRecite,
                    modifier = Modifier.testTag("toolbar_recite_btn")
                )
                DockActionItem(
                    icon = Icons.Filled.Headphones,
                    label = lString(R.string.reader_dock_commute),
                    tint = surfaceColors.primaryInk,
                    horizontalPadding = 10.dp,
                    onClick = onCommute,
                    modifier = Modifier.testTag("toolbar_commute_btn")
                )
                IconButton(
                    onClick = onPrevPage,
                    enabled = currentPage > 1,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_prev_page_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = lString(R.string.mushaf_prev_page),
                        tint = if (currentPage > 1) surfaceColors.primaryInk else surfaceColors.hairlineBorder
                    )
                }
            }
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MushafAyahTranslationSheet(
    ayah: Ayah,
    surahName: String,
    preferences: ReaderPreferences,
    loadTranslation: suspend () -> Triple<TranslationMeta?, AyahTranslation?, String?>,
    onInspectWord: () -> Unit,
    onOpenTafsir: () -> Unit,
    onPlayAyah: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var loading by remember(ayah.surah, ayah.ayah, preferences.selectedTranslationKey) { mutableStateOf(true) }
    var meta by remember(ayah.surah, ayah.ayah, preferences.selectedTranslationKey) { mutableStateOf<TranslationMeta?>(null) }
    var translation by remember(ayah.surah, ayah.ayah, preferences.selectedTranslationKey) { mutableStateOf<AyahTranslation?>(null) }
    var latin by remember(ayah.surah, ayah.ayah) { mutableStateOf<String?>(null) }

    LaunchedEffect(ayah.surah, ayah.ayah, preferences.selectedTranslationKey) {
        loading = true
        val (m, t, l) = loadTranslation()
        meta = m
        translation = t
        latin = l
        loading = false
    }

    val arabicText = remember(ayah, preferences.scriptStyle) {
        QuranScriptFormatter.formatDisplayWords(ayah, preferences.scriptStyle).joinToString(" ")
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lString(R.string.mushaf_ayah_sheet_title, surahName, ayah.ayah),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            Surface(
                shape = SquircleShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = rememberQuranDrawText(arabicText, preferences.arabicFontOption, preferences.scriptStyle) +
                            " " + formatArabicAyahMarker(ayah.ayah, preferences.ayahNumberStyle, preferences.arabicFontOption),
                        fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                        fontSize = 24.sp,
                        lineHeight = 40.sp,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
            }

            if (!latin.isNullOrBlank()) {
                Text(
                    text = latin.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                }
            } else if (!translation?.text.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    meta?.let { m ->
                        Text(
                            text = m.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = translation?.text.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = preferences.translationFontSizeSp.sp,
                            lineHeight = (preferences.translationFontSizeSp * 1.48f).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Text(
                    text = lString(R.string.mushaf_ayah_no_translation),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassPillButton(
                    text = lString(R.string.mushaf_ayah_inspect_word),
                    selected = true,
                    onClick = onInspectWord,
                    modifier = Modifier.weight(1f),
                    testTag = "mushaf_sheet_inspect_word_btn"
                )
                GlassPillButton(
                    text = lString(R.string.mushaf_ayah_open_tafsir),
                    onClick = onOpenTafsir,
                    modifier = Modifier.weight(1f),
                    testTag = "mushaf_sheet_tafsir_btn"
                )
                GlassInnerOrbButton(
                    icon = Icons.Filled.PlayArrow,
                    contentDescription = lString(R.string.mushaf_action_play),
                    active = true,
                    onClick = onPlayAyah,
                    orbSize = 42.dp,
                    testTag = "mushaf_sheet_play_btn"
                )
            }
        }
    }
}
