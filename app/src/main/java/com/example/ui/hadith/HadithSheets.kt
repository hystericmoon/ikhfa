@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.hadith

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HadithDetail
import com.example.data.ReaderPreferences
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GlassCard
import com.example.ui.hadithbooks.withPlainArabicPunctuation
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomLoading
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomSwitchRow
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.room.roomPaper

@Composable
internal fun HadithFilterSheet(
    state: HadithUiState,
    viewModel: HadithViewModel,
    saved: Boolean,
    onDismiss: () -> Unit
) {
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.hadith_filter_sheet_title),
        action = { RoomButton(lString(R.string.action_done), onDismiss, Modifier.fillMaxWidth()) }
    ) {
        Column(Modifier.testTag("hadith_filter_sheet")) {
            RoomSwitchRow(
                lString(R.string.hadith_filter_offline_only),
                state.showOfflineOnly,
                { viewModel.toggleOfflineOnly() },
                Modifier.testTag("hadith_filter_offline_switch"),
                supporting = lString(R.string.hadith_filter_offline_only_desc)
            )
            RoomHeading(lString(R.string.hadith_filter_collection_heading))
            RoomChoice(
                listOf(
                    lString(R.string.hadith_filter_all),
                    lString(R.string.hadith_filter_bukhari),
                    lString(R.string.hadith_filter_muslim)
                ),
                state.collectionFilter.ordinal,
                { viewModel.setCollectionFilter(HadithCollectionFilter.entries[it]) },
                testTags = listOf("hadith_filter_col_all", "hadith_filter_col_bukhari", "hadith_filter_col_muslim")
            )
            RoomHeading(lString(R.string.hadith_filter_grade_heading))
            RoomChoice(
                listOf(
                    lString(R.string.hadith_filter_all),
                    lString(R.string.hadith_filter_sahih),
                    lString(R.string.hadith_filter_hasan)
                ),
                state.gradeFilter.ordinal,
                { viewModel.setGradeFilter(HadithGradeFilter.entries[it]) },
                testTags = listOf("hadith_filter_grade_all", "hadith_filter_grade_sahih", "hadith_filter_grade_hasan")
            )
            RoomButton(
                lString(R.string.hadith_filter_reset),
                { viewModel.resetFilters(preserveBookmarked = saved) },
                Modifier.fillMaxWidth().padding(top = 16.dp).testTag("hadith_filter_reset_btn"),
                style = RoomButtonStyle.TEXT,
                enabled = state.sheetFilterCount > 0
            )
        }
    }
}

/** The loading, failed and open states of one hadith. */
@Composable
internal fun HadithDetailSheets(
    state: HadithUiState,
    viewModel: HadithViewModel,
    preferences: ReaderPreferences,
    onMemorize: (HadithDetail) -> Unit
) {
    if (state.isLoadingDetail || state.detailError != null) {
        RoomSheet(onDismiss = viewModel::closeHadithDetail, title = lString(R.string.hadithroom_title)) {
            if (state.isLoadingDetail) {
                RoomLoading(Modifier.height(220.dp), label = lString(R.string.hadith_loading))
            } else {
                Column(
                    Modifier.fillMaxWidth().testTag("hadith_detail_error"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(lString(R.string.hadith_detail_error), style = RoomType.Body, color = roomColors().muted)
                    RoomButton(
                        lString(R.string.action_retry),
                        { state.failedDetailId?.let(viewModel::openHadith) },
                        Modifier.fillMaxWidth().testTag("hadith_detail_retry_btn")
                    )
                }
            }
        }
    }
    state.selectedDetail?.let { detail ->
        HadithDetailSheet(
            detail = detail,
            bookmarked = detail.id in state.bookmarkedIds,
            preferences = preferences,
            onToggleBookmark = { viewModel.toggleBookmark(detail.id) },
            onMemorize = {
                onMemorize(detail)
                viewModel.closeHadithDetail()
            },
            onDismiss = viewModel::closeHadithDetail
        )
    }
}

@Composable
private fun HadithDetailSheet(
    detail: HadithDetail,
    bookmarked: Boolean,
    preferences: ReaderPreferences,
    onToggleBookmark: () -> Unit,
    onMemorize: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = roomPaper()
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.hadithroom_title),
        action = if (detail.arabicText.isBlank()) null else {
            {
                RoomButton(
                    lString(R.string.hadithroom_memorize),
                    onMemorize,
                    Modifier.fillMaxWidth().testTag("hadith_memorize_btn"),
                    icon = RoomIcons.Mic
                )
            }
        }
    ) {
        GlassCard(Modifier.fillMaxWidth()) {
          val colors = roomColors()
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    detail.title,
                    style = RoomType.RowTitle,
                    color = colors.ink,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                RoomIconButton(
                    if (bookmarked) RoomIcons.SaveFilled else RoomIcons.Save,
                    lString(R.string.hadith_bookmark_cd),
                    onToggleBookmark,
                    Modifier.testTag("hadith_detail_bookmark"),
                    selected = bookmarked
                )
            }
            if (detail.arabicText.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = withPlainArabicPunctuation(detail.arabicText),
                        fontFamily = resolveArabicFontFamily(preferences.arabicFontOption),
                        fontSize = (preferences.arabicFontSizeSp * 0.85f).coerceIn(20f, 34f).sp,
                        lineHeight = (preferences.arabicFontSizeSp * 1.65f).coerceIn(34f, 58f).sp,
                        color = colors.ink,
                        style = RoomType.Body.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            localeList = LocaleList("ar")
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            val quiet = listOf(detail.grade, detail.attribution).filter { it.isNotBlank() }.joinToString(", ")
            if (quiet.isNotEmpty()) Text(quiet, style = RoomType.Small, color = colors.muted)
          }
        }
        GlassCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            val colors = roomColors()
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = detail.translationText,
                    style = RoomType.Body.copy(
                        fontSize = preferences.translationFontSizeSp.sp,
                        lineHeight = (preferences.translationFontSizeSp * 1.55f).sp,
                        localeList = LocaleList(detail.languageCode)
                    ),
                    color = colors.ink,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (detail.explanation.isNotBlank()) {
            RoomHeading(lString(R.string.hadith_explanation_heading))
            Text(detail.explanation, style = RoomType.Body, color = colors.ink)
        }
        if (detail.hints.isNotEmpty()) {
            RoomHeading(lString(R.string.hadith_benefits_heading))
            detail.hints.forEach {
                Text("• $it", style = RoomType.Body, color = colors.ink, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        if (detail.wordsMeanings.isNotEmpty()) {
            RoomHeading(lString(R.string.hadith_vocabulary_heading))
            detail.wordsMeanings.forEach {
                Text("${it.word}: ${it.meaning}", style = RoomType.Body, color = colors.ink, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        Text(
            lString(R.string.hadith_source_subtitle),
            style = RoomType.Small,
            color = colors.muted,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
        )
        RoomButton(
            "HadeethEnc.com",
            { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(detail.sourceUrl))) } },
            Modifier.fillMaxWidth(),
            style = RoomButtonStyle.SECONDARY
        )
    }
}
