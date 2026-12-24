package com.example.ui.room

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

private val Ink = SolidColor(Color.Black)

private class IconScope(private val builder: ImageVector.Builder) {
    /** A pen stroke. [data] is SVG path data on the 24 grid. */
    fun line(data: String) {
        builder.addPath(
            addPathNodes(data),
            stroke = Ink,
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }

    /** A filled shape that keeps the pen's round edge. */
    fun solid(data: String) {
        builder.addPath(
            addPathNodes(data),
            fill = Ink,
            stroke = Ink,
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }

    /** The reed-pen dot: a square of half-side [r], turned 33 degrees. */
    fun gem(x: Float, y: Float, r: Float) {
        val path = PathBuilder()
        val angle = Math.toRadians(33.0)
        val c = cos(angle).toFloat()
        val s = sin(angle).toFloat()
        fun px(dx: Float, dy: Float) = x + dx * c - dy * s
        fun py(dx: Float, dy: Float) = y + dx * s + dy * c
        val k = r * 0.32f
        fun moveTo(dx: Float, dy: Float) = path.moveTo(px(dx, dy), py(dx, dy))
        fun lineTo(dx: Float, dy: Float) = path.lineTo(px(dx, dy), py(dx, dy))
        fun quad(cx: Float, cy: Float, dx: Float, dy: Float) =
            path.quadTo(px(cx, cy), py(cx, cy), px(dx, dy), py(dx, dy))
        moveTo(-r + k, -r)
        lineTo(r - k, -r); quad(r, -r, r, -r + k)
        lineTo(r, r - k); quad(r, r, r - k, r)
        lineTo(-r + k, r); quad(-r, r, -r, r - k)
        lineTo(-r, -r + k); quad(-r, -r, -r + k, -r)
        path.close()
        builder.addPath(path.nodes, fill = Ink)
    }
}

private fun icon(name: String, mirror: Boolean = false, draw: IconScope.() -> Unit): Lazy<ImageVector> = lazy {
    ImageVector.Builder(
        name = "Room.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = mirror
    ).also { IconScope(it).draw() }.build()
}

/** The rooms' own icons. Use with `Icon(...)`, which tints them. Each is built once, on first use. */
object RoomIcons {
    val Back by icon("Back", mirror = true) { line("M20 12H5M11 5.5Q9 10 4.5 12Q9 14 11 18.5") }
    val Search by icon("Search") {
        line("M17 10.5A6.5 6.5 0 1 1 13 4.5M15.5 15.5L20 20"); gem(10.5f, 10.5f, 1.7f)
    }
    val Save by icon("Save") {
        line("M6.5 20V6Q6.5 4 8.5 4H15.5Q17.5 4 17.5 6V20Q14 17.5 12 14.5Q10 17.5 6.5 20Z"); gem(12f, 9f, 1.7f)
    }
    val SaveFilled by icon("SaveFilled") {
        solid("M6.5 20V6Q6.5 4 8.5 4H15.5Q17.5 4 17.5 6V20Q14 17.5 12 14.5Q10 17.5 6.5 20Z")
    }
    val Play by icon("Play") { solid("M8 5Q15 8 19 12Q15 16 8 19Q9.5 12 8 5Z") }
    val Pause by icon("Pause") { solid("M7.5 5.5Q9 5 10 5.5Q9 12 10 18.5Q9 19 7.5 18.5ZM14 5.5Q15.5 5 16.5 5.5Q15.5 12 16.5 18.5Q15.5 19 14 18.5Z") }
    val Stop by icon("Stop") { solid("M7 7Q12 6 17 7Q18 12 17 17Q12 18 7 17Q6 12 7 7Z") }
    val Next by icon("Next") { solid("M6 6Q12 8.5 15.5 12Q12 15.5 6 18Q7.5 12 6 6Z"); line("M19 6Q18 12 19 18") }
    val Previous by icon("Previous") { solid("M18 6Q12 8.5 8.5 12Q12 15.5 18 18Q16.5 12 18 6Z"); line("M5 6Q6 12 5 18") }
    val Mic by icon("Mic") {
        line("M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3ZM5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21")
    }
    val Tafsir by icon("Tafsir") {
        line("M12 7.5Q8 4.5 3 6V18.5Q8 17 12 20Q16 17 21 18.5V6Q16 4.5 12 7.5ZM12 12V20"); gem(12f, 3.2f, 1.6f)
    }
    val Note by icon("Note") { line("M4 20Q5 15 8 12L17 3.5Q19.5 4.5 20.5 7L12 16Q9 19 4 20Z"); line("M14 20h6") }
    val Edit by icon("Edit") { line("M4 20Q5 15 8 12L17 3.5Q19.5 4.5 20.5 7L12 16Q9 19 4 20ZM14.5 6L18 9.5") }
    val Voice by icon("Voice") { line("M4 10v4M8 6.5v11M16 6.5v11M20 10v4"); gem(12f, 12f, 2.2f) }
    val TextSize by icon("TextSize") {
        line("M3 18L8 5.5L13 18M5 14h6M20.5 18V11.5M20.5 14.7a3 3.3 0 1 1-6 0a3 3.3 0 1 1 6 0")
    }
    val Listen by icon("Listen") {
        line("M4 16v-3a8 8 0 0 1 16 0v3")
        line("M5.5 14h.5a2 2 0 0 1 2 2v2.5a2 2 0 0 1-2 2h-.5a2 2 0 0 1-2-2V16a2 2 0 0 1 2-2Z")
        line("M18 14h.5a2 2 0 0 1 2 2v2.5a2 2 0 0 1-2 2H18a2 2 0 0 1-2-2V16a2 2 0 0 1 2-2Z")
    }
    val Queue by icon("Queue", mirror = true) {
        line("M4 6h16M4 12h9M4 18h9"); solid("M17 11.5Q20 13.5 21 15Q20 16.5 17 18.5Z")
    }
    val Eye by icon("Eye") { line("M3 12Q12 3 21 12Q12 21 3 12Z"); gem(12f, 12f, 2.3f) }
    val Check by icon("Check") { line("M4.5 13Q8 15 9.5 18.5Q13 10 20 5.5") }
    val Salah by icon("Salah") {
        line("M4 20V11Q4 9 8 7.5Q11 6 12 3Q13 6 16 7.5Q20 9 20 11V20ZM9.5 20V15.5Q9.5 13.5 12 12.5Q14.5 13.5 14.5 15.5V20")
    }
    val Map by icon("Map") {
        // The mock-up's dashed ring, as twelve short strokes (a vector has no dash effect).
        line(
            (0 until 12).joinToString("") { i ->
                val a = Math.toRadians(i * 30.0)
                val b = Math.toRadians(i * 30.0 + 14.0)
                "M${12 + 8.5 * cos(a)} ${12 + 8.5 * sin(a)}A8.5 8.5 0 0 1 ${12 + 8.5 * cos(b)} ${12 + 8.5 * sin(b)}"
            }
        )
        gem(12f, 12f, 2.6f)
    }
    val Download by icon("Download") { line("M12 3.5V14M7 10Q10.5 11.5 12 15Q13.5 11.5 17 10M4.5 19.5h15") }
    val Settings by icon("Settings") {
        line("M4 7h7M19 7h1M4 17h1M13 17h7"); gem(15f, 7f, 2.4f); gem(9f, 17f, 2.4f)
    }
    val Close by icon("Close") { line("M6 6Q12 11 18 18M18 6Q12 11 6 18") }
    val More by icon("More") { gem(5f, 12f, 1.8f); gem(12f, 12f, 1.8f); gem(19f, 12f, 1.8f) }
    val Add by icon("Add") { line("M12 5Q11.5 12 12 19M5 12Q12 11.5 19 12") }
    val Repeat by icon("Repeat") {
        line("M5 12V10Q5 7 8 7H18M15 3.5Q16 6 19 7Q16 8 15 10.5M19 12v2q0 3-3 3H6M9 13.5Q8 16 5 17Q8 18 9 20.5")
    }
    val Delete by icon("Delete") {
        line("M4.5 6.5h15M9 6.5V4.5Q12 3.5 15 4.5V6.5M6.5 6.5L7.5 19Q7.6 20.5 9 20.5H15Q16.4 20.5 16.5 19L17.5 6.5M10 10.5v6M14 10.5v6")
    }
    val Share by icon("Share") {
        line("M12 14V4M7.5 8Q10.5 6.5 12 3.5Q13.500 6.5 16.5 8M6 11.5H5V20.5H19V11.5H18")
    }
    val Copy by icon("Copy") {
        line("M9 8.5h9q1.500 0 1.500 1.500v9q0 1.500-1.500 1.500H9q-1.500 0-1.500-1.500v-9Q7.500 8.5 9 8.5ZM4.5 15.5V5q0-1.500 1.500-1.500h9.500")
    }
    val Calendar by icon("Calendar") {
        line("M6 5.5h12q2 0 2 2V18q0 2-2 2H6q-2 0-2-2V7.500q0-2 2-2ZM4 10h16M8.5 3.5v4M15.5 3.5v4"); gem(12f, 15f, 1.7f)
    }
    val Filter by icon("Filter") { line("M4 5.5h16Q18 9.500 14 12.500V19.500L10 17.500V12.500Q6 9.500 4 5.500Z") }
    val Info by icon("Info") { line("M12 3.5a8.500 8.500 0 1 1 0 17a8.500 8.500 0 1 1 0-17ZM12 11.500v5"); gem(12f, 7.8f, 1.5f) }
    val ChevronDown by icon("ChevronDown") { line("M6 9Q10.500 11 12 15.500Q13.500 11 18 9") }
    val ChevronEnd by icon("ChevronEnd", mirror = true) { line("M9 6Q11 10.500 15.500 12Q11 13.500 9 18") }
}
