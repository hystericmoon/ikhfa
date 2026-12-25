package com.example.ui.art

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.ui.home.JuzStrength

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
 * object. [soft] is small and already blurred: it is what glass shows.
 */
@Immutable
class RoomPicture(
    val sharp: ImageBitmap,
    val soft: ImageBitmap,
    val layers: ArtLayers? = null
)

/** True draws pictures at once, during composition. For screenshots and previews. */
val LocalDrawInline = staticCompositionLocalOf { false }

private val ColorScheme.isDark: Boolean get() = background.luminance() < .5f

/**
 * The drawing in the current palette, or null until it is ready. Made off the main thread and
 * kept in memory. [onHero] is the pale version that lies on the main colour (Home's Today card).
 */
@Composable
fun rememberRoomPicture(
    drawing: RoomDrawing,
    state: DrawingState = DrawingState(),
    onHero: Boolean = false
): State<RoomPicture?> {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val inline = LocalDrawInline.current || LocalInspectionMode.current
    val side = remember(context) { pictureSide(context) }
    val key = pictureKey(drawing, state, onHero, scheme.primary.toArgb(), scheme.isDark, side)

    // The last picture shown stays up while the next one is made.
    val last = remember { mutableStateOf<RoomPicture?>(null) }
    val ready = if (inline) remember(key) { PictureCache.loadNow(key) } else PictureCache.get(key)
    SideEffect { if (ready != null) last.value = ready }
    if (!inline) LaunchedEffect(key) { PictureCache.load(key)?.let { last.value = it } }

    val current = rememberUpdatedState(ready)
    return remember {
        object : State<RoomPicture?> {
            override val value: RoomPicture? get() = current.value ?: last.value
        }
    }
}

/** Makes pictures ahead of time, so they are there on the first frame that asks. */
suspend fun preloadRoomPictures(
    context: Context,
    scheme: ColorScheme,
    pictures: List<Triple<RoomDrawing, DrawingState, Boolean>>
) {
    val side = pictureSide(context)
    for ((drawing, state, onHero) in pictures) {
        PictureCache.load(pictureKey(drawing, state, onHero, scheme.primary.toArgb(), scheme.isDark, side))
    }
}

/**
 * The darkest and lightest colours any drawing can put behind a sheet of glass in this palette.
 * Glass takes its tint strength from these, so its text always reads.
 */
fun drawingExtremes(scheme: ColorScheme, dark: Boolean, onHero: Boolean = false): List<Color> {
    val t = Tones(scheme.primary.toArgb(), dark, onHero)
    return listOf(Color(darkest(t)), Color(lightest(t)))
}
