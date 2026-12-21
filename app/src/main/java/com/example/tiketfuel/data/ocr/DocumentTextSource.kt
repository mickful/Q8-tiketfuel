package com.example.tiketfuel.data.ocr

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/** What to read. A [Photo] is a temporary file of the app and is deleted when reading ends. */
sealed interface ScanSource {
    data class Photo(val file: File) : ScanSource
    data class Image(val uri: Uri) : ScanSource
    data class Pdf(val uri: Uri) : ScanSource
}

/** Progress of a reading. [Done] holds the recognized lines, page by page. */
sealed interface ScanProgress {
    /** Page [page] (1-based) of [total] is being read. */
    data class Page(val page: Int, val total: Int) : ScanProgress

    class Done(val pages: List<List<String>>) : ScanProgress {
        // The text may contain PINs: never print it.
        override fun toString(): String = "Done(pages=${pages.size})"
    }
}

/** The document cannot be read; nothing has been recognized. */
sealed class DocumentReadException(message: String, cause: Throwable? = null) :
    IOException(message, cause) {
    class Protected(cause: Throwable? = null) : DocumentReadException("protected document", cause)
    class Unreadable(cause: Throwable? = null) : DocumentReadException("unreadable document", cause)
}

/**
 * Reads the text of a photo, an image or a PDF. For each PDF page the text is taken with
 * PdfBox-Android when present, otherwise the page is rendered with [PdfRenderer] and
 * recognized. One page at a time, each bitmap recycled before the next, so memory does not
 * grow with the number of pages; cancelling the collector closes the document. A photo file
 * is deleted at the end, on error and on cancellation too.
 */
class DocumentTextSource(
    private val contentResolver: ContentResolver,
    private val recognizer: TextRecognizer,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    fun read(source: ScanSource): Flow<ScanProgress> = flow {
        try {
            when (source) {
                is ScanSource.Photo -> readImage(source.file.absolutePath) {
                    source.file.inputStream()
                }
                is ScanSource.Image -> readImage(null) { open(source.uri) }
                is ScanSource.Pdf -> readPdf(source.uri)
            }
        } finally {
            if (source is ScanSource.Photo) source.file.delete()
        }
    }.flowOn(ioDispatcher)

    private fun open(uri: Uri) =
        contentResolver.openInputStream(uri) ?: throw DocumentReadException.Unreadable()

    private suspend fun FlowCollector<ScanProgress>.readImage(
        path: String?,
        openStream: () -> java.io.InputStream,
    ) {
        emit(ScanProgress.Page(1, 1))
        val bitmap = decodeImage(path, openStream)
        val lines = try {
            recognizer.recognize(bitmap)
        } finally {
            bitmap.recycle()
        }
        emit(ScanProgress.Done(listOf(lines)))
    }

    private fun decodeImage(path: String?, openStream: () -> java.io.InputStream): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream().use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw DocumentReadException.Unreadable()
        var sample = 1
        while (bounds.outWidth.toLong() * bounds.outHeight / (sample.toLong() * sample) > MAX_PIXELS) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = openStream().use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw DocumentReadException.Unreadable()
        val degrees = try {
            val exif = if (path != null) ExifInterface(path) else openStream().use { ExifInterface(it) }
            exif.rotationDegrees()
        } catch (e: IOException) {
            0
        }
        if (degrees == 0) return decoded
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private fun ExifInterface.rotationDegrees(): Int =
        when (getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    private suspend fun FlowCollector<ScanProgress>.readPdf(uri: Uri) {
        val document = try {
            open(uri).use { PDDocument.load(it) }
        } catch (e: InvalidPasswordException) {
            throw DocumentReadException.Protected(e)
        } catch (e: DocumentReadException) {
            throw e
        } catch (e: IOException) {
            throw DocumentReadException.Unreadable(e)
        }
        document.use { doc ->
            if (doc.isEncrypted) throw DocumentReadException.Protected()
            val total = doc.numberOfPages
            if (total == 0) throw DocumentReadException.Unreadable()
            val stripper = PDFTextStripper()
            var renderer: Lazy<PdfRenderer>? = null
            try {
                renderer = lazy { openRenderer(uri) }
                val pages = ArrayList<List<String>>(total)
                for (index in 0 until total) {
                    currentCoroutineContext().ensureActive()
                    emit(ScanProgress.Page(index + 1, total))
                    stripper.startPage = index + 1
                    stripper.endPage = index + 1
                    val text = stripper.getText(doc)
                    pages += if (text.isNotBlank()) {
                        text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    } else {
                        recognizePage(renderer.value, index)
                    }
                }
                emit(ScanProgress.Done(pages))
            } finally {
                if (renderer?.isInitialized() == true) renderer.value.close()
            }
        }
    }

    private fun openRenderer(uri: Uri): PdfRenderer {
        val descriptor = contentResolver.openFileDescriptor(uri, "r")
            ?: throw DocumentReadException.Unreadable()
        return try {
            PdfRenderer(descriptor) // closes the descriptor when closed
        } catch (e: SecurityException) {
            descriptor.close()
            throw DocumentReadException.Protected(e)
        } catch (e: IOException) {
            descriptor.close()
            throw DocumentReadException.Unreadable(e)
        }
    }

    private suspend fun recognizePage(renderer: PdfRenderer, index: Int): List<String> {
        if (index >= renderer.pageCount) throw DocumentReadException.Unreadable()
        val bitmap = renderer.openPage(index).use { page ->
            // Points are 1/72 inch: about 300 dpi, scaled down to the pixel cap.
            var scale = RENDER_DPI / POINTS_PER_INCH
            val pixels = page.width * scale * page.height * scale
            if (pixels > MAX_PIXELS) scale *= sqrt(MAX_PIXELS / pixels).toFloat()
            val width = max(1, (page.width * scale).roundToInt())
            val height = max(1, (page.height * scale).roundToInt())
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                it.eraseColor(Color.WHITE)
                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
        return try {
            recognizer.recognize(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private companion object {
        const val RENDER_DPI = 300f
        const val POINTS_PER_INCH = 72f
        /** About 16 MP: a 300 dpi A4 page fits, a very long receipt is scaled down. */
        const val MAX_PIXELS = 16_000_000.0
    }
}
