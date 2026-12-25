package com.tollot.tiketfuel.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tollot.tiketfuel.AppContainer
import com.tollot.tiketfuel.TiketfuelApplication
import com.tollot.tiketfuel.ui.code.VoucherCodeViewModel
import com.tollot.tiketfuel.ui.consumption.ConsumptionViewModel
import com.tollot.tiketfuel.ui.detail.VoucherDetailViewModel
import com.tollot.tiketfuel.ui.form.VoucherFormViewModel
import com.tollot.tiketfuel.ui.home.HomeViewModel
import com.tollot.tiketfuel.ui.settings.SettingsViewModel
import com.tollot.tiketfuel.ui.navigation.Routes
import com.tollot.tiketfuel.ui.scan.ReceiptViewModel
import com.tollot.tiketfuel.ui.scan.ScanViewModel

/** Builds every ViewModel from the [AppContainer]; the voucher id comes from the route. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            HomeViewModel(container().voucherRepository, container().today)
        }
        initializer {
            SettingsViewModel(container().settingsRepository)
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
            val container = container()
            ScanViewModel(
                repository = container.voucherRepository,
                read = { source -> container.documentTextSource.read(source) },
                newPhotoFile = container.scanFiles::newPhotoFile,
                clockMillis = container.clockMillis,
            )
        }
        initializer {
            val container = container()
            ReceiptViewModel(
                repository = container.voucherRepository,
                voucherId = requiredId(),
                read = { source, selector -> container.documentTextSource.read(source, selector) },
                newPhotoFile = container.scanFiles::newPhotoFile,
            )
        }
        initializer {
            ConsumptionViewModel(container().voucherRepository, container().today)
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
