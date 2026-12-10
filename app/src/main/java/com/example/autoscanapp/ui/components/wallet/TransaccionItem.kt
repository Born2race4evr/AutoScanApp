package com.example.autoscanapp.ui.components.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.data.Transaccion
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Formatea el timestamptz de Supabase (ej: 2026-12-09T19:15:00+00:00) a fecha legible
private fun formatearFecha(fechaIso: String?): String {
    if (fechaIso.isNullOrBlank()) return "Reciente"
    return try {
        val fechaLocal = OffsetDateTime.parse(fechaIso)
            .atZoneSameInstant(ZoneId.systemDefault())
        fechaLocal.format(DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm"))
    } catch (_: Exception) {
        fechaIso.take(16).replace("T", " · ")
    }
}

@Composable
fun TransaccionItem(
    transaccion: Transaccion,
    modifier: Modifier = Modifier
) {
    val tipo = transaccion.tipoMovimiento
    val esIngreso = tipo == "INGRESO"
    val esCompra = tipo == "COMPRA"

    // Diferenciación visual según tipo de movimiento
    val colorImporte = when {
        esIngreso -> Color(0xFF16A34A)
        esCompra -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.primary
    }
    val icono = when {
        esIngreso -> Icons.Default.ArrowDownward
        esCompra -> Icons.Outlined.ShoppingBag
        else -> Icons.Default.ArrowUpward
    }
    val signo = if (esIngreso) "+" else "-"

    Row(
        modifier = modifier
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
                    imageVector = icono,
                    contentDescription = tipo,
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
                    text = "$tipo · ${formatearFecha(transaccion.fecha)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "$signo${String.format("%.2f", transaccion.cantidad)} ALPHA",
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colorImporte
        )
    }
}