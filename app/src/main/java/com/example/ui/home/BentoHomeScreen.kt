package com.example.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.memorization.ReviewQueueItem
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
    val offlineHadithCount: Int,
    val juzStrengths: List<JuzStrength> = List(30) { JuzStrength.UNTOUCHED }
)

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

            val today = chooseTodayCard(uiState)
            HomeCardsRow(
                uiState = uiState,
                today = today,
                onToday = when (today) {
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
                onOpenQuranHub = onOpenQuranHub,
                onOpenMemorizationHub = onOpenMemorizationHub,
                onOpenPracticeHub = onOpenPracticeHub,
                onOpenHadithHub = onOpenHadithHub,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp)
            )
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
