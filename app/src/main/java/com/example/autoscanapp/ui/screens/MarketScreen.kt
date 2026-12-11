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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.ui.components.market.PiezaCard
import io.github.jan.supabase.postgrest.from

private val CATEGORIAS = listOf("Todas", "Carrocería", "Llantas", "Motor", "Interior")
private val STOPWORDS = setOf("con", "para", "del", "las", "los", "una", "uno", "tipo")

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

        val poolCategoria = if (catMatch != null) {
            piezas.filter { it.categoria.equals(catMatch, ignoreCase = true) }
        } else {
            piezas
        }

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
            porTextoEnCategoria.isNotEmpty() -> {
                filtroEscaneo = porTextoEnCategoria
                categoriaSeleccionada = catMatch ?: "Todas"
                avisoEscaneo = if (porTextoEnCategoria.size == 1) {
                    "Se ha encontrado 1 pieza compatible para \"$ref\"."
                } else {
                    "Se han encontrado ${porTextoEnCategoria.size} piezas compatibles para \"$ref\"."
                }
            }
            catMatch != null && poolCategoria.isNotEmpty() -> {
                filtroEscaneo = null
                categoriaSeleccionada = catMatch
                avisoEscaneo = "No hay stock exacto de \"$ref\". Mostrando piezas de $catMatch."
            }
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

    val idsEnCarrito = remember(carrito) { carrito.map { it.id }.toSet() }
    val totalCarrito = remember(carrito) { carrito.sumOf { it.precio } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cabecera con acceso directo al carrito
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
                    start = 4.dp,
                    end = 4.dp,
                    top = 6.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(piezasFiltradas, key = { it.id }) { pieza ->
                    PiezaCard(
                        pieza = pieza,
                        enCarrito = pieza.id in idsEnCarrito,
                        onToggleCarritoClick = { onToggleCarrito(pieza) }
                    )
                }
            }
        }
    }
}