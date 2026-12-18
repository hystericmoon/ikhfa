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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("bento_home_screen")
    ) {
        BentoStickyTopBar(onOpenSettings = onOpenSettingsHub)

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
                                icon = Icons.Rounded.GridView,
                                containerColor = colorScheme.secondaryContainer,
                                borderColor = colorScheme.outlineVariant,
                                contentColor = colorScheme.onSecondaryContainer,
                                subtitleColor = colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                                iconBoxColor = colorScheme.surfaceContainerLowest,
                                iconTint = colorScheme.primary,
                                badgeTextColor = colorScheme.primary,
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
                                icon = Icons.Rounded.Mic,
                                containerColor = colorScheme.surfaceContainerLow,
                                borderColor = colorScheme.outlineVariant,
                                contentColor = colorScheme.onSurface,
                                subtitleColor = colorScheme.onSurfaceVariant,
                                iconBoxColor = colorScheme.primaryContainer,
                                iconTint = colorScheme.onPrimaryContainer,
                                badgeTextColor = colorScheme.primary,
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
                                icon = Icons.Rounded.Extension,
                                containerColor = colorScheme.tertiaryContainer,
                                borderColor = colorScheme.tertiary.copy(alpha = 0.45f),
                                contentColor = colorScheme.onTertiaryContainer,
                                subtitleColor = colorScheme.onTertiaryContainer.copy(alpha = 0.82f),
                                iconBoxColor = colorScheme.tertiary,
                                iconTint = colorScheme.onTertiary,
                                badgeTextColor = colorScheme.onTertiaryContainer,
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
                                icon = Icons.Rounded.AutoStories,
                                containerColor = colorScheme.surfaceContainerLow,
                                borderColor = colorScheme.outlineVariant,
                                contentColor = colorScheme.onSurface,
                                subtitleColor = colorScheme.onSurfaceVariant,
                                iconBoxColor = colorScheme.primaryContainer,
                                iconTint = colorScheme.onPrimaryContainer,
                                badgeTextColor = colorScheme.primary,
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
                                icon = Icons.Rounded.GridView,
                                containerColor = colorScheme.secondaryContainer,
                                borderColor = colorScheme.outlineVariant,
                                contentColor = colorScheme.onSecondaryContainer,
                                subtitleColor = colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                                iconBoxColor = colorScheme.surfaceContainerLowest,
                                iconTint = colorScheme.primary,
                                badgeTextColor = colorScheme.primary,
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
                                icon = Icons.Rounded.Mic,
                                containerColor = colorScheme.surfaceContainerLow,
                                borderColor = colorScheme.outlineVariant,
                                contentColor = colorScheme.onSurface,
                                subtitleColor = colorScheme.onSurfaceVariant,
                                iconBoxColor = colorScheme.primaryContainer,
                                iconTint = colorScheme.onPrimaryContainer,
                                badgeTextColor = colorScheme.primary,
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
                                icon = Icons.Rounded.Extension,
                                containerColor = colorScheme.tertiaryContainer,
                                borderColor = colorScheme.tertiary.copy(alpha = 0.45f),
                                contentColor = colorScheme.onTertiaryContainer,
                                subtitleColor = colorScheme.onTertiaryContainer.copy(alpha = 0.82f),
                                iconBoxColor = colorScheme.tertiary,
                                iconTint = colorScheme.onTertiary,
                                badgeTextColor = colorScheme.onTertiaryContainer,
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
                                icon = Icons.Rounded.AutoStories,
                                containerColor = colorScheme.surfaceContainerLow,
                                borderColor = colorScheme.outlineVariant,
                                contentColor = colorScheme.onSurface,
                                subtitleColor = colorScheme.onSurfaceVariant,
                                iconBoxColor = colorScheme.primaryContainer,
                                iconTint = colorScheme.onPrimaryContainer,
                                badgeTextColor = colorScheme.primary,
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

@Composable
private fun BentoStickyTopBar(
    onOpenSettings: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val settingsCd = lString(R.string.home_settings_cd)

    Surface(
        color = colorScheme.background,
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
                        color = colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_notification_ikhfa),
                                contentDescription = null,
                                tint = colorScheme.onPrimary,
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
                            color = colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lString(R.string.home_brand_tagline),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 40.dp visible circular icon button inside >= 48.dp interactive touch target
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
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        }
    }
}

@Composable
private fun BentoQuranHeroCard(
    liveItem: String,
    onCardClick: () -> Unit,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(24.dp)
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

    Surface(
        shape = cardShape,
        color = colorScheme.primaryContainer,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colorScheme.primary),
                role = Role.Button,
                onClick = onCardClick
            )
            .testTag("bento_card_quran")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                BentoLiveItemPill(
                    text = liveItem,
                    textColor = colorScheme.primary,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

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
                        color = colorScheme.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = lString(R.string.home_bento_quran_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.84f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Resume CTA Pill (>= 48.dp touch target)
                val resumeInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = resumeInteraction,
                            indication = ripple(bounded = true, color = colorScheme.onPrimary),
                            role = Role.Button,
                            onClick = onResumeClick
                        )
                        .testTag("bento_quran_resume_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = lString(R.string.home_bento_quran_resume_cta),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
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
    icon: ImageVector,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    subtitleColor: Color,
    iconBoxColor: Color,
    iconTint: Color,
    badgeTextColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(24.dp)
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

    Surface(
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 160.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colorScheme.primary),
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBoxColor,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                color = borderColor.copy(alpha = 0.7f)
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

@Composable
private fun BentoLiveItemPill(
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
