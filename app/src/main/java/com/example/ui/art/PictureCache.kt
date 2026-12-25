package com.example.ui.art

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

/** Everything a finished picture depends on. */
internal data class PictureKey(
    val drawing: RoomDrawing,
    val state: DrawingState,
    val onHero: Boolean,
    val primary: Int,
    val dark: Boolean,
    val side: Int
)

/** Drawings that show nothing about the reader share one key, whatever the state. */
internal fun pictureKey(drawing: RoomDrawing, state: DrawingState, onHero: Boolean, primary: Int, dark: Boolean, side: Int): PictureKey {
    val shown = when (drawing) {
        RoomDrawing.ROSETTE -> DrawingState(juz = state.juz.toList())
        RoomDrawing.BOOKS -> DrawingState(books = state.books.toSet())
        else -> DrawingState()
    }
    return PictureKey(drawing, shown, onHero, primary, dark, side)
}

/** Pixel side of the sharp picture: drawings hang a little wider than the screen. */
internal fun pictureSide(context: Context): Int {
    val metrics = context.resources.displayMetrics
    return (min(metrics.widthPixels, metrics.heightPixels) * 1.5f).roundToInt().coerceIn(SoftSide, 1080)
}

internal fun renderSharp(key: PictureKey): Bitmap {
    val scene = sceneFor(key.drawing, key.state)
    val painter = Painter(key.side, Tones(key.primary, key.dark, key.onHero))
    val bitmap = painter.paint(scene)
    painter.finish(bitmap)
    return bitmap
}

internal fun renderLayers(key: PictureKey): ArtLayers {
    val layerSide = min(key.side, 440)
    val painter = Painter(layerSide, Tones(key.primary, key.dark, key.onHero))
    return painter.paintLayers(key.drawing, key.state)
}

private fun render(key: PictureKey): RoomPicture {
    val sharp = renderSharp(key)
    val soft = soften(sharp)
    val layers = renderLayers(key)
    for (b in listOf(sharp, soft)) {
        b.density = Bitmap.DENSITY_NONE
        b.prepareToDraw()
    }
    return RoomPicture(sharp.asImageBitmap(), soft.asImageBitmap(), layers)
}

/**
 * Recent pictures. Bitmaps are never recycled here: a dropped one may still be on screen, and the
 * garbage collector frees it once it is not.
 */
internal object PictureCache {
    private val pictures = LruCache<PictureKey, RoomPicture>(6)
    private val pending = HashMap<PictureKey, Deferred<RoomPicture?>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun get(key: PictureKey): RoomPicture? = pictures.get(key)

    /** Renders on the calling thread, for screenshots and previews. */
    fun loadNow(key: PictureKey): RoomPicture = get(key) ?: render(key).also { pictures.put(key, it) }

    /**
     * Renders off the main thread. Callers asking for the same picture share one render. Null when
     * it cannot be drawn: the room then goes without, it does not go down with it.
     */
    suspend fun load(key: PictureKey): RoomPicture? {
        val job = synchronized(pending) {
            get(key)?.let { return it }
            pending[key] ?: scope.async(start = CoroutineStart.LAZY) {
                try {
                    loadNow(key)
                } catch (e: Exception) {
                    Log.w("RoomPicture", "No picture of ${key.drawing}", e)
                    null
                } catch (e: OutOfMemoryError) {
                    Log.w("RoomPicture", "No memory for ${key.drawing}", e)
                    null
                } finally {
                    synchronized(pending) { pending.remove(key) }
                }
            }.also { pending[key] = it }
        }
        return job.await()
    }

    fun clear() = pictures.evictAll()
}
