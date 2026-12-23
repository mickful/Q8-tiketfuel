package com.example.tiketfuel.ui.home

import com.example.tiketfuel.domain.HomeMessage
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
        val viewModel = HomeViewModel(repository, today = { today })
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
        val viewModel = HomeViewModel(FakeVoucherRepository(), today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertTrue(viewModel.uiState.value.isEmpty)
        assertEquals(0L, viewModel.uiState.value.usableTotalCents)
    }

    @Test
    fun `refreshing the day recomputes the status`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, expiresOn = today)))
        val viewModel = HomeViewModel(repository, today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        assertEquals(VoucherStatus.EXPIRING, viewModel.uiState.value.items.single().status)

        today = today.plusDays(1)
        viewModel.onEnter()

        assertEquals(VoucherStatus.EXPIRED, viewModel.uiState.value.items.single().status)
        assertEquals(0L, viewModel.uiState.value.usableTotalCents)
    }

    private fun mixedRepository() = FakeVoucherRepository(
        listOf(
            voucher(id = 1, code = TestVouchers.PIN_A, remainingCents = 5000, expiresOn = today.plusDays(400)),
            voucher(id = 2, code = TestVouchers.PIN_B, remainingCents = 3240, expiresOn = today.plusDays(10)),
            voucher(id = 3, code = TestVouchers.PIN_C, remainingCents = 0, expiresOn = today.plusDays(100)),
            voucher(id = 4, code = "000011112222", remainingCents = 1500, expiresOn = today.minusDays(3)),
        )
    )

    @Test
    fun `filters show only the vouchers of that status and all shows expired too`() = runTest {
        val viewModel = HomeViewModel(mixedRepository(), today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(VoucherFilter.ALL, viewModel.uiState.value.filter)
        assertEquals(listOf(2L, 1L, 4L, 3L), viewModel.uiState.value.items.map { it.id })

        viewModel.selectFilter(VoucherFilter.EXPIRING)
        assertEquals(listOf(2L), viewModel.uiState.value.items.map { it.id })

        viewModel.selectFilter(VoucherFilter.EXHAUSTED)
        assertEquals(listOf(3L), viewModel.uiState.value.items.map { it.id })

        viewModel.selectFilter(VoucherFilter.ALL)
        assertEquals(listOf(2L, 1L, 4L, 3L), viewModel.uiState.value.items.map { it.id })
    }

    @Test
    fun `total is unchanged by the filter`() = runTest {
        val viewModel = HomeViewModel(mixedRepository(), today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val total = viewModel.uiState.value.usableTotalCents
        assertEquals(8240L, total)

        viewModel.selectFilter(VoucherFilter.EXPIRING)
        assertEquals(total, viewModel.uiState.value.usableTotalCents)
    }

    @Test
    fun `a filter without results is distinct from an empty archive`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, expiresOn = today.plusDays(400))))
        val viewModel = HomeViewModel(repository, today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.selectFilter(VoucherFilter.EXPIRING)
        val state = viewModel.uiState.value
        assertTrue(state.items.isEmpty())
        assertTrue(state.isFilteredEmpty)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `suggested voucher is the usable one that expires first`() = runTest {
        val viewModel = HomeViewModel(mixedRepository(), today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value
        assertEquals(2L, state.suggested?.id)
        assertEquals(2, state.usableCount)
    }

    @Test
    fun `no suggested voucher when none is usable`() = runTest {
        val repository = FakeVoucherRepository(listOf(voucher(id = 1, remainingCents = 0, expiresOn = today.plusDays(100))))
        val viewModel = HomeViewModel(repository, today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(null, viewModel.uiState.value.suggested)
    }

    @Test
    fun `no message until the home is entered, then one is picked`() = runTest {
        val viewModel = HomeViewModel(mixedRepository(), today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        assertEquals(null, viewModel.uiState.value.message)

        viewModel.onEnter()
        assertTrue(viewModel.uiState.value.message != null)
    }

    @Test
    fun `entering again never repeats the message just shown`() = runTest {
        val viewModel = HomeViewModel(mixedRepository(), today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        var previous: HomeMessage? = null
        repeat(40) {
            viewModel.onEnter()
            val shown = viewModel.uiState.value.message
            assertTrue(shown != null && shown != previous)
            previous = shown
        }
    }

    @Test
    fun `an empty archive still has a message`() = runTest {
        val viewModel = HomeViewModel(FakeVoucherRepository(), today = { today })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onEnter()
        assertTrue(viewModel.uiState.value.message != null)
    }
}
