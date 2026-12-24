package com.example.ui.hadith

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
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
import com.example.ui.components.ExpressiveConnectedToggleGroup
import com.example.ui.components.ExpressiveToggleOption
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors

private enum class HadithHideStyle {
    SHOW, UPCOMING, FIRST_LETTER, ALL_HIDDEN
}

/**
 * Interactive Hide-and-Recite sheet for memorizing any Hadith's Arabic text
 * using Ikhfa's pure-Kotlin [RecitationAligner] + [RecognitionEngine].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HadithHifzSheet(
    hadith: HadithDetail,
    preferences: ReaderPreferences,
    recognitionEngineFactory: () -> RecognitionEngine,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val statusColors = recitationStatusColors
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

    ModalBottomSheet(
        onDismissRequest = {
            engine.stop()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lString(R.string.hadith_hifz_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        engine.stop()
                        onDismiss()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            // Expressive Connected Toggle Group for Hadith Hide Mode
            ExpressiveConnectedToggleGroup(
                options = listOf(
                    ExpressiveToggleOption(HadithHideStyle.SHOW, lString(R.string.hide_mode_show_all)),
                    ExpressiveToggleOption(HadithHideStyle.UPCOMING, lString(R.string.hide_mode_upcoming)),
                    ExpressiveToggleOption(HadithHideStyle.FIRST_LETTER, lString(R.string.hide_mode_first_letter)),
                    ExpressiveToggleOption(HadithHideStyle.ALL_HIDDEN, lString(R.string.hide_mode_whole_ayah))
                ),
                selected = hideStyle,
                onSelect = { hideStyle = it }
            )

            // Expressive Wavy Progress bar
            val progress = if (expectedWords.isEmpty()) 0f else {
                snapshot.cursor.toFloat() / expectedWords.size.toFloat()
            }
            ExpressiveWavyLinearProgress(
                progress = progress,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = lString(
                    R.string.hadith_hifz_progress,
                    snapshot.correctCount,
                    expectedWords.size,
                    snapshot.hintsUsed
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = recognitionError?.detail?.takeIf { it.isNotBlank() } ?: errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Interactive RTL Arabic Hadith words canvas
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        snapshot.words.forEach { aligned ->
                            val idx = aligned.expected.globalIndex
                            val evaluatedOrPeeked = aligned.status != WordStatus.PENDING || aligned.peeked
                            val isHidden = !evaluatedOrPeeked && when (hideStyle) {
                                HadithHideStyle.SHOW -> false
                                HadithHideStyle.UPCOMING -> idx >= snapshot.cursor
                                HadithHideStyle.FIRST_LETTER -> false
                                HadithHideStyle.ALL_HIDDEN -> true
                            }
                            val firstLetterOnly = !evaluatedOrPeeked && hideStyle == HadithHideStyle.FIRST_LETTER

                            val bg = when (aligned.status) {
                                WordStatus.CORRECT -> statusColors.correctContainer
                                WordStatus.SKIPPED -> statusColors.skippedContainer
                                WordStatus.WRONG -> statusColors.wrongContainer
                                WordStatus.PENDING -> if (isHidden || firstLetterOnly) {
                                    statusColors.hiddenPillContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            }
                            val fg = when (aligned.status) {
                                WordStatus.CORRECT -> statusColors.correctText
                                WordStatus.SKIPPED -> statusColors.skippedText
                                WordStatus.WRONG -> statusColors.wrongText
                                WordStatus.PENDING -> MaterialTheme.colorScheme.onSurface
                            }

                            val display = when {
                                isHidden -> "••••"
                                firstLetterOnly -> "${ArabicNormalizer.normalize(aligned.expected.displayWord).take(1).ifEmpty { aligned.expected.displayWord.take(1) }}…"
                                else -> aligned.expected.displayWord
                            }

                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = bg,
                                border = if (isHidden || firstLetterOnly) {
                                    BorderStroke(1.dp, statusColors.hiddenPillBorder)
                                } else null,
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable(enabled = isHidden || firstLetterOnly, role = Role.Button) {
                                        snapshot = aligner.peekWord(idx)
                                    }
                            ) {
                                Text(
                                    text = display,
                                    fontFamily = arabicFontFamily,
                                    fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(20f, 34f).sp,
                                    lineHeight = (preferences.arabicFontSizeSp * 1.5f).coerceIn(32f, 54f).sp,
                                    color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else fg,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        letterSpacing = 0.sp,
                                        localeList = LocaleList("ar")
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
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
                    },
                    colors = if (isReciting) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("hadith_hifz_mic_btn")
                ) {
                    Icon(
                        imageVector = if (isReciting) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isReciting) lString(R.string.recite_stop) else lString(R.string.recite_start),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        engine.stop()
                        isReciting = false
                        snapshot = aligner.reset()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.recite_reset),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
