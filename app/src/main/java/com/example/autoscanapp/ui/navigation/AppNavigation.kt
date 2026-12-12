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
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.data.Usuario
import com.example.autoscanapp.ui.screens.CartScreen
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
    // Filtro opcional enviado desde el escáner IA al pulsar "Ver en Market"
    var filtroEscaneo by remember { mutableStateOf<PiezaDetectada?>(null) }

    // Estado global del carrito de compras
    var carrito by remember { mutableStateOf<List<PiezaMercado>>(emptyList()) }

    /** Añade o elimina una pieza disponible del carrito. */
    fun togglePiezaCarrito(pieza: PiezaMercado) {
        if (pieza.vendida) return
        carrito = if (carrito.any { it.id == pieza.id }) {
            carrito.filterNot { it.id == pieza.id }
        } else {
            carrito + pieza
        }
    }

    /** Navega entre pantallas principales preservando su estado y evitando duplicados en la pila. */
    fun navegarPestana(ruta: String) {
        navController.navigate(ruta) {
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
            ScannerScreen(
                onIrAMercado = { pieza ->
                    filtroEscaneo = pieza
                    navegarPestana("mercado")
                }
            )
        }

        composable("mercado") {
            MarketScreen(
                carrito = carrito,
                onToggleCarrito = ::togglePiezaCarrito,
                onIrACarrito = { navController.navigate("carrito") { launchSingleTop = true } },
                consultaInicial = filtroEscaneo?.nombre,
                categoriaInicial = filtroEscaneo?.categoria,
                onConsumirFiltroEscaneo = { filtroEscaneo = null }
            )
        }

        composable("carrito") {
            CartScreen(
                carrito = carrito,
                saldo = usuario.saldo,
                usuarioId = usuario.id,
                onEliminarPieza = { pieza -> carrito = carrito.filterNot { it.id == pieza.id } },
                onVaciarCarrito = { carrito = emptyList() },
                onCompraCompletada = { nuevoSaldo, idsComprados ->
                    onSaldoChange(nuevoSaldo)
                    carrito = carrito.filterNot { it.id.toString() in idsComprados }
                },
                onVolver = { navController.popBackStack() }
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
                onIrACartera = { navegarPestana("cartera") },
                onCerrarSesion = onCerrarSesion
            )
        }
    }
}