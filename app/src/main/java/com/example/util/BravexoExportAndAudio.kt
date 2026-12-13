package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.entity.TradeFillEntity
import com.example.domain.model.ClipTier
import com.example.ui.components.BravexoFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates high-resolution PNG exports of the Bravexo morphing logo (1080x1080)
 * and Trade Clip PnL cards (1080x1350) with zero storage permissions required
 * (uses MediaStore on Android 10+ and FileProvider for ShareSheet).
 */
object BravexoExportUtils {

    fun renderHighResLogoBitmap(sizePx: Int = 1080, phaseRad: Float = 0.8f): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy * 0.85f, sizePx * 0.72f,
                intArrayOf(Color.parseColor("#0A1A3D"), Color.parseColor("#030712")),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        // Draw morphing emblem
        drawLogoEmblem(canvas, cx, cy * 0.92f, sizePx * 0.30f, phaseRad)

        // Crisp branding subtitle
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = sizePx * 0.055f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText("BRAVEXO TERMINAL", cx, sizePx * 0.86f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7DD3FC")
            textSize = sizePx * 0.025f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("PAPER TRADING ON LIVE PUMP.FUN DATA", cx, sizePx * 0.91f, subPaint)

        return bmp
    }

    fun renderTradeClipCardBitmap(fill: TradeFillEntity): Bitmap {
        val width = 1080
        val height = 1350
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val tier = ClipTier.fromKey(fill.clipTier)

        val accentHex = when (tier) {
            ClipTier.MOONSHOT -> "#38BDF8"
            ClipTier.PROFIT -> "#34D399"
            ClipTier.BREAK_EVEN -> "#7DD3FC"
            ClipTier.REKT -> "#FB7185"
        }
        val accentColor = Color.parseColor(accentHex)

        // Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.parseColor("#07132B"), Color.parseColor("#030712"), Color.parseColor("#050A18")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Accent radial glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f, height * 0.32f, width * 0.58f,
                intArrayOf((accentColor and 0x00FFFFFF) or 0x44000000, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width * 0.5f, height * 0.32f, width * 0.58f, glowPaint)

        // Outer glass frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = (accentColor and 0x00FFFFFF) or 0x66000000
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 48f, 48f, framePaint)

        // Watermark logo top-center
        drawLogoEmblem(canvas, width / 2f, 220f, 105f, 1.1f)

        val tierPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText(tier.headline, width / 2f, 415f, tierPaint)

        val symPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 72f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${fill.symbol} / SOL", width / 2f, 510f, symPaint)

        // Big ROI %
        val roiSign = if (fill.roiPercent >= 0.0) "+" else ""
        val roiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 124f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("$roiSign${String.format(Locale.US, "%.1f", fill.roiPercent)}%", width / 2f, 695f, roiPaint)

        // SOL & USD PnL
        val pnlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 52f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${BravexoFormat.formatSignedSol(fill.realizedPnlSol, 4)}  (${BravexoFormat.formatSignedUsd(fill.realizedPnlUsd)})",
            width / 2f,
            790f,
            pnlPaint
        )

        // Entry MC -> Exit MC card
        val cardRect = RectF(104f, 875f, width - 104f, 1075f)
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B80B1326")
        }
        canvas.drawRoundRect(cardRect, 32f, 32f, cardFill)
        canvas.drawRoundRect(cardRect, 32f, 32f, framePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 30f
            typeface = Typeface.SANS_SERIF
            textAlign = Paint.Align.CENTER
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 46f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ENTRY MCAP  ->  EXIT MCAP", width / 2f, 945f, labelPaint)
        canvas.drawText(
            "${BravexoFormat.formatUsdCompact(fill.entryMcapUsd)}  ->  ${BravexoFormat.formatUsdCompact(fill.marketCapUsd)}",
            width / 2f,
            1025f,
            valPaint
        )

        // Footer watermark
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7DD3FC")
            textSize = 32f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.09f
        }
        canvas.drawText("BRAVEXO TERMINAL  |  VERIFIED PAPER TRADE", width / 2f, 1220f, footerPaint)

        return bmp
    }

    private fun drawLogoEmblem(canvas: Canvas, cx: Float, cy: Float, radius: Float, phase: Float) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius * 1.45f,
                intArrayOf(Color.parseColor("#5563AAEC"), Color.parseColor("#221D4ED8"), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius * 1.45f, haloPaint)

        // Exact official bravexo.pl 32x32 viewBox mapped onto radius
        val scale = (radius * 2f) / 26f
        fun px(vx: Float) = cx + (vx - 16f) * scale
        fun py(vy: Float) = cy + (vy - 16f) * scale

        // 1. Official split white-silver arms: (6,6)->(11.4,11.4) & (20.6,20.6)->(26,26)
        val armPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.9f * scale
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#F1F5F9")
        }
        canvas.drawLine(px(6f), py(6f), px(11.4f), py(11.4f), armPaint)
        canvas.drawLine(px(20.6f), py(20.6f), px(26f), py(26f), armPaint)

        // 2. Official sweeping cyan-teal gradient slash: (6,26)->(26,6)
        val slashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.1f * scale
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                px(5f), py(27f), px(27f), py(5f),
                intArrayOf(
                    Color.parseColor("#63AAEC"),
                    Color.parseColor("#6FD4D5"),
                    Color.parseColor("#B2D9DF"),
                    Color.parseColor("#6FD4D5")
                ),
                floatArrayOf(0f, 0.48f, 0.82f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(px(6f), py(26f), px(26f), py(6f), slashPaint)

        // 3. Official luminous apex orb at (26,6)
        val ax = px(26f)
        val ay = py(6f)
        val apexHaloFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#406FD4D5")
        }
        val apexHaloStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.55f * scale
            color = Color.parseColor("#80B2D9DF")
        }
        canvas.drawCircle(ax, ay, 3.8f * scale, apexHaloFill)
        canvas.drawCircle(ax, ay, 3.8f * scale, apexHaloStroke)

        val apexCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                px(25.4f), py(5.3f), 2.6f * scale,
                intArrayOf(
                    Color.parseColor("#F5FFFFFF"),
                    Color.parseColor("#F56FD4D5"),
                    Color.parseColor("#EB63AAEC")
                ),
                floatArrayOf(0f, 0.46f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(ax, ay, 2.0f * scale, apexCorePaint)

        val specPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EBFFFFFF")
        }
        canvas.drawCircle(px(25.35f), py(5.35f), 0.65f * scale, specPaint)
    }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filename: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$filename.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Bravexo")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                true
            }.getOrDefault(false)
        }

    suspend fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String, shareTitle: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val outFile = File(exportDir, "$fileName.png")
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, shareTitle)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(shareIntent, shareTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                true
            }.getOrDefault(false)
        }
}

/**
 * Pure PCM synthesized SFX for closed trade clips (Moonshot, Profit, Break-Even, Rekt).
 */
object TradeClipSoundPlayer {
    suspend fun playTierSfx(tier: ClipTier) = withContext(Dispatchers.Default) {
        runCatching {
            val sampleRate = 22_050
            val notes = when (tier) {
                ClipTier.MOONSHOT -> listOf(523.25 to 110, 659.25 to 110, 783.99 to 120, 1046.50 to 260)
                ClipTier.PROFIT -> listOf(440.0 to 110, 554.37 to 120, 659.25 to 220)
                ClipTier.BREAK_EVEN -> listOf(392.0 to 130, 440.0 to 160)
                ClipTier.REKT -> listOf(311.13 to 150, 261.63 to 160, 196.0 to 280)
            }
            val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
            val pcm = ShortArray(totalSamples)
            var cursor = 0
            for ((freq, durationMs) in notes) {
                val count = (sampleRate * durationMs) / 1000
                for (i in 0 until count) {
                    if (cursor >= pcm.size) break
                    val t = i.toDouble() / sampleRate
                    val env = when {
                        i < 200 -> i / 200.0
                        i > count - 400 -> ((count - i).coerceAtLeast(0)) / 400.0
                        else -> 1.0
                    }
                    val wave = sin(2.0 * PI * freq * t) * 0.72 + sin(4.0 * PI * freq * t) * 0.28
                    pcm[cursor++] = (wave * env * 9_500.0).toInt().coerceIn(-32767, 32767).toShort()
                }
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            kotlinx.coroutines.delay(notes.sumOf { it.second }.toLong() + 120L)
            track.stop()
            track.release()
        }
    }
}
