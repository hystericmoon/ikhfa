package com.example.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioPlaybackState
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.localization.lString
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
    onApplyRange: (startAyah: Int, endAyah: Int) -> Unit
) {
    var showRangeDialog by rememberSaveable { mutableStateOf(false) }
    var isSettingsExpanded by rememberSaveable { mutableStateOf(false) }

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

    val sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val handleCd = lString(
        if (isSettingsExpanded) R.string.cd_collapse_player_settings else R.string.cd_expand_player_settings
    )

    Surface(
        shape = sheetShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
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
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Drag handle — swipe up anywhere on sheet or tap handle to reveal playback settings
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f),
                            shape = CircleShape
                        )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lString(
                            R.string.audio_now_playing,
                            surahName,
                            audioState.currentAyah ?: 1
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${audioState.reciter.displayName} · ${audioState.rangeStartAyah}–${audioState.rangeEndAyah}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onPrevAyah,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = lString(R.string.cd_prev_ayah)
                    )
                }

                if (audioState.isLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .size(24.dp)
                    )
                } else {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("audio_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (audioState.isPlaying) {
                                lString(R.string.cd_pause_audio)
                            } else {
                                lString(R.string.cd_play_audio)
                            }
                        )
                    }
                }

                IconButton(
                    onClick = onNextAyah,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = lString(R.string.cd_next_ayah)
                    )
                }

                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("audio_stop_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = lString(R.string.cd_stop_audio)
                    )
                }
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
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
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
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        val chipColors = ikhfaFilterChipColors()
                        FilterChip(
                            selected = audioState.repeatPerAyah != 1,
                            onClick = { onCycleRepeat(nextRepeat()) },
                            label = { Text("${lString(R.string.audio_repeat_label)}: $repeatLabel") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.RepeatOne,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            modifier = Modifier.testTag("audio_repeat_chip")
                        )

                        FilterChip(
                            selected = audioState.loopRange,
                            onClick = { onToggleLoopRange(!audioState.loopRange) },
                            label = { Text(lString(R.string.audio_loop_range)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Repeat,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            modifier = Modifier.testTag("audio_loop_range_chip")
                        )

                        FilterChip(
                            selected = kotlin.math.abs(audioState.playbackSpeed - 1.0f) > 0.04f,
                            onClick = { onCycleSpeed(nextSpeed()) },
                            label = { Text(speedLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Speed,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            modifier = Modifier.testTag("audio_speed_chip")
                        )

                        FilterChip(
                            selected = audioState.pauseToRepeatFactor > 0f,
                            onClick = { onCyclePauseGap(nextPauseGap()) },
                            label = { Text("${lString(R.string.audio_pause_gap_label)}: $gapLabel") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.HourglassTop,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            modifier = Modifier.testTag("audio_pause_gap_chip")
                        )

                        FilterChip(
                            selected = false,
                            onClick = { showRangeDialog = true },
                            label = { Text("${audioState.rangeStartAyah}–${audioState.rangeEndAyah}") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            modifier = Modifier.testTag("audio_range_picker_chip")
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
                Button(
                    onClick = {
                        val s = (fromText.toIntOrNull() ?: 1).coerceIn(1, maxAyahInSurah)
                        val e = (toText.toIntOrNull() ?: maxAyahInSurah).coerceIn(s, maxAyahInSurah)
                        showRangeDialog = false
                        onApplyRange(s, e)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.audio_apply_range))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRangeDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }
        )
    }
}
