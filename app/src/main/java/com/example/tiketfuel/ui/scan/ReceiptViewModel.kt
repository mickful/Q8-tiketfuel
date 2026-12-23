package com.example.tiketfuel.ui.scan

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.RemainingSource
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.data.ocr.ScanProgress
import com.example.tiketfuel.data.ocr.ScanSource
import com.example.tiketfuel.domain.AmountCheck
import com.example.tiketfuel.domain.AmountError
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.domain.checkRemaining
import com.example.tiketfuel.domain.ocr.ReceiptTextParser
import com.example.tiketfuel.domain.ocr.RemainingProposal
import com.example.tiketfuel.domain.ocr.proposeRemaining
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where the receipt comes from: [argument] is the value of the route's `source`. */
enum class ReceiptSource(val argument: String) {
    CAMERA("camera"),
    IMAGE("image"),
    ;

    companion object {
        fun fromArgument(argument: String?) = entries.find { it.argument == argument } ?: CAMERA
    }
}

/** The voucher whose remaining credit is updated. The PIN is only ever masked here. */
data class ReceiptVoucher(val maskedPin: String, val valueCents: Long, val remainingCents: Long)

/** What the receipt gave, with the remaining credit it was compared with. */
data class ReceiptResult(
    val currentCents: Long,
    val proposal: RemainingProposal,
    /** The dispensed amount read, to explain an amount above the current remaining credit. */
    val dispensedCents: Long?,
)

data class ReceiptUiState(
    val isLoading: Boolean = true,
    val voucher: ReceiptVoucher? = null,
    val reading: Boolean = false,
    /** The photo or image could not be read. */
    val unreadable: Boolean = false,
    /** Non-null once a receipt was read: the proposal screen. */
    val result: ReceiptResult? = null,
    val input: String = "",
    val inputError: AmountError? = null,
    val isSaving: Boolean = false,
    /** The remaining credit was saved: the screen closes. */
    val saved: Boolean = false,
) {
    val notFound: Boolean get() = !isLoading && voucher == null
}

/**
 * Route `receipt/{id}`: reads the pump receipt from a photo or an existing image (no PDF),
 * proposes the new remaining credit with [proposeRemaining] and saves it only on confirmation,
 * with the rules of the remaining credit. The photo is deleted by the reader in every case; a
 * picked image is read from its URI, neither copied nor deleted.
 */
class ReceiptViewModel(
    private val repository: VoucherRepository,
    private val voucherId: Long,
    private val read: (ScanSource) -> Flow<ScanProgress>,
    private val newPhotoFile: () -> File,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReceiptUiState())
    val uiState: StateFlow<ReceiptUiState> = _uiState.asStateFlow()

    private var job: Job? = null
    private var pendingPhoto: File? = null

    init {
        viewModelScope.launch { loadVoucher() }
    }

    private suspend fun loadVoucher() {
        val voucher = repository.get(voucherId)
        _uiState.update {
            it.copy(
                isLoading = false,
                voucher = voucher?.let { v -> ReceiptVoucher(v.pin.masked, v.initialValueCents, v.remainingCents) },
            )
        }
    }

    fun preparePhoto(): File {
        pendingPhoto?.delete()
        return newPhotoFile().also { pendingPhoto = it }
    }

    fun onPhotoResult(taken: Boolean) {
        val file = pendingPhoto ?: return
        pendingPhoto = null
        if (taken && file.length() > 0 && _uiState.value.voucher != null) start(ScanSource.Photo(file)) else file.delete()
    }

    /** Result of the image picker; null (closed without choosing) changes nothing. */
    fun onImagePicked(uri: Uri?) {
        // Not guarded by the voucher: after a recreation the result can arrive before it is loaded.
        if (uri != null) start(ScanSource.Image(uri))
    }

    private fun start(source: ScanSource) {
        job?.cancel()
        _uiState.update { it.copy(reading = true, unreadable = false, result = null, input = "", inputError = null) }
        job = viewModelScope.launch {
            try {
                read(source).collect { progress ->
                    if (progress is ScanProgress.Done) propose(progress.pages.flatten())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(reading = false, unreadable = true) }
            }
        }
    }

    private suspend fun propose(lines: List<String>) {
        // The current remaining credit at the time of the receipt, not the one of the opening.
        val current = repository.get(voucherId)
        if (current == null) {
            _uiState.update { it.copy(reading = false, voucher = null) }
            return
        }
        val reading = ReceiptTextParser.parse(lines)
        val proposal = proposeRemaining(current.remainingCents, reading)
        val proposed = when (proposal) {
            is RemainingProposal.Read -> proposal.cents
            is RemainingProposal.Computed -> proposal.cents
            is RemainingProposal.Inconsistent -> proposal.readCents
            RemainingProposal.Unavailable -> null
        }
        _uiState.update {
            it.copy(
                voucher = ReceiptVoucher(current.pin.masked, current.initialValueCents, current.remainingCents),
                reading = false,
                result = ReceiptResult(current.remainingCents, proposal, reading.dispensedCents),
                input = proposed?.let(Money::formatPlain).orEmpty(),
                inputError = null,
            )
        }
    }

    /** Stops the reading: nothing is proposed. */
    fun cancelReading() {
        job?.cancel()
        job = null
        _uiState.update { it.copy(reading = false) }
    }

    fun onInput(text: String) = _uiState.update { it.copy(input = text, inputError = null) }

    /** Puts [cents] (e.g. the read or the computed value of an inconsistent receipt) in the field. */
    fun choose(cents: Long) = onInput(Money.formatPlain(cents))

    fun confirm() {
        val state = _uiState.value
        val voucher = state.voucher ?: return
        if (state.result == null || state.isSaving || state.saved) return
        when (val check = checkRemaining(state.input, voucher.valueCents)) {
            is AmountCheck.Invalid -> _uiState.update { it.copy(inputError = check.error) }
            is AmountCheck.Ok -> {
                _uiState.update { it.copy(isSaving = true) }
                viewModelScope.launch {
                    val updated = repository.updateRemaining(voucherId, check.cents, RemainingSource.RECEIPT)
                    _uiState.update {
                        if (updated) it.copy(isSaving = false, saved = true)
                        else it.copy(isSaving = false, voucher = null)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        pendingPhoto?.delete()
    }
}
