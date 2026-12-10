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
import androidx.compose.ui.graphics.Color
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
    val userWallet = remember(usuarioId) {
        AlphaBlockchainManager.getOrCreateUserWallet(context, usuarioId)
    }

    var transacciones by remember { mutableStateOf<List<Transaccion>>(emptyList()) }
    var filtroSeleccionado by remember { mutableStateOf("Todos") }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var mensajeFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val scope = rememberCoroutineScope()

    // Sincroniza saldo on-chain (Sepolia) -> UI y Supabase
    suspend fun sincronizarSaldoBlockchain() {
        AlphaBlockchainManager.getAlphaBalance(userWallet.address).onSuccess { balanceOnChain ->
            val saldoReal = balanceOnChain.toDouble()
            if (saldoReal != saldo) {
                onSaldoChange(saldoReal)
            }
            if (usuarioId.isNotBlank()) {
                runCatching {
                    SupabaseClient.client
                        .from("usuarios")
                        .update({ set("saldo", saldoReal) }) {
                            filter { eq("id", usuarioId) }
                        }
                }
            }
        }
    }

    // Recarga el historial desde Supabase ordenado por fecha descendente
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
        sincronizarSaldoBlockchain()
        cargarTransacciones()
    }

    // Ejecuta ingreso o retiro real en Sepolia + registro en Supabase
    fun realizarMovimiento(esIngreso: Boolean, concepto: String, cantidad: Double) {
        if (usuarioId.isBlank()) {
            mensajeFeedback = "Usuario no cargado todavía." to false
            return
        }
        if (!esIngreso && saldo < cantidad) {
            mensajeFeedback = "Saldo insuficiente para retirar ${String.format("%.2f", cantidad)} ALPHA." to false
            return
        }

        scope.launch {
            procesando = true
            mensajeFeedback = if (esIngreso) {
                "Enviando ${String.format("%.2f", cantidad)} ALPHA desde Sepolia..." to true
            } else {
                "Confirmando retiro en Sepolia (puede tardar ~15s)..." to true
            }

            try {
                // 1. Ejecutar transacción real en Ethereum Sepolia
                val txResult = if (esIngreso) {
                    AlphaBlockchainManager.depositToUser(userWallet.address, cantidad)
                } else {
                    AlphaBlockchainManager.payFromUserToTreasury(userWallet, cantidad)
                }

                val txHash = txResult.getOrElse { error ->
                    mensajeFeedback = "Error Blockchain: ${error.message}" to false
                    procesando = false
                    return@launch
                }

                // 2. Consultar saldo actualizado on-chain (o calcular fallback)
                val nuevoSaldo = AlphaBlockchainManager.getAlphaBalance(userWallet.address)
                    .map { it.toDouble() }
                    .getOrElse { if (esIngreso) saldo + cantidad else saldo - cantidad }

                // 3. Actualizar saldo en Supabase
                SupabaseClient.client
                    .from("usuarios")
                    .update({ set("saldo", nuevoSaldo) }) {
                        filter { eq("id", usuarioId) }
                    }

                // 4. Registrar movimiento con hash de transacción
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

                // 5. Refrescar estado global e historial
                onSaldoChange(nuevoSaldo)
                cargarTransacciones()

                val accion = if (esIngreso) "Ingreso" else "Retiro"
                mensajeFeedback = "$accion de ${String.format("%.2f", cantidad)} ALPHA confirmado en Sepolia." to true
            } catch (e: Exception) {
                mensajeFeedback = "Error en la operación: ${e.message}" to false
            } finally {
                procesando = false
            }
        }
    }

    val transaccionesFiltradas = remember(transacciones, filtroSeleccionado) {
        when (filtroSeleccionado) {
            "Ingresos" -> transacciones.filter { it.tipoMovimiento == "INGRESO" }
            "Retiros" -> transacciones.filter { it.tipoMovimiento == "RETIRO" }
            "Compras" -> transacciones.filter { it.tipoMovimiento == "COMPRA" }
            else -> transacciones
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cabecera con wallet del usuario y recarga manual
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
                        sincronizarSaldoBlockchain()
                        cargarTransacciones(mostrarLoader = true)
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Sincronizar blockchain y movimientos",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Tarjeta de saldo y operaciones personalizadas
        WalletOperacionCard(
            saldo = saldo,
            procesando = procesando,
            onOperar = ::realizarMovimiento,
            onValidacionError = { error -> mensajeFeedback = error to false }
        )

        // Banner de feedback tras completar o fallar una operación
        mensajeFeedback?.let { (texto, esExito) ->
            val colorFeedback = if (esExito) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colorFeedback.copy(alpha = 0.12f))
                    .border(
                        width = 1.dp,
                        color = colorFeedback.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = texto,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorFeedback
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Título y chips de filtrado del historial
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
                        TransaccionItem(transaccion = transaccion)
                    }
                }
            }
        }
    }
}