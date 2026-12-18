package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.CanvasSticker
import com.example.model.ImageEditorState
import com.example.model.InkStroke
import com.example.model.MediaKind
import com.example.model.PdfDocumentState
import com.example.model.PdfPageData
import com.example.model.StampType
import com.example.model.StatusItem
import com.example.model.StickerKind
import com.example.model.StickyNote
import com.example.model.TextLayer
import com.example.model.toColorMatrixArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object MediaExportHelper {

    fun queryDisplayName(context: Context, uri: Uri, fallback: String): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return@runCatching c.getString(idx)
            }
        }
        uri.lastPathSegment?.substringAfterLast('/')
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback

    suspend fun loadBitmapSafely(
        context: Context,
        drawableRes: Int?,
        uriString: String?,
        maxDim: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (!uriString.isNullOrBlank()) {
                val uri = Uri.parse(uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            } else if (drawableRes != null) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, drawableRes, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                }
                BitmapFactory.decodeResource(context.resources, drawableRes, opts)
            } else {
                null
            }
        }.getOrNull()
    }

    /**
     * Scoped Storage MediaStore saver for Status Saver items (images AND videos!).
     * Uses IS_PENDING = 1 until stream copy completes, then flips to IS_PENDING = 0.
     */
    suspend fun saveStatusToMediaStore(
        context: Context,
        item: StatusItem,
    ): String? = withContext(Dispatchers.IO) {
        val safeTitle = item.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "status" }
        val isVideo = item.kind == MediaKind.VIDEO && !item.uriString.isNullOrBlank() && item.mimeType.startsWith("video/")
        val ext = if (isVideo) "mp4" else "jpg"
        val mime = if (isVideo) "video/mp4" else "image/jpeg"
        val fileName = "Pastel_${safeTitle}_${System.currentTimeMillis()}.$ext"

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = if (isVideo) {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }
                val relPath = if (isVideo) {
                    "${Environment.DIRECTORY_MOVIES}/PastelStudio/Statuses"
                } else {
                    "${Environment.DIRECTORY_PICTURES}/PastelStudio/Statuses"
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val destUri = context.contentResolver.insert(collection, values) ?: return@runCatching null
                val copied = try {
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        if (!item.uriString.isNullOrBlank()) {
                            context.contentResolver.openInputStream(Uri.parse(item.uriString))?.use { input ->
                                input.copyTo(out)
                                true
                            } ?: false
                        } else if (item.drawableRes != null) {
                            val bmp = BitmapFactory.decodeResource(context.resources, item.drawableRes)
                            bmp?.compress(Bitmap.CompressFormat.JPEG, 94, out) ?: false
                        } else false
                    } ?: false
                } catch (_: Throwable) {
                    false
                }

                if (!copied) {
                    context.contentResolver.delete(destUri, null, null)
                    return@runCatching null
                }

                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(destUri, values, null, null)
                destUri.toString()
            } else {
                val dir = File(context.filesDir, "studio/statuses").apply { mkdirs() }
                val destFile = File(dir, fileName)
                FileOutputStream(destFile).use { out ->
                    if (!item.uriString.isNullOrBlank()) {
                        context.contentResolver.openInputStream(Uri.parse(item.uriString))?.use { input ->
                            input.copyTo(out)
                        }
                    } else if (item.drawableRes != null) {
                        val bmp = BitmapFactory.decodeResource(context.resources, item.drawableRes)
                        bmp?.compress(Bitmap.CompressFormat.JPEG, 94, out)
                    }
                }
                destFile.absolutePath
            }
        }.getOrNull()
    }

    /**
     * Renders high-res Image Studio composite (crop + rotate + filter + doodles + stickers + text layers).
     */
    suspend fun renderEditedBitmap(
        context: Context,
        state: ImageEditorState,
        outputSize: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.Default) {
        val raw = loadBitmapSafely(context, state.sourceDrawableRes, state.sourceUriString, maxDim = outputSize)
            ?: return@withContext null

        val rotated = if (state.rotationDegrees % 360f != 0f) {
            val matrix = Matrix().apply { postRotate(state.rotationDegrees) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        } else raw

        val targetRatio = state.cropRatio.ratio ?: (rotated.width.toFloat() / rotated.height.coerceAtLeast(1))
        val outW = if (targetRatio >= 1f) outputSize else (outputSize * targetRatio).toInt().coerceAtLeast(360)
        val outH = if (targetRatio >= 1f) (outputSize / targetRatio).toInt().coerceAtLeast(360) else outputSize

        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(state.filter.toColorMatrixArray()))
        }
        val scale = maxOf(outW.toFloat() / rotated.width, outH.toFloat() / rotated.height)
        val drawW = rotated.width * scale
        val drawH = rotated.height * scale
        val left = (outW - drawW) / 2f
        val top = (outH - drawH) / 2f
        canvas.drawBitmap(rotated, null, RectF(left, top, left + drawW, top + drawH), filterPaint)

        // Doodle strokes
        state.strokes.forEach { stroke ->
            drawAndroidStroke(canvas, stroke, outW.toFloat(), outH.toFloat())
        }

        val displayTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.quicksand)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        val scriptTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.caveat)
        }.getOrNull() ?: Typeface.SERIF

        // Stickers
        state.stickers.forEach { sticker ->
            drawAndroidSticker(canvas, sticker, outW.toFloat(), outH.toFloat(), displayTypeface)
        }

        // Dedicated non-destructive TextLayer stack
        state.textLayers.forEach { layer ->
            drawAndroidTextLayer(
                canvas = canvas,
                layer = layer,
                w = outW.toFloat(),
                h = outH.toFloat(),
                typeface = if (layer.isHandwritten) scriptTypeface else displayTypeface,
            )
        }

        result
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        displayName: String,
        subFolder: String = "PastelStudio/Edits",
    ): String? = withContext(Dispatchers.IO) {
        val fileName = "${displayName}_${System.currentTimeMillis()}.jpg"
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$subFolder")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri.toString()
            } else {
                val dir = File(context.filesDir, "studio/edits").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                file.absolutePath
            }
        }.getOrNull()
    }

    suspend fun saveBitmapAsPdfFile(
        context: Context,
        bitmap: Bitmap,
        fileNameNoExt: String,
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "studio").apply { mkdirs() }
            val pdfFile = File(dir, "$fileNameNoExt.pdf")
            val document = buildSingleImagePdfDocument(bitmap)
            FileOutputStream(pdfFile).use { out -> document.writeTo(out) }
            document.close()
            pdfFile
        }.getOrNull()
    }

    suspend fun writeBitmapPdfToUri(
        context: Context,
        bitmap: Bitmap,
        destUri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val document = buildSingleImagePdfDocument(bitmap)
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                document.writeTo(out)
            } ?: run {
                document.close()
                return@runCatching false
            }
            document.close()
            true
        }.getOrDefault(false)
    }

    private fun buildSingleImagePdfDocument(bitmap: Bitmap): PdfDocument {
        val pageW = 595
        val pageH = 842
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(android.graphics.Color.rgb(255, 251, 249))

        val margin = 40f
        val availW = pageW - margin * 2
        val availH = pageH - margin * 2 - 42f
        val scale = min(availW / bitmap.width, availH / bitmap.height)
        val dw = bitmap.width * scale
        val dh = bitmap.height * scale
        val left = (pageW - dw) / 2f
        val top = margin + (availH - dh) / 2f
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG))

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(123, 111, 108)
            textSize = 11f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Created with Pastel Studio", pageW / 2f, pageH - 22f, footerPaint)
        document.finishPage(page)
        return document
    }

    /**
     * Flattens ALL annotations (strokes, highlights, sticky notes, plain text, stamps)
     * across every page onto a brand-new PDF document and writes it to [destUri] via CreateDocument.
     * Never modifies the original source PDF.
     */
    suspend fun exportFlattenedPdfToUri(
        context: Context,
        pdfState: PdfDocumentState,
        destUri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val document = buildFlattenedPdfDocument(context, pdfState)
            val ok = context.contentResolver.openOutputStream(destUri)?.use { out ->
                document.writeTo(out)
                true
            } ?: false
            document.close()
            ok
        }.getOrDefault(false)
    }

    suspend fun exportFlattenedPdfToCache(
        context: Context,
        pdfState: PdfDocumentState,
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val safe = pdfState.fileName.removeSuffix(".pdf").replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val outFile = File(dir, "${safe}_annotated.pdf")
            val document = buildFlattenedPdfDocument(context, pdfState)
            FileOutputStream(outFile).use { out -> document.writeTo(out) }
            document.close()
            outFile
        }.getOrNull()
    }

    private suspend fun buildFlattenedPdfDocument(
        context: Context,
        pdfState: PdfDocumentState,
    ): PdfDocument {
        val pageW = 595
        val pageH = 804
        val document = PdfDocument()
        val noteFont = runCatching {
            ResourcesCompat.getFont(context, R.font.caveat)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        pdfState.pages.forEachIndexed { idx, pg ->
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
            val page = document.startPage(info)
            val canvas = page.canvas
            canvas.drawColor(android.graphics.Color.WHITE)

            if (pg.isRealPdfPage) {
                val baseBmp = renderPdfPageBitmap(
                    context = context,
                    uriString = pdfState.uriString,
                    internalFilePath = pdfState.internalFilePath,
                    pageIndex = pg.realPdfPageIndex,
                    targetWidth = 1100,
                )
                if (baseBmp != null) {
                    val scale = min(pageW.toFloat() / baseBmp.width, pageH.toFloat() / baseBmp.height)
                    val dw = baseBmp.width * scale
                    val dh = baseBmp.height * scale
                    canvas.drawBitmap(
                        baseBmp,
                        null,
                        RectF((pageW - dw) / 2f, (pageH - dh) / 2f, (pageW + dw) / 2f, (pageH + dh) / 2f),
                        Paint(Paint.FILTER_BITMAP_FLAG),
                    )
                }
            } else {
                drawSamplePdfPageContent(canvas, pg, pageW.toFloat(), pageH.toFloat())
            }

            // Freehand pen & highlighter strokes
            pg.strokes.forEach { stroke ->
                drawAndroidStroke(canvas, stroke, pageW.toFloat(), pageH.toFloat())
            }

            // Pastel Stamps
            pg.stamps.forEach { st ->
                drawAndroidPdfStamp(canvas, st.x * pageW, st.y * pageH, min(pageW, pageH) * 0.045f, st.type, st.colorValue.toInt())
            }

            // Sticky Notes & Plain Text Annotations
            pg.stickyNotes.forEach { note ->
                drawAndroidStickyNote(canvas, note, pageW.toFloat(), pageH.toFloat(), noteFont)
            }

            document.finishPage(page)
        }
        return document
    }

    private fun drawSamplePdfPageContent(canvas: Canvas, page: PdfPageData, w: Float, h: Float) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        page.lines.forEach { line ->
            val ly = line.yNorm * h
            val lh = line.heightNorm * h
            if (line.highlightColor != null && line.highlightWidthFrac > 0f) {
                linePaint.color = line.highlightColor.toArgb()
                canvas.drawRoundRect(
                    RectF(
                        line.highlightStartFrac * w,
                        ly - lh * 0.35f + line.highlightOffsetY * h,
                        (line.highlightStartFrac + line.highlightWidthFrac) * w,
                        ly + lh * 1.55f + line.highlightOffsetY * h,
                    ),
                    lh * 0.6f,
                    lh * 0.6f,
                    linePaint,
                )
            }
            linePaint.color = if (line.isHeading) {
                android.graphics.Color.rgb(216, 213, 212)
            } else {
                android.graphics.Color.rgb(230, 227, 226)
            }
            canvas.drawRoundRect(
                RectF(line.xStartFrac * w, ly, (line.xStartFrac + line.widthFrac) * w, ly + lh),
                lh / 2f,
                lh / 2f,
                linePaint,
            )
        }
    }

    private fun drawAndroidStickyNote(
        canvas: Canvas,
        note: StickyNote,
        w: Float,
        h: Float,
        typeface: Typeface,
    ) {
        canvas.save()
        canvas.translate(note.x * w, note.y * h)
        canvas.rotate(note.rotationDeg)
        val noteW = w * 0.21f
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(66, 54, 56)
            textSize = w * 0.029f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val layout = StaticLayout.Builder.obtain(note.text, 0, note.text.length, textPaint, (noteW - 18f).toInt().coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        val noteH = layout.height + 24f

        if (!note.isPlainText) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = note.backgroundColor.toArgb() }
            canvas.drawRoundRect(RectF(-noteW / 2f, -noteH / 2f, noteW / 2f, noteH / 2f), 8f, 8f, bg)
            if (note.hasTape) {
                val tape = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(180, 233, 207, 200) }
                canvas.drawRect(RectF(-14f, -noteH / 2f - 8f, 14f, -noteH / 2f + 10f), tape)
            }
        }
        canvas.translate(-layout.width / 2f, -layout.height / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawAndroidPdfStamp(canvas: Canvas, cx: Float, cy: Float, r: Float, type: StampType, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        when (type) {
            StampType.HEART -> {
                val p = Path().apply {
                    moveTo(cx, cy + r * 0.8f)
                    cubicTo(cx - r * 1.1f, cy + r * 0.1f, cx - r * 1.0f, cy - r * 0.9f, cx, cy - r * 0.25f)
                    cubicTo(cx + r * 1.0f, cy - r * 0.9f, cx + r * 1.1f, cy + r * 0.1f, cx, cy + r * 0.8f)
                    close()
                }
                canvas.drawPath(p, paint)
            }
            StampType.STAR -> {
                canvas.save()
                canvas.translate(cx, cy)
                canvas.drawPath(createStarPath(r, r * 0.48f), paint)
                canvas.restore()
            }
            StampType.CHECK -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = r * 0.30f
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeJoin = Paint.Join.ROUND
                val p = Path().apply {
                    moveTo(cx - r * 0.65f, cy)
                    lineTo(cx - r * 0.15f, cy + r * 0.55f)
                    lineTo(cx + r * 0.72f, cy - r * 0.55f)
                }
                canvas.drawPath(p, paint)
            }
            StampType.SPARKLE -> {
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    quadTo(cx, cy, cx + r, cy)
                    quadTo(cx, cy, cx, cy + r)
                    quadTo(cx, cy, cx - r, cy)
                    quadTo(cx, cy, cx, cy - r)
                    close()
                }
                canvas.drawPath(p, paint)
            }
        }
    }

    suspend fun getPdfPageCount(context: Context, uriString: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            } ?: 0
        }.getOrDefault(0)
    }

    suspend fun renderPdfPageBitmap(
        context: Context,
        uriString: String?,
        internalFilePath: String?,
        pageIndex: Int,
        targetWidth: Int = 960,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val pfd: ParcelFileDescriptor = when {
                !internalFilePath.isNullOrBlank() ->
                    ParcelFileDescriptor.open(File(internalFilePath), ParcelFileDescriptor.MODE_READ_ONLY)
                !uriString.isNullOrBlank() ->
                    context.contentResolver.openFileDescriptor(Uri.parse(uriString), "r") ?: return@runCatching null
                else -> return@runCatching null
            }
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return@runCatching null
                    renderer.openPage(pageIndex).use { page ->
                        val ratio = page.height.toFloat() / page.width.coerceAtLeast(1)
                        val w = targetWidth
                        val h = (targetWidth * ratio).toInt().coerceAtLeast(100)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    suspend fun shareStatusItem(context: Context, item: StatusItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val isVideo = item.kind == MediaKind.VIDEO && item.mimeType.startsWith("video/") && !item.uriString.isNullOrBlank()
            val ext = if (isVideo) "mp4" else "jpg"
            val mime = if (isVideo) "video/mp4" else "image/jpeg"
            val outFile = File(dir, "pastel_share_${System.currentTimeMillis()}.$ext")

            if (!item.uriString.isNullOrBlank()) {
                context.contentResolver.openInputStream(Uri.parse(item.uriString))?.use { input ->
                    FileOutputStream(outFile).use { out -> input.copyTo(out) }
                } ?: return@runCatching false
            } else if (item.drawableRes != null) {
                val bmp = BitmapFactory.decodeResource(context.resources, item.drawableRes) ?: return@runCatching false
                FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            } else return@runCatching false

            withContext(Dispatchers.Main) {
                shareFile(context, outFile, mime, "Share ${item.title}")
            }
            true
        }.getOrDefault(false)
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }
    }

    private fun drawAndroidStroke(canvas: Canvas, stroke: InkStroke, w: Float, h: Float) {
        if (stroke.points.size < 2) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stroke.colorValue.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = stroke.strokeWidthNorm * min(w, h)
        }
        val path = Path().apply {
            moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
            for (i in 1 until stroke.points.size) {
                lineTo(stroke.points[i].x * w, stroke.points[i].y * h)
            }
        }
        canvas.drawPath(path, paint)
    }

    private fun drawAndroidTextLayer(
        canvas: Canvas,
        layer: TextLayer,
        w: Float,
        h: Float,
        typeface: Typeface,
    ) {
        canvas.save()
        canvas.translate(layer.x * w, layer.y * h)
        canvas.rotate(layer.rotationDeg)
        val fontSize = min(w, h) * 0.056f * layer.scale
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = fontSize
            textAlign = Paint.Align.CENTER
            color = layer.colorValue.toInt()
        }
        val lines = layer.text.split("\n")
        val lineHeight = fontSize * 1.15f
        val maxWidth = lines.maxOfOrNull { textPaint.measureText(it) } ?: 100f
        val totalHeight = lines.size * lineHeight

        if (layer.hasPillBackground) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
            val padX = fontSize * 0.55f
            val padY = fontSize * 0.30f
            canvas.drawRoundRect(
                RectF(-maxWidth / 2f - padX, -totalHeight / 2f - padY, maxWidth / 2f + padX, totalHeight / 2f + padY),
                fontSize * 0.6f,
                fontSize * 0.6f,
                bg,
            )
        } else {
            val stroke = Paint(textPaint).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = fontSize * 0.24f
                strokeJoin = Paint.Join.ROUND
            }
            val startY = -totalHeight / 2f + fontSize * 0.85f
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, 0f, startY + idx * lineHeight, stroke)
            }
        }

        val startY = -totalHeight / 2f + fontSize * 0.85f
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, 0f, startY + idx * lineHeight, textPaint)
        }
        canvas.restore()
    }

    private fun drawAndroidSticker(
        canvas: Canvas,
        sticker: CanvasSticker,
        w: Float,
        h: Float,
        typeface: Typeface,
    ) {
        canvas.save()
        canvas.translate(sticker.x * w, sticker.y * h)
        canvas.rotate(sticker.rotationDeg)
        val unit = min(w, h) * 0.14f * sticker.scale
        when (sticker.kind) {
            StickerKind.SMILE_STAR -> {
                val star = createStarPath(unit * 0.86f, unit * 0.44f)
                canvas.drawPath(star, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.24f
                    strokeJoin = Paint.Join.ROUND
                })
                canvas.drawPath(star, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(252, 228, 137)
                })
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(74, 58, 52)
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.045f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawPath(star, line)
                val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(74, 58, 52) }
                canvas.drawCircle(-unit * 0.14f, -unit * 0.04f, unit * 0.045f, eyePaint)
                canvas.drawCircle(unit * 0.14f, -unit * 0.04f, unit * 0.045f, eyePaint)
                canvas.drawArc(RectF(-unit * 0.14f, 0f, unit * 0.14f, unit * 0.14f), 15f, 150f, false, line)
            }
            StickerKind.SWEET_DAY, StickerKind.TEXT_LABEL -> {
                val text = sticker.customText ?: "Sweet\nDay"
                val lines = text.split("\n")
                val fillColor = if (sticker.kind == StickerKind.SWEET_DAY) {
                    android.graphics.Color.rgb(233, 150, 165)
                } else {
                    sticker.colorValue.toInt()
                }
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.typeface = Typeface.create(typeface, Typeface.BOLD)
                    textSize = unit * 0.48f
                    textAlign = Paint.Align.CENTER
                    color = android.graphics.Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.16f
                    strokeJoin = Paint.Join.ROUND
                }
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.typeface = Typeface.create(typeface, Typeface.BOLD)
                    textSize = unit * 0.48f
                    textAlign = Paint.Align.CENTER
                    color = fillColor
                }
                val lineHeight = unit * 0.52f
                val startY = -((lines.size - 1) * lineHeight) / 2f + unit * 0.16f
                lines.forEachIndexed { idx, line ->
                    val y = startY + idx * lineHeight
                    canvas.drawText(line, 0f, y, strokePaint)
                    canvas.drawText(line, 0f, y, fillPaint)
                }
            }
            StickerKind.DAISY -> {
                val whiteStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
                val petalFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(250, 209, 215) }
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(86, 67, 62)
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.035f
                }
                for (i in 0 until 6) {
                    val angle = i * 60.0 * Math.PI / 180.0
                    canvas.drawCircle((cos(angle) * unit * 0.36f).toFloat(), (sin(angle) * unit * 0.36f).toFloat(), unit * 0.34f, whiteStroke)
                }
                for (i in 0 until 6) {
                    val angle = i * 60.0 * Math.PI / 180.0
                    val px = (cos(angle) * unit * 0.36f).toFloat()
                    val py = (sin(angle) * unit * 0.36f).toFloat()
                    canvas.drawCircle(px, py, unit * 0.26f, petalFill)
                    canvas.drawCircle(px, py, unit * 0.26f, border)
                }
                canvas.drawCircle(0f, 0f, unit * 0.20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(252, 224, 128) })
                canvas.drawCircle(0f, 0f, unit * 0.20f, border)
            }
            StickerKind.HEART_PINK, StickerKind.HEART_MINT -> {
                val fillCol = if (sticker.kind == StickerKind.HEART_PINK) {
                    android.graphics.Color.rgb(247, 193, 204)
                } else {
                    android.graphics.Color.rgb(200, 233, 222)
                }
                val p = Path().apply {
                    moveTo(0f, unit * 0.36f)
                    cubicTo(-unit * 0.52f, unit * 0.02f, -unit * 0.48f, -unit * 0.44f, 0f, -unit * 0.14f)
                    cubicTo(unit * 0.48f, -unit * 0.44f, unit * 0.52f, unit * 0.02f, 0f, unit * 0.36f)
                    close()
                }
                canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.20f
                    strokeJoin = Paint.Join.ROUND
                })
                canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillCol })
                canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(86, 67, 62)
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.035f
                })
            }
            StickerKind.SQUIGGLE -> {
                val p = Path().apply {
                    moveTo(-unit * 0.85f, unit * 0.20f)
                    lineTo(-unit * 0.52f, -unit * 0.30f)
                    lineTo(-unit * 0.20f, unit * 0.22f)
                    lineTo(unit * 0.16f, -unit * 0.26f)
                    lineTo(unit * 0.48f, unit * 0.24f)
                    lineTo(unit * 0.82f, -unit * 0.18f)
                }
                canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.22f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                })
                canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(166, 152, 162)
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.03f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                })
            }
            else -> {
                canvas.drawCircle(0f, 0f, unit * 0.35f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
                canvas.drawCircle(0f, 0f, unit * 0.24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sticker.colorValue.toInt() })
            }
        }
        canvas.restore()
    }

    private fun createStarPath(outerR: Float, innerR: Float): Path {
        val path = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * 36.0 - 90.0) * Math.PI / 180.0
            val x = (cos(angle) * r).toFloat()
            val y = (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (width / inSampleSize > maxDim * 2 || height / inSampleSize > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }
}
