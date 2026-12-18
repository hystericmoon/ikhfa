package com.example.ui.recite

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.align.AlignedWord
import com.example.align.ArabicNormalizer
import com.example.align.SmartFadePlanner
import com.example.align.WordStatus
import com.example.align.WordVisibilityState
import com.example.data.ConcealmentStyle
import com.example.data.FootnoteEntry
import com.example.data.HideMode
import com.example.data.MistakeFeedbackStyle
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.ScriptStyle
import com.example.data.TranslationMeta
import com.example.recognition.RecognitionErrorType
import com.example.recognition.RecognitionStatus
import com.example.ui.components.AboutTranslationSheet
import com.example.ui.components.FootnoteBottomSheet
import com.example.ui.components.formatArabicAyahMarker
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReciteScreen(
    viewModel: ReciteViewModel,
    preferences: ReaderPreferences,
    onNavigateBack: () -> Unit,
    onJumpToAyah: (surahNumber: Int, ayahNumber: Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var showRangeDialog by rememberSaveable { mutableStateOf(false) }
    var micPermissionDenied by rememberSaveable { mutableStateOf(false) }
    var activeFootnoteSheet by remember { mutableStateOf<Triple<Int, List<FootnoteEntry>, String>?>(null) }
    var activeAboutTranslation by remember { mutableStateOf<TranslationMeta?>(null) }

    // Keep screen awake during recitation if enabled
    DisposableEffect(preferences.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (preferences.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val useSoftTone = preferences.mistakeFeedbackStyle == MistakeFeedbackStyle.SOFT_TONE
    val toneGenerator = remember(useSoftTone) {
        if (useSoftTone) {
            runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 35) }.getOrNull()
        } else {
            null
        }
    }
    DisposableEffect(toneGenerator) {
        onDispose {
            runCatching { toneGenerator?.release() }
        }
    }

    val latestFeedbackStyle by rememberUpdatedState(preferences.mistakeFeedbackStyle)
    val latestToneGenerator by rememberUpdatedState(toneGenerator)

    // Customizable mistake feedback cue: vibration only, soft tone, or silent visual highlight
    LaunchedEffect(uiState.lastMistakeEventTick) {
        if (uiState.lastMistakeEventTick > 0) {
            when (latestFeedbackStyle) {
                MistakeFeedbackStyle.VIBRATION_ONLY -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                MistakeFeedbackStyle.SOFT_TONE -> {
                    runCatching {
                        latestToneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
                    }
                }
                MistakeFeedbackStyle.SILENT_HIGHLIGHT -> Unit
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            viewModel.startReciting()
        } else {
            micPermissionDenied = true
        }
    }

    val requestStartReciting = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micPermissionDenied = false
            viewModel.startReciting()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val isActiveRecording = uiState.recognitionStatus is RecognitionStatus.Listening ||
        uiState.recognitionStatus is RecognitionStatus.Transcribing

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
                            viewModel.stopReciting()
                            onNavigateBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("recite_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = lString(R.string.cd_back)
                        )
                    }
                },
                title = {
                    val surah = uiState.surah
                    Column {
                        Text(
                            text = if (surah != null) {
                                lString(R.string.recite_title, surah.transliteration)
                            } else {
                                lString(R.string.reader_recite_btn)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (surah != null) {
                            Text(
                                text = lString(R.string.recite_range_label, uiState.startAyah, uiState.endAyah),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.surah != null && !uiState.showSummary) {
                        IconButton(
                            onClick = { viewModel.toggleHandsFreeWhisper() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("recite_hands_free_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Headphones,
                                contentDescription = lString(R.string.cd_hands_free_whisper),
                                tint = if (uiState.handsFreeWhisperMode) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        TextButton(
                            onClick = { showRangeDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("recite_range_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(lString(R.string.recite_change_range))
                        }
                        IconButton(
                            onClick = { viewModel.resetSession() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("recite_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Replay,
                                contentDescription = lString(R.string.recite_reset)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading && !uiState.showSummary && uiState.snapshot != null) {
                ReciteControlBar(
                    status = uiState.recognitionStatus,
                    audioLevel = uiState.audioLevel,
                    isRecording = isActiveRecording,
                    evaluatedWords = uiState.snapshot!!.evaluatedWords,
                    totalWords = uiState.snapshot!!.totalWords,
                    hintsUsed = uiState.snapshot!!.hintsUsed,
                    onStart = requestStartReciting,
                    onStop = { viewModel.stopReciting() },
                    onFinish = { viewModel.finishSession() }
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
            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                uiState.showSummary && uiState.surah != null && uiState.snapshot != null -> {
                    SessionSummaryView(
                        surah = uiState.surah!!,
                        startAyah = uiState.startAyah,
                        endAyah = uiState.endAyah,
                        hideMode = uiState.hideMode,
                        smartFadeLevel = uiState.smartFadeLevel,
                        hesitationCount = uiState.hesitatedWordGlobalIndices.size,
                        snapshot = uiState.snapshot!!,
                        elapsedSeconds = uiState.elapsedSeconds,
                        translations = uiState.summaryTranslations,
                        translationMeta = uiState.summaryTranslationMeta,
                        translationFontSizeSp = preferences.translationFontSizeSp,
                        arabicFontOption = preferences.arabicFontOption,
                        scriptStyle = preferences.scriptStyle,
                        onContinueNextRange = { viewModel.continueNextRange() },
                        onJumpToAyah = onJumpToAyah,
                        onNextFadePass = { viewModel.advanceSmartFadePass() },
                        onPracticeAgain = { viewModel.resetSession() },
                        onBackToReader = onNavigateBack,
                        onOpenFootnote = { ayah, entries, num ->
                            activeFootnoteSheet = Triple(ayah, entries, num)
                        },
                        onOpenAboutTranslation = { meta -> activeAboutTranslation = meta }
                    )
                }

                uiState.snapshot != null -> {
                    val snapshot = uiState.snapshot!!
                    val wordsByAyah = remember(snapshot.words) {
                        snapshot.words.groupBy { it.expected.ayah }.toSortedMap()
                    }
                    val ayahEntries = remember(wordsByAyah) { wordsByAyah.entries.toList() }
                    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
                    val listState = rememberLazyListState()

                    LaunchedEffect(uiState.startAyah, uiState.endAyah) {
                        listState.scrollToItem(0)
                    }

                    var fallbackNoticeDismissed by remember(uiState.switchedToOnDeviceFallback) {
                        mutableStateOf(false)
                    }
                    val showFallbackNotice = uiState.switchedToOnDeviceFallback && !fallbackNoticeDismissed

                    // Auto-scroll smoothly to keep the active recitation word in view during long passages
                    LaunchedEffect(
                        snapshot.cursor,
                        preferences.reciteAutoScrollEnabled,
                        ayahEntries.size,
                        uiState.hideMode,
                        uiState.handsFreeWhisperMode,
                        showFallbackNotice,
                        micPermissionDenied,
                        uiState.recognitionStatus is RecognitionStatus.Error
                    ) {
                        if (!preferences.reciteAutoScrollEnabled || ayahEntries.isEmpty()) return@LaunchedEffect
                        val activeAyahIndex = ayahEntries.indexOfFirst { (_, words) ->
                            words.any { it.expected.globalIndex == snapshot.cursor }
                        }
                        if (activeAyahIndex < 0) return@LaunchedEffect

                        var headerOffset = 1 // hide_mode_picker
                        if (uiState.hideMode == HideMode.SMART_FADE) headerOffset++
                        if (uiState.handsFreeWhisperMode) headerOffset++
                        if (uiState.hideMode != HideMode.SHOW_ALL) headerOffset++
                        if (showFallbackNotice) headerOffset++
                        if (micPermissionDenied || uiState.recognitionStatus is RecognitionStatus.Error) headerOffset++

                        val targetItemIndex = headerOffset + activeAyahIndex
                        val layoutInfo = listState.layoutInfo
                        if (targetItemIndex !in 0 until layoutInfo.totalItemsCount) return@LaunchedEffect
                        val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetItemIndex }
                        val viewportBottom = layoutInfo.viewportEndOffset
                        val needsScroll = visibleItem == null ||
                            visibleItem.offset < 0 ||
                            (visibleItem.offset > 60 && visibleItem.offset + visibleItem.size > viewportBottom - 120)
                        if (needsScroll) {
                            listState.animateScrollToItem(index = targetItemIndex)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .testTag("recite_word_list"),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        // Hide Mode Picker (all 6 modes including Smart Fade & Transition Drills)
                        item(key = "hide_mode_picker") {
                            HideModeSelectorRow(
                                selected = uiState.hideMode,
                                onSelect = viewModel::setHideMode,
                                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                            )
                        }

                        // Smart Fade Ladder Level Bar (Levels 1-5)
                        if (uiState.hideMode == HideMode.SMART_FADE) {
                            item(key = "smart_fade_bar") {
                                SmartFadeLevelBar(
                                    level = uiState.smartFadeLevel,
                                    fragileCount = uiState.fragileWordGlobalIndices.size,
                                    onSelectLevel = viewModel::setSmartFadeLevel,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Hands-Free Audio Whisper Banner
                        if (uiState.handsFreeWhisperMode) {
                            item(key = "hands_free_banner") {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Headphones,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = lString(
                                                R.string.hands_free_banner_desc,
                                                preferences.hesitationThresholdSeconds
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.hideMode != HideMode.SHOW_ALL) {
                            item(key = "peek_hint_banner") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (uiState.hideMode == HideMode.TRANSITION_DRILL) {
                                            lString(R.string.transition_drill_hint)
                                        } else {
                                            lString(R.string.recite_tap_hidden_hint)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (showFallbackNotice) {
                            item(key = "gemini_fallback_notice_banner") {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .testTag("recite_gemini_fallback_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = lString(R.string.recite_gemini_fallback_notice),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { fallbackNoticeDismissed = true },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("recite_gemini_fallback_dismiss")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = lString(R.string.action_close),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val errorStatus = uiState.recognitionStatus as? RecognitionStatus.Error
                        if (micPermissionDenied || errorStatus != null) {
                            item(key = "recog_error_banner") {
                                RecognitionErrorBanner(
                                    micPermissionDenied = micPermissionDenied,
                                    error = errorStatus,
                                    onRequestMic = {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Ayah-by-ayah RTL interactive word grid (translations strictly OFF during recite/hide mode!)
                        items(
                            items = ayahEntries,
                            key = { it.key }
                        ) { (ayahNum, ayahWords) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                            ) {
                                Text(
                                    text = "${uiState.surah?.number ?: 1}:$ayahNum",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(preferences.wordSpacingDp.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        ayahWords.forEach { word ->
                                            val isCursor = word.expected.globalIndex == snapshot.cursor
                                            val visibility = computeWordVisibility(
                                                word = word,
                                                cursor = snapshot.cursor,
                                                hideMode = uiState.hideMode,
                                                smartFadeLevel = uiState.smartFadeLevel,
                                                fragileIndices = uiState.fragileWordGlobalIndices,
                                                transitionIndices = uiState.transitionBridgeIndices
                                            )
                                            val isQuietTransitionNonBridge =
                                                uiState.hideMode == HideMode.TRANSITION_DRILL &&
                                                    word.expected.globalIndex !in uiState.transitionBridgeIndices &&
                                                    word.status == WordStatus.PENDING

                                            ReciteWordToken(
                                                word = word,
                                                scriptStyle = preferences.scriptStyle,
                                                arabicFontSizeSp = preferences.arabicFontSizeSp,
                                                arabicFontFamily = arabicFontFamily,
                                                concealmentStyle = preferences.concealmentStyle,
                                                visibility = visibility,
                                                isCursor = isCursor,
                                                isDimmed = isQuietTransitionNonBridge,
                                                onPeek = { viewModel.peekWord(word.expected.globalIndex) }
                                            )
                                        }

                                        Text(
                                            text = formatArabicAyahMarker(ayahNum, preferences.ayahNumberStyle),
                                            fontFamily = arabicFontFamily,
                                            fontSize = (preferences.arabicFontSizeSp * 0.85f).sp,
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.CenterVertically)
                                                .padding(horizontal = 4.dp)
                                        )
                                    }
                                }
                            }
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
    }

    if (showRangeDialog && uiState.surah != null) {
        AyahRangePickerDialog(
            maxAyah = uiState.surah!!.ayahCount,
            currentStart = uiState.startAyah,
            currentEnd = uiState.endAyah,
            onConfirm = { s, e ->
                showRangeDialog = false
                viewModel.configureRange(s, e)
            },
            onDismiss = { showRangeDialog = false }
        )
    }

    activeFootnoteSheet?.let { (ayahNum, entries, selectedNum) ->
        FootnoteBottomSheet(
            ayahNumber = ayahNum,
            entries = entries,
            selectedNumber = selectedNum,
            meta = uiState.summaryTranslationMeta,
            onDismiss = { activeFootnoteSheet = null }
        )
    }

    activeAboutTranslation?.let { meta ->
        AboutTranslationSheet(
            meta = meta,
            onDismiss = { activeAboutTranslation = null }
        )
    }
}

private fun computeWordVisibility(
    word: AlignedWord,
    cursor: Int,
    hideMode: HideMode,
    smartFadeLevel: Int,
    fragileIndices: Set<Int>,
    transitionIndices: Set<Int>
): WordVisibilityState {
    val revealed = word.peeked || word.status != WordStatus.PENDING
    if (revealed) return WordVisibilityState.VISIBLE
    return when (hideMode) {
        HideMode.SHOW_ALL -> WordVisibilityState.VISIBLE
        HideMode.HIDE_UPCOMING -> if (word.expected.globalIndex >= cursor) WordVisibilityState.HIDDEN else WordVisibilityState.VISIBLE
        HideMode.HIDE_WHOLE_AYAH -> WordVisibilityState.HIDDEN
        HideMode.FIRST_LETTER_ONLY -> WordVisibilityState.FIRST_LETTER
        HideMode.SMART_FADE -> SmartFadePlanner.visibilityForWord(
            globalIndex = word.expected.globalIndex,
            fadeLevel = smartFadeLevel,
            fragileWordIndices = fragileIndices,
            alreadyEvaluatedOrPeeked = false
        )
        HideMode.TRANSITION_DRILL -> if (word.expected.globalIndex in transitionIndices) {
            WordVisibilityState.HIDDEN
        } else {
            WordVisibilityState.VISIBLE
        }
    }
}

@Composable
private fun SmartFadeLevelBar(
    level: Int,
    fragileCount: Int,
    onSelectLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = lString(R.string.smart_fade_ladder_title, level, fragileCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(1, 2, 3, 4, 5), key = { "smart_fade_lvl_$it" }) { lv ->
                    val label = when (lv) {
                        1 -> "1 · 0%"
                        2 -> "2 · 25%"
                        3 -> "3 · 60%"
                        4 -> "4 · أ…"
                        else -> "5 · 100%"
                    }
                    FilterChip(
                        selected = lv == level,
                        onClick = { onSelectLevel(lv) },
                        label = { Text(label) },
                        colors = ikhfaFilterChipColors(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun ReciteWordToken(
    word: AlignedWord,
    scriptStyle: ScriptStyle,
    arabicFontSizeSp: Float,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    concealmentStyle: ConcealmentStyle,
    visibility: WordVisibilityState,
    isCursor: Boolean,
    isDimmed: Boolean,
    onPeek: () -> Unit
) {
    val statusColors = recitationStatusColors
    val hiddenCd = lString(R.string.recite_word_hidden_cd)
    val formattedWord = remember(word.expected.displayWord, scriptStyle) {
        QuranScriptFormatter.formatWord(word.expected.displayWord, scriptStyle)
    }

    if (visibility != WordVisibilityState.VISIBLE) {
        val hintLabel = when {
            visibility == WordVisibilityState.FIRST_LETTER ->
                "${ArabicNormalizer.firstBaseLetter(word.expected.displayWord)}…"
            concealmentStyle == ConcealmentStyle.UNDERLINE -> "____"
            concealmentStyle == ConcealmentStyle.GHOST -> formattedWord
            else -> "━━"
        }

        val containerColor = when (concealmentStyle) {
            ConcealmentStyle.PILL -> statusColors.hiddenPillContainer
            ConcealmentStyle.UNDERLINE -> MaterialTheme.colorScheme.background
            ConcealmentStyle.GHOST -> statusColors.hiddenPillContainer.copy(alpha = 0.45f)
        }
        val borderColor = if (isCursor) {
            MaterialTheme.colorScheme.primary
        } else if (concealmentStyle == ConcealmentStyle.UNDERLINE) {
            MaterialTheme.colorScheme.outlineVariant
        } else {
            statusColors.hiddenPillBorder
        }

        Surface(
            shape = MaterialTheme.shapes.small,
            color = containerColor,
            border = BorderStroke(if (isCursor) 1.5.dp else 1.dp, borderColor),
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onPeek)
                .heightIn(min = 48.dp)
                .semantics { contentDescription = hiddenCd }
                .testTag("hidden_word_${word.expected.globalIndex}")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = hintLabel,
                    fontFamily = arabicFontFamily,
                    fontSize = (arabicFontSizeSp * 0.85f).sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (concealmentStyle == ConcealmentStyle.GHOST && visibility == WordVisibilityState.HIDDEN) {
                        Modifier.alpha(0.08f)
                    } else {
                        Modifier
                    }
                )
            }
        }
        return
    }

    val (containerColor, textColor, statusIcon, statusCd) = when (word.status) {
        WordStatus.CORRECT -> Quad(
            statusColors.correctContainer,
            statusColors.correctText,
            Icons.Filled.Check,
            lString(R.string.recite_word_status_correct)
        )
        WordStatus.SKIPPED -> Quad(
            statusColors.skippedContainer,
            statusColors.skippedText,
            Icons.Filled.SkipNext,
            lString(R.string.recite_word_status_skipped)
        )
        WordStatus.WRONG -> Quad(
            statusColors.wrongContainer,
            statusColors.wrongText,
            Icons.Filled.Close,
            lString(R.string.recite_word_status_wrong)
        )
        WordStatus.PENDING -> Quad(
            if (isCursor) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.onSurface,
            null,
            lString(R.string.recite_word_status_pending)
        )
    }

    val underlineModifier = Modifier.drawBehind {
        val y = size.height - 3.dp.toPx()
        when (word.status) {
            WordStatus.CORRECT -> {
                drawLine(
                    color = textColor,
                    start = Offset(6.dp.toPx(), y),
                    end = Offset(size.width - 6.dp.toPx(), y),
                    strokeWidth = 2.dp.toPx()
                )
            }
            WordStatus.SKIPPED -> {
                drawLine(
                    color = textColor,
                    start = Offset(6.dp.toPx(), y),
                    end = Offset(size.width - 6.dp.toPx(), y),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = SkippedWordDashEffect
                )
            }
            WordStatus.WRONG -> {
                drawLine(
                    color = textColor,
                    start = Offset(6.dp.toPx(), y - 3.dp.toPx()),
                    end = Offset(size.width - 6.dp.toPx(), y - 3.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
                drawLine(
                    color = textColor,
                    start = Offset(6.dp.toPx(), y + 1.dp.toPx()),
                    end = Offset(size.width - 6.dp.toPx(), y + 1.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
            }
            WordStatus.PENDING -> Unit
        }
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .alpha(if (isDimmed) 0.45f else 1f)
            .semantics { contentDescription = "${word.expected.displayWord}, $statusCd" }
            .testTag("recite_word_${word.expected.globalIndex}")
    ) {
        Row(
            modifier = underlineModifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = formattedWord,
                fontFamily = arabicFontFamily,
                fontSize = arabicFontSizeSp.sp,
                lineHeight = (arabicFontSizeSp * 1.9f).sp,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                    localeList = LocaleList("ar")
                ),
                color = textColor
            )
            if (statusIcon != null) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

private val SkippedWordDashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun HideModeSelectorRow(
    selected: HideMode,
    onSelect: (HideMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        HideMode.SHOW_ALL to R.string.hide_mode_show_all,
        HideMode.HIDE_UPCOMING to R.string.hide_mode_upcoming,
        HideMode.HIDE_WHOLE_AYAH to R.string.hide_mode_whole_ayah,
        HideMode.FIRST_LETTER_ONLY to R.string.hide_mode_first_letter,
        HideMode.SMART_FADE to R.string.hide_mode_smart_fade,
        HideMode.TRANSITION_DRILL to R.string.hide_mode_transition_drill
    )

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options, key = { (mode, _) -> mode.key }) { (mode, labelRes) ->
            val isSelected = selected == mode
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(mode) },
                label = { Text(lString(labelRes)) },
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
                colors = ikhfaFilterChipColors(),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("hide_mode_${mode.key}")
            )
        }
    }
}

@Composable
private fun RecognitionErrorBanner(
    micPermissionDenied: Boolean,
    error: RecognitionStatus.Error?,
    onRequestMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val message = when {
        micPermissionDenied || error?.errorType == RecognitionErrorType.NO_MIC_PERMISSION ->
            lString(R.string.error_no_mic_permission)
        error?.errorType == RecognitionErrorType.NO_MICROPHONE ->
            lString(R.string.error_no_microphone)
        error?.errorType == RecognitionErrorType.NO_NETWORK ->
            lString(R.string.error_no_network_recog)
        error?.errorType == RecognitionErrorType.TIMEOUT ->
            lString(R.string.error_recog_timeout)
        else -> lString(R.string.error_recog_failed)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val detail = error?.detail?.takeIf { it.isNotBlank() && it != message }
                    if (detail != null) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (micPermissionDenied || error?.errorType == RecognitionErrorType.NO_MIC_PERMISSION) {
                OutlinedButton(
                    onClick = onRequestMic,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_grant_mic))
                }
            }
        }
    }
}

@Composable
private fun ReciteControlBar(
    status: RecognitionStatus,
    audioLevel: Float,
    isRecording: Boolean,
    evaluatedWords: Int,
    totalWords: Int,
    hintsUsed: Int,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onFinish: () -> Unit
) {
    val statusText = when (status) {
        RecognitionStatus.Listening -> lString(R.string.recite_status_listening)
        RecognitionStatus.Transcribing -> lString(R.string.recite_status_transcribing)
        else -> lString(R.string.recite_status_idle)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isRecording) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${lString(R.string.recite_progress, evaluatedWords, totalWords)} · ${lString(R.string.recite_hints_used, hintsUsed)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (isRecording) {
                LinearProgressIndicator(
                    progress = { audioLevel.coerceIn(0.08f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { if (isRecording) onStop() else onStart() },
                    colors = if (isRecording) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .minimumInteractiveComponentSize()
                        .testTag("recite_start_stop_button")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isRecording) lString(R.string.recite_stop) else lString(R.string.recite_start),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onFinish,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("recite_finish_button")
                ) {
                    Text(
                        text = lString(R.string.recite_finish),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahRangePickerDialog(
    maxAyah: Int,
    currentStart: Int,
    currentEnd: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var startText by rememberSaveable { mutableStateOf(currentStart.toString()) }
    var endText by rememberSaveable { mutableStateOf(currentEnd.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lString(R.string.recite_change_range)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = startText == "1" && endText == maxAyah.toString(),
                        onClick = {
                            startText = "1"
                            endText = maxAyah.toString()
                        },
                        label = {
                            Text(
                                text = lString(R.string.recite_range_full_surah, maxAyah),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = ikhfaFilterChipColors(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("range_preset_full_surah")
                    )
                    if (maxAyah > 10) {
                        FilterChip(
                            selected = startText == "1" && endText == "10",
                            onClick = {
                                startText = "1"
                                endText = "10"
                            },
                            label = {
                                Text(
                                    text = lString(R.string.recite_range_first_ten),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = ikhfaFilterChipColors(),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it.filter(Char::isDigit) },
                        label = { Text(lString(R.string.audio_from_ayah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it.filter(Char::isDigit) },
                        label = { Text(lString(R.string.audio_to_ayah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = (startText.toIntOrNull() ?: currentStart).coerceIn(1, maxAyah)
                    val e = (endText.toIntOrNull() ?: currentEnd).coerceIn(s, maxAyah)
                    onConfirm(s, e)
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(lString(R.string.action_done))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(lString(R.string.action_close))
            }
        }
    )
}
