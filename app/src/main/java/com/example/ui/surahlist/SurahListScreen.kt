package com.example.ui.surahlist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppLanguage
import com.example.data.AudioLoopMode
import com.example.data.AudioPlaybackState
import com.example.data.JuzInfo
import com.example.data.ReadingBookmark
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.data.SurahQueueItem
import com.example.ui.LocalBottomDockClearance
import com.example.ui.components.ExpressiveLoadingBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChromeTokens
import com.example.ui.components.GlassHeaderOrbButton
import com.example.ui.components.GlassInnerOrbButton
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassScreenCanvas
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.LocalPaperGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.components.SavedBookmarksSheet
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahListScreen(
    viewModel: SurahListViewModel,
    audioState: AudioPlaybackState = AudioPlaybackState(),
    savedBookmarks: List<ReadingBookmark> = emptyList(),
    lastReadBookmark: ReadingBookmark? = null,
    isQueueSelectMode: Boolean = false,
    onQueueSelectModeChange: (Boolean) -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    onOpenSurah: (surahNumber: Int, initialAyah: Int) -> Unit,
    onRemoveSavedBookmark: (surahNumber: Int, ayahNumber: Int) -> Unit = { _, _ -> },
    onPlaySurahQueue: (List<SurahQueueItem>, AudioLoopMode) -> Unit = { _, _ -> },
    onToggleAudioPlayPause: () -> Unit = {},
    onPreviousSurah: () -> Unit = {},
    onNextSurah: () -> Unit = {},
    onCycleLoopMode: () -> Unit = {},
    onStopAudio: () -> Unit = {},
    // For the room's own actions: resume, the listen queue and reading display.
    onResumeReading: () -> Unit = {},
    onToggleQueue: () -> Unit = {},
    onOpenDisplay: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val bottomDockClearance = LocalBottomDockClearance.current

    var selectedSurahNumbers by rememberSaveable { mutableStateOf<List<Int>>(emptyList()) }
    var selectedQueueLoopMode by rememberSaveable { mutableStateOf(AudioLoopMode.LOOP_ALL_QUEUE) }
    var showBookmarksSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isQueueSelectMode) {
        if (isQueueSelectMode && selectedSurahNumbers.isEmpty() && audioState.surahQueue.isNotEmpty()) {
            selectedSurahNumbers = audioState.surahQueue.map { it.surah }
            selectedQueueLoopMode = audioState.loopMode
        } else if (!isQueueSelectMode) {
            selectedSurahNumbers = emptyList()
        }
    }

    BackHandler(enabled = isQueueSelectMode) {
        onQueueSelectModeChange(false)
        selectedSurahNumbers = emptyList()
    }

    val allSurahsByNumber = remember(uiState) {
        (uiState as? SurahListUiState.Success)?.allSurahs?.associateBy { it.number }.orEmpty()
    }

    val showMiniPlayer = !isQueueSelectMode && audioState.surah != null
    val overlayExtraBottomPadding = if (showMiniPlayer) 120.dp else 0.dp

    GlassScreenCanvas { backdrop, tokens ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isQueueSelectMode) {
                GlassTopBar(
                    title = if (selectedSurahNumbers.isEmpty()) {
                        lString(R.string.surah_queue_select_title)
                    } else {
                        lString(R.string.surah_queue_selected_count, selectedSurahNumbers.size)
                    },
                    onNavigateBack = {
                        onQueueSelectModeChange(false)
                        selectedSurahNumbers = emptyList()
                    },
                    backIcon = Icons.Filled.Close,
                    backContentDescription = lString(R.string.action_close),
                    backTestTag = "queue_select_close_btn",
                    backdrop = backdrop,
                    tokens = tokens,
                    actions = {
                        if (selectedSurahNumbers.isNotEmpty()) {
                            GlassPillButton(
                                text = lString(R.string.action_clear),
                                onClick = { selectedSurahNumbers = emptyList() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                testTag = "queue_select_clear_btn"
                            )
                        }
                    }
                )
            } else {
                GlassTopBar(
                    title = lString(R.string.home_bento_quran_title),
                    onNavigateBack = onNavigateBack,
                    backIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                    backContentDescription = lString(R.string.hub_back_to_home_cd),
                    backTestTag = "surah_list_back_btn",
                    backdrop = backdrop,
                    tokens = tokens,
                    actions = {
                        GlassHeaderOrbButton(
                            icon = if (savedBookmarks.isNotEmpty()) {
                                Icons.Filled.Bookmark
                            } else {
                                Icons.Outlined.BookmarkBorder
                            },
                            contentDescription = lString(R.string.cd_open_saved_bookmarks),
                            onClick = { showBookmarksSheet = true },
                            iconTint = if (savedBookmarks.isNotEmpty()) tokens.accentInk else tokens.cardPrimaryInk,
                            backdrop = backdrop,
                            testTag = "surah_list_bookmarks_btn"
                        )
                    }
                )
            }

            // Sticky multi-Surah queue action banner directly under top bar
            AnimatedVisibility(
                visible = isQueueSelectMode,
                enter = slideInVertically { -it / 2 } + fadeIn(),
                exit = slideOutVertically { -it / 2 } + fadeOut()
            ) {
                QueueSelectionActionBanner(
                    selectedCount = selectedSurahNumbers.size,
                    loopMode = selectedQueueLoopMode,
                    tokens = tokens,
                    onCycleLoopMode = {
                        selectedQueueLoopMode = when (selectedQueueLoopMode) {
                            AudioLoopMode.OFF -> AudioLoopMode.LOOP_CURRENT_SURAH
                            AudioLoopMode.LOOP_CURRENT_SURAH -> AudioLoopMode.LOOP_ALL_QUEUE
                            AudioLoopMode.LOOP_ALL_QUEUE -> AudioLoopMode.OFF
                        }
                    },
                    onCancel = {
                        onQueueSelectModeChange(false)
                        selectedSurahNumbers = emptyList()
                    },
                    onStartQueue = {
                        val queue = selectedSurahNumbers.mapNotNull { num ->
                            allSurahsByNumber[num]?.let { info ->
                                SurahQueueItem(surah = info.number, ayahCount = info.ayahCount)
                            }
                        }
                        if (queue.isNotEmpty()) {
                            onPlaySurahQueue(queue, selectedQueueLoopMode)
                            onQueueSelectModeChange(false)
                            selectedSurahNumbers = emptyList()
                        }
                    }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                when (val state = uiState) {
                    is SurahListUiState.Loading -> {
                        ExpressiveLoadingBox(
                            caption = lString(R.string.loading_quran),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp)
                        )
                    }

                    is SurahListUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GlassCard(
                                cornerRadius = 28.dp,
                                modifier = Modifier.widthIn(max = 420.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = lString(R.string.error_loading_quran),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = tokens.cardPrimaryInk
                                    )
                                    GlassPillButton(
                                        text = lString(R.string.action_retry),
                                        onClick = { viewModel.loadSurahs() },
                                        emphasized = true,
                                        testTag = "retry_load_button"
                                    )
                                }
                            }
                        }
                    }

                    is SurahListUiState.Success -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                                .testTag("surah_list"),
                            contentPadding = PaddingValues(
                                top = 10.dp,
                                bottom = bottomDockClearance + overlayExtraBottomPadding + 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "search_bar") {
                                GlassSearchBar(
                                    query = state.searchQuery,
                                    onQueryChange = viewModel::onSearchQueryChange,
                                    placeholder = lString(R.string.search_surah_hint),
                                    clearContentDescription = lString(R.string.cd_clear_search),
                                    inputTestTag = "search_surah_input",
                                    clearTestTag = "clear_search_button",
                                    backdrop = backdrop,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }

                            item(key = "juz_filters") {
                                JuzFilterRow(
                                    juzs = state.juzs,
                                    selectedJuz = state.selectedJuz,
                                    onSelectJuz = viewModel::onJuzSelected,
                                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                                )
                            }

                            if (state.filteredSurahs.isEmpty()) {
                                item(key = "empty_search") {
                                    EmptySearchState(
                                        tokens = tokens,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    )
                                }
                            } else {
                                items(
                                    items = state.filteredSurahs,
                                    key = { it.number }
                                ) { surah ->
                                    val targetAyah = surah.startAyahForJuz(state.selectedJuz)
                                    val queueOrder = selectedSurahNumbers.indexOf(surah.number)
                                    val isPlayingSurah = audioState.surah == surah.number
                                    SurahRow(
                                        surah = surah,
                                        language = language,
                                        selectedJuz = state.selectedJuz,
                                        juzStartAyah = targetAyah,
                                        isSelectMode = isQueueSelectMode,
                                        selectionOrderIndex = queueOrder.takeIf { it >= 0 },
                                        isCurrentlyPlaying = isPlayingSurah,
                                        tokens = tokens,
                                        onClick = {
                                            if (isQueueSelectMode) {
                                                selectedSurahNumbers = if (surah.number in selectedSurahNumbers) {
                                                    selectedSurahNumbers - surah.number
                                                } else {
                                                    selectedSurahNumbers + surah.number
                                                }
                                            } else {
                                                onOpenSurah(surah.number, targetAyah)
                                            }
                                        },
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating liquid-glass Mini-Player hovering cleanly above the floating dock
                androidx.compose.animation.AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = bottomDockClearance + 4.dp)
                        .widthIn(max = 600.dp)
                ) {
                    val playingSurahNum = audioState.surah
                    val playingSurahInfo = playingSurahNum?.let { allSurahsByNumber[it] }
                    if (playingSurahNum != null) {
                        SurahListMiniPlayerBar(
                            audioState = audioState,
                            surahName = playingSurahInfo?.transliteration ?: "Surah $playingSurahNum",
                            tokens = tokens,
                            onOpenPlayingSurah = {
                                onOpenSurah(playingSurahNum, audioState.currentAyah ?: 1)
                            },
                            onTogglePlayPause = onToggleAudioPlayPause,
                            onPreviousSurah = onPreviousSurah,
                            onNextSurah = onNextSurah,
                            onCycleLoopMode = onCycleLoopMode,
                            onStop = onStopAudio
                        )
                    }
                }
            }
        }
    }

    if (showBookmarksSheet) {
        SavedBookmarksSheet(
            savedBookmarks = savedBookmarks,
            lastReadBookmark = lastReadBookmark,
            surahLookup = { num -> allSurahsByNumber[num] },
            onJumpToBookmark = { surah, ayah -> onOpenSurah(surah, ayah) },
            onRemoveBookmark = onRemoveSavedBookmark,
            onDismiss = { showBookmarksSheet = false }
        )
    }
}

@Composable
private fun QueueSelectionActionBanner(
    selectedCount: Int,
    loopMode: AudioLoopMode,
    tokens: GlassChromeTokens,
    onCycleLoopMode: () -> Unit,
    onCancel: () -> Unit,
    onStartQueue: () -> Unit
) {
    val loopLabel = when (loopMode) {
        AudioLoopMode.OFF -> lString(R.string.audio_loop_off)
        AudioLoopMode.LOOP_CURRENT_SURAH -> lString(R.string.audio_loop_surah)
        AudioLoopMode.LOOP_ALL_QUEUE -> lString(R.string.audio_loop_all)
    }
    val loopIcon = when (loopMode) {
        AudioLoopMode.LOOP_CURRENT_SURAH -> Icons.Filled.RepeatOne
        else -> Icons.Filled.Repeat
    }
    val loopActive = loopMode != AudioLoopMode.OFF

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .testTag("queue_selection_action_bar")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = lString(R.string.surah_queue_select_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.cardMutedInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    GlassPillButton(
                        text = lString(R.string.action_cancel),
                        onClick = onCancel,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        testTag = "queue_select_cancel_btn"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassPillButton(
                        text = loopLabel,
                        leadingIcon = loopIcon,
                        selected = loopActive,
                        onClick = onCycleLoopMode,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        testTag = "queue_select_loop_toggle"
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    GlassPillButton(
                        text = if (selectedCount > 0) {
                            lString(R.string.surah_queue_play_action, selectedCount)
                        } else {
                            lString(R.string.action_listen)
                        },
                        leadingIcon = Icons.Filled.PlayArrow,
                        emphasized = true,
                        enabled = selectedCount > 0,
                        onClick = onStartQueue,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        testTag = "play_selected_surahs_btn"
                    )
                }
            }
        }
    }
}

@Composable
private fun SurahListMiniPlayerBar(
    audioState: AudioPlaybackState,
    surahName: String,
    tokens: GlassChromeTokens,
    onOpenPlayingSurah: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousSurah: () -> Unit,
    onNextSurah: () -> Unit,
    onCycleLoopMode: () -> Unit,
    onStop: () -> Unit
) {
    val backdrop = LocalPaperGlassBackdrop.current
    val currentAyah = audioState.currentAyah ?: 1
    val rangeTotal = (audioState.rangeEndAyah - audioState.rangeStartAyah + 1).coerceAtLeast(1)
    val ayahProgress = ((currentAyah - audioState.rangeStartAyah + 1).toFloat() / rangeTotal.toFloat())
        .coerceIn(0f, 1f)

    val loopLabel = when (audioState.loopMode) {
        AudioLoopMode.OFF -> lString(R.string.audio_loop_off)
        AudioLoopMode.LOOP_CURRENT_SURAH -> lString(R.string.audio_loop_surah)
        AudioLoopMode.LOOP_ALL_QUEUE -> lString(R.string.audio_loop_all)
    }
    val loopIcon = when (audioState.loopMode) {
        AudioLoopMode.LOOP_CURRENT_SURAH -> Icons.Filled.RepeatOne
        else -> Icons.Filled.Repeat
    }
    val loopActive = audioState.loopMode != AudioLoopMode.OFF

    OpticalGlassSurface(
        shape = SquircleShape(26.dp),
        cornerRadius = 26.dp,
        preset = OpticalGlassPreset.CRYSTAL,
        backdrop = backdrop,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surah_list_mini_player")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { ayahProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = tokens.cardHairlineInk,
                drawStopIndicator = {}
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPlayingSurah)
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = tokens.accentInk,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = surahName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.cardPrimaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (audioState.isMultiSurahQueue) {
                            GlassPillBadge(
                                text = "${audioState.surahQueueIndex + 1}/${audioState.surahQueue.size}",
                                highlighted = true
                            )
                        }
                    }
                    Text(
                        text = "${lString(R.string.reader_ayah_label, currentAyah)}/${audioState.rangeEndAyah} · ${audioState.reciter.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.cardMutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GlassInnerOrbButton(
                    icon = Icons.Filled.Close,
                    contentDescription = lString(R.string.cd_stop_audio),
                    onClick = onStop,
                    orbSize = 36.dp,
                    iconSize = 16.dp,
                    testTag = "mini_player_stop"
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassPillButton(
                    text = loopLabel,
                    leadingIcon = loopIcon,
                    selected = loopActive,
                    onClick = onCycleLoopMode,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    testTag = "mini_player_loop"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    GlassInnerOrbButton(
                        icon = Icons.Filled.SkipPrevious,
                        contentDescription = lString(R.string.cd_prev_surah),
                        onClick = onPreviousSurah,
                        orbSize = 38.dp,
                        iconSize = 19.dp,
                        testTag = "mini_player_prev_surah"
                    )

                    if (audioState.isLoading) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = tokens.accentInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        GlassInnerOrbButton(
                            icon = if (audioState.isPlaying || audioState.isInShadowPause) {
                                Icons.Filled.Pause
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = if (audioState.isPlaying || audioState.isInShadowPause) {
                                lString(R.string.cd_pause_audio)
                            } else {
                                lString(R.string.cd_play_audio)
                            },
                            active = true,
                            orbSize = 44.dp,
                            iconSize = 22.dp,
                            onClick = onTogglePlayPause,
                            testTag = "mini_player_play_pause"
                        )
                    }

                    GlassInnerOrbButton(
                        icon = Icons.Filled.SkipNext,
                        contentDescription = lString(R.string.cd_next_surah),
                        onClick = onNextSurah,
                        orbSize = 38.dp,
                        iconSize = 19.dp,
                        testTag = "mini_player_next_surah"
                    )
                }
            }
        }
    }
}

@Composable
private fun JuzFilterRow(
    juzs: List<JuzInfo>,
    selectedJuz: Int?,
    onSelectJuz: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "juz_all") {
            val isAllSelected = selectedJuz == null
            GlassPillButton(
                text = lString(R.string.filter_all_juz),
                leadingIcon = if (isAllSelected) Icons.Filled.Check else null,
                selected = isAllSelected,
                onClick = { onSelectJuz(null) },
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                testTag = "juz_filter_all"
            )
        }

        items(items = juzs, key = { it.number }) { juz ->
            val isSelected = selectedJuz == juz.number
            GlassPillButton(
                text = lString(R.string.filter_juz_label, juz.number),
                leadingIcon = if (isSelected) Icons.Filled.Check else null,
                selected = isSelected,
                onClick = { onSelectJuz(juz.number) },
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                testTag = "juz_filter_chip_${juz.number}"
            )
        }
    }
}

@Composable
private fun SurahRow(
    surah: SurahInfo,
    language: AppLanguage,
    selectedJuz: Int?,
    juzStartAyah: Int,
    tokens: GlassChromeTokens,
    isSelectMode: Boolean = false,
    selectionOrderIndex: Int? = null,
    isCurrentlyPlaying: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val revelationLabel = when (surah.revelationType) {
        RevelationType.MECCAN -> lString(R.string.revelation_meccan)
        RevelationType.MEDINAN -> lString(R.string.revelation_medinan)
    }

    val meaning = surah.localizedMeaning(language)
    val metaSubtitle = listOfNotNull(
        meaning.takeIf { it.isNotBlank() && !it.equals(surah.transliteration, ignoreCase = true) },
        revelationLabel,
        lString(R.string.surah_ayah_count, surah.ayahCount)
    ).joinToString(" · ")

    val isSelected = selectionOrderIndex != null
    val isHighlighted = (isSelectMode && isSelected) || (!isSelectMode && isCurrentlyPlaying)

    GlassCard(
        cornerRadius = 24.dp,
        borderTint = if (isHighlighted) MaterialTheme.colorScheme.primary else null,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("surah_item_${surah.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .heightIn(min = 72.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = when {
                    isSelectMode && isSelected -> MaterialTheme.colorScheme.primary
                    !isSelectMode && isCurrentlyPlaying -> tokens.activeFill
                    else -> tokens.pillFill
                },
                border = BorderStroke(
                    width = if (isSelectMode && isSelected) 0.dp else 0.9.dp,
                    color = when {
                        isHighlighted -> tokens.activeBorder
                        else -> tokens.pillBorder
                    }
                ),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        isSelectMode && isSelected -> {
                            Text(
                                text = (selectionOrderIndex + 1).toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        !isSelectMode && isCurrentlyPlaying -> {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = tokens.activeContent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        else -> {
                            Text(
                                text = surah.number.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.buttonContent
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = surah.transliteration,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isCurrentlyPlaying && !isSelectMode) {
                        tokens.accentInk
                    } else {
                        tokens.cardPrimaryInk
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metaSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.cardMutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedJuz != null && juzStartAyah > 1) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = lString(R.string.surah_juz_starts_at, selectedJuz, juzStartAyah),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accentInk
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = surah.arabicName,
                    fontFamily = AmiriFontFamily,
                    fontSize = 23.sp,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    maxLines = 1,
                    color = tokens.cardPrimaryInk
                )
            }
        }
    }
}

@Composable
private fun EmptySearchState(
    tokens: GlassChromeTokens,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 28.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.MenuBook,
                contentDescription = null,
                tint = tokens.cardMutedInk,
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = lString(R.string.empty_search_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.cardPrimaryInk
            )
            Text(
                text = lString(R.string.empty_search_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.cardMutedInk
            )
        }
    }
}
