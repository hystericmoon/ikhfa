package com.example.ui.recite

import android.content.Intent
import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillButton
import com.example.ui.components.SquircleShape
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.components.rememberQuranDrawText
import com.example.ui.components.resolveArabicFontFamily
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lString
import com.example.ui.theme.recitationStatusColors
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
                append("\n• ${surah.number}:$ayahNum — $words")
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
    onJumpToAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onNextFadePass: () -> Unit,
    onPracticeAgain: () -> Unit,
    onBackToReader: () -> Unit,
    onOpenFootnote: (ayah: Int, entries: List<FootnoteEntry>, selectedNumber: String) -> Unit,
    onOpenAboutTranslation: (TranslationMeta) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = rememberGlassChromeTokens()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusColors = recitationStatusColors
    val formattedDuration = String.format(
        Locale.US,
        "%02d:%02d",
        elapsedSeconds / 60,
        elapsedSeconds % 60
    )

    val mistakesByAyah = snapshot.mistakes.groupBy { it.ayah }.toSortedMap()

    val shareTitle = lString(R.string.tasmi_share_chooser)
    // The in-app language's resources, so the shared report follows it rather than the device's.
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
            .widthIn(max = 720.dp)
            .testTag("session_summary_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = navBarBottom + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "summary_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = lString(R.string.summary_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.primaryInk
                    )
                    Text(
                        text = "${surah.transliteration} · ${lString(R.string.recite_range_label, startAyah, endAyah)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.mutedInk
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Teacher / Partner Tasmi' Sheet Share button
                GlassPillButton(
                    text = lString(R.string.tasmi_share_btn),
                    leadingIcon = Icons.Outlined.Share,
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
                    testTag = "summary_share_tasmi_btn"
                )
            }
        }

        item(key = "summary_metrics") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    label = lString(R.string.summary_accuracy),
                    value = "${snapshot.accuracyPercent}%",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MetricCard(
                    label = lString(R.string.summary_duration),
                    value = formattedDuration,
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = tokens.accentInk,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MetricCard(
                    label = lString(R.string.summary_hints),
                    value = snapshot.hintsUsed.toString(),
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        item(key = "summary_counts") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusCountPill(
                    icon = Icons.Filled.CheckCircle,
                    text = lString(R.string.summary_correct_label, snapshot.correctCount),
                    containerColor = statusColors.correctContainer,
                    contentColor = statusColors.correctText
                )
                StatusCountPill(
                    icon = Icons.Filled.SkipNext,
                    text = lString(R.string.summary_skipped_label, snapshot.skippedCount),
                    containerColor = statusColors.skippedContainer,
                    contentColor = statusColors.skippedText
                )
                StatusCountPill(
                    icon = Icons.Filled.Close,
                    text = lString(R.string.summary_wrong_label, snapshot.wrongCount),
                    containerColor = statusColors.wrongContainer,
                    contentColor = statusColors.wrongText
                )
                if (hesitationCount > 0) {
                    StatusCountPill(
                        icon = Icons.Outlined.HourglassTop,
                        text = lString(R.string.summary_hesitations_label, hesitationCount),
                        containerColor = tokens.activeFill,
                        contentColor = tokens.activeContent
                    )
                }
            }
        }

        // Continue remaining ayat when reciting a partial Surah range
        if (endAyah < surah.ayahCount && onContinueNextRange != null) {
            item(key = "continue_remaining_ayat") {
                GlassPillButton(
                    text = lString(R.string.summary_continue_remaining, endAyah + 1, surah.ayahCount),
                    leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                    selected = true,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                    onClick = onContinueNextRange,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "summary_continue_remaining_btn"
                )
            }
        }

        // Smart Fade next-pass prompt
        if (hideMode == HideMode.SMART_FADE && smartFadeLevel < SmartFadePlanner.MAX_LEVEL) {
            item(key = "smart_fade_next_pass") {
                GlassPillButton(
                    text = lString(R.string.smart_fade_next_pass_btn, smartFadeLevel + 1),
                    leadingIcon = Icons.Outlined.AutoAwesome,
                    selected = true,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                    onClick = onNextFadePass,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "summary_next_fade_btn"
                )
            }
        }

        item(key = "mistakes_heading") {
            HorizontalDivider(color = tokens.hairlineInk)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = lString(R.string.summary_mistakes_heading),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.primaryInk
            )
        }

        if (mistakesByAyah.isEmpty()) {
            item(key = "no_mistakes") {
                GlassCard(
                    cornerRadius = 24.dp,
                    accentTint = statusColors.correctText,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = statusColors.correctText
                        )
                        Text(
                            text = lString(R.string.summary_no_mistakes),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.cardPrimaryInk
                        )
                    }
                }
            }
        } else {
            items(
                items = mistakesByAyah.entries.toList(),
                key = { it.key }
            ) { (ayahNum, ayahMistakes) ->
                MistakeAyahCard(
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

        item(key = "summary_actions") {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassPillButton(
                    text = lString(R.string.summary_practice_again),
                    leadingIcon = Icons.Outlined.Replay,
                    onClick = onPracticeAgain,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    modifier = Modifier.weight(1f),
                    testTag = "summary_practice_again_btn"
                )

                GlassPillButton(
                    text = lString(R.string.summary_back_to_reader),
                    emphasized = true,
                    onClick = onBackToReader,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    modifier = Modifier.weight(1f),
                    testTag = "summary_back_to_reader_btn"
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    val tokens = rememberGlassChromeTokens()
    GlassCard(
        cornerRadius = 24.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                icon?.invoke()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.cardMutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.cardPrimaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusCountPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MistakeAyahCard(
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
    val tokens = rememberGlassChromeTokens()
    val statusColors = recitationStatusColors
    val arabicFontFamily = resolveArabicFontFamily(arabicFontOption)

    GlassCard(
        cornerRadius = 26.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mistake_ayah_card_$ayahNumber")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$surahNumber:$ayahNumber · ${lString(R.string.reader_ayah_label, ayahNumber)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.cardPrimaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                GlassPillButton(
                    text = lString(R.string.summary_jump_to_ayah),
                    leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                    selected = true,
                    onClick = onJumpToAyah,
                    testTag = "jump_to_ayah_$ayahNumber"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    mistakes.forEach { mistake ->
                        val isWrong = mistake.status == WordStatus.WRONG
                        val bg = if (isWrong) statusColors.wrongContainer else statusColors.skippedContainer
                        val fg = if (isWrong) statusColors.wrongText else statusColors.skippedText
                        val icon = if (isWrong) Icons.Filled.Close else Icons.Filled.SkipNext
                        val statusLabel = if (isWrong) {
                            lString(R.string.recite_word_status_wrong)
                        } else {
                            lString(R.string.recite_word_status_skipped)
                        }

                        Surface(
                            shape = SquircleShape(14.dp),
                            color = bg,
                            border = BorderStroke(0.8.dp, fg.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = rememberQuranDrawText(
                                        QuranScriptFormatter.format(mistake.displayWord, scriptStyle),
                                        arabicFontOption,
                                        scriptStyle
                                    ),
                                    fontFamily = arabicFontFamily,
                                    fontSize = 22.sp,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        letterSpacing = 0.sp,
                                        localeList = LocaleList("ar")
                                    ),
                                    color = fg
                                )
                                Icon(
                                    imageVector = icon,
                                    contentDescription = statusLabel,
                                    tint = fg,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (translation != null && translationMeta != null) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = tokens.cardHairlineInk)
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
