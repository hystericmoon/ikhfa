package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SurahSection
import com.example.ui.glass.groupPlace
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomRow
import com.example.ui.room.RoomSheet

/** Compact bite-sized section jump sheet for reading or memorizing a surah in small chapters. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahSectionsSheet(
    surahLabel: String,
    sections: List<SurahSection>,
    onReadSection: (startAyah: Int) -> Unit,
    onReciteSection: (startAyah: Int, endAyah: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.surah_sections_title, surahLabel)
    ) {
        Column(
            modifier = Modifier.padding(bottom = 8.dp).testTag("surah_sections_list"),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            sections.forEachIndexed { index, section ->
                RoomRow(
                    title = section.localizedTitle(language),
                    supporting = lString(R.string.surah_sections_range, section.startAyah, section.endAyah),
                    onClick = {
                        onDismiss()
                        onReadSection(section.startAyah)
                    },
                    place = groupPlace(index, sections.size),
                    trailing = {
                        RoomButton(
                            text = lString(R.string.trap_action_recite),
                            onClick = {
                                onDismiss()
                                onReciteSection(section.startAyah, section.endAyah)
                            },
                            style = RoomButtonStyle.TEXT,
                            icon = RoomIcons.Mic
                        )
                    }
                )
            }
        }
    }
}
