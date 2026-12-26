package com.tollot.tiketfuel.ui.form

import com.tollot.tiketfuel.domain.AmountError
import com.tollot.tiketfuel.domain.VoucherPin.PinError
import com.tollot.tiketfuel.domain.VoucherStatus
import com.tollot.tiketfuel.domain.statusOf
import com.tollot.tiketfuel.testing.FakeVoucherRepository
import com.tollot.tiketfuel.testing.MainDispatcherRule
import com.tollot.tiketfuel.testing.TestVouchers
import com.tollot.tiketfuel.testing.TestVouchers.voucher
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VoucherFormViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val expiry = LocalDate.of(2028, 12, 18)

    private fun newForm(repository: FakeVoucherRepository = FakeVoucherRepository()) =
        VoucherFormViewModel(repository, voucherId = null, clockMillis = { 42L })

    private fun VoucherFormViewModel.fill(pin: String = "1234 5678 9012", value: String = "50,00", expires: LocalDate? = expiry) {
        onPinChange(pin)
        onValueChange(value)
        onExpiresOnChange(expires)
    }

    @Test
    fun `valid voucher with only required fields is saved with remaining equal to value`() {
        val repository = FakeVoucherRepository()
        val form = newForm(repository)
        form.fill()

        form.save()

        val saved = repository.vouchers.value.single()
        assertEquals("123456789012", saved.code)
        assertEquals(5000L, saved.initialValueCents)
        assertEquals(5000L, saved.remainingCents)
        assertEquals(expiry, saved.expiresOn)
        assertNull(saved.serialNumber)
        assertNull(saved.purchasedOn)
        assertEquals(saved.id, form.uiState.value.savedId)
    }

    @Test
    fun `optional fields are saved when given`() {
        val repository = FakeVoucherRepository()
        val form = newForm(repository)
        form.fill()
        form.onSerialNumberChange("  S0001 ")
        form.onPurchasedOnChange(LocalDate.of(2026, 12, 19))

        form.save()

        val saved = repository.vouchers.value.single()
        assertEquals("S0001", saved.serialNumber)
        assertEquals(LocalDate.of(2026, 12, 19), saved.purchasedOn)
    }

    @Test
    fun `missing expiry blocks the save`() {
        val repository = FakeVoucherRepository()
        val form = newForm(repository)
        form.fill(expires = null)

        form.save()

        assertTrue(form.uiState.value.expiresMissing)
        assertTrue(repository.vouchers.value.isEmpty())
    }

    @Test
    fun `11 digits is rejected as wrong length`() {
        val repository = FakeVoucherRepository()
        val form = newForm(repository)
        form.fill(pin = "12345678901")

        form.save()

        assertEquals(PinError.WRONG_LENGTH, form.uiState.value.pinError)
        assertTrue(repository.vouchers.value.isEmpty())
    }

    @Test
    fun `letters are rejected as not digits`() {
        val form = newForm()
        form.fill(pin = "12345678901A")
        form.save()
        assertEquals(PinError.NOT_DIGITS, form.uiState.value.pinError)
    }

    @Test
    fun `zero value is rejected`() {
        val repository = FakeVoucherRepository()
        val form = newForm(repository)
        form.fill(value = "0,00")

        form.save()

        assertEquals(AmountError.NOT_POSITIVE, form.uiState.value.valueError)
        assertTrue(repository.vouchers.value.isEmpty())
    }

    @Test
    fun `duplicate PIN shows the duplicate error and saves nothing`() {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, code = "123456789012")))
        val form = newForm(repository)
        form.fill()

        form.save()

        assertTrue(form.uiState.value.duplicatePin)
        assertNull(form.uiState.value.savedId)
        assertEquals(1, repository.vouchers.value.size)
    }

    @Test
    fun `typing clears the error of that field`() {
        val form = newForm()
        form.fill(pin = "123")
        form.save()
        form.onPinChange("1234")
        assertNull(form.uiState.value.pinError)
    }

    @Test
    fun `editing loads the voucher and changing expiry recomputes the status`() {
        val today = LocalDate.of(2028, 12, 17)
        val repository = FakeVoucherRepository(
            listOf(voucher(id = 7, code = TestVouchers.PIN_A, remainingCents = 2000, expiresOn = LocalDate.of(2028, 12, 16)))
        )
        assertEquals(VoucherStatus.EXPIRED, statusOf(repository.vouchers.value.single(), today))

        val form = VoucherFormViewModel(repository, voucherId = 7, clockMillis = { 0 })
        val loaded = form.uiState.value
        assertFalse(loaded.isLoading)
        assertEquals(TestVouchers.PIN_A, loaded.pin)
        assertTrue(loaded.pinHidden)
        assertEquals("50,00", loaded.value)
        assertEquals("20,00", loaded.remaining)

        form.onExpiresOnChange(LocalDate.of(2028, 12, 18))
        form.save()

        val saved = repository.vouchers.value.single()
        assertEquals(LocalDate.of(2028, 12, 18), saved.expiresOn)
        assertEquals(2000L, saved.remainingCents)
        assertEquals(VoucherStatus.EXPIRING, statusOf(saved, today))
        assertEquals(7L, form.uiState.value.savedId)
    }

    @Test
    fun `editing to a PIN already used gives the duplicate error`() {
        val repository = FakeVoucherRepository(
            listOf(voucher(id = 1, code = TestVouchers.PIN_A), voucher(id = 2, code = TestVouchers.PIN_B))
        )
        val form = VoucherFormViewModel(repository, voucherId = 2, clockMillis = { 0 })

        form.togglePinVisibility()
        form.onPinChange(TestVouchers.PIN_A)
        form.togglePinVisibility()
        form.save()

        assertTrue(form.uiState.value.duplicatePin)
        assertFalse(form.uiState.value.pinHidden)
        assertEquals(TestVouchers.PIN_B, repository.vouchers.value.single { it.id == 2L }.code)
    }

    @Test
    fun `editing rejects a remaining above the value`() {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1)))
        val form = VoucherFormViewModel(repository, voucherId = 1, clockMillis = { 0 })

        form.onRemainingChange("60,00")
        form.save()

        assertEquals(AmountError.ABOVE_VALUE, form.uiState.value.remainingError)
        assertEquals(5000L, repository.vouchers.value.single().remainingCents)
    }

    @Test
    fun `state toString does not expose the PIN`() {
        val form = newForm()
        form.fill(pin = TestVouchers.PIN_A)
        assertFalse(form.uiState.value.toString().contains(TestVouchers.PIN_A))
    }

    private fun editForm(repository: FakeVoucherRepository = FakeVoucherRepository(listOf(voucher(id = 1)))) =
        VoucherFormViewModel(repository, voucherId = 1, clockMillis = { 0 })

    @Test
    fun `editing opens with the PIN masked`() {
        val state = editForm().uiState.value

        assertTrue(state.pinHidden)
        assertEquals("•••• •••• 3333", state.pinFieldText)
    }

    @Test
    fun `the PIN can be shown and hidden again`() {
        val form = editForm()

        form.togglePinVisibility()
        assertFalse(form.uiState.value.pinHidden)
        assertEquals(TestVouchers.PIN_A, form.uiState.value.pinFieldText)

        form.togglePinVisibility()
        assertTrue(form.uiState.value.pinHidden)
        assertEquals("•••• •••• 3333", form.uiState.value.pinFieldText)
    }

    @Test
    fun `saving without showing the PIN leaves it unchanged`() {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1)))
        val form = editForm(repository)

        // What the field holds while masked must never be taken as the PIN.
        form.onPinChange(form.uiState.value.pinFieldText)
        form.onSerialNumberChange("S0002")
        form.save()

        val saved = repository.vouchers.value.single()
        assertEquals(TestVouchers.PIN_A, saved.code)
        assertEquals("S0002", saved.serialNumber)
        assertEquals(1L, form.uiState.value.savedId)
    }

    @Test
    fun `an invalid PIN hidden again is shown when saving`() {
        val form = editForm()

        form.togglePinVisibility()
        form.onPinChange("123")
        form.togglePinVisibility()
        form.save()

        assertEquals(PinError.WRONG_LENGTH, form.uiState.value.pinError)
        assertFalse(form.uiState.value.pinHidden)
    }

    @Test
    fun `adding never masks the PIN`() {
        val form = newForm()
        form.fill(pin = TestVouchers.PIN_A)

        assertFalse(form.uiState.value.pinHidden)
        assertEquals(TestVouchers.PIN_A, form.uiState.value.pinFieldText)
    }

    @Test
    fun `editing to a higher remaining asks for confirmation`() {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, remainingCents = 2000)))
        val form = VoucherFormViewModel(repository, voucherId = 1, clockMillis = { 0 })

        form.onRemainingChange("30,00")
        form.save()
        assertEquals(1000L, form.uiState.value.increaseCents)
        assertEquals(2000L, repository.vouchers.value.single().remainingCents)

        form.cancelIncrease()
        assertNull(form.uiState.value.increaseCents)
        assertNull(form.uiState.value.savedId)

        form.save()
        form.confirmIncrease()
        assertEquals(3000L, repository.vouchers.value.single().remainingCents)
        assertEquals(1L, form.uiState.value.savedId)
    }
}
