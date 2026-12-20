package com.example.tiketfuel.ui.navigation

import androidx.compose.runtime.Composable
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

object Routes {
    const val ARG_ID = "id"
    const val LIST = "list"
    const val ADD = "add"
    const val EDIT = "edit/{$ARG_ID}"
    const val DETAIL = "detail/{$ARG_ID}"
    const val CODE = "code/{$ARG_ID}"

    fun edit(id: Long) = "edit/$id"
    fun detail(id: Long) = "detail/$id"
    fun code(id: Long) = "code/$id"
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
                onOpen = { id -> navController.navigate(Routes.detail(id)) },
            )
        }
        composable(Routes.ADD) {
            VoucherFormScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onDone = { navController.popBackStack() },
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
