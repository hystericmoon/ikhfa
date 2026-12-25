package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextLayoutResult
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The width one line of Quran text really takes when drawn.
 *
 * Fonts join some letters into a single shape. A tajweed colour on one of them makes Android draw the
 * letters apart, but the text is still measured as if they were joined, so a word can reach far outside
 * its own size (or leave part of it empty). Text without colours measures right, and keeps its size.
 */
internal fun TextLayoutResult.drawnWidth(): Int =
    if (lineCount == 1) ceil(getLineRight(0) - getLineLeft(0)).toInt() else size.width

/**
 * Gives a word the room it is drawn in. The letters, their shapes and their colours stay as they are.
 * Pass [onTextLayout] and [modifier] to the same text, with [modifier] last.
 */
internal class DrawnWidthRoom {
    private var result: TextLayoutResult? = null

    val onTextLayout: (TextLayoutResult) -> Unit = { result = it }

    val modifier: Modifier = Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val text = result
        val drawn = text?.drawnWidth() ?: placeable.width
        if (text == null || drawn == text.size.width) {
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        } else {
            val width = drawn.coerceIn(constraints.minWidth, constraints.maxWidth)
            // The right edge, where the word starts, stays put.
            val x = width - text.getLineRight(0).roundToInt()
            layout(width, placeable.height) { placeable.place(x, 0) }
        }
    }
}

@Composable
internal fun rememberDrawnWidthRoom(): DrawnWidthRoom = remember { DrawnWidthRoom() }
