package com.example.autoscanapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.ui.components.market.PiezaVectorIcon
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Formatea cualquier valor decimal a dos decimales (ej: 120.50). */
fun Double.fmt2(): String = String.format("%.2f", this)

/** Convierte una fecha ISO de Supabase a la zona horaria local del dispositivo. */
fun String?.fmtFecha(pattern: String = "dd/MM/yyyy · HH:mm"): String {
    if (isNullOrBlank()) return "Reciente"
    return try {
        OffsetDateTime.parse(this)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern(pattern))
    } catch (_: Exception) {
        take(16).replace("T", " · ")
    }
}

/** Aplica el estilo estándar de tarjeta redondeada con fondo y borde sutil. */
fun Modifier.surfaceCard(
    radius: Dp = 16.dp,
    bg: Color? = null,
    borderAlpha: Float = 0.08f
): Modifier = composed {
    val shape = RoundedCornerShape(radius)
    this
        .clip(shape)
        .background(bg ?: MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = borderAlpha), shape)
}

/** Banner reutilizable para mostrar notificaciones de éxito (verde) o error (rojo). */
@Composable
fun EstadoBanner(
    estado: Pair<String, Boolean>?,
    modifier: Modifier = Modifier
) {
    estado ?: return
    val (texto, esExito) = estado
    val color = if (esExito) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = texto,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

/** Carga la foto real de la pieza o muestra su icono vectorial técnico si falla la URL. */
@Composable
fun PiezaImagenBox(
    pieza: PiezaMercado,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    var falloImagen by remember(pieza.imagenUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.secondary),
        contentAlignment = Alignment.Center
    ) {
        if (!pieza.imagenUrl.isNullOrBlank() && !falloImagen) {
            AsyncImage(
                model = pieza.imagenUrl,
                contentDescription = pieza.nombre,
                contentScale = ContentScale.Crop,
                onError = { falloImagen = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PiezaVectorIcon(
                pieza = pieza,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}