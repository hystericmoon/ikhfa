package com.example.ui.glass

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppColorPalette
import com.example.data.AppThemeMode
import com.example.ui.art.RoomPicture
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.room.LocalRoomColors
import com.example.ui.room.Room
import com.example.ui.room.RoomFloatBar
import com.example.ui.room.RoomScaffold
import com.example.ui.room.rememberCardColors
import com.example.ui.theme.IkhfaTheme
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import android.graphics.Color as AndroidColor

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-mdpi")
class GlassTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun groupPlacesByPosition() {
        assertEquals(GroupPlace.ONLY, groupPlace(0, 1))
        assertEquals(listOf(GroupPlace.FIRST, GroupPlace.LAST), List(2) { groupPlace(it, 2) })
        assertEquals(
            listOf(GroupPlace.FIRST, GroupPlace.MIDDLE, GroupPlace.MIDDLE, GroupPlace.LAST),
            List(4) { groupPlace(it, 4) }
        )
    }

    @Test
    fun theTierFollowsTheSwitchBatterySaverAndAndroidVersion() {
        assertEquals(GlassTier.LENS, glassTier(enabled = true, powerSave = false, sdk = 33))
        assertEquals(GlassTier.FROST, glassTier(enabled = true, powerSave = false, sdk = 32))
        assertEquals(GlassTier.FROST, glassTier(enabled = true, powerSave = false, sdk = 24))
        assertEquals(GlassTier.SOLID, glassTier(enabled = false, powerSave = false, sdk = 36))
        assertEquals(GlassTier.SOLID, glassTier(enabled = true, powerSave = true, sdk = 36))
    }

    @Test
    fun batterySaverTurnsGlassSolidWhileOn() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val power = shadowOf(context.getSystemService(Context.POWER_SERVICE) as PowerManager)
        var seen: GlassTier? = null
        rule.setContent { seen = rememberGlassTier() }
        rule.waitForIdle()
        assertEquals(GlassTier.LENS, seen)
        fun save(on: Boolean) {
            power.setIsPowerSaveMode(on)
            context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
            shadowOf(android.os.Looper.getMainLooper()).idle()
            rule.waitForIdle()
        }
        save(true)
        assertEquals(GlassTier.SOLID, seen)
        save(false)
        assertEquals(GlassTier.LENS, seen)
    }

    /** A picture that darkens steadily downwards, so a break between rows would show. */
    private fun ramp(): RoomPicture {
        val bitmap = Bitmap.createBitmap(32, 64, Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) for (x in 0 until 32) bitmap.setPixel(x, y, AndroidColor.rgb(250 - y * 3, 250 - y * 3, 255 - y))
        return RoomPicture(bitmap.asImageBitmap(), bitmap.asImageBitmap())
    }

    private fun rows(tier: GlassTier, picture: RoomPicture?): Bitmap {
        val scene = GlassScene()
        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                val page = rememberPageGlow()
                scene.page = page
                scene.picture = picture
                scene.pageSize = Size(360f, 800f)
                scene.home = Rect(Offset(0f, 0f), Size(360f, 400f))
                CompositionLocalProvider(LocalGlassScene provides scene, LocalGlassTier provides tier) {
                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(20.dp)) {
                        repeat(3) { i ->
                            val place = groupPlace(i, 3)
                            Box(
                                Modifier.fillMaxWidth().height(80.dp)
                                    .glass(GlassRole.CARD, 28.dp, place.joinsTop, place.joinsBottom)
                                    .testTag("row$i")
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        return rule.runOnUiThread<Bitmap> {
            val view = rule.activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
    }

    /** The largest change between neighbouring pixel rows across the two joins. */
    private fun jump(shot: Bitmap, x: Int): Int {
        val top = contentTop() + 20
        return listOf(top + 80, top + 160).maxOf { join ->
            (join - 3..join + 3).maxOf { y -> distance(shot.getPixel(x, y), shot.getPixel(x, y + 1)) }
        }
    }

    private fun contentTop(): Int {
        val at = IntArray(2)
        rule.activity.findViewById<android.view.View>(android.R.id.content).getLocationInWindow(at)
        return at[1]
    }

    private fun distance(a: Int, b: Int) = maxOf(
        abs(AndroidColor.red(a) - AndroidColor.red(b)),
        abs(AndroidColor.green(a) - AndroidColor.green(b)),
        abs(AndroidColor.blue(a) - AndroidColor.blue(b))
    )

    @Test
    fun joinedRowsReadAsOneSheetOverThePicture() {
        val shot = rows(GlassTier.FROST, ramp())
        // Middle, and on the lit side edge.
        listOf(180, 100, 20, 339).forEach { x ->
            assertTrue("seam at x=$x: ${jump(shot, x)}", jump(shot, x) <= 5)
        }
    }

    @Test
    fun glassOverThePictureShowsItAndSolidGlassDoesNot() {
        val y = contentTop() + 20
        val frosted = rows(GlassTier.FROST, ramp())
        assertTrue(distance(frosted.getPixel(180, y + 10), frosted.getPixel(180, y + 230)) > 8)
    }

    @Test
    fun solidRowsHaveNoSeamAndHideThePicture() {
        val shot = rows(GlassTier.SOLID, ramp())
        val y = contentTop() + 20
        assertTrue(distance(shot.getPixel(180, y + 10), shot.getPixel(180, y + 230)) <= 1)
        assertTrue(jump(shot, 180) <= 1)
    }

    @Test
    fun solidTintsAreOpaque() {
        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val glass = glassColors(resolveColorScheme(palette, dark), dark, GlassTier.SOLID)
                GlassRole.entries.forEach { role -> assertEquals(1f, glass[role].tint.alpha) }
            }
        }
    }

    @Test
    fun theDrawingShowsBehindTheHeaderAlsoWithAFloatingBar() {
        val picture = ramp()
        rule.setContent {
            val resources = ApplicationProvider.getApplicationContext<Context>().resources
            CompositionLocalProvider(
                LocalLocalizedResources provides resources,
                LocalGlassTier provides GlassTier.FROST,
                LocalPictureOverride provides { picture }
            ) {
                IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                    RoomScaffold(Room.QURAN, "Quran", onBack = {}, floatingBar = { RoomFloatBar("Continue", "2:255", {}) }) {}
                }
            }
        }
        rule.waitForIdle()
        val shot = rule.runOnUiThread<Bitmap> {
            val view = rule.activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        val seen = shot.getPixel(180, contentTop() + 180)
        assertTrue(distance(seen, AndroidColor.rgb(0xF6, 0xF7, 0xFC)) > 20)
    }

    /** The reader's page can be dark in a light theme, so the theme's white discs must stay out of it. */
    @Test
    fun flatButtonsShowOnlyTheirFill() {
        val behind = Color(0xFF203040)
        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                val colors = rememberCardColors().copy(button = Color.Transparent)
                Box(Modifier.fillMaxSize().background(behind)) {
                    CompositionLocalProvider(LocalRoomColors provides colors, LocalGlassOn provides GlassOn(flatButtons = true)) {
                        Box(Modifier.size(48.dp).glass(GlassRole.BUTTON, 24.dp))
                    }
                }
            }
        }
        rule.waitForIdle()
        val shot = rule.runOnUiThread<Bitmap> {
            val view = rule.activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        listOf(0, 1, 6, 24, 47).forEach { y ->
            assertEquals("y=$y", behind.toArgb(), shot.getPixel(24, contentTop() + y))
        }
    }
}
