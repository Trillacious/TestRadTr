package com.trillai.trillestradio.data.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.contentstream.PDFStreamEngine
import com.tom_roush.pdfbox.contentstream.operator.DrawObject
import com.tom_roush.pdfbox.contentstream.operator.state.Concatenate
import com.tom_roush.pdfbox.contentstream.operator.state.Restore
import com.tom_roush.pdfbox.contentstream.operator.state.Save
import com.tom_roush.pdfbox.contentstream.operator.state.SetGraphicsStateParameters
import com.tom_roush.pdfbox.contentstream.operator.state.SetMatrix
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.rendering.ImageType
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import com.trillai.trillestradio.data.model.JailReport
import com.trillai.trillestradio.data.model.JailReportRecord
import com.trillai.trillestradio.data.model.JailReportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Downloads, parses, and extracts individual mugshot photos from the dated public
 * Bradley County "Just Busted" PDF on the Chattanoogan CDN.
 */
class JailReportClient(
    private val context: Context,
    private val httpClient: OkHttpClient,
) {
    companion object {
        const val CDN_DIRECTORY = JailReportUrl.DIRECTORY
        private const val MAX_PDF_BYTES = 30 * 1024 * 1024
        private const val MAX_PAGES = 100
        private const val MAX_FALLBACK_DAYS = 7
        private const val CLEVELAND_TIME_ZONE = "America/New_York"
        private const val RENDER_DPI = 144f

        fun urlForDate(year: Int, month: Int, day: Int): String =
            JailReportUrl.forDate(year, month, day)
    }

    init {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    /** Loads today's report, falling back up to [MAX_FALLBACK_DAYS] days if not yet posted. */
    suspend fun loadLatest(): JailReportResult = withContext(Dispatchers.IO) {
        val tz = TimeZone.getTimeZone(CLEVELAND_TIME_ZONE)
        val today = Calendar.getInstance(tz)
        var lastError: String? = null

        for (daysBack in 0..MAX_FALLBACK_DAYS) {
            val cal = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysBack) }
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH) + 1
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val result = fetchAndParseDate(year, month, day, isFallback = daysBack > 0, daysBack = daysBack)
            if (result.report != null) return@withContext result
            lastError = result.error
        }

        JailReportResult(
            error = lastError ?: "No Just Busted PDF found in the last ${MAX_FALLBACK_DAYS + 1} days.",
        )
    }

    /** Loads the report for an exact calendar date across all candidate filename paddings. */
    suspend fun loadForDate(year: Int, month: Int, day: Int): JailReportResult = withContext(Dispatchers.IO) {
        val tz = TimeZone.getTimeZone(CLEVELAND_TIME_ZONE)
        val today = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val target = Calendar.getInstance(tz).apply {
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = ((today.timeInMillis - target.timeInMillis) / 86_400_000L).toInt().coerceAtLeast(0)
        fetchAndParseDate(year, month, day, isFallback = false, daysBack = diffDays)
    }

    private fun fetchAndParseDate(
        year: Int,
        month: Int,
        day: Int,
        isFallback: Boolean,
        daysBack: Int,
    ): JailReportResult {
        return try {
            val tz = TimeZone.getTimeZone(CLEVELAND_TIME_ZONE)
            val cal = Calendar.getInstance(tz).apply { set(year, month - 1, day, 12, 0, 0) }
            val dateLabel = SimpleDateFormat("MMMM d, yyyy", Locale.US).apply {
                timeZone = tz
            }.format(cal.time)
            val dateKey = JailReportUrl.dateKey(year, month, day)

            val (pdf, sourceUrl) = resolveAndDownloadPdf(year, month, day, dateKey)
            val reportDir = reportDirectory(dateKey)
            val pageTexts = mutableListOf<String>()
            val pageImages = mutableListOf<String>()
            val pageNameYs = mutableListOf<List<Float>>()
            val pageHeights = mutableListOf<Float>()
            val pageMugshots = mutableListOf<List<PositionedImage>>()

            PDDocument.load(pdf).use { document ->
                if (document.numberOfPages > MAX_PAGES) {
                    throw IOException("This PDF has more than $MAX_PAGES pages; refusing a partial report.")
                }
                val pageCount = minOf(document.numberOfPages, MAX_PAGES)
                val renderer = PDFRenderer(document)

                for (pageIndex in 0 until pageCount) {
                    val page = document.getPage(pageIndex)
                    val pageBox = page.cropBox ?: page.mediaBox
                    val pageWidthPt = pageBox.width.coerceAtLeast(1f)
                    val pageHeightPt = pageBox.height.coerceAtLeast(1f)
                    pageHeights += pageHeightPt

                    // Extract text + exact vertical anchor Y (distance from top in PDF points) for each Offender's Name
                    val stripper = AnchoredTextStripper()
                    stripper.sortByPosition = true
                    stripper.startPage = pageIndex + 1
                    stripper.endPage = pageIndex + 1
                    pageTexts += stripper.getText(document)
                    pageNameYs += stripper.anchorTopYs

                    // Render full page JPEG for verification and crop fallback
                    val pagePath = runCatching {
                        val bitmap = renderer.renderImageWithDPI(pageIndex, RENDER_DPI, ImageType.RGB)
                        try {
                            saveBitmap(bitmap, File(reportDir, "page-${pageIndex + 1}.jpg"))
                        } finally {
                            bitmap.recycle()
                        }
                    }.getOrDefault("")
                    pageImages += pagePath

                    // Extract embedded images with their page coordinates (top-down pt)
                    pageMugshots += extractPositionedMugshots(page, pageWidthPt, pageHeightPt, pageIndex, reportDir)
                }
            }

            val parsed = JailReportTextParser.parse(pageTexts, dateKey = dateKey)
            val records = assignMugshotsToRecords(
                parsed = parsed,
                pageImages = pageImages,
                pageNameYs = pageNameYs,
                pageHeights = pageHeights,
                pageMugshots = pageMugshots,
                reportDir = reportDir,
            )

            JailReportResult(
                report = JailReport(
                    sourceUrl = sourceUrl,
                    dateLabel = dateLabel,
                    records = records,
                    pageImagePaths = pageImages,
                    year = year,
                    month = month,
                    day = day,
                    isFallbackDate = isFallback,
                    daysBackFromToday = daysBack,
                ),
            )
        } catch (error: Exception) {
            JailReportResult(error = error.localizedMessage ?: "Unable to load the Bradley County report.")
        }
    }

    private fun resolveAndDownloadPdf(
        year: Int,
        month: Int,
        day: Int,
        dateKey: String,
    ): Pair<File, String> {
        val directory = File(context.cacheDir, "jail-reports").apply { mkdirs() }
        val target = File(directory, "arrests-$dateKey.pdf")
        val metaFile = File(directory, "arrests-$dateKey.url")
        val candidates = JailReportUrl.candidatesForDate(year, month, day)

        // Reuse valid cached PDF if already downloaded (refresh only tries network if missing or stale)
        if (target.isFile && isValidPdf(target) && metaFile.isFile) {
            val cachedUrl = metaFile.readText().trim().ifBlank { candidates.first() }
            return target to cachedUrl
        }

        val partial = File(directory, "arrests-$dateKey.pdf.part")
        var lastCode = 0
        var lastError: String? = null

        for (candidateUrl in candidates) {
            val request = Request.Builder()
                .url(candidateUrl)
                .header("Accept", "application/pdf,*/*")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 TrillSafeHood/1.0")
                .build()
            try {
                httpClient.newCall(request).execute().use { response ->
                    lastCode = response.code
                    if (!response.isSuccessful) return@use
                    val body = response.body ?: return@use
                    body.byteStream().use { input ->
                        partial.outputStream().use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                if (total > MAX_PDF_BYTES) {
                                    throw IOException("PDF exceeds the 30 MB safety limit.")
                                }
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                    if (isValidPdf(partial)) {
                        if (target.exists()) target.delete()
                        if (!partial.renameTo(target)) {
                            throw IOException("Unable to store the downloaded PDF.")
                        }
                        metaFile.writeText(candidateUrl)
                        return target to candidateUrl
                    } else {
                        partial.delete()
                    }
                }
            } catch (e: IOException) {
                partial.delete()
                lastError = e.localizedMessage
            }
        }

        val msg = when {
            lastCode == 404 -> "No report published for $dateKey (tried ${candidates.size} CDN filename formats)."
            lastCode > 0 -> "CDN returned HTTP $lastCode for $dateKey."
            !lastError.isNullOrBlank() -> lastError
            else -> "Unable to reach the Just Busted CDN."
        }
        throw IOException(msg)
    }

    private fun isValidPdf(file: File): Boolean {
        if (!file.isFile || file.length() < 5L) return false
        return runCatching {
            file.inputStream().use {
                val header = ByteArray(5)
                val count = it.read(header)
                count == 5 && String(header, Charsets.US_ASCII) == "%PDF-"
            }
        }.getOrDefault(false)
    }

    private data class PositionedImage(
        val filePath: String,
        val topY: Float,
        val bottomY: Float,
        val leftX: Float,
        val width: Float,
        val height: Float,
        val isColor: Boolean = true,
    ) {
        val centerY: Float get() = (topY + bottomY) / 2f
    }

    /** Tracks the top-down vertical Y coordinate of each "Offender's Name" line. */
    private class AnchoredTextStripper : PDFTextStripper() {
        val anchorTopYs = mutableListOf<Float>()
        private val lineRegex = Regex("Offender'?s\\s+Name\\s*:", RegexOption.IGNORE_CASE)

        override fun writeString(string: String?, textPositions: MutableList<TextPosition>?) {
            if (!string.isNullOrBlank() && !textPositions.isNullOrEmpty()) {
                if (lineRegex.containsMatchIn(string)) {
                    val y = textPositions.first().yDirAdj
                    if (anchorTopYs.none { abs(it - y) < 8f }) {
                        anchorTopYs += y
                    }
                }
            }
            super.writeString(string, textPositions)
        }
    }

    /** Uses PDFStreamEngine to extract embedded images along with their rendered bounding box. */
    private fun extractPositionedMugshots(
        page: PDPage,
        pageWidthPt: Float,
        pageHeightPt: Float,
        pageIndex: Int,
        reportDir: File,
    ): List<PositionedImage> {
        val results = mutableListOf<PositionedImage>()
        var seq = 0

        val engine = object : PDFStreamEngine() {
            init {
                addOperator(Concatenate())
                addOperator(DrawObject())
                addOperator(SetGraphicsStateParameters())
                addOperator(Save())
                addOperator(Restore())
                addOperator(SetMatrix())
            }

            override fun processOperator(
                operator: com.tom_roush.pdfbox.contentstream.operator.Operator,
                operands: MutableList<COSBase>,
            ) {
                if (operator.name == "Do" && operands.isNotEmpty()) {
                    val cosName = operands[0] as? COSName
                    val xObj = cosName?.let { runCatching { resources.getXObject(it) }.getOrNull() }
                    when (xObj) {
                        is PDImageXObject -> {
                            // Never extract monochrome stencil masks as mugshot portraits
                            if (xObj.isStencil) return
                            val ctm = graphicsState.currentTransformationMatrix
                            val w = abs(ctm.scalingFactorX).coerceAtLeast(1f)
                            val h = abs(ctm.scalingFactorY).coerceAtLeast(1f)
                            val leftX = ctm.translateX
                            // Convert bottom-up PDF Y into top-down Y matching PDFTextStripper.yDirAdj
                            val bottomY = pageHeightPt - ctm.translateY
                            val topY = bottomY - h
                            val aspect = w / h
                            val areaRatio = (w * h) / (pageWidthPt * pageHeightPt)

                            // Filter out tiny icons, ultra-wide banners, and full-page background scans
                            val isPortraitCandidate =
                                w >= 38f && h >= 42f &&
                                    aspect in 0.45f..1.85f &&
                                    areaRatio < 0.55f &&
                                    seq < 32

                            if (isPortraitCandidate) {
                                runCatching {
                                    val componentCount = runCatching { xObj.colorSpace?.numberOfComponents ?: 3 }.getOrDefault(3)
                                    val bitmap = xObj.image
                                    try {
                                        if (bitmap.width >= 48 && bitmap.height >= 48) {
                                            val isColor = componentCount >= 3 || hasColorPixels(bitmap)
                                            // Skip pure 1-channel grayscale mask layers so full-color page crops or RGB XObjects win
                                            if (!isColor && componentCount < 3) return@runCatching
                                            seq++
                                            val file = File(reportDir, "p${pageIndex + 1}-mug-$seq.jpg")
                                            val path = saveBitmap(bitmap, file)
                                            results += PositionedImage(
                                                filePath = path,
                                                topY = topY,
                                                bottomY = bottomY,
                                                leftX = leftX,
                                                width = w,
                                                height = h,
                                                isColor = isColor,
                                            )
                                        }
                                    } finally {
                                        bitmap.recycle()
                                    }
                                }
                            }
                        }
                        is PDFormXObject -> showForm(xObj)
                    }
                } else {
                    super.processOperator(operator, operands)
                }
            }
        }

        runCatching { engine.processPage(page) }
        return results.sortedWith(compareBy({ it.topY }, { it.leftX }))
    }

    private fun assignMugshotsToRecords(
        parsed: List<JailReportRecord>,
        pageImages: List<String>,
        pageNameYs: List<List<Float>>,
        pageHeights: List<Float>,
        pageMugshots: List<List<PositionedImage>>,
        reportDir: File,
    ): List<JailReportRecord> {
        val byPage = parsed.groupBy { it.pageIndex }
        val resolved = mutableMapOf<String, JailReportRecord>()

        byPage.forEach { (pageIndex, pageRecords) ->
            val pagePath = pageImages.getOrElse(pageIndex) { "" }
            val nameYs = pageNameYs.getOrElse(pageIndex) { emptyList() }
            val pageHeightPt = pageHeights.getOrElse(pageIndex) { 792f }.coerceAtLeast(1f)
            val candidates = pageMugshots.getOrElse(pageIndex) { emptyList() }
            val usedIndices = mutableSetOf<Int>()

            // Lazy-decode rendered page bitmap in explicit ARGB_8888 full color for crop fallback
            var pageBitmap: Bitmap? = null
            fun getPageBitmap(): Bitmap? {
                if (pageBitmap == null && pagePath.isNotBlank()) {
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    pageBitmap = runCatching { BitmapFactory.decodeFile(pagePath, opts) }.getOrNull()
                }
                return pageBitmap
            }

            try {
                pageRecords.forEachIndexed { idx, record ->
                    val anchorY = nameYs.getOrNull(idx)
                    var matchedPath = ""
                    var isIndividual = false

                    if (candidates.size == pageRecords.size) {
                        // Exact 1:1 count in reading order
                        matchedPath = candidates[idx].filePath
                        usedIndices.add(idx)
                        isIndividual = true
                    } else if (candidates.isNotEmpty() && anchorY != null) {
                        // Match closest unused mugshot vertically within the record's band
                        val nextAnchorY = nameYs.getOrNull(idx + 1) ?: pageHeightPt
                        val bandTop = (anchorY - 35f).coerceAtLeast(0f)
                        val bandBottom = (nextAnchorY - 8f).coerceAtLeast(anchorY + 80f)
                        var bestIdx = -1
                        var bestDist = Float.MAX_VALUE
                        candidates.forEachIndexed { cIdx, img ->
                            if (cIdx in usedIndices) return@forEachIndexed
                            val dist = abs(img.centerY - (anchorY + 35f))
                            val insideBand = img.centerY in bandTop..bandBottom
                            if ((insideBand || dist < 120f) && dist < bestDist) {
                                bestDist = dist
                                bestIdx = cIdx
                            }
                        }
                        if (bestIdx >= 0) {
                            matchedPath = candidates[bestIdx].filePath
                            usedIndices.add(bestIdx)
                            isIndividual = true
                        }
                    }

                    // Fallback: crop the portrait column from the rendered PDF page for this record's vertical band
                    if (matchedPath.isBlank() && pageRecords.isNotEmpty()) {
                        val bmp = getPageBitmap()
                        if (bmp != null) {
                            val topRatio = if (anchorY != null) {
                                ((anchorY - 12f) / pageHeightPt).coerceIn(0f, 0.9f)
                            } else {
                                (idx.toFloat() / pageRecords.size.toFloat()).coerceIn(0f, 0.9f)
                            }
                            val nextRatio = if (anchorY != null) {
                                val nextY = nameYs.getOrNull(idx + 1) ?: (anchorY + (pageHeightPt / max(pageRecords.size, 2)))
                                (nextY / pageHeightPt).coerceIn(topRatio + 0.14f, 1f)
                            } else {
                                ((idx + 1).toFloat() / pageRecords.size.toFloat()).coerceIn(topRatio + 0.14f, 1f)
                            }
                            val cropTop = (bmp.height * topRatio).toInt().coerceIn(0, bmp.height - 2)
                            val cropHeight = min(
                                (bmp.height * (nextRatio - topRatio)).toInt().coerceAtLeast(80),
                                bmp.height - cropTop,
                            )
                            val cropWidth = (bmp.width * 0.28f).toInt().coerceIn(80, bmp.width)
                            if (cropHeight > 40 && cropWidth > 40) {
                                runCatching {
                                    val cropped = Bitmap.createBitmap(bmp, 0, cropTop, cropWidth, cropHeight)
                                    try {
                                        val file = File(reportDir, "p${pageIndex + 1}-crop-${idx + 1}.jpg")
                                        matchedPath = saveBitmap(cropped, file)
                                        isIndividual = true
                                    } finally {
                                        cropped.recycle()
                                    }
                                }
                            }
                        }
                    }

                    resolved[record.id] = record.copy(
                        imagePath = matchedPath.ifBlank { pagePath },
                        pageImagePath = pagePath,
                        hasIndividualPhoto = isIndividual,
                    )
                }
            } finally {
                pageBitmap?.recycle()
            }
        }

        return parsed.map { resolved[it.id] ?: it }
    }

    private fun reportDirectory(dateKey: String): File =
        File(context.filesDir, "jail-reports/$dateKey").apply { mkdirs() }

    private fun hasColorPixels(bitmap: Bitmap): Boolean {
        val stepX = (bitmap.width / 16).coerceAtLeast(1)
        val stepY = (bitmap.height / 16).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val p = bitmap.getPixel(x, y)
                val r = android.graphics.Color.red(p)
                val g = android.graphics.Color.green(p)
                val b = android.graphics.Color.blue(p)
                if (max(r, max(g, b)) - min(r, min(g, b)) >= 14) return true
                x += stepX
            }
            y += stepY
        }
        return false
    }

    private fun saveBitmap(bitmap: Bitmap, file: File): String {
        file.parentFile?.mkdirs()
        // Always ensure full-color ARGB_8888 output (never grayscale or RGB_565 degraded).
        // If transparent pixels exist from a PDF mask, composite over white so portraits stay bright & vivid.
        val needsComposite = bitmap.hasAlpha()
        val colorBitmap = when {
            needsComposite -> Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888).also { out ->
                val canvas = android.graphics.Canvas(out)
                canvas.drawColor(android.graphics.Color.WHITE)
                canvas.drawBitmap(bitmap, 0f, 0f, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            }
            bitmap.config != Bitmap.Config.ARGB_8888 -> bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
            else -> bitmap
        }
        try {
            file.outputStream().use { output ->
                if (!colorBitmap.compress(Bitmap.CompressFormat.JPEG, 94, output)) {
                    throw IOException("Unable to encode ${file.name}.")
                }
            }
        } finally {
            if (colorBitmap !== bitmap) colorBitmap.recycle()
        }
        return file.absolutePath
    }
}
