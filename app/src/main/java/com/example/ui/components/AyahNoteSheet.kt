package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ArabicFontOption
import com.example.data.Ayah
import com.example.memorization.AyahNoteEntity
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonRow
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

/**
 * Bottom sheet for creating, editing, or deleting a personal Hifz Mnemonic or
 * Tadabbur Reflection note pinned to a specific ayah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahNoteSheet(
    ayah: Ayah,
    surahLabel: String,
    existingNote: AyahNoteEntity?,
    arabicFontOption: ArabicFontOption,
    onSave: (noteText: String, tag: String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var noteText by remember(ayah.surah, ayah.ayah, existingNote?.noteText) {
        mutableStateOf(existingNote?.noteText.orEmpty())
    }
    var selectedTag by remember(ayah.surah, ayah.ayah, existingNote?.tag) {
        mutableStateOf(existingNote?.tag ?: "MNEMONIC")
    }
    val tags = listOf("MNEMONIC", "TADABBUR")

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.ayah_note_sheet_title),
        action = {
            if (existingNote != null) {
                RoomButtonRow {
                    RoomButton(
                        text = lString(R.string.action_delete),
                        onClick = {
                            onDelete()
                            onDismiss()
                        },
                        style = RoomButtonStyle.SECONDARY,
                        icon = RoomIcons.Delete,
                        modifier = Modifier.testTag("ayah_note_delete_btn")
                    )
                    RoomButton(
                        text = lString(R.string.ayah_note_save_btn),
                        onClick = {
                            onSave(noteText, selectedTag)
                            onDismiss()
                        },
                        enabled = noteText.isNotBlank(),
                        modifier = Modifier.testTag("ayah_note_save_btn")
                    )
                }
            } else {
                RoomButton(
                    text = lString(R.string.ayah_note_save_btn),
                    onClick = {
                        onSave(noteText, selectedTag)
                        onDismiss()
                    },
                    enabled = noteText.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ayah_note_save_btn")
                )
            }
        }
    ) {
        val colors = roomColors()

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "$surahLabel · ${ayah.surah}:${ayah.ayah}",
                style = RoomType.Small,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = rememberQuranDrawText(ayah.displayText, arabicFontOption),
                    fontFamily = resolveArabicFontFamily(arabicFontOption),
                    fontSize = 20.sp,
                    lineHeight = 36.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Right,
                    style = RoomType.Body.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        localeList = LocaleList("ar")
                    ),
                    color = colors.ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.lifted)
                        .padding(16.dp)
                )
            }

            RoomChoice(
                options = listOf(
                    lString(R.string.ayah_note_tag_mnemonic),
                    lString(R.string.ayah_note_tag_tadabbur)
                ),
                selected = tags.indexOf(selectedTag).coerceAtLeast(0),
                onSelect = { selectedTag = tags[it] },
                testTags = listOf("note_tag_mnemonic", "note_tag_tadabbur")
            )

            RoomTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = if (selectedTag == "MNEMONIC") {
                    lString(R.string.ayah_note_tag_mnemonic)
                } else {
                    lString(R.string.ayah_note_tag_tadabbur)
                },
                placeholder = if (selectedTag == "MNEMONIC") {
                    lString(R.string.ayah_note_mnemonic_placeholder)
                } else {
                    lString(R.string.ayah_note_tadabbur_placeholder)
                },
                singleLine = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ayah_note_input")
            )
        }
    }
}
