package com.example.ui.art

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

/**
 * One tightly-cropped optical layer of a [RoomDrawing], with normalized `[0..1]` bounds inside the
 * square drawing frame.
 */
@Immutable
class ArtLayer(
    val bitmap: ImageBitmap,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/**
 * Multi-layer fluted-glass breakdown of a [RoomDrawing] for live motion art.
 * Each layer is rendered separately so parts, accents, and the golden gem can move independently
 * with real depth, springs, caustics, and multi-plane parallax.
 */
@Immutable
class ArtLayers(
    val drawing: RoomDrawing,
    val parts: List<ArtLayer>,
    val accent: ArtLayer?,
    val gem: ArtLayer,
    val gemCenterX: Float,
    val gemCenterY: Float,
    val gemRadius: Float,
    val goldCore: Color,
    val goldGlow: Color,
    val specShine: Color,
    val litIndices: Set<Int> = emptySet()
)
