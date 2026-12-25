package com.example.ui.art

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.example.data.AppColorPalette
import com.example.ui.home.JuzStrength
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class MotionArtTest {

    private val light = resolveColorScheme(AppColorPalette.IKHFA_INDIGO, false)
    private val juz = List(30) { if (it < 5) JuzStrength.COMPLETE else JuzStrength.UNTOUCHED }

    private fun key(d: RoomDrawing, state: DrawingState = DrawingState(juz = juz, books = setOf(0, 3))) =
        pictureKey(d, state, false, light.primary.toArgb(), light.background.luminance() < 0.5f, 320)

    @Test
    fun layersMatchEveryDrawingStructure() {
        val expectedCounts = mapOf(
            RoomDrawing.NUN to 1,
            RoomDrawing.MUSHAF to 2,
            RoomDrawing.ROSETTE to 3,
            RoomDrawing.VOICE to 5,
            RoomDrawing.BOOKS to 6
        )

        for ((drawing, count) in expectedCounts) {
            val layers = renderLayers(key(drawing))
            assertEquals("$drawing parts count", count, layers.parts.size)
            assertTrue("$drawing gem bounds valid", layers.gem.right > layers.gem.left && layers.gem.bottom > layers.gem.top)
            for (part in layers.parts) {
                assertTrue("$drawing part x bounds", part.left in 0f..1f && part.right in 0f..1f && part.right > part.left)
                assertTrue("$drawing part y bounds", part.top in 0f..1f && part.bottom in 0f..1f && part.bottom > part.top)
            }
            if (drawing == RoomDrawing.ROSETTE) {
                assertNotNull("rosette with completed juz has accent petals layer", layers.accent)
            } else {
                assertNull("$drawing has no accent layer", layers.accent)
            }
        }
    }

    @Test
    fun kineticSpringOvershootsAndSettles() {
        assertEquals(0f, kineticSpring(0f), 0.0001f)
        assertEquals(0f, kineticSpring(-0.2f), 0.0001f)
        val peak = (0..160).maxOf { kineticSpring(it * 0.01f) }
        assertTrue("Kinetic spring should overshoot past 1.05, got $peak", peak > 1.05f)
        assertEquals(1f, kineticSpring(1.6f), 0.0001f)
        assertEquals(1f, kineticSpring(2.0f), 0.0001f)
    }
}
