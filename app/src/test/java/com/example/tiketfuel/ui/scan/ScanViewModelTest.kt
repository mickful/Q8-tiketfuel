package com.example.tiketfuel.ui.scan

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.tiketfuel.data.ocr.DocumentReadException
import com.example.tiketfuel.data.ocr.DocumentTextSource
import com.example.tiketfuel.data.ocr.FakeTextRecognizer
import com.example.tiketfuel.data.ocr.ScanFiles
import com.example.tiketfuel.data.ocr.ScanProgress
import com.example.tiketfuel.data.ocr.ScanSource
import com.example.tiketfuel.domain.AmountError
import com.example.tiketfuel.domain.VoucherPin
import com.example.tiketfuel.domain.ocr.VoucherField
import com.example.tiketfuel.testing.FakeVoucherRepository
import com.example.tiketfuel.testing.MainDispatcherRule
import com.example.tiketfuel.testing.TestVouchers
import com.example.tiketfuel.testing.TestVouchers.voucher
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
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

// Invented PINs and documents only.
@RunWith(RobolectricTestRunner::class)
class ScanViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scanFiles = ScanFiles(context.cacheDir)
    private val repository = FakeVoucherRepository()
    private val expiry = LocalDate.of(2028, 12, 18)

    private val twoVouchers = listOf(
        "PIN ${TestVouchers.PIN_A}",
        "VALORE 50,00 EUR",
        "SCADENZA 18/12/2028",
        "", "", "", "", "", "", "", "", "", "", "", "",
        "PIN ${TestVouchers.PIN_B}",
        "VALORE 1OO,00 EUR",
    )

    @Before
    fun setUp() = scanFiles.clear()

    /** ViewModel on the real DocumentTextSource with a fake recognizer returning [lines]. */
    private fun withRecognizer(lines: List<String>): ScanViewModel {
        val source = DocumentTextSource(context.contentResolver, FakeTextRecognizer(lines), UnconfinedTestDispatcher())
        return ScanViewModel(repository, source::read, scanFiles::newPhotoFile, clockMillis = { 42L })
    }

    private fun withFlow(read: (ScanSource) -> Flow<ScanProgress>) =
        ScanViewModel(repository, read, scanFiles::newPhotoFile, clockMillis = { 42L })

    private fun ScanViewModel.takePhoto() {
        val file = preparePhoto()
        file.outputStream().use { Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        onPhotoResult(true)
    }

    @Test
    fun `photo with two vouchers opens the review and the photo is deleted`() {
        val vm = withRecognizer(twoVouchers)
        vm.takePhoto()

        assertTrue(vm.uiState.value.openReview)
        val items = vm.review.value
        assertEquals(listOf(TestVouchers.PIN_A, TestVouchers.PIN_B), items.map { it.pin })
        assertEquals("50,00", items[0].value)
        assertEquals(expiry, items[0].expiresOn)
        assertEquals(emptySet<VoucherField>(), items[0].corrected)
        assertEquals(setOf(VoucherField.VALUE), items[1].corrected)
        assertTrue(scanFiles.dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun `camera closed without a photo proposes nothing and deletes the file`() {
        val vm = withRecognizer(twoVouchers)
        vm.preparePhoto()
        vm.onPhotoResult(false)

        assertEquals(ScanUiState(), vm.uiState.value)
        assertTrue(vm.review.value.isEmpty())
        assertTrue(scanFiles.dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun `no voucher found`() {
        val vm = withRecognizer(listOf("SCONTRINO SENZA BUONI", "TOTALE 12,00 EUR"))
        vm.takePhoto()

        assertEquals(ScanError.NO_VOUCHERS, vm.uiState.value.error)
        assertTrue(vm.review.value.isEmpty())
    }

    @Test
    fun `progress is shown page by page`() {
        val gate = CompletableDeferred<Unit>()
        val vm = withFlow {
            flow {
                emit(ScanProgress.Page(1, 3))
                emit(ScanProgress.Page(2, 3))
                gate.await()
                emit(ScanProgress.Page(3, 3))
                emit(ScanProgress.Done(listOf(emptyList(), emptyList(), listOf("PIN ${TestVouchers.PIN_C}"))))
            }
        }
        vm.onPdfPicked(Uri.parse("content://test/doc.pdf"))
        assertEquals(ScanProgress.Page(2, 3), vm.uiState.value.reading)

        gate.complete(Unit)
        assertNull(vm.uiState.value.reading)
        assertEquals(listOf(TestVouchers.PIN_C), vm.review.value.map { it.pin })
    }

    @Test
    fun `cancel stops the reading and proposes nothing`() {
        val gate = CompletableDeferred<Unit>()
        var cancelled = false
        val vm = withFlow {
            flow {
                emit(ScanProgress.Page(5, 40))
                try {
                    gate.await()
                } finally {
                    cancelled = true
                }
                emit(ScanProgress.Done(listOf(listOf("PIN ${TestVouchers.PIN_A}"))))
            }
        }
        vm.onPdfPicked(Uri.parse("content://test/doc.pdf"))
        vm.cancel()
        gate.complete(Unit)

        assertTrue(cancelled)
        assertEquals(ScanUiState(), vm.uiState.value)
        assertTrue(vm.review.value.isEmpty())
    }

    @Test
    fun `protected and unreadable documents are errors`() {
        val protectedVm = withFlow { flow { throw DocumentReadException.Protected() } }
        protectedVm.onPdfPicked(Uri.parse("content://test/a.pdf"))
        assertEquals(ScanError.PROTECTED, protectedVm.uiState.value.error)

        val unreadableVm = withFlow { flow { throw DocumentReadException.Unreadable() } }
        unreadableVm.onImagePicked(Uri.parse("content://test/a.jpg"))
        assertEquals(ScanError.UNREADABLE, unreadableVm.uiState.value.error)
        assertTrue(unreadableVm.review.value.isEmpty())
    }

    private fun reviewOf(vararg lines: String): ScanViewModel =
        withFlow { flow { emit(ScanProgress.Done(listOf(lines.toList()))) } }
            .also { it.onPdfPicked(Uri.parse("content://test/doc.pdf")) }

    @Test
    fun `confirm after correction saves the corrected value with remaining equal to value`() {
        val vm = reviewOf("PIN ${TestVouchers.PIN_A}", "VALORE 5O,00 EUR", "SCADENZA 18/12/2028")
        val key = vm.review.value.single().key
        assertEquals(setOf(VoucherField.VALUE), vm.review.value.single().corrected)

        vm.onValueChange(key, "30,00")
        assertFalse(VoucherField.VALUE in vm.review.value.single().corrected)
        vm.confirm(key)

        val saved = repository.vouchers.value.single()
        assertEquals(TestVouchers.PIN_A, saved.code)
        assertEquals(3000L, saved.initialValueCents)
        assertEquals(3000L, saved.remainingCents)
        assertEquals(expiry, saved.expiresOn)
        assertEquals(42L, saved.createdAtMillis)
        assertEquals(ReviewStatus.SAVED, vm.review.value.single().status)
    }

    @Test
    fun `discarded voucher is not saved, the other one is`() {
        val vm = withRecognizer(twoVouchers).apply { takePhoto() }
        val (first, second) = vm.review.value
        vm.discard(first.key)
        vm.onExpiresOnChange(second.key, expiry)
        vm.confirm(second.key)

        assertEquals(listOf(TestVouchers.PIN_B), repository.vouchers.value.map { it.code })
        assertEquals(10000L, repository.vouchers.value.single().initialValueCents)
        assertEquals(listOf(ReviewStatus.DISCARDED, ReviewStatus.SAVED), vm.review.value.map { it.status })
    }

    @Test
    fun `missing fields are reported and nothing is saved`() {
        val vm = reviewOf("PIN ${TestVouchers.PIN_A}")
        val key = vm.review.value.single().key
        vm.onPinChange(key, "1234")
        vm.confirm(key)

        val item = vm.review.value.single()
        assertEquals(VoucherPin.PinError.WRONG_LENGTH, item.pinError)
        assertEquals(AmountError.REQUIRED, item.valueError)
        assertTrue(item.expiresMissing)
        assertEquals(ReviewStatus.PENDING, item.status)
        assertTrue(repository.vouchers.value.isEmpty())
    }

    @Test
    fun `PIN already in the archive is reported and not saved`() {
        repository.vouchers.value = listOf(voucher(code = TestVouchers.PIN_A, id = 1))
        val vm = reviewOf("PIN ${TestVouchers.PIN_A}", "VALORE 50,00 EUR", "SCADENZA 18/12/2028")
        vm.confirm(vm.review.value.single().key)

        assertTrue(vm.review.value.single().duplicatePin)
        assertEquals(ReviewStatus.PENDING, vm.review.value.single().status)
        assertEquals(1, repository.vouchers.value.size)
    }

    @Test
    fun `leaving the review without confirming saves nothing`() {
        val vm = reviewOf("PIN ${TestVouchers.PIN_A}", "VALORE 50,00 EUR", "SCADENZA 18/12/2028")
        vm.leaveReview()

        assertTrue(vm.review.value.isEmpty())
        assertTrue(repository.vouchers.value.isEmpty())
    }

    @Test
    fun `review item toString does not show the PIN`() {
        val vm = reviewOf("PIN ${TestVouchers.PIN_A}")
        assertFalse(vm.review.value.single().toString().contains(TestVouchers.PIN_A))
    }
}
