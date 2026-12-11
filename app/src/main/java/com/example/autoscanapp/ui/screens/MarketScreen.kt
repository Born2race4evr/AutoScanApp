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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.AlphaBlockchainManager
import com.example.autoscanapp.data.NuevaTransaccion
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.ui.components.market.PiezaCard
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

private val CATEGORIAS = listOf("Todas", "Carrocería", "Llantas", "Motor", "Interior")
private val STOPWORDS = setOf("con", "para", "del", "las", "los", "una", "uno", "tipo")

@Composable
fun MarketScreen(
    saldo: Double,
    usuarioId: String,
    onSaldoChange: (Double) -> Unit,
    consultaInicial: String? = null,
    categoriaInicial: String? = null,
    onConsumirFiltroEscaneo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userWallet = remember(usuarioId) {
        AlphaBlockchainManager.getOrCreateUserWallet(context, usuarioId)
    }

    var piezas by remember { mutableStateOf<List<PiezaMercado>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var procesandoCompra by remember { mutableStateOf(false) }
    var mensajeEstado by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var categoriaSeleccionada by remember { mutableStateOf("Todas") }
    var filtroEscaneo by remember { mutableStateOf<List<PiezaMercado>?>(null) }
    var avisoEscaneo by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    fun limpiarFiltrosEscaneo() {
        filtroEscaneo = null
        avisoEscaneo = null
    }

    LaunchedEffect(Unit) {
        try {
            piezas = SupabaseClient.client.from("piezas_mercado").select().decodeList()
        } catch (e: Exception) {
            mensajeEstado = "Error al conectar: ${e.message}" to false
        } finally {
            cargando = false
        }
    }

    LaunchedEffect(piezas, consultaInicial, categoriaInicial) {
        if (piezas.isEmpty() || (consultaInicial.isNullOrBlank() && categoriaInicial.isNullOrBlank())) {
            return@LaunchedEffect
        }

        val ref = consultaInicial ?: categoriaInicial.orEmpty()
        val catMatch = CATEGORIAS.firstOrNull { it.equals(categoriaInicial?.trim(), ignoreCase = true) }

        // 1. Acotamos primero al universo de su categoría (si viene informada y existe)
        val poolCategoria = if (catMatch != null) {
            piezas.filter { it.categoria.equals(catMatch, ignoreCase = true) }
        } else {
            piezas
        }

        // 2. Excluimos palabras genéricas de vehículo/material para no arrastrar otras piezas
        val palabrasIgnoradas = STOPWORDS + setOf(
            "lamborghini", "revuelto", "audi", "carbono", "fibra", "deportivo", "oem", "pieza"
        )
        val palabras = consultaInicial.orEmpty().lowercase()
            .split(" ", "/", "-", ",", "(", ")")
            .map { it.trim() }
            .filter { it.length >= 3 && it !in palabrasIgnoradas }

        val porTextoEnCategoria = if (palabras.isEmpty()) emptyList() else poolCategoria.filter { p ->
            val texto = "${p.nombre} ${p.descripcion}".lowercase()
            palabras.any { it in texto }
        }

        when {
            // Coincidencia exacta del componente dentro de su categoría (ej. Faro dentro de Carrocería)
            porTextoEnCategoria.isNotEmpty() -> {
                filtroEscaneo = porTextoEnCategoria
                categoriaSeleccionada = catMatch ?: "Todas"
                avisoEscaneo = if (porTextoEnCategoria.size == 1) {
                    "Se ha encontrado 1 pieza compatible para \"$ref\"."
                } else {
                    "Se han encontrado ${porTextoEnCategoria.size} piezas compatibles para \"$ref\"."
                }
            }
            // No está ese componente exacto, pero sí hay piezas en su misma categoría
            catMatch != null && poolCategoria.isNotEmpty() -> {
                filtroEscaneo = null
                categoriaSeleccionada = catMatch
                avisoEscaneo = "No hay stock exacto de \"$ref\". Mostrando piezas de $catMatch."
            }
            // No hay piezas ni en la categoría
            else -> {
                filtroEscaneo = null
                categoriaSeleccionada = "Todas"
                avisoEscaneo = "No se han encontrado piezas compatibles para \"$ref\"."
            }
        }
        onConsumirFiltroEscaneo()
    }

    val piezasFiltradas = remember(piezas, filtroEscaneo, categoriaSeleccionada) {
        filtroEscaneo ?: if (categoriaSeleccionada == "Todas") piezas
        else piezas.filter { it.categoria.equals(categoriaSeleccionada, ignoreCase = true) }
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
                text = "CATÁLOGO OFICIAL • PAGO EN \$ALPHA",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Marketplace de Piezas",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Filtros de categorías horizontales
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            items(CATEGORIAS, key = { it }) { categoria ->
                val seleccionada = categoria == categoriaSeleccionada
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (seleccionada) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = 1.dp,
                            color = if (seleccionada) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable {
                            limpiarFiltrosEscaneo()
                            categoriaSeleccionada = categoria
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = categoria,
                        fontSize = 13.sp,
                        fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium,
                        color = if (seleccionada) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }

        if (avisoEscaneo != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = avisoEscaneo.orEmpty(),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Ver todo",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        limpiarFiltrosEscaneo()
                        categoriaSeleccionada = "Todas"
                    }
                )
            }
        }

        // Mensaje de progreso, éxito o error en la compra
        mensajeEstado?.let { (texto, esExito) ->
            val colorBanner = if (esExito) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colorBanner.copy(alpha = 0.12f))
                    .border(
                        width = 1.dp,
                        color = colorBanner.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = texto,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorBanner
                )
            }
        }

        // Lista de piezas
        if (cargando) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 10.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(piezasFiltradas, key = { it.id }) { pieza ->
                    PiezaCard(
                        pieza = pieza,
                        onComprarClick = {
                            if (procesandoCompra) return@PiezaCard

                            if (usuarioId.isBlank()) {
                                mensajeEstado = "Usuario no cargado todavía." to false
                                return@PiezaCard
                            }
                            if (saldo < pieza.precio) {
                                mensajeEstado = "Saldo insuficiente para comprar ${pieza.nombre}." to false
                                return@PiezaCard
                            }

                            scope.launch {
                                procesandoCompra = true
                                mensajeEstado = "Firmando orden gasless de ${pieza.precio} ALPHA..." to true

                                try {
                                    // 1. Firma criptográfica gasless (0 SepoliaETH requeridos)
                                    val txResult = AlphaBlockchainManager.payFromUserToTreasury(
                                        userWallet = userWallet,
                                        amountAlpha = pieza.precio,
                                        piezaId = pieza.id.toString(),
                                        fallbackLocalBalance = saldo
                                    )

                                    val firmaComprobante = txResult.getOrElse { error ->
                                        mensajeEstado = "Pago rechazado: ${error.message}" to false
                                        procesandoCompra = false
                                        return@launch
                                    }

                                    val nuevoSaldo = (saldo - pieza.precio).coerceAtLeast(0.0)

                                    // 2. Marcar pieza como vendida en Supabase
                                    SupabaseClient.client
                                        .from("piezas_mercado")
                                        .update({ set("vendida", true) }) {
                                            filter { eq("id", pieza.id) }
                                        }

                                    // 3. Descontar saldo del usuario en Supabase
                                    SupabaseClient.client
                                        .from("usuarios")
                                        .update({ set("saldo", nuevoSaldo) }) {
                                            filter { eq("id", usuarioId) }
                                        }

                                    // 4. Registrar la compra en el historial con el comprobante firmado
                                    val firmaCorta = "${firmaComprobante.take(8)}...${firmaComprobante.takeLast(4)}"
                                    SupabaseClient.client
                                        .from("transacciones")
                                        .insert(
                                            NuevaTransaccion(
                                                usuarioId = usuarioId,
                                                concepto = "Compra: ${pieza.nombre} ($firmaCorta)",
                                                cantidad = pieza.precio,
                                                esIngreso = false
                                            )
                                        )

                                    // 5. Actualizar estado global y lista en pantalla
                                    onSaldoChange(nuevoSaldo)
                                    piezas = piezas.map {
                                        if (it.id == pieza.id) it.copy(vendida = true) else it
                                    }
                                    mensajeEstado = "¡Compra confirmada! Comprobante: $firmaCorta" to true
                                } catch (e: Exception) {
                                    mensajeEstado = "Error tras el pago: ${e.message}" to false
                                } finally {
                                    procesandoCompra = false
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}