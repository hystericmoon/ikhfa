package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.IkhfaAppGraph
import com.example.R
import com.example.audio.AcousticMirrorAnalyzer
import com.example.audio.VoiceContourAnalysis
import com.example.data.AppLanguage
import com.example.data.Ayah
import com.example.data.EveryAyahAudioPlayer
import com.example.data.QariAcousticContour
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.VoiceCompareRecorder
import com.example.data.VoicePlaybackTarget
import com.example.data.WordTimingSpan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.recognition.TajweedCoachEngine
import com.example.recognition.TajweedCoachFeedback
import com.example.recognition.TajweedCoachResult
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import kotlinx.coroutines.launch

/**
 * Self-recording, Reciter A/B comparison & on-demand AI Tajweed Coach sheet.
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
    val recorder = remember(context, audioPlayer) { VoiceCompareRecorder(context.applicationContext, audioPlayer) }
    val state by recorder.state.collectAsStateWithLifecycle()
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    var isCoaching by remember { mutableStateOf(false) }
    var coachFeedback by remember { mutableStateOf<TajweedCoachFeedback?>(null) }
    var coachError by remember { mutableStateOf<String?>(null) }
    var mirrorAnalysis by remember { mutableStateOf<VoiceContourAnalysis?>(null) }
    var qariTimings by remember { mutableStateOf<List<WordTimingSpan>?>(null) }
    var qariContour by remember { mutableStateOf<QariAcousticContour?>(null) }

    val appGraph = remember(context) { IkhfaAppGraph.get(context.applicationContext) }
    val reciterId = preferences.selectedReciter.id

    LaunchedEffect(ayah.surah, ayah.ayah, reciterId) {
        recorder.bindAyah(ayah.surah, ayah.ayah)
        coachFeedback = null
        coachError = null
        isCoaching = false
        mirrorAnalysis = null
        val loadedTimings = runCatching {
            if (appGraph.wordTimingRepository.loadReciter(reciterId)) {
                appGraph.wordTimingRepository.getAyahTimings(reciterId, ayah.surah, ayah.ayah)
            } else null
        }.getOrNull()
        val loadedContour = runCatching {
            appGraph.acousticContourRepository.getContour(reciterId, ayah.surah, ayah.ayah)
        }.getOrNull()
        qariTimings = loadedTimings
        qariContour = loadedContour
    }

    LaunchedEffect(state.isRecording, state.hasRecording, state.recordingDurationMs, qariTimings, qariContour) {
        if (!state.isRecording && state.hasRecording) {
            val wav = recorder.getCurrentRecordingFile()
            if (wav != null) {
                mirrorAnalysis = withContext(Dispatchers.Default) {
                    AcousticMirrorAnalyzer.analyzeWavFile(
                        wavFile = wav,
                        qariWordTimings = qariTimings,
                        qariContour = qariContour
                    )
                }
            }
        }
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

    RoomSheet(
        onDismiss = {
            recorder.stopAll()
            onDismiss()
        },
        title = lString(R.string.voice_compare_title),
        action = {
            RoomButton(
                text = if (state.isRecording) {
                    lString(R.string.voice_compare_stop_rec)
                } else {
                    lString(R.string.voice_compare_start_rec)
                },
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
                icon = if (state.isRecording) RoomIcons.Stop else RoomIcons.Mic,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_compare_record_btn")
            )
        }
    ) {
        val colors = roomColors()

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "$surahLabel · ${ayah.surah}:${ayah.ayah} · ${preferences.selectedReciter.displayName}",
                style = RoomType.Small,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Ayah Arabic text
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = rememberQuranDrawText(
                        QuranScriptFormatter.format(ayah.displayText, preferences.scriptStyle),
                        preferences.arabicFontOption
                    ),
                    fontFamily = arabicFontFamily,
                    fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(22f, 34f).sp,
                    lineHeight = (preferences.arabicFontSizeSp * 1.65f).coerceIn(36f, 58f).sp,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    style = RoomType.Body.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.lifted)
                        .padding(16.dp)
                )
            }

            // Live waveform canvas
            val waveColor = if (state.isRecording) colors.error else colors.accent
            val trackColor = colors.hairline
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.lifted)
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
                            color = if (i < history.size) waveColor else trackColor,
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
                    style = RoomType.Small,
                    color = colors.muted
                )
            }

            // Offline Visual Tajweed Mirror (user voice contour vs Qari timings / Colab pitch contour)
            mirrorAnalysis?.let { analysis ->
                VisualTajweedMirrorPanel(
                    analysis = analysis,
                    qariTimings = qariTimings,
                    qariContour = qariContour
                )
            }

            // Instant A / B playback choice
            val selectedTarget = when (state.playbackTarget) {
                VoicePlaybackTarget.QARI, VoicePlaybackTarget.AB_SEQUENCE_QARI -> 0
                VoicePlaybackTarget.MY_VOICE, VoicePlaybackTarget.AB_SEQUENCE_USER -> 1
                VoicePlaybackTarget.NONE -> -1
            }
            RoomChoice(
                options = listOf(
                    lString(R.string.voice_compare_qari_btn),
                    lString(R.string.voice_compare_my_voice_btn)
                ),
                selected = selectedTarget,
                onSelect = { index ->
                    if (!state.isRecording) {
                        when (index) {
                            0 -> recorder.playQari()
                            1 -> if (state.hasRecording) recorder.playMyVoice()
                        }
                    }
                },
                testTags = listOf("voice_compare_qari_btn", "voice_compare_user_btn")
            )

            // Back-to-back comparison + AI Tajweed Coach
            RoomButtonRow {
                RoomButton(
                    text = if (state.playbackTarget != VoicePlaybackTarget.NONE) {
                        lString(R.string.action_stop)
                    } else {
                        lString(R.string.voice_compare_ab_btn)
                    },
                    onClick = {
                        if (state.playbackTarget != VoicePlaybackTarget.NONE) {
                            recorder.stopAll()
                        } else {
                            recorder.playABBackToBack()
                        }
                    },
                    style = RoomButtonStyle.SECONDARY,
                    icon = if (state.playbackTarget != VoicePlaybackTarget.NONE) {
                        RoomIcons.Stop
                    } else {
                        RoomIcons.Repeat
                    },
                    enabled = !state.isRecording && state.hasRecording,
                    modifier = Modifier.testTag("voice_compare_ab_btn")
                )
                RoomButton(
                    text = lString(R.string.tajweed_coach_check_btn),
                    onClick = {
                        val wavFile = recorder.getCurrentRecordingFile() ?: return@RoomButton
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
                                is TajweedCoachResult.Success -> coachFeedback = res.feedback
                                is TajweedCoachResult.Error -> coachError = res.message
                            }
                            isCoaching = false
                        }
                    },
                    style = RoomButtonStyle.SECONDARY,
                    icon = RoomIcons.Voice,
                    loading = isCoaching,
                    enabled = !state.isRecording && state.hasRecording && !isCoaching,
                    modifier = Modifier.testTag("voice_compare_tajweed_coach_btn")
                )
            }

            if (isCoaching) {
                RoomLoading(label = lString(R.string.tajweed_coach_analyzing))
            }

            coachError?.let { err ->
                Text(
                    text = err,
                    style = RoomType.Small,
                    color = colors.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.lifted)
                        .border(1.dp, colors.error, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                )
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
                    style = RoomType.Small,
                    color = colors.error
                )
            }
        }
    }
}

@Composable
private fun TajweedCoachFeedbackPanel(
    feedback: TajweedCoachFeedback,
    arabicFontFamily: FontFamily
) {
    val colors = roomColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.lifted)
            .padding(16.dp)
            .testTag("tajweed_coach_feedback_panel"),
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
                    imageVector = RoomIcons.Voice,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = lString(R.string.tajweed_coach_title),
                    style = RoomType.RowTitle,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${feedback.overallScore}/100",
                style = RoomType.Button,
                color = colors.accent
            )
        }

        if (feedback.summary.isNotBlank()) {
            Text(
                text = feedback.summary,
                style = RoomType.Body,
                color = colors.ink
            )
        }

        if (feedback.strengths.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = lString(R.string.tajweed_coach_strengths),
                    style = RoomType.Button,
                    color = colors.ink
                )
                feedback.strengths.forEach { strength ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = RoomIcons.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = strength,
                            style = RoomType.Small,
                            color = colors.muted
                        )
                    }
                }
            }
        }

        if (feedback.tips.isNotEmpty()) {
            HorizontalDivider(color = colors.hairline)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = lString(R.string.tajweed_coach_tips),
                    style = RoomType.Button,
                    color = colors.ink
                )
                feedback.tips.forEach { tip ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.ground)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = RoomIcons.Info,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tip.ruleCategory,
                                    style = RoomType.Action,
                                    color = colors.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (tip.arabicWord.isNotBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = tip.arabicWord,
                                        fontFamily = arabicFontFamily,
                                        fontSize = 22.sp,
                                        style = RoomType.Body.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = colors.ink
                                    )
                                }
                            }
                        }
                        Text(
                            text = tip.guidance,
                            style = RoomType.Small,
                            color = colors.muted
                        )
                    }
                }
            }
        }
    }
}
