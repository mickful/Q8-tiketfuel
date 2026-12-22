package com.example.tiketfuel.ui.code

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.domain.VoucherPin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface VoucherCodeUiState {
    data object Loading : VoucherCodeUiState
    data object NotFound : VoucherCodeUiState
    /** [pin] prints masked: the clear PIN is read explicitly through [VoucherPin.formatted]. */
    data class Ready(val voucherId: Long, val pin: VoucherPin) : VoucherCodeUiState
}

/**
 * Backs the only screen that shows the PIN in clear. It lives with the `code/{id}` destination,
 * so leaving the screen discards it and the detail screen never holds the clear PIN.
 */
class VoucherCodeViewModel(repository: VoucherRepository, voucherId: Long) : ViewModel() {

    val uiState: StateFlow<VoucherCodeUiState> = repository.observe(voucherId)
        .map { voucher -> if (voucher == null) VoucherCodeUiState.NotFound else VoucherCodeUiState.Ready(voucher.id, voucher.pin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoucherCodeUiState.Loading)
}
