package com.example.tiketfuel.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.data.db.Voucher
import com.example.tiketfuel.domain.HomeMessage
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.domain.homeMessages
import com.example.tiketfuel.domain.pickMessage
import com.example.tiketfuel.domain.suggestedVoucher
import com.example.tiketfuel.domain.sortedForList
import com.example.tiketfuel.domain.statusOf
import com.example.tiketfuel.domain.usableTotalCents
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

/** One row of the list: the PIN is already masked, the full PIN never reaches this screen. */
data class VoucherListItem(
    val id: Long,
    val maskedPin: String,
    val remainingCents: Long,
    val valueCents: Long,
    val expiresOn: LocalDate,
    val status: VoucherStatus,
    /** Days from today to the expiry; negative once expired. */
    val daysLeft: Long = 0,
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
    /** Vouchers that can still be used: what the total on the top of the home counts. */
    val usableCount: Int = 0,
    /** The voucher to offer first, null when none is usable. */
    val suggested: VoucherListItem? = null,
    /** The rotating message; null until the home has been entered. */
    val message: HomeMessage? = null,
) {
    /** The archive has no vouchers at all. */
    val isEmpty: Boolean get() = !isLoading && totalCount == 0

    /** The archive has vouchers but none matches the selected filter. */
    val isFilteredEmpty: Boolean get() = !isLoading && totalCount > 0 && items.isEmpty()
}

class HomeViewModel(
    private val repository: VoucherRepository,
    private val today: () -> LocalDate,
    private val random: Random = Random,
) : ViewModel() {

    private val currentDay = MutableStateFlow(today())

    // Session state only: back to "all" every time the app is opened.
    private val filter = MutableStateFlow(VoucherFilter.ALL)

    private val message = MutableStateFlow<HomeMessage?>(null)

    // Kept apart from the state so the next pick never repeats it, also across re-entries.
    private var lastShown: HomeMessage? = null

    val uiState: StateFlow<VoucherListUiState> =
        combine(repository.observeAll(), currentDay, filter, message) { vouchers, day, selected, shown ->
            VoucherListUiState(
                isLoading = false,
                // The filter applies after the sort; the total always covers the whole archive.
                items = sortedForList(vouchers, day).map { it.toItem(day) }.filter { selected.accepts(it.status) },
                usableTotalCents = usableTotalCents(vouchers, day),
                filter = selected,
                totalCount = vouchers.size,
                usableCount = vouchers.count { statusOf(it, day).isUsable },
                suggested = suggestedVoucher(vouchers, day)?.toItem(day),
                message = shown,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoucherListUiState())

    fun selectFilter(selected: VoucherFilter) {
        filter.value = selected
    }

    /**
     * Called every time the home comes to the foreground: statuses follow the calendar and a new
     * message is picked, never the same as the one shown before.
     */
    fun onEnter() {
        currentDay.value = today()
        viewModelScope.launch {
            val day = today()
            val next = pickMessage(homeMessages(repository.observeAll().first(), day), lastShown, random)
            lastShown = next
            message.value = next
        }
    }
}

private fun Voucher.toItem(day: LocalDate) = VoucherListItem(
    id = id,
    maskedPin = pin.masked,
    remainingCents = remainingCents,
    valueCents = initialValueCents,
    expiresOn = expiresOn,
    status = statusOf(this, day),
    daysLeft = ChronoUnit.DAYS.between(day, expiresOn),
)

private fun VoucherFilter.accepts(status: VoucherStatus): Boolean = when (this) {
    VoucherFilter.ALL -> true
    VoucherFilter.EXPIRING -> status == VoucherStatus.EXPIRING
    VoucherFilter.EXHAUSTED -> status == VoucherStatus.EXHAUSTED
}
