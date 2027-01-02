package com.example.ui.reader

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.composed
import androidx.compose.foundation.shape.CircleShape
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AudioPlaybackState
import com.example.data.Ayah
import com.example.data.AyahTranslation
import com.example.data.EveryAyahAudioPlayer
import com.example.data.FootnoteEntry
import com.example.data.MushafDisplayStyle
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderLayoutMode
import com.example.data.ReaderPreferences
import com.example.data.ReadingSurfacePreset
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
import com.example.ui.components.FootnoteBottomSheet
import com.example.ui.components.MutashabihatComparisonSheet
import com.example.ui.components.SavedBookmarksSheet
import com.example.ui.components.SurahTranslationFooterCard
import com.example.IkhfaAppGraph
import com.example.data.SurahSection
import com.example.ui.components.SurahSectionsSheet
import com.example.ui.components.TafsirBottomSheet
import com.example.ui.components.VoiceCompareSheet
import com.example.ui.components.WordInspectionRequest
import com.example.ui.components.WordInspectorSheet
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.enabledTajweedRules
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.rememberDrawnWidthRoom
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lString
import com.example.ui.room.Gem
import com.example.ui.room.GemNumber
import com.example.ui.room.GemState
import com.example.ui.glass.GlassOn
import com.example.ui.glass.LocalGlassOn
import com.example.ui.room.LocalRoomColors
import com.example.ui.room.LocalRoomTone
import com.example.ui.room.Room
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomMark
import com.example.ui.room.RoomMenu
import com.example.ui.room.RoomMenuItem
import com.example.ui.room.RoomPlayButton
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.gemStateLabel
import com.example.ui.room.rememberReducedMotion
import com.example.ui.room.rememberRoomTone
import com.example.ui.room.roomColors
import com.example.ui.room.roomPaper
import com.example.ui.room.toneColors
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ReadingSurfaceColors
import com.example.ui.theme.resolveReadingSurfaceColors
import com.example.ui.theme.tajweedColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val READING_POSITION_SETTLE_MS = 800L
private val ReaderMaxContentWidth = 720.dp

/** Windows shorter than this (a phone held sideways) show the Mushaf page alone until it is tapped. */
private const val ReaderShortWindowDp = 480

private data class ReaderAudio(
    val surah: Int?,
    val currentAyah: Int?,
    val isPlaying: Boolean,
    val reciterId: String,
    val downloadProgress: Pair<Int, Int>?
)

private fun AudioPlaybackState.toReaderAudio() = ReaderAudio(
    surah = surah,
    currentAyah = currentAyah,
    isPlaying = isPlaying,
    reciterId = reciter.id,
    downloadProgress = downloadProgress
)

private fun MemorizationStatus.toGemState(): GemState = when (this) {
    MemorizationStatus.NOT_STARTED -> GemState.NOT_STARTED
    MemorizationStatus.MEMORIZING -> GemState.LEARNING
    MemorizationStatus.MEMORIZED -> GemState.KNOWN
}

/** Collects the full playback state here so its frequent updates only recompose the player bar. */
@Composable
private fun ReaderListenBar(
    audioPlayer: EveryAyahAudioPlayer,
    viewModel: ReaderViewModel,
    surahMap: Map<Int, SurahInfo>,
    readerSurah: SurahInfo,
    readerAyat: List<Ayah>,
    surfaceColors: ReadingSurfaceColors,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPauseGapChange: (Float) -> Unit,
    glass: ReaderGlassSource,
    compact: Boolean = false,
    onExpandCompact: () -> Unit = {}
) {
    val audioState by audioPlayer.state.collectAsStateWithLifecycle()
    val playingSurahInfo = audioState.surah?.let { surahMap[it] } ?: readerSurah
    val reciterId = audioState.reciter.id
    val timingsReady by produceState(initialValue = false, viewModel, reciterId) {
        value = if (viewModel.hasWordTimings(reciterId)) {
            viewModel.loadWordTimings(reciterId)
        } else {
            false
        }
    }
    val activeAyahWords = remember(readerAyat, audioState.surah, audioState.currentAyah) {
        val s = audioState.surah
        val a = audioState.currentAyah
        if (s != null && a != null) {
            readerAyat.firstOrNull { it.surah == s && it.ayah == a }?.displayWords
        } else {
            null
        }
    }
    val activePhrases = remember(timingsReady, reciterId, audioState.surah, audioState.currentAyah, activeAyahWords) {
        val s = audioState.surah
        val a = audioState.currentAyah
        if (timingsReady && s != null && a != null && activeAyahWords != null) {
            viewModel.getAyahPhraseSpans(reciterId, s, a, activeAyahWords)
        } else {
            emptyList()
        }
    }
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(sides)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(modifier = Modifier.widthIn(max = ReaderMaxContentWidth).fillMaxWidth()) {
            ListenPlayerBar(
                audioState = audioState,
                surahName = playingSurahInfo.transliteration,
                maxAyahInSurah = playingSurahInfo.ayahCount,
                onTogglePlayPause = { audioPlayer.togglePlayPause() },
                onPrevAyah = {
                    if (audioState.phraseModeEnabled) audioPlayer.previousPhrase() else audioPlayer.previousAyah()
                },
                onNextAyah = {
                    if (audioState.phraseModeEnabled) audioPlayer.nextPhrase() else audioPlayer.nextAyah()
                },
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
                backdrop = glass.backdrop,
                hazeState = glass.hazeState,
                compact = compact,
                onExpandCompact = onExpandCompact,
                availablePhraseCount = activePhrases.size,
                onTogglePhraseMode = {
                    if (audioState.phraseModeEnabled) {
                        audioPlayer.disablePhraseMode()
                    } else if (activePhrases.size >= 2) {
                        audioPlayer.enablePhraseMode(activePhrases)
                    }
                }
            )
        }
    }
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
    onOpenSettings: () -> Unit,
    /** This entry replaced another one because of a layout switch, so opening it is not reading. */
    openedByLayoutSwitch: Boolean = false,
    /** The mushaf page starts in another surah than this entry's: the list there needs a new entry. */
    onSwitchToListAt: (surahNumber: Int, ayahNumber: Int) -> Unit = onJumpToSurahAyah,
    onOpenBookHadith: ((String) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedAyah by viewModel.selectedAyah.collectAsStateWithLifecycle()
    val mutashabihatState by viewModel.mutashabihatSheetState.collectAsStateWithLifecycle()
    val wordOccurrences by viewModel.wordOccurrences.collectAsStateWithLifecycle()
    // Only what the screen renders: position ticks and shadow-pause countdowns stay in the player bar.
    val audioState by remember(audioPlayer) {
        audioPlayer.state.map { it.toReaderAudio() }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = audioPlayer.state.value.toReaderAudio())

    val playingWordIndex by produceState<Int?>(
        initialValue = null,
        audioPlayer,
        viewModel,
        audioState.isPlaying,
        audioState.surah,
        audioState.currentAyah,
        audioState.reciterId
    ) {
        val surah = audioState.surah
        val ayah = audioState.currentAyah
        val reciterId = audioState.reciterId
        if (!audioState.isPlaying || surah == null || ayah == null) {
            value = null
            return@produceState
        }
        val loaded = viewModel.loadWordTimings(reciterId)
        if (!loaded) {
            value = null
            return@produceState
        }
        while (true) {
            val posMs = audioPlayer.currentAyahPositionMs()
            val nextIdx = viewModel.resolveActiveWordIndex(reciterId, surah, ayah, posMs)
            if (value != nextIdx) {
                value = nextIdx
            }
            delay(40L)
        }
    }

    val localizedResources = LocalLocalizedResources.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var activeFootnoteSheet by remember { mutableStateOf<Triple<Int, List<FootnoteEntry>, String>?>(null) }
    var activeAboutTranslation by remember { mutableStateOf<TranslationMeta?>(null) }
    var activeWordInspection by remember { mutableStateOf<WordInspectionRequest?>(null) }
    var activeTafsirAyah by remember { mutableStateOf<Ayah?>(null) }
    var showSurahSectionsSheet by remember { mutableStateOf(false) }
    var surahSections by remember { mutableStateOf<List<SurahSection>>(emptyList()) }
    val readerContext = LocalContext.current
    val readerAppGraph = remember(readerContext) { IkhfaAppGraph.get(readerContext.applicationContext) }
    val loadedSurahNumber = (uiState as? ReaderUiState.Success)?.surah?.number
    LaunchedEffect(loadedSurahNumber) {
        surahSections = if (loadedSurahNumber != null) {
            runCatching { readerAppGraph.surahSectionRepository.getSections(loadedSurahNumber) }.getOrDefault(emptyList())
        } else emptyList()
    }
    var activeVoiceCompareAyah by remember { mutableStateOf<Ayah?>(null) }
    var activeNoteAyah by remember { mutableStateOf<Ayah?>(null) }
    var activeMarkAyah by remember { mutableStateOf<Ayah?>(null) }
    var activeMoreAyah by remember { mutableStateOf<Ayah?>(null) }
    var showMarkSurahSheet by rememberSaveable { mutableStateOf(false) }
    var activeMushafAyahTranslation by remember { mutableStateOf<Pair<Ayah, Int>?>(null) }
    var selectedMushafAyah by remember { mutableStateOf<Pair<Ayah, Int>?>(null) }
    var showBookmarksSheet by rememberSaveable { mutableStateOf(false) }
    var jumpSheetRequestId by remember { mutableIntStateOf(0) }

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
        // Not while the list is absent: the request would wait and then undo a later switch to it.
        if (successState.initialAyah > 1 && !isMushafMode) {
            listState.scrollToItem(index = successState.initialAyah)
        }
        scrolledToStartOf = target
    }

    val lastRead by rememberUpdatedState(preferences.bookmark)

    // Switching layout keeps the place, and is not reading: nothing here moves last read by itself.
    // Declared before the two effects below so that they see the switch.
    var shownInMushaf by rememberSaveable { mutableStateOf(isMushafMode) }
    var hasSwitchedLayout by rememberSaveable { mutableStateOf(openedByLayoutSwitch) }
    var cameFromList by rememberSaveable { mutableStateOf(false) }
    var hasTurnedMushafPage by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isMushafMode, successState != null) {
        val state = successState ?: return@LaunchedEffect
        if (shownInMushaf == isMushafMode) return@LaunchedEffect
        selectedMushafAyah = null
        shownInMushaf = isMushafMode
        hasSwitchedLayout = true
        if (isMushafMode) {
            cameFromList = true
            hasTurnedMushafPage = false
            state.ayat.getOrNull((listState.firstVisibleItemIndex - 1).coerceIn(0, state.ayat.lastIndex.coerceAtLeast(0)))
                ?.let { viewModel.showMushafPageForAyah(it.surah, it.ayah) }
        } else {
            // There and back without turning a page: the list is still where it was.
            if (cameFromList && !hasTurnedMushafPage) return@LaunchedEffect
            val first = state.activeMushafPage?.ayat?.firstOrNull() ?: return@LaunchedEffect
            // A page turned just before the switch may not have been stored yet.
            if (hasTurnedMushafPage &&
                (lastRead?.surahNumber != first.surah || lastRead?.ayahNumber != first.ayah)
            ) {
                viewModel.saveReadingPosition(first.surah, first.ayah)
            }
            if (first.surah == state.surah.number) {
                listState.scrollToItem(index = if (first.ayah > 1) first.ayah else 0)
            } else {
                onSwitchToListAt(first.surah, first.ayah)
            }
        }
    }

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
                if (userScrolled || (!hasSwitchedLayout && lastRead?.surahNumber != state.surah.number)) {
                    viewModel.saveReadingPosition(state.surah.number, state.ayat[ayahIndex].ayah)
                }
            }
    }

    // Last read, mushaf layout: the first ayah of the settled page (which may be another surah).
    val mushafPage = successState?.activeMushafPage
    var lastSyncedAudioPage by remember { mutableIntStateOf(-1) }
    LaunchedEffect(isAudioActive, isMushafMode) {
        if (!isAudioActive || !isMushafMode) lastSyncedAudioPage = -1
    }
    LaunchedEffect(mushafPage?.pageNumber, isMushafMode) {
        val state = successState ?: return@LaunchedEffect
        if (!isMushafMode || mushafPage == null) return@LaunchedEffect
        delay(READING_POSITION_SETTLE_MS)
        if (hasTurnedMushafPage) {
            mushafPage.ayat.firstOrNull()?.let { viewModel.saveReadingPosition(it.surah, it.ayah) }
            // Keep the audio player aligned when the user swipes to another Mushaf page.
            if (isAudioActive && lastSyncedAudioPage != mushafPage.pageNumber) {
                val audioOnPage = mushafPage.ayat.any {
                    it.surah == audioState.surah && it.ayah == audioState.currentAyah
                }
                if (!audioOnPage) {
                    val range = resolveMushafPagePrimaryRange(mushafPage)
                    if (range != null) {
                        lastSyncedAudioPage = mushafPage.pageNumber
                        val live = audioPlayer.state.value
                        if (live.isPlaying || live.isLoading) {
                            audioPlayer.playRange(range.first, range.second, range.third)
                        } else {
                            audioPlayer.stop()
                        }
                    }
                }
            }
        } else if (!hasSwitchedLayout && lastRead?.surahNumber != state.surah.number) {
            viewModel.saveReadingPosition(state.surah.number, state.initialAyah)
        }
    }

    // Mushaf mode opens with non-overlapping bars in portrait and waits for a tap in short landscape windows.
    val isShortWindow = LocalConfiguration.current.screenHeightDp < ReaderShortWindowDp
    val barsWaitForTap = isMushafMode && isShortWindow
    var isHeaderExpanded by rememberSaveable { mutableStateOf(!barsWaitForTap) }

    // Keep a paused/active player aligned when the reader switches to another surah in Ayah-by-Ayah mode.
    LaunchedEffect(successState?.surah?.number, isMushafMode) {
        val state = successState ?: return@LaunchedEffect
        if (isMushafMode) return@LaunchedEffect
        val live = audioPlayer.state.value
        if (live.surah != null && live.surah != state.surah.number) {
            val targetAyah = (selectedAyah ?: state.initialAyah).coerceIn(1, state.surah.ayahCount)
            if (live.isPlaying || live.isLoading || live.isInShadowPause) {
                audioPlayer.playRange(
                    surah = state.surah.number,
                    startAyah = targetAyah,
                    endAyah = state.surah.ayahCount
                )
            } else {
                audioPlayer.syncTargetAyah(
                    surah = state.surah.number,
                    ayah = targetAyah,
                    rangeStartAyah = 1,
                    rangeEndAyah = state.surah.ayahCount
                )
            }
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

        // Let a player bar that just appeared be measured before judging what it covers.
        withFrameNanos { }
        withFrameNanos { }
        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
        val viewportBottom = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
        val needsScroll = itemInfo == null ||
            itemInfo.offset < 0 ||
            (itemInfo.offset > 80 && itemInfo.offset + itemInfo.size > viewportBottom - 24)
        if (needsScroll) {
            if (targetIndex > 1) {
                isHeaderExpanded = false
            }
            listState.animateScrollToItem(index = targetIndex)
        }
    }

    // Every page turn the reader makes comes through here; pages loaded for a switch do not.
    val turnMushafPage: (Int) -> Unit = { pageNumber ->
        selectedMushafAyah = null
        hasTurnedMushafPage = true
        viewModel.navigateMushafPage(pageNumber)
    }

    val currentVisibleAyah by remember(successState) {
        derivedStateOf {
            val state = successState ?: return@derivedStateOf null
            val ayahIndex = (listState.firstVisibleItemIndex - 1)
                .coerceIn(0, (state.ayat.size - 1).coerceAtLeast(0))
            state.ayat.getOrNull(ayahIndex)
        }
    }

    val isAtTopOfSurah by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 64
        }
    }

    LaunchedEffect(isMushafMode, isShortWindow) {
        isHeaderExpanded = !barsWaitForTap
    }

    LaunchedEffect(isAtTopOfSurah, isMushafMode) {
        if (!isMushafMode && isAtTopOfSurah) {
            isHeaderExpanded = true
        }
    }

    // Slim header collapses on scroll down and returns on scroll up without recomposing ayah items.
    val headerNestedScroll = remember(isMushafMode) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!isMushafMode) {
                    if (available.y < -8f && !isAtTopOfSurah) {
                        isHeaderExpanded = false
                    } else if (available.y > 8f) {
                        isHeaderExpanded = true
                    }
                }
                return Offset.Zero
            }
        }
    }

    val quranTone = rememberRoomTone(Room.QURAN)
    val scheme = MaterialTheme.colorScheme
    val surfaceColors = resolveReadingSurfaceColors(preferences.readingSurface)
    val useAppThemePaper = preferences.readingSurface == ReadingSurfacePreset.APP_THEME
    // A paper of its own needs its own inks: it can be black in a light theme.
    val paperColors = if (useAppThemePaper) roomPaper() else remember(surfaceColors) { readerPageRoomColors(surfaceColors) }

    ReaderStatusBarIcons(dark = surfaceColors.canvasBackground.luminance() > 0.35f)
    val glass = rememberReaderGlassSource()

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // Sideways, the camera and the navigation buttons sit beside the page or under it.
    val pageInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val pageSides = pageInsets.asPaddingValues()
    val isSpread = LocalConfiguration.current.screenWidthDp.dp -
        pageSides.calculateLeftPadding(LayoutDirection.Ltr) -
        pageSides.calculateRightPadding(LayoutDirection.Ltr) >= MushafSpreadMinWidth
    val mushafPageReady = successState?.activeMushafPage != null
    // Without a page to tap (loading, error) the way back must stay on screen.
    val areBarsShown = isHeaderExpanded || (barsWaitForTap && !mushafPageReady)
    var bottomBarPx by remember { mutableIntStateOf(0) }
    var restingBarPx by remember(isAudioActive, selectedMushafAyah != null, areBarsShown, LocalConfiguration.current) { mutableIntStateOf(0) }
    var headerPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val listPadding = remember(density, statusBarTop) {
        object : PaddingValues {
            override fun calculateTopPadding() =
                if (headerPx > 0) with(density) { headerPx.toDp() } else statusBarTop + 72.dp
            override fun calculateBottomPadding() = with(density) { bottomBarPx.toDp() } + 8.dp
            override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
            override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
        }
    }

    val copyAyahToClipboard: (Ayah) -> Unit = { ayah ->
        val surahName = successState?.surahMap?.get(ayah.surah)?.transliteration
            ?: localizedResources.getString(R.string.surah_fallback_name, ayah.surah)
        val arabicText = QuranScriptFormatter.formatDisplayWords(ayah, preferences.scriptStyle)
            .joinToString(" ")
        val transText = if (ayah.surah == successState?.surah?.number) {
            successState.translations[ayah.ayah]?.text?.trim()
        } else null
        val copyBody = buildString {
            append(arabicText)
            if (!transText.isNullOrBlank()) {
                append("\n\n")
                append(transText)
            }
            append("\n$surahName ${ayah.surah}:${ayah.ayah}")
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(surahName, copyBody))
        val feedback = localizedResources.getString(R.string.reader_ayah_copied, surahName, ayah.surah, ayah.ayah)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = feedback, duration = SnackbarDuration.Short)
        }
    }

    val shareAyah: (Ayah) -> Unit = { ayah ->
        val surahName = successState?.surahMap?.get(ayah.surah)?.transliteration
            ?: localizedResources.getString(R.string.surah_fallback_name, ayah.surah)
        val arabicText = QuranScriptFormatter.formatDisplayWords(ayah, preferences.scriptStyle)
            .joinToString(" ")
        val chooserTitle = localizedResources.getString(R.string.mushaf_ayah_share_chooser)
        coroutineScope.launch {
            val transText = if (ayah.surah == successState?.surah?.number) {
                successState.translations[ayah.ayah]?.text?.trim()
            } else {
                viewModel.loadTranslationForAyah(
                    surah = ayah.surah,
                    ayahNumber = ayah.ayah,
                    translationKey = preferences.selectedTranslationKey
                ).second?.text?.trim()
            }
            val shareBody = buildString {
                append(arabicText)
                if (!transText.isNullOrBlank()) {
                    append("\n\n")
                    append(transText)
                }
                append("\n$surahName ${ayah.surah}:${ayah.ayah}")
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareBody)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
            }
        }
    }

    val toggleBookmarkWithFeedback: (Ayah) -> Unit = { ayah ->
        val isBookmarked = preferences.isAyahBookmarked(ayah.surah, ayah.ayah)
        val added = viewModel.toggleBookmarkForAyah(ayah.surah, ayah.ayah, isBookmarked)
        val surahName = successState?.surahMap?.get(ayah.surah)?.transliteration
            ?: localizedResources.getString(R.string.surah_fallback_name, ayah.surah)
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
    }

    CompositionLocalProvider(
        LocalRoomTone provides quranTone,
        LocalRoomColors provides paperColors,
        LocalGlassOn provides GlassOn(flatButtons = true),
        LocalContentColor provides paperColors.ink
    ) {
        Scaffold(
            containerColor = surfaceColors.canvasBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Box(
                    modifier = Modifier.onSizeChanged {
                        bottomBarPx = it.height
                        restingBarPx = if (restingBarPx == 0) it.height else minOf(restingBarPx, it.height)
                    }
                ) {
                    val activeMushafSelection = selectedMushafAyah.takeIf { isMushafMode }
                    if (activeMushafSelection != null && successState != null) {
                        val selAyah = activeMushafSelection.first
                        val selWordIdx = activeMushafSelection.second
                        val isBookmarked = preferences.isAyahBookmarked(selAyah.surah, selAyah.ayah)
                        val hasNote = (selAyah.surah to selAyah.ayah) in successState.allAyahNotes.keys
                        MushafAyahBottomBar(
                            ayah = selAyah,
                            surfaceColors = surfaceColors,
                            glass = glass,
                            isBookmarked = isBookmarked,
                            hasNote = hasNote,
                            onDismiss = { selectedMushafAyah = null },
                            onBookmark = {
                                selectedMushafAyah = null
                                toggleBookmarkWithFeedback(selAyah)
                            },
                            onNote = {
                                selectedMushafAyah = null
                                activeNoteAyah = selAyah
                            },
                            onShare = {
                                selectedMushafAyah = null
                                shareAyah(selAyah)
                            },
                            onTranslate = {
                                selectedMushafAyah = null
                                activeMushafAyahTranslation = selAyah to selWordIdx
                            },
                            onPlay = {
                                selectedMushafAyah = null
                                val maxAyah = successState.surahMap[selAyah.surah]?.ayahCount ?: selAyah.ayah
                                audioPlayer.playRange(
                                    surah = selAyah.surah,
                                    startAyah = selAyah.ayah,
                                    endAyah = maxAyah
                                )
                            }
                        )
                    } else if (isAudioActive && successState != null) {
                        ReaderListenBar(
                            audioPlayer = audioPlayer,
                            viewModel = viewModel,
                            surahMap = successState.surahMap,
                            readerSurah = successState.surah,
                            readerAyat = successState.ayat,
                            surfaceColors = surfaceColors,
                            onPlaybackSpeedChange = onPlaybackSpeedChange,
                            onPauseGapChange = onPauseGapChange,
                            glass = glass,
                            compact = !isMushafMode && !isHeaderExpanded,
                            onExpandCompact = { isHeaderExpanded = true }
                        )
                    } else if (successState != null) {
                        val page = successState.activeMushafPage
                        if (!isMushafMode || page != null) {
                            val mushafPageShown = page.takeIf { isMushafMode }
                            val surahNumber = successState.surah.number
                            val range = mushafPageShown?.let { resolveMushafPagePrimaryRange(it) }
                                ?: Triple(surahNumber, 1, successState.surah.ayahCount)
                            val (targetSurah, targetStart, targetEnd) = range
                            ReaderBarVisibility(visible = !isMushafMode || areBarsShown) {
                                ReaderActionBar(
                                    mushafPage = mushafPageShown?.pageNumber,
                                    surfaceColors = surfaceColors,
                                    glass = glass,
                                    collapsed = !isMushafMode && !isHeaderExpanded,
                                    onExpand = { isHeaderExpanded = true },
                                    onGoToPage = turnMushafPage,
                                    onListen = {
                                        if (mushafPageShown == null) {
                                            val startAyah = (selectedAyah ?: currentVisibleAyah?.ayah ?: 1)
                                                .coerceIn(1, successState.surah.ayahCount)
                                            audioPlayer.playRange(
                                                surah = surahNumber,
                                                startAyah = 1,
                                                endAyah = successState.surah.ayahCount,
                                                startFromAyah = startAyah
                                            )
                                        } else {
                                            audioPlayer.playRange(
                                                surah = targetSurah,
                                                startAyah = targetStart,
                                                endAyah = targetEnd
                                            )
                                        }
                                    },
                                    onRecite = {
                                        audioPlayer.stop()
                                        onOpenRecite(targetSurah, targetStart, targetEnd)
                                    },
                                    onCommute = {
                                        audioPlayer.stop()
                                        onOpenCommuteMode(targetSurah, targetStart, targetEnd)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        ) { _ ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                // What the floating bars blur. The header is a sibling, never inside.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(glass.modifier)
                        .background(surfaceColors.canvasBackground),
                    contentAlignment = Alignment.TopCenter
                ) {
                when (val state = uiState) {
                    is ReaderUiState.Loading -> {
                        RoomLoading(
                            label = lString(R.string.loading_quran),
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    is ReaderUiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = ReaderMaxContentWidth)
                                .padding(horizontal = 20.dp, vertical = 32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            RoomMark(size = 120.dp)
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = lString(R.string.error_loading_quran),
                                style = RoomType.Body,
                                color = surfaceColors.primaryInk,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            RoomButton(
                                text = lString(R.string.action_retry),
                                onClick = { viewModel.loadSurah() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reader_retry_button")
                            )
                        }
                    }

                    is ReaderUiState.Success -> {
                        val bookmarkedKeys = remember(preferences.savedBookmarks) {
                            preferences.savedBookmarks.map { it.surahNumber to it.ayahNumber }.toSet()
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(surfaceColors.canvasBackground),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            if (isMushafMode && state.activeMushafPage != null) {
                                MushafPageView(
                                    modifier = if (
                                        (barsWaitForTap && !isAudioActive) ||
                                        (!barsWaitForTap && !areBarsShown && !isAudioActive && selectedMushafAyah == null)
                                    ) {
                                        Modifier.windowInsetsPadding(pageInsets)
                                    } else {
                                        Modifier.layout { measurable, constraints ->
                                            val height = (constraints.maxHeight - (restingBarPx.takeIf { it > 0 } ?: bottomBarPx))
                                                .coerceAtLeast(0)
                                            val placeable = measurable.measure(
                                                constraints.copy(minHeight = height, maxHeight = height)
                                            )
                                            layout(placeable.width, height) { placeable.place(0, 0) }
                                        }.then(
                                            if (barsWaitForTap) {
                                                Modifier.windowInsetsPadding(pageInsets.only(WindowInsetsSides.Horizontal))
                                            } else Modifier
                                        )
                                    },
                                    page = state.activeMushafPage,
                                    surahMap = state.surahMap,
                                    preferences = contentPreferences,
                                    playingSurah = audioState.surah,
                                    playingAyah = audioState.currentAyah,
                                    playingWordIndex = playingWordIndex,
                                    topHeaderClearanceDp = if (headerPx > 0) {
                                        (with(density) { headerPx.toDp() } - statusBarTop).coerceAtLeast(0.dp)
                                    } else {
                                        68.dp
                                    },
                                    bottomPaddingDp = 4.dp,
                                    isHeaderExpanded = isHeaderExpanded,
                                    onToggleHeader = { isHeaderExpanded = !isHeaderExpanded },
                                    controlsCoverPage = barsWaitForTap,
                                    onPageDragged = { if (barsWaitForTap) isHeaderExpanded = false },
                                    jumpSheetRequestId = jumpSheetRequestId,
                                    loadPage = viewModel::loadMushafPage,
                                    peekPage = viewModel::peekMushafPage,
                                    loadPageLineMap = { viewModel.loadMushafPageLineMap(it, preferences.scriptStyle) },
                                    peekPageLineMap = { viewModel.peekMushafPageLineMap(it, preferences.scriptStyle) },
                                    bookmarkedAyahKeys = bookmarkedKeys,
                                    notedAyahKeys = state.allAyahNotes.keys,
                                    selectedAyah = selectedMushafAyah,
                                    onSelectAyah = { ayah, wordIdx ->
                                        selectedMushafAyah = ayah?.let { it to wordIdx }
                                        if (ayah != null) {
                                            val live = audioPlayer.state.value
                                            if (live.surah != null && (live.surah != ayah.surah || live.currentAyah != ayah.ayah)) {
                                                val maxAyah = state.surahMap[ayah.surah]?.ayahCount ?: ayah.ayah
                                                if (live.isPlaying || live.isLoading || live.isInShadowPause) {
                                                    audioPlayer.playRange(
                                                        surah = ayah.surah,
                                                        startAyah = ayah.ayah,
                                                        endAyah = maxAyah
                                                    )
                                                } else {
                                                    audioPlayer.syncTargetAyah(
                                                        surah = ayah.surah,
                                                        ayah = ayah.ayah,
                                                        rangeStartAyah = 1,
                                                        rangeEndAyah = maxAyah
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onNavigatePage = turnMushafPage,
                                    onToggleMushafDisplayStyle = onToggleMushafDisplayStyle,
                                    onTapWord = { ayah, wIdx ->
                                        activeWordInspection = WordInspectionRequest(ayah, wIdx)
                                        viewModel.inspectWordOccurrences(ayah, wIdx)
                                    },
                                    onBookmarkAyah = toggleBookmarkWithFeedback,
                                    onOpenAyahNote = { ayah -> activeNoteAyah = ayah },
                                    onShareAyah = shareAyah,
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
                                val liftedBg = if (useAppThemePaper) {
                                    paperColors.lifted
                                } else {
                                    surfaceColors.chromeBackground
                                }

                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = ReaderMaxContentWidth)
                                        .nestedScroll(headerNestedScroll)
                                        .testTag("reader_ayah_list"),
                                    contentPadding = listPadding
                                ) {
                                    item(key = "surah_header_${state.surah.number}") {
                                        SurahOpeningHeader(
                                            surah = state.surah,
                                            preferences = contentPreferences,
                                            surfaceColors = surfaceColors
                                        )
                                    }

                                    items(
                                        items = state.ayat,
                                        key = { "${it.surah}:${it.ayah}" },
                                        contentType = { "ayah" }
                                    ) { ayah ->
                                        val isBookmarked = (ayah.surah to ayah.ayah) in bookmarkedKeys
                                        val isPlayingThisAyah = audioState.surah == ayah.surah &&
                                            audioState.currentAyah == ayah.ayah
                                        val isSelectedThisAyah = selectedAyah == ayah.ayah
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
                                            liftedBackground = liftedBg,
                                            isSelected = isSelectedThisAyah,
                                            isPlayingAudio = isPlayingThisAyah,
                                            playingWordIndex = if (isPlayingThisAyah) playingWordIndex else null,
                                            isBookmarked = isBookmarked,
                                            memorizationStatus = memStatus,
                                            similarCount = similarCount,
                                            ayahNote = state.ayahNotes[ayah.ayah],
                                            latinTransliteration = state.latinTransliterations[ayah.ayah],
                                            translation = state.translations[ayah.ayah],
                                            translationMeta = state.translationMeta,
                                            onToggleSelect = {
                                                val switchingToNewAyah = selectedAyah != ayah.ayah
                                                viewModel.toggleSelectedAyah(ayah.ayah)
                                                if (switchingToNewAyah) {
                                                    val live = audioPlayer.state.value
                                                    if (live.surah != null && (live.surah != ayah.surah || live.currentAyah != ayah.ayah)) {
                                                        if (live.isPlaying || live.isLoading || live.isInShadowPause) {
                                                            audioPlayer.playRange(
                                                                surah = ayah.surah,
                                                                startAyah = ayah.ayah,
                                                                endAyah = state.surah.ayahCount
                                                            )
                                                        } else {
                                                            audioPlayer.syncTargetAyah(
                                                                surah = ayah.surah,
                                                                ayah = ayah.ayah,
                                                                rangeStartAyah = 1,
                                                                rangeEndAyah = state.surah.ayahCount
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                            onInspectWord = { wordIdx ->
                                                activeWordInspection = WordInspectionRequest(ayah, wordIdx)
                                                viewModel.inspectWordOccurrences(ayah, wordIdx)
                                            },
                                            onPlayClick = {
                                                audioPlayer.playSingleAyah(
                                                    surah = ayah.surah,
                                                    ayah = ayah.ayah,
                                                    totalAyatInSurah = state.surah.ayahCount
                                                )
                                            },
                                            onOpenMark = { activeMarkAyah = ayah },
                                            onBookmarkClick = { toggleBookmarkWithFeedback(ayah) },
                                            onOpenBookmarks = { showBookmarksSheet = true },
                                            onOpenTafsir = { activeTafsirAyah = ayah },
                                            onOpenMore = { activeMoreAyah = ayah },
                                            onOpenVoiceCompare = {
                                                audioPlayer.stop()
                                                activeVoiceCompareAyah = ayah
                                            },
                                            onOpenNote = { activeNoteAyah = ayah },
                                            onOpenMutashabihat = { viewModel.openMutashabihatForAyah(ayah) },
                                            onCopyAyah = { copyAyahToClipboard(ayah) },
                                            onShareAyah = { shareAyah(ayah) },
                                            onOpenFootnote = { ayahNum, entries, num ->
                                                activeFootnoteSheet = Triple(ayahNum, entries, num)
                                            },
                                            onOpenAboutTranslation = { meta -> activeAboutTranslation = meta }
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
                    }
                }

                }

                // Slim QURAN room header (collapses on scroll down, returns on scroll up)
                val activePage = successState?.activeMushafPage
                val surahMap = successState?.surahMap
                val activePageSurah = remember(activePage, surahMap) {
                    activePage?.let { resolveMushafPagePrimaryRange(it)?.first }
                        ?.let { surahMap?.get(it) }
                }
                val activeMenuSurah = (if (isMushafMode) activePageSurah else null) ?: successState?.surah
                // One file check per ayah, so off the main thread.
                val cachedCount by produceState(
                    0,
                    activeMenuSurah?.number,
                    activeMenuSurah?.ayahCount,
                    preferences.selectedReciter,
                    audioState.downloadProgress
                ) {
                    val target = activeMenuSurah
                    value = if (target != null) {
                        withContext(Dispatchers.IO) {
                            audioPlayer.countCachedAyat(
                                preferences.selectedReciter,
                                target.number,
                                target.ayahCount
                            )
                        }
                    } else {
                        0
                    }
                }
                val downloadProgress = audioState.downloadProgress
                val surahMenuItems = if (activeMenuSurah != null) {
                    buildList {
                        add(
                            RoomMenuItem(
                                label = lString(R.string.reader_mark_surah),
                                icon = RoomIcons.Check,
                                testTag = "header_mark_surah_btn",
                                onClick = { showMarkSurahSheet = true }
                            )
                        )
                        add(
                            RoomMenuItem(
                                label = if (downloadProgress != null) {
                                    lString(
                                        R.string.reader_downloading_audio,
                                        downloadProgress.first,
                                        downloadProgress.second
                                    )
                                } else {
                                    lString(
                                        R.string.reader_cached_count,
                                        cachedCount,
                                        activeMenuSurah.ayahCount
                                    )
                                },
                                icon = RoomIcons.Download,
                                testTag = "header_download_audio_btn",
                                enabled = downloadProgress == null,
                                onClick = {
                                    audioPlayer.downloadSurahForOffline(
                                        surah = activeMenuSurah.number,
                                        ayahCount = activeMenuSurah.ayahCount,
                                        reciter = preferences.selectedReciter
                                    )
                                }
                            )
                        )
                        if (surahSections.size >= 2 && !isMushafMode) {
                            add(
                                RoomMenuItem(
                                    label = lString(R.string.surah_sections_btn),
                                    icon = RoomIcons.Queue,
                                    testTag = "header_surah_sections_btn",
                                    onClick = { showSurahSectionsSheet = true }
                                )
                            )
                        }
                    }
                } else {
                    emptyList()
                }
                val headerTitle = when {
                    successState == null -> ""
                    isMushafMode && activePage != null -> activePageSurah?.transliteration ?: successState.surah.transliteration
                    else -> successState.surah.transliteration
                }
                val headerStatus = when {
                    successState == null -> ""
                    isMushafMode && activePage != null ->
                        lString(R.string.reader_header_status, activePage.juz, activePage.pageNumber)
                    else -> {
                        val juzNum = currentVisibleAyah?.juz ?: successState.surah.juzNumbers.firstOrNull()
                        val pageNum = currentVisibleAyah?.let { successState.ayahPageNumbers[it.ayah] }
                            ?: successState.ayahPageNumbers[successState.initialAyah]
                            ?: activePage?.pageNumber
                        when {
                            juzNum != null && pageNum != null -> lString(R.string.reader_header_status, juzNum, pageNum)
                            juzNum != null -> lString(R.string.reader_juz_badge, juzNum)
                            else -> ""
                        }
                    }
                }

                ReaderRoomHeader(
                    surfaceColors = surfaceColors,
                    glass = glass,
                    expanded = areBarsShown,
                    title = headerTitle,
                    status = headerStatus,
                    isMushafMode = isMushafMode,
                    hasSavedBookmarks = preferences.savedBookmarks.isNotEmpty(),
                    surahMenuItems = surahMenuItems,
                    onStatusClick = if (isMushafMode) {
                        { jumpSheetRequestId += 1 }
                    } else null,
                    onNavigateBack = onNavigateBack,
                    onToggleMushaf = {
                        onToggleLayoutMode(
                            if (isMushafMode) ReaderLayoutMode.AYAH_BY_AYAH else ReaderLayoutMode.MUSHAF_PAGE
                        )
                    },
                    onOpenBookmarks = { showBookmarksSheet = true },
                    onOpenAppearance = onOpenAppearance,
                    onOpenSettings = onOpenSettings,
                    onBarHeight = { headerPx = it },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                )

                ReaderShowBarsButton(
                    visible = !areBarsShown,
                    inGutter = barsWaitForTap && isSpread,
                    onClick = { isHeaderExpanded = true },
                    surfaceColors = surfaceColors,
                    glass = glass,
                    modifier = if (barsWaitForTap && isSpread) {
                        // Between the two pages, where it covers no word.
                        Modifier
                            .align(Alignment.BottomCenter)
                            .then(
                                if (isAudioActive) {
                                    Modifier
                                        .windowInsetsPadding(pageInsets.only(WindowInsetsSides.Horizontal))
                                        .padding(bottom = with(density) { restingBarPx.toDp() })
                                } else {
                                    Modifier.windowInsetsPadding(pageInsets)
                                }
                            )
                            .padding(8.dp)
                    } else {
                        Modifier
                            .align(Alignment.TopEnd)
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    }
                )
            }
        }
    }

    // Ayah Mark sheet (3 states)
    activeMarkAyah?.let { ayah ->
        val currentStatus = successState?.memorizationStatuses?.get(ayah.ayah)
            ?: MemorizationStatus.NOT_STARTED
        MarkMemorizationSheet(
            title = lString(R.string.reader_mark_ayah_title, ayah.ayah),
            currentStatus = currentStatus,
            ayahNumber = ayah.ayah,
            notStartedTag = "mark_ayah_not_started_item",
            memorizingTag = "mark_ayah_memorizing_item",
            memorizedTag = "mark_ayah_memorized_item",
            onSelect = { status ->
                activeMarkAyah = null
                viewModel.setAyahMemorization(ayah, status)
            },
            onDismiss = { activeMarkAyah = null }
        )
    }

    // Surah Mark sheet (3 states)
    if (showMarkSurahSheet && successState != null) {
        MarkMemorizationSheet(
            title = lString(R.string.reader_mark_surah_title, successState.surah.transliteration),
            currentStatus = null,
            ayahNumber = null,
            notStartedTag = "mark_surah_not_started_item",
            memorizingTag = "mark_surah_memorizing_item",
            memorizedTag = "mark_surah_memorized_item",
            onSelect = { status ->
                showMarkSurahSheet = false
                viewModel.setWholeSurahMemorization(status)
            },
            onDismiss = { showMarkSurahSheet = false }
        )
    }

    // Ayah More sheet (Note, Compare voice, Word details, Similar ayat, Copy, Share)
    activeMoreAyah?.let { ayah ->
        val surahName = successState?.surahMap?.get(ayah.surah)?.transliteration
            ?: lString(R.string.surah_fallback_name, ayah.surah)
        val note = successState?.ayahNotes?.get(ayah.ayah)
        val simCount = if (preferences.mutashabihatAlertsEnabled) {
            successState?.similarCountsByAyah?.get(ayah.ayah) ?: 0
        } else 0
        AyahMoreSheet(
            ayah = ayah,
            surahName = surahName,
            notePreview = note?.noteText,
            similarCount = simCount,
            onOpenNote = {
                activeMoreAyah = null
                activeNoteAyah = ayah
            },
            onOpenVoiceCompare = {
                activeMoreAyah = null
                audioPlayer.stop()
                activeVoiceCompareAyah = ayah
            },
            onOpenWordDetails = {
                activeMoreAyah = null
                activeWordInspection = WordInspectionRequest(ayah, 0)
                viewModel.inspectWordOccurrences(ayah, 0)
            },
            onOpenSimilar = {
                activeMoreAyah = null
                viewModel.openMutashabihatForAyah(ayah)
            },
            onCopy = {
                activeMoreAyah = null
                copyAyahToClipboard(ayah)
            },
            onShare = {
                activeMoreAyah = null
                shareAyah(ayah)
            },
            onDismiss = { activeMoreAyah = null }
        )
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
        val ownSurahState = successState?.takeIf { it.surah.number == req.ayah.surah }
        val heatmap = ownSurahState?.wordHeatmaps?.get(req.ayah.ayah to req.wordIndex)
        val simCount = ownSurahState?.similarCountsByAyah?.get(req.ayah.ayah) ?: 0
        val surahMap = successState?.surahMap.orEmpty()
        val reciterId = audioState.reciterId
        val inspectorTimingsReady by produceState(initialValue = false, viewModel, reciterId, req) {
            value = if (viewModel.hasWordTimings(reciterId)) {
                viewModel.loadWordTimings(reciterId)
            } else {
                false
            }
        }
        val wordClip = remember(inspectorTimingsReady, reciterId, req) {
            if (inspectorTimingsReady) {
                viewModel.getWordAudioClipWindow(reciterId, req.ayah.surah, req.ayah.ayah, req.wordIndex)
            } else {
                null
            }
        }
        WordInspectorSheet(
            request = req,
            arabicFontOption = preferences.arabicFontOption,
            heatmap = heatmap,
            similarCount = simCount,
            wordOccurrences = wordOccurrences,
            surahNameLookup = { s ->
                surahMap[s]?.transliteration ?: localizedResources.getString(R.string.surah_fallback_name, s)
            },
            onJumpToAyah = onJumpToSurahAyah,
            onPlayAyahAudio = {
                audioPlayer.playSingleAyahOnce(req.ayah.surah, req.ayah.ayah)
            },
            onPlayWordAudio = wordClip?.let { clip ->
                {
                    audioPlayer.playAyahSegmentOnce(
                        surah = req.ayah.surah,
                        ayah = req.ayah.ayah,
                        startMs = clip.startMs,
                        endMs = clip.endMs
                    )
                }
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
            sourceSurahName = surahMap[sourceAyah.surah]?.transliteration
                ?: localizedResources.getString(R.string.surah_fallback_name, sourceAyah.surah),
            matches = matches,
            surahNameLookup = { s ->
                surahMap[s]?.transliteration ?: localizedResources.getString(R.string.surah_fallback_name, s)
            },
            arabicFontOption = preferences.arabicFontOption,
            onJumpToAyah = onJumpToSurahAyah,
            onDismiss = viewModel::dismissMutashabihat
        )
    }

    activeTafsirAyah?.let { ayah ->
        val sName = successState?.surahMap?.get(ayah.surah)?.transliteration
            ?: localizedResources.getString(R.string.surah_fallback_name, ayah.surah)
        TafsirBottomSheet(
            ayah = ayah,
            surahLabel = sName,
            tafsirRepository = tafsirRepository,
            preferences = preferences,
            onOpenBookHadith = onOpenBookHadith,
            onDismiss = { activeTafsirAyah = null }
        )
    }

    if (showSurahSectionsSheet && successState != null) {
        SurahSectionsSheet(
            surahLabel = successState.surah.transliteration,
            sections = surahSections,
            onReadSection = { startAyah ->
                onJumpToSurahAyah(successState.surah.number, startAyah)
            },
            onReciteSection = { startAyah, endAyah ->
                onOpenRecite(successState.surah.number, startAyah, endAyah)
            },
            onDismiss = { showSurahSectionsSheet = false }
        )
    }

    activeVoiceCompareAyah?.let { ayah ->
        val sName = successState?.surahMap?.get(ayah.surah)?.transliteration
            ?: localizedResources.getString(R.string.surah_fallback_name, ayah.surah)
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
        val sName = successState?.surahMap?.get(ayah.surah)?.transliteration
            ?: localizedResources.getString(R.string.surah_fallback_name, ayah.surah)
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
        val sName = successState?.surahMap?.get(ayah.surah)?.transliteration
            ?: localizedResources.getString(R.string.surah_fallback_name, ayah.surah)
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

/** A bar at the bottom that fades with the header, or at once when motion is reduced. */
@Composable
private fun ReaderBarVisibility(visible: Boolean, content: @Composable () -> Unit) {
    val reduced = rememberReducedMotion()
    AnimatedVisibility(
        visible = visible,
        enter = if (reduced) fadeIn(snap()) else fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 3 },
        exit = if (reduced) fadeOut(snap()) else fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 3 }
    ) { content() }
}

@Composable
private fun ReaderRoomHeader(
    expanded: Boolean,
    title: String,
    status: String,
    isMushafMode: Boolean,
    hasSavedBookmarks: Boolean,
    surahMenuItems: List<RoomMenuItem> = emptyList(),
    onStatusClick: (() -> Unit)?,
    onNavigateBack: () -> Unit,
    onToggleMushaf: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit,
    onBarHeight: (Int) -> Unit,
    surfaceColors: ReadingSurfaceColors,
    glass: ReaderGlassSource,
    modifier: Modifier = Modifier
) {
    val colors = readerBarRoomColors(surfaceColors)
    val reduced = rememberReducedMotion()
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)

    CompositionLocalProvider(LocalRoomColors provides colors, LocalContentColor provides colors.ink) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = if (reduced) fadeIn(snap()) else fadeIn(tween(180)) + slideInVertically(tween(180)) { -it / 3 },
            exit = if (reduced) fadeOut(snap()) else fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 3 }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onBarHeight(it.height) }
                    // Keeps the clock and battery readable over scrolled text.
                    .statusBarScrim(surfaceColors.canvasBackground)
                    .windowInsetsPadding(sides)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    // With the bar's own 4dp these add up to the height the page was laid out for.
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                ReaderGlassBar(
                    surfaceColors = surfaceColors,
                    radius = ReaderBarRadius,
                    backdrop = glass.backdrop,
                    hazeState = glass.hazeState,
                    modifier = Modifier
                        .widthIn(max = ReaderMaxContentWidth)
                        .fillMaxWidth()
                        .testTag("reader_expanded_header_pill")
                ) {
                    ReaderHeaderBarRow(
                        back = {
                            RoomIconButton(
                                icon = RoomIcons.Back,
                                contentDescription = lString(R.string.cd_back),
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .testTag("reader_back_button")
                            )
                        },
                        title = {
                            Column(
                                modifier = if (onStatusClick != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(role = Role.Button, onClick = onStatusClick)
                                } else Modifier
                            ) {
                                if (title.isNotEmpty()) {
                                    Text(
                                        text = title,
                                        style = RoomType.BarTitle,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                }
                                if (status.isNotEmpty()) {
                                    Text(
                                        text = status,
                                        style = RoomType.Small,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                RoomIconButton(
                                    icon = RoomIcons.Tafsir,
                                    contentDescription = lString(R.string.cd_toggle_mushaf_view),
                                    onClick = onToggleMushaf,
                                    selected = isMushafMode,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .testTag("reader_toggle_mushaf_btn")
                                )
                                RoomIconButton(
                                    icon = RoomIcons.TextSize,
                                    contentDescription = lString(R.string.cd_appearance),
                                    onClick = onOpenAppearance,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .testTag("appearance_button")
                                )
                                RoomMenu(
                                    items = surahMenuItems + listOf(
                                        RoomMenuItem(
                                            label = lString(R.string.reader_menu_saved_ayat),
                                            icon = if (hasSavedBookmarks) RoomIcons.SaveFilled else RoomIcons.Save,
                                            testTag = "reader_bookmarks_btn",
                                            onClick = onOpenBookmarks
                                        ),
                                        RoomMenuItem(
                                            label = lString(R.string.settings_title),
                                            icon = RoomIcons.Settings,
                                            testTag = "reader_settings_btn",
                                            onClick = onOpenSettings
                                        )
                                    ),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .testTag("reader_more_menu_btn")
                                )
                            }
                        }
                    )
                }
            }
        }
    }
    }
}

/** The way back to the bars while they are hidden. */
@Composable
private fun ReaderShowBarsButton(
    visible: Boolean,
    inGutter: Boolean,
    onClick: () -> Unit,
    surfaceColors: ReadingSurfaceColors,
    glass: ReaderGlassSource,
    modifier: Modifier = Modifier
) {
    val reduced = rememberReducedMotion()
    val from = if (inGutter) 1 else -1
    AnimatedVisibility(
        visible = visible,
        enter = if (reduced) fadeIn(snap()) else fadeIn(tween(180)) + slideInVertically(tween(180)) { from * it / 2 },
        exit = if (reduced) fadeOut(snap()) else fadeOut(tween(140)) + slideOutVertically(tween(140)) { from * it / 2 },
        modifier = modifier
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            // The gutter is 42dp wide: a 40dp circle fits it, the touch target stays 48dp.
            val circle = if (inGutter) 40.dp else 48.dp
            ReaderGlassBar(
                surfaceColors = surfaceColors,
                radius = circle / 2,
                translucent = true,
                backdrop = glass.backdrop,
                hazeState = glass.hazeState,
                modifier = Modifier.size(circle)
            ) {
                Spacer(modifier = Modifier.size(circle))
            }
            // Over the glass, which keeps taps to itself.
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClick)
                    .testTag("reader_collapsed_header_pill"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = RoomIcons.ChevronDown,
                    contentDescription = lString(R.string.cd_expand_reader_header),
                    tint = readerBarRoomColors(surfaceColors).ink,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(if (inGutter) 180f else 0f)
                )
            }
        }
    }
}

private fun Modifier.statusBarScrim(color: Color): Modifier = composed {
    val statusBar = WindowInsets.statusBars
    val density = LocalDensity.current
    drawBehind {
        drawRect(color.copy(alpha = 0.92f), size = Size(size.width, statusBar.getTop(density).toFloat()))
    }
}

/**
 * Matches RoomScaffold's BarRow, keeping the title + short status beside the three actions on
 * 360dp phones at 100% text, and cleanly dropping them below the icons when large text would squeeze them.
 */
@Composable
private fun ReaderHeaderBarRow(
    back: @Composable () -> Unit,
    title: @Composable () -> Unit,
    actions: @Composable () -> Unit
) {
    val largeFont = LocalDensity.current.fontScale >= 1.3f
    Layout(
        contents = listOf(back, title, actions),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) { (backM, titleM, actionsM), constraints ->
        val gap = 6.dp.roundToPx()
        val minInlineWidth = 96.dp.roundToPx()
        val width = constraints.maxWidth
        val start = backM.firstOrNull()?.measure(Constraints())
        val end = actionsM.firstOrNull()?.measure(Constraints(maxWidth = width))
        val from = if (start == null) 0 else start.width + gap
        val between = (width - from - (end?.width?.let { if (it > 0) it + gap else 0 } ?: 0)).coerceAtLeast(0)
        val words = titleM.firstOrNull()
        val below = words != null && (largeFont || between < minInlineWidth)
        // On its own line the title keeps clear of the bar's rounded edge.
        val inset = if (below) 12.dp.roundToPx() else 0
        val room = if (below) width - inset * 2 else between
        val text = words?.measure(Constraints(minWidth = room, maxWidth = room))
        val top = maxOf(48.dp.roundToPx(), start?.height ?: 0, end?.height ?: 0, if (below) 0 else text?.height ?: 0)
        val height = if (below) top + (text?.height ?: 0) + gap else top
        layout(width, height) {
            start?.placeRelative(0, (top - start.height) / 2)
            end?.placeRelative(width - end.width, (top - end.height) / 2)
            text?.placeRelative(if (below) inset else from, if (below) top + gap else (top - text.height) / 2)
        }
    }
}

@Composable
private fun SurahOpeningHeader(
    surah: SurahInfo,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors
) {
    val language = LocalAppLanguage.current
    val revelationLabel = when (surah.revelationType) {
        RevelationType.MECCAN -> lString(R.string.revelation_meccan)
        RevelationType.MEDINAN -> lString(R.string.revelation_medinan)
    }

    val meaning = surah.localizedMeaning(language)
    val showMeaning = meaning.isNotBlank() && !meaning.equals(surah.transliteration, ignoreCase = true)
    val metaLine = lString(
        R.string.reader_surah_meta,
        surah.number,
        revelationLabel,
        lString(R.string.surah_ayah_count, surah.ayahCount)
    )
    val compact = LocalDensity.current.fontScale < 1.3f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top surah metadata block (clearly separated from Bismillah & ayahs below)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (compact) 6.dp else 12.dp, bottom = if (compact) 10.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (compact) {
                // Surah transliteration is already visible in the top bar directly above.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (showMeaning) {
                            Text(
                                text = meaning,
                                style = RoomType.RowTitle,
                                color = surfaceColors.primaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = metaLine,
                            style = RoomType.Small,
                            color = surfaceColors.secondaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = surah.arabicName,
                            fontFamily = AmiriFontFamily,
                            fontSize = 28.sp,
                            lineHeight = 36.sp,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                localeList = LocaleList("ar")
                            ),
                            color = surfaceColors.primaryInk,
                            textAlign = TextAlign.End
                        )
                    }
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = surah.arabicName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 32.sp,
                        lineHeight = 44.sp,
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

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = surah.transliteration,
                    style = RoomType.Heading,
                    color = surfaceColors.primaryInk,
                    textAlign = TextAlign.Center
                )

                if (showMeaning) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = meaning,
                        style = RoomType.Body,
                        color = surfaceColors.secondaryInk,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = metaLine,
                    style = RoomType.Small,
                    color = surfaceColors.secondaryInk,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Divider strictly between surah info header and Bismillah / surah content
        HorizontalDivider(thickness = 1.dp, color = surfaceColors.hairlineBorder)

        if (!surah.bismillah.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))
            val bismillahSize = (preferences.arabicFontSizeSp * 0.92f).coerceIn(22f, 40f)
            val formattedBismillah = remember(surah.bismillah, preferences.scriptStyle) {
                surah.bismillah.split(" ").joinToString(" ") {
                    QuranScriptFormatter.formatWord(it, preferences.scriptStyle)
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = rememberQuranDrawText(formattedBismillah, preferences.arabicFontOption),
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
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahReaderItem(
    ayah: Ayah,
    preferences: ReaderPreferences,
    surfaceColors: ReadingSurfaceColors,
    liftedBackground: Color,
    isSelected: Boolean,
    isPlayingAudio: Boolean,
    playingWordIndex: Int? = null,
    isBookmarked: Boolean,
    memorizationStatus: MemorizationStatus,
    similarCount: Int,
    ayahNote: AyahNoteEntity?,
    latinTransliteration: String?,
    translation: AyahTranslation?,
    translationMeta: TranslationMeta?,
    onToggleSelect: () -> Unit,
    onInspectWord: (Int) -> Unit,
    onPlayClick: () -> Unit,
    onOpenMark: () -> Unit,
    onBookmarkClick: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenTafsir: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenVoiceCompare: () -> Unit,
    onOpenNote: () -> Unit,
    onOpenMutashabihat: () -> Unit,
    onCopyAyah: () -> Unit,
    onShareAyah: () -> Unit,
    onOpenFootnote: (ayah: Int, entries: List<FootnoteEntry>, selectedNumber: String) -> Unit,
    onOpenAboutTranslation: (TranslationMeta) -> Unit
) {
    val tColors = tajweedColors
    val fontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
    val wordHighlight = remember(surfaceColors) { activeWordHighlightColors(surfaceColors) }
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
    val gemState = memorizationStatus.toGemState()
    val gemLabel = gemStateLabel(gemState)
    val isLifted = isSelected || isPlayingAudio
    val liftedShape = RoundedCornerShape(28.dp)

    val bodyLarge = MaterialTheme.typography.bodyLarge
    val arabicStyle = remember(bodyLarge) {
        bodyLarge.copy(
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.sp,
            localeList = LocaleList("ar")
        )
    }

    val playActionLabel = lString(R.string.cd_play_ayah, ayah.ayah)
    val markActionLabel = lString(R.string.cd_memorization_status, ayah.ayah)
    val saveActionLabel = if (isBookmarked) {
        lString(R.string.cd_remove_bookmark_ayah, ayah.ayah)
    } else {
        lString(R.string.cd_bookmark_ayah, ayah.ayah)
    }
    val tafsirActionLabel = lString(R.string.cd_open_tafsir, ayah.ayah)
    val noteActionLabel = lString(R.string.cd_ayah_note, ayah.ayah)
    val voiceActionLabel = lString(R.string.cd_voice_compare_ayah, ayah.ayah)
    val wordDetailsActionLabel = lString(R.string.reader_action_word_details)
    val similarActionLabel = lString(R.string.mutashabihat_pill, similarCount)
    val copyActionLabel = lString(R.string.reader_action_copy)
    val shareActionLabel = lString(R.string.reader_action_share)
    val selectedStateLabel = lString(R.string.reader_ayah_selected_state)
    val playingStateLabel = lString(R.string.reader_ayah_playing_state)

    val spokenState = remember(isSelected, isPlayingAudio, gemLabel, selectedStateLabel, playingStateLabel) {
        buildList {
            add(gemLabel)
            if (isPlayingAudio) add(playingStateLabel)
            if (isSelected) add(selectedStateLabel)
        }.joinToString(", ")
    }

    val currentToggleSelect by rememberUpdatedState(onToggleSelect)
    val currentInspectWord by rememberUpdatedState(onInspectWord)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isLifted) 12.dp else 0.dp, vertical = if (isLifted) 4.dp else 0.dp)
            .then(
                if (isLifted) {
                    Modifier
                        .clip(liftedShape)
                        .background(liftedBackground)
                        .then(
                            if (isPlayingAudio) {
                                Modifier.border(1.5.dp, surfaceColors.ornamentAccent, liftedShape)
                            } else Modifier
                        )
                } else {
                    Modifier.background(surfaceColors.canvasBackground)
                }
            )
            .clickable(role = Role.Button, onClick = onToggleSelect)
            .semantics {
                stateDescription = spokenState
                customActions = buildList {
                    add(CustomAccessibilityAction(playActionLabel) { onPlayClick(); true })
                    add(CustomAccessibilityAction(markActionLabel) { onOpenMark(); true })
                    add(CustomAccessibilityAction(saveActionLabel) { onBookmarkClick(); true })
                    add(CustomAccessibilityAction(tafsirActionLabel) { onOpenTafsir(); true })
                    add(CustomAccessibilityAction(noteActionLabel) { onOpenNote(); true })
                    add(CustomAccessibilityAction(voiceActionLabel) { onOpenVoiceCompare(); true })
                    add(CustomAccessibilityAction(wordDetailsActionLabel) { onInspectWord(0); true })
                    if (similarCount > 0) {
                        add(CustomAccessibilityAction(similarActionLabel) { onOpenMutashabihat(); true })
                    }
                    add(CustomAccessibilityAction(copyActionLabel) { onCopyAyah(); true })
                    add(CustomAccessibilityAction(shareActionLabel) { onShareAyah(); true })
                }
            }
            .padding(horizontal = if (isLifted) 16.dp else 20.dp, vertical = 16.dp)
            .testTag("ayah_item_${ayah.ayah}")
    ) {
        // Hero RTL Arabic words (exact measurement, justification and Tajweed preserved) + inline GemNumber
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(preferences.wordSpacingDp.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                formattedWords.forEachIndexed { wIdx, word ->
                    val styled = remember(
                        word,
                        preferences.tajweedColorsEnabled,
                        enabledRules,
                        tColors,
                        preferences.arabicFontOption,
                        preferences.scriptStyle
                    ) {
                        buildTajweedAnnotatedString(
                            text = word,
                            enabled = preferences.tajweedColorsEnabled,
                            colors = tColors,
                            enabledRules = enabledRules,
                            font = preferences.arabicFontOption
                        )
                    }
                    val room = rememberDrawnWidthRoom()
                    val isActiveWord = isPlayingAudio && playingWordIndex == wIdx
                    Text(
                        text = styled,
                        fontFamily = fontFamily,
                        fontSize = preferences.arabicFontSizeSp.sp,
                        lineHeight = (preferences.arabicFontSizeSp * preferences.arabicLineHeightMultiplier).sp,
                        style = arabicStyle,
                        color = surfaceColors.primaryInk,
                        onTextLayout = room.onTextLayout,
                        modifier = Modifier
                            .pointerInput(ayah.surah, ayah.ayah, wIdx) {
                                detectTapGestures(
                                    onTap = { currentToggleSelect() },
                                    onLongPress = { currentInspectWord(wIdx) }
                                )
                            }
                            .activeWordHighlight(isActiveWord, wordHighlight)
                            .then(
                                if (isActiveWord) {
                                    Modifier.testTag("active_playing_word_${ayah.surah}_${ayah.ayah}_$wIdx")
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 2.dp)
                            .then(room.modifier)
                    )
                }

                GemNumber(
                    number = ayah.ayah,
                    state = gemState,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        // Optional LTR Latin transliteration
        if (preferences.showLatinTransliteration && !latinTransliteration.isNullOrBlank()) {
            AyahLatinTransliterationBlock(
                latinText = latinTransliteration,
                fontSizeSp = (preferences.translationFontSizeSp - 0.5f).coerceAtLeast(12f),
                textColor = surfaceColors.ornamentAccent,
                modifier = Modifier.testTag("latin_ayah_${ayah.ayah}")
            )
        }

        // Unmodified LTR QuranEnc / Kemenag translation
        if (translation != null && translationMeta != null) {
            AyahTranslationBlock(
                translation = translation,
                meta = translationMeta,
                onOpenFootnote = onOpenFootnote,
                onOpenAboutTranslation = onOpenAboutTranslation,
                showAttribution = false,
                showFullFooterActions = false,
                showFootnotes = preferences.showFootnotes,
                translationFontSizeSp = preferences.translationFontSizeSp
            )
        }

        // Quiet marker line under translation when bookmarked, noted, similar ayat exist, or sajdah
        val hasMarkers = isBookmarked || ayahNote != null || similarCount > 0 || isSajdah
        if (hasMarkers) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSajdah) {
                    Box(
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "۩ ${lString(R.string.mushaf_sajdah_badge)}",
                            style = RoomType.Small,
                            color = surfaceColors.secondaryInk
                        )
                    }
                }
                if (isBookmarked) {
                    QuietMarkerLink(
                        label = lString(R.string.reader_action_saved),
                        color = surfaceColors.ornamentAccent,
                        onClick = onOpenBookmarks,
                        modifier = Modifier.testTag("ayah_marker_saved_${ayah.ayah}")
                    )
                }
                if (ayahNote != null) {
                    QuietMarkerLink(
                        label = lString(R.string.reader_action_note),
                        color = surfaceColors.ornamentAccent,
                        onClick = onOpenNote,
                        modifier = Modifier.testTag("ayah_marker_note_${ayah.ayah}")
                    )
                }
                if (similarCount > 0) {
                    QuietMarkerLink(
                        label = lString(R.string.mutashabihat_pill, similarCount),
                        color = surfaceColors.ornamentAccent,
                        onClick = onOpenMutashabihat,
                        modifier = Modifier.testTag("mutashabihat_pill_${ayah.ayah}")
                    )
                }
            }
        }

        // Action row composed ONLY for the lifted ayah (selected or currently playing)
        if (isLifted) {
            Spacer(modifier = Modifier.height(if (hasMarkers) 2.dp else 10.dp))
            AyahLiftedActionRow(
                ayahNumber = ayah.ayah,
                isBookmarked = isBookmarked,
                surfaceColors = surfaceColors,
                onPlay = onPlayClick,
                onMark = onOpenMark,
                onSave = onBookmarkClick,
                onTafsir = onOpenTafsir,
                onMore = onOpenMore
            )
        }
    }

    if (!isLifted) {
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            thickness = 1.dp,
            color = surfaceColors.hairlineBorder
        )
    }
}

@Composable
private fun QuietMarkerLink(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            style = RoomType.Small.copy(fontWeight = FontWeight.SemiBold),
            color = color
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahLiftedActionRow(
    ayahNumber: Int,
    isBookmarked: Boolean,
    surfaceColors: ReadingSurfaceColors,
    onPlay: () -> Unit,
    onMark: () -> Unit,
    onSave: () -> Unit,
    onTafsir: () -> Unit,
    onMore: () -> Unit
) {
    val largeFont = LocalDensity.current.fontScale >= 1.3f
    val playCd = lString(R.string.cd_play_ayah, ayahNumber)
    val markCd = lString(R.string.cd_memorization_status, ayahNumber)
    val saveCd = if (isBookmarked) {
        lString(R.string.cd_remove_bookmark_ayah, ayahNumber)
    } else {
        lString(R.string.cd_bookmark_ayah, ayahNumber)
    }
    val tafsirCd = lString(R.string.cd_open_tafsir, ayahNumber)
    val moreCd = lString(R.string.room_more)

    if (largeFont) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ayah_actions_$ayahNumber"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AyahLiftedActionItem(
                icon = RoomIcons.Play,
                label = lString(R.string.reader_action_play),
                contentDescription = playCd,
                tint = surfaceColors.primaryInk,
                onClick = onPlay,
                modifier = Modifier.testTag("play_ayah_$ayahNumber")
            )
            AyahLiftedActionItem(
                icon = RoomIcons.Check,
                label = lString(R.string.reader_action_mark),
                contentDescription = markCd,
                tint = surfaceColors.primaryInk,
                onClick = onMark,
                modifier = Modifier.testTag("memorization_ayah_$ayahNumber")
            )
            AyahLiftedActionItem(
                icon = if (isBookmarked) RoomIcons.SaveFilled else RoomIcons.Save,
                label = if (isBookmarked) lString(R.string.reader_action_saved) else lString(R.string.reader_action_save),
                contentDescription = saveCd,
                tint = if (isBookmarked) surfaceColors.ornamentAccent else surfaceColors.primaryInk,
                onClick = onSave,
                modifier = Modifier.testTag("bookmark_ayah_$ayahNumber")
            )
            AyahLiftedActionItem(
                icon = RoomIcons.Tafsir,
                label = lString(R.string.reader_action_tafsir),
                contentDescription = tafsirCd,
                tint = surfaceColors.primaryInk,
                onClick = onTafsir,
                modifier = Modifier.testTag("tafsir_ayah_$ayahNumber")
            )
            AyahLiftedActionItem(
                icon = RoomIcons.More,
                label = lString(R.string.room_more),
                contentDescription = moreCd,
                tint = surfaceColors.primaryInk,
                onClick = onMore,
                modifier = Modifier.testTag("more_ayah_$ayahNumber")
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ayah_actions_$ayahNumber"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AyahLiftedActionItem(
                icon = RoomIcons.Play,
                label = lString(R.string.reader_action_play),
                contentDescription = playCd,
                tint = surfaceColors.primaryInk,
                onClick = onPlay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("play_ayah_$ayahNumber")
            )
            AyahLiftedActionItem(
                icon = RoomIcons.Check,
                label = lString(R.string.reader_action_mark),
                contentDescription = markCd,
                tint = surfaceColors.primaryInk,
                onClick = onMark,
                modifier = Modifier
                    .weight(1f)
                    .testTag("memorization_ayah_$ayahNumber")
            )
            AyahLiftedActionItem(
                icon = if (isBookmarked) RoomIcons.SaveFilled else RoomIcons.Save,
                label = if (isBookmarked) lString(R.string.reader_action_saved) else lString(R.string.reader_action_save),
                contentDescription = saveCd,
                tint = if (isBookmarked) surfaceColors.ornamentAccent else surfaceColors.primaryInk,
                onClick = onSave,
                modifier = Modifier
                    .weight(1f)
                    .testTag("bookmark_ayah_$ayahNumber")
            )
            AyahLiftedActionItem(
                icon = RoomIcons.Tafsir,
                label = lString(R.string.reader_action_tafsir),
                contentDescription = tafsirCd,
                tint = surfaceColors.primaryInk,
                onClick = onTafsir,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tafsir_ayah_$ayahNumber")
            )
            AyahLiftedActionItem(
                icon = RoomIcons.More,
                label = lString(R.string.room_more),
                contentDescription = moreCd,
                tint = surfaceColors.primaryInk,
                onClick = onMore,
                modifier = Modifier
                    .weight(1f)
                    .testTag("more_ayah_$ayahNumber")
            )
        }
    }
}

@Composable
private fun AyahLiftedActionItem(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = RoomType.Action,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarkMemorizationSheet(
    title: String,
    currentStatus: MemorizationStatus?,
    ayahNumber: Int?,
    notStartedTag: String,
    memorizingTag: String,
    memorizedTag: String,
    onSelect: (MemorizationStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = roomPaper()
    val options = listOf(
        Triple(MemorizationStatus.NOT_STARTED, lString(R.string.status_not_started), notStartedTag),
        Triple(MemorizationStatus.MEMORIZING, lString(R.string.status_memorizing), memorizingTag),
        Triple(MemorizationStatus.MEMORIZED, lString(R.string.status_memorized), memorizedTag)
    )
    RoomSheet(
        onDismiss = onDismiss,
        title = title,
        modifier = Modifier.testTag("reader_mark_sheet")
    ) {
        options.forEach { (status, label, tag) ->
            val gemState = status.toGemState()
            RoomRow(
                title = label,
                onClick = { onSelect(status) },
                leading = {
                    if (ayahNumber != null) {
                        GemNumber(number = ayahNumber, state = gemState)
                    } else {
                        val fill = when (gemState) {
                            GemState.KNOWN -> colors.accent
                            GemState.LEARNING -> colors.half
                            GemState.NOT_STARTED -> colors.button
                        }
                        Gem(
                            size = 24.dp,
                            color = fill,
                            ring = if (gemState != GemState.KNOWN) colors.outline else null
                        )
                    }
                },
                checked = if (currentStatus != null) currentStatus == status else null,
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AyahMoreSheet(
    ayah: Ayah,
    surahName: String,
    notePreview: String?,
    similarCount: Int,
    onOpenNote: () -> Unit,
    onOpenVoiceCompare: () -> Unit,
    onOpenWordDetails: () -> Unit,
    onOpenSimilar: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = roomPaper()
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.reader_ayah_more_title, surahName, ayah.surah, ayah.ayah),
        modifier = Modifier.testTag("ayah_more_sheet")
    ) {
        RoomRow(
            title = lString(R.string.reader_action_note),
            supporting = notePreview?.takeIf { it.isNotBlank() },
            leading = { Icon(RoomIcons.Note, null, Modifier.size(22.dp), tint = colors.ink) },
            onClick = onOpenNote,
            modifier = Modifier.testTag("note_ayah_${ayah.ayah}")
        )
        RoomRow(
            title = lString(R.string.reader_action_compare_voice),
            leading = { Icon(RoomIcons.Voice, null, Modifier.size(22.dp), tint = colors.ink) },
            onClick = onOpenVoiceCompare,
            modifier = Modifier.testTag("voice_compare_ayah_${ayah.ayah}")
        )
        RoomRow(
            title = lString(R.string.reader_action_word_details),
            leading = { Icon(RoomIcons.Info, null, Modifier.size(22.dp), tint = colors.ink) },
            onClick = onOpenWordDetails,
            modifier = Modifier.testTag("word_details_ayah_${ayah.ayah}")
        )
        if (similarCount > 0) {
            RoomRow(
                title = lString(R.string.mutashabihat_pill, similarCount),
                leading = { Icon(RoomIcons.Repeat, null, Modifier.size(22.dp), tint = colors.ink) },
                onClick = onOpenSimilar,
                modifier = Modifier.testTag("mutashabihat_more_ayah_${ayah.ayah}")
            )
        }
        RoomRow(
            title = lString(R.string.reader_action_copy),
            leading = { Icon(RoomIcons.Copy, null, Modifier.size(22.dp), tint = colors.ink) },
            onClick = onCopy,
            modifier = Modifier.testTag("copy_ayah_${ayah.ayah}")
        )
        RoomRow(
            title = lString(R.string.reader_action_share),
            leading = { Icon(RoomIcons.Share, null, Modifier.size(22.dp), tint = colors.ink) },
            onClick = onShare,
            modifier = Modifier.testTag("share_ayah_${ayah.ayah}")
        )
    }
}

@Composable
private fun SurahFooterNavigation(
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    RoomButtonRow(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        if (hasPrevious) {
            RoomButton(
                text = lString(R.string.reader_prev_surah_btn),
                onClick = onPrevious,
                style = RoomButtonStyle.SECONDARY,
                icon = RoomIcons.Back,
                modifier = Modifier.testTag("prev_surah_button")
            )
        }
        if (hasNext) {
            RoomButton(
                text = lString(R.string.reader_next_surah_btn),
                onClick = onNext,
                style = RoomButtonStyle.PRIMARY,
                icon = RoomIcons.ChevronEnd,
                modifier = Modifier.testTag("next_surah_button")
            )
        }
    }
}

/**
 * Play, Recite, Commute in a floating pill; in Mushaf mode, RTL page arrows at both ends. At large
 * text the buttons stack in a wider panel. The margins around it keep the height the Quran page was
 * laid out for.
 */
@Composable
private fun ReaderActionBar(
    mushafPage: Int?,
    surfaceColors: ReadingSurfaceColors,
    glass: ReaderGlassSource,
    collapsed: Boolean = false,
    onExpand: () -> Unit = {},
    onGoToPage: (Int) -> Unit,
    onListen: () -> Unit,
    onRecite: () -> Unit,
    onCommute: () -> Unit
) {
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    val largeFont = LocalDensity.current.fontScale >= 1.3f
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600
    val side = when {
        !largeFont -> 16.dp
        mushafPage != null && !isWideScreen -> 4.dp
        else -> 8.dp
    }
    val colors = readerBarRoomColors(surfaceColors, wash = largeFont)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(sides)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = side,
                end = side,
                top = if (largeFont) 1.dp else 5.dp,
                // The text buttons this pill replaced were 2dp taller outside Mushaf mode.
                bottom = if (largeFont) 4.dp else if (mushafPage == null) 10.dp else 8.dp
            ),
        contentAlignment = if (collapsed) Alignment.TopEnd else Alignment.TopCenter
    ) {
        if (collapsed) {
            ReaderGlassBar(
                surfaceColors = surfaceColors,
                radius = 28.dp,
                backdrop = glass.backdrop,
                hazeState = glass.hazeState,
                modifier = Modifier.testTag("reader_floating_toolbar")
            ) {
                CompositionLocalProvider(LocalRoomColors provides colors, LocalContentColor provides colors.ink) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        RoomPlayButton(
                            playing = false,
                            onClick = onListen,
                            contentDescription = lString(R.string.reader_listen_btn),
                            size = 48.dp,
                            modifier = Modifier.clip(CircleShape).testTag("toolbar_listen_btn")
                        )
                        val expandBarCd = lString(R.string.cd_expand_reader_bar)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onExpand)
                                .semantics { contentDescription = expandBarCd }
                                .testTag("toolbar_expand_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = RoomIcons.ChevronDown,
                                contentDescription = null,
                                tint = colors.ink,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = 180f }
                            )
                        }
                    }
                }
            }
        } else {
        ReaderGlassBar(
            surfaceColors = surfaceColors,
            radius = if (largeFont) ReaderDockRadius else 26.dp,
            backdrop = glass.backdrop,
            hazeState = glass.hazeState,
            modifier = (if (largeFont) Modifier.widthIn(max = ReaderMaxContentWidth).fillMaxWidth() else Modifier)
                .testTag("reader_floating_toolbar")
        ) {
            CompositionLocalProvider(LocalRoomColors provides colors, LocalContentColor provides colors.ink) {
                if (!largeFont) {
                    // Authentic Quran RTL navigation: Next Page (<) on LEFT, Previous Page (>) on RIGHT
                    val direction = if (mushafPage != null) LayoutDirection.Ltr else LocalLayoutDirection.current
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        Row(
                            modifier = Modifier
                                // Without a page arrow after it, the last label keeps clear of the rounded end.
                                .padding(
                                    start = if (mushafPage == null) 6.dp else 6.dp,
                                    end = if (mushafPage == null) 14.dp else 6.dp,
                                    top = 3.dp,
                                    bottom = 3.dp
                                )
                                .heightIn(min = 52.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (mushafPage != null) {
                                MushafPageTurnButton(
                                    isNext = true,
                                    enabled = mushafPage < 604,
                                    onClick = { onGoToPage(mushafPage + 1) },
                                    modifier = Modifier.clip(CircleShape).testTag("mushaf_next_page_btn")
                                )
                            }
                            RoomPlayButton(
                                playing = false,
                                onClick = onListen,
                                contentDescription = lString(R.string.reader_listen_btn),
                                size = 48.dp,
                                modifier = Modifier.clip(CircleShape).testTag("toolbar_listen_btn")
                            )
                            MushafCompactActionButton(
                                icon = RoomIcons.Mic,
                                label = lString(R.string.reader_recite_btn),
                                onClick = onRecite,
                                modifier = Modifier
                                    .widthIn(min = 64.dp)
                                    .testTag("toolbar_recite_btn")
                            )
                            MushafCompactActionButton(
                                icon = RoomIcons.Listen,
                                label = lString(R.string.reader_dock_commute),
                                onClick = onCommute,
                                modifier = Modifier
                                    .widthIn(min = 64.dp)
                                    .testTag("toolbar_commute_btn")
                            )
                            if (mushafPage != null) {
                                MushafPageTurnButton(
                                    isNext = false,
                                    enabled = mushafPage > 1,
                                    onClick = { onGoToPage(mushafPage - 1) },
                                    modifier = Modifier.clip(CircleShape).testTag("mushaf_prev_page_btn")
                                )
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.padding(8.dp)) {
                        if (mushafPage == null) {
                RoomButtonRow(
                    leading = {
                        RoomPlayButton(
                            playing = false,
                            onClick = onListen,
                            contentDescription = lString(R.string.reader_listen_btn),
                            modifier = Modifier.clip(CircleShape).testTag("toolbar_listen_btn")
                        )
                    }
                ) {
                    RoomButton(
                        text = lString(R.string.reader_recite_btn),
                        onClick = onRecite,
                        style = RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.Mic,
                        modifier = Modifier.testTag("toolbar_recite_btn")
                    )
                    RoomButton(
                        text = lString(R.string.reader_dock_commute),
                        onClick = onCommute,
                        style = RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.Listen,
                        modifier = Modifier.testTag("toolbar_commute_btn")
                    )
                }
                        } else {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MushafPageTurnButton(
                                isNext = true,
                                enabled = mushafPage < 604,
                                onClick = { onGoToPage(mushafPage + 1) },
                                modifier = Modifier.clip(CircleShape).testTag("mushaf_next_page_btn")
                            )
                            RoomPlayButton(
                                playing = false,
                                onClick = onListen,
                                contentDescription = lString(R.string.reader_listen_btn),
                                modifier = Modifier.clip(CircleShape).testTag("toolbar_listen_btn")
                            )
                            MushafPageTurnButton(
                                isNext = false,
                                enabled = mushafPage > 1,
                                onClick = { onGoToPage(mushafPage - 1) },
                                modifier = Modifier.clip(CircleShape).testTag("mushaf_prev_page_btn")
                            )
                        }
                        RoomButtonRow {
                            RoomButton(
                                text = lString(R.string.reader_recite_btn),
                                onClick = onRecite,
                                style = RoomButtonStyle.SECONDARY,
                                icon = RoomIcons.Mic,
                                modifier = Modifier.testTag("toolbar_recite_btn")
                            )
                            RoomButton(
                                text = lString(R.string.reader_dock_commute),
                                onClick = onCommute,
                                style = RoomButtonStyle.SECONDARY,
                                icon = RoomIcons.Listen,
                                modifier = Modifier.testTag("toolbar_commute_btn")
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
}

@Composable
private fun MushafCompactActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = roomColors()
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.button)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = RoomType.Action,
            color = colors.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MushafPageTurnButton(
    isNext: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = roomColors()
    val cd = lString(if (isNext) R.string.mushaf_next_page else R.string.mushaf_prev_page)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(colors.button)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = RoomIcons.ChevronEnd,
            contentDescription = cd,
            tint = colors.ink,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    rotationZ = if (isNext) 180f else 0f
                    alpha = if (enabled) 1f else 0.4f
                }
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
    val colors = roomPaper()

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.mushaf_ayah_sheet_title, surahName, ayah.ayah),
        action = {
            RoomButtonRow(
                leading = {
                    RoomPlayButton(
                        playing = false,
                        onClick = onPlayAyah,
                        contentDescription = lString(R.string.mushaf_action_play),
                        modifier = Modifier.testTag("mushaf_sheet_play_btn")
                    )
                }
            ) {
                RoomButton(
                    text = lString(R.string.mushaf_ayah_inspect_word),
                    onClick = onInspectWord,
                    style = RoomButtonStyle.PRIMARY,
                    modifier = Modifier.testTag("mushaf_sheet_inspect_word_btn")
                )
                RoomButton(
                    text = lString(R.string.mushaf_ayah_open_tafsir),
                    onClick = onOpenTafsir,
                    style = RoomButtonStyle.SECONDARY,
                    modifier = Modifier.testTag("mushaf_sheet_tafsir_btn")
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.lifted)
                    .padding(14.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = rememberQuranDrawText(arabicText, preferences.arabicFontOption) +
                            AnnotatedString(
                                " " + formatArabicAyahMarker(
                                    ayah.ayah,
                                    preferences.ayahNumberStyle,
                                    preferences.arabicFontOption
                                )
                            ),
                        fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                        fontSize = 24.sp,
                        lineHeight = 40.sp,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        color = colors.ink,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!latin.isNullOrBlank()) {
                Text(
                    text = latin.orEmpty(),
                    style = RoomType.Body.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = colors.accent,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RoomLoading()
                }
            } else if (!translation?.text.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    meta?.let { m ->
                        Text(
                            text = m.title,
                            style = RoomType.Small,
                            color = colors.muted
                        )
                    }
                    Text(
                        text = translation?.text.orEmpty(),
                        style = RoomType.Body.copy(
                            fontSize = preferences.translationFontSizeSp.sp,
                            lineHeight = (preferences.translationFontSizeSp * 1.48f).sp
                        ),
                        color = colors.ink
                    )
                }
            } else {
                Text(
                    text = lString(R.string.mushaf_ayah_no_translation),
                    style = RoomType.Body,
                    color = colors.muted
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun ReaderStatusBarIcons(dark: Boolean) {
    val view = LocalView.current
    val window = view.context.findActivity()?.window ?: return
    LaunchedEffect(window, dark) {
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = dark
    }
}
