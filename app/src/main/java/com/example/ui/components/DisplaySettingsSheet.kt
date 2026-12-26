package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.R
import com.example.align.TajweedRule
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.MushafDisplayStyle
import com.example.data.ReaderPreferences
import com.example.data.ReadingSurfacePreset
import com.example.data.ScriptStyle
import com.example.data.TranslationMeta
import com.example.ui.components.display.DisplayPreview
import com.example.ui.components.display.DisplayPreviewAyah
import com.example.ui.components.display.PageTab
import com.example.ui.components.display.TajweedTab
import com.example.ui.components.display.TextTab
import com.example.ui.components.display.TranslationTab
import com.example.ui.localization.lString
import com.example.ui.room.Room
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomScaffold
import com.example.ui.room.RoomTab
import com.example.ui.room.RoomTabs
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

/**
 * The Reading display room, shown over whichever screen asked. A live preview on the real reading
 * surface sits over four tabs of options. Every change applies at once.
 *
 * [previewAyat] is the last-read ayah (or 1:1-2); while it is empty a built-in sample is shown.
 */
@Composable
fun DisplaySettingsSheet(
    preferences: ReaderPreferences,
    availableTranslations: List<TranslationMeta> = emptyList(),
    onFontSizeChange: (Float) -> Unit,
    onArabicFontOptionChange: (ArabicFontOption) -> Unit,
    onScriptStyleChange: (ScriptStyle) -> Unit,
    onReadingSurfaceChange: (ReadingSurfacePreset) -> Unit,
    onMushafDisplayStyleChange: (MushafDisplayStyle) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onWordSpacingChange: (Float) -> Unit,
    onAyahNumberStyleChange: (AyahNumberStyle) -> Unit,
    onTajweedColorsChange: (Boolean) -> Unit,
    onTajweedRuleToggle: (TajweedRule, Boolean) -> Unit,
    onShowLatinTransliterationChange: (Boolean) -> Unit = {},
    onOpenTranslationSettings: (() -> Unit)? = null,
    onMutashabihatAlertsChange: (Boolean) -> Unit,
    onShowFootnotesChange: (Boolean) -> Unit = {},
    onKeepScreenOnChange: (Boolean) -> Unit,
    previewAyat: List<DisplayPreviewAyah> = emptyList(),
    onDismiss: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        // The dialog has its own window, so its status bar icons are set here.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val darkIcons = MaterialTheme.colorScheme.surfaceContainer.luminance() > 0.35f
        val view = LocalView.current
        SideEffect {
            if (window != null) WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkIcons
        }

        val tabs = listOf(
            RoomTab(lString(R.string.display_room_tab_text), "display_tab_font_script"),
            RoomTab(lString(R.string.display_room_tab_page), "display_tab_layout"),
            RoomTab(lString(R.string.display_room_tab_tajweed), "display_tab_tajweed"),
            RoomTab(lString(R.string.display_room_tab_translation), "display_tab_reading")
        )
        val title = lString(R.string.display_room_title)
        val configuration = LocalConfiguration.current
        // In landscape or with very large text the preview scrolls away with the options.
        val pinned = configuration.screenHeightDp > configuration.screenWidthDp && LocalDensity.current.fontScale < 1.8f

        RoomScaffold(
            room = Room.NEUTRAL,
            title = title,
            onBack = null,
            drawing = null,
            titleContent = {
                val colors = roomColors()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RoomIconButton(
                        RoomIcons.Close,
                        lString(R.string.action_close),
                        onDismiss,
                        Modifier.testTag("appearance_close_button")
                    )
                    Text(title, style = RoomType.BarTitle, color = colors.ink, modifier = Modifier.semantics { heading() })
                }
            }
        ) {
            val preview: @Composable (Modifier) -> Unit = { modifier ->
                DisplayPreview(preferences, previewAyat, modifier, scrolls = pinned)
            }
            val options: @Composable () -> Unit = {
                when (tab) {
                    0 -> TextTab(preferences, onFontSizeChange, onScriptStyleChange, onArabicFontOptionChange)
                    1 -> PageTab(
                        preferences,
                        onReadingSurfaceChange,
                        onMushafDisplayStyleChange,
                        onLineHeightChange,
                        onWordSpacingChange,
                        onAyahNumberStyleChange
                    )
                    2 -> TajweedTab(preferences, onTajweedColorsChange, onTajweedRuleToggle)
                    else -> TranslationTab(
                        preferences,
                        availableTranslations,
                        onOpenTranslationSettings,
                        onTranslationFontSizeChange,
                        onShowLatinTransliterationChange,
                        onShowFootnotesChange,
                        onMutashabihatAlertsChange,
                        onKeepScreenOnChange
                    )
                }
            }
            Column(Modifier.fillMaxSize()) {
                if (pinned) {
                    preview(
                        Modifier
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)
                            .heightIn(max = (configuration.screenHeightDp * 0.32f).dp)
                    )
                }
                RoomTabs(tabs, tab, { tab = it }, Modifier.fillMaxWidth())
                key(tab) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .testTag("display_options")
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // The page keeps its own 20dp sides, so its lines break as before.
                        if (!pinned) preview(Modifier.padding(horizontal = 4.dp))
                        options()
                    }
                }
            }
        }
    }
}
