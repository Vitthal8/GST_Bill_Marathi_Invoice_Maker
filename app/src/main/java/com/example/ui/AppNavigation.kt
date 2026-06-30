package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.*

object Routes {
    const val DASHBOARD = "dashboard"
    const val BUSINESS_PROFILE = "business_profile"
    const val CREATE_INVOICE = "create_invoice"
    const val SETTINGS = "settings"
    const val INVOICE_DETAIL = "invoice_detail"
}

@Composable
fun AppNavigation(viewModel: AppViewModel) {
    val navController = rememberNavController()
    val profile by viewModel.businessProfile.collectAsState()

    // Determine start destination based on whether business profile exists
    val startDestination = remember(profile) {
        if (profile == null) Routes.BUSINESS_PROFILE else Routes.DASHBOARD
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.DASHBOARD) {
            InvoiceListScreen(
                viewModel = viewModel,
                onCreateInvoiceClick = { navController.navigate(Routes.CREATE_INVOICE) },
                onInvoiceClick = { id -> navController.navigate("${Routes.INVOICE_DETAIL}/$id") },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                onUpgradeClick = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.BUSINESS_PROFILE) {
            BusinessProfileScreen(
                viewModel = viewModel,
                onSaveSuccess = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.BUSINESS_PROFILE) { inclusive = true }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Routes.CREATE_INVOICE) {
            CreateInvoiceScreen(
                viewModel = viewModel,
                onInvoiceSaved = { id ->
                    navController.navigate("${Routes.INVOICE_DETAIL}/$id") {
                        popUpTo(Routes.CREATE_INVOICE) { inclusive = true }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onEditProfileClick = { navController.navigate(Routes.BUSINESS_PROFILE) },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = "${Routes.INVOICE_DETAIL}/{invoiceId}",
            arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
        ) { backStackEntry ->
            val invoiceId = backStackEntry.arguments?.getLong("invoiceId") ?: 0L
            InvoiceDetailScreen(
                invoiceId = invoiceId,
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
