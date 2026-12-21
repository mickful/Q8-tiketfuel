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
import com.example.tiketfuel.ui.detail.VoucherDetailScreen
import com.example.tiketfuel.ui.form.VoucherFormScreen
import com.example.tiketfuel.ui.list.VoucherListScreen
import com.example.tiketfuel.ui.scan.ReceiptScreen
import com.example.tiketfuel.ui.scan.ReceiptViewModel
import com.example.tiketfuel.ui.scan.ScanReviewScreen
import com.example.tiketfuel.ui.scan.ScanScreen
import com.example.tiketfuel.ui.scan.ScanSourceKind
import com.example.tiketfuel.ui.scan.ScanViewModel

object Routes {
    const val ARG_ID = "id"
    const val LIST = "list"
    const val ADD = "add"
    const val EDIT = "edit/{$ARG_ID}"
    const val DETAIL = "detail/{$ARG_ID}"
    const val CODE = "code/{$ARG_ID}"
    const val ARG_SOURCE = "source"
    /** Reading a document; the optional source is launched when the screen opens. */
    const val SCAN = "scan?$ARG_SOURCE={$ARG_SOURCE}"
    /** Review of the vouchers found, sharing the [ScanViewModel] of [SCAN]. */
    const val SCAN_REVIEW = "scan/review"
    /** Remaining credit of a voucher from a photo of the pump receipt. */
    const val RECEIPT = "receipt/{$ARG_ID}"

    fun edit(id: Long) = "edit/$id"
    fun detail(id: Long) = "detail/$id"
    fun code(id: Long) = "code/$id"
    fun receipt(id: Long) = "receipt/$id"
    fun scan(source: ScanSourceKind) = "scan?$ARG_SOURCE=${source.name}"
}

@Composable
fun TiketfuelNavHost() {
    val navController = rememberNavController()
    val idArgument = listOf(navArgument(Routes.ARG_ID) { type = NavType.LongType })

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            VoucherListScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onAdd = { navController.navigate(Routes.ADD) },
                onScan = { source -> navController.navigate(Routes.scan(source)) },
                onOpen = { id -> navController.navigate(Routes.detail(id)) },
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
                    navController.navigate(Routes.ADD) { popUpTo(Routes.LIST) }
                },
            )
        }
        composable(Routes.SCAN_REVIEW) { entry ->
            // The review uses the ViewModel of the scan screen below it: the candidates
            // never travel as navigation arguments.
            val scanEntry = remember(entry) { navController.getBackStackEntry(Routes.SCAN) }
            ScanReviewScreen(
                viewModel = viewModel<ScanViewModel>(viewModelStoreOwner = scanEntry, factory = AppViewModelProvider.Factory),
                onDone = { navController.popBackStack(Routes.LIST, inclusive = false) },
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
                onReceipt = { id -> navController.navigate(Routes.receipt(id)) },
            )
        }
        composable(Routes.RECEIPT, arguments = idArgument) {
            ReceiptScreen(
                viewModel = viewModel<ReceiptViewModel>(factory = AppViewModelProvider.Factory),
                onDone = { navController.popBackStack() },
            )
        }
        composable(Routes.CODE, arguments = idArgument) {
            VoucherCodeScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onBack = { navController.popBackStack() },
            )
        }
    }
}
