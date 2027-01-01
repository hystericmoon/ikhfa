package com.example.ui.recite

import android.content.Intent
import android.content.res.Resources
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.align.AlignmentSnapshot
import com.example.align.RecitationMistake
import com.example.align.SmartFadePlanner
import com.example.align.WordStatus
import com.example.data.ArabicFontOption
import com.example.data.AyahTranslation
import com.example.data.FootnoteEntry
import com.example.data.HideMode
import com.example.data.QuranScriptFormatter
import com.example.data.ScriptStyle
import com.example.data.SurahInfo
import com.example.data.TranslationMeta
import com.example.ui.components.AyahTranslationBlock
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lPlural
import com.example.ui.localization.lString
import com.example.ui.room.LocalRoomBottomSpace
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomContentTop
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomType
import com.example.ui.room.drawGem
import com.example.ui.room.roomColors
import com.example.ui.share.MilestoneCardData
import com.example.ui.share.MilestoneShareCard
import java.util.Locale

/** Plain-text session report for the share sheet, in the language of [res]. */
internal fun buildTasmiShareReport(
    res: Resources,
    surah: SurahInfo,
    startAyah: Int,
    endAyah: Int,
    snapshot: AlignmentSnapshot,
    formattedDuration: String,
    hesitationCount: Int
): String {
    val mistakes = if (snapshot.mistakes.isEmpty()) {
        res.getString(R.string.share_session_report_mistakes_none)
    } else {
        buildString {
            append(res.getString(R.string.share_session_report_mistakes_heading))
            snapshot.mistakes.groupBy { it.ayah }.toSortedMap().forEach { (ayahNum, list) ->
                val words = list.joinToString(" ، ") { mistake ->
                    val status = res.getString(
                        if (mistake.status == WordStatus.SKIPPED) {
                            R.string.recite_word_status_skipped
                        } else {
                            R.string.recite_word_status_wrong
                        }
                    )
                    "${mistake.displayWord} (${status.lowercase(res.configuration.locales[0])})"
                }
                append("\n• ${surah.number}:$ayahNum · $words")
            }
        }
    }
    return res.getString(
        R.string.share_session_report_body,
        surah.transliteration,
        surah.arabicName,
        startAyah,
        endAyah,
        snapshot.accuracyPercent,
        formattedDuration,
        snapshot.correctCount,
        snapshot.skippedCount,
        snapshot.wrongCount,
        snapshot.hintsUsed,
        hesitationCount,
        mistakes
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionSummaryView(
    surah: SurahInfo,
    startAyah: Int,
    endAyah: Int,
    hideMode: HideMode,
    smartFadeLevel: Int,
    hesitationCount: Int,
    snapshot: AlignmentSnapshot,
    elapsedSeconds: Long,
    translations: Map<Int, AyahTranslation>,
    translationMeta: TranslationMeta?,
    translationFontSizeSp: Float,
    arabicFontOption: ArabicFontOption = ArabicFontOption.AMIRI_QURAN,
    scriptStyle: ScriptStyle = ScriptStyle.UTHMANI,
    onContinueNextRange: (() -> Unit)? = null,
    onRepeatWeakRange: ((startAyah: Int, endAyah: Int) -> Unit)? = null,
    onJumpToAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onNextFadePass: () -> Unit,
    onPracticeAgain: () -> Unit,
    onBackToReader: () -> Unit,
    onOpenFootnote: (ayah: Int, entries: List<FootnoteEntry>, selectedNumber: String) -> Unit,
    onOpenAboutTranslation: (TranslationMeta) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = roomColors()
    val arabicFontFamily = resolveArabicFontFamily(arabicFontOption)
    val formattedDuration = String.format(
        Locale.US,
        "%02d:%02d",
        elapsedSeconds / 60,
        elapsedSeconds % 60
    )

    val mistakesByAyah = remember(snapshot.mistakes) {
        snapshot.mistakes.groupBy { it.ayah }.toSortedMap()
    }
    val weakRange = remember(mistakesByAyah) {
        if (mistakesByAyah.isEmpty()) null else mistakesByAyah.firstKey() to mistakesByAyah.lastKey()
    }

    val shareTitle = lString(R.string.tasmi_share_chooser)
    val localizedResources = LocalLocalizedResources.current
    val buildTasmiReport = {
        buildTasmiShareReport(
            res = localizedResources,
            surah = surah,
            startAyah = startAyah,
            endAyah = endAyah,
            snapshot = snapshot,
            formattedDuration = formattedDuration,
            hesitationCount = hesitationCount
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("session_summary_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = RoomContentTop,
            bottom = 16.dp + LocalRoomBottomSpace.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Accuracy in large type + duration, hints, and Tasmi' share
        item(key = "summary_header") {
            GlassCard(Modifier.fillMaxWidth()) {
            val colors = roomColors()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${snapshot.accuracyPercent}%",
                        style = RoomType.Title.copy(
                            fontSize = 52.sp,
                            lineHeight = 56.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = colors.ink,
                        modifier = Modifier.testTag("summary_accuracy_value")
                    )
                    Text(
                        text = "${surah.transliteration} · ${lString(R.string.recite_range_label, startAyah, endAyah)}",
                        style = RoomType.RowTitle,
                        color = colors.ink
                    )
                    Text(
                        text = "${lString(R.string.summary_duration)} $formattedDuration · ${lString(R.string.summary_hints)} ${snapshot.hintsUsed}",
                        style = RoomType.Small,
                        color = colors.muted
                    )
                }

                val cardEyebrow = lString(R.string.share_session_eyebrow)
                val cardSubtitle = "${lString(R.string.summary_duration)} $formattedDuration · ${lString(R.string.summary_hints)} ${snapshot.hintsUsed}"
                val cardHeadline = "${surah.transliteration} · ${lString(R.string.recite_range_label, startAyah, endAyah)}"
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RoomIconButton(
                        icon = RoomIcons.Tafsir,
                        contentDescription = lString(R.string.share_card_btn),
                        onClick = {
                            MilestoneShareCard.shareCard(
                                context = context,
                                data = MilestoneCardData(
                                    eyebrow = cardEyebrow,
                                    headline = cardHeadline,
                                    value = "${snapshot.accuracyPercent}%",
                                    subtitle = cardSubtitle,
                                    groundColor = colors.ground,
                                    cardColor = colors.lifted,
                                    accentColor = colors.accent,
                                    inkColor = colors.ink,
                                    mutedColor = colors.muted,
                                    goldColor = colors.gold
                                )
                            )
                        },
                        modifier = Modifier.testTag("summary_share_card_btn")
                    )
                    RoomIconButton(
                        icon = RoomIcons.Share,
                        contentDescription = lString(R.string.tasmi_share_btn),
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, localizedResources.getString(R.string.share_session_report_subject))
                                putExtra(Intent.EXTRA_TEXT, buildTasmiReport())
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, shareTitle))
                            }
                        },
                        modifier = Modifier.testTag("summary_share_tasmi_btn")
                    )
                }
            }
            }
        }

        // 2. Passage preview with slip gems in place (never overlapping Quran text)
        if (snapshot.words.isNotEmpty()) {
            item(key = "summary_passage_preview") {
                // Same inner width as before, so the words break where they did.
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    val colors = roomColors()
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            snapshot.words.take(40).forEach { word ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = rememberQuranDrawText(
                                            QuranScriptFormatter.formatWord(word.expected.displayWord, scriptStyle),
                                            arabicFontOption
                                        ),
                                        fontFamily = arabicFontFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 36.sp,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            localeList = LocaleList("ar")
                                        ),
                                        color = colors.ink
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(modifier = Modifier.height(10.dp), contentAlignment = Alignment.Center) {
                                        when (word.status) {
                                            WordStatus.WRONG -> Canvas(Modifier.size(9.dp)) {
                                                drawGem(colors.error, center, 7.5.dp.toPx())
                                            }
                                            WordStatus.SKIPPED -> Canvas(Modifier.size(9.dp)) {
                                                drawGem(colors.outline, center, 7.5.dp.toPx(), stroke = 1.5.dp.toPx())
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. One main button: "Repeat the weak ayat" when mistakes exist, else "Practice again"
        item(key = "summary_primary_cta") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (weakRange != null && onRepeatWeakRange != null) {
                    RoomButton(
                        text = lString(R.string.summary_repeat_weak),
                        onClick = { onRepeatWeakRange(weakRange.first, weakRange.second) },
                        style = RoomButtonStyle.PRIMARY,
                        icon = RoomIcons.Mic,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_repeat_weak_btn")
                    )
                }

                if (endAyah < surah.ayahCount && onContinueNextRange != null) {
                    RoomButton(
                        text = lString(R.string.summary_continue_remaining, endAyah + 1, surah.ayahCount),
                        onClick = onContinueNextRange,
                        style = if (weakRange == null) RoomButtonStyle.PRIMARY else RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.ChevronEnd,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_continue_remaining_btn")
                    )
                }

                if (hideMode == HideMode.SMART_FADE && smartFadeLevel < SmartFadePlanner.MAX_LEVEL) {
                    RoomButton(
                        text = lString(R.string.smart_fade_next_pass_btn, smartFadeLevel + 1),
                        onClick = onNextFadePass,
                        style = RoomButtonStyle.SECONDARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_next_fade_btn")
                    )
                }
            }
        }

        // 4. Word counts
        item(key = "summary_counts") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("summary_counts_row")
            ) {
                SummaryCountPill(
                    icon = RoomIcons.Check,
                    text = lString(R.string.summary_correct_label, snapshot.correctCount),
                    isError = false
                )
                SummaryCountPill(
                    icon = RoomIcons.Next,
                    text = lString(R.string.summary_skipped_label, snapshot.skippedCount),
                    isError = false
                )
                SummaryCountPill(
                    icon = RoomIcons.Close,
                    text = lString(R.string.summary_wrong_label, snapshot.wrongCount),
                    isError = snapshot.wrongCount > 0
                )
                if (hesitationCount > 0) {
                    SummaryCountPill(
                        icon = RoomIcons.Info,
                        text = lPlural(R.plurals.summary_hesitations_label, hesitationCount),
                        isError = false
                    )
                }
            }
        }

        // 5. Mistakes to review
        item(key = "mistakes_heading") {
            RoomHeading(lString(R.string.summary_mistakes_heading), Modifier.padding(horizontal = 4.dp))
        }

        if (mistakesByAyah.isEmpty()) {
            item(key = "no_mistakes") {
                GlassCard(Modifier.fillMaxWidth()) {
                val colors = roomColors()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(RoomIcons.Check, null, Modifier.size(20.dp), tint = colors.accent)
                    Text(
                        text = lString(R.string.summary_no_mistakes),
                        style = RoomType.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.ink
                    )
                }
                }
            }
        } else {
            items(
                items = mistakesByAyah.entries.toList(),
                key = { it.key }
            ) { (ayahNum, ayahMistakes) ->
                MistakeAyahRow(
                    surahNumber = surah.number,
                    ayahNumber = ayahNum,
                    mistakes = ayahMistakes,
                    arabicFontOption = arabicFontOption,
                    scriptStyle = scriptStyle,
                    translation = translations[ayahNum],
                    translationMeta = translationMeta,
                    translationFontSizeSp = translationFontSizeSp,
                    onJumpToAyah = { onJumpToAyah(surah.number, ayahNum) },
                    onOpenFootnote = onOpenFootnote,
                    onOpenAboutTranslation = onOpenAboutTranslation
                )
            }
        }

        // 6. Footer actions
        item(key = "summary_actions") {
            Spacer(modifier = Modifier.height(6.dp))
            RoomButtonRow {
                RoomButton(
                    text = lString(R.string.summary_practice_again),
                    onClick = onPracticeAgain,
                    style = RoomButtonStyle.SECONDARY,
                    icon = RoomIcons.Repeat,
                    modifier = Modifier.testTag("summary_practice_again_btn")
                )
                RoomButton(
                    text = lString(R.string.summary_back_to_reader),
                    onClick = onBackToReader,
                    style = RoomButtonStyle.PRIMARY,
                    modifier = Modifier.testTag("summary_back_to_reader_btn")
                )
            }
        }
    }
}

@Composable
private fun SummaryCountPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    isError: Boolean
) {
    val colors = roomColors()
    val surface = if (isError) {
        Modifier.background(colors.error, RoundedCornerShape(14.dp))
    } else {
        Modifier.glass(GlassRole.BUTTON, 14.dp)
    }
    val fg = if (isError) colors.onError else colors.ink
    Row(
        modifier = Modifier
            .then(surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = fg)
        Text(text = text, style = RoomType.Action, color = fg)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MistakeAyahRow(
    surahNumber: Int,
    ayahNumber: Int,
    mistakes: List<RecitationMistake>,
    arabicFontOption: ArabicFontOption,
    scriptStyle: ScriptStyle,
    translation: AyahTranslation?,
    translationMeta: TranslationMeta?,
    translationFontSizeSp: Float,
    onJumpToAyah: () -> Unit,
    onOpenFootnote: (ayah: Int, entries: List<FootnoteEntry>, selectedNumber: String) -> Unit,
    onOpenAboutTranslation: (TranslationMeta) -> Unit
) {
    val arabicFontFamily = resolveArabicFontFamily(arabicFontOption)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mistake_ayah_card_$ayahNumber")
    ) {
    val colors = roomColors()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$surahNumber:$ayahNumber · ${lString(R.string.reader_ayah_label, ayahNumber)}",
                style = RoomType.RowTitle,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            RoomButton(
                text = lString(R.string.summary_jump_to_ayah),
                onClick = onJumpToAyah,
                style = RoomButtonStyle.TEXT,
                icon = RoomIcons.ChevronEnd,
                modifier = Modifier.testTag("jump_to_ayah_$ayahNumber")
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                mistakes.forEach { mistake ->
                    val isWrong = mistake.status == WordStatus.WRONG
                    val statusLabel = if (isWrong) {
                        lString(R.string.recite_word_status_wrong)
                    } else {
                        lString(R.string.recite_word_status_skipped)
                    }
                    Row(
                        modifier = Modifier
                            .glass(GlassRole.BUTTON, 14.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = rememberQuranDrawText(
                                QuranScriptFormatter.format(mistake.displayWord, scriptStyle),
                                arabicFontOption
                            ),
                            fontFamily = arabicFontFamily,
                            fontSize = 22.sp,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                localeList = LocaleList("ar")
                            ),
                            color = colors.ink
                        )
                        Icon(
                            imageVector = if (isWrong) RoomIcons.Close else RoomIcons.Next,
                            contentDescription = statusLabel,
                            tint = if (isWrong) colors.error else colors.muted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (translation != null && translationMeta != null) {
            AyahTranslationBlock(
                translation = translation,
                meta = translationMeta,
                onOpenFootnote = onOpenFootnote,
                onOpenAboutTranslation = onOpenAboutTranslation,
                showAttribution = false,
                showFullFooterActions = false,
                translationFontSizeSp = translationFontSizeSp
            )
        }
    }
    }
}
