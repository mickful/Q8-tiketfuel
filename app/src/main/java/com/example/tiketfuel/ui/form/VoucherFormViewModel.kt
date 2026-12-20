package com.example.tiketfuel.ui.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.SaveResult
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.data.db.Voucher
import com.example.tiketfuel.domain.AmountCheck
import com.example.tiketfuel.domain.AmountError
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.domain.VoucherPin
import com.example.tiketfuel.domain.checkRemaining
import com.example.tiketfuel.domain.checkValue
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
    /** Set once the voucher is saved: the screen then closes. */
    val savedId: Long? = null,
) {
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

    fun onPinChange(text: String) =
        _uiState.update { it.copy(pin = VoucherPin.normalize(text), pinError = null, duplicatePin = false) }

    fun onValueChange(text: String) = _uiState.update { it.copy(value = text, valueError = null) }

    fun onRemainingChange(text: String) = _uiState.update { it.copy(remaining = text, remainingError = null) }

    fun onExpiresOnChange(date: LocalDate?) = _uiState.update { it.copy(expiresOn = date, expiresMissing = false) }

    fun onPurchasedOnChange(date: LocalDate?) = _uiState.update { it.copy(purchasedOn = date) }

    fun onSerialNumberChange(text: String) = _uiState.update { it.copy(serialNumber = text) }

    fun save() {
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
                    SaveResult.Duplicate -> it.copy(isSaving = false, duplicatePin = true)
                    SaveResult.NotFound -> it.copy(isSaving = false, notFound = true)
                }
            }
        }
    }
}
