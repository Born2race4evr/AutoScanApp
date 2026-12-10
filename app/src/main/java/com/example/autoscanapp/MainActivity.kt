package com.example.autoscanapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.rememberNavController
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.data.Usuario
import com.example.autoscanapp.ui.components.BottomNavBar
import com.example.autoscanapp.ui.components.TopBar
import com.example.autoscanapp.ui.navigation.AppNavigation
import com.example.autoscanapp.ui.screens.LoginScreen
import com.example.autoscanapp.ui.screens.SignUpScreen
import com.example.autoscanapp.ui.theme.AutoScanAppTheme
import io.github.jan.supabase.postgrest.from

private val UsuarioSaver = listSaver<Usuario?, Any>(
    save = { usuario ->
        if (usuario == null) emptyList()
        else listOf(
            usuario.id,
            usuario.nombre,
            usuario.saldo,
            usuario.email,
            usuario.password,
            usuario.vehiculo
        )
    },
    restore = { datos ->
        if (datos.isEmpty()) null
        else Usuario(
            id = datos[0] as String,
            nombre = datos[1] as String,
            saldo = datos[2] as Double,
            email = datos[3] as String,
            password = datos[4] as String,
            vehiculo = datos[5] as String
        )
    }
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoScanAppTheme {
                var usuarioActivo by rememberSaveable(stateSaver = UsuarioSaver) {
                    mutableStateOf<Usuario?>(null)
                }
                var mostrandoRegistro by rememberSaveable { mutableStateOf(false) }

                val usuario = usuarioActivo
                if (usuario == null) {
                    if (mostrandoRegistro) {
                        SignUpScreen(
                            onRegistroExitoso = { nuevoUsuario ->
                                usuarioActivo = nuevoUsuario
                                mostrandoRegistro = false
                            },
                            onIrALogin = { mostrandoRegistro = false }
                        )
                    } else {
                        LoginScreen(
                            onLoginExitoso = { usuarioLogueado ->
                                usuarioActivo = usuarioLogueado
                            },
                            onIrARegistro = { mostrandoRegistro = true }
                        )
                    }
                } else {
                    val context = LocalContext.current
                    val navController = rememberNavController()

                    // Sincroniza la wallet del usuario y su saldo real en Ethereum Sepolia al iniciar sesión
                    LaunchedEffect(usuario.id) {
                        val wallet = AlphaBlockchainManager.getOrCreateUserWallet(context, usuario.id)
                        AlphaBlockchainManager.getAlphaBalance(wallet.address).onSuccess { balanceOnChain ->
                            val saldoReal = balanceOnChain.toDouble()
                            if (saldoReal != usuario.saldo) {
                                usuarioActivo = usuario.copy(saldo = saldoReal)
                                runCatching {
                                    SupabaseClient.client
                                        .from("usuarios")
                                        .update({ set("saldo", saldoReal) }) {
                                            filter { eq("id", usuario.id) }
                                        }
                                }
                            }
                        }
                    }

                    Scaffold(
                        topBar = {
                            TopBar(
                                saldo = usuario.saldo,
                                email = usuario.email,
                                onProfileClick = {
                                    navController.navigate("perfil") {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            BottomNavBar(navController = navController)
                        }
                    ) { innerPadding ->
                        AppNavigation(
                            navController = navController,
                            usuario = usuario,
                            onUsuarioActualizado = { usuarioEditado ->
                                usuarioActivo = usuarioEditado
                            },
                            onSaldoChange = { nuevoSaldo ->
                                usuarioActivo = usuarioActivo?.copy(saldo = nuevoSaldo)
                            },
                            onCerrarSesion = {
                                usuarioActivo = null
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}