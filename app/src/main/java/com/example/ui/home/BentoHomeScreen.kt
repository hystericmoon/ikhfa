package com.example.ui.home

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.memorization.ReviewQueueItem
import com.example.ui.glass.GlassRole
import com.example.ui.glass.glass
import com.example.ui.glass.glassPaint
import com.example.ui.glass.rememberPageGlow
import com.example.ui.localization.lString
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
    val juzStrengths: List<JuzStrength> = List(30) { JuzStrength.UNTOUCHED },
    /** Six Books on this device, 0 to 5 in shelf order. */
    val downloadedBooks: Set<Int> = emptySet()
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
    val page = rememberPageGlow()
    Column(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { page.draw(this, size) }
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
                .padding(top = 8.dp)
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
            .padding(start = 16.dp, end = 12.dp, top = 8.dp)
            .testTag("home_sticky_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NunMark(lineColor = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
        Text(
            text = lString(R.string.home_brand_title),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .testTag("home_settings_button")
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenSettings),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(40.dp).glass(GlassRole.BUTTON, 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = RoomIcons.Settings,
                    contentDescription = lString(R.string.home_settings_cd),
                    tint = glassPaint(GlassRole.BUTTON).ink,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

/** Opens search. Floating glass, as tall as its words need at large text. */
@Composable
private fun SearchButton(onClick: () -> Unit) {
    val colors = glassPaint(GlassRole.FLOAT)
    val short = LocalConfiguration.current.screenHeightDp < 500
    Row(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = if (short) 6.dp else 16.dp, bottom = if (short) 8.dp else 24.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .testTag("home_floating_search_pill")
            .glass(GlassRole.FLOAT, 27.dp)
            .clip(RoundedCornerShape(27.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = RoomIcons.Search,
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = lString(R.string.home_search_button),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = colors.muted,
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
