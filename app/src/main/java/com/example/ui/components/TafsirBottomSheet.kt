package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ScriptStyle
import com.example.data.Ayah
import com.example.data.ReaderPreferences
import com.example.data.TafsirEntry
import com.example.data.TafsirRepository
import com.example.data.TafsirSource
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString

/**
 * Quran-Linked Tafsir & Context Drawer with Expressive Connected Toggle Group
 * switching between Ibn Kathir (EN), Kemenag RI (ID), and Tafsir As-Sa'di (AR).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirBottomSheet(
    ayah: Ayah,
    surahLabel: String,
    tafsirRepository: TafsirRepository,
    preferences: ReaderPreferences,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)

    var selectedSource by remember { mutableStateOf(TafsirSource.defaultFor(language)) }
    var isLoading by remember { mutableStateOf(true) }
    var entry by remember { mutableStateOf<TafsirEntry?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(ayah.surah, ayah.ayah, selectedSource, retryTick) {
        isLoading = true
        errorMsg = null
        val res = tafsirRepository.getTafsir(ayah.surah, ayah.ayah, selectedSource)
        res.onSuccess {
            entry = it
            isLoading = false
        }.onFailure { err ->
            entry = null
            errorMsg = err.message
            isLoading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SquircleShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lString(R.string.tafsir_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$surahLabel · ${ayah.surah}:${ayah.ayah}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(lString(R.string.action_close))
                }
            }

            // Ayah Arabic text anchor
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = rememberQuranDrawText(ayah.displayText, preferences.arabicFontOption, ScriptStyle.UTHMANI),
                        fontFamily = arabicFontFamily,
                        fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(22f, 34f).sp,
                        lineHeight = (preferences.arabicFontSizeSp * 1.65f).coerceIn(36f, 58f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }

            // Material 3 Expressive Connected Toggle Group for Tafsir sources
            ExpressiveConnectedToggleGroup(
                options = listOf(
                    ExpressiveToggleOption(TafsirSource.IBN_KATHIR_EN, "Ibn Kathir", testTag = "tafsir_src_en"),
                    ExpressiveToggleOption(TafsirSource.KEMENAG_ID, "Kemenag", testTag = "tafsir_src_id"),
                    ExpressiveToggleOption(TafsirSource.SAADI_AR, "السعدي", testTag = "tafsir_src_ar")
                ),
                selected = selectedSource,
                onSelect = { selectedSource = it }
            )

            when {
                isLoading -> {
                    ExpressiveLoadingBox(
                        caption = lString(R.string.tafsir_loading),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    )
                }

                errorMsg != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = lString(R.string.tafsir_offline_error),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = { retryTick++ }) {
                            Text(lString(R.string.action_retry))
                        }
                    }
                }

                entry != null -> {
                    val data = entry!!
                    val direction = if (data.source.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        Text(
                            text = data.text,
                            fontFamily = if (data.source.isRtl) arabicFontFamily else MaterialTheme.typography.bodyLarge.fontFamily,
                            fontSize = if (data.source.isRtl) 20.sp else preferences.translationFontSizeSp.sp,
                            lineHeight = if (data.source.isRtl) 36.sp else (preferences.translationFontSizeSp * 1.6f).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = if (data.source.isRtl) 0.sp else MaterialTheme.typography.bodyLarge.letterSpacing,
                                localeList = LocaleList(data.source.languageCode)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tafsir_body_text")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = data.source.attribution,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
