package com.example.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.example.data.ReadingSurfacePreset
import com.example.ui.theme.resolveReadingSurfaceColors
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.HourglassTop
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
import androidx.compose.runtime.remember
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
import com.example.ui.components.GlassPillButton
import com.example.ui.components.LocalPaperGlassBackdrop
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.SquircleShape
import com.example.ui.localization.lString
import com.example.ui.theme.ReadingSurfaceColors
import dev.chrisbanes.haze.HazeState
import java.util.Locale

private val REPEAT_OPTIONS = listOf(1, 2, 3, 5, 10, 0) // 0 = infinite
private val SPEED_OPTIONS = listOf(0.75f, 0.85f, 1.0f, 1.15f, 1.25f, 1.5f)
private val PAUSE_REPEAT_OPTIONS = listOf(0f, 0.5f, 1.0f, 1.5f)

/** Wash of a player disc button and of a switched-on chip over the bar. */
internal const val PLAYER_DISC_FILL_ALPHA = 0.06f
internal const val PLAYER_SELECTED_FILL_ALPHA = 0.14f

/** Error text on the bar follows the reading surface, which may not match the app theme. */
internal fun playerErrorColor(isDarkSurface: Boolean): Color =
    if (isDarkSurface) Color(0xFFFFB4AB) else Color(0xFF93000A)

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
    val colors = surfaceColors ?: resolveReadingSurfaceColors(ReadingSurfacePreset.APP_THEME)
    val primaryInk = colors.primaryInk
    val mutedInk = remember(colors) { readerBarSecondaryInk(colors) }
    val accentInk = colors.ornamentAccent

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
    val spokenRepeat = if (audioState.repeatPerAyah == 0) {
        lString(R.string.audio_repeat_endless)
    } else {
        repeatLabel
    }
    val speedLabel = if (audioState.playbackSpeed % 1f == 0f) {
        "${audioState.playbackSpeed.toInt()}×"
    } else {
        String.format(Locale.US, "%.2f", audioState.playbackSpeed).trimEnd('0') + "×"
    }
    val gapLabel = if (audioState.pauseToRepeatFactor <= 0f) {
        lString(R.string.audio_gap_off)
    } else {
        String.format(Locale.US, "%.1g×", audioState.pauseToRepeatFactor)
    }
    val settingsCd = lString(
        if (isSettingsExpanded) R.string.cd_collapse_player_settings else R.string.cd_expand_player_settings
    )
    // The shadow-recite gap is still playback: a tap pauses it.
    val showPause = audioState.isPlaying || audioState.isInShadowPause

    ReaderGlassBar(
        edge = ReaderBarEdge.BOTTOM,
        surfaceColors = colors,
        expanded = isSettingsExpanded,
        backdrop = backdrop,
        hazeState = hazeState,
        modifier = Modifier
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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp, end = 8.dp)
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
                IconButton(
                    onClick = { isSettingsExpanded = !isSettingsExpanded },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("listen_sheet_handle")
                ) {
                    Icon(
                        imageVector = if (isSettingsExpanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                        contentDescription = settingsCd,
                        tint = primaryInk
                    )
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("audio_stop_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = lString(R.string.cd_stop_audio),
                        tint = primaryInk
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerDisc(
                    description = "${lString(R.string.audio_repeat_label)}: $spokenRepeat",
                    colors = colors,
                    selected = audioState.repeatPerAyah != 1,
                    onClick = { onCycleRepeat(nextRepeat()) },
                    testTag = "audio_repeat_chip"
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Repeat,
                            contentDescription = null,
                            tint = primaryInk,
                            modifier = Modifier.size(if (audioState.repeatPerAyah == 1) 20.dp else 16.dp)
                        )
                        if (audioState.repeatPerAyah != 1) {
                            DiscValue(repeatLabel, primaryInk, 10.dp)
                        }
                    }
                }
                PlayerDisc(
                    description = lString(R.string.cd_prev_ayah),
                    colors = colors,
                    onClick = onPrevAyah,
                    testTag = "audio_prev_btn"
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = primaryInk)
                }
                if (audioState.isLoading) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = accentInk,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                } else {
                    PlayerDisc(
                        description = lString(
                            if (showPause) R.string.cd_pause_audio else R.string.cd_play_audio
                        ),
                        colors = colors,
                        primary = true,
                        onClick = onTogglePlayPause,
                        testTag = "audio_play_pause_btn"
                    ) {
                        Icon(
                            imageVector = if (showPause) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = colors.chromeBackground,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                PlayerDisc(
                    description = lString(R.string.cd_next_ayah),
                    colors = colors,
                    onClick = onNextAyah,
                    testTag = "audio_next_btn"
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = null, tint = primaryInk)
                }
                PlayerDisc(
                    description = "${lString(R.string.audio_speed_label)}: $speedLabel",
                    colors = colors,
                    selected = kotlin.math.abs(audioState.playbackSpeed - 1.0f) > 0.04f,
                    onClick = { onCycleSpeed(nextSpeed()) },
                    testTag = "audio_speed_chip"
                ) {
                    DiscValue(speedLabel, primaryInk, if (speedLabel.length > 3) 12.dp else 14.dp)
                }
            }

            // Live Shadow-Recite "Pause to Repeat" countdown indicator
            if (audioState.isInShadowPause) {
                val frac = (audioState.shadowPauseRemainingMs.toFloat() /
                    audioState.shadowPauseTotalMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = lString(
                            R.string.audio_shadow_pause_active,
                            (audioState.shadowPauseRemainingMs / 1000.0)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryInk
                    )
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = accentInk,
                        trackColor = colors.hairlineBorder,
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            if (audioState.errorMessage != null) {
                Text(
                    text = lString(R.string.audio_error_offline),
                    style = MaterialTheme.typography.bodySmall,
                    color = playerErrorColor(colors.isDark),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            AnimatedVisibility(
                visible = isSettingsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PlayerChip(
                        text = lString(R.string.audio_loop_range),
                        icon = Icons.Filled.Repeat,
                        colors = colors,
                        selected = audioState.loopRange,
                        onClick = { onToggleLoopRange(!audioState.loopRange) },
                        testTag = "audio_loop_range_chip"
                    )
                    PlayerChip(
                        text = "${lString(R.string.audio_pause_gap_label)}: $gapLabel",
                        icon = Icons.Outlined.HourglassTop,
                        colors = colors,
                        selected = audioState.pauseToRepeatFactor > 0f,
                        onClick = { onCyclePauseGap(nextPauseGap()) },
                        testTag = "audio_pause_gap_chip"
                    )
                    PlayerChip(
                        text = "${audioState.rangeStartAyah}–${audioState.rangeEndAyah}",
                        icon = Icons.Outlined.Tune,
                        colors = colors,
                        selected = false,
                        onClick = { showRangeDialog = true },
                        testTag = "audio_range_picker_chip"
                    )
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

/** A glass disc in a target of at least 48dp; [primary] is the solid accent play/pause. */
@Composable
private fun PlayerDisc(
    description: String,
    colors: ReadingSurfaceColors,
    onClick: () -> Unit,
    testTag: String,
    primary: Boolean = false,
    selected: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(if (primary) 52.dp else 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        val fill = when {
            primary -> colors.ornamentAccent
            selected -> colors.ornamentAccent.copy(alpha = PLAYER_SELECTED_FILL_ALPHA)
            else -> colors.primaryInk.copy(alpha = PLAYER_DISC_FILL_ALPHA)
        }
        val rim = if (selected) colors.ornamentAccent else readerRimColor(colors.isDark)
        Box(
            modifier = Modifier
                .size(if (primary) 52.dp else 40.dp)
                .background(fill, CircleShape)
                .border(1.dp, rim, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/** A value inside a fixed-size disc: sized in dp so large fonts cannot push it out of the circle. */
@Composable
private fun DiscValue(text: String, color: Color, size: Dp) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.Bold
        ),
        color = color,
        maxLines = 1
    )
}

@Composable
private fun PlayerChip(
    text: String,
    icon: ImageVector,
    colors: ReadingSurfaceColors,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .background(
                    if (selected) colors.ornamentAccent.copy(alpha = PLAYER_SELECTED_FILL_ALPHA) else Color.Transparent,
                    RoundedCornerShape(999.dp)
                )
                .border(
                    1.dp,
                    if (selected) colors.ornamentAccent else colors.hairlineBorder,
                    RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.ornamentAccent else colors.primaryInk,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = colors.primaryInk
            )
        }
    }
}
