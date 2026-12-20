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

data class VoucherListUiState(
    val isLoading: Boolean = true,
    val items: List<VoucherListItem> = emptyList(),
    val usableTotalCents: Long = 0,
) {
    val isEmpty: Boolean get() = !isLoading && items.isEmpty()
}

class VoucherListViewModel(
    repository: VoucherRepository,
    private val today: () -> LocalDate,
) : ViewModel() {

    private val currentDay = MutableStateFlow(today())

    val uiState: StateFlow<VoucherListUiState> =
        combine(repository.observeAll(), currentDay) { vouchers, day ->
            VoucherListUiState(
                isLoading = false,
                items = sortedForList(vouchers, day).map { it.toItem(day) },
                usableTotalCents = usableTotalCents(vouchers, day),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoucherListUiState())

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
