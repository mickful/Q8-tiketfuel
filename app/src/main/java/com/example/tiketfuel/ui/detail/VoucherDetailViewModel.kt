package com.example.tiketfuel.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.domain.AmountCheck
import com.example.tiketfuel.domain.AmountError
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.domain.checkRemaining
import com.example.tiketfuel.domain.statusOf
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the detail screen shows. The PIN is only ever masked here. */
data class VoucherDetails(
    val id: Long,
    val maskedPin: String,
    val valueCents: Long,
    val remainingCents: Long,
    val expiresOn: LocalDate,
    val status: VoucherStatus,
    val serialNumber: String?,
    val purchasedOn: LocalDate?,
)

data class RemainingEdit(val input: String, val error: AmountError? = null)

data class VoucherDetailUiState(
    val isLoading: Boolean = true,
    val details: VoucherDetails? = null,
    /** Non-null while the "update remaining" dialog is open. */
    val remainingEdit: RemainingEdit? = null,
    val confirmingDelete: Boolean = false,
    /** The voucher was deleted from this screen: the screen then closes. */
    val deleted: Boolean = false,
) {
    val notFound: Boolean get() = !isLoading && details == null && !deleted
}

private data class LocalUi(
    val remainingEdit: RemainingEdit? = null,
    val confirmingDelete: Boolean = false,
    val deleted: Boolean = false,
)

class VoucherDetailViewModel(
    private val repository: VoucherRepository,
    private val voucherId: Long,
    private val today: () -> LocalDate,
) : ViewModel() {

    private val currentDay = MutableStateFlow(today())
    private val localUi = MutableStateFlow(LocalUi())

    val uiState: StateFlow<VoucherDetailUiState> =
        combine(repository.observe(voucherId), currentDay, localUi) { voucher, day, ui ->
            VoucherDetailUiState(
                isLoading = false,
                details = voucher?.let {
                    VoucherDetails(
                        id = it.id,
                        maskedPin = it.pin.masked,
                        valueCents = it.initialValueCents,
                        remainingCents = it.remainingCents,
                        expiresOn = it.expiresOn,
                        status = statusOf(it, day),
                        serialNumber = it.serialNumber,
                        purchasedOn = it.purchasedOn,
                    )
                },
                remainingEdit = ui.remainingEdit,
                confirmingDelete = ui.confirmingDelete,
                deleted = ui.deleted,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoucherDetailUiState())

    fun refreshToday() {
        currentDay.value = today()
    }

    fun startRemainingEdit() {
        val details = uiState.value.details ?: return
        localUi.update { it.copy(remainingEdit = RemainingEdit(Money.formatPlain(details.remainingCents))) }
    }

    fun onRemainingInput(text: String) =
        localUi.update { it.copy(remainingEdit = it.remainingEdit?.copy(input = text, error = null)) }

    fun cancelRemainingEdit() = localUi.update { it.copy(remainingEdit = null) }

    fun saveRemaining() {
        val edit = localUi.value.remainingEdit ?: return
        val details = uiState.value.details ?: return
        when (val check = checkRemaining(edit.input, details.valueCents)) {
            is AmountCheck.Invalid -> localUi.update { it.copy(remainingEdit = edit.copy(error = check.error)) }
            is AmountCheck.Ok -> viewModelScope.launch {
                repository.updateRemaining(voucherId, check.cents)
                localUi.update { it.copy(remainingEdit = null) }
            }
        }
    }

    fun requestDelete() = localUi.update { it.copy(confirmingDelete = true) }

    fun cancelDelete() = localUi.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        if (!localUi.value.confirmingDelete) return
        viewModelScope.launch {
            repository.delete(voucherId)
            localUi.update { it.copy(confirmingDelete = false, deleted = true) }
        }
    }
}
