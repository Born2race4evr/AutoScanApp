package com.example.autoscanapp.ui.components.cart

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.data.PiezaMercado
import com.example.autoscanapp.data.alphaToEur
import com.example.autoscanapp.ui.components.PiezaImagenBox
import com.example.autoscanapp.ui.components.fmt2
import com.example.autoscanapp.ui.components.surfaceCard

@Composable
fun CartItemRow(
    pieza: PiezaMercado,
    enabled: Boolean,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().surfaceCard(14.dp).padding(12.dp)
    ) {
        PiezaImagenBox(pieza, iconSize = 32.dp, modifier = Modifier.size(62.dp).clip(RoundedCornerShape(10.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(pieza.categoria.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(pieza.nombre, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text("${pieza.precio} ALPHA (~${alphaToEur(pieza.precio).fmt2()} €)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
        }
        IconButton(onClick = onEliminar, enabled = enabled) {
            Icon(Icons.Outlined.DeleteOutline, "Quitar del carrito", tint = MaterialTheme.colorScheme.primary)
        }
    }
}