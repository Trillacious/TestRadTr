package com.trillai.trillestradio.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.trillai.trillestradio.data.model.JailReportRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Generates a shareable high-resolution color screenshot card bitmap for a Just Busted profile:
 * color portrait photo, name, booking #, date/time, agency, physical features, charges, and bond.
 */
object JailCardSharer {

    suspend fun shareRecordCard(
        context: Context,
        record: JailReportRecord,
        sourceFilename: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderCardBitmap(record, sourceFilename)
            try {
                val shareDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                val safeName = record.bookingNumber.ifBlank { record.name.replace(Regex("[^a-zA-Z0-9]+"), "_") }
                val outFile = File(shareDir, "just_busted_${safeName}.png")
                outFile.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile,
                )
                val summary = buildString {
                    appendLine(record.name)
                    if (record.bookingNumber.isNotBlank()) appendLine("Booking #${record.bookingNumber}")
                    if (record.bookDateTime.isNotBlank()) appendLine("Booked: ${record.bookDateTime}")
                    if (record.bond.isNotBlank()) appendLine("Bond: ${record.bond}")
                    if (record.charges.isNotBlank()) appendLine("Charges: ${record.charges}")
                    append("Shared from Trill Safe Hood · Public arrest record (not a conviction).")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, summary)
                    putExtra(Intent.EXTRA_SUBJECT, "Just Busted: ${record.name}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, "Share Just Busted Profile").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun renderCardBitmap(record: JailReportRecord, sourceFilename: String): Bitmap {
        val width = 1080
        val height = 1620
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Futuristic dark gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.parseColor("#080D18"), Color.parseColor("#111B2E"), Color.parseColor("#090E1A")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer neon border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#00E5FF")
        }
        canvas.drawRoundRect(RectF(24f, 24f, width - 24f, height - 24f), 36f, 36f, borderPaint)

        // Header banner
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB300")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("TRILL SAFE HOOD  ·  JUST BUSTED", 64f, 92f, tagPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#90A4AE")
            textSize = 26f
            typeface = Typeface.MONOSPACE
        }
        val dateText = record.bookDateTime.ifBlank { sourceFilename }
        canvas.drawText(dateText, 64f, 130f, datePaint)

        // Full-color portrait box (preserves full RGB color)
        val photoBox = RectF(64f, 160f, width - 64f, 820f)
        val photoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                photoBox.left, photoBox.top, photoBox.right, photoBox.bottom,
                intArrayOf(Color.parseColor("#0D253F"), Color.parseColor("#1B1438")),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(photoBox, 28f, 28f, photoBg)
        val photoFilePath = record.imagePath.ifBlank { record.pageImagePath }
        val decodeOpts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val photoBmp = photoFilePath.takeIf { it.isNotBlank() && File(it).isFile }
            ?.let { runCatching { BitmapFactory.decodeFile(it, decodeOpts) }.getOrNull() }
        if (photoBmp != null) {
            try {
                // Fit-center crop while keeping head visible & vibrant full color
                val srcRatio = photoBmp.width.toFloat() / max(photoBmp.height, 1).toFloat()
                val dstRatio = photoBox.width() / photoBox.height()
                val srcRect = if (srcRatio > dstRatio) {
                    val cropW = (photoBmp.height * dstRatio).toInt().coerceIn(1, photoBmp.width)
                    val left = ((photoBmp.width - cropW) / 2).coerceAtLeast(0)
                    Rect(left, 0, left + cropW, photoBmp.height)
                } else {
                    val cropH = (photoBmp.width / dstRatio).toInt().coerceIn(1, photoBmp.height)
                    val top = min(((photoBmp.height - cropH) / 4).coerceAtLeast(0), photoBmp.height - cropH)
                    Rect(0, top, photoBmp.width, top + cropH)
                }
                val dstRect = RectF(photoBox.left + 8f, photoBox.top + 8f, photoBox.right - 8f, photoBox.bottom - 8f)
                canvas.save()
                val clipPath = android.graphics.Path().apply {
                    addRoundRect(dstRect, 24f, 24f, android.graphics.Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawBitmap(photoBmp, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
            } finally {
                photoBmp.recycle()
            }
        } else {
            val noPhotoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#607D8B")
                textSize = 36f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("NO PHOTO AVAILABLE", photoBox.centerX(), photoBox.centerY(), noPhotoPaint)
        }

        // Name & Booking #
        var y = 892f
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val nameLayout = StaticLayout.Builder.obtain(record.name, 0, record.name.length, namePaint, width - 128)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(64f, y)
        nameLayout.draw(canvas)
        canvas.restore()
        y += nameLayout.height + 14f

        val metaParts = buildList {
            if (record.bookingNumber.isNotBlank()) add("BOOKING #${record.bookingNumber}")
            if (record.age.isNotBlank()) add("AGE ${record.age}")
            if (record.arrestingAgency.isNotBlank()) add(record.arrestingAgency.uppercase())
        }
        if (metaParts.isNotEmpty()) {
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                textSize = 28f
                typeface = Typeface.MONOSPACE
            }
            canvas.drawText(metaParts.joinToString("  ·  ").take(54), 64f, y + 22f, metaPaint)
            y += 50f
        }

        // Bond highlight pill (if present)
        if (record.bond.isNotBlank()) {
            val bondRect = RectF(64f, y, width - 64f, y + 72f)
            canvas.drawRoundRect(bondRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2B2108")
            })
            canvas.drawRoundRect(bondRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.parseColor("#FFB300")
            })
            val bondTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFD54F")
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("BOND: ${record.bond}", 92f, y + 48f, bondTextPaint)
            y += 96f
        }

        // Physical Details row
        val detailsLine = buildList {
            if (record.sex.isNotBlank()) add("Sex: ${record.sex}")
            if (record.race.isNotBlank()) add("Race: ${record.race}")
            if (record.height.isNotBlank()) add("Ht: ${record.height}")
            if (record.weight.isNotBlank()) add("Wt: ${record.weight}")
            if (record.eyeColor.isNotBlank()) add("Eyes: ${record.eyeColor}")
            if (record.hairColor.isNotBlank()) add("Hair: ${record.hairColor}")
        }.joinToString("  ·  ")
        if (detailsLine.isNotBlank()) {
            val dp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B0BEC5")
                textSize = 26f
            }
            val layout = StaticLayout.Builder.obtain(detailsLine, 0, detailsLine.length, dp, width - 128)
                .setMaxLines(2)
                .build()
            canvas.save()
            canvas.translate(64f, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 18f
        }

        // Charges section
        val chargeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF5252")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("CHARGES", 64f, y + 24f, chargeLabelPaint)
        y += 38f

        val chargesText = record.charges.ifBlank { "No charges listed on source report." }
        val chargesPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECEFF1")
            textSize = 28f
        }
        val maxChargesH = (height - 130f - y).toInt().coerceAtLeast(80)
        val chargesLayout = StaticLayout.Builder.obtain(chargesText, 0, chargesText.length, chargesPaint, width - 128)
            .setLineSpacing(6f, 1f)
            .setMaxLines(max(3, maxChargesH / 38))
            .build()
        canvas.save()
        canvas.translate(64f, y)
        chargesLayout.draw(canvas)
        canvas.restore()

        // Footer disclaimer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#78909C")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Public record via Bradley County / Chattanoogan CDN · An arrest is not a conviction.",
            width / 2f,
            height - 62f,
            footerPaint,
        )

        return bmp
    }
}
