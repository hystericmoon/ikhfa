package com.example.ui.room

import android.provider.Settings
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.home.HomeCard
import com.example.ui.home.HomeCardTone
import com.example.ui.home.contrastOf
import com.example.ui.home.homeCardTone
import com.example.ui.theme.BrandGold
import com.example.ui.theme.PlusJakartaSansFontFamily

/** The rooms. Each takes its colours from a Home card; NEUTRAL is for Recite session, Search, Settings, Onboarding. */
enum class Room { QURAN, MEMORIZE, PRACTICE, COMMUTE, HADITH, NEUTRAL }

/** One room's header colours. [card] is the fill, [ink] its text, [gold] the brand dot as drawn on [disc]. */
@Immutable
class RoomTone internal constructor(
    val room: Room,
    val isDark: Boolean,
    /** The Home card colours, for drawing its art. */
    internal val art: HomeCardTone,
    val gold: Color,
    val headerButton: Color
) {
    val card: Color get() = art.card
    val ink: Color get() = art.ink
    val main: Color get() = art.main
    val disc: Color get() = art.disc
    val shade: Color get() = art.shade
}

/**
 * The colours of whatever the parts are standing on: paper by default, the room colour inside a
 * header or a full-colour room. Read it with [roomColors]; every part here already does.
 */
@Immutable
data class RoomColors(
    val ground: Color,
    val ink: Color,
    /** Quieter text. Same as [ink] on a room colour. */
    val muted: Color,
    /** Decorative dividers only. */
    val hairline: Color,
    /** A selected or raised surface. */
    val lifted: Color,
    /** Fill of icon buttons and secondary buttons. */
    val button: Color,
    /** Fill of the main action. */
    val accent: Color,
    val onAccent: Color,
    /** Outline of gems, switches and other state shapes: 3:1 on [ground]. */
    val outline: Color,
    /** The lower half of a "learning" gem. */
    val half: Color,
    val gold: Color,
    val error: Color,
    val onError: Color
)

/** The tone of the room you are in. Null outside a RoomScaffold. */
val LocalRoomTone = compositionLocalOf<RoomTone?> { null }

internal val LocalRoomColors = compositionLocalOf<RoomColors?> { null }

/** Colours of the current ground. */
@Composable
fun roomColors(): RoomColors = LocalRoomColors.current ?: roomPaper()

/** Colours of the clean paper under a header, whatever room you are in. */
@Composable
fun roomPaper(): RoomColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { paperColors(scheme) }
}

@Composable
fun rememberRoomTone(room: Room): RoomTone {
    val scheme = MaterialTheme.colorScheme
    return remember(room, scheme) { roomTone(room, scheme, scheme.background.luminance() < 0.5f) }
}

/** [preferred], pushed toward [toward] only as far as it takes to reach [min] contrast on [ground]. */
internal fun atLeast(preferred: Color, ground: Color, toward: Color, min: Float = 3f): Color {
    var step = 0
    var color = preferred
    while (contrastOf(color, ground) < min && step < 20) {
        step++
        color = lerp(preferred, toward, step / 20f)
    }
    return color
}

internal fun roomTone(room: Room, scheme: ColorScheme, isDark: Boolean): RoomTone {
    val base = when (room) {
        Room.QURAN -> homeCardTone(HomeCard.QURAN, scheme, isDark)
        Room.MEMORIZE, Room.COMMUTE -> homeCardTone(HomeCard.MEMORIZE, scheme, isDark)
        Room.PRACTICE -> homeCardTone(HomeCard.PRACTICE, scheme, isDark)
        Room.HADITH -> homeCardTone(HomeCard.HADITH, scheme, isDark)
        Room.NEUTRAL -> {
            val card = scheme.surfaceContainer
            HomeCardTone(
                card = card,
                ink = scheme.onBackground,
                main = scheme.primary,
                disc = lerp(card, scheme.primary, 0.14f),
                shade = lerp(scheme.primary, card, 0.45f),
                paper = if (isDark) scheme.onPrimaryContainer else scheme.surfaceContainerLowest
            )
        }
    }
    return RoomTone(
        room = room,
        isDark = isDark,
        art = base,
        gold = base.goldOn(base.disc),
        headerButton = lerp(base.card, base.ink, 0.09f)
    )
}

internal fun paperColors(scheme: ColorScheme): RoomColors = with(scheme) {
    RoomColors(
        ground = background,
        ink = onBackground,
        muted = onSurfaceVariant,
        hairline = lerp(background, onBackground, 0.14f),
        lifted = surfaceContainer,
        button = surfaceContainer,
        accent = primary,
        onAccent = onPrimary,
        outline = atLeast(lerp(background, primary, 0.78f), background, onBackground),
        half = lerp(background, primary, 0.34f),
        gold = BrandGold,
        error = error,
        onError = onError
    )
}

/** Colours for parts standing on a room's own colour: its header, or all of a full-colour room. */
internal fun toneColors(tone: RoomTone, scheme: ColorScheme): RoomColors {
    val card = tone.card
    val ink = tone.ink
    val preferred = when (tone.room) {
        Room.COMMUTE, Room.MEMORIZE -> tone.main
        else -> scheme.primary
    }
    val accent = atLeast(preferred, card, ink)
    val onPreferred = if (preferred == scheme.primary) scheme.onPrimary else card
    val onAccent = atLeast(
        onPreferred,
        accent,
        if (contrastOf(Color.Black, accent) > contrastOf(Color.White, accent)) Color.Black else Color.White,
        4.5f
    )
    val button = tone.headerButton
    return RoomColors(
        ground = card,
        ink = ink,
        muted = ink,
        hairline = lerp(card, ink, 0.2f),
        lifted = button,
        button = button,
        accent = accent,
        onAccent = onAccent,
        outline = atLeast(lerp(card, ink, 0.6f), card, ink),
        half = atLeast(lerp(card, accent, 0.34f), ink, card, 4.5f),
        gold = tone.art.goldOn(card),
        error = atLeast(scheme.error, card, ink, 4.5f),
        onError = card
    )
}

/** Type used by the rooms. Colour is left to the caller. */
object RoomType {
    private fun style(size: Int, line: Int, weight: FontWeight, spacing: Float = 0f) = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = weight,
        letterSpacing = spacing.sp
    )

    val Title = style(36, 40, FontWeight.Bold, -0.8f)
    val Heading = style(20, 26, FontWeight.Bold, -0.2f)
    val RowTitle = style(18, 23, FontWeight.Bold)
    val BarTitle = style(18, 23, FontWeight.Bold)
    val Button = style(16, 21, FontWeight.Bold)
    val Body = style(15, 22, FontWeight.Normal)
    val Small = style(14, 20, FontWeight.Normal)
    val Tab = style(15, 20, FontWeight.SemiBold)
    val Action = style(13, 18, FontWeight.SemiBold)
}

/** True when the system has animations switched off. */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
