package com.example.ui.glass

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.room.LocalRoomColors
import com.example.ui.room.LocalRoomTone
import com.example.ui.room.RoomColors
import com.example.ui.room.rememberCardColors
import com.example.ui.room.rememberHeroColors

/** Where a row sits in a sheet made of several rows. */
enum class GroupPlace { ONLY, FIRST, MIDDLE, LAST }

fun groupPlace(index: Int, count: Int): GroupPlace = when {
    count <= 1 -> GroupPlace.ONLY
    index <= 0 -> GroupPlace.FIRST
    index >= count - 1 -> GroupPlace.LAST
    else -> GroupPlace.MIDDLE
}

val GroupPlace.joinsTop: Boolean get() = this == GroupPlace.MIDDLE || this == GroupPlace.LAST
val GroupPlace.joinsBottom: Boolean get() = this == GroupPlace.MIDDLE || this == GroupPlace.FIRST

/** Gives parts inside a sheet the colours that read on it. */
@Composable
internal fun InGlass(hero: Boolean = false, content: @Composable () -> Unit) {
    val on = LocalGlassOn.current
    val onHero = hero || on.hero
    val colors: RoomColors = on.tone ?: if (onHero) rememberHeroColors() else rememberCardColors()
    // A drawing made for the room colour would lose itself on the sheet's own.
    val tone = if (on.tone != null) LocalRoomTone.current else null
    CompositionLocalProvider(
        LocalGlassOn provides on.copy(inGlass = true, hero = onHero),
        LocalRoomColors provides colors,
        LocalRoomTone provides tone,
        LocalContentColor provides colors.ink,
        content = content
    )
}

/** A card of glass. [role] HERO is the main-colour card. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    role: GlassRole = GlassRole.CARD,
    radius: Dp = 28.dp,
    padding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.glass(role, radius)) {
        InGlass(hero = role == GlassRole.HERO || role == GlassRole.FLOAT_HERO) {
            Column(Modifier.padding(padding), content = content)
        }
    }
}
