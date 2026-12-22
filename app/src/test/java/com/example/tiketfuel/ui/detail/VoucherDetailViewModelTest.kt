package com.example.tiketfuel.ui.detail

import com.example.tiketfuel.data.db.MovementKind
import com.example.tiketfuel.domain.AmountError
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.testing.FakeVoucherRepository
import com.example.tiketfuel.testing.MainDispatcherRule
import com.example.tiketfuel.testing.TestVouchers.voucher
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoucherDetailViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2027, 6, 1)

    private fun TestScope.detailOf(repository: FakeVoucherRepository, id: Long = 1): VoucherDetailViewModel {
        val viewModel = VoucherDetailViewModel(repository, id) { today }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `details show the masked PIN only`() = runTest {
        val viewModel = detailOf(FakeVoucherRepository(listOf(voucher(id = 1, code = "123456789012"))))
        assertEquals("•••• •••• 9012", viewModel.uiState.value.details!!.maskedPin)
        assertFalse(viewModel.uiState.value.toString().contains("123456789012"))
    }

    @Test
    fun `remaining is updated after a refuel`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, valueCents = 5000)))
        val viewModel = detailOf(repository)

        viewModel.startRemainingEdit()
        assertEquals("50,00", viewModel.uiState.value.remainingEdit!!.input)
        viewModel.onRemainingInput("32,40")
        viewModel.saveRemaining()

        assertNull(viewModel.uiState.value.remainingEdit)
        assertEquals(3240L, viewModel.uiState.value.details!!.remainingCents)
        assertEquals(3240L, repository.vouchers.value.single().remainingCents)
    }

    @Test
    fun `remaining above the value is rejected`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, valueCents = 5000)))
        val viewModel = detailOf(repository)

        viewModel.startRemainingEdit()
        viewModel.onRemainingInput("60,00")
        viewModel.saveRemaining()

        assertEquals(AmountError.ABOVE_VALUE, viewModel.uiState.value.remainingEdit!!.error)
        assertEquals(5000L, repository.vouchers.value.single().remainingCents)
    }

    @Test
    fun `remaining zero makes the voucher exhausted`() = runTest {
        val viewModel = detailOf(FakeVoucherRepository(listOf(voucher(id = 1))))
        viewModel.startRemainingEdit()
        viewModel.onRemainingInput("0")
        viewModel.saveRemaining()
        assertEquals(VoucherStatus.EXHAUSTED, viewModel.uiState.value.details!!.status)
    }

    @Test
    fun `cancelled deletion keeps the voucher`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1)))
        val viewModel = detailOf(repository)

        viewModel.requestDelete()
        assertTrue(viewModel.uiState.value.confirmingDelete)
        viewModel.cancelDelete()

        assertFalse(viewModel.uiState.value.confirmingDelete)
        assertFalse(viewModel.uiState.value.deleted)
        assertEquals(1, repository.vouchers.value.size)
    }

    @Test
    fun `deletion needs the confirmation`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1)))
        val viewModel = detailOf(repository)

        viewModel.confirmDelete() // no request first: nothing happens
        assertEquals(1, repository.vouchers.value.size)

        viewModel.requestDelete()
        viewModel.confirmDelete()

        assertTrue(viewModel.uiState.value.deleted)
        assertTrue(repository.vouchers.value.isEmpty())
    }

    @Test
    fun `missing voucher is reported as not found`() = runTest {
        val viewModel = detailOf(FakeVoucherRepository(), id = 99)
        assertTrue(viewModel.uiState.value.notFound)
    }

    @Test
    fun `history is empty for a voucher without movements`() = runTest {
        val viewModel = detailOf(FakeVoucherRepository(listOf(voucher(id = 1))))
        assertTrue(viewModel.uiState.value.movements.isEmpty())
    }

    @Test
    fun `a new remaining shows its movement on top`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, valueCents = 5000)))
        val viewModel = detailOf(repository)

        viewModel.startRemainingEdit()
        viewModel.onRemainingInput("32,40")
        viewModel.saveRemaining()

        val movements = viewModel.uiState.value.movements
        assertEquals(1, movements.size)
        assertEquals(MovementKind.MANUAL, movements.first().kind)
        assertEquals(-1760L, movements.first().amountCents)
        assertEquals(today, viewModel.uiState.value.today)
    }
}
