package com.example.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioPlaybackState
import com.example.ui.components.LocalPaperGlassBackdrop
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomPlayButton
import com.example.ui.room.RoomProgress
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.theme.ReadingSurfaceColors
import dev.chrisbanes.haze.HazeState
import java.util.Locale

private val REPEAT_OPTIONS = listOf(1, 2, 3, 5, 10, 0) // 0 = infinite
private val SPEED_OPTIONS = listOf(0.75f, 0.85f, 1.0f, 1.15f, 1.25f, 1.5f)
private val PAUSE_REPEAT_OPTIONS = listOf(0f, 0.5f, 1.0f, 1.5f)

/** Kept for ReaderGlassContrastTest until Task 3 replaces the old reader chrome. */
internal const val PLAYER_DISC_FILL_ALPHA = 0.06f
internal const val PLAYER_SELECTED_FILL_ALPHA = 0.14f

/** Error text on the bar follows the reading surface, which may not match the app theme. */
internal fun playerErrorColor(isDarkSurface: Boolean): Color =
    if (isDarkSurface) Color(0xFFFFB4AB) else Color(0xFF93000A)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    @Suppress("UNUSED_PARAMETER") backdrop: OpticalGlassBackdrop? = LocalPaperGlassBackdrop.current,
    @Suppress("UNUSED_PARAMETER") hazeState: HazeState? = null
) {
    var showRangeSheet by rememberSaveable { mutableStateOf(false) }
    var isSettingsExpanded by rememberSaveable { mutableStateOf(false) }

    val room = roomColors()
    val customSurface = surfaceColors != null
    val barGround = surfaceColors?.chromeBackground ?: room.ground
    val buttonFill = surfaceColors?.chromeBackground ?: room.button
    val primaryInk = surfaceColors?.primaryInk ?: room.ink
    val mutedInk = remember(surfaceColors, room) {
        if (surfaceColors != null) readerBarSecondaryInk(surfaceColors) else room.muted
    }
    val accentFill = surfaceColors?.ornamentAccent ?: room.accent
    val onAccentInk = surfaceColors?.chromeBackground ?: room.onAccent
    val hairline = surfaceColors?.hairlineBorder ?: room.hairline
    val errorInk = surfaceColors?.let { playerErrorColor(it.isDark) } ?: room.error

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
    val showPause = audioState.isPlaying || audioState.isInShadowPause
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(barGround)
            .border(1.dp, hairline, shape)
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
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("listen_player_bar"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lString(
                        R.string.audio_now_playing,
                        surahName,
                        audioState.currentAyah ?: 1
                    ),
                    style = RoomType.Button,
                    color = primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${audioState.reciter.displayName} · ${audioState.rangeStartAyah}–${audioState.rangeEndAyah}",
                    style = RoomType.Small,
                    color = mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PlayerSquareButton(
                description = settingsCd,
                fill = buttonFill,
                ink = primaryInk,
                border = if (customSurface) hairline else null,
                onClick = { isSettingsExpanded = !isSettingsExpanded },
                testTag = "listen_sheet_handle"
            ) {
                Icon(
                    imageVector = RoomIcons.ChevronDown,
                    contentDescription = null,
                    tint = primaryInk,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = if (isSettingsExpanded) 0f else 180f }
                )
            }
            PlayerSquareButton(
                description = lString(R.string.cd_stop_audio),
                fill = buttonFill,
                ink = primaryInk,
                border = if (customSurface) hairline else null,
                onClick = onStop,
                testTag = "audio_stop_btn"
            ) {
                Icon(
                    imageVector = RoomIcons.Close,
                    contentDescription = null,
                    tint = primaryInk,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val repeatOn = audioState.repeatPerAyah != 1
            PlayerSquareButton(
                description = "${lString(R.string.audio_repeat_label)}: $spokenRepeat",
                fill = if (repeatOn) accentFill else buttonFill,
                ink = if (repeatOn) onAccentInk else primaryInk,
                border = if (!repeatOn && customSurface) hairline else null,
                onClick = { onCycleRepeat(nextRepeat()) },
                testTag = "audio_repeat_chip"
            ) {
                val tint = if (repeatOn) onAccentInk else primaryInk
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = RoomIcons.Repeat,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(if (repeatOn) 16.dp else 22.dp)
                    )
                    if (repeatOn) {
                        FixedValueText(repeatLabel, tint, 11.dp)
                    }
                }
            }

            PlayerSquareButton(
                description = lString(R.string.cd_prev_ayah),
                fill = buttonFill,
                ink = primaryInk,
                border = if (customSurface) hairline else null,
                onClick = onPrevAyah,
                testTag = "audio_prev_btn"
            ) {
                Icon(
                    imageVector = RoomIcons.Previous,
                    contentDescription = null,
                    tint = primaryInk,
                    modifier = Modifier.size(24.dp)
                )
            }

            val playPauseCd = lString(
                if (showPause) R.string.cd_pause_audio else R.string.cd_play_audio
            )
            if (customSurface) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(accentFill)
                        .clickable(enabled = !audioState.isLoading, role = Role.Button, onClick = onTogglePlayPause)
                        .semantics {
                            contentDescription = playPauseCd
                        }
                        .testTag("audio_play_pause_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (showPause) RoomIcons.Pause else RoomIcons.Play,
                        contentDescription = null,
                        tint = onAccentInk,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                RoomPlayButton(
                    playing = showPause,
                    onClick = onTogglePlayPause,
                    contentDescription = playPauseCd,
                    loading = audioState.isLoading,
                    modifier = Modifier.testTag("audio_play_pause_btn")
                )
            }

            PlayerSquareButton(
                description = lString(R.string.cd_next_ayah),
                fill = buttonFill,
                ink = primaryInk,
                border = if (customSurface) hairline else null,
                onClick = onNextAyah,
                testTag = "audio_next_btn"
            ) {
                Icon(
                    imageVector = RoomIcons.Next,
                    contentDescription = null,
                    tint = primaryInk,
                    modifier = Modifier.size(24.dp)
                )
            }

            val speedOn = kotlin.math.abs(audioState.playbackSpeed - 1.0f) > 0.04f
            PlayerSquareButton(
                description = "${lString(R.string.audio_speed_label)}: $speedLabel",
                fill = if (speedOn) accentFill else buttonFill,
                ink = if (speedOn) onAccentInk else primaryInk,
                border = if (!speedOn && customSurface) hairline else null,
                onClick = { onCycleSpeed(nextSpeed()) },
                testTag = "audio_speed_chip"
            ) {
                FixedValueText(
                    text = speedLabel,
                    color = if (speedOn) onAccentInk else primaryInk,
                    size = if (speedLabel.length > 3) 12.dp else 14.dp
                )
            }
        }

        if (audioState.isInShadowPause) {
            val frac = (audioState.shadowPauseRemainingMs.toFloat() /
                audioState.shadowPauseTotalMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = lString(
                        R.string.audio_shadow_pause_active,
                        (audioState.shadowPauseRemainingMs / 1000.0)
                    ),
                    style = RoomType.Small,
                    color = primaryInk
                )
                RoomProgress(progress = frac)
            }
        }

        if (audioState.errorMessage != null) {
            Text(
                text = lString(R.string.audio_error_offline),
                style = RoomType.Small,
                color = errorInk
            )
        }

        AnimatedVisibility(
            visible = isSettingsExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PlayerSettingChip(
                    text = lString(R.string.audio_loop_range),
                    icon = RoomIcons.Repeat,
                    selected = audioState.loopRange,
                    accentFill = accentFill,
                    onAccentInk = onAccentInk,
                    buttonFill = buttonFill,
                    ink = primaryInk,
                    border = if (customSurface) hairline else null,
                    onClick = { onToggleLoopRange(!audioState.loopRange) },
                    testTag = "audio_loop_range_chip"
                )
                PlayerSettingChip(
                    text = "${lString(R.string.audio_pause_gap_label)}: $gapLabel",
                    icon = RoomIcons.Listen,
                    selected = audioState.pauseToRepeatFactor > 0f,
                    accentFill = accentFill,
                    onAccentInk = onAccentInk,
                    buttonFill = buttonFill,
                    ink = primaryInk,
                    border = if (customSurface) hairline else null,
                    onClick = { onCyclePauseGap(nextPauseGap()) },
                    testTag = "audio_pause_gap_chip"
                )
                PlayerSettingChip(
                    text = "${audioState.rangeStartAyah}–${audioState.rangeEndAyah}",
                    icon = RoomIcons.Settings,
                    selected = false,
                    accentFill = accentFill,
                    onAccentInk = onAccentInk,
                    buttonFill = buttonFill,
                    ink = primaryInk,
                    border = if (customSurface) hairline else null,
                    onClick = { showRangeSheet = true },
                    testTag = "audio_range_picker_chip"
                )
            }
        }
    }

    if (showRangeSheet) {
        var fromText by rememberSaveable { mutableStateOf(audioState.rangeStartAyah.toString()) }
        var toText by rememberSaveable { mutableStateOf(audioState.rangeEndAyah.toString()) }

        RoomSheet(
            onDismiss = { showRangeSheet = false },
            title = lString(R.string.audio_range_title),
            action = {
                RoomButton(
                    text = lString(R.string.audio_apply_range),
                    onClick = {
                        val s = (fromText.toIntOrNull() ?: 1).coerceIn(1, maxAyahInSurah)
                        val e = (toText.toIntOrNull() ?: maxAyahInSurah).coerceIn(s, maxAyahInSurah)
                        showRangeSheet = false
                        onApplyRange(s, e)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                RoomTextField(
                    value = fromText,
                    onValueChange = { fromText = it.filter(Char::isDigit) },
                    label = lString(R.string.audio_from_ayah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                RoomTextField(
                    value = toText,
                    onValueChange = { toText = it.filter(Char::isDigit) },
                    label = lString(R.string.audio_to_ayah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PlayerSquareButton(
    description: String,
    fill: Color,
    @Suppress("UNUSED_PARAMETER") ink: Color,
    border: Color?,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(17.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(fill)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** A value inside a 48dp square button: sized in dp so large fonts never push it out. */
@Composable
private fun FixedValueText(text: String, color: Color, size: Dp) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(
        text = text,
        style = RoomType.Action.copy(
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.Bold
        ),
        color = color,
        maxLines = 1
    )
}

@Composable
private fun PlayerSettingChip(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    accentFill: Color,
    onAccentInk: Color,
    buttonFill: Color,
    ink: Color,
    border: Color?,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(17.dp)
    val fill = if (selected) accentFill else buttonFill
    val content = if (selected) onAccentInk else ink
    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(fill)
            .then(if (!selected && border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (selected) RoomIcons.Check else icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = RoomType.Action,
            color = content
        )
    }
}
