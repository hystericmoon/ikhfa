package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.localization.lString
import com.example.update.AppUpdateUiState
import kotlin.math.roundToInt

/**
 * Material 3 Expressive in-app update banner shown unobtrusively when Google Play
 * has an update ready to download, currently downloading, or downloaded and ready to install.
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

    AnimatedVisibility(
        visible = shouldShow,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("in_app_update_banner")
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (state is AppUpdateUiState.DownloadedReadyToInstall) {
                            Icons.Outlined.Verified
                        } else {
                            Icons.Outlined.SystemUpdate
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        val title = when (state) {
                            is AppUpdateUiState.UpdateAvailable -> {
                                val base = lString(R.string.update_banner_available_title)
                                state.availableVersionName?.let { "$base (v$it)" } ?: base
                            }
                            is AppUpdateUiState.Downloading -> {
                                val pct = (state.progressFraction * 100f).roundToInt()
                                lString(R.string.update_banner_downloading_title, pct)
                            }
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
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }

                    when (state) {
                        is AppUpdateUiState.UpdateAvailable -> {
                            FilledTonalButton(
                                onClick = onStartUpdate,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("update_banner_start_btn")
                            ) {
                                Text(lString(R.string.update_action_download))
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("update_banner_dismiss_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = lString(R.string.action_close)
                                )
                            }
                        }
                        AppUpdateUiState.DownloadedReadyToInstall -> {
                            FilledTonalButton(
                                onClick = onCompleteUpdate,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("update_banner_install_btn")
                            ) {
                                Text(lString(R.string.update_action_restart_install))
                            }
                        }
                        else -> Spacer(modifier = Modifier.width(4.dp))
                    }
                }

                if (state is AppUpdateUiState.Downloading) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ExpressiveWavyLinearProgress(
                        progress = state.progressFraction,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
