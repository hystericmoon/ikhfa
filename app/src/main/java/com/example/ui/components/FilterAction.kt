package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.localization.lString
import com.example.ui.room.RoomIconButton
import com.example.ui.room.RoomIcons
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

/** A header's Filters button. The number of filters that are on is shown and spoken. */
@Composable
fun FilterAction(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = roomColors()
    Box {
        RoomIconButton(
            RoomIcons.Filter,
            if (count == 0) lString(R.string.hadithroom_filters) else lString(R.string.hadithroom_filters_active, count),
            onClick,
            modifier
        )
        if (count > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).heightIn(min = 18.dp).widthIn(min = 18.dp)
                    .background(colors.accent, CircleShape)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center
            ) {
                Text(count.toString(), style = RoomType.Action, color = colors.onAccent)
            }
        }
    }
}
