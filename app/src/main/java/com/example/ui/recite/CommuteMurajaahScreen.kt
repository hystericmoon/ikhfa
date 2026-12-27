package com.example.ui.recite

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HideMode
import com.example.data.MistakeFeedbackStyle
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.recognition.RecognitionErrorType
import com.example.recognition.RecognitionStatus
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.localization.lString
import com.example.ui.room.Room
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomMenu
import com.example.ui.room.RoomMenuItem
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomType
import com.example.ui.room.rememberReducedMotion
import com.example.ui.room.roomColors
import kotlin.math.sqrt

/**
 * Eyes-Closed Commute Mode:
 * Listens while you recite aloud and whispers the next word on tap or phone shake.
 * Full dark MEMORIZE-tone room, giant upper peek zone, 132dp start/stop button, zero raw hex.
 */
@Composable
fun CommuteMurajaahScreen(
    viewModel: ReciteViewModel,
    audioPlayer: EveryAyahAudioPlayer,
    preferences: ReaderPreferences,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    var shakeToPeekEnabled by rememberSaveable { mutableStateOf(true) }
    var micPermissionDenied by rememberSaveable { mutableStateOf(false) }
    var lastShakeMs by remember { mutableLongStateOf(0L) }
    var lastPeekedWord by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!uiState.handsFreeWhisperMode) {
            viewModel.toggleHandsFreeWhisper()
        }
        if (uiState.hideMode == HideMode.SHOW_ALL) {
            viewModel.setHideMode(HideMode.HIDE_UPCOMING)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if ((context as? Activity)?.isChangingConfigurations != true) {
            viewModel.stopReciting()
            viewModel.recordProgress()
        }
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.recordProgress() }
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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

    val peekAndWhisper: () -> Unit = {
        val snap = uiState.snapshot
        val target = snap?.words?.getOrNull(snap.cursor)
        if (target != null) {
            viewModel.peekWord(target.expected.globalIndex)
            lastPeekedWord = target.expected.displayWord
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.whisperWord(
                surah = target.expected.surah,
                ayah = target.expected.ayah,
                wordIndexInAyah = target.expected.wordIndexInAyah,
                fallbackMaxDurationMs = 2_800L
            )
        }
    }

    val currentPeekAndWhisper by rememberUpdatedState(peekAndWhisper)
    if (shakeToPeekEnabled) {
        DisposableEffect(context) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (sensorManager == null || accel == null) return@DisposableEffect onDispose {}

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val gx = event.values[0] / SensorManager.GRAVITY_EARTH
                    val gy = event.values[1] / SensorManager.GRAVITY_EARTH
                    val gz = event.values[2] / SensorManager.GRAVITY_EARTH
                    val gForce = sqrt(gx * gx + gy * gy + gz * gz)
                    val now = System.currentTimeMillis()
                    if (gForce > 2.35f && now - lastShakeMs > 1_400L) {
                        lastShakeMs = now
                        currentPeekAndWhisper()
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionDenied = !granted
        if (granted) viewModel.startReciting()
    }

    val snap = uiState.snapshot
    val totalWords = snap?.words?.size ?: 0
    val currentWord = snap?.words?.getOrNull(snap.cursor)
    val isReciting = uiState.recognitionStatus is RecognitionStatus.Listening ||
        uiState.recognitionStatus is RecognitionStatus.Transcribing
    val surahName = uiState.surah?.transliteration.orEmpty()
    val statusLine = if (surahName.isNotBlank()) {
        "$surahName ${uiState.startAyah}–${uiState.endAyah}"
    } else null

    RoomScaffold(
        room = Room.COMMUTE,
        title = lString(R.string.commute_title_short),
        status = statusLine,
        onBack = {
            viewModel.stopReciting()
            viewModel.recordProgress()
            audioPlayer.stop()
            onNavigateBack()
        },
        largeTitle = false,
        fullColor = true,
        actions = {
            RoomIconButton(
                icon = RoomIcons.Voice,
                contentDescription = lString(R.string.cd_hands_free_whisper),
                onClick = peekAndWhisper,
                modifier = Modifier.testTag("commute_whisper_btn")
            )
            RoomMenu(
                items = listOf(
                    RoomMenuItem(
                        label = lString(
                            if (shakeToPeekEnabled) R.string.commute_shake_menu_on
                            else R.string.commute_shake_menu_off
                        ),
                        icon = RoomIcons.Eye,
                        testTag = "commute_toggle_shake",
                        onClick = { shakeToPeekEnabled = !shakeToPeekEnabled }
                    ),
                    RoomMenuItem(
                        label = lString(R.string.recite_reset),
                        icon = RoomIcons.Repeat,
                        testTag = "commute_reset_btn",
                        onClick = {
                            lastPeekedWord = null
                            viewModel.resetSession()
                        }
                    )
                ),
                modifier = Modifier.testTag("commute_more_menu")
            )
        },
        modifier = Modifier.testTag("commute_murajaah_root")
    ) {
        val colors = roomColors()
        val reduced = rememberReducedMotion()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper area (at least half the height): ONE giant tap-or-shake peek zone
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.25f)
                    .glass(GlassRole.CARD, 32.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .clickable(role = Role.Button, onClick = peekAndWhisper)
                    .padding(24.dp)
                    .testTag("commute_peek_zone"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
                ) {
                    if (lastPeekedWord != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = rememberQuranDrawText(
                                    QuranScriptFormatter.format(lastPeekedWord!!, preferences.scriptStyle),
                                    preferences.arabicFontOption
                                ),
                                fontFamily = arabicFontFamily,
                                fontSize = 46.sp,
                                lineHeight = 64.sp,
                                color = colors.ink,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = RoomIcons.Eye,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = lString(
                                if (shakeToPeekEnabled) R.string.commute_peek_hint_shake
                                else R.string.commute_peek_hint_tap
                            ),
                            style = RoomType.Body,
                            color = colors.ink,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Error / mic permission banner when present
            val errorStatus = uiState.recognitionStatus as? RecognitionStatus.Error
            if (micPermissionDenied || errorStatus != null) {
                val errMsg = when {
                    micPermissionDenied || errorStatus?.errorType == RecognitionErrorType.NO_MIC_PERMISSION ->
                        lString(R.string.error_no_mic_permission)
                    errorStatus?.errorType == RecognitionErrorType.NO_MICROPHONE ->
                        lString(R.string.error_no_microphone)
                    errorStatus?.errorType == RecognitionErrorType.NO_NETWORK ->
                        lString(R.string.error_no_network_recog)
                    errorStatus?.errorType == RecognitionErrorType.TIMEOUT ->
                        lString(R.string.error_recog_timeout)
                    else -> lString(R.string.error_recog_failed)
                }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commute_error_banner"),
                    radius = 20.dp,
                    padding = PaddingValues(14.dp)
                ) {
                    val card = roomColors()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = errorStatus?.detail?.takeIf { it.isNotBlank() } ?: errMsg,
                            style = RoomType.Small,
                            color = card.ink
                        )
                        if (micPermissionDenied || errorStatus?.errorType == RecognitionErrorType.NO_MIC_PERMISSION) {
                            RoomButton(
                                text = lString(R.string.action_grant_mic),
                                onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                style = RoomButtonStyle.PRIMARY,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // One 132dp-high start/stop button with live audio level ring while listening
            val micLabel = if (isReciting) lString(R.string.recite_listening) else lString(R.string.recite_start)
            val micCd = if (isReciting) lString(R.string.recite_stop) else lString(R.string.recite_start)
            val liveRingScale = if (isReciting && !reduced) uiState.audioLevel.coerceIn(0.15f, 1f) else 0f
            val ringColor = colors.gold
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .drawBehind {
                        if (isReciting) {
                            val pad = (4.dp + 6.dp * liveRingScale).toPx()
                            val strokeW = 3.dp.toPx()
                            drawRoundRect(
                                color = ringColor,
                                topLeft = Offset(-pad, -pad),
                                size = Size(size.width + pad * 2, size.height + pad * 2),
                                cornerRadius = CornerRadius(36.dp.toPx(), 36.dp.toPx()),
                                style = Stroke(width = strokeW)
                            )
                        }
                    }
                    .clip(RoundedCornerShape(32.dp))
                    .background(if (isReciting) colors.error else colors.accent)
                    .clickable(role = Role.Button) {
                        if (isReciting) {
                            viewModel.stopAndRecord()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.startReciting()
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }
                    .semantics { contentDescription = micCd }
                    .testTag("commute_mic_orb"),
                contentAlignment = Alignment.Center
            ) {
                val contentInk = if (isReciting) colors.onError else colors.onAccent
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isReciting) RoomIcons.Stop else RoomIcons.Mic,
                        contentDescription = null,
                        tint = contentInk,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = micLabel,
                        style = RoomType.Heading,
                        color = contentInk
                    )
                }
            }

            // Progress caption & completion restart CTA (no previous/next)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = if (currentWord != null) {
                        lString(
                            R.string.commute_progress_plain,
                            currentWord.expected.ayah,
                            snap.cursor,
                            totalWords
                        )
                    } else {
                        lString(R.string.commute_complete_plain)
                    },
                    style = RoomType.Body,
                    color = colors.ink,
                    textAlign = TextAlign.Center
                )
                if (currentWord == null && totalWords > 0) {
                    RoomButton(
                        text = lString(R.string.summary_practice_again),
                        onClick = {
                            lastPeekedWord = null
                            viewModel.resetSession()
                        },
                        style = RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.Repeat,
                        modifier = Modifier.testTag("commute_practice_again_btn")
                    )
                }
            }
        }
    }
}
