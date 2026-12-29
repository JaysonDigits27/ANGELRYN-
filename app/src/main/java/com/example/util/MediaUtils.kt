package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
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
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class VideoMediaMetadata(
    val localUri: String?,
    val thumbnailBase64: String?,
    val durationSec: Long
)

data class DocumentAttachment(
    val name: String,
    val mimeType: String,
    val base64Data: String,
    val sizeBytes: Int
)

object MediaUtils {

    fun sha256Short(input: String): String = runCatching {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        digest.joinToString("") { "%02x".format(it) }.take(16)
    }.getOrDefault("")

    fun isVideoUriPlayable(context: Context, uriStr: String?): Boolean {
        if (uriStr.isNullOrBlank()) return false
        val trimmed = uriStr.trim()
        val lower = trimmed.lowercase()
        return when {
            lower.startsWith("https://") || lower.startsWith("http://") -> true
            lower.startsWith("file://") -> {
                val path = runCatching { Uri.parse(trimmed).path }.getOrNull().orEmpty()
                path.isNotBlank() && File(path).let { it.exists() && it.length() > 0L }
            }
            lower.startsWith("content://") -> {
                runCatching {
                    val uri = Uri.parse(trimmed)
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
                }.getOrDefault(false)
            }
            else -> false
        }
    }

    suspend fun readDocumentAttachment(context: Context, uri: Uri): Result<DocumentAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cr = context.contentResolver
                var displayName = "document"
                cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            displayName = cursor.getString(idx)?.takeIf { it.isNotBlank() } ?: displayName
                        }
                    }
                }
                val mime = cr.getType(uri) ?: "application/octet-stream"
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected file.")
                require(bytes.isNotEmpty()) { "Selected document is empty." }
                require(bytes.size <= 195_000) { "Document exceeds 195 KB cloud sync limit. Please choose a smaller PDF or text file." }
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                require(b64.length <= 275_000) { "Encoded document is too large for chat delivery." }
                DocumentAttachment(
                    name = displayName.take(150),
                    mimeType = mime.take(110),
                    base64Data = b64,
                    sizeBytes = bytes.size
                )
            }
        }

    suspend fun readBookFileAttachment(context: Context, uri: Uri): Result<DocumentAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cr = context.contentResolver
                var displayName = "book_edition.pdf"
                cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            displayName = cursor.getString(idx)?.takeIf { it.isNotBlank() } ?: displayName
                        }
                    }
                }
                val mime = cr.getType(uri) ?: if (displayName.endsWith(".epub", ignoreCase = true)) {
                    "application/epub+zip"
                } else {
                    "application/pdf"
                }
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected book file.")
                require(bytes.isNotEmpty()) { "Selected book file is empty." }
                require(bytes.size <= 385_000) {
                    "File exceeds 385 KB direct cloud limit. Please upload a compact PDF/EPUB or paste chapters directly."
                }
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                require(b64.length <= 540_000) { "Encoded file is too large for direct cloud sync." }
                DocumentAttachment(
                    name = displayName.take(150),
                    mimeType = mime.take(110),
                    base64Data = b64,
                    sizeBytes = bytes.size
                )
            }
        }

    fun decodeDocumentTextPreview(base64: String?, mimeType: String?): String? {
        if (base64.isNullOrBlank()) return null
        val isText = mimeType?.startsWith("text/") == true || mimeType?.contains("json") == true
        if (!isText) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            String(bytes, Charsets.UTF_8).take(1200)
        }.getOrNull()
    }

    suspend fun saveDocumentToDownloads(
        context: Context,
        name: String,
        mimeType: String,
        base64Data: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            val cleanName = name.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").ifBlank { "angelryn_doc" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, cleanName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType.ifBlank { "application/octet-stream" })
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ANGELRYN")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create Downloads entry.")
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                runCatching {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, mimeType.ifBlank { "*/*" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(viewIntent)
                }
                cleanName
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "ANGELRYN").apply { mkdirs() }
                val file = File(dir, cleanName)
                FileOutputStream(file).use { it.write(bytes) }
                cleanName
            }
        }
    }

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

    suspend fun cropBase64Image(
        base64: String,
        ratioKey: String,
        focusKey: String = "CENTER"
    ): String = withContext(Dispatchers.Default) {
        if (ratioKey == "FULL") return@withContext base64
        runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching base64
            val targetAspect = when (ratioKey) {
                "SQUARE" -> 1f
                "PORTRAIT" -> 4f / 5f
                "LANDSCAPE" -> 16f / 9f
                else -> src.width.toFloat() / src.height.toFloat().coerceAtLeast(1f)
            }
            val srcAspect = src.width.toFloat() / src.height.toFloat().coerceAtLeast(1f)
            val cropW: Int
            val cropH: Int
            if (srcAspect > targetAspect) {
                cropH = src.height
                cropW = (src.height * targetAspect).toInt().coerceIn(1, src.width)
            } else {
                cropW = src.width
                cropH = (src.width / targetAspect).toInt().coerceIn(1, src.height)
            }
            val left = ((src.width - cropW) / 2).coerceIn(0, (src.width - cropW).coerceAtLeast(0))
            val top = when (focusKey) {
                "TOP" -> 0
                "BOTTOM" -> (src.height - cropH).coerceAtLeast(0)
                else -> ((src.height - cropH) / 2).coerceAtLeast(0)
            }
            val cropped = Bitmap.createBitmap(src, left, top, cropW, cropH)
            val encoded = compressBitmapToBase64(cropped, maxDim = 680, initialQuality = 68, maxBase64Chars = 190_000)
            if (cropped !== src) cropped.recycle()
            src.recycle()
            encoded
        }.getOrElse { base64 }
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

    private val bitmapCache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024L / 10L).toInt().coerceIn(12 * 1024, 28 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    private fun cacheKey(base64: String): String {
        val len = base64.length
        val midStart = (len / 2).coerceIn(0, (len - 1).coerceAtLeast(0))
        val midSlice = if (len > 48) base64.substring(midStart, minOf(len, midStart + 24)) else ""
        return "${len}_${base64.take(24)}_${midSlice}_${base64.takeLast(24)}"
    }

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
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sampleSize = 1
            val maxDim = 800
            while ((bounds.outWidth / sampleSize) > maxDim || (bounds.outHeight / sampleSize) > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.also { bmp ->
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
        val cached = remember(base64) { getCachedBitmap(base64) }
        val bitmap by produceState<Bitmap?>(initialValue = cached, key1 = base64) {
            value = if (base64.isNullOrBlank()) {
                null
            } else {
                cached ?: decodeBase64BitmapAsync(base64)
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

    fun encodeAudioFileToBase64(file: File, maxBase64Chars: Int = 250_000): String? = runCatching {
        if (!file.exists()) return@runCatching null
        val bytes = file.readBytes()
        if (bytes.isEmpty()) return@runCatching null
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        if (encoded.length > maxBase64Chars) null else encoded
    }.getOrNull()

    fun decodeBase64AudioToFile(context: Context, key: String, base64: String): File? = runCatching {
        val safeKey = key.replace(Regex("[^a-zA-Z0-9_]"), "_").take(32)
        val outFile = File(context.cacheDir, "voice_${safeKey}_${base64.hashCode()}.m4a")
        if (!outFile.exists() || outFile.length() == 0L) {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            FileOutputStream(outFile).use { it.write(bytes) }
        }
        outFile
    }.getOrNull()
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun startRecording(): Result<File> = runCatching {
        release()
        val file = File(context.cacheDir, "voice_draft_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioSamplingRate(16000)
        mr.setAudioEncodingBitRate(24000)
        mr.setMaxDuration(45_000)
        mr.setOutputFile(file.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
        outputFile = file
        startedAtMs = System.currentTimeMillis()
        file
    }

    fun stopAndEncode(): Pair<String, Long>? {
        val rawElapsed = System.currentTimeMillis() - startedAtMs
        val elapsedSec = ((rawElapsed + 400L) / 1000L).coerceIn(1L, 45L)
        if (rawElapsed < 350L) {
            release()
            return null
        }
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        val file = outputFile
        outputFile = null
        val base64 = file?.let { MediaUtils.encodeAudioFileToBase64(it) }
        runCatching { file?.delete() }
        return if (!base64.isNullOrBlank()) base64 to elapsedSec else null
    }

    suspend fun stopAndEncodeAsync(): Pair<String, Long>? = withContext(Dispatchers.IO) {
        stopAndEncode()
    }

    fun release() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        outputFile?.let { runCatching { it.delete() } }
        outputFile = null
    }
}

object AngelrynAudioCoordinator {
    private val audioManagerLock = Any()
    private var activeOwnerToken: String? = null
    private var activeStopCallback: (() -> Unit)? = null
    private var focusRequest: Any? = null
    private var legacyFocusListener: android.media.AudioManager.OnAudioFocusChangeListener? = null

    fun isMediaStreamMuted(context: Context): Boolean = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager ?: return false
        val vol = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
        val muted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.isStreamMute(android.media.AudioManager.STREAM_MUSIC)
        } else {
            false
        }
        vol <= 0 || muted
    }.getOrDefault(false)

    fun requestMediaFocus(
        context: Context,
        ownerToken: String,
        onStopRequested: (() -> Unit)? = null
    ) {
        synchronized(audioManagerLock) {
            if (activeOwnerToken != null && activeOwnerToken != ownerToken) {
                val prevStop = activeStopCallback
                activeStopCallback = null
                runCatching { prevStop?.invoke() }
            }
            activeOwnerToken = ownerToken
            activeStopCallback = onStopRequested
        }
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager ?: return
            val listener = android.media.AudioManager.OnAudioFocusChangeListener { change ->
                if (change == android.media.AudioManager.AUDIOFOCUS_LOSS) {
                    val stop = synchronized(audioManagerLock) {
                        if (activeOwnerToken == ownerToken) {
                            activeOwnerToken = null
                            val cb = activeStopCallback
                            activeStopCallback = null
                            cb
                        } else null
                    }
                    runCatching { stop?.invoke() }
                }
            }
            legacyFocusListener = listener
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(listener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    listener,
                    android.media.AudioManager.STREAM_MUSIC,
                    android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    fun releaseMediaFocus(context: Context?, ownerToken: String) {
        synchronized(audioManagerLock) {
            if (activeOwnerToken == ownerToken) {
                activeOwnerToken = null
                activeStopCallback = null
            }
        }
        if (context == null) return
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                (focusRequest as? android.media.AudioFocusRequest)?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                legacyFocusListener?.let { am.abandonAudioFocus(it) }
                legacyFocusListener = null
            }
        }
    }
}

class VoiceNotePlayer {
    private var player: MediaPlayer? = null
    private var appContext: Context? = null
    private val focusToken = "voice_${System.identityHashCode(this)}"
    var currentPlayingId: String? = null
        private set

    suspend fun playOrPauseAsync(
        context: Context,
        id: String,
        base64Audio: String,
        onCompletion: () -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        appContext = context.applicationContext
        if (currentPlayingId == id && player != null) {
            val active = player
            return if (active?.isPlaying == true) {
                active.pause()
                AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
                false
            } else {
                AngelrynAudioCoordinator.requestMediaFocus(context, focusToken) { stop() }
                active?.start()
                true
            }
        }
        stop()
        val file = withContext(Dispatchers.IO) {
            MediaUtils.decodeBase64AudioToFile(context, id, base64Audio)
        }
        if (file == null) {
            onError("Could not decode voice note audio.")
            return false
        }
        return runCatching {
            AngelrynAudioCoordinator.requestMediaFocus(context, focusToken) { stop() }
            val mp = withContext(Dispatchers.IO) {
                MediaPlayer().apply {
                    setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setVolume(1.0f, 1.0f)
                    setDataSource(file.absolutePath)
                    setOnCompletionListener {
                        currentPlayingId = null
                        AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
                        onCompletion()
                    }
                    setOnErrorListener { _, _, _ ->
                        currentPlayingId = null
                        AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
                        onError("Could not play this voice note. Try again.")
                        true
                    }
                    prepare()
                }
            }
            mp.start()
            player = mp
            currentPlayingId = id
            true
        }.getOrElse { err ->
            AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
            onError(com.example.data.friendlyAppErrorMessage(err, "Audio playback failed."))
            false
        }
    }

    fun playOrPause(
        context: Context,
        id: String,
        base64Audio: String,
        onCompletion: () -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        appContext = context.applicationContext
        if (currentPlayingId == id && player != null) {
            val active = player
            if (active?.isPlaying == true) {
                active.pause()
                AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
                return false
            } else {
                AngelrynAudioCoordinator.requestMediaFocus(context, focusToken) { stop() }
                active?.start()
                return true
            }
        }
        stop()
        val file = MediaUtils.decodeBase64AudioToFile(context, id, base64Audio)
        if (file == null) {
            onError("Could not decode voice note audio.")
            return false
        }
        return runCatching {
            AngelrynAudioCoordinator.requestMediaFocus(context, focusToken) { stop() }
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setVolume(1.0f, 1.0f)
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    currentPlayingId = null
                    AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
                    onCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    currentPlayingId = null
                    AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
                    onError("Could not play this voice note. Try again.")
                    true
                }
                prepare()
                start()
            }
            player = mp
            currentPlayingId = id
            true
        }.getOrElse { err ->
            AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
            onError(com.example.data.friendlyAppErrorMessage(err, "Audio playback failed."))
            false
        }
    }

    fun currentProgressFraction(): Float {
        val mp = player ?: return 0f
        return runCatching {
            val dur = mp.duration
            if (dur > 0) (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
        }.getOrDefault(0f)
    }

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        currentPlayingId = null
        AngelrynAudioCoordinator.releaseMediaFocus(appContext, focusToken)
    }
}

