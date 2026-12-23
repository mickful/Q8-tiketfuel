package com.example.tiketfuel.ui.consumption

import com.example.tiketfuel.data.RemainingSource
import com.example.tiketfuel.testing.FakeVoucherRepository
import com.example.tiketfuel.testing.MainDispatcherRule
import com.example.tiketfuel.testing.TestVouchers.voucher
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConsumptionViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private var day = LocalDate.of(2026, 12, 22)

    private fun TestScope.viewModelOf(repository: FakeVoucherRepository): ConsumptionViewModel {
        val viewModel = ConsumptionViewModel(repository) { LocalDate.of(2026, 12, 22) }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private suspend fun repositoryWithHistory(): FakeVoucherRepository {
        val repository = FakeVoucherRepository(
            listOf(voucher(id = 1, code = "111122220731", valueCents = 10000), voucher(id = 2, code = "444455551234", valueCents = 5000)),
        ) { day }
        day = LocalDate.of(2026, 11, 10)
        repository.updateRemaining(1, 9000, RemainingSource.RECEIPT)   // November -10,00
        day = LocalDate.of(2026, 12, 5)
        repository.updateRemaining(1, 7000, RemainingSource.MANUAL)    // December -20,00
        day = LocalDate.of(2026, 12, 18)
        repository.updateRemaining(2, 0, RemainingSource.EXHAUSTED)    // December -50,00
        return repository
    }

    @Test
    fun `current month is selected by default with comparison and average`() = runTest {
        val viewModel = viewModelOf(repositoryWithHistory())
        val state = viewModel.uiState.value
        assertEquals(YearMonth.of(2026, 12), state.selected)
        assertEquals(7000L, state.selectedCents)
        assertEquals(600, state.percent)
        assertEquals(4000L, state.averageCents)
        assertEquals(listOf(5000L, 2000L), state.items.map { it.cents })
    }

    @Test
    fun `selecting a month changes amount and list`() = runTest {
        val viewModel = viewModelOf(repositoryWithHistory())
        viewModel.select(YearMonth.of(2026, 11))
        val state = viewModel.uiState.value
        assertEquals(1000L, state.selectedCents)
        assertNull(state.percent)
        assertEquals(1, state.items.size)
    }

    @Test
    fun `items carry the masked PIN only`() = runTest {
        val viewModel = viewModelOf(repositoryWithHistory())
        val state = viewModel.uiState.value
        assertEquals("•••• •••• 1234", state.items.first().maskedPin)
        assertFalse(state.toString().contains("444455551234"))
    }

    @Test
    fun `deleted voucher does not count`() = runTest {
        val repository = repositoryWithHistory()
        val viewModel = viewModelOf(repository)
        repository.delete(2)
        assertEquals(2000L, viewModel.uiState.value.selectedCents)
    }
}
