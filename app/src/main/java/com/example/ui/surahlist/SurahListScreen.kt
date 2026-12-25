package com.example.ui.surahlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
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
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GroupPlace
import com.example.ui.glass.glass
import com.example.ui.glass.glassPaint
import com.example.ui.glass.groupPlace
import com.example.ui.glass.rememberGlassColors
import com.example.ui.home.JuzStrength
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.room.GemNumber
import com.example.ui.room.GemState
import com.example.ui.room.JuzStrip
import com.example.ui.room.LocalRoomBottomSpace
import com.example.ui.room.Room
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomContentTop
import com.example.ui.room.RoomEmpty
import com.example.ui.room.RoomFloatBar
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
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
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
    // Back to the last place read: only when nothing else sits at the bottom or has the reader's eye.
    val continueBar = lastReadBookmark != null && audioState.surah == null &&
        !isQueueSelectMode && !isSearching && successState != null

    val statusText = when {
        isQueueSelectMode || isSearching -> null
        // The Continue bar says it instead.
        continueBar -> null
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
            else -> null
        },
        floatingBar = when {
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
            continueBar -> {
                {
                    val place = lastReadStatus!!
                    val name = place.first
                        ?: lString(R.string.surah_fallback_name, lastReadBookmark!!.surahNumber)
                    RoomFloatBar(
                        lString(R.string.continue_reading_action),
                        "$name ${place.second}",
                        onResumeReading,
                        Modifier.testTag("surah_list_continue_bar")
                    )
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
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = RoomContentTop,
                            bottom = 16.dp + LocalRoomBottomSpace.current
                        )
                    ) {
                        itemsIndexed(
                            items = state.filteredSurahs,
                            key = { _, it -> it.number }
                        ) { index, surah ->
                            val progress = state.surahProgress[surah.number]
                            val memorizedShare = surahMemorizedShare(surah, progress)
                            val gemState = surahGemState(surah, progress)
                            val pinnedJuz = stripPinnedJuz?.takeIf { it in surah.juzNumbers }
                            val targetAyah = surah.startAyahForJuz(pinnedJuz)
                            val queueOrder = selectedSurahNumbers.indexOf(surah.number)
                            val isPlayingSurah = audioState.surah == surah.number

                            SurahListRow(
                                place = groupPlace(index, state.filteredSurahs.size),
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
    place: GroupPlace,
    onClick: () -> Unit
) {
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
        place = place,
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
                    color = if (!isSelectMode && isCurrentlyPlaying) roomColors().accent else roomColors().ink,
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
    val loopLabel = when (loopMode) {
        AudioLoopMode.OFF -> lString(R.string.audio_loop_off)
        AudioLoopMode.LOOP_CURRENT_SURAH -> lString(R.string.audio_loop_surah)
        AudioLoopMode.LOOP_ALL_QUEUE -> lString(R.string.audio_loop_all)
    }
    val loopActive = loopMode != AudioLoopMode.OFF

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
            .testTag("queue_selection_action_bar"),
        padding = PaddingValues(12.dp)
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
                .padding(top = 8.dp)
                .testTag("queue_select_cancel_btn")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    val showPause = audioState.isPlaying || audioState.isInShadowPause
    val loopLabel = when (audioState.loopMode) {
        AudioLoopMode.OFF -> lString(R.string.audio_loop_off)
        AudioLoopMode.LOOP_CURRENT_SURAH -> lString(R.string.audio_loop_surah)
        AudioLoopMode.LOOP_ALL_QUEUE -> lString(R.string.audio_loop_all)
    }
    val loopActive = audioState.loopMode != AudioLoopMode.OFF

    // A short window or large text leaves the list too little room, so the bar becomes one row.
    val fontScale = LocalDensity.current.fontScale
    val slim = LocalConfiguration.current.screenHeightDp < 480 || fontScale >= 1.3f
    var expanded by rememberSaveable { mutableStateOf(false) }

    // The list runs under this card and nothing blurs it, so it needs a solid bed to stay readable.
    val bed = rememberGlassColors().paint(GlassRole.FLOAT).solid
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 560.dp
        val oneRow = slim && (wide || !expanded)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .background(bed, RoundedCornerShape(28.dp))
                .testTag("surah_list_mini_player"),
            role = GlassRole.FLOAT,
            padding = if (oneRow) {
                PaddingValues(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            } else {
                PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            }
        ) {
            val colors = roomColors()
            val progressLabel = lString(R.string.room_of, currentAyah, audioState.rangeEndAyah.coerceAtLeast(1))
            val queuePrefix = if (audioState.isMultiSurahQueue) {
                " · ${audioState.surahQueueIndex + 1}/${audioState.surahQueue.size}"
            } else {
                ""
            }
            val title = "$surahName$queuePrefix"
            val detail = "${lString(R.string.reader_ayah_label, currentAyah)}/${audioState.rangeEndAyah} · ${audioState.reciter.displayName}"

            val nameBlock: @Composable (Modifier) -> Unit = { modifier ->
                // In one row a line may be cut or left out, so the block says both in full.
                val unheard = if (oneRow) Modifier.clearAndSetSemantics {} else Modifier
                Column(
                    modifier = modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onOpenPlayingSurah)
                        .then(if (oneRow) Modifier.semantics { contentDescription = "$title, $detail" } else Modifier)
                        .testTag("mini_player_open")
                        .heightIn(min = 48.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        // The queue count would be cut first at large text, so it is only spoken.
                        text = if (oneRow && fontScale >= 1.3f && !wide) surahName else title,
                        style = RoomType.RowTitle,
                        color = colors.ink,
                        maxLines = if (oneRow) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = unheard
                    )
                    if (!oneRow || fontScale < 1.3f) {
                        Text(
                            text = detail,
                            style = RoomType.Small,
                            color = colors.muted,
                            maxLines = if (oneRow) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                            modifier = unheard
                        )
                    }
                }
            }

            val stopButton: @Composable () -> Unit = {
                RoomIconButton(
                    icon = RoomIcons.Close,
                    contentDescription = lString(R.string.cd_stop_audio),
                    onClick = onStop,
                    modifier = Modifier.testTag("mini_player_stop")
                )
            }

            val loopButton: @Composable () -> Unit = {
                val loopInk = if (loopActive) colors.onAccent else colors.ink
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .then(
                            if (loopActive) Modifier.background(colors.accent, RoundedCornerShape(24.dp))
                            else Modifier.glass(GlassRole.BUTTON, 24.dp)
                        )
                        .clip(RoundedCornerShape(24.dp))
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
            }

            val previousButton: @Composable () -> Unit = {
                RoomIconButton(
                    icon = RoomIcons.Previous,
                    contentDescription = lString(R.string.cd_prev_surah),
                    onClick = onPreviousSurah,
                    modifier = Modifier.testTag("mini_player_prev_surah")
                )
            }

            val playButton: @Composable (Modifier) -> Unit = { modifier ->
                RoomPlayButton(
                    playing = showPause,
                    onClick = onTogglePlayPause,
                    contentDescription = lString(if (showPause) R.string.cd_pause_audio else R.string.cd_play_audio),
                    loading = audioState.isLoading,
                    modifier = modifier.testTag("mini_player_play_pause")
                )
            }

            val nextButton: @Composable () -> Unit = {
                RoomIconButton(
                    icon = RoomIcons.Next,
                    contentDescription = lString(R.string.cd_next_surah),
                    onClick = onNextSurah,
                    modifier = Modifier.testTag("mini_player_next_surah")
                )
            }

            // Only a narrow slim bar hides controls, so only it has the chevron.
            val chevron: @Composable () -> Unit = {
                val description = lString(
                    if (expanded) R.string.cd_hide_player_controls else R.string.cd_show_player_controls
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .semantics { contentDescription = description }
                        .testTag("mini_player_expand"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(40.dp).glass(GlassRole.BUTTON, 20.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            RoomIcons.ChevronDown,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = if (expanded) 0f else 180f },
                            tint = colors.ink
                        )
                    }
                }
            }

            if (oneRow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    nameBlock(Modifier.weight(1f))
                    if (wide) {
                        loopButton()
                        previousButton()
                        playButton(Modifier.size(48.dp))
                        nextButton()
                        stopButton()
                    } else {
                        playButton(Modifier.size(48.dp))
                        chevron()
                    }
                }
                MiniPlayerProgressLine(ayahProgress, progressLabel, Modifier.padding(top = 3.dp, end = 8.dp))
            } else {
                RoomProgress(progress = ayahProgress, label = progressLabel)

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    nameBlock(Modifier.weight(1f))
                    stopButton()
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    loopButton()
                    // Beside the loop pill, so the name keeps the width it always had.
                    if (slim) chevron()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        previousButton()
                        playButton(Modifier)
                        nextButton()
                    }
                }
            }
        }
    }
}

/** The one-row player's thin progress line. It fills from the start side. */
@Composable
private fun MiniPlayerProgressLine(progress: Float, label: String, modifier: Modifier = Modifier) {
    val accent = roomColors().accent
    val track = glassPaint(GlassRole.TRACK).tint
    Box(
        modifier
            .fillMaxWidth()
            .height(3.dp)
            .testTag("mini_player_progress")
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                contentDescription = label
            }
            .drawBehind {
                val radius = CornerRadius(size.height / 2)
                drawRoundRect(track, cornerRadius = radius)
                val width = size.width * progress
                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                drawRoundRect(accent, Offset(left, 0f), Size(width, size.height), radius)
            }
    )
}

@Composable
private fun SurahListErrorState(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(24.dp)) {
          val colors = roomColors()
          Column(
            Modifier.fillMaxWidth(),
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
}
