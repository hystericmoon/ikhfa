@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AudioDownloadManager
import com.example.data.BatchAudioDownloadState
import com.example.data.ReaderPreferences
import com.example.data.ReciterGroup
import com.example.data.ReciterOption
import com.example.data.SurahInfo
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomDialog
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomProgress
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import kotlin.math.abs
import kotlin.math.roundToInt

private val SPEED_PRESETS = listOf(0.75f, 0.9f, 1.0f, 1.25f, 1.5f)
private val PAUSE_PRESETS = listOf(0f, 0.5f, 1.0f, 1.5f)

@Composable
internal fun AudioTab(
    visible: Boolean,
    preferences: ReaderPreferences,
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
    onQuerySurahStorage: suspend (ReciterOption, Int) -> Pair<Int, Long>,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPauseToRepeatFactorChange: (Float) -> Unit,
    hasWordTimings: (String) -> Boolean = { false }
) {
    val context = LocalContext.current
    val selectedReciter = preferences.selectedReciter
    var showReciters by rememberSaveable { mutableStateOf(false) }
    var showJuz by rememberSaveable { mutableStateOf(false) }
    var showSurahs by rememberSaveable { mutableStateOf(false) }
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

    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }
    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }

    val totalBytes = remember(downloadState.storageStats) { downloadState.storageStats.values.sumOf { it.totalBytes } }
    val selectedStat = downloadState.storageStats[selectedReciter]
    val storageSummary = if (preferences.audioDownloadWifiOnly) lString(R.string.audio_mgr_wifi_only) else ""
    val speedSummary = "${preferences.playbackSpeed}×"
    val pauseChosen = PAUSE_PRESETS.indexOfFirst { abs(preferences.pauseToRepeatFactor - it) < 0.05f }
    val pauseNames = listOf(lString(R.string.listen_pause_off), "0.5×", "1.0×", "1.5×")
    val pauseSummary = pauseNames.getOrElse(pauseChosen) { "${preferences.pauseToRepeatFactor}×" }

    SettingsList(visible) {
        item(key = "storage") {
            AccordionSettingsCard(
                title = lString(R.string.audio_mgr_total_storage, AudioDownloadManager.formatByteSize(totalBytes)),
                summary = storageSummary,
                expanded = expandedSection == "storage",
                onToggle = { toggleSection("storage") },
                headerTestTag = "settings_accordion_storage"
            ) {
                Note(lString(R.string.audio_mgr_isolated_note))
                RoomSwitchRow(
                    title = lString(R.string.audio_mgr_wifi_only),
                    supporting = lString(R.string.audio_mgr_wifi_only_desc),
                    checked = preferences.audioDownloadWifiOnly,
                    onCheckedChange = onWifiOnlyChange,
                    modifier = Modifier.testTag("audio_mgr_wifi_only_switch")
                )
            }
        }

        if (downloadState.isRunning || downloadState.errorMessage != null) {
            item(key = "active") {
                ActiveDownload(downloadState, onPauseDownload, onResumeDownload, onCancelDownload)
            }
        }

        item(key = "downloads") {
            AccordionSettingsCard(
                title = lString(R.string.settings_reciter_heading),
                summary = selectedReciter.displayName,
                expanded = expandedSection == "downloads",
                onToggle = { toggleSection("downloads") },
                headerTestTag = "settings_accordion_downloads",
                spacing = 10.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glass(GlassRole.BUTTON, 18.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { showReciters = true }
                        .testTag("settings_reciter_row")
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    RoomRow(
                        title = selectedReciter.displayName,
                        supporting = reciterSubtitle(selectedReciter, downloadState, hasWordTimings),
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = lString(R.string.settings_reciter_change_count, ReciterOption.entries.size),
                                    style = RoomType.Small.copy(fontWeight = FontWeight.SemiBold),
                                    color = roomColors().accent
                                )
                                Icon(RoomIcons.ChevronEnd, null, Modifier.size(20.dp), tint = roomColors().accent)
                            }
                        }
                    )
                }
                CardTitle(lString(R.string.audio_mgr_download_for, selectedReciter.displayName), Modifier.padding(top = 8.dp))
                RoomButton(
                    text = lString(R.string.audio_mgr_download_whole_quran),
                    onClick = { runWithNotifPrompt { onDownloadWholeQuran(selectedReciter) } },
                    modifier = Modifier.fillMaxWidth().testTag("audio_mgr_download_whole_quran_btn"),
                    icon = RoomIcons.Download,
                    enabled = !downloadState.isRunning
                )
                RoomButtonRow {
                    RoomButton(
                        text = lString(R.string.audio_mgr_download_by_juz),
                        onClick = { showJuz = true },
                        modifier = Modifier.testTag("audio_mgr_download_by_juz_btn"),
                        style = RoomButtonStyle.SECONDARY,
                        enabled = !downloadState.isRunning
                    )
                    RoomButton(
                        text = lString(R.string.audio_mgr_manage_by_surah),
                        onClick = { showSurahs = true },
                        modifier = Modifier.testTag("audio_mgr_manage_by_surah_btn"),
                        style = RoomButtonStyle.SECONDARY
                    )
                }
                if (selectedStat != null && selectedStat.totalBytes > 0L) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            lString(
                                R.string.audio_mgr_reciter_usage,
                                AudioDownloadManager.formatByteSize(selectedStat.totalBytes),
                                selectedStat.cachedAyahCount
                            ),
                            style = RoomType.Body,
                            color = roomColors().ink,
                            modifier = Modifier.weight(1f)
                        )
                        RoomIconButton(
                            RoomIcons.Delete,
                            lString(R.string.audio_mgr_clear_cache_cd, selectedReciter.displayName),
                            { pendingClearReciter = selectedReciter },
                            Modifier.testTag("clear_reciter_cache_${selectedReciter.id}")
                        )
                    }
                }
            }
        }

        item(key = "speed") {
            AccordionSettingsCard(
                title = lString(R.string.setting_playback_speed),
                summary = speedSummary,
                expanded = expandedSection == "speed",
                onToggle = { toggleSection("speed") },
                headerTestTag = "settings_accordion_speed"
            ) {
                Note(lString(R.string.setting_playback_speed_desc), Modifier.padding(bottom = 10.dp))
                ChoiceGrid(
                    options = SPEED_PRESETS.map { "$it×" },
                    selected = SPEED_PRESETS.indexOfFirst { abs(preferences.playbackSpeed - it) < 0.03f },
                    onSelect = { onPlaybackSpeedChange(SPEED_PRESETS[it]) },
                    testTags = SPEED_PRESETS.map { "speed_opt_$it" }
                )
            }
        }

        item(key = "gap") {
            AccordionSettingsCard(
                title = lString(R.string.setting_pause_to_repeat),
                summary = pauseSummary,
                expanded = expandedSection == "gap",
                onToggle = { toggleSection("gap") },
                headerTestTag = "settings_accordion_gap"
            ) {
                Note(lString(R.string.setting_pause_to_repeat_desc), Modifier.padding(bottom = 10.dp))
                val tags = PAUSE_PRESETS.map { "pause_opt_$it" }
                val choose: (Int) -> Unit = { onPauseToRepeatFactorChange(PAUSE_PRESETS[it]) }
                // Four in one row leave no room for "Off" beside its check.
                ChoiceGrid(pauseNames, pauseChosen, choose, tags, columns = 2)
                val meaning = listOf(
                    R.string.pause_gap_off_desc,
                    R.string.pause_gap_short_desc,
                    R.string.pause_gap_full_desc,
                    R.string.pause_gap_long_desc
                ).getOrNull(pauseChosen)
                if (meaning != null) StatusText(lString(meaning))
            }
        }
    }

    if (showReciters) {
        ReciterSheet(
            selected = selectedReciter,
            downloadState = downloadState,
            hasWordTimings = hasWordTimings,
            onSelect = {
                onSelectReciter(it)
                showReciters = false
            },
            onClear = { pendingClearReciter = it },
            onDismiss = { showReciters = false }
        )
    }

    if (showJuz) {
        JuzSheet(
            onPick = { juz ->
                showJuz = false
                runWithNotifPrompt { onDownloadJuz(selectedReciter, juz) }
            },
            onDismiss = { showJuz = false }
        )
    }

    if (showSurahs) {
        SurahAudioSheet(
            reciter = selectedReciter,
            surahs = surahs,
            downloadState = downloadState,
            onQuerySurahStorage = onQuerySurahStorage,
            onClear = { onClearSurahCache(selectedReciter, it) },
            onDownload = { surah ->
                showSurahs = false
                runWithNotifPrompt { onDownloadSurah(selectedReciter, surah.number, surah.ayahCount) }
            },
            onDismiss = { showSurahs = false }
        )
    }

    pendingClearReciter?.let { target ->
        val size = AudioDownloadManager.formatByteSize(downloadState.storageStats[target]?.totalBytes ?: 0L)
        RoomDialog(
            onDismiss = { pendingClearReciter = null },
            title = lString(R.string.audio_mgr_clear_confirm_title),
            text = lString(R.string.audio_mgr_clear_confirm_body, target.displayName, size),
            confirmLabel = lString(R.string.audio_mgr_clear_action),
            onConfirm = {
                onClearReciterCache(target)
                pendingClearReciter = null
            },
            destructive = true
        )
    }
}

/** Style, then what is stored for this reciter, if anything. */
private fun reciterUsage(reciter: ReciterOption, state: BatchAudioDownloadState): String {
    val stat = state.storageStats[reciter]
    return if (stat != null && stat.totalBytes > 0L) {
        "${reciter.styleLabel} · ${AudioDownloadManager.formatByteSize(stat.totalBytes)} (${stat.cachedAyahCount})"
    } else {
        reciter.styleLabel
    }
}

/** Includes the Imam's tenure line when available. */
@Composable
private fun reciterSubtitle(
    reciter: ReciterOption,
    state: BatchAudioDownloadState,
    hasWordTimings: (String) -> Boolean = { false }
): String {
    val usage = reciterUsage(reciter, state)
    val profile = reciter.imamProfileRes?.let { lString(it) }
    val base = if (profile != null) "$profile · $usage" else usage
    return if (hasWordTimings(reciter.id)) {
        "$base · ${lString(R.string.audio_reciter_word_sync_tag)}"
    } else {
        base
    }
}

@Composable
private fun ActiveDownload(
    state: BatchAudioDownloadState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit
) {
    GlassCard(Modifier.fillMaxWidth().testTag("audio_mgr_active_progress_card")) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CardTitle("${state.scopeLabel} · ${state.reciter?.displayName.orEmpty()}")
        val error = state.errorMessage
        StatusText(
            text = when {
                state.isWaitingForWifi -> lString(R.string.audio_mgr_waiting_wifi)
                error != null -> error
                state.isPaused -> lString(R.string.audio_mgr_paused_progress, state.completedAyat, state.totalAyat)
                else -> lString(R.string.audio_mgr_downloading_progress, state.completedAyat, state.totalAyat)
            },
            error = error != null && !state.isWaitingForWifi
        )
        val percent = (state.progressFraction * 100).roundToInt()
        RoomProgress(state.progressFraction, label = lString(R.string.settings_percent, percent))
        RoomButtonRow {
            RoomButton(
                text = lString(if (state.isPaused) R.string.audio_mgr_resume else R.string.audio_mgr_pause),
                onClick = { if (state.isPaused) onResume() else onPause() },
                modifier = Modifier.testTag("audio_mgr_pause_resume_btn"),
                icon = if (state.isPaused) RoomIcons.Play else RoomIcons.Pause
            )
            RoomButton(
                text = lString(R.string.audio_mgr_cancel),
                onClick = onCancel,
                modifier = Modifier.testTag("audio_mgr_cancel_btn"),
                style = RoomButtonStyle.SECONDARY,
                icon = RoomIcons.Close
            )
        }
      }
    }
}

@Composable
private fun ReciterSheet(
    selected: ReciterOption,
    downloadState: BatchAudioDownloadState,
    hasWordTimings: (String) -> Boolean = { false },
    onSelect: (ReciterOption) -> Unit,
    onClear: (ReciterOption) -> Unit,
    onDismiss: () -> Unit
) {
    val groups = remember {
        listOf(
            ReciterGroup.MASJIDIL_HARAM to R.string.reciter_group_masjidil_haram,
            ReciterGroup.MASJID_NABAWI to R.string.reciter_group_masjid_nabawi,
            ReciterGroup.OTHER to R.string.reciter_group_other
        ).map { (group, titleRes) ->
            Triple(group, titleRes, ReciterOption.entries.filter { it.group == group })
        }.filter { it.third.isNotEmpty() }
    }
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.audio_mgr_reciters_heading, ReciterOption.entries.size),
        scrollable = false
    ) {
        LazyColumn(Modifier.fillMaxWidth().testTag("settings_reciter_list")) {
            groups.forEach { (group, titleRes, reciters) ->
                item(key = "group_${group.name}") {
                    Text(
                        text = lString(titleRes),
                        style = RoomType.Small.copy(fontWeight = FontWeight.Bold),
                        color = roomColors().accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp)
                            .semantics { heading() }
                    )
                }
                items(reciters, key = { it.id }) { reciter ->
                    val hasCache = (downloadState.storageStats[reciter]?.totalBytes ?: 0L) > 0L
                    RadioRow(
                        title = reciter.displayName,
                        supporting = reciterSubtitle(reciter, downloadState, hasWordTimings),
                        selected = reciter == selected,
                        onSelect = { onSelect(reciter) },
                        testTag = "reciter_opt_${reciter.id}",
                        trailing = if (hasCache) {
                            {
                                RoomIconButton(
                                    RoomIcons.Delete,
                                    lString(R.string.audio_mgr_clear_cache_cd, reciter.displayName),
                                    { onClear(reciter) },
                                    Modifier.testTag("clear_reciter_cache_${reciter.id}")
                                )
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JuzSheet(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    RoomSheet(onDismiss = onDismiss, title = lString(R.string.audio_mgr_pick_juz_title)) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 5
        ) {
            (1..30).forEach { juz ->
                val label = lString(R.string.settings_juz_cd, juz)
                RoomButton(
                    text = "$juz",
                    onClick = { onPick(juz) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audio_mgr_juz_$juz")
                        .semantics { contentDescription = label },
                    style = RoomButtonStyle.SECONDARY
                )
            }
        }
    }
}

@Composable
private fun SurahAudioSheet(
    reciter: ReciterOption,
    surahs: List<SurahInfo>,
    downloadState: BatchAudioDownloadState,
    onQuerySurahStorage: suspend (ReciterOption, Int) -> Pair<Int, Long>,
    onClear: (Int) -> Unit,
    onDownload: (SurahInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var refreshTick by remember { mutableStateOf(0) }
    var pendingClear by remember { mutableStateOf<SurahInfo?>(null) }
    val filtered = remember(surahs, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) surahs else surahs.filter { s ->
            s.number.toString() == q ||
                s.transliteration.lowercase().contains(q) ||
                s.englishName.lowercase().contains(q)
        }
    }
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.audio_mgr_surah_dialog_title, reciter.displayName),
        scrollable = false
    ) {
        RoomTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.testTag("settings_surah_search"),
            placeholder = lString(R.string.search_placeholder),
            leadingIcon = RoomIcons.Search,
            onClear = { query = "" }
        )
        LazyColumn(Modifier.fillMaxWidth().heightIn(min = 240.dp).testTag("settings_surah_list")) {
            items(filtered, key = { it.number }) { surah ->
                var cached by remember(surah.number, reciter) { mutableStateOf(0 to 0L) }
                LaunchedEffect(surah.number, reciter, downloadState.storageStats, refreshTick) {
                    cached = onQuerySurahStorage(reciter, surah.number)
                }
                val complete = cached.first >= surah.ayahCount
                val state = if (cached.first > 0) {
                    val amount = "${cached.first}/${surah.ayahCount} · ${AudioDownloadManager.formatByteSize(cached.second)}"
                    if (complete) "$amount · ${lString(R.string.settings_downloaded)}" else amount
                } else {
                    lString(R.string.surah_ayah_count, surah.ayahCount)
                }
                RoomRow(
                    title = "${surah.number}. ${surah.transliteration}",
                    supporting = state,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (cached.first > 0) {
                                RoomIconButton(
                                    RoomIcons.Delete,
                                    lString(R.string.settings_clear_surah_cd, surah.transliteration),
                                    { pendingClear = surah },
                                    Modifier.testTag("clear_surah_cache_${surah.number}")
                                )
                            }
                            if (!complete) {
                                RoomIconButton(
                                    RoomIcons.Download,
                                    lString(R.string.settings_download_surah_cd, surah.transliteration),
                                    { onDownload(surah) },
                                    Modifier.testTag("download_surah_${surah.number}"),
                                    enabled = !downloadState.isRunning
                                )
                            }
                        }
                    }
                )
            }
        }
    }
    pendingClear?.let { surah ->
        RoomDialog(
            onDismiss = { pendingClear = null },
            title = lString(R.string.settings_clear_surah_title),
            text = lString(R.string.settings_clear_surah_body, surah.transliteration, reciter.displayName),
            confirmLabel = lString(R.string.audio_mgr_clear_action),
            onConfirm = {
                onClear(surah.number)
                refreshTick++
                pendingClear = null
            },
            destructive = true
        )
    }
}
