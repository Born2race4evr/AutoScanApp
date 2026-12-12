package com.example.autoscanapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.AlphaBlockchainManager
import com.example.autoscanapp.data.NuevaTransaccion
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.data.Transaccion
import com.example.autoscanapp.data.Usuario
import com.example.autoscanapp.ui.components.EstadoBanner
import com.example.autoscanapp.ui.components.fmt2
import com.example.autoscanapp.ui.components.wallet.DetalleTransaccionDialog
import com.example.autoscanapp.ui.components.wallet.TransaccionItem
import com.example.autoscanapp.ui.components.wallet.WalletOperacionCard
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch

private val FILTROS_MOVIMIENTOS = listOf("Todos", "Ingresos", "Retiros", "Compras")

@Composable
fun WalletScreen(
    saldo: Double,
    usuarioId: String,
    onSaldoChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val userWallet = remember(usuarioId) {
        AlphaBlockchainManager.getOrCreateUserWallet(context, usuarioId)
    }

    var transacciones by remember { mutableStateOf<List<Transaccion>>(emptyList()) }
    var filtroSeleccionado by remember { mutableStateOf("Todos") }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var mensajeFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var transaccionSeleccionada by remember { mutableStateOf<Transaccion?>(null) }

    /** Sincroniza el saldo real del usuario desde Supabase. */
    suspend fun sincronizarSaldoCuenta() {
        if (usuarioId.isBlank()) return
        runCatching {
            val usuarioDb = SupabaseClient.client
                .from("usuarios")
                .select { filter { eq("id", usuarioId) } }
                .decodeSingle<Usuario>()
            if (usuarioDb.saldo != saldo) {
                onSaldoChange(usuarioDb.saldo)
            }
        }
    }

    /** Recarga el historial completo de movimientos ordenado por fecha descendente. */
    suspend fun cargarTransacciones(mostrarLoader: Boolean = false) {
        if (mostrarLoader) cargando = true
        try {
            transacciones = SupabaseClient.client
                .from("transacciones")
                .select {
                    if (usuarioId.isNotBlank()) {
                        filter { eq("usuario_id", usuarioId) }
                    }
                    order(column = "fecha", order = Order.DESCENDING)
                }
                .decodeList()
        } catch (e: Exception) {
            mensajeFeedback = "Error al cargar historial: ${e.message}" to false
        } finally {
            cargando = false
        }
    }

    LaunchedEffect(usuarioId) {
        sincronizarSaldoCuenta()
        cargarTransacciones()
    }

    /** Ejecuta ingresos o retiros on-chain/gasless y sincroniza el historial en Supabase. */
    fun realizarMovimiento(esIngreso: Boolean, concepto: String, cantidad: Double) {
        if (usuarioId.isBlank()) {
            mensajeFeedback = "Usuario no cargado todavía." to false
            return
        }
        if (!esIngreso && saldo < cantidad) {
            mensajeFeedback = "Saldo insuficiente para retirar ${cantidad.fmt2()} ALPHA." to false
            return
        }

        scope.launch {
            procesando = true
            mensajeFeedback = if (esIngreso) {
                "Enviando ${cantidad.fmt2()} ALPHA desde Sepolia..." to true
            } else {
                "Firmando retiro de ${cantidad.fmt2()} ALPHA..." to true
            }

            try {
                // 1. Ejecutar transacción blockchain (depósito desde tesorería o retiro gasless)
                val txResult = if (esIngreso) {
                    AlphaBlockchainManager.depositToUser(userWallet.address, cantidad)
                } else {
                    AlphaBlockchainManager.payFromUserToTreasury(
                        userWallet = userWallet,
                        amountAlpha = cantidad,
                        piezaId = "retiro_wallet",
                        fallbackLocalBalance = saldo
                    )
                }

                val txHash = txResult.getOrElse { error ->
                    mensajeFeedback = "Error Blockchain: ${error.message}" to false
                    return@launch
                }

                // 2. Actualizar saldo del usuario en Supabase
                val nuevoSaldo = (if (esIngreso) saldo + cantidad else saldo - cantidad).coerceAtLeast(0.0)
                SupabaseClient.client
                    .from("usuarios")
                    .update({ set("saldo", nuevoSaldo) }) {
                        filter { eq("id", usuarioId) }
                    }

                // 3. Registrar movimiento con hash de comprobante
                val hashCorto = "${txHash.take(8)}...${txHash.takeLast(4)}"
                SupabaseClient.client
                    .from("transacciones")
                    .insert(
                        NuevaTransaccion(
                            usuarioId = usuarioId,
                            concepto = "$concepto ($hashCorto)",
                            cantidad = cantidad,
                            esIngreso = esIngreso
                        )
                    )

                // 4. Refrescar interfaz
                onSaldoChange(nuevoSaldo)
                cargarTransacciones()

                val accion = if (esIngreso) "Ingreso" else "Retiro"
                mensajeFeedback = "$accion de ${cantidad.fmt2()} ALPHA confirmado." to true
            } catch (e: Exception) {
                mensajeFeedback = "Error en la operación: ${e.message}" to false
            } finally {
                procesando = false
            }
        }
    }

    // Lista filtrada según la pestaña seleccionada
    val transaccionesFiltradas = remember(transacciones, filtroSeleccionado) {
        when (filtroSeleccionado) {
            "Ingresos" -> transacciones.filter { it.tipoMovimiento == "INGRESO" }
            "Retiros" -> transacciones.filter { it.tipoMovimiento == "RETIRO" }
            "Compras" -> transacciones.filter { it.tipoMovimiento == "COMPRA" }
            else -> transacciones
        }
    }

    // Diálogo modal con los detalles completos del movimiento pulsado
    transaccionSeleccionada?.let { movimiento ->
        DetalleTransaccionDialog(
            transaccion = movimiento,
            onDismiss = { transaccionSeleccionada = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cabecera con dirección Ethereum copiable y botón de recarga
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Column {
                Text(
                    text = "BILLETERA DIGITAL • SEPOLIA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Mi Billetera",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Wallet: ${userWallet.address.take(8)}...${userWallet.address.takeLast(6)} (Copiar)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    modifier = Modifier.clickable {
                        clipboardManager.setText(AnnotatedString(userWallet.address))
                        mensajeFeedback = "Dirección Ethereum copiada al portapapeles" to true
                    }
                )
            }

            IconButton(
                onClick = {
                    mensajeFeedback = null
                    scope.launch {
                        sincronizarSaldoCuenta()
                        cargarTransacciones(mostrarLoader = true)
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Sincronizar saldo y movimientos",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Tarjeta de saldo y formulario de ingreso/retiro
        WalletOperacionCard(
            saldo = saldo,
            procesando = procesando,
            onOperar = ::realizarMovimiento,
            onValidacionError = { error -> mensajeFeedback = error to false }
        )

        EstadoBanner(estado = mensajeFeedback, modifier = Modifier.padding(top = 10.dp))

        Spacer(modifier = Modifier.height(16.dp))

        // Título y filtros del historial
        Text(
            text = "Historial de movimientos",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            items(FILTROS_MOVIMIENTOS, key = { it }) { filtro ->
                val seleccionado = filtro == filtroSeleccionado
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (seleccionado) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = 1.dp,
                            color = if (seleccionado) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { filtroSeleccionado = filtro }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = filtro,
                        fontSize = 12.sp,
                        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                        color = if (seleccionado) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // Lista de transacciones
        when {
            cargando -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            transaccionesFiltradas.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay movimientos en esta categoría.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                    )
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(transaccionesFiltradas, key = { it.id }) { transaccion ->
                        TransaccionItem(
                            transaccion = transaccion,
                            onClick = { transaccionSeleccionada = transaccion }
                        )
                    }
                }
            }
        }
    }
}