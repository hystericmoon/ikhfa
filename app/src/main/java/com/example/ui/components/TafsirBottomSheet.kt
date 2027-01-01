package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.example.IkhfaAppGraph
import com.example.R
import com.example.data.Ayah
import com.example.data.QuranHadithLink
import com.example.data.ReaderPreferences
import com.example.data.TafsirEntry
import com.example.data.TafsirRepository
import com.example.data.TafsirSource
import com.example.data.hadithbooks.HadithBookState
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomError
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

/**
 * Quran-linked Tafsir sheet switching between Ibn Kathir (EN), Kemenag (ID), and As-Sa'di (AR).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirBottomSheet(
    ayah: Ayah,
    surahLabel: String,
    tafsirRepository: TafsirRepository,
    preferences: ReaderPreferences,
    onOpenBookHadith: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appGraph = remember(context) { IkhfaAppGraph.get(context.applicationContext) }
    val language = LocalAppLanguage.current
    val arabicFontFamily = resolveArabicFontFamily(preferences.arabicFontOption)
    val sources = listOf(
        TafsirSource.IBN_KATHIR_EN,
        TafsirSource.KEMENAG_ID,
        TafsirSource.SAADI_AR
    )

    var selectedSource by remember { mutableStateOf(TafsirSource.defaultFor(language)) }
    var isLoading by remember { mutableStateOf(true) }
    var entry by remember { mutableStateOf<TafsirEntry?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }
    var hadithLinks by remember { mutableStateOf<List<QuranHadithLink>>(emptyList()) }

    LaunchedEffect(ayah.surah, ayah.ayah) {
        val rawLinks = runCatching {
            appGraph.quranHadithLinkRepository.getLinksForAyah(ayah.surah, ayah.ayah)
        }.getOrDefault(emptyList())
        val states = appGraph.hadithBooksRepository.states.value
        hadithLinks = rawLinks.filter { link ->
            states?.get(link.bookKey) is HadithBookState.Ready
        }
    }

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

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.tafsir_sheet_title)
    ) {
        val colors = roomColors()

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "$surahLabel · ${ayah.surah}:${ayah.ayah}",
                style = RoomType.Small,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = rememberQuranDrawText(ayah.displayText, preferences.arabicFontOption),
                    fontFamily = arabicFontFamily,
                    fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(22f, 34f).sp,
                    lineHeight = (preferences.arabicFontSizeSp * 1.65f).coerceIn(36f, 58f).sp,
                    color = colors.ink,
                    style = RoomType.Body.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.lifted)
                        .padding(16.dp)
                )
            }

            RoomChoice(
                options = listOf(
                    lString(R.string.tafsir_src_ibn_kathir),
                    lString(R.string.tafsir_src_kemenag),
                    lString(R.string.tafsir_src_saadi)
                ),
                selected = sources.indexOf(selectedSource).coerceAtLeast(0),
                onSelect = { selectedSource = sources[it] },
                testTags = listOf("tafsir_src_en", "tafsir_src_id", "tafsir_src_ar")
            )

            when {
                isLoading -> {
                    RoomLoading(
                        label = lString(R.string.tafsir_loading),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp)
                    )
                }

                errorMsg != null -> {
                    RoomError(
                        message = lString(R.string.tafsir_offline_error),
                        onRetry = { retryTick++ },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp)
                    )
                }

                entry != null -> {
                    val data = entry!!
                    val direction = if (data.source.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        Text(
                            text = data.text,
                            fontFamily = if (data.source.isRtl) arabicFontFamily else RoomType.Body.fontFamily,
                            fontSize = if (data.source.isRtl) 20.sp else preferences.translationFontSizeSp.sp,
                            lineHeight = if (data.source.isRtl) 36.sp else (preferences.translationFontSizeSp * 1.6f).sp,
                            color = colors.ink,
                            style = RoomType.Body.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = if (data.source.isRtl) 0.sp else RoomType.Body.letterSpacing,
                                localeList = LocaleList(data.source.languageCode)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tafsir_body_text")
                        )
                    }

                    HorizontalDivider(color = colors.hairline)
                    Text(
                        text = data.source.attribution,
                        style = RoomType.Small,
                        color = colors.muted
                    )
                }
            }

            if (hadithLinks.isNotEmpty() && onOpenBookHadith != null) {
                HorizontalDivider(color = colors.hairline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lString(R.string.related_hadith_heading),
                        style = RoomType.RowTitle,
                        color = colors.ink
                    )
                    hadithLinks.forEach { link ->
                        val book = appGraph.hadithBooksRepository.catalog.firstOrNull { it.key == link.bookKey }
                        val label = if (book != null) {
                            "${lString(book.shortNameRes)} ${link.hadithNumber}"
                        } else {
                            "${link.bookKey} ${link.hadithNumber}"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.lifted)
                                .clickable(role = Role.Button) {
                                    onDismiss()
                                    onOpenBookHadith(link.ref)
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = label,
                                style = RoomType.Action,
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }
    }
}
