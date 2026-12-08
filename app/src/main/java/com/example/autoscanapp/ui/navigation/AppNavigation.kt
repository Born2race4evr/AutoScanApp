package com.example.autoscanapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.autoscanapp.data.PiezaDetectada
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
    // Filtro opcional enviado desde el escáner al pulsar "Ver en Market"
    var consultaEscaneada by remember { mutableStateOf<String?>(null) }
    var categoriaEscaneada by remember { mutableStateOf<String?>(null) }

    NavHost(
        navController = navController,
        startDestination = "mercado",
        modifier = modifier
    ) {
        composable("escaner") {
            ScannerScreen(
                onIrAMercado = { pieza: PiezaDetectada? ->
                    consultaEscaneada = pieza?.nombre
                    categoriaEscaneada = pieza?.categoria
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
                onSaldoChange = onSaldoChange,
                consultaInicial = consultaEscaneada,
                categoriaInicial = categoriaEscaneada,
                onConsumirFiltroEscaneo = {
                    consultaEscaneada = null
                    categoriaEscaneada = null
                }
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