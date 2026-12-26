@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.ReaderPreferences
import com.example.data.TranslationKeys
import com.example.data.TranslationMeta
import com.example.data.TranslationUpdateResult
import com.example.ui.BackupOperationState
import com.example.ui.glass.GroupPlace
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomProgress
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.update.AppUpdateUiState
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val REMINDER_PRESETS = listOf(
    5 to 30,
    7 to 0,
    13 to 0,
    19 to 30,
    21 to 0
)

/** More choices than this and the list moves into a sheet. */
private const val INLINE_CHOICES = 6

@Composable
internal fun AppTab(
    visible: Boolean,
    preferences: ReaderPreferences,
    availableTranslations: List<TranslationMeta>,
    isCheckingUpdates: Boolean,
    lastUpdateResult: TranslationUpdateResult?,
    appUpdateState: AppUpdateUiState,
    backupState: BackupOperationState,
    reminderPermissionDenied: Boolean,
    onReminderToggle: (Boolean) -> Unit,
    onReminderTime: (Int, Int) -> Unit,
    onTranslationChange: (String) -> Unit,
    onAboutTranslation: (TranslationMeta) -> Unit,
    onCheckTranslationUpdates: () -> Unit,
    onAutoUpdateEnabledChange: (Boolean) -> Unit,
    onAutoUpdateWifiOnlyChange: (Boolean) -> Unit,
    onCheckAppUpdates: () -> Unit,
    onStartAppUpdate: () -> Unit,
    onCompleteAppUpdate: () -> Unit,
    onOpenPlayStore: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenAboutApp: () -> Unit
) {
    var showTranslations by rememberSaveable { mutableStateOf(false) }
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }
    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }
    val activeMeta = availableTranslations.firstOrNull { it.key == preferences.selectedTranslationKey }
    val translationSummary = activeMeta?.title ?: lString(R.string.translation_off)
    val reminderSummary = if (preferences.dailyReminderEnabled) {
        String.format(Locale.US, "%02d:%02d", preferences.dailyReminderHour, preferences.dailyReminderMinute)
    } else {
        lString(R.string.listen_pause_off)
    }
    val backupSummary = "${lString(R.string.backup_export_btn)} · ${lString(R.string.backup_import_btn)}"

    SettingsList(visible) {
        item(key = "translation") {
            AccordionSettingsCard(
                title = lString(R.string.translation_section_title),
                summary = translationSummary,
                expanded = expandedSection == "translation",
                onToggle = { toggleSection("translation") },
                headerTestTag = "settings_accordion_translation",
                spacing = 8.dp
            ) {
                if (availableTranslations.size + 1 > INLINE_CHOICES) {
                    RoomRow(
                        title = activeMeta?.title ?: lString(R.string.translation_off),
                        modifier = Modifier.testTag("settings_translation_row"),
                        supporting = activeMeta?.let { translationSource(it) },
                        onClick = { showTranslations = true },
                        trailing = { Icon(RoomIcons.ChevronEnd, null, Modifier.size(22.dp), tint = roomColors().ink) }
                    )
                } else {
                    TranslationChoices(preferences.selectedTranslationKey, availableTranslations, onTranslationChange)
                }
                if (activeMeta != null) {
                    RoomButton(
                        text = lString(R.string.translation_about_btn),
                        onClick = { onAboutTranslation(activeMeta) },
                        modifier = Modifier.fillMaxWidth().testTag("settings_about_translation_btn"),
                        style = RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.Info
                    )
                    RoomButton(
                        text = lString(
                            if (isCheckingUpdates) R.string.translation_checking_updates else R.string.translation_check_updates
                        ),
                        onClick = onCheckTranslationUpdates,
                        modifier = Modifier.fillMaxWidth().testTag("settings_check_updates_btn"),
                        style = RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.Repeat,
                        loading = isCheckingUpdates
                    )
                    if (lastUpdateResult != null) {
                        StatusText(
                            text = when (lastUpdateResult) {
                                is TranslationUpdateResult.UpToDate ->
                                    lString(R.string.translation_up_to_date, lastUpdateResult.version)
                                is TranslationUpdateResult.Updated ->
                                    lString(R.string.translation_updated, lastUpdateResult.oldVersion, lastUpdateResult.newVersion)
                                is TranslationUpdateResult.Failed ->
                                    lString(R.string.translation_update_failed, lastUpdateResult.reason)
                            },
                            error = lastUpdateResult is TranslationUpdateResult.Failed
                        )
                    }
                    Note(lString(R.string.translation_weekly_wifi_note))
                }
            }
        }

        item(key = "reminder") {
            AccordionSettingsCard(
                title = lString(R.string.setting_daily_reminder),
                summary = reminderSummary,
                expanded = expandedSection == "reminder",
                onToggle = { toggleSection("reminder") },
                headerTestTag = "settings_accordion_reminder"
            ) {
                RoomSwitchRow(
                    title = lString(R.string.settings_reminder_switch),
                    supporting = lString(
                        R.string.setting_daily_reminder_desc,
                        preferences.dailyReminderHour,
                        preferences.dailyReminderMinute
                    ),
                    checked = preferences.dailyReminderEnabled,
                    onCheckedChange = onReminderToggle,
                    modifier = Modifier.testTag("daily_reminder_switch")
                )
                if (reminderPermissionDenied) {
                    StatusText(lString(R.string.settings_reminder_permission_denied), error = true)
                }
                if (preferences.dailyReminderEnabled) {
                    Column(Modifier.padding(top = 10.dp)) {
                        ChoiceGrid(
                            options = REMINDER_PRESETS.map { (h, m) -> String.format(Locale.US, "%02d:%02d", h, m) },
                            selected = REMINDER_PRESETS.indexOfFirst { (h, m) ->
                                preferences.dailyReminderHour == h && preferences.dailyReminderMinute == m
                            },
                            onSelect = { onReminderTime(REMINDER_PRESETS[it].first, REMINDER_PRESETS[it].second) },
                            testTags = REMINDER_PRESETS.map { (h, m) -> "reminder_opt_${h}_$m" }
                        )
                    }
                }
            }
        }

        item(key = "updates") {
            Updates(
                preferences, appUpdateState,
                expanded = expandedSection == "updates",
                onToggle = { toggleSection("updates") },
                onAutoUpdateEnabledChange, onAutoUpdateWifiOnlyChange,
                onCheckAppUpdates, onStartAppUpdate, onCompleteAppUpdate, onOpenPlayStore
            )
        }

        item(key = "backup") {
            AccordionSettingsCard(
                title = lString(R.string.setting_backup_title),
                summary = backupSummary,
                expanded = expandedSection == "backup",
                onToggle = { toggleSection("backup") },
                headerTestTag = "settings_accordion_backup",
                spacing = 8.dp
            ) {
                Note(lString(R.string.setting_backup_desc))
                RoomButtonRow(Modifier.padding(top = 4.dp)) {
                    RoomButton(
                        text = lString(R.string.backup_export_btn),
                        onClick = onExport,
                        modifier = Modifier.testTag("settings_export_backup_btn"),
                        style = RoomButtonStyle.SECONDARY,
                        enabled = backupState !is BackupOperationState.Busy
                    )
                    RoomButton(
                        text = lString(R.string.backup_import_btn),
                        onClick = onImport,
                        modifier = Modifier.testTag("settings_import_backup_btn"),
                        style = RoomButtonStyle.SECONDARY,
                        enabled = backupState !is BackupOperationState.Busy
                    )
                }
                when (backupState) {
                    BackupOperationState.Idle -> Unit
                    BackupOperationState.Busy -> StatusText(lString(R.string.settings_backup_working))
                    is BackupOperationState.ExportSuccess -> StatusText(lString(R.string.backup_export_success))
                    is BackupOperationState.ImportSuccess -> StatusText(
                        lString(
                            R.string.backup_import_success,
                            backupState.result.memorizationCount,
                            backupState.result.sessionCount
                        )
                    )
                    is BackupOperationState.Failed ->
                        StatusText(lString(R.string.backup_failed, backupState.message), error = true)
                }
            }
        }

        item(key = "about") {
            RoomRow(
                title = lString(R.string.setting_about_app),
                modifier = Modifier.testTag("settings_about_app_btn"),
                onClick = onOpenAboutApp,
                trailing = { Icon(RoomIcons.ChevronEnd, null, Modifier.size(22.dp), tint = roomColors().ink) },
                place = GroupPlace.ONLY
            )
        }
    }

    if (showTranslations) {
        RoomSheet(onDismiss = { showTranslations = false }, title = lString(R.string.translation_section_title)) {
            TranslationChoices(preferences.selectedTranslationKey, availableTranslations) {
                onTranslationChange(it)
                showTranslations = false
            }
        }
    }
}

private fun translationSource(meta: TranslationMeta) = "${meta.publisher} · ${meta.source} · v${meta.version}"

@Composable
private fun TranslationChoices(selectedKey: String, translations: List<TranslationMeta>, onSelect: (String) -> Unit) {
    RadioColumn {
        RadioRow(
            title = lString(R.string.translation_off),
            selected = selectedKey.isBlank(),
            onSelect = { onSelect(TranslationKeys.OFF) },
            testTag = "translation_opt_off"
        )
        translations.forEach { meta ->
            RadioRow(
                title = meta.title,
                supporting = translationSource(meta),
                selected = selectedKey == meta.key,
                onSelect = { onSelect(meta.key) },
                testTag = "translation_opt_${meta.key}"
            )
        }
    }
}

@Composable
private fun Updates(
    preferences: ReaderPreferences,
    state: AppUpdateUiState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAutoUpdateEnabledChange: (Boolean) -> Unit,
    onAutoUpdateWifiOnlyChange: (Boolean) -> Unit,
    onCheck: () -> Unit,
    onStart: () -> Unit,
    onComplete: () -> Unit,
    onOpenStore: () -> Unit
) {
    AccordionSettingsCard(
        title = lString(R.string.setting_auto_update_title),
        summary = "v${BuildConfig.VERSION_NAME}",
        expanded = expanded,
        onToggle = onToggle,
        headerTestTag = "settings_accordion_updates",
        spacing = 8.dp
    ) {
        Text(
            lString(R.string.setting_app_version_info, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            style = RoomType.Button,
            color = roomColors().ink
        )
        Note(lString(R.string.setting_auto_update_desc))
        Column {
            RoomSwitchRow(
                title = lString(R.string.setting_auto_update_toggle),
                supporting = lString(R.string.setting_auto_update_toggle_desc),
                checked = preferences.autoUpdateEnabled,
                onCheckedChange = onAutoUpdateEnabledChange,
                modifier = Modifier.testTag("settings_auto_update_switch")
            )
            if (preferences.autoUpdateEnabled) {
                RoomSwitchRow(
                    title = lString(R.string.setting_auto_update_wifi_only),
                    supporting = lString(R.string.setting_auto_update_wifi_only_desc),
                    checked = preferences.autoUpdateWifiOnly,
                    onCheckedChange = onAutoUpdateWifiOnlyChange,
                    modifier = Modifier.testTag("settings_auto_update_wifi_switch")
                )
            }
        }
        if (preferences.lastAppUpdateCheckMillis > 0L) {
            val formatted = remember(preferences.lastAppUpdateCheckMillis) {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(preferences.lastAppUpdateCheckMillis))
            }
            Note(lString(R.string.setting_update_last_checked, formatted))
        }

        when (state) {
            AppUpdateUiState.Idle -> Unit
            AppUpdateUiState.Checking -> StatusText(lString(R.string.update_status_checking))
            is AppUpdateUiState.UpToDate -> StatusText(lString(R.string.update_status_up_to_date, state.versionName))
            is AppUpdateUiState.UpdateAvailable -> {
                val base = lString(R.string.update_status_available, state.availableVersionCode)
                StatusText(state.availableVersionName?.let { "v$it · $base" } ?: base)
            }
            is AppUpdateUiState.Downloading -> {
                val percent = (state.progressFraction * 100f).roundToInt()
                StatusText(lString(R.string.update_banner_downloading_title, percent))
                RoomProgress(state.progressFraction, label = lString(R.string.settings_percent, percent))
            }
            AppUpdateUiState.DownloadedReadyToInstall -> StatusText(lString(R.string.update_banner_ready_desc))
            AppUpdateUiState.Installing -> StatusText(lString(R.string.update_banner_installing_desc))
            is AppUpdateUiState.StoreUnavailable -> StatusText(lString(R.string.update_status_store_unavailable))
            is AppUpdateUiState.Error -> StatusText(lString(R.string.update_status_error, state.message), error = true)
        }

        val action: Triple<Int, String, () -> Unit>? = when (state) {
            is AppUpdateUiState.UpdateAvailable ->
                Triple(R.string.update_action_download, "settings_download_update_btn", onStart)
            AppUpdateUiState.DownloadedReadyToInstall ->
                Triple(R.string.update_action_restart_install, "settings_install_update_btn", onComplete)
            is AppUpdateUiState.StoreUnavailable ->
                Triple(R.string.update_action_open_store, "settings_open_play_store_btn", onOpenStore)
            else -> null
        }
        if (action != null) {
            RoomButton(lString(action.first), action.third, Modifier.fillMaxWidth().testTag(action.second))
        }
        RoomButton(
            text = lString(R.string.update_action_check_now),
            onClick = onCheck,
            modifier = Modifier.fillMaxWidth().testTag("settings_check_app_update_btn"),
            style = RoomButtonStyle.SECONDARY,
            enabled = state !is AppUpdateUiState.Checking &&
                state !is AppUpdateUiState.Downloading &&
                state !is AppUpdateUiState.Installing
        )
    }
}
