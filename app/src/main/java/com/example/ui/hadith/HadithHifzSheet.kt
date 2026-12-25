@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.hadith

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.align.AlignedWord
import com.example.align.ArabicNormalizer
import com.example.align.ExpectedWord
import com.example.align.RecitationAligner
import com.example.align.WordStatus
import com.example.data.HadithDetail
import com.example.data.ReaderPreferences
import com.example.recognition.RecognitionEngine
import com.example.recognition.RecognitionErrorType
import com.example.recognition.RecognitionStatus
import com.example.recognition.StatusAwareRecognitionEngine
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomProgress
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.roomColors
import com.example.ui.room.roomPaper

private enum class HadithHideStyle {
    SHOW, UPCOMING, FIRST_LETTER, ALL_HIDDEN
}

/**
 * Interactive Hide-and-Recite sheet for memorizing any Hadith's Arabic text
 * using Ikhfa's pure-Kotlin [RecitationAligner] + [RecognitionEngine].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HadithHifzSheet(
    hadith: HadithDetail,
    preferences: ReaderPreferences,
    recognitionEngineFactory: () -> RecognitionEngine,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    val expectedWords = remember(hadith.id) {
        hadith.arabicText
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .mapIndexed { idx, w ->
                ExpectedWord(
                    surah = 0,
                    ayah = 1,
                    wordIndexInAyah = idx,
                    globalIndex = idx,
                    displayWord = w,
                    matchWord = ArabicNormalizer.normalize(w)
                )
            }
    }

    val aligner = remember(hadith.id, preferences.alignerStrictness) {
        RecitationAligner(expectedWords, matchThreshold = preferences.alignerStrictness.matchThreshold)
    }
    var snapshot by remember(hadith.id) { mutableStateOf(aligner.snapshot()) }
    var hideStyle by remember { mutableStateOf(HadithHideStyle.UPCOMING) }
    var isReciting by remember { mutableStateOf(false) }
    var micPermissionDenied by remember { mutableStateOf(false) }
    var recognitionError by remember { mutableStateOf<RecognitionStatus.Error?>(null) }

    val engine = remember(hadith.id) { recognitionEngineFactory() }

    LaunchedEffect(engine) {
        engine.words.collect { recognized ->
            if (isReciting) {
                snapshot = aligner.processSpokenText(recognized.text)
                if (snapshot.isComplete) {
                    engine.stop()
                    isReciting = false
                }
            }
        }
    }

    LaunchedEffect(engine) {
        if (engine is StatusAwareRecognitionEngine) {
            engine.status.collect { status ->
                when (status) {
                    is RecognitionStatus.Error -> {
                        recognitionError = status
                        isReciting = false
                    }
                    is RecognitionStatus.Listening,
                    is RecognitionStatus.Transcribing -> {
                        recognitionError = null
                        isReciting = true
                    }
                    RecognitionStatus.Idle -> {
                        isReciting = false
                        snapshot = aligner.finish()
                    }
                }
            }
        }
    }

    DisposableEffect(engine) {
        onDispose {
            engine.stop()
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionDenied = !granted
        if (granted) {
            recognitionError = null
            isReciting = true
            engine.start()
        }
    }

    fun toggleRecite() {
        if (isReciting) {
            engine.stop()
            isReciting = false
            snapshot = aligner.finish()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                micPermissionDenied = false
                recognitionError = null
                isReciting = true
                engine.start()
            } else {
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val colors = roomPaper()
    RoomSheet(
        onDismiss = {
            engine.stop()
            onDismiss()
        },
        title = lString(R.string.hadith_hifz_title),
        action = {
            RoomButtonRow {
                RoomButton(
                    lString(if (isReciting) R.string.recite_stop else R.string.recite_start),
                    ::toggleRecite,
                    Modifier.testTag("hadith_hifz_mic_btn"),
                    icon = if (isReciting) RoomIcons.Stop else RoomIcons.Mic
                )
                RoomButton(
                    lString(R.string.recite_reset),
                    {
                        engine.stop()
                        isReciting = false
                        snapshot = aligner.reset()
                    },
                    Modifier.testTag("hadith_hifz_reset_btn"),
                    style = RoomButtonStyle.SECONDARY,
                    icon = RoomIcons.Repeat
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Two by two: four in a row would break the words.
            val labels = listOf(
                lString(R.string.hide_mode_show_all),
                lString(R.string.hide_mode_upcoming),
                lString(R.string.hide_mode_first_letter),
                lString(R.string.hide_mode_whole_ayah)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HadithHideStyle.entries.chunked(2).forEachIndexed { row, styles ->
                    RoomChoice(
                        labels.subList(row * 2, row * 2 + 2),
                        styles.indexOf(hideStyle),
                        { hideStyle = styles[it] }
                    )
                }
            }

            val progress = if (expectedWords.isEmpty()) 0f else snapshot.cursor.toFloat() / expectedWords.size
            val summary = lString(
                R.string.hadith_hifz_progress,
                snapshot.correctCount,
                expectedWords.size,
                snapshot.hintsUsed
            )
            RoomProgress(progress)
            Text(
                summary,
                style = RoomType.Small,
                color = colors.muted,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )

            if (micPermissionDenied || recognitionError != null) {
                val errMsg = when {
                    micPermissionDenied || recognitionError?.errorType == RecognitionErrorType.NO_MIC_PERMISSION ->
                        lString(R.string.error_no_mic_permission)
                    recognitionError?.errorType == RecognitionErrorType.NO_MICROPHONE ->
                        lString(R.string.error_no_microphone)
                    recognitionError?.errorType == RecognitionErrorType.NO_NETWORK ->
                        lString(R.string.error_no_network_recog)
                    recognitionError?.errorType == RecognitionErrorType.TIMEOUT ->
                        lString(R.string.error_recog_timeout)
                    else -> lString(R.string.error_recog_failed)
                }
                Row(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(RoomIcons.Info, null, Modifier.size(22.dp), tint = colors.error)
                    Text(
                        recognitionError?.detail?.takeIf { it.isNotBlank() } ?: errMsg,
                        style = RoomType.Body,
                        color = colors.error,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    snapshot.words.forEach { aligned ->
                        val idx = aligned.expected.globalIndex
                        val evaluatedOrPeeked = aligned.status != WordStatus.PENDING || aligned.peeked
                        val covered = !evaluatedOrPeeked && when (hideStyle) {
                            HadithHideStyle.SHOW, HadithHideStyle.FIRST_LETTER -> false
                            HadithHideStyle.UPCOMING -> idx >= snapshot.cursor
                            HadithHideStyle.ALL_HIDDEN -> true
                        }
                        val firstLetter = !evaluatedOrPeeked && hideStyle == HadithHideStyle.FIRST_LETTER
                        HifzWord(
                            aligned = aligned,
                            covered = covered,
                            firstLetter = firstLetter,
                            next = idx == snapshot.cursor,
                            fontFamily = arabicFontFamily,
                            fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(20f, 34f),
                            onPeek = { snapshot = aligner.peekWord(idx) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * One word, as the Recite screen shows it: covered by a rounded ink bar until said (its text never
 * reaches the screen or TalkBack), then plain, with a gem below a slip.
 */
@Composable
private fun HifzWord(
    aligned: AlignedWord,
    covered: Boolean,
    firstLetter: Boolean,
    next: Boolean,
    fontFamily: FontFamily,
    fontSize: Float,
    onPeek: () -> Unit
) {
    val colors = roomColors()
    val style = RoomType.Body.copy(
        fontFamily = fontFamily,
        fontSize = fontSize.sp,
        lineHeight = (fontSize * 1.75f).sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
        localeList = LocaleList("ar")
    )
    val word = aligned.expected.displayWord
    if (covered || firstLetter) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val width = remember(word, fontSize, fontFamily) {
            with(density) { measurer.measure(word, style, softWrap = false, maxLines = 1).size.width.toDp() }
                .coerceIn(52.dp, 180.dp)
        }
        val hidden = lString(R.string.recite_word_hidden_cd)
        Box(
            Modifier
                .defaultMinSize(minWidth = width, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onPeek)
                .testTag("hadith_hidden_word_${aligned.expected.globalIndex}")
                .clearAndSetSemantics {
                    contentDescription = hidden
                    role = Role.Button
                },
            contentAlignment = Alignment.Center
        ) {
            if (firstLetter) {
                Text(
                    ArabicNormalizer.firstBaseLetter(word) + "…",
                    style = style,
                    color = if (next) colors.onAccent else colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .defaultMinSize(minWidth = width)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (next) colors.accent else colors.lifted)
                        .padding(horizontal = 12.dp)
                )
            } else {
                Box(
                    Modifier
                        .width(width)
                        .height(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (next) colors.accent else colors.lifted)
                )
            }
        }
        return
    }
    val status = lString(
        when (aligned.status) {
            WordStatus.CORRECT -> R.string.recite_word_status_correct
            WordStatus.SKIPPED -> R.string.recite_word_status_skipped
            WordStatus.WRONG -> R.string.recite_word_status_wrong
            WordStatus.PENDING -> R.string.recite_word_status_pending
        }
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$word, $status" }
    ) {
        Text(word, style = style, color = colors.ink, modifier = Modifier.padding(horizontal = 2.dp))
        Canvas(Modifier.size(10.dp)) {
            when (aligned.status) {
                WordStatus.WRONG -> drawGem(colors.error, center, 8.dp.toPx())
                WordStatus.SKIPPED -> drawGem(colors.outline, center, 8.dp.toPx(), stroke = 1.6.dp.toPx())
                else -> Unit
            }
        }
    }
}
