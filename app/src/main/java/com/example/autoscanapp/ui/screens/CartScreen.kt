package com.example.autoscanapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.AlphaBlockchainManager
import com.example.autoscanapp.data.NuevaTransaccion
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.ui.components.cart.CardPaymentDialog
import com.example.autoscanapp.ui.components.cart.CartCheckoutCard
import com.example.autoscanapp.ui.components.cart.CartItemRow
import com.example.autoscanapp.ui.components.cart.MetodoPago
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val CASHBACK_RATIO = 0.15

@Composable
fun CartScreen(
    carrito: List<PiezaMercado>,
    saldo: Double,
    usuarioId: String,
    onEliminarPieza: (PiezaMercado) -> Unit,
    onVaciarCarrito: () -> Unit,
    onCompraCompletada: (nuevoSaldo: Double, idsComprados: Set<String>) -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userWallet = remember(usuarioId) {
        AlphaBlockchainManager.getOrCreateUserWallet(context, usuarioId)
    }
    val scope = rememberCoroutineScope()

    var metodoPago by remember { mutableStateOf(MetodoPago.CRIPTO_ALPHA) }
    var mostrarPasarelaTarjeta by remember { mutableStateOf(false) }
    var procesando by remember { mutableStateOf(false) }
    var mensajeEstado by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val totalAlpha = remember(carrito) { carrito.sumOf { it.precio } }
    val cashbackAlpha = remember(totalAlpha) {
        ((totalAlpha * CASHBACK_RATIO) * 100.0).roundToInt() / 100.0
    }

    suspend fun ejecutarPagoCripto() {
        procesando = true
        try {
            val idsComprados = carrito.map { it.id.toString() }.toSet()
            val nuevoSaldo = (saldo - totalAlpha).coerceAtLeast(0.0)

            mensajeEstado = "Firmando orden gasless por ${String.format("%.2f", totalAlpha)} ALPHA..." to true
            val idsConcatenados = carrito.joinToString(",") { it.id.toString() }
            val txResult = AlphaBlockchainManager.payFromUserToTreasury(
                userWallet = userWallet,
                amountAlpha = totalAlpha,
                piezaId = idsConcatenados,
                fallbackLocalBalance = saldo
            )
            val firma = txResult.getOrElse { error ->
                mensajeEstado = "Pago rechazado: ${error.message}" to false
                return
            }
            val firmaCorta = "${firma.take(8)}...${firma.takeLast(4)}"

            for (pieza in carrito) {
                SupabaseClient.client.from("piezas_mercado")
                    .update({ set("vendida", true) }) { filter { eq("id", pieza.id) } }
                SupabaseClient.client.from("transacciones").insert(
                    NuevaTransaccion(
                        usuarioId = usuarioId,
                        concepto = "Compra: ${pieza.nombre} ($firmaCorta)",
                        cantidad = pieza.precio,
                        esIngreso = false
                    )
                )
            }
            SupabaseClient.client.from("usuarios")
                .update({ set("saldo", nuevoSaldo) }) { filter { eq("id", usuarioId) } }

            onCompraCompletada(nuevoSaldo, idsComprados)
            mensajeEstado = "¡Compra en \$ALPHA confirmada! ($firmaCorta)" to true
        } catch (e: Exception) {
            mensajeEstado = "Error al procesar el pedido: ${e.message}" to false
        } finally {
            procesando = false
        }
    }

    suspend fun ejecutarPagoTarjeta(ultimosCuatro: String) {
        procesando = true
        try {
            val idsComprados = carrito.map { it.id.toString() }.toSet()
            val nuevoSaldo = saldo + cashbackAlpha

            mensajeEstado = "Autorizando tarjeta •••• $ultimosCuatro (${String.format("%.2f", totalAlpha)} €)..." to true

            for (pieza in carrito) {
                val recompensaPieza = ((pieza.precio * CASHBACK_RATIO) * 100.0).roundToInt() / 100.0

                SupabaseClient.client.from("piezas_mercado")
                    .update({ set("vendida", true) }) { filter { eq("id", pieza.id) } }

                // 1. Registro de la compra realizada con tarjeta (aparece en Compras y cuenta en Pedidos)
                SupabaseClient.client.from("transacciones").insert(
                    NuevaTransaccion(
                        usuarioId = usuarioId,
                        concepto = "Compra tarjeta ••••$ultimosCuatro: ${pieza.nombre} (${pieza.precio} €)",
                        cantidad = pieza.precio,
                        esIngreso = false
                    )
                )

                // 2. Registro del ingreso de cashback en $ALPHA (aparece en Ingresos)
                SupabaseClient.client.from("transacciones").insert(
                    NuevaTransaccion(
                        usuarioId = usuarioId,
                        concepto = "Cashback compra €: ${pieza.nombre}",
                        cantidad = recompensaPieza,
                        esIngreso = true
                    )
                )
            }
            SupabaseClient.client.from("usuarios")
                .update({ set("saldo", nuevoSaldo) }) { filter { eq("id", usuarioId) } }

            onCompraCompletada(nuevoSaldo, idsComprados)
            mensajeEstado = "¡Pago aprobado (•••• $ultimosCuatro)! Recibiste +${String.format("%.2f", cashbackAlpha)} ALPHA" to true
        } catch (e: Exception) {
            mensajeEstado = "Error en la pasarela: ${e.message}" to false
        } finally {
            procesando = false
        }
    }

    if (mostrarPasarelaTarjeta) {
        CardPaymentDialog(
            totalEuros = totalAlpha,
            cashbackAlpha = cashbackAlpha,
            onDismiss = { mostrarPasarelaTarjeta = false },
            onPagoAutorizado = { ultimosCuatro ->
                mostrarPasarelaTarjeta = false
                scope.launch { ejecutarPagoTarjeta(ultimosCuatro) }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            IconButton(onClick = onVolver, enabled = !procesando) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Volver al Marketplace",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "REVISIÓN DE PEDIDO • CHECKOUT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Tu Carrito (${carrito.size})",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (carrito.isNotEmpty() && !procesando) {
                OutlinedButton(
                    onClick = {
                        onVaciarCarrito()
                        mensajeEstado = null
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Vaciar",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        mensajeEstado?.let { (texto, esExito) ->
            val colorBanner = if (esExito) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colorBanner.copy(alpha = 0.12f))
                    .border(1.dp, colorBanner.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = texto,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorBanner
                )
            }
        }

        if (carrito.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingBag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tu carrito está vacío",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Añade piezas desde el Marketplace para revisarlas antes de pagar.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onVolver,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("Ir al Marketplace", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(carrito, key = { it.id }) { pieza ->
                    CartItemRow(
                        pieza = pieza,
                        enabled = !procesando,
                        onEliminar = { onEliminarPieza(pieza) }
                    )
                }
            }

            CartCheckoutCard(
                cantidadPiezas = carrito.size,
                saldoActual = saldo,
                totalAlpha = totalAlpha,
                cashbackAlpha = cashbackAlpha,
                metodoPago = metodoPago,
                procesando = procesando,
                usuarioCargado = usuarioId.isNotBlank(),
                onMetodoPagoChange = {
                    metodoPago = it
                    mensajeEstado = null
                },
                onConfirmarCompra = {
                    if (metodoPago == MetodoPago.CRIPTO_ALPHA) {
                        scope.launch { ejecutarPagoCripto() }
                    } else {
                        mostrarPasarelaTarjeta = true
                    }
                }
            )
        }
    }
}