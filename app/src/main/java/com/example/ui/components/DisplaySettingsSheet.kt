package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.align.TajweedRule
import com.example.data.ArabicFontOption
import com.example.data.AyahNumberStyle
import com.example.data.MushafDisplayStyle
import com.example.data.QuranScriptFormatter
import com.example.data.ReaderPreferences
import com.example.data.ReadingSurfacePreset
import com.example.data.ScriptStyle
import com.example.data.TranslationKeys
import com.example.data.TranslationMeta
import com.example.ui.localization.lString
import com.example.ui.reader.PrintedSurahHeaderBanner
import com.example.ui.reader.resolveMushafEditionPalette
import com.example.ui.theme.LocalTajweedColors
import com.example.ui.theme.ReadingSurfaceColors
import com.example.ui.theme.resolveReadingSurfaceColors
import kotlin.math.roundToInt

private enum class DisplaySettingsTab {
    FONT_AND_SCRIPT,
    LAYOUT_AND_SPACING,
    READING
}

private data class MushafEditionCardModel(
    val style: ScriptStyle,
    val titleRes: Int,
    val descRes: Int,
    val badgeRes: Int,
    val previewFont: ArabicFontOption,
    val previewSampleLine1: String,
    val previewSampleLine2: String
)

private val MUSHAF_EDITION_CARDS = listOf(
    MushafEditionCardModel(
        style = ScriptStyle.UTHMANI,
        titleRes = R.string.mushaf_edition_madani_1421_title,
        descRes = R.string.mushaf_edition_madani_1421_desc,
        badgeRes = R.string.script_badge_rasm_uthmani,
        previewFont = ArabicFontOption.KFGQPC_HAFS,
        previewSampleLine1 = "قُلْ هُوَ ٱللَّهُ أَحَدٌ ۝١ ٱللَّهُ ٱلصَّمَدُ ۝٢",
        previewSampleLine2 = "لَمْ يَلِدْ وَلَمْ يُولَدْ ۝٣ وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ ۝٤"
    ),
    MushafEditionCardModel(
        style = ScriptStyle.UTHMANI_REGULAR,
        titleRes = R.string.mushaf_edition_classic_1405_title,
        descRes = R.string.mushaf_edition_classic_1405_desc,
        badgeRes = R.string.script_badge_rasm_uthmani,
        previewFont = ArabicFontOption.KFGQPC_HAFS,
        previewSampleLine1 = "قُلْ هُوَ ٱللَّهُ أَحَدٌ ۝١ ٱللَّهُ ٱلصَّمَدُ ۝٢",
        previewSampleLine2 = "لَمْ يَلِدْ وَلَمْ يُولَدْ ۝٣ وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ ۝٤"
    ),
    MushafEditionCardModel(
        style = ScriptStyle.SHEMERLY,
        titleRes = R.string.mushaf_edition_shemerly_title,
        descRes = R.string.mushaf_edition_shemerly_desc,
        badgeRes = R.string.script_badge_rasm_uthmani,
        previewFont = ArabicFontOption.KFGQPC_HAFS,
        previewSampleLine1 = "قُلْ هُوَ ٱللَّهُ أَحَدٌ ۝١ ٱللَّهُ ٱلصَّمَدُ ۝٢",
        previewSampleLine2 = "لَمْ يَلِدْ وَلَمْ يُولَدْ ۝٣ وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ ۝٤"
    ),
    MushafEditionCardModel(
        style = ScriptStyle.INDO_PAK,
        titleRes = R.string.mushaf_edition_indopak_title,
        descRes = R.string.mushaf_edition_indopak_desc,
        badgeRes = R.string.script_badge_indopak,
        previewFont = ArabicFontOption.INDOPAK_NASTALIQ,
        previewSampleLine1 = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝١ اللَّهُ الصَّمَدُ ۝٢",
        previewSampleLine2 = "لَمْ يَلِدْ وَلَمْ يُولَدْ ۝٣ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ ۝٤"
    ),
    MushafEditionCardModel(
        style = ScriptStyle.LPMQ,
        titleRes = R.string.mushaf_edition_imlaei_iqro_title,
        descRes = R.string.mushaf_edition_imlaei_iqro_desc,
        badgeRes = R.string.script_badge_imlaei_iqro,
        previewFont = ArabicFontOption.NOTO_NASKH_ARABIC,
        previewSampleLine1 = "الْكِتَابُ · الصَّلَاةَ · آمَنُوا",
        previewSampleLine2 = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝١ اللَّهُ الصَّمَدُ ۝٢"
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onTranslationChange: (String) -> Unit = {},
    onMutashabihatAlertsChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val tajweedColors = LocalTajweedColors.current
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
    val surfaceColors = resolveReadingSurfaceColors(preferences.readingSurface)
    val editionPalette = remember(preferences.scriptStyle, surfaceColors) {
        resolveMushafEditionPalette(preferences.scriptStyle, surfaceColors)
    }
    val enabledRules = remember(
        preferences.tajweedMaddEnabled,
        preferences.tajweedGhunnahEnabled,
        preferences.tajweedQalqalahEnabled,
        preferences.tajweedIkhfaEnabled,
        preferences.tajweedIdghamEnabled
    ) {
        enabledTajweedRules(preferences)
    }

    var activeTab by rememberSaveable { mutableStateOf(DisplaySettingsTab.FONT_AND_SCRIPT) }
    val bodyScrollState = rememberScrollState()
    LaunchedEffect(activeTab) {
        bodyScrollState.scrollTo(0)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("appearance_nav_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = lString(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    title = {
                        Text(
                            text = lString(R.string.sheet_appearance_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("appearance_close_button")
                        ) {
                            Text(
                                text = lString(R.string.action_done),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    // Pinned Live Quran Preview Card
                    val rawSample = lString(R.string.setting_font_sample)
                    val previewWords = remember(rawSample, preferences.scriptStyle) {
                        rawSample
                            .trim()
                            .split(" ")
                            .filter { it.isNotBlank() }
                            .map { w -> QuranScriptFormatter.formatWord(w, preferences.scriptStyle) }
                    }
                    val ayahMarkerText = remember(preferences.ayahNumberStyle) {
                        formatArabicAyahMarker(1, preferences.ayahNumberStyle)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = surfaceColors.pageBackground,
                        border = BorderStroke(1.25.dp, editionPalette.borderPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .testTag("display_sticky_live_preview")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(
                                        space = preferences.wordSpacingDp.dp,
                                        alignment = Alignment.CenterHorizontally
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    previewWords.forEachIndexed { idx, wordText ->
                                        val styledWord = remember(
                                            wordText,
                                            preferences.tajweedColorsEnabled,
                                            enabledRules,
                                            tajweedColors
                                        ) {
                                            buildTajweedAnnotatedString(
                                                text = wordText,
                                                enabled = preferences.tajweedColorsEnabled,
                                                colors = tajweedColors,
                                                enabledRules = enabledRules
                                            )
                                        }
                                        if (idx == previewWords.lastIndex) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = styledWord,
                                                    fontFamily = arabicFontFamily,
                                                    fontSize = preferences.arabicFontSizeSp.coerceAtMost(32f).sp,
                                                    lineHeight = (preferences.arabicFontSizeSp.coerceAtMost(32f) * preferences.arabicLineHeightMultiplier).sp,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontWeight = FontWeight.Normal,
                                                        letterSpacing = 0.sp,
                                                        localeList = LocaleList("ar")
                                                    ),
                                                    color = surfaceColors.primaryInk
                                                )
                                                Text(
                                                    text = ayahMarkerText,
                                                    fontFamily = arabicFontFamily,
                                                    fontSize = (preferences.arabicFontSizeSp.coerceAtMost(32f) * 0.80f).sp,
                                                    lineHeight = (preferences.arabicFontSizeSp.coerceAtMost(32f) * preferences.arabicLineHeightMultiplier).sp,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontWeight = FontWeight.Normal,
                                                        letterSpacing = 0.sp,
                                                        localeList = LocaleList("ar")
                                                    ),
                                                    color = editionPalette.medallionColor
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = styledWord,
                                                fontFamily = arabicFontFamily,
                                                fontSize = preferences.arabicFontSizeSp.coerceAtMost(32f).sp,
                                                lineHeight = (preferences.arabicFontSizeSp.coerceAtMost(32f) * preferences.arabicLineHeightMultiplier).sp,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Normal,
                                                    letterSpacing = 0.sp,
                                                    localeList = LocaleList("ar")
                                                ),
                                                color = surfaceColors.primaryInk
                                            )
                                        }
                                    }
                                }
                            }

                            if (preferences.showLatinTransliteration) {
                                Text(
                                    text = lString(R.string.setting_latin_sample),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = (preferences.translationFontSizeSp - 0.5f).coerceAtLeast(11.5f).sp,
                                        lineHeight = (preferences.translationFontSizeSp * 1.35f).sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = editionPalette.borderPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("display_preview_latin_sample")
                                )
                            }

                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = surfaceColors.hairlineBorder.copy(alpha = 0.65f)
                            )

                            val previewTranslationSample = if (preferences.selectedTranslationKey == TranslationKeys.INDONESIAN_KEMENAG) {
                                lString(R.string.setting_translation_sample_kemenag)
                            } else {
                                lString(R.string.setting_translation_sample)
                            }

                            Text(
                                text = previewTranslationSample,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = preferences.translationFontSizeSp.sp,
                                    lineHeight = (preferences.translationFontSizeSp * 1.4f).sp
                                ),
                                color = surfaceColors.secondaryInk,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Pinned 3-Tab Switcher
                    ExpressiveConnectedToggleGroup(
                        options = listOf(
                            ExpressiveToggleOption(
                                value = DisplaySettingsTab.FONT_AND_SCRIPT,
                                label = lString(R.string.display_tab_font_script),
                                testTag = "display_tab_font_script"
                            ),
                            ExpressiveToggleOption(
                                value = DisplaySettingsTab.LAYOUT_AND_SPACING,
                                label = lString(R.string.display_tab_layout),
                                testTag = "display_tab_layout"
                            ),
                            ExpressiveToggleOption(
                                value = DisplaySettingsTab.READING,
                                label = lString(R.string.display_tab_reading),
                                testTag = "display_tab_reading"
                            )
                        ),
                        selected = activeTab,
                        onSelect = { activeTab = it },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    // Full-Height Scrollable Tab Body (no cramped 420dp cap)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(bodyScrollState)
                            .padding(vertical = 16.dp)
                    ) {
                        when (activeTab) {
                            DisplaySettingsTab.FONT_AND_SCRIPT -> {
                                FontAndScriptTabContent(
                                    preferences = preferences,
                                    onFontSizeChange = onFontSizeChange,
                                    onArabicFontOptionChange = onArabicFontOptionChange,
                                    onScriptStyleChange = onScriptStyleChange,
                                    onTajweedColorsChange = onTajweedColorsChange,
                                    onTajweedRuleToggle = onTajweedRuleToggle
                                )
                            }

                            DisplaySettingsTab.LAYOUT_AND_SPACING -> {
                                LayoutAndSpacingTabContent(
                                    preferences = preferences,
                                    onReadingSurfaceChange = onReadingSurfaceChange,
                                    onMushafDisplayStyleChange = onMushafDisplayStyleChange,
                                    onLineHeightChange = onLineHeightChange,
                                    onWordSpacingChange = onWordSpacingChange,
                                    onTranslationFontSizeChange = onTranslationFontSizeChange,
                                    onAyahNumberStyleChange = onAyahNumberStyleChange
                                )
                            }

                            DisplaySettingsTab.READING -> {
                                ReadingTabContent(
                                    preferences = preferences,
                                    availableTranslations = availableTranslations,
                                    onShowLatinTransliterationChange = onShowLatinTransliterationChange,
                                    onMutashabihatAlertsChange = onMutashabihatAlertsChange,
                                    onKeepScreenOnChange = onKeepScreenOnChange,
                                    onTranslationChange = onTranslationChange
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FontAndScriptTabContent(
    preferences: ReaderPreferences,
    onFontSizeChange: (Float) -> Unit,
    onArabicFontOptionChange: (ArabicFontOption) -> Unit,
    onScriptStyleChange: (ScriptStyle) -> Unit,
    onTajweedColorsChange: (Boolean) -> Unit,
    onTajweedRuleToggle: (TajweedRule, Boolean) -> Unit
) {
    // 1. Arabic Font Size
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lString(R.string.setting_arabic_font_size),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = lString(
                    R.string.setting_font_size_value,
                    preferences.arabicFontSizeSp.roundToInt()
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalIconButton(
                onClick = { onFontSizeChange(preferences.arabicFontSizeSp - 2f) },
                enabled = preferences.arabicFontSizeSp > ReaderPreferences.MIN_ARABIC_FONT_SP,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("font_decrease_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = lString(R.string.cd_decrease_font)
                )
            }

            Slider(
                value = preferences.arabicFontSizeSp,
                onValueChange = { value ->
                    val snapped = (value / 2f).roundToInt() * 2f
                    onFontSizeChange(snapped)
                },
                valueRange = ReaderPreferences.MIN_ARABIC_FONT_SP..ReaderPreferences.MAX_ARABIC_FONT_SP,
                steps = ((ReaderPreferences.MAX_ARABIC_FONT_SP - ReaderPreferences.MIN_ARABIC_FONT_SP) / 2f).toInt() - 1,
                modifier = Modifier
                    .weight(1f)
                    .testTag("font_size_slider")
            )

            FilledTonalIconButton(
                onClick = { onFontSizeChange(preferences.arabicFontSizeSp + 2f) },
                enabled = preferences.arabicFontSizeSp < ReaderPreferences.MAX_ARABIC_FONT_SP,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("font_increase_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = lString(R.string.cd_increase_font)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // 2. Primary Visual Mushaf Edition Carousel (auto-pairs font + border + Rasm spelling)
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            text = lString(R.string.mushaf_edition_section_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = lString(R.string.mushaf_edition_section_desc),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(modifier = Modifier.height(12.dp))

    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_edition_carousel")
    ) {
        items(MUSHAF_EDITION_CARDS, key = { it.style.key }) { card ->
            val isSelected = preferences.scriptStyle == card.style ||
                (preferences.scriptStyle == ScriptStyle.TAJWEED && card.style == ScriptStyle.UTHMANI)
            MushafEditionPreviewCard(
                card = card,
                selected = isSelected,
                onClick = { onScriptStyleChange(card.style) }
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 3. Compact Expandable Custom Font Override Row (replaces redundant second full carousel)
    val fontEntries = listOf(
        Triple(ArabicFontOption.KFGQPC_HAFS, R.string.font_kfgqpc_hafs, R.string.font_kfgqpc_hafs_sub),
        Triple(ArabicFontOption.AMIRI_QURAN, R.string.font_amiri_quran, R.string.font_amiri_quran_sub),
        Triple(ArabicFontOption.SCHEHERAZADE_NEW, R.string.font_scheherazade, R.string.font_scheherazade_sub),
        Triple(ArabicFontOption.NOTO_NASKH_ARABIC, R.string.font_noto_naskh, R.string.font_noto_naskh_sub),
        Triple(ArabicFontOption.INDOPAK_NASTALIQ, R.string.font_indopak_nastaliq, R.string.font_indopak_nastaliq_sub),
        Triple(ArabicFontOption.AMIRI_CLASSIC, R.string.font_amiri_classic, R.string.font_amiri_classic_sub)
    )
    val recommendedFont = preferences.scriptStyle.recommendedFont()
    val isAutoFont = preferences.arabicFontOption == recommendedFont
    val activeFontTitleRes = fontEntries.firstOrNull { it.first == preferences.arabicFontOption }?.second
        ?: R.string.font_kfgqpc_hafs
    val activeFontName = lString(activeFontTitleRes)
    var showFontOverride by rememberSaveable { mutableStateOf(false) }

    Surface(
        onClick = { showFontOverride = !showFontOverride },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .minimumInteractiveComponentSize()
            .testTag("custom_font_override_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lString(R.string.custom_font_override_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = lString(
                        if (isAutoFont) R.string.custom_font_auto_label else R.string.custom_font_override_label,
                        activeFontName
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isAutoFont) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isAutoFont) {
                TextButton(
                    onClick = { onArabicFontOptionChange(recommendedFont) },
                    modifier = Modifier.testTag("custom_font_reset_btn")
                ) {
                    Text(
                        text = lString(R.string.custom_font_reset_auto),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Icon(
                imageVector = if (showFontOverride) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = lString(R.string.setting_arabic_font_family),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    AnimatedVisibility(visible = showFontOverride) {
        val shortArabicSample = remember(preferences.scriptStyle) {
            "بِسْمِ ٱللَّهِ"
                .split(" ")
                .joinToString(" ") { QuranScriptFormatter.formatWord(it, preferences.scriptStyle) }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("font_family_carousel")
        ) {
            items(fontEntries, key = { it.first.key }) { (option, titleRes, subRes) ->
                val selected = preferences.arabicFontOption == option
                Surface(
                    onClick = { onArabicFontOptionChange(option) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (selected) 1.75.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .width(164.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("font_card_${option.key}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lString(titleRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = lString(subRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = shortArabicSample,
                                fontFamily = resolveArabicFontFamily(option),
                                fontSize = 22.sp,
                                lineHeight = 32.sp,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // 4. Tajwid Color Rules (clean toggle rows + expandable Quranic example — zero FilterChip pills)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetToggleRow(
                label = lString(R.string.setting_tajweed_colors),
                checked = preferences.tajweedColorsEnabled,
                onCheckedChange = onTajweedColorsChange,
                testTag = "sheet_tajweed_switch"
            )
            AnimatedVisibility(visible = preferences.tajweedColorsEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    TajweedRuleSelectorAndLegend(
                        preferences = preferences,
                        onRuleToggle = onTajweedRuleToggle
                    )
                }
            }
        }
    }
}

@Composable
private fun MushafEditionPreviewCard(
    card: MushafEditionCardModel,
    selected: Boolean,
    onClick: () -> Unit
) {
    // Authentic ivory paper preview matching the printed Mushaf screenshots
    val previewPaperColors = remember {
        ReadingSurfaceColors(
            canvasBackground = Color(0xFFF3EFE4),
            pageBackground = Color(0xFFFAF6EC),
            chromeBackground = Color(0xFFEDE6D5),
            bannerBackground = Color(0xFFEEE8D8),
            primaryInk = Color(0xFF1A1815),
            secondaryInk = Color(0xFF5A5448),
            hairlineBorder = Color(0xFFD5CCB8),
            ornamentAccent = Color(0xFF4F7F72),
            isDark = false
        )
    }
    val palette = remember(card.style) {
        resolveMushafEditionPalette(card.style, previewPaperColors)
    }
    val previewFontFamily = resolveArabicFontFamily(card.previewFont)
    val goldCheckColor = Color(0xFFE0B24C)
    val captionBg = Color(0xFF131514)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = captionBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) goldCheckColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(248.dp)
            .testTag("script_style_${card.style.key}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top miniature Mushaf page preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(previewPaperColors.pageBackground)
                        .drawBehind {
                            // Stacked paper-edge lines on left edge (matching screenshots 02-05)
                            for (i in 0..3) {
                                val x = 1.dp.toPx() + i * 2.dp.toPx()
                                drawLine(
                                    color = Color(0xFFB5AA93).copy(alpha = 0.55f - i * 0.1f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 0.75.dp.toPx()
                                )
                            }
                        }
                        .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        PrintedSurahHeaderBanner(
                            surahTitleArabic = "سُورَةُ الإِخْلَاصِ",
                            subtitleText = null,
                            palette = palette,
                            inkColor = previewPaperColors.primaryInk,
                            compact = true
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ".let {
                                    it.split(" ").joinToString(" ") { w ->
                                        QuranScriptFormatter.formatWord(w, card.style)
                                    }
                                },
                                fontFamily = previewFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                ),
                                color = previewPaperColors.primaryInk,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = card.previewSampleLine1,
                                fontFamily = previewFontFamily,
                                fontSize = 14.5.sp,
                                lineHeight = 23.sp,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                ),
                                color = previewPaperColors.primaryInk,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = card.previewSampleLine2,
                                fontFamily = previewFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 21.sp,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    localeList = LocaleList("ar")
                                ),
                                color = previewPaperColors.primaryInk,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Bottom dark caption panel matching attached screenshots 02-05
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(captionBg)
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = lString(card.badgeRes).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.7.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = goldCheckColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = lString(card.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = lString(card.descRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB7BDB9),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Overlapping circular warm-gold checkmark badge when selected (matching screenshots 02-05)
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-12).dp, y = 130.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(goldCheckColor)
                        .border(2.dp, captionBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color(0xFF1A160B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutAndSpacingTabContent(
    preferences: ReaderPreferences,
    onReadingSurfaceChange: (ReadingSurfacePreset) -> Unit,
    onMushafDisplayStyleChange: (MushafDisplayStyle) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onWordSpacingChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onAyahNumberStyleChange: (AyahNumberStyle) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        // 1. Reading Surface Presets
        Text(
            text = lString(R.string.setting_reading_surface),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = lString(R.string.setting_reading_surface_desc),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        val surfacePresets = listOf(
            Triple(
                ReadingSurfacePreset.APP_THEME,
                R.string.surface_app_theme,
                MaterialTheme.colorScheme.background to MaterialTheme.colorScheme.onBackground
            ),
            Triple(
                ReadingSurfacePreset.WARM_MUSHAF_IVORY,
                R.string.surface_warm_ivory,
                Color(0xFFFAF5E8) to Color(0xFF1E1A13)
            ),
            Triple(
                ReadingSurfacePreset.AGED_PARCHMENT,
                R.string.surface_aged_parchment,
                Color(0xFFF0E3C6) to Color(0xFF2B1F12)
            ),
            Triple(
                ReadingSurfacePreset.TRUE_BLACK_OLED,
                R.string.surface_true_black_oled,
                Color(0xFF000000) to Color(0xFFF3EFE8)
            )
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            surfacePresets.forEach { (preset, labelRes, swatchPair) ->
                val selected = preferences.readingSurface == preset
                Surface(
                    onClick = { onReadingSurfaceChange(preset) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("surface_preset_${preset.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(swatchPair.first)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        ) {
                            Text(
                                text = "أ",
                                color = swatchPair.second,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp
                            )
                        }
                        Text(
                            text = lString(labelRes),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(10.dp))

        // 2. True 15-Line Madinah Mushaf layout toggle
        SheetToggleRow(
            label = lString(R.string.setting_mushaf_15_line),
            checked = preferences.mushafDisplayStyle == MushafDisplayStyle.FIXED_15_LINE,
            onCheckedChange = { fixed ->
                onMushafDisplayStyleChange(
                    if (fixed) MushafDisplayStyle.FIXED_15_LINE else MushafDisplayStyle.FLOW
                )
            },
            testTag = "sheet_mushaf_15line_switch"
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(10.dp))

        // 3. Spacing & Translation Size sliders
        LabeledSliderRow(
            label = lString(R.string.setting_line_height),
            valueLabel = String.format("%.2f×", preferences.arabicLineHeightMultiplier),
            value = preferences.arabicLineHeightMultiplier,
            range = ReaderPreferences.MIN_LINE_HEIGHT..ReaderPreferences.MAX_LINE_HEIGHT,
            onValueChange = { onLineHeightChange((it * 20f).roundToInt() / 20f) }
        )

        LabeledSliderRow(
            label = lString(R.string.setting_word_spacing),
            valueLabel = "${preferences.wordSpacingDp.roundToInt()} dp",
            value = preferences.wordSpacingDp,
            range = ReaderPreferences.MIN_WORD_SPACING_DP..ReaderPreferences.MAX_WORD_SPACING_DP,
            onValueChange = { onWordSpacingChange(it.roundToInt().toFloat()) }
        )

        LabeledSliderRow(
            label = lString(R.string.setting_translation_font_size),
            valueLabel = "${preferences.translationFontSizeSp.roundToInt()} sp",
            value = preferences.translationFontSizeSp,
            range = ReaderPreferences.MIN_TRANSLATION_FONT_SP..ReaderPreferences.MAX_TRANSLATION_FONT_SP,
            onValueChange = { onTranslationFontSizeChange(it.roundToInt().toFloat()) }
        )

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // 4. Ayah Numeral Style (clean side-by-side selectable cards instead of FilterChips)
        Text(
            text = lString(R.string.setting_ayah_numeral_style),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AyahNumeralOptionCard(
                label = lString(R.string.ayah_num_arabic_indic),
                selected = preferences.ayahNumberStyle == AyahNumberStyle.ARABIC_INDIC,
                onClick = { onAyahNumberStyleChange(AyahNumberStyle.ARABIC_INDIC) },
                testTag = "ayah_num_arabic_indic",
                modifier = Modifier.weight(1f)
            )
            AyahNumeralOptionCard(
                label = lString(R.string.ayah_num_western),
                selected = preferences.ayahNumberStyle == AyahNumberStyle.WESTERN,
                onClick = { onAyahNumberStyleChange(AyahNumberStyle.WESTERN) },
                testTag = "ayah_num_western",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AyahNumeralOptionCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReadingTabContent(
    preferences: ReaderPreferences,
    availableTranslations: List<TranslationMeta>,
    onShowLatinTransliterationChange: (Boolean) -> Unit,
    onMutashabihatAlertsChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onTranslationChange: (String) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SheetToggleRow(
                    label = lString(R.string.setting_latin_transliteration),
                    checked = preferences.showLatinTransliteration,
                    onCheckedChange = onShowLatinTransliterationChange,
                    testTag = "sheet_latin_transliteration_switch"
                )
                Text(
                    text = lString(R.string.setting_latin_transliteration_desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                SheetToggleRow(
                    label = lString(R.string.setting_mutashabihat_alerts),
                    checked = preferences.mutashabihatAlertsEnabled,
                    onCheckedChange = onMutashabihatAlertsChange,
                    testTag = "sheet_mutashabihat_switch"
                )
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                SheetToggleRow(
                    label = lString(R.string.setting_keep_screen_on),
                    checked = preferences.keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange,
                    testTag = "sheet_keep_screen_switch"
                )
            }
        }

        if (availableTranslations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = lString(R.string.translation_section_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetTranslationOptionCard(
                    title = lString(R.string.translation_off),
                    subtitle = null,
                    selected = preferences.selectedTranslationKey.isBlank(),
                    onClick = { onTranslationChange(TranslationKeys.OFF) },
                    testTag = "sheet_translation_opt_off"
                )
                availableTranslations.forEach { meta ->
                    SheetTranslationOptionCard(
                        title = meta.title,
                        subtitle = "${meta.publisher} · ${meta.source}",
                        selected = preferences.selectedTranslationKey == meta.key,
                        onClick = { onTranslationChange(meta.key) },
                        testTag = "sheet_translation_opt_${meta.key}"
                    )
                }
            }
        }
    }
}

private data class TajweedRuleRowModel(
    val rule: TajweedRule,
    val isEnabled: Boolean,
    val labelRes: Int,
    val descRes: Int,
    val exampleArabic: String
)

@Composable
fun TajweedRuleSelectorAndLegend(
    preferences: ReaderPreferences,
    onRuleToggle: (TajweedRule, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTajweedColors.current
    var inspectedRule by remember { mutableStateOf<TajweedRule?>(null) }

    val rules = listOf(
        TajweedRuleRowModel(
            rule = TajweedRule.MADD,
            isEnabled = preferences.tajweedMaddEnabled,
            labelRes = R.string.tajweed_madd,
            descRes = R.string.tajweed_madd_desc,
            exampleArabic = "وَلَا ٱلضَّآلِّينَ"
        ),
        TajweedRuleRowModel(
            rule = TajweedRule.GHUNNAH,
            isEnabled = preferences.tajweedGhunnahEnabled,
            labelRes = R.string.tajweed_ghunnah,
            descRes = R.string.tajweed_ghunnah_desc,
            exampleArabic = "إِنَّ ٱللَّهَ"
        ),
        TajweedRuleRowModel(
            rule = TajweedRule.QALQALAH,
            isEnabled = preferences.tajweedQalqalahEnabled,
            labelRes = R.string.tajweed_qalqalah,
            descRes = R.string.tajweed_qalqalah_desc,
            exampleArabic = "قُلْ هُوَ ٱللَّهُ أَحَدٌ"
        ),
        TajweedRuleRowModel(
            rule = TajweedRule.IKHFA,
            isEnabled = preferences.tajweedIkhfaEnabled,
            labelRes = R.string.tajweed_ikhfa,
            descRes = R.string.tajweed_ikhfa_desc,
            exampleArabic = "مِن قَبْلُ"
        ),
        TajweedRuleRowModel(
            rule = TajweedRule.IDGHAM,
            isEnabled = preferences.tajweedIdghamEnabled,
            labelRes = R.string.tajweed_idgham,
            descRes = R.string.tajweed_idgham_desc,
            exampleArabic = "مَن يَعْمَلْ"
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = lString(R.string.tajweed_tap_rule_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 2.dp)
        )

        rules.forEachIndexed { index, item ->
            val ruleColor = tajweedColorFor(item.rule, colors)
            val isExpanded = inspectedRule == item.rule

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (item.isEnabled) ruleColor else MaterialTheme.colorScheme.outline)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lString(item.labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (item.isEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            inspectedRule = if (isExpanded) null else item.rule
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tajweed_rule_info_${item.rule.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = lString(R.string.tajweed_rule_info_cd, lString(item.labelRes)),
                            tint = if (isExpanded) ruleColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Switch(
                        checked = item.isEnabled,
                        onCheckedChange = { checked -> onRuleToggle(item.rule, checked) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tajweed_rule_chip_${item.rule.name.lowercase()}")
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ruleColor.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, ruleColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .testTag("tajweed_rule_legend_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lString(item.labelRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ruleColor
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = item.exampleArabic,
                                        fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Normal,
                                        letterSpacing = 0.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Text(
                                text = lString(item.descRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (index < rules.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
fun TajweedLegendRow(modifier: Modifier = Modifier) {
    val colors = LocalTajweedColors.current
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        LegendDotLabel(colors.ghunnah, lString(R.string.tajweed_ghunnah))
        LegendDotLabel(colors.qalqalah, lString(R.string.tajweed_qalqalah))
        LegendDotLabel(colors.madd, lString(R.string.tajweed_madd))
        LegendDotLabel(colors.ikhfa, lString(R.string.tajweed_ikhfa))
        LegendDotLabel(colors.idgham, lString(R.string.tajweed_idgham))
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SheetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}

@Composable
private fun SheetTranslationOptionCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
