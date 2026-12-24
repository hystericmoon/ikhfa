package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.localization.lString
import com.example.ui.room.LocalRoomColors
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomProgress
import com.example.ui.room.RoomType
import com.example.ui.room.rememberReducedMotion
import com.example.ui.room.roomPaper
import com.example.update.AppUpdateUiState
import kotlin.math.roundToInt

/** Room left under the banner for the Home search button and the Reader's bottom bar. */
private val BottomBarClearance = 96.dp

/** Added for each step of text size: at large text those bars wrap and grow. */
private val BottomBarGrowth = 56.dp

/**
 * The in-app update bar: shown at the bottom while an update is available, downloading, ready to
 * install or installing. It can be closed in every state; the same actions stay in Settings.
 */
@Composable
fun AppUpdateBanner(
    state: AppUpdateUiState,
    dismissed: Boolean,
    onStartUpdate: () -> Unit,
    onCompleteUpdate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shouldShow = !dismissed && (
        state is AppUpdateUiState.UpdateAvailable ||
            state is AppUpdateUiState.Downloading ||
            state is AppUpdateUiState.DownloadedReadyToInstall ||
            state is AppUpdateUiState.Installing
        )
    val still = rememberReducedMotion()

    val clearance = BottomBarClearance +
        BottomBarGrowth * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
    AnimatedVisibility(
        visible = shouldShow,
        enter = if (still) EnterTransition.None else fadeIn() + slideInVertically { it / 2 },
        exit = if (still) ExitTransition.None else fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        val paper = roomPaper()
        val colors = paper.copy(ground = paper.lifted, button = paper.ground)
        val shape = RoundedCornerShape(28.dp)
        val title = when (state) {
            is AppUpdateUiState.UpdateAvailable -> {
                val base = lString(R.string.update_banner_available_title)
                state.availableVersionName?.let { "$base (v$it)" } ?: base
            }
            is AppUpdateUiState.Downloading ->
                lString(R.string.update_banner_downloading_title, (state.progressFraction * 100f).roundToInt())
            AppUpdateUiState.DownloadedReadyToInstall -> lString(R.string.update_banner_ready_title)
            AppUpdateUiState.Installing -> lString(R.string.update_banner_installing_title)
            else -> ""
        }
        val subtitle = when (state) {
            is AppUpdateUiState.UpdateAvailable -> lString(R.string.update_banner_available_desc)
            is AppUpdateUiState.Downloading -> lString(R.string.update_banner_downloading_desc)
            AppUpdateUiState.DownloadedReadyToInstall -> lString(R.string.update_banner_ready_desc)
            AppUpdateUiState.Installing -> lString(R.string.update_banner_installing_desc)
            else -> ""
        }
        CompositionLocalProvider(LocalRoomColors provides colors) {
            Column(
                Modifier
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = clearance)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.ground)
                    .border(1.5.dp, colors.outline, shape)
                    .testTag("in_app_update_banner")
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(top = 4.dp)
                            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Text(title, style = RoomType.Button, color = colors.ink)
                        Text(subtitle, style = RoomType.Small, color = colors.muted)
                    }
                    RoomIconButton(
                        RoomIcons.Close,
                        lString(R.string.action_close),
                        onDismiss,
                        Modifier.testTag("update_banner_dismiss_btn")
                    )
                }
                if (state is AppUpdateUiState.Downloading) {
                    RoomProgress(
                        state.progressFraction,
                        Modifier.padding(end = 8.dp),
                        label = lString(R.string.settings_percent, (state.progressFraction * 100f).roundToInt())
                    )
                }
                if (state is AppUpdateUiState.UpdateAvailable) {
                    RoomButton(
                        lString(R.string.update_action_download),
                        onStartUpdate,
                        Modifier.fillMaxWidth().padding(end = 8.dp).testTag("update_banner_start_btn")
                    )
                }
                if (state == AppUpdateUiState.DownloadedReadyToInstall) {
                    RoomButton(
                        lString(R.string.update_action_restart_install),
                        onCompleteUpdate,
                        Modifier.fillMaxWidth().padding(end = 8.dp).testTag("update_banner_install_btn")
                    )
                }
            }
        }
    }
}
