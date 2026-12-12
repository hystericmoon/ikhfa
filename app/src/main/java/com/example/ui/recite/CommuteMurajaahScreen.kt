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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.EveryAyahAudioPlayer
import com.example.data.HideMode
import com.example.data.MistakeFeedbackStyle
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.recognition.RecognitionErrorType
import com.example.recognition.RecognitionStatus
import com.example.ui.components.ExpressiveWavyCircularProgress
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.lString
import kotlin.math.sqrt

/**
 * Eyes-Closed Commute / Audio-Only Muraja'ah Mode:
 * - True OLED black ultra-calm canvas with giant touch zones so you never need to squint.
 * - Real Android Accelerometer Shake-to-Peek + automatic Qari Audio Whisper cue.
 * - Material 3 Expressive CircularWavyProgressIndicator + HorizontalFloatingToolbar.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    // Ensure Hands-Free Whisper & Hide Upcoming are active for Commute Mode
    LaunchedEffect(Unit) {
        if (!uiState.handsFreeWhisperMode) {
            viewModel.toggleHandsFreeWhisper()
        }
        if (uiState.hideMode == HideMode.SHOW_ALL) {
            viewModel.setHideMode(HideMode.HIDE_UPCOMING)
        }
    }

    // Keep screen awake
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

    // Respect user's mistake feedback style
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
            audioPlayer.playSingleAyahOnce(
                surah = target.expected.surah,
                ayah = target.expected.ayah,
                maxDurationMs = 2_800L
            )
        }
    }

    // Real Android SensorManager Accelerometer listener for Shake-to-Peek!
    // Uses rememberUpdatedState to avoid stale snapshot capture and guards effect when disabled.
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
            onDispose {
                sensorManager.unregisterListener(listener)
            }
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
    val progress = if (totalWords > 0 && snap != null) {
        snap.cursor.toFloat() / totalWords.toFloat()
    } else 0f
    val currentWord = snap?.words?.getOrNull(snap.cursor)
    val oledText = Color(0xFFF3EFE8)
    val oledMuted = Color(0xFFA8A39A)
    val oledCard = Color(0xFF101010)
    val oledAccent = Color(0xFF9CC3CE)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("commute_murajaah_root")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lString(R.string.commute_mode_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = oledText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val surahName = uiState.surah?.transliteration.orEmpty()
                    Text(
                        text = "$surahName · ${uiState.startAyah}–${uiState.endAyah}",
                        style = MaterialTheme.typography.labelMedium,
                        color = oledAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = oledCard,
                    border = BorderStroke(1.dp, Color(0xFF282828))
                ) {
                    Text(
                        text = "${snap?.accuracyPercent ?: 100}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = oledAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // ZONE 1: Giant Tap-or-Shake Peek & Audio Whisper Zone
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = oledCard,
                border = BorderStroke(1.dp, Color(0xFF262626)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .clickable(role = Role.Button, onClick = peekAndWhisper)
                    .testTag("commute_peek_zone")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (lastPeekedWord != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = QuranScriptFormatter.format(lastPeekedWord!!, preferences.scriptStyle),
                                fontFamily = arabicFontFamily,
                                fontSize = 36.sp,
                                color = oledText,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = oledMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (shakeToPeekEnabled) {
                                lString(R.string.commute_tap_or_shake_peek)
                            } else {
                                lString(R.string.commute_tap_to_peek)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = oledMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // ZONE 2: Massive Expressive Wavy Ring + Eyes-Closed Mic Control
            val isReciting = uiState.recognitionStatus is RecognitionStatus.Listening ||
                uiState.recognitionStatus is RecognitionStatus.Transcribing
            val micCd = if (isReciting) lString(R.string.recite_stop) else lString(R.string.recite_start)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(210.dp)
            ) {
                ExpressiveWavyCircularProgress(
                    progress = progress,
                    color = if (isReciting) oledAccent else Color(0xFF455A64),
                    trackColor = Color(0xFF1F2427),
                    modifier = Modifier.size(204.dp)
                )

                Surface(
                    shape = CircleShape,
                    color = if (isReciting) Color(0xFF7D2420) else Color(0xFF1B3A42),
                    border = BorderStroke(2.dp, if (isReciting) Color(0xFFF2B8B5) else oledAccent),
                    modifier = Modifier
                        .size(156.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            if (isReciting) {
                                viewModel.stopReciting()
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
                        .testTag("commute_mic_orb")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (isReciting) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = null,
                            tint = oledText,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isReciting) lString(R.string.recite_listening) else lString(R.string.recite_start),
                            style = MaterialTheme.typography.labelLarge,
                            color = oledText
                        )
                    }
                }
            }

            // Recognition error / permission banner on OLED surface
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
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color(0xFF2B1211),
                    border = BorderStroke(1.dp, Color(0xFFF2B8B5).copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commute_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFF2B8B5),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorStatus?.detail?.takeIf { it.isNotBlank() } ?: errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = oledText,
                            modifier = Modifier.weight(1f)
                        )
                        if (micPermissionDenied || errorStatus?.errorType == RecognitionErrorType.NO_MIC_PERMISSION) {
                            OutlinedButton(
                                onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                border = BorderStroke(1.dp, Color(0xFFF2B8B5)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = lString(R.string.action_grant_mic),
                                    color = Color(0xFFF2B8B5),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Progress caption & completion restart CTA
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (currentWord != null) {
                        lString(
                            R.string.commute_progress_caption,
                            currentWord.expected.ayah,
                            snap.cursor,
                            totalWords
                        )
                    } else {
                        lString(R.string.commute_complete_caption)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = oledMuted,
                    textAlign = TextAlign.Center
                )
                if (currentWord == null && totalWords > 0) {
                    OutlinedButton(
                        onClick = {
                            lastPeekedWord = null
                            viewModel.resetSession()
                        },
                        border = BorderStroke(1.dp, oledAccent),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("commute_practice_again_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = oledAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lString(R.string.summary_practice_again),
                            color = oledAccent
                        )
                    }
                }
            }

            // ZONE 3: Material 3 Expressive HorizontalFloatingToolbar
            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                    toolbarContainerColor = Color(0xFF191D20),
                    toolbarContentColor = oledText
                ),
                content = {
                    IconButton(
                        onClick = {
                            viewModel.stopReciting()
                            audioPlayer.stop()
                            onNavigateBack()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = lString(R.string.cd_navigate_back),
                            tint = oledText
                        )
                    }
                    IconButton(
                        onClick = { shakeToPeekEnabled = !shakeToPeekEnabled },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Vibration,
                            contentDescription = lString(R.string.commute_toggle_shake),
                            tint = if (shakeToPeekEnabled) oledAccent else oledMuted
                        )
                    }
                    IconButton(
                        onClick = peekAndWhisper,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = lString(R.string.cd_hands_free_whisper),
                            tint = oledAccent
                        )
                    }
                    IconButton(
                        onClick = {
                            lastPeekedWord = null
                            viewModel.resetSession()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = lString(R.string.recite_reset),
                            tint = oledText
                        )
                    }
                }
            )
        }
    }
}
