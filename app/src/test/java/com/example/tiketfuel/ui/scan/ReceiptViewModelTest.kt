package com.example.tiketfuel.ui.scan

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.tiketfuel.data.ocr.DocumentReadException
import com.example.tiketfuel.data.ocr.DocumentTextSource
import com.example.tiketfuel.data.ocr.ScanProgress
import com.example.tiketfuel.data.ocr.ScanSource
import com.example.tiketfuel.data.ocr.FakeTextRecognizer
import com.example.tiketfuel.data.ocr.ScanFiles
import com.example.tiketfuel.domain.AmountError
import com.example.tiketfuel.domain.ocr.RemainingProposal
import com.example.tiketfuel.testing.FakeVoucherRepository
import com.example.tiketfuel.testing.MainDispatcherRule
import com.example.tiketfuel.testing.TestVouchers
import com.example.tiketfuel.testing.TestVouchers.voucher
import java.io.File
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun `route source defaults to the camera`() {
        assertEquals(ReceiptSource.IMAGE, ReceiptSource.fromArgument("image"))
        assertEquals(ReceiptSource.CAMERA, ReceiptSource.fromArgument("camera"))
        assertEquals(ReceiptSource.CAMERA, ReceiptSource.fromArgument(null))
    }

    @Test
    fun `unreadable photo is reported and deleted`() {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1)))
        val vm = ReceiptViewModel(repository, 1, { source ->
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
}
