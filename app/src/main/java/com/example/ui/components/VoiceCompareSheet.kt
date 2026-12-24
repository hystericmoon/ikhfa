package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppLanguage
import com.example.data.Ayah
import com.example.data.EveryAyahAudioPlayer
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.VoiceCompareRecorder
import com.example.data.VoicePlaybackTarget
import com.example.recognition.TajweedCoachEngine
import com.example.recognition.TajweedCoachFeedback
import com.example.recognition.TajweedCoachResult
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors
import kotlinx.coroutines.launch

/**
 * Self-Recording, Reciter A/B Comparison Studio & On-Demand AI Tajweed Coach sheet.
 * Lets the user record their own ayah recitation with live waveform feedback,
 * compare back-to-back against their Qari, and request structured AI Tajweed coaching.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceCompareSheet(
    ayah: Ayah,
    surahLabel: String,
    audioPlayer: EveryAyahAudioPlayer,
    tajweedCoachEngine: TajweedCoachEngine,
    preferences: ReaderPreferences,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recorder = remember(context, audioPlayer) { VoiceCompareRecorder(context.applicationContext, audioPlayer) }
    val state by recorder.state.collectAsStateWithLifecycle()
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    var isCoaching by remember { mutableStateOf(false) }
    var coachFeedback by remember { mutableStateOf<TajweedCoachFeedback?>(null) }
    var coachError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(ayah.surah, ayah.ayah) {
        recorder.bindAyah(ayah.surah, ayah.ayah)
        coachFeedback = null
        coachError = null
        isCoaching = false
    }

    DisposableEffect(recorder) {
        onDispose { recorder.release() }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            coachFeedback = null
            coachError = null
            recorder.startRecording()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            recorder.stopAll()
            onDismiss()
        },
        sheetState = sheetState,
        shape = SquircleShape(28.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lString(R.string.voice_compare_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$surahLabel · ${ayah.surah}:${ayah.ayah} · ${preferences.selectedReciter.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = {
                        recorder.stopAll()
                        onDismiss()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            // Ayah Arabic text
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = rememberQuranDrawText(
                            QuranScriptFormatter.format(ayah.displayText, preferences.scriptStyle),
                            preferences.arabicFontOption,
                            preferences.scriptStyle
                        ),
                        fontFamily = arabicFontFamily,
                        fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(22f, 34f).sp,
                        lineHeight = (preferences.arabicFontSizeSp * 1.65f).coerceIn(36f, 58f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }

            // Live Waveform Visualizer Canvas
            val waveColor = if (state.isRecording) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            }
            val trackColor = MaterialTheme.colorScheme.outlineVariant
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        val bars = 36
                        val barWidth = (size.width / (bars * 1.6f)).coerceAtLeast(3f)
                        val gap = (size.width - bars * barWidth) / (bars - 1).coerceAtLeast(1)
                        val centerY = size.height / 2f
                        val history = state.amplitudeHistory
                        for (i in 0 until bars) {
                            val amp = history.getOrNull(i) ?: 0.12f
                            val barH = (amp * size.height).coerceIn(6f, size.height)
                            val x = i * (barWidth + gap)
                            drawRoundRect(
                                color = if (i < history.size) waveColor else trackColor.copy(alpha = 0.45f),
                                topLeft = Offset(x, centerY - barH / 2f),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }
                    }

                    val statusLabel = when {
                        state.isRecording -> lString(
                            R.string.voice_compare_recording_sec,
                            state.recordingDurationMs / 1000.0
                        )
                        state.playbackTarget == VoicePlaybackTarget.QARI ||
                            state.playbackTarget == VoicePlaybackTarget.AB_SEQUENCE_QARI ->
                            lString(R.string.voice_compare_playing_qari)
                        state.playbackTarget == VoicePlaybackTarget.MY_VOICE ||
                            state.playbackTarget == VoicePlaybackTarget.AB_SEQUENCE_USER ->
                            lString(R.string.voice_compare_playing_user)
                        state.hasRecording -> lString(R.string.voice_compare_ready)
                        else -> lString(R.string.voice_compare_prompt)
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Record / Stop Primary Expressive Button
            Button(
                onClick = {
                    if (state.isRecording) {
                        recorder.stopRecording()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            coachFeedback = null
                            coachError = null
                            recorder.startRecording()
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                colors = if (state.isRecording) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("voice_compare_record_btn")
            ) {
                Icon(
                    imageVector = if (state.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.isRecording) lString(R.string.voice_compare_stop_rec)
                    else lString(R.string.voice_compare_start_rec),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Material 3 Expressive Connected Toggle Group for instant A/B Playback
            ExpressiveConnectedToggleGroup(
                options = listOf(
                    ExpressiveToggleOption(
                        value = VoicePlaybackTarget.QARI,
                        label = lString(R.string.voice_compare_qari_btn),
                        icon = Icons.Filled.Headphones,
                        testTag = "voice_compare_qari_btn"
                    ),
                    ExpressiveToggleOption(
                        value = VoicePlaybackTarget.MY_VOICE,
                        label = lString(R.string.voice_compare_my_voice_btn),
                        icon = Icons.Filled.RecordVoiceOver,
                        testTag = "voice_compare_user_btn"
                    )
                ),
                selected = when (state.playbackTarget) {
                    VoicePlaybackTarget.QARI, VoicePlaybackTarget.AB_SEQUENCE_QARI -> VoicePlaybackTarget.QARI
                    VoicePlaybackTarget.MY_VOICE, VoicePlaybackTarget.AB_SEQUENCE_USER -> VoicePlaybackTarget.MY_VOICE
                    VoicePlaybackTarget.NONE -> VoicePlaybackTarget.NONE
                },
                onSelect = { target ->
                    if (!state.isRecording) {
                        when (target) {
                            VoicePlaybackTarget.QARI -> recorder.playQari()
                            VoicePlaybackTarget.MY_VOICE -> if (state.hasRecording) recorder.playMyVoice()
                            else -> Unit
                        }
                    }
                }
            )

            // Back-to-Back A -> B Comparison Button
            FilledTonalButton(
                onClick = {
                    if (state.playbackTarget != VoicePlaybackTarget.NONE) {
                        recorder.stopAll()
                    } else {
                        recorder.playABBackToBack()
                    }
                },
                enabled = !state.isRecording && state.hasRecording,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("voice_compare_ab_btn")
            ) {
                Icon(
                    imageVector = if (state.playbackTarget != VoicePlaybackTarget.NONE) {
                        Icons.Filled.Stop
                    } else {
                        Icons.Filled.CompareArrows
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.playbackTarget != VoicePlaybackTarget.NONE) {
                        lString(R.string.action_stop)
                    } else {
                        lString(R.string.voice_compare_ab_btn)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // On-Demand AI Tajweed & Pronunciation Coach
            OutlinedButton(
                onClick = {
                    val wavFile = recorder.getCurrentRecordingFile() ?: return@OutlinedButton
                    recorder.stopAll()
                    isCoaching = true
                    coachError = null
                    coachFeedback = null
                    val langCode = if (language == AppLanguage.INDONESIAN) "id" else "en"
                    coroutineScope.launch {
                        when (
                            val res = tajweedCoachEngine.evaluateRecitation(
                                audioWavFile = wavFile,
                                expectedArabicText = ayah.displayText,
                                surahNumber = ayah.surah,
                                ayahNumber = ayah.ayah,
                                languageCode = langCode
                            )
                        ) {
                            is TajweedCoachResult.Success -> {
                                coachFeedback = res.feedback
                            }
                            is TajweedCoachResult.Error -> {
                                coachError = res.message
                            }
                        }
                        isCoaching = false
                    }
                },
                enabled = !state.isRecording && state.hasRecording && !isCoaching,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("voice_compare_tajweed_coach_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = lString(R.string.tajweed_coach_check_btn),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isCoaching) {
                ExpressiveLoadingBox(
                    caption = lString(R.string.tajweed_coach_analyzing),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                )
            }

            coachError?.let { err ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            coachFeedback?.let { fb ->
                TajweedCoachFeedbackPanel(
                    feedback = fb,
                    arabicFontFamily = arabicFontFamily
                )
            }

            state.error?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun TajweedCoachFeedbackPanel(
    feedback: TajweedCoachFeedback,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily
) {
    val statusColors = recitationStatusColors
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajweed_coach_feedback_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = lString(R.string.tajweed_coach_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (feedback.overallScore >= 80) {
                        statusColors.correctContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = "${feedback.overallScore}/100",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (feedback.overallScore >= 80) {
                            statusColors.correctText
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (feedback.summary.isNotBlank()) {
                Text(
                    text = feedback.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (feedback.strengths.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = lString(R.string.tajweed_coach_strengths),
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColors.correctText
                    )
                    feedback.strengths.forEach { strength ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = statusColors.correctText,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = strength,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (feedback.tips.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lString(R.string.tajweed_coach_tips),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    feedback.tips.forEach { tip ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Lightbulb,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = tip.ruleCategory,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (tip.arabicWord.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = tip.arabicWord,
                                                fontFamily = arabicFontFamily,
                                                fontSize = 22.sp,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Normal,
                                                    letterSpacing = 0.sp,
                                                    localeList = LocaleList("ar")
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = tip.guidance,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
