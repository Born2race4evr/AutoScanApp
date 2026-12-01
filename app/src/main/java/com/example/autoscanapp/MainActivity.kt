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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.data.Usuario
import com.example.autoscanapp.ui.components.BottomNavBar
import com.example.autoscanapp.ui.components.TopBar
import com.example.autoscanapp.ui.navigation.AppNavigation
import com.example.autoscanapp.ui.theme.AutoScanAppTheme
import io.github.jan.supabase.postgrest.from

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoScanAppTheme {
                val navController = rememberNavController()

                // Estado global compartido entre TopBar, MarketScreen y WalletScreen
                var usuarioId by remember { mutableStateOf("") }
                var saldoGlobal by remember { mutableStateOf(0.0) }

                // Carga el saldo real del usuario desde Supabase al iniciar la app
                LaunchedEffect(Unit) {
                    try {
                        val usuarios = SupabaseClient.client
                            .from("usuarios")
                            .select()
                            .decodeList<Usuario>()

                        if (usuarios.isNotEmpty()) {
                            usuarioId = usuarios.first().id
                            saldoGlobal = usuarios.first().saldo
                        }
                    } catch (e: Exception) {
                        // Si falla la conexión, mantiene el saldo en 0.0
                    }
                }

                Scaffold(
                    topBar = {
                        TopBar(
                            saldo = saldoGlobal,
                            onProfileClick = {
                                // Aquí navegaremos a la pantalla de perfil si la creas
                            }
                        )
                    },
                    bottomBar = {
                        BottomNavBar(navController = navController)
                    }
                ) { innerPadding ->
                    AppNavigation(
                        navController = navController,
                        saldo = saldoGlobal,
                        usuarioId = usuarioId,
                        onSaldoChange = { nuevoSaldo -> saldoGlobal = nuevoSaldo },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}