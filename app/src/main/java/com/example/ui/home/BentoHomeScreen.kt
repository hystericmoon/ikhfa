package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.memorization.ReviewQueueItem
import com.example.ui.localization.lString
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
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
    modifier: Modifier = Modifier,
    onOpenSearch: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("bento_home_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopRow(onOpenSettings = onOpenSettingsHub)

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
        )
        SearchButton(onClick = onOpenSearch)
    }
}

@Composable
private fun TopRow(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp)
            .testTag("home_sticky_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NunMark(lineColor = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
        Text(
            text = lString(R.string.home_brand_title),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        RoomIconButton(
            icon = RoomIcons.Settings,
            contentDescription = lString(R.string.home_settings_cd),
            onClick = onOpenSettings,
            modifier = Modifier.testTag("home_settings_button")
        )
    }
}

/** Opens search. Flat, and as tall as its words need at large text. */
@Composable
private fun SearchButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceContainer)
            .testTag("home_floating_search_pill")
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = RoomIcons.Search,
            contentDescription = null,
            tint = scheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = lString(R.string.home_search_button),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = scheme.onSurface,
            modifier = Modifier.weight(1f)
        )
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
