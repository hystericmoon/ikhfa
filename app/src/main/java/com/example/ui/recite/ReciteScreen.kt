package com.example.ui.recite

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.align.AlignedWord
import com.example.align.ArabicNormalizer
import com.example.align.SmartFadePlanner
import com.example.align.WordStatus
import com.example.align.WordVisibilityState
import com.example.data.ArabicFontOption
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
import com.example.ui.components.buildTajweedAnnotatedString
import com.example.ui.components.enabledTajweedRules
import com.example.ui.components.quranDrawText
import com.example.ui.components.rememberDrawnWidthRoom
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GroupPlace
import com.example.ui.glass.groupPlace
import com.example.ui.localization.lString
import com.example.ui.room.GemNumber
import com.example.ui.room.GemState
import com.example.ui.room.Room
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomContentTop
import com.example.ui.room.RoomError
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomMenu
import com.example.ui.room.RoomMenuItem
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.rememberReducedMotion
import com.example.ui.room.roomColors
import com.example.ui.theme.tajweedColors
import kotlin.math.sin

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

    var showRangeSheet by rememberSaveable { mutableStateOf(false) }
    var showHideModeSheet by rememberSaveable { mutableStateOf(false) }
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
        } else null
    }
    DisposableEffect(toneGenerator) {
        onDispose { runCatching { toneGenerator?.release() } }
    }

    val latestFeedbackStyle by rememberUpdatedState(preferences.mistakeFeedbackStyle)
    val latestToneGenerator by rememberUpdatedState(toneGenerator)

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

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (isActiveRecording && (context as? Activity)?.isChangingConfigurations != true) {
            viewModel.stopReciting()
        }
    }

    val surah = uiState.surah
    val rangeTitle = if (surah != null) {
        "${surah.transliteration} ${uiState.startAyah}–${uiState.endAyah}"
    } else {
        lString(R.string.reader_recite_btn)
    }
    val hideModeLabel = reciteHideModeLabel(uiState.hideMode, uiState.smartFadeLevel)

    RoomScaffold(
        room = Room.NEUTRAL,
        title = rangeTitle,
        drawing = null,
        onBack = {
            viewModel.stopReciting()
            onNavigateBack()
        },
        largeTitle = false,
        titleContent = {
            val colors = roomColors()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            enabled = surah != null && !uiState.showSummary,
                            role = Role.Button
                        ) { showRangeSheet = true }
                        .padding(vertical = 2.dp)
                        .testTag("recite_range_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = rangeTitle,
                        style = RoomType.BarTitle,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() }
                    )
                    if (surah != null && !uiState.showSummary) {
                        Icon(
                            imageVector = RoomIcons.ChevronDown,
                            contentDescription = lString(R.string.recite_change_range),
                            tint = colors.ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (surah != null && !uiState.showSummary) {
                    Text(
                        text = hideModeLabel,
                        style = RoomType.Small,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { showHideModeSheet = true }
                            .padding(vertical = 2.dp)
                            .testTag("recite_hide_mode_btn")
                    )
                }
            }
        },
        actions = {
            if (uiState.surah != null && !uiState.showSummary) {
                RoomMenu(
                    items = listOf(
                        RoomMenuItem(
                            label = lString(R.string.practice_hide_sheet_title),
                            icon = RoomIcons.Eye,
                            testTag = "recite_menu_hide_mode",
                            onClick = { showHideModeSheet = true }
                        ),
                        RoomMenuItem(
                            label = lString(R.string.cd_hands_free_whisper),
                            icon = RoomIcons.Listen,
                            testTag = "recite_hands_free_btn",
                            onClick = { viewModel.toggleHandsFreeWhisper() }
                        ),
                        RoomMenuItem(
                            label = lString(R.string.recite_reset),
                            icon = RoomIcons.Repeat,
                            testTag = "recite_reset_button",
                            onClick = { viewModel.resetSession() }
                        )
                    ),
                    modifier = Modifier.testTag("recite_more_menu")
                )
            }
            RoomIconButton(
                icon = RoomIcons.Close,
                contentDescription = lString(R.string.action_close),
                onClick = {
                    viewModel.stopReciting()
                    onNavigateBack()
                },
                modifier = Modifier.testTag("recite_back_button")
            )
        },
        bottomBar = {
            if (!uiState.isLoading && !uiState.isFinishing && !uiState.showSummary && uiState.snapshot != null) {
                val snap = uiState.snapshot!!
                ReciteControlBar(
                    status = uiState.recognitionStatus,
                    audioLevel = uiState.audioLevel,
                    isRecording = isActiveRecording,
                    evaluatedWords = snap.evaluatedWords,
                    slipsCount = snap.wrongCount + snap.skippedCount,
                    canPeekWord = snap.cursor < snap.words.size && uiState.hideMode != HideMode.SHOW_ALL,
                    onStart = requestStartReciting,
                    onStop = { viewModel.stopReciting() },
                    onShowWord = {
                        snap.words.getOrNull(snap.cursor)?.let {
                            viewModel.peekWord(it.expected.globalIndex)
                        }
                    },
                    onFinish = { viewModel.finishSession() }
                )
            }
        }
    ) {
        when {
            uiState.errorMessage != null -> {
                RoomError(
                    message = lString(R.string.error_loading_quran),
                    onRetry = { viewModel.retryLoad() },
                    modifier = Modifier.testTag("recite_load_error")
                )
            }

            uiState.isLoading || uiState.isFinishing -> {
                RoomLoading(label = lString(R.string.loading_quran))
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
                    onRepeatWeakRange = { start, end -> viewModel.configureRange(start, end) },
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
                val colors = roomColors()

                LaunchedEffect(uiState.startAyah, uiState.endAyah) {
                    listState.scrollToItem(0)
                }

                var fallbackNoticeDismissed by remember(uiState.switchedToOnDeviceFallback) {
                    mutableStateOf(false)
                }
                var peekHintSeen by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(snapshot.hintsUsed) {
                    if (snapshot.hintsUsed > 0) peekHintSeen = true
                }
                val showPeekHint = uiState.hideMode != HideMode.SHOW_ALL && !peekHintSeen
                val showFallbackNotice = uiState.switchedToOnDeviceFallback && !fallbackNoticeDismissed
                val errorStatus = uiState.recognitionStatus as? RecognitionStatus.Error

                // Auto-scroll smoothly to keep the active recitation word in view
                LaunchedEffect(
                    snapshot.cursor,
                    preferences.reciteAutoScrollEnabled,
                    ayahEntries.size,
                    showPeekHint,
                    uiState.handsFreeWhisperMode,
                    showFallbackNotice,
                    micPermissionDenied,
                    errorStatus != null
                ) {
                    if (!preferences.reciteAutoScrollEnabled || ayahEntries.isEmpty()) return@LaunchedEffect
                    val activeAyahIndex = ayahEntries.indexOfFirst { (_, words) ->
                        words.any { it.expected.globalIndex == snapshot.cursor }
                    }
                    if (activeAyahIndex < 0) return@LaunchedEffect

                    var headerOffset = 0
                    if (uiState.handsFreeWhisperMode) headerOffset++
                    if (showPeekHint) headerOffset++
                    if (showFallbackNotice) headerOffset++
                    if (micPermissionDenied || errorStatus != null) headerOffset++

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
                        .testTag("recite_word_list"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = RoomContentTop, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (uiState.handsFreeWhisperMode) {
                        item(key = "hands_free_banner") {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                radius = 20.dp,
                                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                val card = roomColors()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = RoomIcons.Listen,
                                        contentDescription = null,
                                        tint = card.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = lString(
                                            R.string.hands_free_banner_desc,
                                            preferences.hesitationThresholdSeconds
                                        ),
                                        style = RoomType.Small,
                                        color = card.ink
                                    )
                                }
                            }
                        }
                    }

                    if (showPeekHint) {
                        item(key = "peek_hint_banner") {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                radius = 20.dp,
                                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = if (uiState.hideMode == HideMode.TRANSITION_DRILL) {
                                        lString(R.string.transition_drill_hint)
                                    } else {
                                        lString(R.string.recite_tap_hidden_hint)
                                    },
                                    style = RoomType.Small,
                                    color = roomColors().muted,
                                    modifier = Modifier.testTag("recite_peek_hint")
                                )
                            }
                        }
                    }

                    if (showFallbackNotice) {
                        item(key = "gemini_fallback_notice_banner") {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recite_gemini_fallback_banner"),
                                radius = 20.dp,
                                padding = PaddingValues(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 6.dp)
                            ) {
                                val card = roomColors()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = RoomIcons.Info,
                                        contentDescription = null,
                                        tint = card.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = lString(R.string.recite_gemini_fallback_notice),
                                        style = RoomType.Small,
                                        color = card.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    RoomIconButton(
                                        icon = RoomIcons.Close,
                                        contentDescription = lString(R.string.action_close),
                                        onClick = { fallbackNoticeDismissed = true },
                                        modifier = Modifier.testTag("recite_gemini_fallback_dismiss")
                                    )
                                }
                            }
                        }
                    }

                    if (micPermissionDenied || errorStatus != null) {
                        item(key = "recog_error_banner") {
                            RecognitionErrorBanner(
                                micPermissionDenied = micPermissionDenied,
                                error = errorStatus,
                                onRequestMic = {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            )
                        }
                    }

                    // Clean paper RTL flow per ayah (no cards; covered words are ink bars, slip gem sits below text)
                    items(
                        items = ayahEntries,
                        key = { it.key }
                    ) { (ayahNum, ayahWords) ->
                        val allEvaluated = ayahWords.all { it.status != WordStatus.PENDING }
                        val anyEvaluated = ayahWords.any { it.status != WordStatus.PENDING }
                        val ayahGemState = when {
                            allEvaluated -> GemState.KNOWN
                            anyEvaluated -> GemState.LEARNING
                            else -> GemState.NOT_STARTED
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(preferences.wordSpacingDp.dp.coerceAtLeast(8.dp)),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                itemVerticalAlignment = Alignment.CenterVertically,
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
                                        preferences = preferences,
                                        arabicFontFamily = arabicFontFamily,
                                        visibility = visibility,
                                        isCursor = isCursor,
                                        isDimmed = isQuietTransitionNonBridge,
                                        onPeek = {
                                            peekHintSeen = true
                                            viewModel.peekWord(word.expected.globalIndex)
                                        }
                                    )
                                }

                                GemNumber(
                                    number = ayahNum,
                                    state = ayahGemState,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRangeSheet && uiState.surah != null) {
        AyahRangePickerSheet(
            maxAyah = uiState.surah!!.ayahCount,
            currentStart = uiState.startAyah,
            currentEnd = uiState.endAyah,
            onConfirm = { s, e ->
                showRangeSheet = false
                viewModel.configureRange(s, e)
            },
            onDismiss = { showRangeSheet = false }
        )
    }

    if (showHideModeSheet) {
        ReciteHideModeSheet(
            selected = uiState.hideMode,
            smartFadeLevel = uiState.smartFadeLevel,
            fragileCount = uiState.fragileWordGlobalIndices.size,
            handsFreeWhisper = uiState.handsFreeWhisperMode,
            onSelectMode = { mode -> viewModel.setHideMode(mode) },
            onSelectFadeLevel = { level -> viewModel.setSmartFadeLevel(level) },
            onToggleWhisper = { viewModel.toggleHandsFreeWhisper() },
            onDismiss = { showHideModeSheet = false }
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

internal fun computeWordVisibility(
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
internal fun ReciteWordToken(
    word: AlignedWord,
    preferences: ReaderPreferences,
    arabicFontFamily: FontFamily,
    visibility: WordVisibilityState,
    isCursor: Boolean,
    isDimmed: Boolean,
    onPeek: () -> Unit
) {
    val colors = roomColors()
    val tColors = tajweedColors
    val hiddenCd = lString(R.string.recite_word_hidden_cd)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val formattedWord = remember(word.expected.displayWord, preferences.scriptStyle) {
        QuranScriptFormatter.formatWord(word.expected.displayWord, preferences.scriptStyle)
    }

    if (visibility != WordVisibilityState.VISIBLE) {
        // Measure natural width off-tree so hidden words NEVER place Arabic text into semantics!
        val drawnForMeasure = remember(formattedWord, preferences.arabicFontOption) {
            quranDrawText(formattedWord, preferences.arabicFontOption)
        }
        val measuredWidthDp = remember(drawnForMeasure, preferences.arabicFontSizeSp, arabicFontFamily) {
            val probe = textMeasurer.measure(
                text = drawnForMeasure,
                style = TextStyle(
                    fontFamily = arabicFontFamily,
                    fontSize = preferences.arabicFontSizeSp.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                    localeList = LocaleList("ar")
                ),
                maxLines = 1,
                softWrap = false
            )
            with(density) { probe.size.width.toDp() }.coerceIn(52.dp, 180.dp)
        }

        val barFill = when {
            isCursor -> colors.accent
            preferences.concealmentStyle == ConcealmentStyle.UNDERLINE -> colors.ground
            preferences.concealmentStyle == ConcealmentStyle.GHOST -> colors.lifted.copy(alpha = 0.55f)
            else -> colors.lifted
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = measuredWidthDp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onPeek)
                .testTag("hidden_word_${word.expected.globalIndex}")
                .clearAndSetSemantics {
                    contentDescription = hiddenCd
                    role = Role.Button
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                visibility == WordVisibilityState.FIRST_LETTER -> {
                    val firstBase = remember(word.expected.displayWord) {
                        "${ArabicNormalizer.firstBaseLetter(word.expected.displayWord)}…"
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = measuredWidthDp, minHeight = 36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCursor) colors.accent else colors.lifted)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = firstBase,
                            fontFamily = arabicFontFamily,
                            fontSize = (preferences.arabicFontSizeSp * 0.85f).sp,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                localeList = LocaleList("ar")
                            ),
                            color = if (isCursor) colors.onAccent else colors.ink,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                }
                preferences.concealmentStyle == ConcealmentStyle.UNDERLINE -> {
                    Box(
                        modifier = Modifier
                            .width(measuredWidthDp)
                            .height(34.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isCursor) colors.accent else colors.outline)
                        )
                    }
                }
                else -> {
                    // Rounded ink bar (primary for next word, disc/lifted for upcoming)
                    Box(
                        modifier = Modifier
                            .width(measuredWidthDp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(barFill)
                    )
                }
            }
        }
        return
    }

    val enabledRules = remember(
        preferences.tajweedMaddEnabled,
        preferences.tajweedGhunnahEnabled,
        preferences.tajweedQalqalahEnabled,
        preferences.tajweedIkhfaEnabled,
        preferences.tajweedIdghamEnabled
    ) { enabledTajweedRules(preferences) }

    val styledWord = remember(
        formattedWord,
        preferences.tajweedColorsEnabled,
        enabledRules,
        tColors,
        preferences.arabicFontOption
    ) {
        buildTajweedAnnotatedString(
            text = formattedWord,
            enabled = preferences.tajweedColorsEnabled,
            colors = tColors,
            enabledRules = enabledRules,
            font = preferences.arabicFontOption
        )
    }

    val statusCd = when (word.status) {
        WordStatus.CORRECT -> lString(R.string.recite_word_status_correct)
        WordStatus.SKIPPED -> lString(R.string.recite_word_status_skipped)
        WordStatus.WRONG -> lString(R.string.recite_word_status_wrong)
        WordStatus.PENDING -> lString(R.string.recite_word_status_pending)
    }

    val room = rememberDrawnWidthRoom()

    // Never draw over or restyle visible Quran text; the slip gem sits in the clear space below the word.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .alpha(if (isDimmed) 0.45f else 1f)
            .semantics(mergeDescendants = true) {
                contentDescription = "${word.expected.displayWord}, $statusCd"
            }
            .testTag("recite_word_${word.expected.globalIndex}")
    ) {
        Text(
            text = styledWord,
            fontFamily = arabicFontFamily,
            fontSize = preferences.arabicFontSizeSp.sp,
            lineHeight = (preferences.arabicFontSizeSp * 1.75f).sp,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                localeList = LocaleList("ar")
            ),
            color = colors.ink,
            onTextLayout = room.onTextLayout,
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .testTag("recite_word_text_${word.expected.globalIndex}")
                .then(room.modifier)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .height(12.dp)
                .then(
                    if (word.status == WordStatus.WRONG || word.status == WordStatus.SKIPPED) {
                        Modifier.testTag("slip_gem_${word.expected.globalIndex}")
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            when (word.status) {
                WordStatus.WRONG -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.size(8.dp)) {
                            drawGem(colors.error, center, 7.dp.toPx())
                        }
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.error)
                        )
                    }
                }
                WordStatus.SKIPPED -> {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        drawGem(colors.outline, center, 8.dp.toPx(), stroke = 1.6.dp.toPx())
                    }
                }
                WordStatus.PENDING -> {
                    if (isCursor) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.accent)
                        )
                    }
                }
                WordStatus.CORRECT -> Unit
            }
        }
    }
}

@Composable
private fun RecognitionErrorBanner(
    micPermissionDenied: Boolean,
    error: RecognitionStatus.Error?,
    onRequestMic: () -> Unit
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

    GlassCard(Modifier.fillMaxWidth(), radius = 20.dp, padding = PaddingValues(16.dp)) {
        val colors = roomColors()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = message,
                style = RoomType.Body,
                color = colors.error
            )
            val detail = error?.detail?.takeIf { it.isNotBlank() && it != message }
            if (detail != null) {
                Text(
                    text = detail,
                    style = RoomType.Small,
                    color = colors.muted
                )
            }
            if (micPermissionDenied || error?.errorType == RecognitionErrorType.NO_MIC_PERMISSION) {
                RoomButton(
                    text = lString(R.string.action_grant_mic),
                    onClick = onRequestMic,
                    style = RoomButtonStyle.SECONDARY,
                    icon = RoomIcons.Mic
                )
            }
        }
    }
}

@Composable
internal fun ReciteControlBar(
    status: RecognitionStatus,
    audioLevel: Float,
    isRecording: Boolean,
    evaluatedWords: Int,
    slipsCount: Int,
    canPeekWord: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onShowWord: () -> Unit,
    onFinish: () -> Unit
) {
    val reduced = rememberReducedMotion()
    val statusLine = when {
        evaluatedWords > 0 -> lString(R.string.recite_words_and_slips, evaluatedWords, slipsCount)
        status == RecognitionStatus.Listening -> lString(R.string.recite_status_listening)
        status == RecognitionStatus.Transcribing -> lString(R.string.recite_status_transcribing)
        else -> lString(R.string.recite_status_idle)
    }
    // Live audio level bars (quiet static shape when idle or reduced motion)
    val barLevel = if (isRecording && !reduced) audioLevel.coerceIn(0.15f, 1f) else 0.25f

    val stopButton: @Composable () -> Unit = {
        RoomIconButton(
            icon = RoomIcons.Stop,
            contentDescription = lString(R.string.recite_stop),
            onClick = onStop,
            selected = true,
            modifier = Modifier.testTag("recite_start_stop_button")
        )
    }
    val showWordIcon: @Composable () -> Unit = {
        RoomIconButton(
            icon = RoomIcons.Eye,
            contentDescription = lString(R.string.recite_show_word),
            onClick = onShowWord,
            enabled = canPeekWord,
            modifier = Modifier.testTag("recite_show_word_button")
        )
    }
    val showWordButton: @Composable () -> Unit = {
        RoomButton(
            text = lString(R.string.recite_show_word),
            onClick = onShowWord,
            style = RoomButtonStyle.SECONDARY,
            icon = RoomIcons.Eye,
            enabled = canPeekWord,
            modifier = Modifier.testTag("recite_show_word_button")
        )
    }
    val startButton: @Composable () -> Unit = {
        RoomButton(
            text = lString(R.string.recite_bar_start),
            onClick = onStart,
            style = RoomButtonStyle.PRIMARY,
            icon = RoomIcons.Mic,
            modifier = Modifier.testTag("recite_start_stop_button")
        )
    }
    val finishButton: @Composable () -> Unit = {
        RoomButton(
            text = lString(R.string.recite_finish),
            onClick = onFinish,
            style = if (isRecording) RoomButtonStyle.PRIMARY else RoomButtonStyle.SECONDARY,
            icon = RoomIcons.Check,
            modifier = Modifier.testTag("recite_finish_button")
        )
    }

    // A short, wide window leaves the ayat too little room, so the bar becomes one row.
    val short = LocalConfiguration.current.screenHeightDp < 480
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val oneRow = short && maxWidth >= 560.dp
        // A card of its own along the bottom edge: it takes its own room and never covers the ayat.
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recite_control_bar")
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (oneRow) 8.dp else 12.dp),
            padding = if (oneRow) {
                PaddingValues(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            } else {
                PaddingValues(horizontal = 10.dp, vertical = 14.dp)
            }
        ) {
            val colors = roomColors()
            if (oneRow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusLine,
                        style = RoomType.Small,
                        color = colors.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // With large text the status line needs the room the bars would take.
                    if (fontScale < 1.3f) {
                        ReciteLevelBars(barLevel, isRecording, Modifier.width(96.dp).height(24.dp))
                    }
                    if (isRecording) {
                        stopButton()
                        if (fontScale < 1.3f) showWordButton() else showWordIcon()
                    } else {
                        showWordIcon()
                        startButton()
                    }
                    finishButton()
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = statusLine,
                        style = RoomType.Small,
                        color = colors.muted,
                        textAlign = TextAlign.Center
                    )

                    ReciteLevelBars(barLevel, isRecording, Modifier.width(132.dp).height(28.dp))

                    if (isRecording) {
                        RoomButtonRow(leading = stopButton) {
                            showWordButton()
                            finishButton()
                        }
                    } else {
                        RoomButtonRow(leading = showWordIcon) {
                            startButton()
                            finishButton()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReciteLevelBars(level: Float, isRecording: Boolean, modifier: Modifier) {
    val colors = roomColors()
    Canvas(modifier = modifier) {
        val count = 13
        val barW = 4.dp.toPx()
        val gap = (size.width - count * barW) / (count - 1).coerceAtLeast(1)
        for (i in 0 until count) {
            val envelope = sin((i + 1).toFloat() / (count + 1) * Math.PI).toFloat()
            val wave = if (isRecording) (0.35f + 0.65f * level) else 0.35f
            val h = (size.height * (0.18f + 0.82f * envelope * wave)).coerceIn(4.dp.toPx(), size.height)
            val x = i * (barW + gap)
            drawRoundRect(
                color = if (isRecording) colors.accent else colors.outline,
                topLeft = Offset(x, (size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReciteHideModeSheet(
    selected: HideMode,
    smartFadeLevel: Int,
    fragileCount: Int,
    handsFreeWhisper: Boolean,
    onSelectMode: (HideMode) -> Unit,
    onSelectFadeLevel: (Int) -> Unit,
    onToggleWhisper: () -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        HideMode.SHOW_ALL to R.string.hide_mode_show_all,
        HideMode.HIDE_UPCOMING to R.string.hide_mode_upcoming,
        HideMode.HIDE_WHOLE_AYAH to R.string.hide_mode_whole_ayah,
        HideMode.FIRST_LETTER_ONLY to R.string.hide_mode_first_letter,
        HideMode.SMART_FADE to R.string.hide_mode_smart_fade,
        HideMode.TRANSITION_DRILL to R.string.hide_mode_transition_drill
    )
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.practice_hide_sheet_title),
        modifier = Modifier.testTag("recite_hide_mode_sheet")
    ) {
        options.forEachIndexed { index, (mode, labelRes) ->
            RoomRow(
                title = lString(labelRes),
                checked = selected == mode,
                onClick = { onSelectMode(mode) },
                modifier = Modifier.testTag("hide_mode_${mode.key}"),
                place = groupPlace(index, options.size)
            )
        }

        if (selected == HideMode.SMART_FADE) {
            RoomHeading(lString(R.string.recite_fade_level_heading, fragileCount))
            RoomChoice(
                options = listOf("1 · 0%", "2 · 25%", "3 · 60%", "4 · أ…", "5 · 100%"),
                selected = (smartFadeLevel - 1).coerceIn(0, 4),
                onSelect = { onSelectFadeLevel(it + 1) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        RoomSwitchRow(
            title = lString(R.string.practice_whisper_switch_title),
            supporting = lString(R.string.practice_whisper_switch_sub),
            checked = handsFreeWhisper,
            onCheckedChange = { onToggleWhisper() },
            place = GroupPlace.ONLY
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AyahRangePickerSheet(
    maxAyah: Int,
    currentStart: Int,
    currentEnd: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var startText by rememberSaveable { mutableStateOf(currentStart.toString()) }
    var endText by rememberSaveable { mutableStateOf(currentEnd.toString()) }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.recite_change_range),
        action = {
            RoomButton(
                text = lString(R.string.action_done),
                onClick = {
                    val s = (startText.toIntOrNull() ?: currentStart).coerceIn(1, maxAyah)
                    val e = (endText.toIntOrNull() ?: currentEnd).coerceIn(s, maxAyah)
                    onConfirm(s, e)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val presetOptions = buildList {
                add(lString(R.string.recite_range_full_surah, maxAyah))
                if (maxAyah > 10) add(lString(R.string.recite_range_first_ten))
            }
            val selectedPreset = when {
                startText == "1" && endText == maxAyah.toString() -> 0
                maxAyah > 10 && startText == "1" && endText == "10" -> 1
                else -> -1
            }
            RoomChoice(
                options = presetOptions,
                selected = selectedPreset,
                onSelect = { idx ->
                    if (idx == 0) {
                        startText = "1"
                        endText = maxAyah.toString()
                    } else {
                        startText = "1"
                        endText = "10"
                    }
                },
                testTags = listOf("range_preset_full_surah", "range_preset_first_ten")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RoomTextField(
                    value = startText,
                    onValueChange = { startText = it.filter(Char::isDigit) },
                    label = lString(R.string.audio_from_ayah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                RoomTextField(
                    value = endText,
                    onValueChange = { endText = it.filter(Char::isDigit) },
                    label = lString(R.string.audio_to_ayah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun reciteHideModeLabel(mode: HideMode, fadeLevel: Int): String = when (mode) {
    HideMode.SHOW_ALL -> lString(R.string.hide_mode_show_all)
    HideMode.HIDE_UPCOMING -> lString(R.string.hide_mode_upcoming)
    HideMode.HIDE_WHOLE_AYAH -> lString(R.string.hide_mode_whole_ayah)
    HideMode.FIRST_LETTER_ONLY -> lString(R.string.hide_mode_first_letter)
    HideMode.SMART_FADE -> "${lString(R.string.hide_mode_smart_fade)} · $fadeLevel/5"
    HideMode.TRANSITION_DRILL -> lString(R.string.hide_mode_transition_drill)
}
