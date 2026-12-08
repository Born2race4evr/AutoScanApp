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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onSaldoChange: (Double) -> Unit, // Avisa a MainActivity de que el saldo cambió
    consultaInicial: String? = null,
    categoriaInicial: String? = null,
    onConsumirFiltroEscaneo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Estados locales para los datos de Supabase y filtros
    var piezas by remember { mutableStateOf<List<PiezaMercado>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var mensajeError by remember { mutableStateOf<String?>(null) }
    var categoriaSeleccionada by remember { mutableStateOf("Todas") }
    var filtroEscaneo by remember { mutableStateOf<List<PiezaMercado>?>(null) }
    var avisoEscaneo by remember { mutableStateOf<String?>(null) }

    // El scope lanza operaciones como comprar al pulsar botones
    val scope = rememberCoroutineScope()

    fun limpiarFiltrosEscaneo() {
        filtroEscaneo = null
        avisoEscaneo = null
    }

    // Carga inicial desde Supabase
    LaunchedEffect(Unit) {
        try {
            piezas = SupabaseClient.client.from("piezas_mercado").select().decodeList()
        } catch (e: Exception) {
            mensajeError = "Error al conectar: ${e.message}"
        } finally {
            cargando = false
        }
    }

    // Aplica el filtro del escáner: primero palabras clave, luego categoría y, si no hay nada, muestra todo con aviso
    LaunchedEffect(piezas, consultaInicial, categoriaInicial) {
        if (piezas.isEmpty() || (consultaInicial.isNullOrBlank() && categoriaInicial.isNullOrBlank())) {
            return@LaunchedEffect
        }

        val palabras = consultaInicial.orEmpty().lowercase()
            .split(" ", "/", "-", ",", "(", ")")
            .map { it.trim() }
            .filter { it.length >= 3 && it !in STOPWORDS }

        val porTexto = if (palabras.isEmpty()) emptyList() else piezas.filter { p ->
            val texto = "${p.nombre} ${p.descripcion}".lowercase()
            palabras.any { it in texto }
        }

        val ref = consultaInicial ?: categoriaInicial.orEmpty()
        val catMatch = CATEGORIAS.firstOrNull { it.equals(categoriaInicial?.trim(), ignoreCase = true) }
        val porCat = if (catMatch == null) emptyList() else piezas.filter {
            it.categoria.equals(catMatch, ignoreCase = true)
        }

        when {
            porTexto.isNotEmpty() -> {
                filtroEscaneo = porTexto
                avisoEscaneo = null
                categoriaSeleccionada = "Todas"
            }
            porCat.isNotEmpty() && catMatch != null -> {
                filtroEscaneo = null
                categoriaSeleccionada = catMatch
                avisoEscaneo = "No hay stock exacto de \"$ref\". Mostrando categoría $catMatch."
            }
            else -> {
                filtroEscaneo = null
                categoriaSeleccionada = "Todas"
                avisoEscaneo = "No hay piezas ni compatibles para \"$ref\" en el mercado ahora mismo. Mostrando catálogo disponible."
            }
        }
        onConsumirFiltroEscaneo()
    }

    // Lista filtrada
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
                text = "CATÁLOGO OFICIAL",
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
                        // Al pulsar, cambia el estado y se filtra la lista automáticamente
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

        // Aviso cuando la pieza escaneada no está ni tiene compatibles en el mercado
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

        // Mensaje de error de saldo insuficiente o fallo de red
        if (mensajeError != null) {
            Text(
                text = mensajeError.orEmpty(),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 10.dp)
            )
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
                            if (usuarioId.isBlank()) {
                                mensajeError = "Usuario no cargado todavía."
                                return@PiezaCard
                            }
                            if (saldo < pieza.precio) {
                                mensajeError = "Saldo insuficiente para comprar ${pieza.nombre}."
                                return@PiezaCard
                            }

                            scope.launch {
                                mensajeError = null
                                try {
                                    val nuevoSaldo = saldo - pieza.precio

                                    // Marcar pieza como vendida en Supabase
                                    SupabaseClient.client
                                        .from("piezas_mercado")
                                        .update({ set("vendida", true) }) {
                                            filter { eq("id", pieza.id) }
                                        }

                                    // Descontar saldo del usuario en Supabase
                                    SupabaseClient.client
                                        .from("usuarios")
                                        .update({ set("saldo", nuevoSaldo) }) {
                                            filter { eq("id", usuarioId) }
                                        }

                                    // Registrar la compra en el historial de transacciones
                                    SupabaseClient.client
                                        .from("transacciones")
                                        .insert(
                                            NuevaTransaccion(
                                                usuarioId = usuarioId,
                                                tipo = "COMPRA",
                                                concepto = "Compra: ${pieza.nombre}",
                                                cantidad = pieza.precio
                                            )
                                        )

                                    // Actualizar estado global y lista en pantalla
                                    onSaldoChange(nuevoSaldo)
                                    piezas = piezas.map {
                                        if (it.id == pieza.id) it.copy(vendida = true) else it
                                    }
                                } catch (e: Exception) {
                                    mensajeError = "No se pudo comprar: ${e.message}"
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}