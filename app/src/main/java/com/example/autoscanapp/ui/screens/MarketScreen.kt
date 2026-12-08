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
import androidx.compose.material.icons.filled.DirectionsCar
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.autoscanapp.data.NuevaTransaccion
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.data.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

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

    // Estados auxiliares para manejar coincidencias directas y avisos cuando no hay stock o compatibles
    var piezasCoincidentesEscaneo by remember { mutableStateOf<List<PiezaMercado>?>(null) }
    var avisoSinStockEscaneo by remember { mutableStateOf<String?>(null) }

    val categorias = listOf("Todas", "Carrocería", "Llantas", "Motor", "Interior")
    // El scope lanza operaciones como comprar al pulsar botones
    val scope = rememberCoroutineScope()

    // Carga inicial desde Supabase
    LaunchedEffect(Unit) {
        try {
            piezas = SupabaseClient.client
                .from("piezas_mercado")
                .select()
                .decodeList<PiezaMercado>()
        } catch (e: Exception) {
            mensajeError = "Error al conectar: ${e.message}"
        } finally {
            cargando = false
        }
    }

    // Aplica el filtro procedente del escáner: primero palabras clave, luego categoría, y si no hay nada muestra todo con aviso
    LaunchedEffect(piezas, consultaInicial, categoriaInicial) {
        if (piezas.isNotEmpty() && (!consultaInicial.isNullOrBlank() || !categoriaInicial.isNullOrBlank())) {
            val palabrasClave = consultaInicial
                ?.lowercase()
                ?.split(" ", "/", "-", ",", "(", ")")
                ?.map { it.trim() }
                ?.filter {
                    it.length >= 3 && it !in setOf(
                        "con", "para", "del", "las", "los", "una", "uno", "tipo"
                    )
                }
                .orEmpty()

            val coincidenciaDirecta = if (palabrasClave.isNotEmpty()) {
                piezas.filter { pieza ->
                    val texto = "${pieza.nombre} ${pieza.descripcion}".lowercase()
                    palabrasClave.any { palabra -> texto.contains(palabra) }
                }
            } else {
                emptyList()
            }

            if (coincidenciaDirecta.isNotEmpty()) {
                // Hay coincidencias directas por palabras clave: mostramos solo esas piezas
                piezasCoincidentesEscaneo = coincidenciaDirecta
                avisoSinStockEscaneo = null
                categoriaSeleccionada = "Todas"
            } else {
                // Sin coincidencia directa: probamos con la categoría de la pieza escaneada
                piezasCoincidentesEscaneo = null
                val catNormalizada = categorias.firstOrNull {
                    it.equals(categoriaInicial?.trim(), ignoreCase = true)
                }
                val coincidenciaCategoria = if (catNormalizada != null) {
                    piezas.filter { it.categoria.equals(catNormalizada, ignoreCase = true) }
                } else {
                    emptyList()
                }

                if (coincidenciaCategoria.isNotEmpty() && catNormalizada != null) {
                    categoriaSeleccionada = catNormalizada
                    avisoSinStockEscaneo =
                        "No hay stock exacto de \"${consultaInicial ?: categoriaInicial}\". Mostrando categoría $catNormalizada."
                } else {
                    // Ni la pieza ni compatibles en esa categoría: mostramos todo el catálogo con aviso claro
                    categoriaSeleccionada = "Todas"
                    avisoSinStockEscaneo =
                        "No hay piezas ni compatibles para \"${consultaInicial ?: categoriaInicial}\" en el mercado ahora mismo. Mostrando catálogo disponible."
                }
            }
            onConsumirFiltroEscaneo()
        }
    }

    // Lista filtrada (prioriza coincidencias directas del escáner si existen; si no, filtra por categoría)
    val piezasFiltradas = piezasCoincidentesEscaneo ?: if (categoriaSeleccionada == "Todas") {
        piezas
    } else {
        piezas.filter { it.categoria.equals(categoriaSeleccionada, ignoreCase = true) }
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
            items(categorias) { categoria ->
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
                        // Al pulsar, limpia filtros de escaneo, cambia el estado y se filtra la lista automáticamente
                        .clickable {
                            piezasCoincidentesEscaneo = null
                            avisoSinStockEscaneo = null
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

        // Aviso cuando la pieza escaneada no está en stock ni tiene compatibles en el mercado
        if (avisoSinStockEscaneo != null) {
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
                    text = avisoSinStockEscaneo ?: "",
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
                        piezasCoincidentesEscaneo = null
                        avisoSinStockEscaneo = null
                        categoriaSeleccionada = "Todas"
                    }
                )
            }
        }

        // Mensaje de error de saldo insuficiente o fallo de red
        if (mensajeError != null) {
            Text(
                text = mensajeError ?: "",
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
                                        .update({
                                            set("vendida", true)
                                        }) {
                                            filter { eq("id", pieza.id) }
                                        }

                                    // Descontar saldo del usuario en Supabase
                                    SupabaseClient.client
                                        .from("usuarios")
                                        .update({
                                            set("saldo", nuevoSaldo)
                                        }) {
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

@Composable
fun PiezaCard(
    pieza: PiezaMercado,
    onComprarClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Parte superior: Imagen + Datos
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondary),
                    contentAlignment = Alignment.Center
                ) {
                    if (!pieza.imagenUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = pieza.imagenUrl,
                            contentDescription = pieza.nombre,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = pieza.nombre,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pieza.categoria.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = pieza.nombre,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = pieza.descripcion,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${pieza.precio}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "\$ASCP",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 1.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(~${pieza.precio.toInt()} €)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            modifier = Modifier.padding(bottom = 1.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Botón Comprar
            Button(
                enabled = !pieza.vendida,
                onClick = onComprarClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (pieza.vendida) "Vendida" else "Comprar",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}