package com.example.tiketfuel.ui.consumption

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.data.db.MovementKind
import com.example.tiketfuel.domain.CONSUMPTION_MONTHS
import com.example.tiketfuel.domain.MonthConsumption
import com.example.tiketfuel.data.db.toSpendOrNull
import com.example.tiketfuel.domain.averageConsumption
import com.example.tiketfuel.domain.monthlyConsumption
import com.example.tiketfuel.domain.percentChange
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/** One decrease of a voucher in the list of the month. The PIN is only the masked one. */
data class UsageItem(
    val id: Long,
    val kind: MovementKind,
    val day: LocalDate,
    val maskedPin: String,
    /** Positive euro cents used. */
    val cents: Long,
)

data class ConsumptionUiState(
    val isLoading: Boolean = true,
    /** Last 6 months, oldest first, the current one last. */
    val months: List<MonthConsumption> = emptyList(),
    val selected: YearMonth? = null,
    /** Change from the month before the selected one; null when that month has no consumption. */
    val percent: Int? = null,
    /** Average of the months with consumption among the shown ones; null if there are none. */
    val averageCents: Long? = null,
    /** Decreases of the selected month, most recent first. */
    val items: List<UsageItem> = emptyList(),
) {
    val selectedCents: Long get() = months.find { it.month == selected }?.cents ?: 0L
    val previousMonth: YearMonth? get() = selected?.minusMonths(1)
}

@OptIn(ExperimentalCoroutinesApi::class)
class ConsumptionViewModel(
    private val repository: VoucherRepository,
    private val today: () -> LocalDate,
) : ViewModel() {

    /** Null means the current month. */
    private val selection = MutableStateFlow<YearMonth?>(null)
    private val currentDay = MutableStateFlow(today())

    val uiState: StateFlow<ConsumptionUiState> =
        currentDay.flatMapLatest { day ->
            val first = YearMonth.from(day).minusMonths((CONSUMPTION_MONTHS - 1).toLong()).atDay(1)
            val last = YearMonth.from(day).atEndOfMonth()
            combine(repository.observeDecreases(first, last), repository.observeAll(), selection) { movements, vouchers, chosen ->
                val months = monthlyConsumption(movements.mapNotNull { it.toSpendOrNull() }, day)
                val selected = chosen?.takeIf { m -> months.any { it.month == m } } ?: YearMonth.from(day)
                val index = months.indexOfFirst { it.month == selected }
                val pins = vouchers.associate { it.id to it.pin.masked }
                ConsumptionUiState(
                    isLoading = false,
                    months = months,
                    selected = selected,
                    percent = percentChange(months, index),
                    averageCents = averageConsumption(months),
                    items = movements
                        .filter { YearMonth.from(it.occurredOn) == selected }
                        .mapNotNull { m ->
                            val pin = pins[m.voucherId] ?: return@mapNotNull null
                            UsageItem(m.id, m.kind, m.occurredOn, pin, -(m.amountCents ?: 0))
                        },
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConsumptionUiState())

    fun select(month: YearMonth) {
        selection.value = month
    }

    /** The day may have changed while the app was in the background. */
    fun refreshToday() {
        currentDay.value = today()
    }
}
