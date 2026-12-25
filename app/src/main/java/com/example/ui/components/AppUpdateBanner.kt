package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.glass.GlassCard
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomType
import com.example.ui.room.rememberReducedMotion
import com.example.ui.room.roomColors
import com.example.update.AppUpdateUiState
import kotlin.math.roundToInt

/**
 * The app's screens with [banner] below them. The screens shrink by the banner's height, and what
 * the banner covers of the window insets (the navigation bar, part of the keyboard) is taken off
 * theirs, so nothing is padded twice.
 */
@Composable
fun UpdateBannerLayout(
    banner: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var covered by remember { mutableIntStateOf(0) }
    Column(modifier) {
        val below = with(LocalDensity.current) { covered.toDp() }
        Box(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(PaddingValues(bottom = below))) { content() }
        Box(Modifier.fillMaxWidth().onSizeChanged { covered = it.height }, contentAlignment = Alignment.TopCenter) { banner() }
    }
}

/**
 * The in-app update bar: one slim line at the bottom while an update is available, downloading,
 * ready to install or installing. It can be closed in every state; the same actions stay in Settings.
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

    AnimatedVisibility(
        visible = shouldShow,
        enter = if (still) EnterTransition.None else fadeIn() + expandVertically(),
        exit = if (still) ExitTransition.None else fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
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
        val progress = (state as? AppUpdateUiState.Downloading)?.progressFraction
        val large = LocalDensity.current.fontScale >= 1.3f
        GlassCard(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .testTag("in_app_update_banner"),
            radius = 24.dp,
            padding = PaddingValues(start = 20.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
        ) {
            val colors = roomColors()
            val words: @Composable (Modifier) -> Unit = { m ->
                Text(
                    title,
                    style = RoomType.Small.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    // Not while downloading: every percent would be read out.
                    modifier = if (progress != null) m else m.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            val close: @Composable () -> Unit = {
                RoomIconButton(
                    RoomIcons.Close,
                    lString(R.string.action_close),
                    onDismiss,
                    Modifier.testTag("update_banner_dismiss_btn")
                )
            }
            val action: @Composable () -> Unit = {
                if (state is AppUpdateUiState.UpdateAvailable) {
                    RoomButton(
                        lString(R.string.update_action_download),
                        onStartUpdate,
                        Modifier.testTag("update_banner_start_btn"),
                        RoomButtonStyle.TEXT
                    )
                }
                if (state == AppUpdateUiState.DownloadedReadyToInstall) {
                    RoomButton(
                        lString(R.string.update_action_restart_install),
                        onCompleteUpdate,
                        Modifier.testTag("update_banner_install_btn"),
                        RoomButtonStyle.TEXT
                    )
                }
            }
            // The thin line under the words; the words already say the percent.
            val line = if (progress == null) Modifier else Modifier.drawWithContent {
                drawContent()
                val thick = 3.dp.toPx()
                val width = size.width - 16.dp.toPx()
                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                val part = width * progress.coerceIn(0f, 1f)
                val top = size.height - thick - 2.dp.toPx()
                val round = CornerRadius(thick / 2)
                drawRoundRect(colors.outline, Offset(left, top), Size(width, thick), round, alpha = 0.35f)
                val from = if (layoutDirection == LayoutDirection.Rtl) left + width - part else left
                drawRoundRect(colors.accent, Offset(from, top), Size(part, thick), round)
            }
            if (large) {
                Column(Modifier.fillMaxWidth().then(line)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        words(Modifier.weight(1f).padding(vertical = 8.dp))
                        close()
                    }
                    Row(Modifier.align(Alignment.End)) { action() }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).then(line),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    words(Modifier.weight(1f))
                    action()
                    close()
                }
            }
        }
    }
}
