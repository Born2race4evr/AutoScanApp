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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.data.NuevaTransaccion
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.data.Transaccion
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch

@Composable
fun WalletScreen(
    saldo: Double,
    usuarioId: String,
    onSaldoChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    // Estados locales para el historial y operaciones en curso
    var transacciones by remember { mutableStateOf<List<Transaccion>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var mensajeError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    // Función para recargar el historial desde Supabase
    suspend fun cargarTransacciones() {
        try {
            transacciones = SupabaseClient.client
                .from("transacciones")
                .select {
                    if (usuarioId.isNotBlank()) {
                        filter { eq("usuario_id", usuarioId) }
                    }
                    order(column = "fecha", order = Order.DESCENDING)
                }
                .decodeList<Transaccion>()
            mensajeError = null
        } catch (e: Exception) {
            mensajeError = "Error al cargar historial: ${e.message}"
        } finally {
            cargando = false
        }
    }

    // Se ejecuta al abrir la pantalla
    LaunchedEffect(usuarioId) {
        cargarTransacciones()
    }

    // Actualiza el saldo en Supabase y registra la transacción
    fun realizarMovimiento(tipo: String, concepto: String, cantidad: Double) {
        if (usuarioId.isBlank()) {
            mensajeError = "Usuario no cargado todavía."
            return
        }
        val nuevoSaldo = if (tipo == "INGRESO") saldo + cantidad else saldo - cantidad
        if (nuevoSaldo < 0) {
            mensajeError = "Saldo insuficiente para retirar $cantidad \$ASCP."
            return
        }

        scope.launch {
            procesando = true
            mensajeError = null
            try {
                // 1. Actualizar saldo en la tabla usuarios
                SupabaseClient.client
                    .from("usuarios")
                    .update({
                        set("saldo", nuevoSaldo)
                    }) {
                        filter { eq("id", usuarioId) }
                    }

                // 2. Insertar el registro en la tabla transacciones
                SupabaseClient.client
                    .from("transacciones")
                    .insert(
                        NuevaTransaccion(
                            usuarioId = usuarioId,
                            tipo = tipo,
                            concepto = concepto,
                            cantidad = cantidad
                        )
                    )

                // 3. Actualizar el estado global (TopBar + MarketScreen + WalletScreen)
                onSaldoChange(nuevoSaldo)

                // 4. Refrescar la lista de movimientos
                cargarTransacciones()
            } catch (e: Exception) {
                mensajeError = "Error en la operación: ${e.message}"
            } finally {
                procesando = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cabecera
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "BILLETERA DIGITAL",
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
        }

        // Tarjeta principal de saldo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 3.dp, shape = RoundedCornerShape(18.dp))
                .background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp)
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Saldo disponible",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = "Billetera",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = String.format("%.2f", saldo),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "\$ASCP",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Text(
                    text = "Equivalente aproximado: ~${String.format("%.2f", saldo)} €",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Botones de Ingresar y Retirar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        enabled = !procesando,
                        onClick = {
                            realizarMovimiento(
                                tipo = "INGRESO",
                                concepto = "Recarga de saldo",
                                cantidad = 100.0
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+100 \$ASCP",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    OutlinedButton(
                        enabled = !procesando,
                        onClick = {
                            realizarMovimiento(
                                tipo = "RETIRO",
                                concepto = "Retiro a cuenta bancaria",
                                cantidad = 100.0
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "-100 \$ASCP",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Mensaje de error inline si ocurre algún problema
        if (mensajeError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = mensajeError ?: "",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Título del historial
        Text(
            text = "Historial de movimientos",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        // Lista de transacciones
        when {
            cargando -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            transacciones.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Todavía no hay movimientos registrados.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                    )
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(transacciones, key = { it.id }) { transaccion ->
                        TransaccionItem(transaccion = transaccion)
                    }
                }
            }
        }
    }
}

@Composable
fun TransaccionItem(transaccion: Transaccion) {
    val esIngreso = transaccion.tipo.equals("INGRESO", ignoreCase = true)
    val colorImporte = if (esIngreso) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary
    val signo = if (esIngreso) "+" else "-"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp)
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colorImporte.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (esIngreso) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = transaccion.tipo,
                    tint = colorImporte,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = transaccion.concepto,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = transaccion.tipo.uppercase(),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "$signo${String.format("%.2f", transaccion.cantidad)} \$ASCP",
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colorImporte
        )
    }
}