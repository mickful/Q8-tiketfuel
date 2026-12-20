package com.example.tiketfuel.ui.list

import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.testing.FakeVoucherRepository
import com.example.tiketfuel.testing.MainDispatcherRule
import com.example.tiketfuel.testing.TestVouchers
import com.example.tiketfuel.testing.TestVouchers.voucher
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoucherListViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private var today = LocalDate.of(2027, 6, 1)

    @Test
    fun `items are sorted, masked and totalled`() = runTest {
        val repository = FakeVoucherRepository(
            listOf(
                voucher(id = 1, code = TestVouchers.PIN_A, remainingCents = 0, expiresOn = LocalDate.of(2027, 9, 1)),
                voucher(id = 2, code = TestVouchers.PIN_B, remainingCents = 5000, expiresOn = LocalDate.of(2028, 3, 1)),
                voucher(id = 3, code = TestVouchers.PIN_C, remainingCents = 3240, expiresOn = today.plusDays(10)),
            )
        )
        val viewModel = VoucherListViewModel(repository) { today }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value
        assertEquals(listOf(3L, 2L, 1L), state.items.map { it.id })
        assertEquals(
            listOf(VoucherStatus.EXPIRING, VoucherStatus.ACTIVE, VoucherStatus.EXHAUSTED),
            state.items.map { it.status },
        )
        assertEquals("•••• •••• 9999", state.items.first().maskedPin)
        assertEquals(8240L, state.usableTotalCents)
    }

    @Test
    fun `empty archive gives an empty state`() = runTest {
        val viewModel = VoucherListViewModel(FakeVoucherRepository()) { today }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertTrue(viewModel.uiState.value.isEmpty)
        assertEquals(0L, viewModel.uiState.value.usableTotalCents)
    }

    @Test
    fun `refreshing the day recomputes the status`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, expiresOn = today)))
        val viewModel = VoucherListViewModel(repository) { today }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        assertEquals(VoucherStatus.EXPIRING, viewModel.uiState.value.items.single().status)

        today = today.plusDays(1)
        viewModel.refreshToday()

        assertEquals(VoucherStatus.EXPIRED, viewModel.uiState.value.items.single().status)
        assertEquals(0L, viewModel.uiState.value.usableTotalCents)
    }
}
