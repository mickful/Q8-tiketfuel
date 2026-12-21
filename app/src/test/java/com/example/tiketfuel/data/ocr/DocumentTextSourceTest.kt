package com.example.tiketfuel.data.ocr

import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Only invented PINs and documents, generated here.
@RunWith(RobolectricTestRunner::class)
class DocumentTextSourceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var scanFiles: ScanFiles

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(context)
        scanFiles = ScanFiles(context.cacheDir)
        scanFiles.clear()
    }

    private fun source(recognizer: TextRecognizer = FakeTextRecognizer()) =
        DocumentTextSource(context.contentResolver, recognizer, UnconfinedTestDispatcher())

    private fun pdf(pages: List<String>, password: String? = null): Uri {
        val file = File(context.cacheDir, "test-${System.nanoTime()}.pdf")
        PDDocument().use { doc ->
            for (text in pages) {
                val page = PDPage()
                doc.addPage(page)
                PDPageContentStream(doc, page).use { stream ->
                    stream.beginText()
                    stream.setFont(PDType1Font.HELVETICA, 12f)
                    stream.newLineAtOffset(50f, 700f)
                    stream.showText(text)
                    stream.endText()
                }
            }
            if (password != null) {
                doc.protect(StandardProtectionPolicy("owner", password, AccessPermission()))
            }
            doc.save(file)
        }
        return Uri.fromFile(file)
    }

    @Test
    fun textPdfIsReadPageByPageWithoutOcr() = runTest {
        val recognizer = FakeTextRecognizer(listOf("unused"))
        val events = source(recognizer)
            .read(ScanSource.Pdf(pdf(listOf("PAGINA UNO", "PAGINA DUE", "PIN 111122223333"))))
            .toList()

        assertEquals(
            listOf(ScanProgress.Page(1, 3), ScanProgress.Page(2, 3), ScanProgress.Page(3, 3)),
            events.dropLast(1),
        )
        val done = events.last() as ScanProgress.Done
        assertEquals(listOf("PIN 111122223333"), done.pages[2])
        assertEquals(0, recognizer.calls)
        assertFalse(done.toString().contains("111122223333"))
    }

    @Test
    fun protectedPdfFails() = runTest {
        try {
            source().read(ScanSource.Pdf(pdf(listOf("SEGRETO"), password = "pwd"))).toList()
            fail("expected an error")
        } catch (e: DocumentReadException.Protected) {
            // expected
        }
    }

    @Test
    fun unreadablePdfFails() = runTest {
        val file = File(context.cacheDir, "broken.pdf").apply { writeText("not a pdf") }
        try {
            source().read(ScanSource.Pdf(Uri.fromFile(file))).toList()
            fail("expected an error")
        } catch (e: DocumentReadException.Unreadable) {
            // expected
        }
    }

    private fun photo(): File = scanFiles.newPhotoFile().also {
        val bitmap = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888)
        it.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    }

    @Test
    fun photoIsRecognizedAndDeleted() = runTest {
        val recognizer = FakeTextRecognizer(listOf("PIN 111122223333"))
        val events = source(recognizer).read(ScanSource.Photo(photo())).toList()

        assertEquals(ScanProgress.Page(1, 1), events.first())
        assertEquals(listOf(listOf("PIN 111122223333")), (events.last() as ScanProgress.Done).pages)
        assertEquals(1, recognizer.calls)
        assertTrue(scanFiles.dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun photoIsDeletedOnCancellation() = runTest {
        // first() cancels the flow after the first progress event.
        source().read(ScanSource.Photo(photo())).first()
        assertTrue(scanFiles.dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun photoIsDeletedOnError() = runTest {
        val failing = object : TextRecognizer {
            override suspend fun recognize(bitmap: Bitmap): List<String> =
                throw IllegalStateException("recognizer failure")
        }
        try {
            source(failing).read(ScanSource.Photo(photo())).toList()
            fail("expected an error")
        } catch (e: IllegalStateException) {
            // expected
        }
        assertTrue(scanFiles.dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun clearEmptiesTheScanFolder() {
        scanFiles.newPhotoFile()
        scanFiles.newPhotoFile()
        scanFiles.clear()
        assertTrue(scanFiles.dir.listFiles().isNullOrEmpty())
    }
}
