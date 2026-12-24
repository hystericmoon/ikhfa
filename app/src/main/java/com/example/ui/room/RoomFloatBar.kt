package com.example.ui.room

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ui.components.OpticalGlassBackdrop
import com.example.ui.components.OpticalGlassPreset
import com.example.ui.components.OpticalGlassSpec
import com.example.ui.components.OpticalGlassSurface
import com.example.ui.glass.GlassOn
import com.example.ui.glass.GlassPaint
import com.example.ui.glass.GlassRole
import com.example.ui.glass.GlassTier
import com.example.ui.glass.LocalGlassOn
import com.example.ui.glass.glass
import com.example.ui.glass.rememberGlassColors

private val BarRadius = 36.dp

/**
 * The bar that floats over a room's content: a small [label], the [title] and a round button. The
 * whole bar is one button. It blurs what scrolls under it where the phone can.
 */
@Composable
fun RoomFloatBar(
    label: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector = RoomIcons.ChevronEnd
) {
    val glass = rememberGlassColors()
    val paint = glass.paint(GlassRole.FLOAT_HERO)
    val colors = rememberHeroColors()
    val backdrop = LocalRoomBackdrop.current
    val press = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(BarRadius))
        .clickable(role = Role.Button, onClick = onClick)
    val row: @Composable () -> Unit = {
        Row(
            press.heightIn(min = 72.dp).padding(start = 26.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = RoomType.Action, color = paint.muted)
                Text(title, style = RoomType.Heading.copy(fontSize = RoomType.RowTitle.fontSize), color = paint.ink)
            }
            Box(
                Modifier.size(52.dp).glass(GlassRole.MAIN, 26.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, Modifier.size(24.dp), tint = glass.paint(GlassRole.MAIN).ink)
            }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalRoomColors provides colors,
        LocalGlassOn provides GlassOn(inGlass = true, hero = true)
    ) {
        val live = backdrop != null && glass.tier != GlassTier.SOLID && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        when {
            live && glass.tier == GlassTier.LENS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                OpticalGlassSurface(
                    modifier = modifier,
                    shape = RoundedCornerShape(BarRadius),
                    cornerRadius = BarRadius,
                    preset = OpticalGlassPreset.VELLUM,
                    backdrop = backdrop,
                    specOverride = calmSpec(paint, glass.dark)
                ) { row() }
            live -> Box(modifier.shadow(8.dp, RoundedCornerShape(BarRadius)).clip(RoundedCornerShape(BarRadius))) {
                Frost(backdrop!!, paint, Modifier.matchParentSize())
                row()
            }
            // Without blur, sharp rows would show through the words: the bar is solid.
            else -> Box(
                modifier
                    .shadow(8.dp, RoundedCornerShape(BarRadius))
                    .background(paint.solid, RoundedCornerShape(BarRadius))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(BarRadius))
            ) { row() }
        }
    }
}

private fun calmSpec(paint: GlassPaint, dark: Boolean) = OpticalGlassSpec(
    refractionDp = 8.dp,
    frost = 0.1f,
    dispersion = 0.1f,
    bevelDp = 10.dp,
    tintAlpha = paint.tint.alpha,
    elevationDp = 8.dp,
    borderAlpha = 0.34f,
    rimLight = 0.4f,
    sheen = 0f,
    isDarkGlass = dark,
    tintColorOverride = paint.tint.copy(alpha = 1f),
    blurDp = 10.dp
)

/** The content behind, blurred, under the bar's tint. Android 12, which has no lens. */
@Composable
private fun Frost(backdrop: OpticalGlassBackdrop, paint: GlassPaint, modifier: Modifier) {
    var at by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { at = it.positionInRoot() }) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val blur = 10.dp.toPx()
                    renderEffect = BlurEffect(blur, blur, TileMode.Clamp)
                    clip = true
                }
                .drawBehind {
                    if (backdrop.hasRecorded) {
                        translate(backdrop.originInRoot.x - at.x, backdrop.originInRoot.y - at.y) {
                            drawLayer(backdrop.layer)
                        }
                    }
                }
        )
        Box(
            Modifier
                .matchParentSize()
                .background(paint.tint)
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(BarRadius))
        )
    }
}
