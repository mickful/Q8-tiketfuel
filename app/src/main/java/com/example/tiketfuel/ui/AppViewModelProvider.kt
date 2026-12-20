package com.example.tiketfuel.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tiketfuel.AppContainer
import com.example.tiketfuel.TiketfuelApplication
import com.example.tiketfuel.ui.code.VoucherCodeViewModel
import com.example.tiketfuel.ui.detail.VoucherDetailViewModel
import com.example.tiketfuel.ui.form.VoucherFormViewModel
import com.example.tiketfuel.ui.list.VoucherListViewModel
import com.example.tiketfuel.ui.navigation.Routes

/** Builds every ViewModel from the [AppContainer]; the voucher id comes from the route. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            VoucherListViewModel(container().voucherRepository, container().today)
        }
        initializer {
            VoucherFormViewModel(
                repository = container().voucherRepository,
                voucherId = createSavedStateHandle().get<Long>(Routes.ARG_ID),
                clockMillis = container().clockMillis,
            )
        }
        initializer {
            VoucherDetailViewModel(container().voucherRepository, requiredId(), container().today)
        }
        initializer {
            VoucherCodeViewModel(container().voucherRepository, requiredId())
        }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[APPLICATION_KEY] as TiketfuelApplication).container

private fun CreationExtras.requiredId(): Long =
    checkNotNull(createSavedStateHandle().get<Long>(Routes.ARG_ID)) { "missing voucher id" }
