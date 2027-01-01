package com.example.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.FileOutputStream

/** Data rendered onto a 1080x1080 PNG card ready for WhatsApp / Instagram Status sharing. */
data class MilestoneCardData(
    val eyebrow: String,
    val headline: String,
    val value: String,
    val subtitle: String,
    val footer: String = "Ikhfa",
    val groundColor: Color,
    val cardColor: Color,
    val accentColor: Color,
    val inkColor: Color,
    val mutedColor: Color,
    val goldColor: Color
)

object MilestoneShareCard {

    fun shareCard(context: Context, data: MilestoneCardData): Boolean {
        val file = runCatching { renderPng(context, data) }.getOrNull() ?: return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "${data.headline}: ${data.value}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, context.getString(R.string.share_card_chooser))
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    internal fun renderPng(context: Context, data: MilestoneCardData): File {
        val size = 1080
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val ground = data.groundColor.toArgb()
        val accent = data.accentColor.toArgb()
        val ink = data.inkColor.toArgb()
        val muted = data.mutedColor.toArgb()
        val gold = data.goldColor.toArgb()

        // Layered soft radial-style gradient backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(ground, blendColor(ground, accent, 0.16f), ground),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Decorative geometric arch/circle behind the card (subtle gold + accent)
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = withAlpha(gold, 110)
        }
        canvas.drawCircle(size * 0.5f, size * 0.5f, 440f, haloPaint)
        haloPaint.color = withAlpha(accent, 90)
        canvas.drawCircle(size * 0.5f, size * 0.5f, 390f, haloPaint)

        // Frosted glass-like center card
        val cardRect = RectF(96f, 140f, size - 96f, size - 140f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(data.cardColor.toArgb(), 230)
        }
        canvas.drawRoundRect(cardRect, 72f, 72f, cardPaint)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = withAlpha(ink, 45)
        }
        canvas.drawRoundRect(cardRect, 72f, 72f, borderPaint)

        // Eyebrow
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = accent
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText(data.eyebrow.uppercase(), size / 2f, 290f, textPaint)

        // Hero value (e.g. "96%" or "14 days")
        textPaint.color = ink
        textPaint.textSize = if (data.value.length <= 6) 168f else 118f
        textPaint.letterSpacing = -0.02f
        canvas.drawText(data.value, size / 2f, 520f, textPaint)

        // Headline
        textPaint.textSize = 54f
        textPaint.letterSpacing = 0f
        canvas.drawText(truncate(data.headline, 28), size / 2f, 640f, textPaint)

        // Subtitle
        textPaint.color = muted
        textPaint.textSize = 36f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(truncate(data.subtitle, 40), size / 2f, 725f, textPaint)

        // Gold divider dot
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold }
        canvas.drawCircle(size / 2f, 805f, 10f, dotPaint)

        // Brand footer
        textPaint.color = muted
        textPaint.textSize = 30f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(data.footer, size / 2f, 880f, textPaint)

        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        // Clean previous card files to keep cache tiny
        dir.listFiles()?.forEach { old -> if (old.name.endsWith(".png")) runCatching { old.delete() } }
        val out = File(dir, "ikhfa_milestone_${System.currentTimeMillis()}.png")
        FileOutputStream(out).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bmp.recycle()
        return out
    }

    private fun truncate(s: String, max: Int): String =
        if (s.length <= max) s else s.take(max - 1).trimEnd() + "…"

    private fun withAlpha(argb: Int, alpha: Int): Int =
        (argb and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

    private fun blendColor(a: Int, b: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (((a shr 16) and 0xFF) * (1 - t) + ((b shr 16) and 0xFF) * t).toInt()
        val g = (((a shr 8) and 0xFF) * (1 - t) + ((b shr 8) and 0xFF) * t).toInt()
        val bl = ((a and 0xFF) * (1 - t) + (b and 0xFF) * t).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }
}
