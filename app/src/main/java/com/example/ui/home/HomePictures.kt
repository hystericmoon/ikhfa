package com.example.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.ui.art.DrawingState
import com.example.ui.art.RoomDrawing
import com.example.ui.art.RoomPicture
import com.example.ui.art.rememberRoomPicture

/** Where Home gets its drawings, so tests can hand in their own. */
internal interface HomePictures {
    @Composable
    fun picture(drawing: RoomDrawing, state: DrawingState, onHero: Boolean): State<RoomPicture?>
}

internal val LocalHomePictures = staticCompositionLocalOf<HomePictures> {
    object : HomePictures {
        @Composable
        override fun picture(drawing: RoomDrawing, state: DrawingState, onHero: Boolean) =
            rememberRoomPicture(drawing, state, onHero)
    }
}
