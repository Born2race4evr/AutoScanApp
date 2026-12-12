package com.example.autoscanapp.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.AlphaBlockchainManager
import com.example.autoscanapp.data.NuevaTransaccion
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.data.alphaToEur
import com.example.autoscanapp.data.calcularCashbackAlpha
import com.example.autoscanapp.ui.components.EstadoBanner
import com.example.autoscanapp.ui.components.cart.CardPaymentDialog
import com.example.autoscanapp.ui.components.cart.CartCheckoutCard
import com.example.autoscanapp.ui.components.cart.CartItemRow
import com.example.autoscanapp.ui.components.cart.MetodoPago
import com.example.autoscanapp.ui.components.fmt2
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()

    // Wallet local del usuario para firmar transacciones gasless en Sepolia
    val userWallet = remember(usuarioId) {
        AlphaBlockchainManager.getOrCreateUserWallet(context, usuarioId)
    }

    var metodoPago by remember { mutableStateOf(MetodoPago.CRIPTO_ALPHA) }
    var mostrarPasarela by remember { mutableStateOf(false) }
    var procesando by remember { mutableStateOf(false) }
    var estado by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    // Cálculos reactivos del importe total y recompensa
    val totalAlpha = remember(carrito) { carrito.sumOf { it.precio } }
    val totalEuros = remember(totalAlpha) { alphaToEur(totalAlpha) }
    val cashbackAlpha = remember(totalAlpha) { calcularCashbackAlpha(totalAlpha) }

    /**
     * Marca las piezas como vendidas en Supabase, guarda los movimientos en el historial
     * y actualiza el saldo final del usuario.
     */
    suspend fun registrarPedidoEnSupabase(
        nuevoSaldo: Double,
        esTarjeta: Boolean,
        referenciaPago: String
    ) {
        for (pieza in carrito) {
            // 1. Marcar pieza como vendida en el catálogo
            SupabaseClient.client.from("piezas_mercado")
                .update({ set("vendida", true) }) {
                    filter { eq("id", pieza.id) }
                }

            // 2. Registrar el movimiento de compra
            val conceptoCompra = if (esTarjeta) {
                "Compra tarjeta ••••$referenciaPago: ${pieza.nombre} (${alphaToEur(pieza.precio).fmt2()} €)"
            } else {
                "Compra: ${pieza.nombre} ($referenciaPago)"
            }
            SupabaseClient.client.from("transacciones").insert(
                NuevaTransaccion(
                    usuarioId = usuarioId,
                    concepto = conceptoCompra,
                    cantidad = pieza.precio,
                    esIngreso = false
                )
            )

            // 3. Si pagó con tarjeta, registrar también el ingreso de cashback en $ALPHA
            if (esTarjeta) {
                SupabaseClient.client.from("transacciones").insert(
                    NuevaTransaccion(
                        usuarioId = usuarioId,
                        concepto = "Cashback compra €: ${pieza.nombre}",
                        cantidad = calcularCashbackAlpha(pieza.precio),
                        esIngreso = true
                    )
                )
            }
        }

        // 4. Actualizar saldo del usuario en la base de datos y notificar a la app
        SupabaseClient.client.from("usuarios")
            .update({ set("saldo", nuevoSaldo) }) {
                filter { eq("id", usuarioId) }
            }

        val idsComprados = carrito.map { it.id.toString() }.toSet()
        onCompraCompletada(nuevoSaldo, idsComprados)
    }

    /** Ejecuta el cobro en cripto ($ALPHA) o tras aprobar la pasarela de tarjeta (€). */
    suspend fun procesarPago(ultimosCuatroTarjeta: String? = null) {
        procesando = true
        try {
            if (ultimosCuatroTarjeta == null) {
                // Flujo 1: Pago gasless con $ALPHA
                estado = "Firmando orden gasless por ${totalAlpha.fmt2()} ALPHA..." to true

                val idsConcatenados = carrito.joinToString(",") { it.id.toString() }
                val firma = AlphaBlockchainManager.payFromUserToTreasury(
                    userWallet = userWallet,
                    amountAlpha = totalAlpha,
                    piezaId = idsConcatenados,
                    fallbackLocalBalance = saldo
                ).getOrElse { error ->
                    estado = "Pago rechazado: ${error.message}" to false
                    return
                }

                val firmaCorta = "${firma.take(8)}...${firma.takeLast(4)}"
                val nuevoSaldo = (saldo - totalAlpha).coerceAtLeast(0.0)

                registrarPedidoEnSupabase(nuevoSaldo, esTarjeta = false, referenciaPago = firmaCorta)
                estado = "¡Compra en \$ALPHA confirmada! ($firmaCorta)" to true
            } else {
                // Flujo 2: Pago con dinero real (€) + acreditación de cashback
                estado = "Autorizando tarjeta •••• $ultimosCuatroTarjeta (${totalEuros.fmt2()} €)..." to true
                val nuevoSaldo = saldo + cashbackAlpha

                registrarPedidoEnSupabase(nuevoSaldo, esTarjeta = true, referenciaPago = ultimosCuatroTarjeta)
                estado = "¡Pago aprobado (•••• $ultimosCuatroTarjeta)! Recibiste +${cashbackAlpha.fmt2()} ALPHA" to true
            }
        } catch (e: Exception) {
            estado = "Error al procesar el pedido: ${e.message}" to false
        } finally {
            procesando = false
        }
    }

    // Diálogo modal de pasarela bancaria cuando se elige pagar con dinero real
    if (mostrarPasarela) {
        CardPaymentDialog(
            totalEuros = totalEuros,
            cashbackAlpha = cashbackAlpha,
            onDismiss = { mostrarPasarela = false },
            onPagoAutorizado = { ultimosCuatro ->
                mostrarPasarela = false
                scope.launch { procesarPago(ultimosCuatro) }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cabecera de navegación y botón para vaciar carrito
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
                        estado = null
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

        // Banner de estado de la operación
        EstadoBanner(estado = estado, modifier = Modifier.padding(bottom = 12.dp))

        if (carrito.isEmpty()) {
            // Vista cuando el carrito está vacío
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
            // Lista de piezas seleccionadas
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

            // Tarjeta inferior con selector de método de pago y confirmación
            CartCheckoutCard(
                cantidadPiezas = carrito.size,
                saldoActual = saldo,
                totalAlpha = totalAlpha,
                cashbackAlpha = cashbackAlpha,
                metodoPago = metodoPago,
                procesando = procesando,
                usuarioCargado = usuarioId.isNotBlank(),
                onMetodoPagoChange = { nuevoMetodo ->
                    metodoPago = nuevoMetodo
                    estado = null
                },
                onConfirmarCompra = {
                    if (metodoPago == MetodoPago.CRIPTO_ALPHA) {
                        scope.launch { procesarPago() }
                    } else {
                        mostrarPasarela = true
                    }
                }
            )
        }
    }
}