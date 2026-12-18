package com.example.ui.surahlist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahListScreen(
    viewModel: SurahListViewModel,
    bookmark: ReadingBookmark?,
    audioState: AudioPlaybackState = AudioPlaybackState(),
    isQueueSelectMode: Boolean = false,
    onQueueSelectModeChange: (Boolean) -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    onOpenSurah: (surahNumber: Int, initialAyah: Int) -> Unit,
    onClearBookmark: () -> Unit,
    onOpenUnifiedSearch: () -> Unit = {},
    onOpenAppearance: () -> Unit,
    onPlaySurahQueue: (List<SurahQueueItem>, AudioLoopMode) -> Unit = { _, _ -> },
    onToggleAudioPlayPause: () -> Unit = {},
    onPreviousSurah: () -> Unit = {},
    onNextSurah: () -> Unit = {},
    onCycleLoopMode: () -> Unit = {},
    onStopAudio: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val bottomDockClearance = LocalBottomDockClearance.current

    var selectedSurahNumbers by rememberSaveable { mutableStateOf<List<Int>>(emptyList()) }
    var selectedQueueLoopMode by rememberSaveable { mutableStateOf(AudioLoopMode.LOOP_ALL_QUEUE) }

    androidx.compose.runtime.LaunchedEffect(isQueueSelectMode) {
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
    val overlayExtraBottomPadding = when {
        isQueueSelectMode -> 86.dp
        showMiniPlayer -> 112.dp
        else -> 0.dp
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (isQueueSelectMode) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                onQueueSelectModeChange(false)
                                selectedSurahNumbers = emptyList()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("queue_select_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = lString(R.string.action_close)
                            )
                        }
                    },
                    title = {
                        Text(
                            text = if (selectedSurahNumbers.isEmpty()) {
                                lString(R.string.surah_queue_select_title)
                            } else {
                                lString(R.string.surah_queue_selected_count, selectedSurahNumbers.size)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        if (selectedSurahNumbers.isNotEmpty()) {
                            TextButton(
                                onClick = { selectedSurahNumbers = emptyList() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("queue_select_clear_btn")
                            ) {
                                Text(lString(R.string.action_clear))
                            }
                        }
                    }
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    navigationIcon = {
                        if (onNavigateBack != null) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("surah_list_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = lString(R.string.hub_back_to_home_cd),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    title = {
                        Text(
                            text = lString(R.string.home_bento_quran_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { onQueueSelectModeChange(true) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("surah_queue_mode_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.PlaylistPlay,
                                contentDescription = lString(R.string.cd_multi_surah_listen),
                                tint = if (audioState.surah != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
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
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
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
                            onClick = { viewModel.loadSurahs() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("retry_load_button")
                        ) {
                            Text(lString(R.string.action_retry))
                        }
                    }
                }

                is SurahListUiState.Success -> {
                    val bookmarkedSurah = bookmark?.let { bm ->
                        state.allSurahs.firstOrNull { it.number == bm.surahNumber }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                            .testTag("surah_list"),
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            bottom = bottomDockClearance + overlayExtraBottomPadding + 16.dp
                        )
                    ) {
                        if (!isQueueSelectMode && bookmark != null && bookmarkedSurah != null) {
                            item(key = "continue_reading") {
                                ContinueReadingCard(
                                    surah = bookmarkedSurah,
                                    ayahNumber = bookmark.ayahNumber,
                                    onClick = {
                                        onOpenSurah(bookmark.surahNumber, bookmark.ayahNumber)
                                    },
                                    onClearBookmark = onClearBookmark,
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        bottom = 12.dp
                                    )
                                )
                            }
                        }

                        if (isQueueSelectMode) {
                            item(key = "queue_select_hint") {
                                Text(
                                    text = lString(R.string.surah_queue_select_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 2.dp,
                                        bottom = 8.dp
                                    )
                                )
                            }
                        }

                        item(key = "search_bar") {
                            SearchBarField(
                                query = state.searchQuery,
                                onQueryChange = viewModel::onSearchQueryChange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                        item(key = "juz_filters") {
                            JuzFilterRow(
                                juzs = state.juzs,
                                selectedJuz = state.selectedJuz,
                                onSelectJuz = viewModel::onJuzSelected,
                                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                            )
                        }

                        if (state.filteredSurahs.isEmpty()) {
                            item(key = "empty_search") {
                                EmptySearchState(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 32.dp, vertical = 48.dp)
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
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }

            // Multi-Surah selection action bar hovering cleanly above the floating dock
            AnimatedVisibility(
                visible = isQueueSelectMode,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = bottomDockClearance + 4.dp)
                    .widthIn(max = 600.dp)
            ) {
                QueueSelectionActionBar(
                    selectedCount = selectedSurahNumbers.size,
                    loopMode = selectedQueueLoopMode,
                    onCycleLoopMode = {
                        selectedQueueLoopMode = when (selectedQueueLoopMode) {
                            AudioLoopMode.OFF -> AudioLoopMode.LOOP_CURRENT_SURAH
                            AudioLoopMode.LOOP_CURRENT_SURAH -> AudioLoopMode.LOOP_ALL_QUEUE
                            AudioLoopMode.LOOP_ALL_QUEUE -> AudioLoopMode.OFF
                        }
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

            // Compact Mini-Player hovering cleanly above the floating dock when audio is active
            AnimatedVisibility(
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

@Composable
private fun QueueSelectionActionBar(
    selectedCount: Int,
    loopMode: AudioLoopMode,
    onCycleLoopMode: () -> Unit,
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

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("queue_selection_action_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onCycleLoopMode,
                shape = RoundedCornerShape(999.dp),
                color = if (loopActive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (loopActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("queue_select_loop_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = loopIcon,
                        contentDescription = null,
                        tint = if (loopActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = loopLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (loopActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onStartQueue,
                enabled = selectedCount > 0,
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("play_selected_surahs_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedCount > 0) {
                        lString(R.string.surah_queue_play_action, selectedCount)
                    } else {
                        lString(R.string.action_listen)
                    },
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SurahListMiniPlayerBar(
    audioState: AudioPlaybackState,
    surahName: String,
    onOpenPlayingSurah: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousSurah: () -> Unit,
    onNextSurah: () -> Unit,
    onCycleLoopMode: () -> Unit,
    onStop: () -> Unit
) {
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

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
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
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = surahName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (audioState.isMultiSurahQueue) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${audioState.surahQueueIndex + 1}/${audioState.surahQueue.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${lString(R.string.reader_ayah_label, currentAyah)}/${audioState.rangeEndAyah} · ${audioState.reciter.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_stop")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = lString(R.string.cd_stop_audio),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onCycleLoopMode,
                    shape = RoundedCornerShape(999.dp),
                    color = if (loopActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        Color.Transparent
                    },
                    border = BorderStroke(
                        0.75.dp,
                        if (loopActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_loop")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = loopIcon,
                            contentDescription = lString(R.string.cd_loop_mode),
                            tint = if (loopActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = loopLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (loopActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPreviousSurah,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_player_prev_surah")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = lString(R.string.cd_prev_surah),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_player_play_pause")
                    ) {
                        if (audioState.isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (audioState.isPlaying || audioState.isInShadowPause) {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = if (audioState.isPlaying || audioState.isInShadowPause) {
                                    lString(R.string.cd_pause_audio)
                                } else {
                                    lString(R.string.cd_play_audio)
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = onNextSurah,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_player_next_surah")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = lString(R.string.cd_next_surah),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    surah: SurahInfo,
    ayahNumber: Int,
    onClick: () -> Unit,
    onClearBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("continue_reading_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = lString(R.string.continue_reading_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "${surah.transliteration} · ${lString(R.string.reader_ayah_label, ayahNumber)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = lString(R.string.continue_reading_action),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = surah.arabicName,
                    fontFamily = AmiriFontFamily,
                    fontSize = 24.sp,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onClearBookmark,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("clear_bookmark_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = lString(R.string.cd_remove_bookmark),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchBarField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        placeholder = {
            Text(
                text = lString(R.string.search_surah_hint),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = lString(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .testTag("search_surah_input")
    )
}

@Composable
private fun JuzFilterRow(
    juzs: List<JuzInfo>,
    selectedJuz: Int?,
    onSelectJuz: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val chipColors = ikhfaFilterChipColors()
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "juz_all") {
            val isAllSelected = selectedJuz == null
            FilterChip(
                selected = isAllSelected,
                onClick = { onSelectJuz(null) },
                label = { Text(lString(R.string.filter_all_juz)) },
                leadingIcon = if (isAllSelected) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                },
                colors = chipColors,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("juz_filter_all")
            )
        }

        items(items = juzs, key = { it.number }) { juz ->
            val isSelected = selectedJuz == juz.number
            FilterChip(
                selected = isSelected,
                onClick = { onSelectJuz(juz.number) },
                label = { Text(lString(R.string.filter_juz_label, juz.number)) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                },
                colors = chipColors,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("juz_filter_chip_${juz.number}")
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
    isSelectMode: Boolean = false,
    selectionOrderIndex: Int? = null,
    isCurrentlyPlaying: Boolean = false,
    onClick: () -> Unit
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
    val rowBackground = when {
        isSelectMode && isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        !isSelectMode && isCurrentlyPlaying -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("surah_item_${surah.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = when {
                isSelectMode && isSelected -> MaterialTheme.colorScheme.primary
                !isSelectMode && isCurrentlyPlaying -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                width = if (isSelectMode && isSelected) 0.dp else 1.dp,
                color = when {
                    isSelectMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    isCurrentlyPlaying -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.outlineVariant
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
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    else -> {
                        Text(
                            text = surah.number.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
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
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrentlyPlaying && !isSelectMode) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metaSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (selectedJuz != null && juzStartAyah > 1) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = lString(R.string.surah_juz_starts_at, selectedJuz, juzStartAyah),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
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
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EmptySearchState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = lString(R.string.empty_search_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = lString(R.string.empty_search_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
