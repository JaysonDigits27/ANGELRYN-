package com.example.games

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer

object BrickMediaExporter {

    private val lcdBg = Color.parseColor("#A2B38B")
    private val lcdGhost = Color.parseColor("#7E9166")
    private val lcdSolid = Color.parseColor("#1F2A14")
    private val lcdActive = Color.parseColor("#0E1508")
    private val lcdAccent = Color.parseColor("#3E4F28")
    private val navyDark = Color.parseColor("#14192E")
    private val navyLight = Color.parseColor("#2A355C")
    private val gold = Color.parseColor("#F5C451")
    private val emerald = Color.parseColor("#3AD28B")
    private val rose = Color.parseColor("#FF6B8A")
    private val white = Color.WHITE

    fun renderBrickArcadeBitmap(
        snapshot: BrickSnapshot,
        gameType: BrickGameType,
        mode: BrickGameMode,
        bestScore: Long,
        playerName: String = "Player",
        opponentName: String? = null,
        opponentScore: Long? = null,
        width: Int = 540,
        height: Int = 960
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), navyDark, navyLight, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer console bezel border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(18f, 18f, width - 18f, height - 18f), 28f, 28f, borderPaint)

        // Brand + Game title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ANGELRYN BRICK GAME 9999", width / 2f, 68f, titlePaint)

        val gamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${gameType.shortTitle.uppercase()} • ${mode.badge}", width / 2f, 112f, gamePaint)

        // Score strip
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 255, 255, 255) }
        val stripRect = RectF(36f, 134f, width - 36f, 212f)
        canvas.drawRoundRect(stripRect, 16f, 16f, cardPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CAD4F5")
            textSize = 15f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val colW = (stripRect.width()) / 3f
        canvas.drawText("SCORE", stripRect.left + colW * 0.5f, 160f, labelPaint)
        canvas.drawText("${snapshot.score}", stripRect.left + colW * 0.5f, 194f, valPaint.apply { color = gold })
        canvas.drawText("BEST", stripRect.left + colW * 1.5f, 160f, labelPaint)
        canvas.drawText("${maxOf(bestScore, snapshot.score)}", stripRect.left + colW * 1.5f, 194f, valPaint.apply { color = white })
        canvas.drawText("LEVEL", stripRect.left + colW * 2.5f, 160f, labelPaint)
        canvas.drawText("${snapshot.level}/$MAX_BRICK_LEVEL", stripRect.left + colW * 2.5f, 194f, valPaint.apply { color = emerald })

        // LCD matrix area
        val lcdTop = 236f
        val lcdBottom = if (opponentName != null && opponentScore != null) height - 150f else height - 96f
        val availH = lcdBottom - lcdTop
        val availW = width - 96f
        val cellSize = minOf(availW / BRICK_COLS, availH / BRICK_ROWS)
        val matrixW = cellSize * BRICK_COLS
        val matrixH = cellSize * BRICK_ROWS
        val mx = (width - matrixW) / 2f
        val my = lcdTop + (availH - matrixH) / 2f

        val bezelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lcdBg }
        canvas.drawRoundRect(RectF(mx - 12f, my - 12f, mx + matrixW + 12f, my + matrixH + 12f), 16f, 16f, bezelPaint)
        val lcdBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lcdSolid
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRoundRect(RectF(mx - 12f, my - 12f, mx + matrixW + 12f, my + matrixH + 12f), 16f, 16f, lcdBorder)

        drawSnapshotGrid(canvas, snapshot, mx, my, cellSize)

        // Optional VS duel footer
        if (opponentName != null && opponentScore != null) {
            val vsRect = RectF(36f, height - 128f, width - 36f, height - 68f)
            canvas.drawRoundRect(vsRect, 14f, 14f, cardPaint)
            val resultText = when {
                snapshot.score > opponentScore -> "VICTORY"
                snapshot.score < opponentScore -> "CHALLENGED"
                else -> "DRAW"
            }
            val vsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (snapshot.score >= opponentScore) emerald else rose
                textSize = 20f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "${playerName.take(10)} ${snapshot.score} VS $opponentScore ${opponentName.take(10)} • $resultText",
                width / 2f,
                vsRect.centerY() + 7f,
                vsPaint
            )
        }

        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B5C0E6")
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Played on ANGELRYN • ${playerName.take(24)}", width / 2f, height - 34f, footPaint)
        return bmp
    }

    private fun drawSnapshotGrid(canvas: Canvas, snapshot: BrickSnapshot, ox: Float, oy: Float, cell: Float) {
        val strokeThin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, Color.red(lcdGhost), Color.green(lcdGhost), Color.blue(lcdGhost))
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val solidStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lcdSolid
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val activeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lcdActive
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val solidFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lcdSolid }
        val activeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lcdActive }
        val accentStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lcdAccent
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        val accentFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(128, Color.red(lcdAccent), Color.green(lcdAccent), Color.blue(lcdAccent))
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = cell * 0.58f
        }
        val pad = cell * 0.08f
        val w = cell - pad * 2f

        for (y in 0 until BRICK_ROWS) {
            for (x in 0 until BRICK_COLS) {
                val idx = y * BRICK_COLS + x
                val v = if (idx < snapshot.grid.size) snapshot.grid[idx] else 0
                val left = ox + x * cell + pad
                val top = oy + y * cell + pad
                val rect = RectF(left, top, left + w, top + w)
                when (v) {
                    0 -> canvas.drawRect(rect, strokeThin)
                    1 -> {
                        canvas.drawRect(rect, solidStroke)
                        canvas.drawRect(left + w * 0.24f, top + w * 0.24f, left + w * 0.76f, top + w * 0.76f, solidFill)
                    }
                    2 -> {
                        canvas.drawRect(rect, activeStroke)
                        canvas.drawRect(left + w * 0.16f, top + w * 0.16f, left + w * 0.84f, top + w * 0.84f, activeFill)
                    }
                    3 -> {
                        canvas.drawRect(rect, accentStroke)
                        canvas.drawRect(left + w * 0.34f, top + w * 0.34f, left + w * 0.66f, top + w * 0.66f, accentFill)
                    }
                    4 -> {
                        canvas.drawRect(rect, solidStroke)
                        canvas.drawLine(left + 2f, top + 2f, left + w - 2f, top + w - 2f, solidStroke)
                        canvas.drawLine(left + w - 2f, top + 2f, left + 2f, top + w - 2f, solidStroke)
                    }
                    5 -> {
                        canvas.drawRect(rect, strokeThin)
                        canvas.drawCircle(left + w / 2f, top + w / 2f, w * 0.30f, activeFill)
                    }
                    6 -> {
                        canvas.drawRect(rect, activeStroke)
                        canvas.drawRect(left + w * 0.24f, top + w * 0.24f, left + w * 0.76f, top + w * 0.76f, solidStroke)
                        canvas.drawCircle(left + w / 2f, top + w / 2f, w * 0.14f, activeFill)
                    }
                }
                val label = snapshot.cellLabels[idx]
                if (!label.isNullOrEmpty()) {
                    textPaint.color = if (v == 1 || v == 2 || v == 4 || v == 6) lcdBg else lcdActive
                    val cy = oy + y * cell + cell / 2f - ((textPaint.descent() + textPaint.ascent()) / 2f)
                    canvas.drawText(label, ox + x * cell + cell / 2f, cy, textPaint)
                }
            }
        }
    }

    /**
     * Compresses the retro arcade card bitmap into a JPEG Base64 string guaranteed
     * to fit comfortably inside Firestore's 290,000-character mediaData rule limit.
     */
    fun bitmapToPostJpegBase64(bitmap: Bitmap, maxBase64Chars: Int = 220_000): String {
        var current = bitmap
        val out = ByteArrayOutputStream()
        for (quality in listOf(82, 68, 54, 42)) {
            out.reset()
            current.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= maxBase64Chars) {
                if (current !== bitmap) current.recycle()
                return b64
            }
        }
        val scaled = Bitmap.createScaledBitmap(bitmap, 360, 640, true)
        out.reset()
        scaled.compress(Bitmap.CompressFormat.JPEG, 48, out)
        val finalB64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        scaled.recycle()
        return finalB64
    }

    /**
     * Saves a crisp PNG screenshot directly to Pictures/ANGELRYN using MediaStore.
     * Requires zero broad storage permissions on Android 10+ (Play Policy compliant).
     */
    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        gameType: BrickGameType
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "ANGELRYN_${gameType.name}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ANGELRYN")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create gallery image entry.")
            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)) {
                    throw IllegalStateException("Could not write screenshot image.")
                }
            } ?: throw IllegalStateException("Could not open gallery output stream.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            "Saved to Pictures/ANGELRYN/$fileName"
        }
    }

    /**
     * Encodes recorded replay frames into a real H.264 MP4 video using pure Android SDK
     * (MediaCodec + MediaMuxer) and saves it to Movies/ANGELRYN via MediaStore.
     */
    suspend fun exportReplayToMp4AndSave(
        context: Context,
        replay: BrickReplay,
        playerName: String = "Player",
        opponentName: String? = null,
        opponentScore: Long? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        if (replay.frames.isEmpty()) return@withContext Result.failure(IllegalStateException("No replay frames to export."))
        val tempFile = File(context.cacheDir, "angelryn_replay_${System.currentTimeMillis()}.mp4")
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val videoW = 360
            val videoH = 640
            val fps = 6
            val frameStepUs = 1_000_000L / fps
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, videoW, videoH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, 700_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()
            val maxFrames = minOf(replay.frames.size, 90)
            val argbBuf = IntArray(videoW * videoH)
            val yuvSize = videoW * videoH * 3 / 2

            fun drain(endOfStream: Boolean) {
                if (endOfStream) {
                    val inIdx = codec!!.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        codec!!.queueInputBuffer(
                            inIdx, 0, 0, maxFrames * frameStepUs,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                    }
                }
                while (true) {
                    val outIdx = codec!!.dequeueOutputBuffer(bufferInfo, 10_000)
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) break
                    } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (muxerStarted) break
                        trackIndex = muxer!!.addTrack(codec!!.outputFormat)
                        muxer!!.start()
                        muxerStarted = true
                    } else if (outIdx >= 0) {
                        val outBuf: ByteBuffer = codec!!.getOutputBuffer(outIdx) ?: continue
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size > 0 && muxerStarted) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer!!.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        codec!!.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }

            for (i in 0 until maxFrames) {
                val sampleIdx = ((i.toFloat() / maxFrames) * replay.frames.size).toInt()
                    .coerceIn(0, replay.frames.lastIndex)
                val f = replay.frames[sampleIdx]
                val snap = BrickSnapshot(
                    grid = IntArray(f.grid.size) { f.grid[it].toInt() },
                    score = f.score,
                    level = f.level
                )
                val frameBmp = renderBrickArcadeBitmap(
                    snapshot = snap,
                    gameType = replay.gameType,
                    mode = replay.mode,
                    bestScore = replay.finalScore,
                    playerName = playerName,
                    opponentName = opponentName,
                    opponentScore = opponentScore,
                    width = videoW,
                    height = videoH
                )
                frameBmp.getPixels(argbBuf, 0, videoW, 0, 0, videoW, videoH)
                frameBmp.recycle()

                val inIdx = codec.dequeueInputBuffer(20_000)
                if (inIdx >= 0) {
                    val inBuf = codec.getInputBuffer(inIdx)
                    if (inBuf != null) {
                        inBuf.clear()
                        val yuvBytes = ByteArray(yuvSize)
                        encodeNv12(argbBuf, videoW, videoH, yuvBytes)
                        inBuf.put(yuvBytes, 0, minOf(yuvBytes.size, inBuf.remaining()))
                        codec.queueInputBuffer(inIdx, 0, yuvBytes.size, i * frameStepUs, 0)
                    }
                }
                drain(false)
            }
            drain(true)

            if (muxerStarted) {
                muxer.stop()
                muxerStarted = false
            }
            muxer.release(); muxer = null
            codec.stop(); codec.release(); codec = null

            val fileName = "ANGELRYN_${replay.gameType.name}_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ANGELRYN")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create gallery video entry.")
            resolver.openOutputStream(uri)?.use { outStream ->
                FileInputStream(tempFile).use { inStream -> inStream.copyTo(outStream) }
            } ?: throw IllegalStateException("Could not open gallery video stream.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success("Video saved to Movies/ANGELRYN/$fileName")
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private fun encodeNv12(argb: IntArray, width: Int, height: Int, out: ByteArray) {
        val frameSize = width * height
        var yIdx = 0
        var uvIdx = frameSize
        var i = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val c = argb[i++]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val luma = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                out[yIdx++] = luma.coerceIn(0, 255).toByte()
                if ((y and 1) == 0 && (x and 1) == 0 && uvIdx + 1 < out.size) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    out[uvIdx++] = u.coerceIn(0, 255).toByte()
                    out[uvIdx++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
    }
}
