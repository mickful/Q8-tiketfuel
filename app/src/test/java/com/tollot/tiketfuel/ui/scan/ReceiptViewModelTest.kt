package com.tollot.tiketfuel.ui.scan

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.tollot.tiketfuel.data.ocr.DocumentReadException
import com.tollot.tiketfuel.data.ocr.DocumentTextSource
import com.tollot.tiketfuel.data.ocr.ScanProgress
import com.tollot.tiketfuel.data.ocr.ScanSource
import com.tollot.tiketfuel.data.ocr.FakeTextRecognizer
import com.tollot.tiketfuel.data.ocr.Recognized
import com.tollot.tiketfuel.data.ocr.ScanFiles
import com.tollot.tiketfuel.domain.AmountError
import com.tollot.tiketfuel.domain.ocr.OcrLine
import com.tollot.tiketfuel.domain.ocr.RemainingProposal
import com.tollot.tiketfuel.testing.FakeVoucherRepository
import com.tollot.tiketfuel.testing.MainDispatcherRule
import com.tollot.tiketfuel.testing.TestVouchers
import com.tollot.tiketfuel.testing.TestVouchers.voucher
import java.io.File
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Invented PINs and synthetic receipts (src/test/resources/ocr-samples) only.
@RunWith(RobolectricTestRunner::class)
class ReceiptViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scanFiles = ScanFiles(context.cacheDir)

    @Before
    fun setUp() = scanFiles.clear()

    private fun sample(name: String): List<String> {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("ocr-samples/$name.txt")) { "missing $name" }
        return stream.bufferedReader(Charsets.UTF_8).use { it.readLines() }
    }

    private fun setup(lines: List<String>, valueCents: Long = 5000, remainingCents: Long = valueCents): Pair<ReceiptViewModel, FakeVoucherRepository> {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, code = TestVouchers.PIN_A, valueCents = valueCents, remainingCents = remainingCents)))
        val source = DocumentTextSource(context.contentResolver, FakeTextRecognizer(lines), UnconfinedTestDispatcher())
        return ReceiptViewModel(repository, 1, source::read, scanFiles::newPhotoFile) to repository
    }

    private fun ReceiptViewModel.takePhoto() {
        val file = preparePhoto()
        file.outputStream().use { Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        onPhotoResult(true)
    }

    private fun imageFile() = File(context.filesDir, "receipt.png").apply {
        outputStream().use { Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun remaining(repository: FakeVoucherRepository) = repository.vouchers.value.single().remainingCents

    private fun check(name: String, valueCents: Long, expected: RemainingProposal, input: String) {
        val (vm, _) = setup(sample(name), valueCents)
        vm.takePhoto()
        val state = vm.uiState.value
        assertEquals(name, expected, state.result?.proposal)
        assertEquals(name, valueCents, state.result?.currentCents)
        assertEquals(name, input, state.input)
        assertTrue(name, scanFiles.dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun `synthetic receipts give the expected proposal`() {
        check("C1", 5000, RemainingProposal.Read(0), "0,00")
        check("C2", 5000, RemainingProposal.Read(2340), "23,40")
        check("C3", 5000, RemainingProposal.Inconsistent(3000, 2000), "30,00")
        check("D1", 5000, RemainingProposal.Read(1499), "14,99")
        check("D2", 10000, RemainingProposal.Read(0), "0,00")
        check("D3", 5000, RemainingProposal.Computed(1499), "14,99")
    }

    @Test
    fun `the PIN is only masked`() {
        val (vm, _) = setup(sample("C2"))
        vm.takePhoto()
        val text = vm.uiState.value.toString()
        assertFalse(text.contains(TestVouchers.PIN_A))
        assertEquals(TestVouchers.voucher().pin.masked, vm.uiState.value.voucher?.maskedPin)
    }

    @Test
    fun `confirm saves the proposed remaining credit`() {
        val (vm, repository) = setup(sample("D3"))
        vm.takePhoto()
        vm.confirm()
        assertTrue(vm.uiState.value.saved)
        assertEquals(1499L, remaining(repository))
    }

    @Test
    fun `inconsistent receipt lets the user choose the computed value`() {
        val (vm, repository) = setup(sample("C3"))
        vm.takePhoto()
        vm.choose(2000)
        vm.confirm()
        assertEquals(2000L, remaining(repository))
    }

    @Test
    fun `nothing recognized asks for a manual value`() {
        val (vm, repository) = setup(listOf("GRAZIE E ARRIVEDERCI"))
        vm.takePhoto()
        assertEquals(RemainingProposal.Unavailable, vm.uiState.value.result?.proposal)
        assertEquals("", vm.uiState.value.input)
        vm.confirm()
        assertEquals(AmountError.REQUIRED, vm.uiState.value.inputError)
        vm.onInput("12,50")
        vm.confirm()
        assertEquals(1250L, remaining(repository))
    }

    @Test
    fun `dispensed amount above the remaining credit is not proposed`() {
        val (vm, repository) = setup(listOf("Totale Eur 30,00"), valueCents = 5000, remainingCents = 2000)
        vm.takePhoto()
        val result = vm.uiState.value.result
        assertEquals(RemainingProposal.Unavailable, result?.proposal)
        assertEquals(3000L, result?.dispensedCents)
        assertEquals("", vm.uiState.value.input)
        assertEquals(2000L, remaining(repository))
    }

    @Test
    fun `remaining credit out of range is rejected`() {
        val (vm, repository) = setup(sample("C2"))
        vm.takePhoto()
        vm.onInput("60,00")
        vm.confirm()
        assertEquals(AmountError.ABOVE_VALUE, vm.uiState.value.inputError)
        vm.onInput("-1,00")
        vm.confirm()
        assertEquals(AmountError.NEGATIVE, vm.uiState.value.inputError)
        assertFalse(vm.uiState.value.saved)
        assertEquals(5000L, remaining(repository))
    }

    @Test
    fun `leaving without confirming saves nothing`() {
        val (vm, repository) = setup(sample("C2"))
        vm.takePhoto()
        assertNull(vm.uiState.value.inputError)
        assertFalse(vm.uiState.value.saved)
        assertEquals(5000L, remaining(repository))
    }

    @Test
    fun `camera closed without a photo deletes the file and proposes nothing`() {
        val (vm, _) = setup(sample("C2"))
        vm.preparePhoto()
        vm.onPhotoResult(false)
        assertNull(vm.uiState.value.result)
        assertTrue(scanFiles.dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun `picked image is read, saved only on confirmation and kept`() {
        val (vm, repository) = setup(sample("C2"))
        val image = imageFile()
        vm.onImagePicked(Uri.fromFile(image))
        assertEquals(RemainingProposal.Read(2340), vm.uiState.value.result?.proposal)
        assertEquals("23,40", vm.uiState.value.input)
        assertEquals(5000L, remaining(repository))
        vm.confirm()
        assertEquals(2340L, remaining(repository))
        assertTrue("the user's image must not be deleted", image.exists())
    }

    @Test
    fun `image picker closed without a choice changes nothing`() {
        val (vm, repository) = setup(sample("C2"))
        vm.onImagePicked(null)
        assertFalse(vm.uiState.value.reading)
        assertNull(vm.uiState.value.result)
        assertFalse(vm.uiState.value.saved)
        assertEquals(5000L, remaining(repository))
    }

    @Test
    fun `image that cannot be opened is reported`() {
        val (vm, _) = setup(sample("C2"))
        vm.onImagePicked(Uri.fromFile(File(context.filesDir, "missing.png")))
        assertTrue(vm.uiState.value.unreadable)
        assertNull(vm.uiState.value.result)
    }

    private fun recognizedLabel(text: String) =
        Recognized(listOf(text), listOf(OcrLine(text, 2f, 6f, 20f, 10f)))

    private fun setupRetry(vararg readings: Recognized): Pair<ReceiptViewModel, FakeTextRecognizer> {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, code = TestVouchers.PIN_A, valueCents = 5000, remainingCents = 5000)))
        val recognizer = FakeTextRecognizer(*readings)
        val source = DocumentTextSource(context.contentResolver, recognizer, UnconfinedTestDispatcher())
        return ReceiptViewModel(repository, 1, source::read, scanFiles::newPhotoFile) to recognizer
    }

    @Test
    fun `second attempt reads the missing remaining credit`() {
        val (vm, recognizer) = setupRetry(
            recognizedLabel("Residuo codice:"),
            Recognized(listOf("Residuo codice:  12,99")),
        )
        vm.takePhoto()
        val result = vm.uiState.value.result
        assertEquals(2, recognizer.calls)
        assertEquals(RemainingProposal.Read(1299), result?.proposal)
        assertEquals("12,99", vm.uiState.value.input)
        assertNull(result?.crop)
        assertFalse(vm.uiState.value.saved)
    }

    @Test
    fun `failed second attempt shows the crop and keeps the first proposal`() {
        val first = Recognized(
            listOf("Totale  Eur 30,00", "Residuo codice:"),
            listOf(OcrLine("Residuo codice:", 2f, 6f, 20f, 10f)),
        )
        val (vm, recognizer) = setupRetry(first, Recognized(listOf("Residuo codice:")))
        vm.onImagePicked(Uri.fromFile(imageFile()))
        val result = vm.uiState.value.result
        assertEquals(2, recognizer.calls)
        assertEquals(RemainingProposal.Computed(2000), result?.proposal)
        assertNotNull(result?.crop)
    }

    @Test
    fun `label with its amount needs no second attempt`() {
        val (vm, recognizer) = setupRetry(recognizedLabel("Residuo codice:  23,40"))
        vm.takePhoto()
        assertEquals(1, recognizer.calls)
        assertEquals(RemainingProposal.Read(2340), vm.uiState.value.result?.proposal)
        assertNull(vm.uiState.value.result?.crop)
    }

    @Test
    fun `no label needs no second attempt`() {
        val (vm, recognizer) = setupRetry(recognizedLabel("GRAZIE E ARRIVEDERCI"))
        vm.takePhoto()
        assertEquals(1, recognizer.calls)
        assertEquals(RemainingProposal.Unavailable, vm.uiState.value.result?.proposal)
        assertNull(vm.uiState.value.result?.crop)
    }

    @Test
    fun `route source defaults to the camera`() {
        assertEquals(ReceiptSource.IMAGE, ReceiptSource.fromArgument("image"))
        assertEquals(ReceiptSource.CAMERA, ReceiptSource.fromArgument("camera"))
        assertEquals(ReceiptSource.CAMERA, ReceiptSource.fromArgument(null))
    }

    @Test
    fun `unreadable photo is reported and deleted`() {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1)))
        val vm = ReceiptViewModel(repository, 1, { source, _ ->
            flow<ScanProgress> {
                (source as ScanSource.Photo).file.delete()
                throw DocumentReadException.Unreadable()
            }
        }, scanFiles::newPhotoFile)
        vm.takePhoto()
        assertTrue(vm.uiState.value.unreadable)
        assertNull(vm.uiState.value.result)
        assertTrue(scanFiles.dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun `a remaining credit above the current one asks for confirmation`() {
        val (vm, repository) = setup(listOf("GRAZIE E ARRIVEDERCI"), remainingCents = 1000)
        vm.takePhoto()
        vm.onInput("12,50")
        vm.confirm()
        assertEquals(250L, vm.uiState.value.increaseCents)
        assertFalse(vm.uiState.value.saved)
        assertEquals(1000L, remaining(repository))

        vm.cancelIncrease()
        assertNull(vm.uiState.value.increaseCents)
        assertEquals("12,50", vm.uiState.value.input)

        vm.confirm()
        vm.confirmIncrease()
        assertTrue(vm.uiState.value.saved)
        assertEquals(1250L, remaining(repository))
    }
}
