package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AudioDownloadManager
import com.example.data.BatchAudioDownloadState
import com.example.data.ReciterOption
import com.example.data.SurahInfo
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.localization.lString

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioStorageManagerSection(
    selectedReciter: ReciterOption,
    wifiOnly: Boolean,
    downloadState: BatchAudioDownloadState,
    surahs: List<SurahInfo>,
    onSelectReciter: (ReciterOption) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onDownloadWholeQuran: (ReciterOption) -> Unit,
    onDownloadJuz: (ReciterOption, Int) -> Unit,
    onDownloadSurah: (ReciterOption, Int, Int) -> Unit,
    onPauseDownload: () -> Unit,
    onResumeDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onClearReciterCache: (ReciterOption) -> Unit,
    onClearSurahCache: (ReciterOption, Int) -> Unit,
    onQuerySurahStorage: suspend (ReciterOption, Int) -> Pair<Int, Long>
) {
    val context = LocalContext.current
    var showJuzDialog by rememberSaveable { mutableStateOf(false) }
    var showSurahDialog by rememberSaveable { mutableStateOf(false) }
    var pendingClearReciter by remember { mutableStateOf<ReciterOption?>(null) }
    var pendingActionAfterNotif by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Proceed regardless of notification permission so download still runs gracefully
        pendingActionAfterNotif?.invoke()
        pendingActionAfterNotif = null
    }

    val runWithNotifPrompt: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingActionAfterNotif = action
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val totalBytesAllReciters = remember(downloadState.storageStats) {
        downloadState.storageStats.values.sumOf { it.totalBytes }
    }
    val selectedStat = downloadState.storageStats[selectedReciter]

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header summary bar
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lString(
                            R.string.audio_mgr_total_storage,
                            AudioDownloadManager.formatByteSize(totalBytesAllReciters)
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lString(R.string.audio_mgr_isolated_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Wi-Fi only toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = lString(R.string.audio_mgr_wifi_only),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lString(R.string.audio_mgr_wifi_only_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = wifiOnly,
                onCheckedChange = onWifiOnlyChange,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("audio_mgr_wifi_only_switch")
            )
        }

        // Active batch download card
        if (downloadState.isRunning || downloadState.errorMessage != null) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audio_mgr_active_progress_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${downloadState.scopeLabel} · ${downloadState.reciter?.displayName.orEmpty()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val statusLine = when {
                        downloadState.isWaitingForWifi -> lString(R.string.audio_mgr_waiting_wifi)
                        downloadState.errorMessage != null -> downloadState.errorMessage
                        downloadState.isPaused -> lString(
                            R.string.audio_mgr_paused_progress,
                            downloadState.completedAyat,
                            downloadState.totalAyat
                        )
                        else -> lString(
                            R.string.audio_mgr_downloading_progress,
                            downloadState.completedAyat,
                            downloadState.totalAyat
                        )
                    }
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (downloadState.errorMessage != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    ExpressiveWavyLinearProgress(
                        progress = downloadState.progressFraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (downloadState.isPaused) onResumeDownload() else onPauseDownload()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("audio_mgr_pause_resume_btn")
                        ) {
                            Icon(
                                imageVector = if (downloadState.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (downloadState.isPaused) {
                                    lString(R.string.audio_mgr_resume)
                                } else {
                                    lString(R.string.audio_mgr_pause)
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = onCancelDownload,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("audio_mgr_cancel_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lString(R.string.audio_mgr_cancel))
                        }
                    }
                }
            }
        }

        // Batch download buttons for the currently selected reciter
        Text(
            text = lString(R.string.audio_mgr_download_for, selectedReciter.displayName),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    runWithNotifPrompt { onDownloadWholeQuran(selectedReciter) }
                },
                enabled = !downloadState.isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("audio_mgr_download_whole_quran_btn")
            ) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = lString(R.string.audio_mgr_download_whole_quran),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = { showJuzDialog = true },
                    enabled = !downloadState.isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("audio_mgr_download_by_juz_btn")
                ) {
                    Icon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lString(R.string.audio_mgr_download_by_juz),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { showSurahDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("audio_mgr_manage_by_surah_btn")
                ) {
                    Text(
                        text = lString(R.string.audio_mgr_manage_by_surah),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (selectedStat != null && selectedStat.totalBytes > 0L) {
            Text(
                text = lString(
                    R.string.audio_mgr_reciter_usage,
                    AudioDownloadManager.formatByteSize(selectedStat.totalBytes),
                    selectedStat.cachedAyahCount
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // All 12 verified EveryAyah reciters with per-reciter storage badge & 1-tap Clear Cache
        Text(
            text = lString(R.string.audio_mgr_reciters_heading, ReciterOption.entries.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ReciterOption.entries.forEach { reciter ->
                val stat = downloadState.storageStats[reciter]
                val selected = reciter == selectedReciter
                val hasCache = (stat?.totalBytes ?: 0L) > 0L
                val usageText = if (hasCache && stat != null) {
                    "${reciter.styleLabel} · ${AudioDownloadManager.formatByteSize(stat.totalBytes)} (${stat.cachedAyahCount})"
                } else {
                    reciter.styleLabel
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.RadioButton) { onSelectReciter(reciter) }
                        .padding(vertical = 4.dp)
                        .testTag("reciter_opt_${reciter.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelectReciter(reciter) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = reciter.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = usageText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasCache) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasCache) {
                        IconButton(
                            onClick = { pendingClearReciter = reciter },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_reciter_cache_${reciter.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = lString(R.string.audio_mgr_clear_cache_cd, reciter.displayName),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Confirm 1-tap clear reciter cache
    pendingClearReciter?.let { target ->
        val sizeStr = AudioDownloadManager.formatByteSize(downloadState.storageStats[target]?.totalBytes ?: 0L)
        AlertDialog(
            onDismissRequest = { pendingClearReciter = null },
            title = { Text(lString(R.string.audio_mgr_clear_confirm_title)) },
            text = {
                Text(lString(R.string.audio_mgr_clear_confirm_body, target.displayName, sizeStr))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearReciterCache(target)
                        pendingClearReciter = null
                    }
                ) {
                    Text(lString(R.string.audio_mgr_clear_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearReciter = null }) {
                    Text(lString(R.string.action_close))
                }
            }
        )
    }

    // Download by Juz (1..30) Picker Dialog
    if (showJuzDialog) {
        AlertDialog(
            onDismissRequest = { showJuzDialog = false },
            title = { Text(lString(R.string.audio_mgr_pick_juz_title)) },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items((1..30).toList(), key = { "juz_dl_$it" }) { juzNum ->
                        Surface(
                            onClick = {
                                showJuzDialog = false
                                runWithNotifPrompt { onDownloadJuz(selectedReciter, juzNum) }
                            },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("audio_mgr_juz_$juzNum")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$juzNum",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showJuzDialog = false }) {
                    Text(lString(R.string.action_close))
                }
            }
        )
    }

    // Manage / Download / Clear Cache per Surah Dialog
    if (showSurahDialog) {
        var query by rememberSaveable { mutableStateOf("") }
        var refreshTick by remember { mutableStateOf(0) }
        val filtered = remember(surahs, query) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) surahs else surahs.filter { s ->
                s.number.toString() == q ||
                    s.transliteration.lowercase().contains(q) ||
                    s.englishName.lowercase().contains(q)
            }
        }
        AlertDialog(
            onDismissRequest = { showSurahDialog = false },
            title = { Text(lString(R.string.audio_mgr_surah_dialog_title, selectedReciter.displayName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(lString(R.string.search_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { "surah_audio_${it.number}" }) { surah ->
                            var cachedPair by remember(surah.number, selectedReciter) {
                                mutableStateOf(0 to 0L)
                            }
                            LaunchedEffect(surah.number, selectedReciter, downloadState.storageStats, refreshTick) {
                                cachedPair = onQuerySurahStorage(selectedReciter, surah.number)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${surah.number}. ${surah.transliteration}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (cachedPair.first > 0) {
                                            "${cachedPair.first}/${surah.ayahCount} · ${AudioDownloadManager.formatByteSize(cachedPair.second)}"
                                        } else {
                                            lString(R.string.surah_ayah_count, surah.ayahCount)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cachedPair.first >= surah.ayahCount) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (cachedPair.first > 0) {
                                    IconButton(
                                        onClick = {
                                            onClearSurahCache(selectedReciter, surah.number)
                                            refreshTick++
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = lString(R.string.audio_mgr_clear_action),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (cachedPair.first < surah.ayahCount) {
                                    IconButton(
                                        onClick = {
                                            showSurahDialog = false
                                            runWithNotifPrompt {
                                                onDownloadSurah(selectedReciter, surah.number, surah.ayahCount)
                                            }
                                        },
                                        enabled = !downloadState.isRunning,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudDownload,
                                            contentDescription = lString(R.string.cd_download_surah_audio),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSurahDialog = false }) {
                    Text(lString(R.string.action_close))
                }
            }
        )
    }
}
