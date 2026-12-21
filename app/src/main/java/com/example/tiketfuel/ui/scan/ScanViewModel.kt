package com.example.tiketfuel.ui.scan

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.SaveResult
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.data.db.Voucher
import com.example.tiketfuel.data.ocr.DocumentReadException
import com.example.tiketfuel.data.ocr.ScanProgress
import com.example.tiketfuel.data.ocr.ScanSource
import com.example.tiketfuel.domain.AmountCheck
import com.example.tiketfuel.domain.AmountError
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.domain.VoucherPin
import com.example.tiketfuel.domain.checkValue
import com.example.tiketfuel.domain.ocr.VoucherCandidate
import com.example.tiketfuel.domain.ocr.VoucherField
import com.example.tiketfuel.domain.ocr.VoucherTextParser
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where the user wants to read vouchers from. */
enum class ScanSourceKind { PHOTO, IMAGE, PDF }

enum class ScanError { PROTECTED, UNREADABLE, NO_VOUCHERS }

data class ScanUiState(
    /** The page being read, null when not reading. */
    val reading: ScanProgress.Page? = null,
    val error: ScanError? = null,
    /** Set when vouchers were found: the screen opens the review and calls [ScanViewModel.onReviewOpened]. */
    val openReview: Boolean = false,
)

enum class ReviewStatus { PENDING, SAVED, DISCARDED }

/** One proposed voucher, as editable text like the manual form. */
data class ReviewItem(
    val key: Int,
    val pin: String,
    val value: String,
    val expiresOn: LocalDate?,
    val serialNumber: String,
    val purchasedOn: LocalDate?,
    /** Fields read with an OCR correction and not yet edited by the user. */
    val corrected: Set<VoucherField>,
    val pinError: VoucherPin.PinError? = null,
    val duplicatePin: Boolean = false,
    val valueError: AmountError? = null,
    val expiresMissing: Boolean = false,
    val isSaving: Boolean = false,
    val status: ReviewStatus = ReviewStatus.PENDING,
) {
    // The PIN must not end up in logs if this item is ever printed.
    override fun toString(): String =
        "ReviewItem(key=$key, pin=${VoucherPin.maskPin(pin)}, value=$value, expiresOn=$expiresOn, status=$status)"

    companion object {
        fun from(key: Int, candidate: VoucherCandidate) = ReviewItem(
            key = key,
            pin = candidate.pin?.digits.orEmpty(),
            value = candidate.valueCents?.let(Money::formatPlain).orEmpty(),
            expiresOn = candidate.expiresOn,
            serialNumber = candidate.serialNumber.orEmpty(),
            purchasedOn = candidate.purchasedOn,
            corrected = candidate.corrected,
        )
    }
}

/**
 * Shared by the `scan` and `scan/review` routes. Reads a document, parses the vouchers and
 * keeps them for the review, only in memory: no PIN goes to a Bundle, SavedStateHandle or
 * disk, so if the process dies the reading and the review are lost (accepted, see design).
 * Nothing is saved without an explicit confirmation of each voucher.
 */
class ScanViewModel(
    private val repository: VoucherRepository,
    private val read: (ScanSource) -> Flow<ScanProgress>,
    private val newPhotoFile: () -> File,
    private val clockMillis: () -> Long,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val _review = MutableStateFlow<List<ReviewItem>>(emptyList())
    val review: StateFlow<List<ReviewItem>> = _review.asStateFlow()

    private var job: Job? = null
    private var pendingPhoto: File? = null

    /** A new file for the system camera; the UI turns it into a FileProvider URI. */
    fun preparePhoto(): File {
        pendingPhoto?.delete()
        return newPhotoFile().also { pendingPhoto = it }
    }

    /** Result of the camera. Without a photo (cancelled, or the process was recreated) nothing happens. */
    fun onPhotoResult(taken: Boolean) {
        val file = pendingPhoto ?: return
        pendingPhoto = null
        if (taken && file.length() > 0) start(ScanSource.Photo(file)) else file.delete()
    }

    fun onImagePicked(uri: Uri) = start(ScanSource.Image(uri))

    fun onPdfPicked(uri: Uri) = start(ScanSource.Pdf(uri))

    private fun start(source: ScanSource) {
        job?.cancel()
        _review.value = emptyList()
        _uiState.value = ScanUiState(reading = ScanProgress.Page(1, 1))
        job = viewModelScope.launch {
            try {
                read(source).collect { progress ->
                    when (progress) {
                        is ScanProgress.Page -> _uiState.update { it.copy(reading = progress) }
                        is ScanProgress.Done -> finish(VoucherTextParser.parse(progress.pages))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DocumentReadException.Protected) {
                _uiState.value = ScanUiState(error = ScanError.PROTECTED)
            } catch (e: Exception) {
                // Unreadable file, failed decoding or recognition: nothing is proposed.
                _uiState.value = ScanUiState(error = ScanError.UNREADABLE)
            }
        }
    }

    private fun finish(candidates: List<VoucherCandidate>) {
        if (candidates.isEmpty()) {
            _uiState.value = ScanUiState(error = ScanError.NO_VOUCHERS)
        } else {
            _review.value = candidates.mapIndexed { i, c -> ReviewItem.from(i, c) }
            _uiState.value = ScanUiState(openReview = true)
        }
    }

    /** Stops the reading: nothing is proposed. */
    fun cancel() {
        job?.cancel()
        job = null
        _uiState.value = ScanUiState()
    }

    fun onReviewOpened() = _uiState.update { it.copy(openReview = false) }

    fun dismissError() = _uiState.update { it.copy(error = null) }

    /** Leaving the review discards every voucher not yet confirmed. */
    fun leaveReview() {
        _review.value = emptyList()
    }

    private fun edit(key: Int, change: (ReviewItem) -> ReviewItem) =
        _review.update { list -> list.map { if (it.key == key && it.status == ReviewStatus.PENDING) change(it) else it } }

    fun onPinChange(key: Int, text: String) = edit(key) {
        it.copy(pin = VoucherPin.normalize(text), pinError = null, duplicatePin = false, corrected = it.corrected - VoucherField.PIN)
    }

    fun onValueChange(key: Int, text: String) = edit(key) {
        it.copy(value = text, valueError = null, corrected = it.corrected - VoucherField.VALUE)
    }

    fun onExpiresOnChange(key: Int, date: LocalDate?) = edit(key) {
        it.copy(expiresOn = date, expiresMissing = false, corrected = it.corrected - VoucherField.EXPIRES_ON)
    }

    fun onSerialNumberChange(key: Int, text: String) = edit(key) {
        it.copy(serialNumber = text, corrected = it.corrected - VoucherField.SERIAL_NUMBER)
    }

    fun onPurchasedOnChange(key: Int, date: LocalDate?) = edit(key) {
        it.copy(purchasedOn = date, corrected = it.corrected - VoucherField.PURCHASED_ON)
    }

    fun discard(key: Int) = edit(key) { it.copy(status = ReviewStatus.DISCARDED) }

    /** Validates with the rules of the manual form and saves with remaining = value. */
    fun confirm(key: Int) {
        val item = _review.value.find { it.key == key } ?: return
        if (item.status != ReviewStatus.PENDING || item.isSaving) return

        val pin = VoucherPin.parse(item.pin)
        val value = checkValue(item.value)
        val pinError = (pin as? VoucherPin.ParseResult.Invalid)?.error
        val valueError = (value as? AmountCheck.Invalid)?.error
        val expiresOn = item.expiresOn
        if (pinError != null || valueError != null || expiresOn == null) {
            edit(key) { it.copy(pinError = pinError, valueError = valueError, expiresMissing = expiresOn == null) }
            return
        }
        val cents = (value as AmountCheck.Ok).cents
        val voucher = Voucher(
            code = (pin as VoucherPin.ParseResult.Valid).pin.digits,
            initialValueCents = cents,
            remainingCents = cents,
            expiresOn = expiresOn,
            serialNumber = item.serialNumber.trim().ifEmpty { null },
            purchasedOn = item.purchasedOn,
            createdAtMillis = clockMillis(),
        )
        edit(key) { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = repository.insert(voucher)
            _review.update { list ->
                list.map {
                    if (it.key != key) it
                    else when (result) {
                        is SaveResult.Saved -> it.copy(isSaving = false, status = ReviewStatus.SAVED)
                        else -> it.copy(isSaving = false, duplicatePin = true)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        pendingPhoto?.delete()
    }
}
