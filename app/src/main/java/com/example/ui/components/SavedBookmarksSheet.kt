package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReadingBookmark
import com.example.data.SurahInfo
import com.example.ui.localization.lString
import com.example.ui.room.GemNumber
import com.example.ui.room.GemState
import com.example.ui.room.RoomEmpty
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedBookmarksSheet(
    savedBookmarks: List<ReadingBookmark>,
    lastReadBookmark: ReadingBookmark?,
    surahLookup: (Int) -> SurahInfo?,
    onJumpToBookmark: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onRemoveBookmark: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val title = if (savedBookmarks.isNotEmpty()) {
        "${lString(R.string.bookmarks_sheet_title)} (${savedBookmarks.size})"
    } else {
        lString(R.string.bookmarks_sheet_title)
    }

    RoomSheet(
        onDismiss = onDismiss,
        title = title,
        scrollable = false,
        modifier = Modifier.testTag("saved_bookmarks_sheet")
    ) {
        val colors = roomColors()

        if (lastReadBookmark != null) {
            val lastReadSurah = surahLookup(lastReadBookmark.surahNumber)
            val surahTitle = lastReadSurah?.transliteration
                ?: lString(R.string.surah_fallback_name, lastReadBookmark.surahNumber)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.lifted)
                    .clickable(role = Role.Button) {
                        onDismiss()
                        onJumpToBookmark(lastReadBookmark.surahNumber, lastReadBookmark.ayahNumber)
                    }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("bookmarks_sheet_last_read_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = RoomIcons.Play,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lString(R.string.bookmarks_last_read_label),
                        style = RoomType.Action,
                        color = colors.accent
                    )
                    Text(
                        text = "$surahTitle · ${lastReadBookmark.surahNumber}:${lastReadBookmark.ayahNumber}",
                        style = RoomType.Button,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = RoomIcons.ChevronEnd,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (savedBookmarks.isEmpty()) {
            RoomEmpty(
                message = lString(R.string.bookmarks_empty_desc),
                title = lString(R.string.bookmarks_empty_title),
                modifier = Modifier.heightIn(min = 260.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .testTag("saved_bookmarks_list"),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(
                    items = savedBookmarks,
                    key = { "${it.surahNumber}:${it.ayahNumber}" }
                ) { bookmark ->
                    val surahInfo = surahLookup(bookmark.surahNumber)
                    SavedBookmarkRow(
                        bookmark = bookmark,
                        surahInfo = surahInfo,
                        onClick = {
                            onDismiss()
                            onJumpToBookmark(bookmark.surahNumber, bookmark.ayahNumber)
                        },
                        onRemove = {
                            onRemoveBookmark(bookmark.surahNumber, bookmark.ayahNumber)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedBookmarkRow(
    bookmark: ReadingBookmark,
    surahInfo: SurahInfo?,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = roomColors()
    val surahName = surahInfo?.transliteration
        ?: lString(R.string.surah_fallback_name, bookmark.surahNumber)

    RoomRow(
        title = surahName,
        supporting = lString(R.string.bookmarks_ayah_ref, bookmark.surahNumber, bookmark.ayahNumber),
        onClick = onClick,
        leading = {
            GemNumber(
                number = bookmark.surahNumber,
                state = GemState.NOT_STARTED,
                spokenLabel = surahName
            )
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val arabicName = surahInfo?.arabicName
                if (!arabicName.isNullOrBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = arabicName,
                            fontFamily = AmiriFontFamily,
                            fontSize = 20.sp,
                            lineHeight = 28.sp,
                            style = RoomType.Body.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                localeList = LocaleList("ar")
                            ),
                            color = colors.muted,
                            maxLines = 1
                        )
                    }
                }
                RoomIconButton(
                    icon = RoomIcons.Delete,
                    contentDescription = lString(R.string.cd_remove_bookmark_ayah, bookmark.ayahNumber),
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_bookmark_${bookmark.surahNumber}_${bookmark.ayahNumber}")
                )
            }
        },
        modifier = Modifier.testTag("saved_bookmark_item_${bookmark.surahNumber}_${bookmark.ayahNumber}")
    )
}
