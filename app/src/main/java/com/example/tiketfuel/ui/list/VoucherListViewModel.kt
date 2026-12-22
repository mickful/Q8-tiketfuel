package com.example.tiketfuel.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.data.db.Voucher
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.domain.sortedForList
import com.example.tiketfuel.domain.statusOf
import com.example.tiketfuel.domain.usableTotalCents
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** One row of the list: the PIN is already masked, the full PIN never reaches this screen. */
data class VoucherListItem(
    val id: Long,
    val maskedPin: String,
    val remainingCents: Long,
    val valueCents: Long,
    val expiresOn: LocalDate,
    val status: VoucherStatus,
)

/** List filters: "all" shows every voucher, expired ones included. */
enum class VoucherFilter { ALL, EXPIRING, EXHAUSTED }

data class VoucherListUiState(
    val isLoading: Boolean = true,
    /** Vouchers shown, after the filter. */
    val items: List<VoucherListItem> = emptyList(),
    val usableTotalCents: Long = 0,
    val filter: VoucherFilter = VoucherFilter.ALL,
    /** Vouchers in the whole archive, whatever the filter. */
    val totalCount: Int = 0,
) {
    /** The archive has no vouchers at all. */
    val isEmpty: Boolean get() = !isLoading && totalCount == 0

    /** The archive has vouchers but none matches the selected filter. */
    val isFilteredEmpty: Boolean get() = !isLoading && totalCount > 0 && items.isEmpty()
}

class VoucherListViewModel(
    repository: VoucherRepository,
    private val today: () -> LocalDate,
) : ViewModel() {

    private val currentDay = MutableStateFlow(today())

    // Session state only: back to "all" every time the app is opened.
    private val filter = MutableStateFlow(VoucherFilter.ALL)

    val uiState: StateFlow<VoucherListUiState> =
        combine(repository.observeAll(), currentDay, filter) { vouchers, day, selected ->
            VoucherListUiState(
                isLoading = false,
                // The filter applies after the sort; the total always covers the whole archive.
                items = sortedForList(vouchers, day).map { it.toItem(day) }.filter { selected.accepts(it.status) },
                usableTotalCents = usableTotalCents(vouchers, day),
                filter = selected,
                totalCount = vouchers.size,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoucherListUiState())

    fun selectFilter(selected: VoucherFilter) {
        filter.value = selected
    }

    /** Called when the app comes back to the foreground, so statuses follow the calendar. */
    fun refreshToday() {
        currentDay.value = today()
    }
}

private fun Voucher.toItem(day: LocalDate) = VoucherListItem(
    id = id,
    maskedPin = pin.masked,
    remainingCents = remainingCents,
    valueCents = initialValueCents,
    expiresOn = expiresOn,
    status = statusOf(this, day),
)

private fun VoucherFilter.accepts(status: VoucherStatus): Boolean = when (this) {
    VoucherFilter.ALL -> true
    VoucherFilter.EXPIRING -> status == VoucherStatus.EXPIRING
    VoucherFilter.EXHAUSTED -> status == VoucherStatus.EXHAUSTED
}
