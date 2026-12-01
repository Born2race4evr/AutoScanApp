package com.example.autoscanapp.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.autoscanapp.ui.screens.MarketScreen
import com.example.autoscanapp.ui.screens.ScannerScreen
import com.example.autoscanapp.ui.screens.WalletScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    saldo: Double,
    usuarioId: String,
    onSaldoChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = "mercado",
        modifier = modifier
    ) {
        composable("escaner") {
            ScannerScreen(
                onIrAMercado = {
                    navController.navigate("mercado") {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        composable("mercado") {
            MarketScreen(
                saldo = saldo,
                usuarioId = usuarioId,
                onSaldoChange = onSaldoChange
            )
        }

        composable("cartera") {
            WalletScreen(
                saldo = saldo,
                usuarioId = usuarioId,
                onSaldoChange = onSaldoChange
            )
        }
    }
}