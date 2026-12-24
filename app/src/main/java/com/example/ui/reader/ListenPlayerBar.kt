package com.example.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioPlaybackState
import com.example.ui.components.GlassInnerOrbButton
import com.example.ui.components.GlassPillButton
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.LocalPaperGlassBackdrop
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.localization.lString
import com.example.ui.theme.ReadingSurfaceColors
import dev.chrisbanes.haze.HazeState
import java.util.Locale

private val REPEAT_OPTIONS = listOf(1, 2, 3, 5, 10, 0) // 0 = infinite
private val SPEED_OPTIONS = listOf(0.75f, 0.85f, 1.0f, 1.15f, 1.25f, 1.5f)
private val PAUSE_REPEAT_OPTIONS = listOf(0f, 0.5f, 1.0f, 1.5f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListenPlayerBar(
    audioState: AudioPlaybackState,
    surahName: String,
    maxAyahInSurah: Int,
    onTogglePlayPause: () -> Unit,
    onPrevAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onStop: () -> Unit,
    onCycleRepeat: (Int) -> Unit,
    onToggleLoopRange: (Boolean) -> Unit,
    onCycleSpeed: (Float) -> Unit,
    onCyclePauseGap: (Float) -> Unit,
    onApplyRange: (startAyah: Int, endAyah: Int) -> Unit,
    surfaceColors: ReadingSurfaceColors? = null,
    backdrop: OpticalGlassBackdrop? = LocalPaperGlassBackdrop.current,
    hazeState: HazeState? = null
) {
    var showRangeDialog by rememberSaveable { mutableStateOf(false) }
    var isSettingsExpanded by rememberSaveable { mutableStateOf(false) }
    val tokens = rememberGlassChromeTokens()
    val tuner = LocalGlassTunerState.current
    val playerSpec = surfaceColors?.let { sc ->
        tuner?.toReaderChromeSpec(isDarkSurface = sc.isDark, chromeColor = sc.chromeBackground)
    }
    val primaryInk = surfaceColors?.primaryInk ?: tokens.cardPrimaryInk
    val mutedInk = surfaceColors?.secondaryInk ?: tokens.cardMutedInk
    val accentInk = surfaceColors?.ornamentAccent ?: tokens.accentInk

    val nextRepeat = {
        val idx = REPEAT_OPTIONS.indexOf(audioState.repeatPerAyah)
        REPEAT_OPTIONS[(idx + 1) % REPEAT_OPTIONS.size]
    }
    val nextSpeed = {
        val idx = SPEED_OPTIONS.indexOfFirst { kotlin.math.abs(it - audioState.playbackSpeed) < 0.04f }
        SPEED_OPTIONS[(idx + 1) % SPEED_OPTIONS.size]
    }
    val nextPauseGap = {
        val idx = PAUSE_REPEAT_OPTIONS.indexOfFirst { kotlin.math.abs(it - audioState.pauseToRepeatFactor) < 0.04f }
        PAUSE_REPEAT_OPTIONS[(idx + 1) % PAUSE_REPEAT_OPTIONS.size]
    }

    val repeatLabel = if (audioState.repeatPerAyah == 0) {
        lString(R.string.audio_repeat_inf)
    } else {
        "${audioState.repeatPerAyah}×"
    }
    val speedLabel = String.format(Locale.US, "%.2g×", audioState.playbackSpeed)
    val gapLabel = if (audioState.pauseToRepeatFactor <= 0f) {
        lString(R.string.audio_gap_off)
    } else {
        String.format(Locale.US, "%.1g×", audioState.pauseToRepeatFactor)
    }

    val handleCd = lString(
        if (isSettingsExpanded) R.string.cd_collapse_player_settings else R.string.cd_expand_player_settings
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        OpticalGlassSurface(
            shape = SquircleShape(28.dp),
            cornerRadius = 28.dp,
            preset = OpticalGlassPreset.CRYSTAL,
            accentTint = surfaceColors?.chromeBackground,
            backdrop = backdrop,
            hazeState = hazeState,
            specOverride = playerSpec,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .pointerInput(Unit) {
                    var dragDeltaY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragDeltaY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            dragDeltaY += dragAmount
                            if (dragDeltaY < -32f && !isSettingsExpanded) {
                                isSettingsExpanded = true
                                dragDeltaY = 0f
                            } else if (dragDeltaY > 32f && isSettingsExpanded) {
                                isSettingsExpanded = false
                                dragDeltaY = 0f
                            }
                        }
                    )
                }
                .testTag("listen_player_bar")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Drag handle — swipe up anywhere on pill or tap handle to reveal playback settings
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isSettingsExpanded = !isSettingsExpanded }
                        .semantics { contentDescription = handleCd }
                        .padding(vertical = 4.dp)
                        .testTag("listen_sheet_handle")
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .background(
                                color = mutedInk.copy(alpha = 0.42f),
                                shape = CircleShape
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    ) {
                        Text(
                            text = lString(
                                R.string.audio_now_playing,
                                surahName,
                                audioState.currentAyah ?: 1
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${audioState.reciter.displayName} · ${audioState.rangeStartAyah}–${audioState.rangeEndAyah}",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    GlassInnerOrbButton(
                        icon = Icons.Filled.SkipPrevious,
                        contentDescription = lString(R.string.cd_prev_ayah),
                        onClick = onPrevAyah,
                        orbSize = 36.dp,
                        iconSize = 18.dp
                    )

                    if (audioState.isLoading) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = accentInk,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        GlassInnerOrbButton(
                            icon = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (audioState.isPlaying) {
                                lString(R.string.cd_pause_audio)
                            } else {
                                lString(R.string.cd_play_audio)
                            },
                            onClick = onTogglePlayPause,
                            active = true,
                            orbSize = 42.dp,
                            iconSize = 20.dp,
                            testTag = "audio_play_pause_btn"
                        )
                    }

                    GlassInnerOrbButton(
                        icon = Icons.Filled.SkipNext,
                        contentDescription = lString(R.string.cd_next_ayah),
                        onClick = onNextAyah,
                        orbSize = 36.dp,
                        iconSize = 18.dp
                    )

                    GlassInnerOrbButton(
                        icon = Icons.Filled.Close,
                        contentDescription = lString(R.string.cd_stop_audio),
                        onClick = onStop,
                        orbSize = 36.dp,
                        iconSize = 18.dp,
                        testTag = "audio_stop_btn"
                    )
                }

                // Live Shadow-Recite "Pause to Repeat" countdown indicator
                if (audioState.isInShadowPause) {
                    val frac = (audioState.shadowPauseRemainingMs.toFloat() /
                        audioState.shadowPauseTotalMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = lString(
                                R.string.audio_shadow_pause_active,
                                (audioState.shadowPauseRemainingMs / 1000.0)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = accentInk
                        )
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = accentInk,
                            trackColor = tokens.pillFill,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                if (audioState.errorMessage != null) {
                    Text(
                        text = lString(R.string.audio_error_offline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                AnimatedVisibility(
                    visible = isSettingsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val compactChipPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp, end = 4.dp)
                    ) {
                        GlassPillButton(
                            text = "${lString(R.string.audio_repeat_label)}: $repeatLabel",
                            leadingIcon = Icons.Filled.RepeatOne,
                            selected = audioState.repeatPerAyah != 1,
                            contentPadding = compactChipPadding,
                            onClick = { onCycleRepeat(nextRepeat()) },
                            testTag = "audio_repeat_chip"
                        )

                        GlassPillButton(
                            text = lString(R.string.audio_loop_range),
                            leadingIcon = Icons.Filled.Repeat,
                            selected = audioState.loopRange,
                            contentPadding = compactChipPadding,
                            onClick = { onToggleLoopRange(!audioState.loopRange) },
                            testTag = "audio_loop_range_chip"
                        )

                        GlassPillButton(
                            text = speedLabel,
                            leadingIcon = Icons.Outlined.Speed,
                            selected = kotlin.math.abs(audioState.playbackSpeed - 1.0f) > 0.04f,
                            contentPadding = compactChipPadding,
                            onClick = { onCycleSpeed(nextSpeed()) },
                            testTag = "audio_speed_chip"
                        )

                        GlassPillButton(
                            text = "${lString(R.string.audio_pause_gap_label)}: $gapLabel",
                            leadingIcon = Icons.Outlined.HourglassTop,
                            selected = audioState.pauseToRepeatFactor > 0f,
                            contentPadding = compactChipPadding,
                            onClick = { onCyclePauseGap(nextPauseGap()) },
                            testTag = "audio_pause_gap_chip"
                        )

                        GlassPillButton(
                            text = "${audioState.rangeStartAyah}–${audioState.rangeEndAyah}",
                            leadingIcon = Icons.Outlined.Tune,
                            selected = false,
                            contentPadding = compactChipPadding,
                            onClick = { showRangeDialog = true },
                            testTag = "audio_range_picker_chip"
                        )
                    }
                }
            }
        }
    }

    if (showRangeDialog) {
        var fromText by rememberSaveable { mutableStateOf(audioState.rangeStartAyah.toString()) }
        var toText by rememberSaveable { mutableStateOf(audioState.rangeEndAyah.toString()) }

        AlertDialog(
            onDismissRequest = { showRangeDialog = false },
            shape = SquircleShape(28.dp),
            title = { Text(lString(R.string.audio_range_title)) },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = fromText,
                        onValueChange = { fromText = it.filter(Char::isDigit) },
                        label = { Text(lString(R.string.audio_from_ayah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = toText,
                        onValueChange = { toText = it.filter(Char::isDigit) },
                        label = { Text(lString(R.string.audio_to_ayah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            },
            confirmButton = {
                GlassPillButton(
                    text = lString(R.string.audio_apply_range),
                    emphasized = true,
                    onClick = {
                        val s = (fromText.toIntOrNull() ?: 1).coerceIn(1, maxAyahInSurah)
                        val e = (toText.toIntOrNull() ?: maxAyahInSurah).coerceIn(s, maxAyahInSurah)
                        showRangeDialog = false
                        onApplyRange(s, e)
                    }
                )
            },
            dismissButton = {
                GlassPillButton(
                    text = lString(R.string.action_close),
                    onClick = { showRangeDialog = false }
                )
            }
        )
    }
}
