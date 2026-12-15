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
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class VideoMediaMetadata(
    val localUri: String?,
    val thumbnailBase64: String?,
    val durationSec: Long
)

object MediaUtils {

    fun formatDurationMmSs(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val mins = safe / 60L
        val secs = safe % 60L
        return "%02d:%02d".format(mins, secs)
    }

    suspend fun uriToCompressedBase64(context: Context, uri: Uri, maxDim: Int = 640, quality: Int = 72): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@runCatching null
                val encoded = compressBitmapToBase64(original, maxDim = maxDim, initialQuality = quality, maxBase64Chars = 190_000)
                original.recycle()
                encoded
            }.getOrNull()
        }

    suspend fun processPickedVideo(context: Context, uri: Uri): VideoMediaMetadata =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            var durationSec = 30L
            var thumbnailBase64: String? = null
            try {
                val pfd = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
                if (pfd != null) {
                    pfd.use { retriever.setDataSource(it.fileDescriptor) }
                } else {
                    retriever.setDataSource(context, uri)
                }
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                if (durationMs > 0L) {
                    durationSec = ((durationMs + 500L) / 1000L).coerceIn(1L, 3600L)
                }
                val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L)
                if (frame != null) {
                    thumbnailBase64 = compressBitmapToBase64(frame, maxDim = 480, initialQuality = 65, maxBase64Chars = 180_000)
                    frame.recycle()
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { retriever.release() }
            }

            // Copy picked video into app-private reels cache (<= 28MB) so playback survives temporary Photo Picker grant expiry
            val localUriString = runCatching {
                val sizeBytes = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                if (sizeBytes in 1L..(28L * 1024L * 1024L)) {
                    val reelsDir = File(context.filesDir, "reels").apply { mkdirs() }
                    val destFile = File(reelsDir, "reel_${System.currentTimeMillis()}.mp4")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    Uri.fromFile(destFile).toString()
                } else {
                    uri.toString()
                }
            }.getOrElse { uri.toString() }

            VideoMediaMetadata(
                localUri = localUriString,
                thumbnailBase64 = thumbnailBase64,
                durationSec = durationSec
            )
        }

    private fun compressBitmapToBase64(
        source: Bitmap,
        maxDim: Int,
        initialQuality: Int,
        maxBase64Chars: Int
    ): String {
        val scale = minOf(1f, maxDim.toFloat() / maxOf(source.width, source.height).toFloat())
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(source, targetW, targetH, true) else source
        var quality = initialQuality
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            quality -= 12
        } while (encoded.length > maxBase64Chars && quality >= 25)
        if (scaled !== source) scaled.recycle()
        return encoded
    }

    private val bitmapCache = object : LruCache<String, Bitmap>(8 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    private fun cacheKey(base64: String): String =
        "${base64.length}_${base64.take(24)}_${base64.takeLast(16)}_${base64.hashCode()}"

    fun getCachedBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return bitmapCache.get(cacheKey(base64))
    }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val key = cacheKey(base64)
        bitmapCache.get(key)?.let { return it }
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                bitmapCache.put(key, bmp)
            }
        }.getOrNull()
    }

    suspend fun decodeBase64BitmapAsync(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        getCachedBitmap(base64)?.let { return it }
        return withContext(Dispatchers.Default) {
            decodeBase64Bitmap(base64)
        }
    }

    @Composable
    fun rememberBase64Bitmap(base64: String?): Bitmap? {
        val cached = getCachedBitmap(base64)
        val bitmap by produceState<Bitmap?>(initialValue = cached, key1 = base64) {
            value = if (base64.isNullOrBlank()) {
                null
            } else {
                getCachedBitmap(base64) ?: decodeBase64BitmapAsync(base64)
            }
        }
        return bitmap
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
