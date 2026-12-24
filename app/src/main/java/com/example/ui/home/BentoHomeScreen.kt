package com.example.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HideMode
import com.example.ui.components.BentoWatermarkIcon
import com.example.ui.components.BentoWatermarkKind
import com.example.ui.components.GlassTintTone
import com.example.ui.components.LocalGlassTunerState
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.components.PaperBackgroundStyle
import com.example.ui.components.PaperGrainBackground
import com.example.ui.components.SquircleShape
import com.example.ui.components.opticalGlassBackdropSource
import com.example.ui.components.rememberIkhfaInkColors
import com.example.ui.components.rememberOpticalGlassBackdrop
import com.example.ui.localization.lString

data class BentoHomeUiState(
    val lastReadSurahNumber: Int?,
    val lastReadSurahName: String?,
    val lastReadAyah: Int?,
    val dueReviewCount: Int,
    val streakDays: Int,
    val activeHideMode: HideMode,
    val whisperHintsEnabled: Boolean,
    val juz30PuzzleStars: Int,
    val savedHadithCount: Int,
    val offlineHadithCount: Int
)

@Composable
fun BentoHomeScreen(
    uiState: BentoHomeUiState,
    onOpenQuranHub: () -> Unit,
    onResumeReading: () -> Unit,
    onOpenMemorizationHub: () -> Unit,
    onOpenPracticeHub: () -> Unit,
    onOpenGamesHub: () -> Unit,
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
    val mutedInk = if (useLightInk) Color.White.copy(alpha = 0.78f) else inkColors.inkMuted
    val hairlineInk = if (useLightInk) Color.White.copy(alpha = 0.16f) else inkColors.inkRule
    val cardUseLightInk = tuner?.cardUsesLightInk(useLightInk) ?: useLightInk
    val cardPrimaryInk = if (cardUseLightInk) Color.White else Color(0xFF141619)
    val cardMutedInk = if (cardUseLightInk) Color.White.copy(alpha = 0.78f) else Color(0xFF141619).copy(alpha = 0.68f)
    val cardHairlineInk = if (cardUseLightInk) Color.White.copy(alpha = 0.16f) else Color(0xFF141619).copy(alpha = 0.14f)
    val cardWatermarkTint = if (cardUseLightInk) Color.White else Color(0xFF141619)
    val cardButtonFill = if (cardUseLightInk) {
        Color.Black.copy(alpha = 0.30f)
    } else {
        androidx.compose.ui.graphics.lerp(Color.Black, colorScheme.primary, 0.25f).copy(alpha = 0.14f)
    }
    val cardButtonContent = if (cardUseLightInk) Color.White else Color(0xFF141619)
    val cardButtonBorder = if (cardUseLightInk) {
        Color.White.copy(alpha = 0.18f)
    } else {
        colorScheme.primary.copy(alpha = 0.20f)
    }
    val cornerDp = (tuner?.cornerRadiusDp ?: 61f).dp
    val bgIconSizeDp = 80.dp
    val bgIconAlpha = 0f
    val bgIconStrokeDp = 5.2.dp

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
                iconFill = Color.Black.copy(alpha = 0.50f),
                orbIconTint = cardPrimaryInk,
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
            val scrollState = rememberScrollState()

            val quranLiveItem = if (uiState.lastReadSurahName != null && uiState.lastReadAyah != null) {
                lString(R.string.home_bento_quran_last_read, uiState.lastReadSurahName, uiState.lastReadAyah)
            } else {
                lString(R.string.home_bento_quran_start_fatihah)
            }
            val hifzLiveItem = lString(R.string.home_bento_hifz_badge, uiState.dueReviewCount, uiState.streakDays)
            val hideModeShort = hideModeDisplayLabel(uiState.activeHideMode)
            val practiceLiveItem = if (uiState.whisperHintsEnabled) {
                lString(R.string.home_bento_practice_badge_whisper, hideModeShort)
            } else {
                hideModeShort
            }
            val gamesLiveItem = lString(R.string.home_bento_games_badge, uiState.juz30PuzzleStars)
            val hadithLiveItem = if (uiState.savedHadithCount > 0) {
                lString(
                    R.string.home_bento_hadith_badge_saved,
                    uiState.savedHadithCount,
                    uiState.offlineHadithCount
                )
            } else {
                lString(R.string.home_bento_hadith_badge_offline, uiState.offlineHadithCount)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isTablet) {
                        // Row 1 (3-column tablet grid): Hero (2 cols) + Memorization & Map (1 col)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BentoQuranHeroCard(
                                liveItem = quranLiveItem,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                buttonFill = cardButtonFill,
                                buttonContent = cardButtonContent,
                                buttonBorder = cardButtonBorder,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onCardClick = onOpenQuranHub,
                                onResumeClick = onResumeReading,
                                modifier = Modifier
                                    .weight(2f)
                                    .fillMaxHeight()
                            )
                            BentoFeatureCard(
                                title = lString(R.string.home_bento_hifz_title),
                                subtitle = lString(R.string.home_bento_hifz_subtitle),
                                liveItem = hifzLiveItem,
                                watermarkKind = BentoWatermarkKind.MEMORIZATION,
                                hairlineColor = cardHairlineInk,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                iconTint = cardWatermarkTint,
                                badgeTextColor = cardPrimaryInk,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onClick = onOpenMemorizationHub,
                                testTag = "bento_card_memorization",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        // Row 2 (3-column tablet grid): Practice + Games + Hadith
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BentoFeatureCard(
                                title = lString(R.string.home_bento_practice_title),
                                subtitle = lString(R.string.home_bento_practice_subtitle),
                                liveItem = practiceLiveItem,
                                watermarkKind = BentoWatermarkKind.PRACTICE,
                                hairlineColor = cardHairlineInk,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                iconTint = cardWatermarkTint,
                                badgeTextColor = cardPrimaryInk,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onClick = onOpenPracticeHub,
                                testTag = "bento_card_practice",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            BentoFeatureCard(
                                title = lString(R.string.home_bento_games_title),
                                subtitle = lString(R.string.home_bento_games_subtitle),
                                liveItem = gamesLiveItem,
                                watermarkKind = BentoWatermarkKind.GAMES,
                                hairlineColor = cardHairlineInk,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                iconTint = cardWatermarkTint,
                                badgeTextColor = cardPrimaryInk,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onClick = onOpenGamesHub,
                                testTag = "bento_card_games",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            BentoFeatureCard(
                                title = lString(R.string.home_bento_hadith_title),
                                subtitle = lString(R.string.home_bento_hadith_subtitle),
                                liveItem = hadithLiveItem,
                                watermarkKind = BentoWatermarkKind.HADITH,
                                hairlineColor = cardHairlineInk,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                iconTint = cardWatermarkTint,
                                badgeTextColor = cardPrimaryInk,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onClick = onOpenHadithHub,
                                testTag = "bento_card_hadith",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        // Phone (< 600.dp): 2-column grid — Hero (2 cols), then 2×2 balanced pairs
                        BentoQuranHeroCard(
                            liveItem = quranLiveItem,
                            contentColor = cardPrimaryInk,
                            subtitleColor = cardMutedInk,
                            buttonFill = cardButtonFill,
                            buttonContent = cardButtonContent,
                            buttonBorder = cardButtonBorder,
                            cornerRadius = cornerDp,
                            bgIconSize = bgIconSizeDp,
                            bgIconAlpha = bgIconAlpha,
                            bgIconStroke = bgIconStrokeDp,
                            backdrop = paperBackdrop,
                            onCardClick = onOpenQuranHub,
                            onResumeClick = onResumeReading,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BentoFeatureCard(
                                title = lString(R.string.home_bento_hifz_title),
                                subtitle = lString(R.string.home_bento_hifz_subtitle),
                                liveItem = hifzLiveItem,
                                watermarkKind = BentoWatermarkKind.MEMORIZATION,
                                hairlineColor = cardHairlineInk,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                iconTint = cardWatermarkTint,
                                badgeTextColor = cardPrimaryInk,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onClick = onOpenMemorizationHub,
                                testTag = "bento_card_memorization",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            BentoFeatureCard(
                                title = lString(R.string.home_bento_practice_title),
                                subtitle = lString(R.string.home_bento_practice_subtitle),
                                liveItem = practiceLiveItem,
                                watermarkKind = BentoWatermarkKind.PRACTICE,
                                hairlineColor = cardHairlineInk,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                iconTint = cardWatermarkTint,
                                badgeTextColor = cardPrimaryInk,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onClick = onOpenPracticeHub,
                                testTag = "bento_card_practice",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BentoFeatureCard(
                                title = lString(R.string.home_bento_games_title),
                                subtitle = lString(R.string.home_bento_games_subtitle),
                                liveItem = gamesLiveItem,
                                watermarkKind = BentoWatermarkKind.GAMES,
                                hairlineColor = cardHairlineInk,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                iconTint = cardWatermarkTint,
                                badgeTextColor = cardPrimaryInk,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onClick = onOpenGamesHub,
                                testTag = "bento_card_games",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            BentoFeatureCard(
                                title = lString(R.string.home_bento_hadith_title),
                                subtitle = lString(R.string.home_bento_hadith_subtitle),
                                liveItem = hadithLiveItem,
                                watermarkKind = BentoWatermarkKind.HADITH,
                                hairlineColor = cardHairlineInk,
                                contentColor = cardPrimaryInk,
                                subtitleColor = cardMutedInk,
                                iconTint = cardWatermarkTint,
                                badgeTextColor = cardPrimaryInk,
                                cornerRadius = cornerDp,
                                bgIconSize = bgIconSizeDp,
                                bgIconAlpha = bgIconAlpha,
                                bgIconStroke = bgIconStrokeDp,
                                backdrop = paperBackdrop,
                                onClick = onOpenHadithHub,
                                testTag = "bento_card_hadith",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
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
private fun BentoStickyTopBar(
    backdrop: OpticalGlassBackdrop,
    inkColor: Color,
    mutedInkColor: Color,
    hairlineColor: Color,
    iconFill: Color,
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = iconFill,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_notification_ikhfa),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = lString(R.string.home_brand_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = inkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lString(R.string.home_brand_tagline),
                            style = MaterialTheme.typography.labelMedium,
                            color = mutedInkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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

@Composable
private fun BentoQuranHeroCard(
    liveItem: String,
    contentColor: Color,
    subtitleColor: Color,
    buttonFill: Color,
    buttonContent: Color = Color.White,
    buttonBorder: Color = Color.White.copy(alpha = 0.22f),
    cornerRadius: androidx.compose.ui.unit.Dp,
    bgIconSize: androidx.compose.ui.unit.Dp,
    bgIconAlpha: Float,
    bgIconStroke: androidx.compose.ui.unit.Dp,
    backdrop: OpticalGlassBackdrop,
    onCardClick: () -> Unit,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = remember(cornerRadius) { SquircleShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bentoHeroScale"
    )

    OpticalGlassSurface(
        shape = cardShape,
        cornerRadius = cornerRadius,
        preset = OpticalGlassPreset.VELLUM,
        accentTint = null,
        borderTint = null,
        backdrop = backdrop,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("bento_card_quran")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White),
                    role = Role.Button,
                    onClick = onCardClick
                )
        ) {
            // Watermark icons intentionally removed for clean minimalist Bento cards

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BentoLiveItemPill(
                        text = liveItem,
                        textColor = contentColor
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = lString(R.string.home_bento_quran_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = contentColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lString(R.string.home_bento_quran_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = subtitleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Resume Circular Orb (>= 48.dp touch target) — translucent glass fill matching top-bar orbs
                    val resumeInteraction = remember { MutableInteractionSource() }
                    val resumeCd = lString(R.string.home_bento_quran_resume_cta)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = resumeInteraction,
                                indication = ripple(bounded = true, color = buttonContent),
                                role = Role.Button,
                                onClick = onResumeClick
                            )
                            .semantics { contentDescription = resumeCd }
                            .testTag("bento_quran_resume_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = buttonFill,
                            contentColor = buttonContent,
                            border = BorderStroke(0.9.dp, buttonBorder),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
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
private fun BentoFeatureCard(
    title: String,
    subtitle: String,
    liveItem: String,
    watermarkKind: BentoWatermarkKind,
    hairlineColor: Color,
    contentColor: Color,
    subtitleColor: Color,
    iconTint: Color,
    badgeTextColor: Color,
    cornerRadius: androidx.compose.ui.unit.Dp,
    bgIconSize: androidx.compose.ui.unit.Dp,
    bgIconAlpha: Float,
    bgIconStroke: androidx.compose.ui.unit.Dp,
    backdrop: OpticalGlassBackdrop,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val cardShape = remember(cornerRadius) { SquircleShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bentoCardScale"
    )

    OpticalGlassSurface(
        shape = cardShape,
        cornerRadius = cornerRadius,
        preset = OpticalGlassPreset.VELLUM,
        accentTint = null,
        borderTint = null,
        backdrop = backdrop,
        modifier = modifier
            .heightIn(min = 158.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White),
                    role = Role.Button,
                    onClick = onClick
                )
        ) {
            // Watermark icons intentionally removed for clean minimalist Bento cards

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Spacer(modifier = Modifier.height(34.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = hairlineColor
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = liveItem,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    ),
                    color = badgeTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun BentoLiveItemPill(
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val inkColors = rememberIkhfaInkColors(colorScheme)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (inkColors.isDark) {
            Color.Black.copy(alpha = 0.26f)
        } else {
            androidx.compose.ui.graphics.lerp(Color.Black, colorScheme.primary, 0.25f).copy(alpha = 0.11f)
        },
        border = BorderStroke(
            0.8.dp,
            if (inkColors.isDark) Color.White.copy(alpha = 0.14f) else colorScheme.primary.copy(alpha = 0.16f)
        ),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun hideModeDisplayLabel(mode: HideMode): String = when (mode) {
    HideMode.SHOW_ALL -> lString(R.string.hide_mode_show_all)
    HideMode.HIDE_UPCOMING -> lString(R.string.hide_mode_upcoming)
    HideMode.HIDE_WHOLE_AYAH -> lString(R.string.hide_mode_whole_ayah)
    HideMode.FIRST_LETTER_ONLY -> lString(R.string.hide_mode_first_letter)
    HideMode.SMART_FADE -> lString(R.string.hide_mode_smart_fade)
    HideMode.TRANSITION_DRILL -> lString(R.string.hide_mode_transitions)
}
