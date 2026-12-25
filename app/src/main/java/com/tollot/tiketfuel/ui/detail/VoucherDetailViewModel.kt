package com.tollot.tiketfuel.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tollot.tiketfuel.data.CorrectionResult
import com.tollot.tiketfuel.data.RemainingSource
import com.tollot.tiketfuel.data.canDeleteRemaining
import com.tollot.tiketfuel.data.canEditRemaining
import com.tollot.tiketfuel.data.correctMovement
import com.tollot.tiketfuel.data.remainingAfterMovement
import com.tollot.tiketfuel.domain.Correction
import com.tollot.tiketfuel.data.VoucherRepository
import com.tollot.tiketfuel.data.db.VoucherMovement
import com.tollot.tiketfuel.domain.AmountCheck
import com.tollot.tiketfuel.domain.AmountError
import com.tollot.tiketfuel.domain.Money
import com.tollot.tiketfuel.domain.VoucherStatus
import com.tollot.tiketfuel.domain.checkRemaining
import com.tollot.tiketfuel.domain.statusOf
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

/** [increaseCents] is set while the "the remaining credit goes up" confirmation is shown. */
data class RemainingEdit(val input: String, val error: AmountError? = null, val increaseCents: Long? = null)

/** Why a correction of a movement was rejected: a remaining credit along the history would be out of range. */
enum class CorrectionError { BELOW_ZERO, ABOVE_VALUE }

/** Correction of one change of the remaining credit, opened by tapping its history row. */
data class MovementCorrection(
    val movement: VoucherMovement,
    val step: Step,
    /** The remaining credit right after the movement, as typed (only for [Step.EDIT]). */
    val input: String = "",
    val inputError: AmountError? = null,
    val error: CorrectionError? = null,
    /** The voucher's remaining credit once the correction is saved; null while the input is not valid. */
    val newRemainingCents: Long? = null,
) {
    enum class Step { CHOOSE, EDIT, DELETE }
    val canEdit: Boolean get() = movement.canEditRemaining()
}

data class VoucherDetailUiState(
    val isLoading: Boolean = true,
    val details: VoucherDetails? = null,
    /** History of the voucher ("Utilizzi"), most recent first. */
    val movements: List<VoucherMovement> = emptyList(),
    /** The current day, to show the year only for dates of other years. */
    val today: LocalDate = LocalDate.now(),
    /** Non-null while the "update remaining" dialog is open. */
    val remainingEdit: RemainingEdit? = null,
    val confirmingDelete: Boolean = false,
    /** Non-null while a movement of the history is being corrected. */
    val correction: MovementCorrection? = null,
    /** The voucher was deleted from this screen: the screen then closes. */
    val deleted: Boolean = false,
) {
    val notFound: Boolean get() = !isLoading && details == null && !deleted
}

private data class LocalUi(
    val remainingEdit: RemainingEdit? = null,
    val confirmingDelete: Boolean = false,
    val correction: MovementCorrection? = null,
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
        combine(
            repository.observe(voucherId),
            repository.observeMovements(voucherId),
            currentDay,
            localUi,
        ) { voucher, movements, day, ui ->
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
                movements = movements,
                today = day,
                remainingEdit = ui.remainingEdit,
                confirmingDelete = ui.confirmingDelete,
                correction = ui.correction,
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
            is AmountCheck.Ok ->
                if (check.cents > details.remainingCents) {
                    localUi.update { it.copy(remainingEdit = edit.copy(increaseCents = check.cents - details.remainingCents)) }
                } else {
                    saveRemaining(check.cents)
                }
        }
    }

    /** The user confirmed that the remaining credit goes up. */
    fun confirmIncrease() {
        val edit = localUi.value.remainingEdit ?: return
        if (edit.increaseCents == null) return
        val details = uiState.value.details ?: return
        val check = checkRemaining(edit.input, details.valueCents) as? AmountCheck.Ok ?: return
        saveRemaining(check.cents)
    }

    /** Back to the field, with the typed value still there. */
    fun cancelIncrease() = localUi.update { it.copy(remainingEdit = it.remainingEdit?.copy(increaseCents = null)) }

    private fun saveRemaining(cents: Long) {
        viewModelScope.launch {
            repository.updateRemaining(voucherId, cents, RemainingSource.MANUAL)
            localUi.update { it.copy(remainingEdit = null) }
        }
    }

    /** Tap on a history row: only changes of the remaining credit can be corrected. */
    fun openCorrection(movement: VoucherMovement) {
        if (!movement.canDeleteRemaining()) return
        localUi.update { it.copy(correction = MovementCorrection(movement, MovementCorrection.Step.CHOOSE)) }
    }

    fun cancelCorrection() = localUi.update { it.copy(correction = null) }

    fun startEditMovement() {
        val correction = localUi.value.correction ?: return
        if (!correction.canEdit) return
        val state = uiState.value
        val details = state.details ?: return
        val after = remainingAfterMovement(details.remainingCents, state.movements, correction.movement.id) ?: return
        localUi.update {
            it.copy(correction = correction.copy(step = MovementCorrection.Step.EDIT, input = Money.formatPlain(after)))
        }
        onCorrectionInput(Money.formatPlain(after))
    }

    fun onCorrectionInput(text: String) {
        val correction = localUi.value.correction ?: return
        val state = uiState.value
        val details = state.details ?: return
        val check = checkRemaining(text, details.valueCents)
        val result = (check as? AmountCheck.Ok)?.let {
            correctMovement(details.remainingCents, details.valueCents, state.movements, correction.movement.id, it.cents)
        }
        localUi.update {
            it.copy(correction = correction.copy(input = text, inputError = null, error = result.toError(),
                newRemainingCents = (result as? Correction.Ok)?.remainingCents))
        }
    }

    fun startDeleteMovement() {
        val correction = localUi.value.correction ?: return
        val state = uiState.value
        val details = state.details ?: return
        val result = correctMovement(details.remainingCents, details.valueCents, state.movements, correction.movement.id, null)
        localUi.update {
            it.copy(correction = correction.copy(step = MovementCorrection.Step.DELETE, error = result.toError(),
                newRemainingCents = (result as? Correction.Ok)?.remainingCents))
        }
    }

    fun saveCorrection() {
        val correction = localUi.value.correction ?: return
        val details = uiState.value.details ?: return
        val id = correction.movement.id
        when (correction.step) {
            MovementCorrection.Step.CHOOSE -> return
            MovementCorrection.Step.DELETE -> viewModelScope.launch { applyCorrection(repository.deleteRemainingMovement(id)) }
            MovementCorrection.Step.EDIT -> when (val check = checkRemaining(correction.input, details.valueCents)) {
                is AmountCheck.Invalid -> localUi.update { it.copy(correction = correction.copy(inputError = check.error)) }
                is AmountCheck.Ok -> viewModelScope.launch {
                    applyCorrection(repository.editRemainingMovement(id, check.cents))
                }
            }
        }
    }

    private fun applyCorrection(result: CorrectionResult) {
        localUi.update {
            val correction = it.correction
            when (result) {
                is CorrectionResult.Saved, CorrectionResult.NotFound -> it.copy(correction = null)
                CorrectionResult.BelowZero -> it.copy(correction = correction?.copy(error = CorrectionError.BELOW_ZERO))
                CorrectionResult.AboveValue -> it.copy(correction = correction?.copy(error = CorrectionError.ABOVE_VALUE))
            }
        }
    }

    private fun Correction?.toError(): CorrectionError? = when (this) {
        Correction.BelowZero -> CorrectionError.BELOW_ZERO
        Correction.AboveValue -> CorrectionError.ABOVE_VALUE
        else -> null
    }

    /** "L'ho esaurito": remaining to zero, recorded as an Exhausted movement; [onDone] runs once saved. */
    fun markExhausted(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.updateRemaining(voucherId, 0, RemainingSource.EXHAUSTED)
            onDone()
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
