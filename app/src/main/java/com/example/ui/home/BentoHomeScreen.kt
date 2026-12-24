package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.memorization.ReviewQueueItem
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChromeTokens
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.components.PaperBackgroundStyle
import com.example.ui.components.PaperGrainBackground
import com.example.ui.components.opticalGlassBackdropSource
import com.example.ui.components.rememberGlassChromeTokens
import com.example.ui.components.rememberIkhfaInkColors
import com.example.ui.components.rememberOpticalGlassBackdrop
import com.example.ui.localization.lString
import com.example.ui.theme.BrandGold

data class BentoHomeUiState(
    val lastReadSurahNumber: Int?,
    val lastReadSurahName: String?,
    val lastReadAyah: Int?,
    val dueReviewCount: Int,
    val firstDueReview: ReviewQueueItem?,
    val firstDueSurahName: String?,
    val streakDays: Int,
    val savedHadithCount: Int,
    val offlineHadithCount: Int
)

private val HomeCardCorner = 28.dp

@Composable
fun BentoHomeScreen(
    uiState: BentoHomeUiState,
    onOpenQuranHub: () -> Unit,
    onResumeReading: () -> Unit,
    onStartReview: (surahNumber: Int, startAyah: Int, endAyah: Int) -> Unit,
    onOpenMemorizationHub: () -> Unit,
    onOpenPracticeHub: () -> Unit,
    onOpenHadithHub: () -> Unit,
    onOpenSettingsHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val inkColors = rememberIkhfaInkColors(colorScheme)
    val paperBackdrop = rememberOpticalGlassBackdrop()
    val tuner = LocalGlassTunerState.current
    val bgStyle = tuner?.backgroundStyle ?: PaperBackgroundStyle.CLEAN_PAPER
    val useLightInk = inkColors.isDark || bgStyle == PaperBackgroundStyle.NOIR_MIST
    val primaryInk = if (useLightInk) Color.White else inkColors.ink
    val mutedInk = if (useLightInk) Color.White.copy(alpha = 0.78f) else inkColors.ink.copy(alpha = 0.78f)
    val hairlineInk = if (useLightInk) Color.White.copy(alpha = 0.16f) else inkColors.inkRule
    val tokens = rememberGlassChromeTokens()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("bento_home_screen")
    ) {
        // Grainy mushaf/rag paper surface recorded for sibling glass refraction
        PaperGrainBackground(
            style = bgStyle,
            grainAlpha = tuner?.grainAlpha ?: 0.45f,
            showWatermark = tuner?.showWatermark ?: false,
            modifier = Modifier
                .fillMaxSize()
                .opticalGlassBackdropSource(paperBackdrop)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            BentoStickyTopBar(
                backdrop = paperBackdrop,
                inkColor = primaryInk,
                mutedInkColor = mutedInk,
                hairlineColor = hairlineInk,
                orbIconTint = tokens.cardPrimaryInk,
                onToggleTuner = tuner?.let { t -> { t.showPanel = !t.showPanel } },
                onOpenSettings = onOpenSettingsHub
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                val isTablet = maxWidth >= 600.dp
                val today = chooseTodayCard(uiState)
                val todayCard: @Composable (Modifier) -> Unit = { cardModifier ->
                    TodayCard(
                        today = today,
                        onClick = when (today) {
                            is TodayCardState.Review -> {
                                val item = today.item
                                if (item != null) {
                                    { onStartReview(item.surah, item.startAyah, item.endAyah) }
                                } else {
                                    onOpenMemorizationHub
                                }
                            }
                            is TodayCardState.Continue, TodayCardState.Start -> onResumeReading
                        },
                        onResumeReading = onResumeReading,
                        modifier = cardModifier
                    )
                }
                val destinations: @Composable (Modifier) -> Unit = { cardModifier ->
                    DestinationsCard(
                        uiState = uiState,
                        todayShowsLastRead = today is TodayCardState.Continue ||
                            (today as? TodayCardState.Review)?.resume != null,
                        backdrop = paperBackdrop,
                        tokens = tokens,
                        onOpenQuranHub = onOpenQuranHub,
                        onOpenMemorizationHub = onOpenMemorizationHub,
                        onOpenPracticeHub = onOpenPracticeHub,
                        onOpenHadithHub = onOpenHadithHub,
                        modifier = cardModifier
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 12.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val widthCap = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                    if (isTablet) {
                        Row(
                            modifier = widthCap,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            todayCard(Modifier.weight(1f))
                            destinations(Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            modifier = widthCap,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            todayCard(Modifier.fillMaxWidth())
                            destinations(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoStickyTopBar(
    backdrop: OpticalGlassBackdrop,
    inkColor: Color,
    mutedInkColor: Color,
    hairlineColor: Color,
    orbIconTint: Color = Color.White,
    onToggleTuner: (() -> Unit)?,
    onOpenSettings: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val settingsCd = lString(R.string.home_settings_cd)
    val glassStyleCd = lString(R.string.home_glass_style_cd)

    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_sticky_top_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    NunMark(lineColor = colorScheme.primary, modifier = Modifier.size(34.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = lString(R.string.home_brand_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = inkColor
                        )
                        Text(
                            text = lString(R.string.home_brand_tagline),
                            style = MaterialTheme.typography.labelMedium,
                            color = mutedInkColor
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onToggleTuner != null) {
                        val tunerInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = tunerInteraction,
                                    indication = ripple(bounded = true, color = Color.White),
                                    role = Role.Button,
                                    onClick = onToggleTuner
                                )
                                .semantics { contentDescription = glassStyleCd }
                                .testTag("home_glass_tuner_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            OpticalGlassSurface(
                                shape = CircleShape,
                                cornerRadius = 20.dp,
                                preset = OpticalGlassPreset.CRYSTAL,
                                backdrop = backdrop,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = orbIconTint,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 40.dp Crystal optical-glass Settings orb inside >= 48.dp touch target
                    val settingsInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = settingsInteraction,
                                indication = ripple(bounded = true, color = colorScheme.primary),
                                role = Role.Button,
                                onClick = onOpenSettings
                            )
                            .semantics { contentDescription = settingsCd }
                            .testTag("home_settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        OpticalGlassSurface(
                            shape = CircleShape,
                            cornerRadius = 20.dp,
                            preset = OpticalGlassPreset.CRYSTAL,
                            backdrop = backdrop,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    tint = orbIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = hairlineColor
            )
        }
    }
}

/** The brand's nun. Decorative: the title beside it carries the name. */
@Composable
private fun NunMark(lineColor: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Icon(
            painter = painterResource(R.drawable.ic_nun_line),
            contentDescription = null,
            tint = lineColor,
            modifier = Modifier.fillMaxSize()
        )
        Icon(
            painter = painterResource(R.drawable.ic_nun_dot),
            contentDescription = null,
            tint = BrandGold,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** "3 due · 4-day streak"; the streak is left out at zero. */
@Composable
private fun dueLine(dueCount: Int, streakDays: Int): String {
    val due = if (dueCount > 0) {
        lString(R.string.home_due_count, dueCount)
    } else {
        lString(R.string.home_today_nothing_due)
    }
    return if (streakDays > 0) "$due · ${lString(R.string.widget_streak_days, streakDays)}" else due
}

@Composable
private fun TodayCard(
    today: TodayCardState,
    onClick: () -> Unit,
    onResumeReading: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    // A dark theme's primary is its light accent: right for the button, glaring as a whole card.
    val isDark = colorScheme.background.luminance() < 0.5f
    val cardColor = if (isDark) colorScheme.primaryContainer else colorScheme.primary
    val cardContent = if (isDark) colorScheme.onPrimaryContainer else colorScheme.onPrimary
    val buttonColor = if (isDark) colorScheme.primary else colorScheme.onPrimary
    val buttonContent = if (isDark) colorScheme.onPrimary else colorScheme.primary
    val title: String
    val line: String
    val action: String
    when (today) {
        is TodayCardState.Review -> {
            val item = today.item
            title = when {
                item == null || today.surahName == null ->
                    lString(R.string.home_today_due_for_review, today.dueCount)
                item.startAyah == item.endAyah ->
                    lString(R.string.home_today_review_ayah, today.surahName, item.startAyah)
                else ->
                    lString(R.string.home_today_review_range, today.surahName, item.startAyah, item.endAyah)
            }
            line = dueLine(today.dueCount, today.streakDays)
            action = lString(R.string.home_today_start_review)
        }
        is TodayCardState.Continue -> {
            title = lString(R.string.home_today_continue, today.place.label)
            line = dueLine(0, today.streakDays)
            action = lString(R.string.home_bento_quran_resume_cta)
        }
        TodayCardState.Start -> {
            title = lString(R.string.home_today_start_title)
            line = lString(R.string.home_today_start_line)
            action = lString(R.string.home_today_start_reading)
        }
    }

    Surface(
        shape = RoundedCornerShape(HomeCardCorner),
        color = cardColor,
        contentColor = cardContent,
        modifier = modifier.testTag("home_today_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // The mark shares a row with the short label only, so no text can run under it.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = lString(R.string.home_today_label),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    painter = painterResource(R.drawable.ic_notification_ikhfa),
                    contentDescription = null,
                    tint = cardContent.copy(alpha = 0.55f),
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = line, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonColor,
                    contentColor = buttonContent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("home_today_button")
            ) {
                Text(
                    text = action,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
            }
            // Reading stays one tap away on days with reviews due.
            val resume = (today as? TodayCardState.Review)?.resume
            if (resume != null) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onResumeReading,
                    colors = ButtonDefaults.textButtonColors(contentColor = cardContent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("home_today_resume")
                ) {
                    Text(
                        text = lString(R.string.home_today_continue, resume.label),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationsCard(
    uiState: BentoHomeUiState,
    todayShowsLastRead: Boolean,
    backdrop: OpticalGlassBackdrop,
    tokens: GlassChromeTokens,
    onOpenQuranHub: () -> Unit,
    onOpenMemorizationHub: () -> Unit,
    onOpenPracticeHub: () -> Unit,
    onOpenHadithHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quranStatus = if (
        !todayShowsLastRead && uiState.lastReadSurahName != null && uiState.lastReadAyah != null
    ) {
        lString(R.string.home_bento_quran_last_read, uiState.lastReadSurahName, uiState.lastReadAyah)
    } else {
        lString(R.string.home_bento_quran_subtitle)
    }
    val hifzStatus = dueLine(uiState.dueReviewCount, uiState.streakDays)
    val hadithStatus = if (uiState.savedHadithCount > 0) {
        lString(R.string.home_bento_hadith_badge_saved, uiState.savedHadithCount, uiState.offlineHadithCount)
    } else {
        lString(R.string.home_bento_hadith_badge_offline, uiState.offlineHadithCount)
    }

    GlassCard(
        cornerRadius = HomeCardCorner,
        backdrop = backdrop,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DestinationRow(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                title = lString(R.string.home_bento_quran_title),
                status = quranStatus,
                tokens = tokens,
                testTag = "bento_card_quran",
                onClick = onOpenQuranHub
            )
            HorizontalDivider(thickness = 0.75.dp, color = tokens.cardHairlineInk)
            DestinationRow(
                icon = Icons.Rounded.GridView,
                title = lString(R.string.home_bento_hifz_title),
                status = hifzStatus,
                tokens = tokens,
                testTag = "bento_card_memorization",
                onClick = onOpenMemorizationHub
            )
            HorizontalDivider(thickness = 0.75.dp, color = tokens.cardHairlineInk)
            DestinationRow(
                icon = Icons.Rounded.Mic,
                title = lString(R.string.home_bento_practice_title),
                status = lString(R.string.home_bento_practice_subtitle),
                tokens = tokens,
                testTag = "bento_card_practice",
                onClick = onOpenPracticeHub
            )
            HorizontalDivider(thickness = 0.75.dp, color = tokens.cardHairlineInk)
            DestinationRow(
                icon = Icons.Rounded.Book,
                title = lString(R.string.home_bento_hadith_title),
                status = hadithStatus,
                tokens = tokens,
                testTag = "bento_card_hadith",
                onClick = onOpenHadithHub
            )
        }
    }
}

@Composable
private fun DestinationRow(
    icon: ImageVector,
    title: String,
    status: String,
    tokens: GlassChromeTokens,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.cardPrimaryInk
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.cardMutedInk
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = tokens.cardMutedInk,
            modifier = Modifier.size(20.dp)
        )
    }
}
