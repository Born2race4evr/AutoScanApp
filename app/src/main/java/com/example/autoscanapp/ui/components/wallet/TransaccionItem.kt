package com.example.autoscanapp.ui.components.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.example.autoscanapp.ui.components.fmt2
import com.example.autoscanapp.ui.components.fmtFecha
import com.example.autoscanapp.ui.components.surfaceCard

@Composable
fun TransaccionItem(
    transaccion: Transaccion,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tipo = transaccion.tipoMovimiento

    // Estilo visual según la categoría del movimiento
    val (colorImporte, icono, signo) = when (tipo) {
        "INGRESO" -> Triple(Color(0xFF16A34A), Icons.Default.ArrowDownward, "+")
        "COMPRA" -> Triple(Color(0xFFD97706), Icons.Outlined.ShoppingBag, "-")
        else -> Triple(MaterialTheme.colorScheme.primary, Icons.Default.ArrowUpward, "-")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .surfaceCard(14.dp)
            .clickable { onClick() } // Abre el popUp de detalle completo
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Icono circular + concepto y fecha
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
                    text = "$tipo · ${transaccion.fecha.fmtFecha()}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Importe formateado
        Text(
            text = "$signo${transaccion.cantidad.fmt2()} ALPHA",
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colorImporte
        )
    }
}