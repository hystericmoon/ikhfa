package com.example.ui.practice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.HideMode
import com.example.data.ReaderPreferences
import com.example.data.SurahInfo
import com.example.memorization.SalahPresetEntity
import com.example.ui.LocalBottomDockClearance
import com.example.ui.components.PracticeHubTab
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.localization.lString
import com.example.ui.memorization.CreateSalahPresetDialog
import com.example.ui.memorization.MemorizationViewModel
import com.example.ui.theme.AmiriQuranFontFamily

private enum class PracticeRangePreset { FULL, FIRST_TEN, CUSTOM }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PracticeHubScreen(
    activeTab: PracticeHubTab,
    surahs: List<SurahInfo>,
    preferences: ReaderPreferences,
    memorizationViewModel: MemorizationViewModel,
    onStartRecite: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onStartCommute: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val memState by memorizationViewModel.uiState.collectAsStateWithLifecycle()
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }
    val defaultSurah = preferences.bookmark?.surahNumber ?: 67 // Al-Mulk or last read

    var selectedSurahNumber by rememberSaveable { mutableIntStateOf(defaultSurah) }
    var rangePreset by rememberSaveable { mutableStateOf(PracticeRangePreset.FULL) }
    var customStartInput by rememberSaveable { mutableStateOf("1") }
    var customEndInput by rememberSaveable { mutableStateOf("10") }
    var showSurahPicker by rememberSaveable { mutableStateOf(false) }
    var showCreateSalahDialog by rememberSaveable { mutableStateOf(false) }

    val selectedSurah = surahMap[selectedSurahNumber] ?: surahs.firstOrNull()
    val maxAyah = selectedSurah?.ayahCount ?: 7

    LaunchedEffect(selectedSurahNumber, maxAyah) {
        val currentEnd = customEndInput.toIntOrNull() ?: maxAyah
        if (currentEnd > maxAyah) {
            customEndInput = maxAyah.toString()
        }
        val currentStart = customStartInput.toIntOrNull() ?: 1
        if (currentStart > maxAyah) {
            customStartInput = "1"
        }
    }

    val resolvedStart = when (rangePreset) {
        PracticeRangePreset.FULL -> 1
        PracticeRangePreset.FIRST_TEN -> 1
        PracticeRangePreset.CUSTOM -> (customStartInput.toIntOrNull() ?: 1).coerceIn(1, maxAyah)
    }
    val resolvedEnd = when (rangePreset) {
        PracticeRangePreset.FULL -> maxAyah
        PracticeRangePreset.FIRST_TEN -> 10.coerceAtMost(maxAyah)
        PracticeRangePreset.CUSTOM -> (customEndInput.toIntOrNull() ?: maxAyah).coerceIn(resolvedStart, maxAyah)
    }

    val bottomDockClearance = LocalBottomDockClearance.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("practice_hub_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = lString(R.string.hub_back_to_home_cd)
                        )
                    }
                },
                title = {
                    Text(
                        text = lString(R.string.practice_hub_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .testTag("practice_hub_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomDockClearance + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeTab) {
                    PracticeHubTab.RECITE_STUDIO, PracticeHubTab.COMMUTE_MODE -> {
                        val isCommute = activeTab == PracticeHubTab.COMMUTE_MODE

                        // Mode Hero Banner
                        item(key = "practice_mode_hero") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (isCommute) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isCommute) MaterialTheme.colorScheme.outlineVariant
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isCommute) Icons.Filled.Headphones else Icons.Filled.Mic,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lString(
                                                    if (isCommute) R.string.practice_commute_hero_title
                                                    else R.string.practice_recite_hero_title
                                                ),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isCommute) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                }
                                            )
                                            Text(
                                                text = lString(
                                                    if (isCommute) R.string.practice_commute_hero_desc
                                                    else R.string.practice_recite_hero_desc
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isCommute) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                }
                                            )
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = lString(
                                                    R.string.practice_active_mode_caption,
                                                    practiceHideModeName(preferences.defaultHideMode)
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = lString(
                                                    if (preferences.handsFreeWhisperEnabled) R.string.practice_whisper_on
                                                    else R.string.practice_whisper_off
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Direct Surah & Ayah Range Picker Card
                        item(key = "practice_surah_range_picker") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = lString(R.string.practice_select_surah_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Surface(
                                        onClick = { showSurahPicker = true },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("practice_pick_surah_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${selectedSurah?.number ?: selectedSurahNumber}. ${selectedSurah?.transliteration ?: "Surah $selectedSurahNumber"}",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${selectedSurah?.ayahCount ?: maxAyah} ayat",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (selectedSurah != null) {
                                                Text(
                                                    text = selectedSurah.arabicName,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = AmiriQuranFontFamily
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp)
                                                )
                                            }
                                            Text(
                                                text = lString(R.string.practice_change_surah),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Text(
                                        text = lString(R.string.practice_range_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = rangePreset == PracticeRangePreset.FULL,
                                            onClick = { rangePreset = PracticeRangePreset.FULL },
                                            label = { Text(lString(R.string.practice_range_full)) },
                                            colors = ikhfaFilterChipColors(),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("practice_range_full")
                                        )
                                        FilterChip(
                                            selected = rangePreset == PracticeRangePreset.FIRST_TEN,
                                            onClick = { rangePreset = PracticeRangePreset.FIRST_TEN },
                                            label = { Text(lString(R.string.practice_range_first_ten)) },
                                            colors = ikhfaFilterChipColors(),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("practice_range_first_ten")
                                        )
                                        FilterChip(
                                            selected = rangePreset == PracticeRangePreset.CUSTOM,
                                            onClick = { rangePreset = PracticeRangePreset.CUSTOM },
                                            label = { Text(lString(R.string.practice_range_custom)) },
                                            colors = ikhfaFilterChipColors(),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("practice_range_custom")
                                        )
                                    }

                                    if (rangePreset == PracticeRangePreset.CUSTOM) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = customStartInput,
                                                onValueChange = { customStartInput = it.filter(Char::isDigit).take(3) },
                                                label = { Text(lString(R.string.practice_range_from)) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("practice_custom_from_input")
                                            )
                                            OutlinedTextField(
                                                value = customEndInput,
                                                onValueChange = { customEndInput = it.filter(Char::isDigit).take(3) },
                                                label = { Text(lString(R.string.practice_range_to)) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("practice_custom_to_input")
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (isCommute) {
                                                onStartCommute(selectedSurahNumber, resolvedStart, resolvedEnd)
                                            } else {
                                                onStartRecite(selectedSurahNumber, resolvedStart, resolvedEnd)
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag(if (isCommute) "practice_start_commute_btn" else "practice_start_recite_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isCommute) Icons.Filled.Headphones else Icons.Filled.Mic,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = lString(
                                                if (isCommute) R.string.practice_start_commute_cta
                                                else R.string.practice_start_recite_cta
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }

                        // Quick Picks (Last Read, Due Review, Classic Hifz Surahs)
                        item(key = "practice_quick_picks_header") {
                            Text(
                                text = lString(R.string.practice_quick_picks_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        item(key = "practice_quick_picks_cards") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val firstDue = memState.dueQueue.firstOrNull()
                                if (firstDue != null) {
                                    val dueSurah = surahMap[firstDue.surah]
                                    QuickLaunchRow(
                                        badge = lString(R.string.practice_quick_due_review),
                                        title = "${dueSurah?.transliteration ?: "Surah ${firstDue.surah}"} · ${firstDue.startAyah}–${firstDue.endAyah}",
                                        icon = Icons.Rounded.Schedule,
                                        onClick = {
                                            if (isCommute) {
                                                onStartCommute(firstDue.surah, firstDue.startAyah, firstDue.endAyah)
                                            } else {
                                                onStartRecite(firstDue.surah, firstDue.startAyah, firstDue.endAyah)
                                            }
                                        },
                                        testTag = "practice_quick_due_card"
                                    )
                                }

                                val bookmark = preferences.bookmark
                                if (bookmark != null) {
                                    val bmSurah = surahMap[bookmark.surahNumber]
                                    val maxBm = bmSurah?.ayahCount ?: bookmark.ayahNumber
                                    QuickLaunchRow(
                                        badge = lString(R.string.practice_quick_last_read),
                                        title = "${bmSurah?.transliteration ?: "Surah ${bookmark.surahNumber}"} · ${bookmark.ayahNumber}–${(bookmark.ayahNumber + 9).coerceAtMost(maxBm)}",
                                        icon = Icons.Rounded.Bookmark,
                                        onClick = {
                                            val endA = (bookmark.ayahNumber + 9).coerceAtMost(maxBm)
                                            if (isCommute) {
                                                onStartCommute(bookmark.surahNumber, bookmark.ayahNumber, endA)
                                            } else {
                                                onStartRecite(bookmark.surahNumber, bookmark.ayahNumber, endA)
                                            }
                                        },
                                        testTag = "practice_quick_last_read_card"
                                    )
                                }

                                val popularNumbers = listOf(67, 78, 36, 112)
                                popularNumbers.mapNotNull { surahMap[it] }.forEach { surah ->
                                    QuickLaunchRow(
                                        badge = "Surah ${surah.number}",
                                        title = "${surah.transliteration} · ${surah.ayahCount} ayat",
                                        icon = Icons.Rounded.AutoAwesome,
                                        onClick = {
                                            selectedSurahNumber = surah.number
                                            rangePreset = PracticeRangePreset.FULL
                                            if (isCommute) {
                                                onStartCommute(surah.number, 1, surah.ayahCount)
                                            } else {
                                                onStartRecite(surah.number, 1, surah.ayahCount)
                                            }
                                        },
                                        testTag = "practice_quick_surah_${surah.number}"
                                    )
                                }
                            }
                        }
                    }

                    PracticeHubTab.SALAH_PREP -> {
                        item(key = "salah_prep_hero") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = lString(R.string.practice_salah_hero_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = lString(R.string.practice_salah_hero_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        item(key = "salah_presets_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lString(R.string.salah_presets_heading),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { showCreateSalahDialog = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_salah_preset_btn")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(lString(R.string.salah_preset_add_btn))
                                }
                            }
                        }

                        if (memState.salahPresets.isEmpty()) {
                            item(key = "salah_presets_empty") {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = lString(R.string.salah_presets_empty),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = { showCreateSalahDialog = true },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(lString(R.string.salah_preset_add_btn))
                                        }
                                    }
                                }
                            }
                        } else {
                            items(
                                items = memState.salahPresets,
                                key = { "practice_salah_${it.id}" }
                            ) { preset ->
                                PracticeSalahPresetCard(
                                    preset = preset,
                                    surahMap = surahMap,
                                    onRehearseRakah1 = {
                                        onStartRecite(
                                            preset.rakah1Surah,
                                            preset.rakah1StartAyah,
                                            preset.rakah1EndAyah
                                        )
                                    },
                                    onRehearseRakah2 = {
                                        onStartRecite(
                                            preset.rakah2Surah,
                                            preset.rakah2StartAyah,
                                            preset.rakah2EndAyah
                                        )
                                    },
                                    onDelete = { memorizationViewModel.deleteSalahPreset(preset.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSurahPicker) {
        PracticeSurahPickerSheet(
            surahs = surahs,
            selectedSurahNumber = selectedSurahNumber,
            onSelect = { surah ->
                selectedSurahNumber = surah.number
                customStartInput = "1"
                customEndInput = surah.ayahCount.toString()
                showSurahPicker = false
            },
            onDismiss = { showSurahPicker = false }
        )
    }

    if (showCreateSalahDialog) {
        CreateSalahPresetDialog(
            surahMap = surahMap,
            onSave = { title, r1S, r1Start, r1End, r2S, r2Start, r2End ->
                memorizationViewModel.saveSalahPreset(title, r1S, r1Start, r1End, r2S, r2Start, r2End)
            },
            onDismiss = { showCreateSalahDialog = false }
        )
    }
}

@Composable
private fun QuickLaunchRow(
    badge: String,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PracticeSalahPresetCard(
    preset: SalahPresetEntity,
    surahMap: Map<Int, SurahInfo>,
    onRehearseRakah1: () -> Unit,
    onRehearseRakah2: () -> Unit,
    onDelete: () -> Unit
) {
    val s1 = surahMap[preset.rakah1Surah]?.transliteration ?: "Surah ${preset.rakah1Surah}"
    val s2 = surahMap[preset.rakah2Surah]?.transliteration ?: "Surah ${preset.rakah2Surah}"

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = lString(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onRehearseRakah1,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = "R1 · $s1 ${preset.rakah1StartAyah}–${preset.rakah1EndAyah}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onRehearseRakah2,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = "R2 · $s2 ${preset.rakah2StartAyah}–${preset.rakah2EndAyah}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeSurahPickerSheet(
    surahs: List<SurahInfo>,
    selectedSurahNumber: Int,
    onSelect: (SurahInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(surahs, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) surahs
        else surahs.filter {
            it.number.toString() == q ||
                it.transliteration.lowercase().contains(q) ||
                it.englishName.lowercase().contains(q) ||
                it.arabicName.contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = lString(R.string.practice_pick_surah_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(lString(R.string.practice_search_surah_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = filtered, key = { it.number }) { surah ->
                    val isSelected = surah.number == selectedSurahNumber
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onSelect(surah) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${surah.number}. ${surah.transliteration}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${surah.ayahCount} ayat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = surah.arabicName,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriQuranFontFamily),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun practiceHideModeName(mode: HideMode): String = when (mode) {
    HideMode.SHOW_ALL -> lString(R.string.hide_mode_show_all)
    HideMode.HIDE_UPCOMING -> lString(R.string.hide_mode_upcoming)
    HideMode.HIDE_WHOLE_AYAH -> lString(R.string.hide_mode_whole_ayah)
    HideMode.FIRST_LETTER_ONLY -> lString(R.string.hide_mode_first_letter)
    HideMode.SMART_FADE -> lString(R.string.hide_mode_smart_fade)
    HideMode.TRANSITION_DRILL -> lString(R.string.hide_mode_transitions)
}
