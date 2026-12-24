package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.NoteBorderStyle
import com.example.data.NoteFontStyle
import com.example.data.NoteMood
import com.example.data.NotePaperTexture
import com.example.data.PrivateNote
import com.example.data.isLightArgb
import com.example.data.resolveNoteBgColorArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders a styled Sticky Note to a high-resolution PNG and saves it into the device Pictures/ANGELRYN
 * folder using MediaStore (zero broad storage permissions required on Android 10+).
 */
object NoteImageExporter {

    suspend fun exportToGallery(context: Context, note: PrivateNote): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val width = 1080
            val height = 1080
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgArgb = resolveNoteBgColorArgb(note.colorKey, note.customColorHex).toInt()
            val lightBg = isLightArgb(resolveNoteBgColorArgb(note.colorKey, note.customColorHex))
            val inkColor = if (lightBg) android.graphics.Color.parseColor("#1A2238") else android.graphics.Color.parseColor("#F8FAFC")
            val mutedInk = if (lightBg) android.graphics.Color.argb(170, 26, 34, 56) else android.graphics.Color.argb(190, 248, 250, 252)

            // Outer soft desk backdrop
            canvas.drawColor(if (lightBg) android.graphics.Color.parseColor("#ECEFF6") else android.graphics.Color.parseColor("#0D1224"))

            val cardRect = RectF(84f, 110f, width - 84f, height - 96f)
            val corner = 44f

            // Drop shadow
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb((40 + note.shadowLevel * 18).coerceIn(30, 120), 15, 23, 42)
            }
            val shadowRect = RectF(cardRect.left + 12f, cardRect.top + 18f, cardRect.right + 12f, cardRect.bottom + 18f)
            canvas.drawRoundRect(shadowRect, corner, corner, shadowPaint)

            // Paper body fill (with optional gradient texture)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            if (NotePaperTexture.fromRaw(note.paperTexture) == NotePaperTexture.GRADIENT) {
                val endColor = if (lightBg) darken(bgArgb, 0.9f) else lighten(bgArgb, 0.16f)
                bgPaint.shader = LinearGradient(cardRect.left, cardRect.top, cardRect.right, cardRect.bottom, bgArgb, endColor, Shader.TileMode.CLAMP)
            } else {
                bgPaint.color = bgArgb
            }
            val cardPath = Path().apply { addRoundRect(cardRect, corner, corner, Path.Direction.CW) }
            canvas.drawRoundRect(cardRect, corner, corner, bgPaint)

            // Paper texture patterns
            canvas.save()
            canvas.clipPath(cardPath)
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (lightBg) android.graphics.Color.argb(38, 30, 41, 59) else android.graphics.Color.argb(38, 255, 255, 255)
                strokeWidth = 2f
            }
            when (NotePaperTexture.fromRaw(note.paperTexture)) {
                NotePaperTexture.LINED -> {
                    var y = cardRect.top + 150f
                    while (y < cardRect.bottom - 40f) {
                        canvas.drawLine(cardRect.left + 32f, y, cardRect.right - 32f, y, linePaint)
                        y += 60f
                    }
                }
                NotePaperTexture.GRID -> {
                    var x = cardRect.left + 48f
                    while (x < cardRect.right) {
                        canvas.drawLine(x, cardRect.top, x, cardRect.bottom, linePaint)
                        x += 48f
                    }
                    var y = cardRect.top + 48f
                    while (y < cardRect.bottom) {
                        canvas.drawLine(cardRect.left, y, cardRect.right, y, linePaint)
                        y += 48f
                    }
                }
                NotePaperTexture.DOTS -> {
                    var y = cardRect.top + 48f
                    while (y < cardRect.bottom - 20f) {
                        var x = cardRect.left + 48f
                        while (x < cardRect.right - 20f) {
                            canvas.drawCircle(x, y, 3f, linePaint)
                            x += 48f
                        }
                        y += 48f
                    }
                }
                else -> Unit
            }

            // Folded paper corner triangle
            val fold = 72f
            val foldPath = Path().apply {
                moveTo(cardRect.right - fold, cardRect.bottom)
                lineTo(cardRect.right, cardRect.bottom - fold)
                lineTo(cardRect.right, cardRect.bottom)
                close()
            }
            val foldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (lightBg) android.graphics.Color.argb(50, 15, 23, 42) else android.graphics.Color.argb(60, 255, 255, 255)
            }
            canvas.drawPath(foldPath, foldPaint)
            canvas.restore()

            // Border styles
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = if (lightBg) android.graphics.Color.argb(110, 30, 41, 59) else android.graphics.Color.argb(130, 255, 255, 255)
            }
            when (NoteBorderStyle.fromRaw(note.borderStyle)) {
                NoteBorderStyle.THIN -> {
                    borderPaint.strokeWidth = 4f
                    canvas.drawRoundRect(cardRect, corner, corner, borderPaint)
                }
                NoteBorderStyle.DASHED -> {
                    borderPaint.pathEffect = DashPathEffect(floatArrayOf(22f, 14f), 0f)
                    canvas.drawRoundRect(cardRect, corner, corner, borderPaint)
                }
                NoteBorderStyle.DOUBLE -> {
                    canvas.drawRoundRect(cardRect, corner, corner, borderPaint)
                    val inner = RectF(cardRect.left + 16f, cardRect.top + 16f, cardRect.right - 16f, cardRect.bottom - 16f)
                    borderPaint.strokeWidth = 3f
                    canvas.drawRoundRect(inner, corner - 10f, corner - 10f, borderPaint)
                }
                NoteBorderStyle.POLAROID -> {
                    borderPaint.strokeWidth = 18f
                    borderPaint.color = android.graphics.Color.WHITE
                    canvas.drawRoundRect(cardRect, 20f, 20f, borderPaint)
                }
                NoteBorderStyle.WASHI_TAPE -> {
                    val tape = RectF(width / 2f - 110f, cardRect.top - 26f, width / 2f + 110f, cardRect.top + 28f)
                    val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.argb(180, 180, 160, 255)
                    }
                    canvas.save()
                    canvas.rotate(-2.5f, width / 2f, cardRect.top)
                    canvas.drawRoundRect(tape, 8f, 8f, tapePaint)
                    canvas.restore()
                }
                NoteBorderStyle.NONE -> Unit
            }

            // Cute top pushpin
            val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#E11D48") }
            canvas.drawCircle(width / 2f, cardRect.top + 42f, 16f, pinPaint)
            pinPaint.color = android.graphics.Color.argb(180, 255, 255, 255)
            canvas.drawCircle(width / 2f - 5f, cardRect.top + 37f, 5f, pinPaint)

            val tf = when (NoteFontStyle.fromRaw(note.fontStyle)) {
                NoteFontStyle.TIMES_NEW_ROMAN, NoteFontStyle.SERIF, NoteFontStyle.GEORGIA, NoteFontStyle.LORA -> Typeface.SERIF
                NoteFontStyle.CALIBRI, NoteFontStyle.SANS -> Typeface.SANS_SERIF
                NoteFontStyle.MONO -> Typeface.MONOSPACE
                NoteFontStyle.SCRIPT -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }

            val textWidth = (cardRect.width() - 128f).toInt().coerceAtLeast(200)
            var cursorY = cardRect.top + 96f

            val headerEmoji = listOfNotNull(
                note.emoji.takeIf { it.isNotBlank() },
                NoteMood.fromRaw(note.mood).takeIf { it != NoteMood.NONE }?.emoji
            ).joinToString(" ")
            val displayTitle = listOf(headerEmoji, note.title.trim()).filter { it.isNotBlank() }.joinToString(" ")
            if (displayTitle.isNotBlank()) {
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkColor
                    textSize = 52f
                    typeface = Typeface.create(tf, Typeface.BOLD)
                }
                val titleLayout = StaticLayout.Builder.obtain(displayTitle, 0, displayTitle.length, titlePaint, textWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setMaxLines(3)
                    .build()
                canvas.save()
                canvas.translate(cardRect.left + 64f + note.textOffsetX, cursorY + note.textOffsetY)
                titleLayout.draw(canvas)
                canvas.restore()
                cursorY += titleLayout.height + 28f
            }

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = (note.textSizeSp * 2.55f).coerceIn(30f, 70f)
                typeface = tf
            }
            val bodyText = note.body.ifBlank { " " }
            val bodyLayout = StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, bodyPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(10f, 1.15f)
                .setMaxLines(14)
                .build()
            canvas.save()
            canvas.translate(cardRect.left + 64f + note.textOffsetX, cursorY + note.textOffsetY)
            bodyLayout.draw(canvas)
            canvas.restore()

            if (note.stickers.isNotEmpty()) {
                val stPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 54f }
                canvas.drawText(note.stickers.take(6).joinToString(" "), cardRect.left + 64f, cardRect.bottom - 94f, stPaint)
            }

            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 26f
                typeface = Typeface.SANS_SERIF
            }
            val footer = listOfNotNull(
                note.noteDateLabel.takeIf { it.isNotBlank() },
                "ANGELRYN Private Notes"
            ).joinToString("  •  ")
            canvas.drawText(footer, cardRect.left + 64f, cardRect.bottom - 42f, footerPaint)

            // Save to MediaStore Pictures/ANGELRYN
            val fileName = "ANGELRYN_Note_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ANGELRYN")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create gallery image entry.")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            } ?: error("Could not open image output stream.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            bitmap.recycle()
            fileName
        }
    }

    private fun darken(color: Int, factor: Float): Int = android.graphics.Color.rgb(
        (android.graphics.Color.red(color) * factor).toInt().coerceIn(0, 255),
        (android.graphics.Color.green(color) * factor).toInt().coerceIn(0, 255),
        (android.graphics.Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )

    private fun lighten(color: Int, amount: Float): Int = android.graphics.Color.rgb(
        (android.graphics.Color.red(color) + (255 - android.graphics.Color.red(color)) * amount).toInt().coerceIn(0, 255),
        (android.graphics.Color.green(color) + (255 - android.graphics.Color.green(color)) * amount).toInt().coerceIn(0, 255),
        (android.graphics.Color.blue(color) + (255 - android.graphics.Color.blue(color)) * amount).toInt().coerceIn(0, 255)
    )
}
