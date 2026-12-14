package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object MediaUtils {

    suspend fun uriToCompressedBase64(context: Context, uri: Uri, maxDim: Int = 640, quality: Int = 72): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@runCatching null
                val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height).toFloat())
                val targetW = (original.width * scale).toInt().coerceAtLeast(1)
                val targetH = (original.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) Bitmap.createScaledBitmap(original, targetW, targetH, true) else original
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                if (scaled !== original) scaled.recycle()
                original.recycle()
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }.getOrNull()
        }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    suspend fun saveQuoteCardToGallery(
        context: Context,
        quoteText: String,
        authorName: String,
        backgroundKey: String,
        fontStyleKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val width = 1080
            val height = 1350
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val (startColor, endColor, textColor, accentColor) = when (backgroundKey) {
                "lavender_mist" -> listOf(
                    Color.parseColor("#EDE8FF"),
                    Color.parseColor("#D5C9FA"),
                    Color.parseColor("#0F1E3D"),
                    Color.parseColor("#6B53CF")
                )
                "warm_parchment" -> listOf(
                    Color.parseColor("#FAF6EE"),
                    Color.parseColor("#EFE7D6"),
                    Color.parseColor("#1D2333"),
                    Color.parseColor("#9C762B")
                )
                "twilight_plum" -> listOf(
                    Color.parseColor("#1D163A"),
                    Color.parseColor("#3B2866"),
                    Color.parseColor("#FAF9FC"),
                    Color.parseColor("#C7B8FF")
                )
                "botanical_watercolor" -> listOf(
                    Color.parseColor("#10243E"),
                    Color.parseColor("#2A3B63"),
                    Color.parseColor("#FAF9FC"),
                    Color.parseColor("#D7C8FF")
                )
                else -> listOf(
                    Color.parseColor("#0B162E"),
                    Color.parseColor("#1C3463"),
                    Color.parseColor("#FFFFFF"),
                    Color.parseColor("#BFAFFF")
                )
            }

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    startColor, endColor, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Decorative frame
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
                alpha = 130
            }
            canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 28f, 28f, framePaint)

            val fontRes = when (fontStyleKey) {
                "CALLIGRAPHY" -> R.font.dancing_script
                "LITERARY" -> R.font.lora
                "MODERN" -> R.font.plus_jakarta_sans
                else -> R.font.playfair_display
            }
            val typeface = ResourcesCompat.getFont(context, fontRes) ?: Typeface.SERIF

            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 30f
                letterSpacing = 0.22f
                this.typeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("ANGELRYN  •  GAWANG PINOY", width / 2f, 150f, headerPaint)

            val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = if (quoteText.length > 180) 48f else 58f
                this.typeface = typeface
            }
            val contentWidth = width - 200
            val staticLayout = StaticLayout.Builder
                .obtain("\"$quoteText\"", 0, quoteText.length + 2, quotePaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(16f, 1.15f)
                .build()

            val textTop = ((height - staticLayout.height) / 2f).coerceAtLeast(240f)
            canvas.save()
            canvas.translate(100f, textTop)
            staticLayout.draw(canvas)
            canvas.restore()

            val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 36f
                this.typeface = ResourcesCompat.getFont(context, R.font.lora) ?: Typeface.SERIF
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("— ${authorName.ifBlank { "ANGELRYN Poet" }}", width / 2f, height - 190f, authorPaint)

            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                alpha = 165
                textSize = 24f
                textAlign = Paint.Align.CENTER
                this.typeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
            }
            canvas.drawText("Where Words Find Their Way.", width / 2f, height - 115f, footerPaint)

            val fileName = "ANGELRYN_Quote_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ANGELRYN")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not allocate gallery image URI.")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "ANGELRYN")
                dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            bitmap.recycle()
            fileName
        }
    }
}
