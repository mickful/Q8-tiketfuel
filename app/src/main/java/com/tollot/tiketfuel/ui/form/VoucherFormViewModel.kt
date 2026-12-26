package com.tollot.tiketfuel.ui.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tollot.tiketfuel.data.SaveResult
import com.tollot.tiketfuel.data.VoucherRepository
import com.tollot.tiketfuel.data.db.Voucher
import com.tollot.tiketfuel.domain.AmountCheck
import com.tollot.tiketfuel.domain.AmountError
import com.tollot.tiketfuel.domain.Money
import com.tollot.tiketfuel.domain.VoucherPin
import com.tollot.tiketfuel.domain.checkRemaining
import com.tollot.tiketfuel.domain.checkValue
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VoucherFormUiState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val pin: String = "",
    /** Only when modifying: the stored PIN is shown and editable only after the user asks. Never saved. */
    val pinVisible: Boolean = false,
    val value: String = "",
    /** Only editable when modifying: a new voucher starts with remaining = value. */
    val remaining: String = "",
    val expiresOn: LocalDate? = null,
    val purchasedOn: LocalDate? = null,
    val serialNumber: String = "",
    val pinError: VoucherPin.PinError? = null,
    val duplicatePin: Boolean = false,
    val valueError: AmountError? = null,
    val remainingError: AmountError? = null,
    val expiresMissing: Boolean = false,
    val notFound: Boolean = false,
    val isSaving: Boolean = false,
    /** Set while the "the remaining credit goes up" confirmation is shown (only when modifying). */
    val increaseCents: Long? = null,
    /** Set once the voucher is saved: the screen then closes. */
    val savedId: Long? = null,
) {
    val pinHidden: Boolean get() = isEdit && !pinVisible

    /** Text of the PIN field: while hidden only the masked form reaches the UI (and TalkBack). */
    val pinFieldText: String get() = if (pinHidden) VoucherPin.maskPin(pin) else pin

    // The PIN being typed must not end up in logs if this state is ever printed.
    override fun toString(): String =
        "VoucherFormUiState(isEdit=$isEdit, pin=${VoucherPin.maskPin(pin)}, value=$value, " +
            "remaining=$remaining, expiresOn=$expiresOn, savedId=$savedId)"
}

class VoucherFormViewModel(
    private val repository: VoucherRepository,
    private val voucherId: Long?,
    private val clockMillis: () -> Long,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VoucherFormUiState(isEdit = voucherId != null, isLoading = voucherId != null))
    val uiState: StateFlow<VoucherFormUiState> = _uiState.asStateFlow()

    private var original: Voucher? = null

    init {
        if (voucherId != null) {
            viewModelScope.launch {
                val voucher = repository.get(voucherId)
                if (voucher == null) {
                    _uiState.update { it.copy(isLoading = false, notFound = true) }
                } else {
                    original = voucher
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pin = voucher.code,
                            value = Money.formatPlain(voucher.initialValueCents),
                            remaining = Money.formatPlain(voucher.remainingCents),
                            expiresOn = voucher.expiresOn,
                            purchasedOn = voucher.purchasedOn,
                            serialNumber = voucher.serialNumber.orEmpty(),
                        )
                    }
                }
            }
        }
    }

    /** Ignored while the PIN is hidden: the masked text must never become the PIN. */
    fun onPinChange(text: String) = _uiState.update {
        if (it.pinHidden) it else it.copy(pin = VoucherPin.normalize(text), pinError = null, duplicatePin = false)
    }

    fun togglePinVisibility() = _uiState.update { it.copy(pinVisible = !it.pinVisible) }

    fun onValueChange(text: String) = _uiState.update { it.copy(value = text, valueError = null) }

    fun onRemainingChange(text: String) = _uiState.update { it.copy(remaining = text, remainingError = null) }

    fun onExpiresOnChange(date: LocalDate?) = _uiState.update { it.copy(expiresOn = date, expiresMissing = false) }

    fun onPurchasedOnChange(date: LocalDate?) = _uiState.update { it.copy(purchasedOn = date) }

    fun onSerialNumberChange(text: String) = _uiState.update { it.copy(serialNumber = text) }

    fun save() = save(increaseConfirmed = false)

    /** The user confirmed that the remaining credit goes up. */
    fun confirmIncrease() {
        if (_uiState.value.increaseCents == null) return
        _uiState.update { it.copy(increaseCents = null) }
        save(increaseConfirmed = true)
    }

    fun cancelIncrease() = _uiState.update { it.copy(increaseCents = null) }

    private fun save(increaseConfirmed: Boolean) {
        val state = _uiState.value
        if (state.isLoading || state.isSaving || state.notFound) return

        val pin = VoucherPin.parse(state.pin)
        val value = checkValue(state.value)
        val remaining = when {
            !state.isEdit -> null
            value is AmountCheck.Ok -> checkRemaining(state.remaining, value.cents)
            else -> checkRemaining(state.remaining, Long.MAX_VALUE)
        }

        val pinError = (pin as? VoucherPin.ParseResult.Invalid)?.error
        val valueError = (value as? AmountCheck.Invalid)?.error
        val remainingError = (remaining as? AmountCheck.Invalid)?.error
        val expiresOn = state.expiresOn

        if (pinError != null || valueError != null || remainingError != null || expiresOn == null) {
            _uiState.update {
                it.copy(
                    pinError = pinError,
                    // A PIN to be corrected must be visible.
                    pinVisible = it.pinVisible || pinError != null,
                    valueError = valueError,
                    remainingError = remainingError,
                    expiresMissing = expiresOn == null,
                )
            }
            return
        }

        val code = (pin as VoucherPin.ParseResult.Valid).pin.digits
        val valueCents = (value as AmountCheck.Ok).cents
        val serial = state.serialNumber.trim().ifEmpty { null }

        val previousRemaining = original?.remainingCents
        val newRemaining = (remaining as? AmountCheck.Ok)?.cents
        if (!increaseConfirmed && previousRemaining != null && newRemaining != null && newRemaining > previousRemaining) {
            _uiState.update { it.copy(increaseCents = newRemaining - previousRemaining) }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val base = original
            val result = if (base == null) {
                repository.insert(
                    Voucher(
                        code = code,
                        initialValueCents = valueCents,
                        remainingCents = valueCents,
                        expiresOn = expiresOn,
                        serialNumber = serial,
                        purchasedOn = state.purchasedOn,
                        createdAtMillis = clockMillis(),
                    )
                )
            } else {
                repository.update(
                    base.copy(
                        code = code,
                        initialValueCents = valueCents,
                        remainingCents = (remaining as AmountCheck.Ok).cents,
                        expiresOn = expiresOn,
                        serialNumber = serial,
                        purchasedOn = state.purchasedOn,
                    )
                )
            }
            _uiState.update {
                when (result) {
                    is SaveResult.Saved -> it.copy(isSaving = false, savedId = result.id)
                    SaveResult.Duplicate -> it.copy(isSaving = false, duplicatePin = true, pinVisible = true)
                    SaveResult.NotFound -> it.copy(isSaving = false, notFound = true)
                }
            }
        }
    }
}
