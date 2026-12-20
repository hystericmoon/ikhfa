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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AudioDownloadManager
import com.example.data.BatchAudioDownloadState
import com.example.data.ReciterOption
import com.example.data.SurahInfo
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.GlassInnerOrbButton
import com.example.ui.components.GlassPillButton
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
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
    val tokens = rememberGlassChromeTokens()
    var showJuzDialog by rememberSaveable { mutableStateOf(false) }
    var showSurahDialog by rememberSaveable { mutableStateOf(false) }
    var pendingClearReciter by remember { mutableStateOf<ReciterOption?>(null) }
    var pendingActionAfterNotif by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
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
            shape = SquircleShape(20.dp),
            color = tokens.pillFill,
            border = BorderStroke(0.9.dp, tokens.pillBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storage,
                    contentDescription = null,
                    tint = tokens.accentInk,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lString(
                            R.string.audio_mgr_total_storage,
                            AudioDownloadManager.formatByteSize(totalBytesAllReciters)
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.cardPrimaryInk
                    )
                    Text(
                        text = lString(R.string.audio_mgr_isolated_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.cardMutedInk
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
                    tint = tokens.accentInk,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = lString(R.string.audio_mgr_wifi_only),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = tokens.cardPrimaryInk
                    )
                    Text(
                        text = lString(R.string.audio_mgr_wifi_only_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.cardMutedInk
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
                shape = SquircleShape(20.dp),
                color = tokens.activeFill,
                border = BorderStroke(0.9.dp, tokens.activeBorder),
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
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.cardPrimaryInk,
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
                            tokens.cardMutedInk
                        }
                    )
                    ExpressiveWavyLinearProgress(
                        progress = downloadState.progressFraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                        color = tokens.accentInk,
                        trackColor = tokens.cardHairlineInk
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassPillButton(
                            text = if (downloadState.isPaused) {
                                lString(R.string.audio_mgr_resume)
                            } else {
                                lString(R.string.audio_mgr_pause)
                            },
                            leadingIcon = if (downloadState.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            selected = true,
                            onClick = {
                                if (downloadState.isPaused) onResumeDownload() else onPauseDownload()
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "audio_mgr_pause_resume_btn"
                        )
                        GlassPillButton(
                            text = lString(R.string.audio_mgr_cancel),
                            leadingIcon = Icons.Filled.Close,
                            onClick = onCancelDownload,
                            modifier = Modifier.weight(1f),
                            testTag = "audio_mgr_cancel_btn"
                        )
                    }
                }
            }
        }

        // Batch download buttons for the currently selected reciter
        Text(
            text = lString(R.string.audio_mgr_download_for, selectedReciter.displayName),
            style = MaterialTheme.typography.labelLarge,
            color = tokens.cardPrimaryInk
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassPillButton(
                text = lString(R.string.audio_mgr_download_whole_quran),
                leadingIcon = Icons.Outlined.CloudDownload,
                emphasized = true,
                enabled = !downloadState.isRunning,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                onClick = {
                    runWithNotifPrompt { onDownloadWholeQuran(selectedReciter) }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "audio_mgr_download_whole_quran_btn"
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GlassPillButton(
                    text = lString(R.string.audio_mgr_download_by_juz),
                    leadingIcon = Icons.Outlined.FolderZip,
                    selected = true,
                    enabled = !downloadState.isRunning,
                    onClick = { showJuzDialog = true },
                    modifier = Modifier.weight(1f),
                    testTag = "audio_mgr_download_by_juz_btn"
                )
                GlassPillButton(
                    text = lString(R.string.audio_mgr_manage_by_surah),
                    onClick = { showSurahDialog = true },
                    modifier = Modifier.weight(1f),
                    testTag = "audio_mgr_manage_by_surah_btn"
                )
            }
        }

        if (selectedStat != null && selectedStat.totalBytes > 0L) {
            Text(
                text = lString(
                    R.string.audio_mgr_reciter_usage,
                    AudioDownloadManager.formatByteSize(selectedStat.totalBytes),
                    selectedStat.cachedAyahCount
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.accentInk
            )
        }

        HorizontalDivider(color = tokens.cardHairlineInk)

        // All 12 verified EveryAyah reciters with per-reciter storage badge & 1-tap Clear Cache
        Text(
            text = lString(R.string.audio_mgr_reciters_heading, ReciterOption.entries.size),
            style = MaterialTheme.typography.labelLarge,
            color = tokens.cardMutedInk
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ReciterOption.entries.forEach { reciter ->
                val stat = downloadState.storageStats[reciter]
                val selected = reciter == selectedReciter
                val hasCache = (stat?.totalBytes ?: 0L) > 0L
                val usageText = if (hasCache && stat != null) {
                    "${reciter.styleLabel} · ${AudioDownloadManager.formatByteSize(stat.totalBytes)} (${stat.cachedAyahCount})"
                } else {
                    reciter.styleLabel
                }

                Surface(
                    shape = SquircleShape(18.dp),
                    color = if (selected) tokens.activeFill else tokens.pillFill,
                    border = BorderStroke(
                        width = if (selected) 1.2.dp else 0.8.dp,
                        color = if (selected) tokens.activeBorder else tokens.pillBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SquircleShape(18.dp))
                        .clickable(role = Role.RadioButton) { onSelectReciter(reciter) }
                        .testTag("reciter_opt_${reciter.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectReciter(reciter) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = tokens.accentInk,
                                unselectedColor = tokens.cardMutedInk
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reciter.displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = tokens.cardPrimaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = usageText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasCache) tokens.accentInk else tokens.cardMutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (hasCache) {
                            GlassInnerOrbButton(
                                icon = Icons.Outlined.DeleteOutline,
                                contentDescription = lString(R.string.audio_mgr_clear_cache_cd, reciter.displayName),
                                onClick = { pendingClearReciter = reciter },
                                orbSize = 36.dp,
                                iconSize = 18.dp,
                                testTag = "clear_reciter_cache_${reciter.id}"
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
            shape = SquircleShape(28.dp),
            title = { Text(lString(R.string.audio_mgr_clear_confirm_title)) },
            text = {
                Text(lString(R.string.audio_mgr_clear_confirm_body, target.displayName, sizeStr))
            },
            confirmButton = {
                GlassPillButton(
                    text = lString(R.string.audio_mgr_clear_action),
                    emphasized = true,
                    onClick = {
                        onClearReciterCache(target)
                        pendingClearReciter = null
                    }
                )
            },
            dismissButton = {
                GlassPillButton(
                    text = lString(R.string.action_close),
                    onClick = { pendingClearReciter = null }
                )
            }
        )
    }

    // Download by Juz (1..30) Picker Dialog
    if (showJuzDialog) {
        AlertDialog(
            onDismissRequest = { showJuzDialog = false },
            shape = SquircleShape(28.dp),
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
                            shape = SquircleShape(14.dp),
                            color = tokens.pillFill,
                            border = BorderStroke(0.9.dp, tokens.pillBorder),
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
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                GlassPillButton(
                    text = lString(R.string.action_close),
                    onClick = { showJuzDialog = false }
                )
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
            shape = SquircleShape(28.dp),
            title = { Text(lString(R.string.audio_mgr_surah_dialog_title, selectedReciter.displayName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(lString(R.string.search_placeholder)) },
                        singleLine = true,
                        shape = SquircleShape(18.dp),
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
                                    GlassInnerOrbButton(
                                        icon = Icons.Outlined.DeleteOutline,
                                        contentDescription = lString(R.string.audio_mgr_clear_action),
                                        onClick = {
                                            onClearSurahCache(selectedReciter, surah.number)
                                            refreshTick++
                                        },
                                        orbSize = 36.dp,
                                        iconSize = 18.dp
                                    )
                                }
                                if (cachedPair.first < surah.ayahCount) {
                                    GlassInnerOrbButton(
                                        icon = Icons.Outlined.CloudDownload,
                                        contentDescription = lString(R.string.cd_download_surah_audio),
                                        enabled = !downloadState.isRunning,
                                        onClick = {
                                            showSurahDialog = false
                                            runWithNotifPrompt {
                                                onDownloadSurah(selectedReciter, surah.number, surah.ayahCount)
                                            }
                                        },
                                        orbSize = 36.dp,
                                        iconSize = 18.dp
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                GlassPillButton(
                    text = lString(R.string.action_close),
                    onClick = { showSurahDialog = false }
                )
            }
        )
    }
}
