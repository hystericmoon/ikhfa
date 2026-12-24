package com.example.ui.art

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import com.example.ui.home.JuzStrength
import com.example.ui.theme.BrandGold

/** The five large drawings in fluted glass. The gem is always the light in them. */
enum class RoomDrawing { NUN, MUSHAF, ROSETTE, VOICE, BOOKS }

/** What a drawing shows about the reader: lit petals in the rosette, lit spines in the books. */
@Immutable
data class DrawingState(
    val juz: List<JuzStrength> = emptyList(),
    /** Six Books on this device, 0 to 5 in shelf order. */
    val books: Set<Int> = emptySet()
)

/**
 * One finished drawing. Both images cover the same square frame and are transparent around the
 * object, fading out at the bottom. [soft] is small and already blurred: it is what glass shows.
 */
@Immutable
class RoomPicture(val sharp: ImageBitmap, val soft: ImageBitmap)

/**
 * The drawing in the current palette, or null until it is ready. Made off the main thread and
 * kept in memory. [onHero] is the pale version that lies on the main colour (Home's Today card).
 */
@Composable
fun rememberRoomPicture(
    drawing: RoomDrawing,
    state: DrawingState = DrawingState(),
    onHero: Boolean = false
): State<RoomPicture?> = remember { mutableStateOf(null) }

/**
 * The darkest and lightest colours any drawing can put behind a sheet of glass in this palette.
 * Glass takes its tint strength from these, so its text always reads.
 */
fun drawingExtremes(scheme: ColorScheme, dark: Boolean, onHero: Boolean = false): List<Color> =
    listOf(lerp(scheme.primary, Color.Black, 0.6f), lerp(scheme.primary, Color.White, 0.8f), BrandGold)
