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
import com.example.autoscanapp.data.Usuario
import com.example.autoscanapp.ui.screens.MarketScreen
import com.example.autoscanapp.ui.screens.ProfileScreen
import com.example.autoscanapp.ui.screens.ScannerScreen
import com.example.autoscanapp.ui.screens.WalletScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    usuario: Usuario,
    onUsuarioActualizado: (Usuario) -> Unit,
    onSaldoChange: (Double) -> Unit,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Filtro opcional enviado desde el escáner al pulsar "Ver en Market"
    var filtroEscaneo by remember { mutableStateOf<PiezaDetectada?>(null) }

    fun irAMercado(pieza: PiezaDetectada? = null) {
        filtroEscaneo = pieza
        navController.navigate("mercado") {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun irACartera() {
        navController.navigate("cartera") {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = "mercado",
        modifier = modifier
    ) {
        composable("escaner") {
            ScannerScreen(onIrAMercado = ::irAMercado)
        }

        composable("mercado") {
            MarketScreen(
                saldo = usuario.saldo,
                usuarioId = usuario.id,
                onSaldoChange = onSaldoChange,
                consultaInicial = filtroEscaneo?.nombre,
                categoriaInicial = filtroEscaneo?.categoria,
                onConsumirFiltroEscaneo = { filtroEscaneo = null }
            )
        }

        composable("cartera") {
            WalletScreen(
                saldo = usuario.saldo,
                usuarioId = usuario.id,
                onSaldoChange = onSaldoChange
            )
        }

        composable("perfil") {
            ProfileScreen(
                usuario = usuario,
                onUsuarioActualizado = onUsuarioActualizado,
                onIrACartera = ::irACartera,
                onCerrarSesion = onCerrarSesion
            )
        }
    }
}