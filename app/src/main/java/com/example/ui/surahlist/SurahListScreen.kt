package com.example.ui.surahlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.example.data.ReadingBookmark
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.data.SurahQueueItem
import com.example.ui.components.SavedBookmarksSheet
import com.example.ui.home.JuzStrength
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.room.GemNumber
import com.example.ui.room.GemState
import com.example.ui.room.JuzStrip
import com.example.ui.room.Room
import com.example.ui.room.RoomArt
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomEmpty
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomMark
import com.example.ui.room.RoomMenu
import com.example.ui.room.RoomMenuItem
import com.example.ui.room.RoomPlayButton
import com.example.ui.room.RoomProgress
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomType
import com.example.ui.room.RoomTextField
import com.example.ui.room.gemStateLabel
import com.example.ui.room.rememberRoomHeaderState
import com.example.ui.room.roomColors
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.launch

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
    val listState = rememberLazyListState()
    val headerState = rememberRoomHeaderState()
    val coroutineScope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    var selectedSurahNumbers by rememberSaveable { mutableStateOf<List<Int>>(emptyList()) }
    var selectedQueueLoopMode by rememberSaveable { mutableStateOf(AudioLoopMode.LOOP_ALL_QUEUE) }
    var showBookmarksSheet by rememberSaveable { mutableStateOf(false) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var activeJuz by rememberSaveable { mutableIntStateOf(1) }
    var stripPinnedJuz by rememberSaveable { mutableStateOf<Int?>(null) }
    var stripDrivingScroll by remember { mutableStateOf(false) }

    val successState = uiState as? SurahListUiState.Success
    val allSurahsByNumber = remember(successState) {
        successState?.allSurahs?.associateBy { it.number }.orEmpty()
    }

    LaunchedEffect(isQueueSelectMode) {
        if (isQueueSelectMode) {
            if (isSearching) {
                isSearching = false
                viewModel.onSearchQueryChange("")
            }
            if (selectedSurahNumbers.isEmpty() && audioState.surahQueue.isNotEmpty()) {
                selectedSurahNumbers = audioState.surahQueue.map { it.surah }
                selectedQueueLoopMode = audioState.loopMode
            }
        } else {
            selectedSurahNumbers = emptyList()
        }
    }

    LaunchedEffect(isSearching) {
        if (isSearching) {
            searchFocusRequester.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
        }
    }

    // List scroll updates the juz strip marker only during user scrolls, never during strip-driven jumps.
    LaunchedEffect(listState, successState?.filteredSurahs) {
        val surahs = successState?.filteredSurahs.orEmpty()
        if (surahs.isEmpty()) return@LaunchedEffect
        snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }
            .collect { (scrolling, firstIndex) ->
                if (scrolling && !stripDrivingScroll) {
                    stripPinnedJuz = null
                    val juz = juzForSurahIndex(surahs, firstIndex)
                    if (juz != activeJuz) activeJuz = juz
                }
            }
    }

    val closeSearch: () -> Unit = {
        isSearching = false
        viewModel.onSearchQueryChange("")
        keyboard?.hide()
    }

    val closeQueueMode: () -> Unit = {
        onQueueSelectModeChange(false)
        selectedSurahNumbers = emptyList()
    }

    BackHandler(enabled = isSearching) { closeSearch() }
    BackHandler(enabled = !isSearching && isQueueSelectMode) { closeQueueMode() }

    val showMiniPlayer = !isQueueSelectMode && audioState.surah != null
    val hasSearchText = successState?.searchQuery?.isNotBlank() == true

    val lastReadStatus = remember(lastReadBookmark, allSurahsByNumber) {
        lastReadBookmark?.let { bm ->
            val name = allSurahsByNumber[bm.surahNumber]?.transliteration
            name to "${bm.surahNumber}:${bm.ayahNumber}"
        }
    }
    val statusText = when {
        isQueueSelectMode || isSearching -> null
        lastReadStatus != null -> lString(
            R.string.quran_last_read_status,
            lastReadStatus.first ?: lString(R.string.surah_fallback_name, lastReadBookmark!!.surahNumber),
            lastReadStatus.second
        )
        else -> null
    }

    val headerTitle = when {
        isQueueSelectMode && selectedSurahNumbers.isEmpty() -> lString(R.string.surah_queue_select_title)
        isQueueSelectMode -> lString(R.string.surah_queue_selected_count, selectedSurahNumbers.size)
        else -> lString(R.string.home_bento_quran_title)
    }

    val backAction: (() -> Unit)? = when {
        isSearching -> closeSearch
        isQueueSelectMode -> closeQueueMode
        else -> onNavigateBack
    }

    RoomScaffold(
        room = Room.QURAN,
        title = headerTitle,
        onBack = backAction,
        status = statusText,
        onStatusClick = if (statusText != null) onResumeReading else null,
        largeTitle = !isQueueSelectMode && !isSearching,
        titleContent = if (isSearching) {
            {
                RoomTextField(
                    value = successState?.searchQuery.orEmpty(),
                    onValueChange = viewModel::onSearchQueryChange,
                    placeholder = lString(R.string.search_surah_hint),
                    leadingIcon = RoomIcons.Search,
                    onClear = { viewModel.onSearchQueryChange("") },
                    focusRequester = searchFocusRequester,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_surah_input")
                )
            }
        } else {
            null
        },
        actions = {
            when {
                isSearching -> Unit
                isQueueSelectMode -> {
                    if (selectedSurahNumbers.isNotEmpty()) {
                        RoomButton(
                            text = lString(R.string.action_clear),
                            onClick = { selectedSurahNumbers = emptyList() },
                            style = RoomButtonStyle.TEXT,
                            modifier = Modifier.testTag("queue_select_clear_btn")
                        )
                    }
                }
                else -> {
                    RoomIconButton(
                        icon = RoomIcons.Search,
                        contentDescription = lString(R.string.quran_search_surahs_cd),
                        onClick = { isSearching = true },
                        modifier = Modifier.testTag("quran_search_btn")
                    )
                    RoomIconButton(
                        icon = if (savedBookmarks.isNotEmpty()) RoomIcons.SaveFilled else RoomIcons.Save,
                        contentDescription = lString(R.string.cd_open_saved_bookmarks),
                        onClick = { showBookmarksSheet = true },
                        modifier = Modifier.testTag("surah_list_bookmarks_btn")
                    )
                    RoomMenu(
                        items = listOf(
                            RoomMenuItem(
                                label = lString(R.string.quran_menu_listen_queue),
                                icon = RoomIcons.Queue,
                                testTag = "quran_menu_queue",
                                onClick = onToggleQueue
                            ),
                            RoomMenuItem(
                                label = lString(R.string.quran_menu_reading_display),
                                icon = RoomIcons.TextSize,
                                testTag = "quran_menu_display",
                                onClick = onOpenDisplay
                            )
                        ),
                        modifier = Modifier.testTag("quran_more_menu_btn")
                    )
                }
            }
        },
        art = if (!isQueueSelectMode && !isSearching) {
            { RoomArt(Room.QURAN) }
        } else {
            null
        },
        signature = when {
            isQueueSelectMode -> {
                {
                    Text(
                        text = lString(R.string.surah_queue_select_hint),
                        style = RoomType.Body,
                        color = roomColors().ink,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
            !hasSearchText -> {
                {
                    val strengths = successState?.juzStrengths ?: List(30) { JuzStrength.UNTOUCHED }
                    JuzStrip(
                        strengths = strengths,
                        current = activeJuz,
                        onJuzChange = { juz ->
                            activeJuz = juz
                            stripPinnedJuz = juz
                            val state = successState ?: return@JuzStrip
                            val targetIndex = surahIndexForJuz(state.filteredSurahs, state.juzs, juz)
                            if (targetIndex >= 0) {
                                coroutineScope.launch {
                                    stripDrivingScroll = true
                                    try {
                                        listState.scrollToItem(targetIndex)
                                    } finally {
                                        stripDrivingScroll = false
                                    }
                                }
                            }
                        }
                    )
                }
            }
            else -> null
        },
        headerState = headerState,
        bottomBar = when {
            isQueueSelectMode -> {
                {
                    QueueSelectionBottomBar(
                        selectedCount = selectedSurahNumbers.size,
                        loopMode = selectedQueueLoopMode,
                        onCycleLoopMode = {
                            selectedQueueLoopMode = when (selectedQueueLoopMode) {
                                AudioLoopMode.OFF -> AudioLoopMode.LOOP_CURRENT_SURAH
                                AudioLoopMode.LOOP_CURRENT_SURAH -> AudioLoopMode.LOOP_ALL_QUEUE
                                AudioLoopMode.LOOP_ALL_QUEUE -> AudioLoopMode.OFF
                            }
                        },
                        onCancel = closeQueueMode,
                        onStartQueue = {
                            val queue = selectedSurahNumbers.mapNotNull { num ->
                                allSurahsByNumber[num]?.let { info ->
                                    SurahQueueItem(surah = info.number, ayahCount = info.ayahCount)
                                }
                            }
                            if (queue.isNotEmpty()) {
                                onPlaySurahQueue(queue, selectedQueueLoopMode)
                                closeQueueMode()
                            }
                        }
                    )
                }
            }
            showMiniPlayer -> {
                {
                    audioState.surah?.let { playingSurahNum ->
                        val surahName = allSurahsByNumber[playingSurahNum]?.transliteration
                            ?: lString(R.string.surah_fallback_name, playingSurahNum)
                        SurahListMiniPlayerBar(
                            audioState = audioState,
                            surahName = surahName,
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
            else -> null
        }
    ) { _ ->
        when (val state = uiState) {
            is SurahListUiState.Loading -> {
                RoomLoading(label = lString(R.string.loading_quran))
            }

            is SurahListUiState.Error -> {
                SurahListErrorState(
                    message = lString(R.string.error_loading_quran),
                    retryLabel = lString(R.string.action_retry),
                    onRetry = viewModel::loadSurahs
                )
            }

            is SurahListUiState.Success -> {
                if (state.filteredSurahs.isEmpty()) {
                    RoomEmpty(
                        message = lString(R.string.empty_search_subtitle),
                        title = lString(R.string.empty_search_title),
                        actionLabel = if (state.searchQuery.isNotBlank()) lString(R.string.cd_clear_search) else null,
                        onAction = { viewModel.onSearchQueryChange("") }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("surah_list"),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        items(
                            items = state.filteredSurahs,
                            key = { it.number }
                        ) { surah ->
                            val progress = state.surahProgress[surah.number]
                            val memorizedShare = surahMemorizedShare(surah, progress)
                            val gemState = surahGemState(surah, progress)
                            val pinnedJuz = stripPinnedJuz?.takeIf { it in surah.juzNumbers }
                            val targetAyah = surah.startAyahForJuz(pinnedJuz)
                            val queueOrder = selectedSurahNumbers.indexOf(surah.number)
                            val isPlayingSurah = audioState.surah == surah.number

                            SurahListRow(
                                surah = surah,
                                language = language,
                                gemState = gemState,
                                memorizedShare = memorizedShare,
                                pinnedJuz = pinnedJuz,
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
                        }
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
private fun SurahListRow(
    surah: SurahInfo,
    language: AppLanguage,
    gemState: GemState,
    memorizedShare: Float,
    pinnedJuz: Int?,
    juzStartAyah: Int,
    isSelectMode: Boolean,
    selectionOrderIndex: Int?,
    isCurrentlyPlaying: Boolean,
    onClick: () -> Unit
) {
    val colors = roomColors()
    val revelationLabel = when (surah.revelationType) {
        RevelationType.MECCAN -> lString(R.string.revelation_meccan)
        RevelationType.MEDINAN -> lString(R.string.revelation_medinan)
    }
    val ayahCountLabel = lString(R.string.surah_ayah_count, surah.ayahCount)
    val meaning = surah.localizedMeaning(language)
        .takeIf { it.isNotBlank() && !it.equals(surah.transliteration, ignoreCase = true) }

    val baseLine = if (meaning != null) "$meaning, $ayahCountLabel" else ayahCountLabel
    val juzNote = if (pinnedJuz != null && juzStartAyah > 1) {
        lString(R.string.surah_juz_starts_at, pinnedJuz, juzStartAyah)
    } else {
        null
    }
    val playingNote = if (!isSelectMode && isCurrentlyPlaying) {
        lString(R.string.quran_playing_now)
    } else {
        null
    }
    val supporting = listOfNotNull(baseLine, juzNote, playingNote).joinToString(" · ")

    val stateSpoken = if (isSelectMode && selectionOrderIndex != null) {
        lString(R.string.quran_queue_order_spoken, selectionOrderIndex + 1)
    } else {
        gemStateLabel(gemState)
    }
    val spoken = listOfNotNull(
        surah.number.toString(),
        surah.transliteration,
        supporting,
        revelationLabel,
        stateSpoken
    ).joinToString(", ")

    val isSelected = selectionOrderIndex != null

    RoomRow(
        title = surah.transliteration,
        supporting = supporting,
        onClick = onClick,
        progress = memorizedShare.takeIf { it > 0f },
        checked = if (isSelectMode) isSelected else null,
        spokenLabel = spoken,
        leading = {
            if (isSelectMode && selectionOrderIndex != null) {
                GemNumber(
                    number = selectionOrderIndex + 1,
                    state = GemState.KNOWN,
                    spokenLabel = lString(R.string.quran_queue_order_spoken, selectionOrderIndex + 1)
                )
            } else {
                GemNumber(number = surah.number, state = gemState)
            }
        },
        trailing = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = surah.arabicName,
                    fontFamily = AmiriFontFamily,
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                    style = RoomType.RowTitle.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    color = if (!isSelectMode && isCurrentlyPlaying) colors.accent else colors.ink,
                    maxLines = 1
                )
            }
        },
        modifier = Modifier.testTag("surah_item_${surah.number}")
    )
}

@Composable
private fun QueueSelectionBottomBar(
    selectedCount: Int,
    loopMode: AudioLoopMode,
    onCycleLoopMode: () -> Unit,
    onCancel: () -> Unit,
    onStartQueue: () -> Unit
) {
    val colors = roomColors()
    val loopLabel = when (loopMode) {
        AudioLoopMode.OFF -> lString(R.string.audio_loop_off)
        AudioLoopMode.LOOP_CURRENT_SURAH -> lString(R.string.audio_loop_surah)
        AudioLoopMode.LOOP_ALL_QUEUE -> lString(R.string.audio_loop_all)
    }
    val loopActive = loopMode != AudioLoopMode.OFF

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.ground)
            .drawBehind {
                val h = 1.dp.toPx()
                drawRect(colors.hairline, Offset.Zero, Size(size.width, h))
            }
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("queue_selection_action_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RoomButtonRow {
            RoomButton(
                text = loopLabel,
                onClick = onCycleLoopMode,
                style = if (loopActive) RoomButtonStyle.SECONDARY else RoomButtonStyle.TEXT,
                icon = RoomIcons.Repeat,
                modifier = Modifier.testTag("queue_select_loop_toggle")
            )
            RoomButton(
                text = if (selectedCount > 0) {
                    lString(R.string.surah_queue_play_action, selectedCount)
                } else {
                    lString(R.string.action_listen)
                },
                onClick = onStartQueue,
                style = RoomButtonStyle.PRIMARY,
                icon = RoomIcons.Play,
                enabled = selectedCount > 0,
                modifier = Modifier.testTag("play_selected_surahs_btn")
            )
        }
        RoomButton(
            text = lString(R.string.action_cancel),
            onClick = onCancel,
            style = RoomButtonStyle.TEXT,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("queue_select_cancel_btn")
        )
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
    val colors = roomColors()
    val currentAyah = audioState.currentAyah ?: 1
    val rangeTotal = (audioState.rangeEndAyah - audioState.rangeStartAyah + 1).coerceAtLeast(1)
    val ayahProgress = ((currentAyah - audioState.rangeStartAyah + 1).toFloat() / rangeTotal.toFloat())
        .coerceIn(0f, 1f)
    val showPause = audioState.isPlaying || audioState.isInShadowPause
    val loopLabel = when (audioState.loopMode) {
        AudioLoopMode.OFF -> lString(R.string.audio_loop_off)
        AudioLoopMode.LOOP_CURRENT_SURAH -> lString(R.string.audio_loop_surah)
        AudioLoopMode.LOOP_ALL_QUEUE -> lString(R.string.audio_loop_all)
    }
    val loopActive = audioState.loopMode != AudioLoopMode.OFF

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.ground)
            .drawBehind {
                val h = 1.dp.toPx()
                drawRect(colors.hairline, Offset.Zero, Size(size.width, h))
            }
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("surah_list_mini_player"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RoomProgress(
            progress = ayahProgress,
            label = lString(R.string.room_of, currentAyah, audioState.rangeEndAyah.coerceAtLeast(1))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onOpenPlayingSurah)
                    .heightIn(min = 48.dp),
                verticalArrangement = Arrangement.Center
            ) {
                val queuePrefix = if (audioState.isMultiSurahQueue) {
                    " · ${audioState.surahQueueIndex + 1}/${audioState.surahQueue.size}"
                } else {
                    ""
                }
                Text(
                    text = "$surahName$queuePrefix",
                    style = RoomType.RowTitle,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${lString(R.string.reader_ayah_label, currentAyah)}/${audioState.rangeEndAyah} · ${audioState.reciter.displayName}",
                    style = RoomType.Small,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            RoomIconButton(
                icon = RoomIcons.Close,
                contentDescription = lString(R.string.cd_stop_audio),
                onClick = onStop,
                modifier = Modifier.testTag("mini_player_stop")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val loopFill = if (loopActive) colors.accent else colors.button
            val loopInk = if (loopActive) colors.onAccent else colors.ink
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(loopFill)
                    .clickable(role = Role.Button, onClick = onCycleLoopMode)
                    .semantics { contentDescription = loopLabel }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("mini_player_loop"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(RoomIcons.Repeat, contentDescription = null, modifier = Modifier.size(20.dp), tint = loopInk)
                Text(
                    text = loopLabel,
                    style = RoomType.Action,
                    color = loopInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoomIconButton(
                    icon = RoomIcons.Previous,
                    contentDescription = lString(R.string.cd_prev_surah),
                    onClick = onPreviousSurah,
                    modifier = Modifier.testTag("mini_player_prev_surah")
                )
                RoomPlayButton(
                    playing = showPause,
                    onClick = onTogglePlayPause,
                    contentDescription = lString(if (showPause) R.string.cd_pause_audio else R.string.cd_play_audio),
                    loading = audioState.isLoading,
                    modifier = Modifier.testTag("mini_player_play_pause")
                )
                RoomIconButton(
                    icon = RoomIcons.Next,
                    contentDescription = lString(R.string.cd_next_surah),
                    onClick = onNextSurah,
                    modifier = Modifier.testTag("mini_player_next_surah")
                )
            }
        }
    }
}

@Composable
private fun SurahListErrorState(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit
) {
    val colors = roomColors()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RoomMark(size = 120.dp)
            Text(
                text = message,
                style = RoomType.Body,
                color = colors.muted
            )
            RoomButton(
                text = retryLabel,
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("retry_load_button")
            )
        }
    }
}
