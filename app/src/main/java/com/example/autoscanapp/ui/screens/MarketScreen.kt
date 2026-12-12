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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.ui.components.EstadoBanner
import com.example.autoscanapp.ui.components.market.DetallePiezaMercadoDialog
import com.example.autoscanapp.ui.components.market.PiezaCard
import com.example.autoscanapp.ui.components.surfaceCard
import io.github.jan.supabase.postgrest.from

private val CATEGORIAS = listOf("Todas", "Carrocería", "Llantas", "Motor", "Interior")
private val STOPWORDS = setOf(
    "con", "para", "del", "las", "los", "una", "uno", "tipo",
    "lamborghini", "revuelto", "audi", "carbono", "fibra", "deportivo", "oem", "pieza"
)

@Composable
fun MarketScreen(
    carrito: List<PiezaMercado>,
    onToggleCarrito: (PiezaMercado) -> Unit,
    onIrACarrito: () -> Unit,
    consultaInicial: String? = null,
    categoriaInicial: String? = null,
    onConsumirFiltroEscaneo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var piezas by remember { mutableStateOf<List<PiezaMercado>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var mensajeEstado by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    var categoriaSeleccionada by remember { mutableStateOf("Todas") }
    var filtroEscaneo by remember { mutableStateOf<List<PiezaMercado>?>(null) }
    var avisoEscaneo by remember { mutableStateOf<String?>(null) }
    var piezaDetalleSeleccionada by remember { mutableStateOf<PiezaMercado?>(null) }

    /** Restablece cualquier búsqueda procedente del escáner IA. */
    fun limpiarFiltrosEscaneo() {
        filtroEscaneo = null
        avisoEscaneo = null
    }

    // 1. Carga inicial del catálogo desde Supabase
    LaunchedEffect(Unit) {
        try {
            piezas = SupabaseClient.client.from("piezas_mercado").select().decodeList()
        } catch (e: Exception) {
            mensajeEstado = "Error al conectar: ${e.message}" to false
        } finally {
            cargando = false
        }
    }

    // 2. Filtra automáticamente si el usuario llega desde el escáner con una pieza detectada
    LaunchedEffect(piezas, consultaInicial, categoriaInicial) {
        if (piezas.isEmpty() || (consultaInicial.isNullOrBlank() && categoriaInicial.isNullOrBlank())) {
            return@LaunchedEffect
        }

        val referencia = consultaInicial ?: categoriaInicial.orEmpty()
        val categoriaMatch = CATEGORIAS.firstOrNull {
            it.equals(categoriaInicial?.trim(), ignoreCase = true)
        }

        val piezasEnCategoria = if (categoriaMatch != null) {
            piezas.filter { it.categoria.equals(categoriaMatch, ignoreCase = true) }
        } else {
            piezas
        }

        val palabrasClave = consultaInicial.orEmpty()
            .lowercase()
            .split(" ", "/", "-", ",", "(", ")")
            .map { it.trim() }
            .filter { it.length >= 3 && it !in STOPWORDS }

        val coincidenciasTexto = if (palabrasClave.isEmpty()) {
            emptyList()
        } else {
            piezasEnCategoria.filter { pieza ->
                val textoCompleto = "${pieza.nombre} ${pieza.descripcion}".lowercase()
                palabrasClave.any { palabra -> palabra in textoCompleto }
            }
        }

        when {
            coincidenciasTexto.isNotEmpty() -> {
                filtroEscaneo = coincidenciasTexto
                categoriaSeleccionada = categoriaMatch ?: "Todas"
                avisoEscaneo = if (coincidenciasTexto.size == 1) {
                    "Se ha encontrado 1 pieza compatible para \"$referencia\"."
                } else {
                    "Se han encontrado ${coincidenciasTexto.size} piezas compatibles para \"$referencia\"."
                }
            }
            categoriaMatch != null && piezasEnCategoria.isNotEmpty() -> {
                filtroEscaneo = null
                categoriaSeleccionada = categoriaMatch
                avisoEscaneo = "No hay stock exacto de \"$referencia\". Mostrando piezas de $categoriaMatch."
            }
            else -> {
                filtroEscaneo = null
                categoriaSeleccionada = "Todas"
                avisoEscaneo = "No se han encontrado piezas compatibles para \"$referencia\"."
            }
        }
        onConsumirFiltroEscaneo()
    }

    // Lista final a renderizar según filtro activo
    val piezasFiltradas = remember(piezas, filtroEscaneo, categoriaSeleccionada) {
        filtroEscaneo ?: if (categoriaSeleccionada == "Todas") {
            piezas
        } else {
            piezas.filter { it.categoria.equals(categoriaSeleccionada, ignoreCase = true) }
        }
    }

    val idsEnCarrito = remember(carrito) { carrito.map { it.id }.toSet() }
    val totalCarrito = remember(carrito) { carrito.sumOf { it.precio } }

    // Diálogo modal con la ficha técnica completa de la pieza seleccionada
    piezaDetalleSeleccionada?.let { pieza ->
        DetallePiezaMercadoDialog(
            pieza = pieza,
            enCarrito = pieza.id in idsEnCarrito,
            onToggleCarrito = { onToggleCarrito(pieza) },
            onDismiss = { piezaDetalleSeleccionada = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cabecera del Marketplace + botón de acceso al carrito
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CATÁLOGO OFICIAL • PAGO EN \$ALPHA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Marketplace de Piezas",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Button(
                onClick = onIrACarrito,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingCart,
                    contentDescription = "Ver carrito",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (carrito.isEmpty()) "Carrito (0)" else "Carrito (${carrito.size}) • ${totalCarrito.toInt()} α",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Chips horizontales de categorías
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

        // Aviso contextual cuando se filtra desde el escáner IA
        avisoEscaneo?.let { aviso ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .surfaceCard(radius = 12.dp, borderAlpha = 0.25f)
                    .padding(12.dp)
            ) {
                Text(
                    text = aviso,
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

        EstadoBanner(estado = mensajeEstado, modifier = Modifier.padding(bottom = 10.dp))

        // Listado principal de piezas
        if (cargando) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(piezasFiltradas, key = { it.id }) { pieza ->
                    PiezaCard(
                        pieza = pieza,
                        enCarrito = pieza.id in idsEnCarrito,
                        onVerDetalleClick = { piezaDetalleSeleccionada = pieza },
                        onToggleCarritoClick = { onToggleCarrito(pieza) }
                    )
                }
            }
        }
    }
}