package com.example.tiketfuel.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tiketfuel.ui.AppViewModelProvider
import com.example.tiketfuel.ui.code.VoucherCodeScreen
import com.example.tiketfuel.ui.consumption.ConsumptionScreen
import com.example.tiketfuel.ui.detail.VoucherDetailScreen
import com.example.tiketfuel.ui.form.VoucherFormScreen
import com.example.tiketfuel.ui.choose.AddChooseScreen
import com.example.tiketfuel.ui.choose.RemainingChooseScreen
import com.example.tiketfuel.ui.detail.VoucherDetailViewModel
import com.example.tiketfuel.ui.home.HomeScreen
import com.example.tiketfuel.ui.settings.SettingsScreen
import com.example.tiketfuel.ui.scan.ReceiptScreen
import com.example.tiketfuel.ui.scan.ReceiptSource
import com.example.tiketfuel.ui.scan.ReceiptViewModel
import com.example.tiketfuel.ui.scan.ScanReviewScreen
import com.example.tiketfuel.ui.scan.ScanScreen
import com.example.tiketfuel.ui.scan.ScanSourceKind
import com.example.tiketfuel.ui.scan.ScanViewModel

object Routes {
    const val ARG_ID = "id"
    const val HOME = "home"
    const val SETTINGS = "settings"
    /** Monthly consumption, computed from the decreases of the remaining credit. */
    const val CONSUMPTION = "consumption"
    /** Where to take a new voucher from: photo, image, PDF or by hand. */
    const val ADD_CHOOSE = "add/choose"
    const val ADD = "add"
    const val EDIT = "edit/{$ARG_ID}"
    const val DETAIL = "detail/{$ARG_ID}"
    const val CODE = "code/{$ARG_ID}"
    const val ARG_SOURCE = "source"
    /** Reading a document; the optional source is launched when the screen opens. */
    const val SCAN = "scan?$ARG_SOURCE={$ARG_SOURCE}"
    /** Review of the vouchers found, sharing the [ScanViewModel] of [SCAN]. */
    const val SCAN_REVIEW = "scan/review"
    /** Remaining credit of a voucher from the pump receipt: camera (default) or an existing image. */
    const val RECEIPT = "receipt/{$ARG_ID}?$ARG_SOURCE={$ARG_SOURCE}"
    /** How to update the remaining credit: receipt or by hand. */
    const val REMAINING = "remaining/{$ARG_ID}"

    fun edit(id: Long) = "edit/$id"
    fun detail(id: Long) = "detail/$id"
    fun code(id: Long) = "code/$id"
    fun receipt(id: Long, source: ReceiptSource) = "receipt/$id?$ARG_SOURCE=${source.argument}"
    fun remaining(id: Long) = "remaining/$id"
    fun scan(source: ScanSourceKind) = "scan?$ARG_SOURCE=${source.name}"
}

@Composable
fun TiketfuelNavHost() {
    val navController = rememberNavController()
    val idArgument = listOf(navArgument(Routes.ARG_ID) { type = NavType.LongType })

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onConsumption = { navController.navigate(Routes.CONSUMPTION) },
                onAdd = { navController.navigate(Routes.ADD_CHOOSE) },
                onOpen = { id -> navController.navigate(Routes.detail(id)) },
                onShowCode = { id -> navController.navigate(Routes.code(id)) },
            )
        }
        composable(Routes.CONSUMPTION) {
            ConsumptionScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.ADD_CHOOSE) {
            AddChooseScreen(
                onClose = { navController.popBackStack() },
                // The choice screen is replaced by the destination, so back returns to the home.
                onScan = { source -> navController.navigate(Routes.scan(source)) { popUpTo(Routes.ADD_CHOOSE) { inclusive = true } } },
                onManual = { navController.navigate(Routes.ADD) { popUpTo(Routes.ADD_CHOOSE) { inclusive = true } } },
            )
        }
        composable(Routes.ADD) {
            VoucherFormScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onDone = { navController.popBackStack() },
            )
        }
        composable(
            Routes.SCAN,
            arguments = listOf(navArgument(Routes.ARG_SOURCE) { type = NavType.StringType; nullable = true }),
        ) { entry ->
            val source = entry.arguments?.getString(Routes.ARG_SOURCE)
                ?.let { name -> ScanSourceKind.entries.find { it.name == name } }
            ScanScreen(
                viewModel = viewModel<ScanViewModel>(factory = AppViewModelProvider.Factory),
                initialSource = source,
                onBack = { navController.popBackStack() },
                onOpenReview = { navController.navigate(Routes.SCAN_REVIEW) },
                onManualEntry = {
                    navController.navigate(Routes.ADD) { popUpTo(Routes.HOME) }
                },
            )
        }
        composable(Routes.SCAN_REVIEW) { entry ->
            // The review uses the ViewModel of the scan screen below it: the candidates
            // never travel as navigation arguments.
            val scanEntry = remember(entry) { navController.getBackStackEntry(Routes.SCAN) }
            ScanReviewScreen(
                viewModel = viewModel<ScanViewModel>(viewModelStoreOwner = scanEntry, factory = AppViewModelProvider.Factory),
                onDone = { navController.popBackStack(Routes.HOME, inclusive = false) },
            )
        }
        composable(Routes.EDIT, arguments = idArgument) {
            VoucherFormScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onDone = { navController.popBackStack() },
            )
        }
        composable(Routes.DETAIL, arguments = idArgument) {
            VoucherDetailScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onBack = { navController.popBackStack() },
                onShowCode = { id -> navController.navigate(Routes.code(id)) },
                onEdit = { id -> navController.navigate(Routes.edit(id)) },
                onRemaining = { id -> navController.navigate(Routes.remaining(id)) },
            )
        }
        composable(Routes.REMAINING, arguments = idArgument) {
            RemainingChooseScreen(
                viewModel = viewModel<VoucherDetailViewModel>(factory = AppViewModelProvider.Factory),
                onClose = { navController.popBackStack() },
                onReceipt = { id, source -> navController.navigate(Routes.receipt(id, source)) },
                onDone = { navController.popBackStack() },
            )
        }
        composable(
            Routes.RECEIPT,
            arguments = idArgument + navArgument(Routes.ARG_SOURCE) {
                type = NavType.StringType
                defaultValue = ReceiptSource.CAMERA.argument
            },
        ) { entry ->
            ReceiptScreen(
                viewModel = viewModel<ReceiptViewModel>(factory = AppViewModelProvider.Factory),
                source = ReceiptSource.fromArgument(entry.arguments?.getString(Routes.ARG_SOURCE)),
                onPickerDismissed = { navController.popBackStack() },
                // Closes the receipt and the choice screen under it.
                onDone = { navController.popBackStack(Routes.REMAINING, inclusive = true) },
            )
        }
        composable(Routes.CODE, arguments = idArgument) {
            VoucherCodeScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onBack = { navController.popBackStack() },
                onUpdateRemaining = { id -> navController.navigate(Routes.remaining(id)) },
            )
        }
    }
}
