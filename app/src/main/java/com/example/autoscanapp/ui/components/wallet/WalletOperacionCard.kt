package com.example.autoscanapp.ui.components.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.data.ALPHA_TO_EUR_RATE
import com.example.autoscanapp.data.alphaToEur
import com.example.autoscanapp.ui.components.fmt2
import com.example.autoscanapp.ui.components.surfaceCard

private val IMPORTES_RAPIDOS = listOf(50, 100, 250, 500)

@Composable
fun WalletOperacionCard(
    saldo: Double,
    procesando: Boolean,
    onOperar: (esIngreso: Boolean, concepto: String, cantidad: Double) -> Unit,
    onValidacionError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var cantidadTexto by remember { mutableStateOf("100") }
    var conceptoTexto by remember { mutableStateOf("") }

    fun lanzar(esIngreso: Boolean) {
        val cantidad = cantidadTexto.trim().replace(",", ".").toDoubleOrNull()
        if (cantidad == null || cantidad <= 0.0) {
            onValidacionError("Introduce una cantidad válida mayor que 0 ALPHA.")
            return
        }
        onOperar(esIngreso, conceptoTexto.trim().ifBlank { if (esIngreso) "Recarga de saldo" else "Retiro a cuenta bancaria" }, cantidad)
        conceptoTexto = ""
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(18.dp))
            .surfaceCard(18.dp)
            .padding(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Saldo disponible", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            Icon(Icons.Outlined.AccountBalanceWallet, "Billetera", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(saldo.fmt2(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text("ALPHA", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(bottom = 4.dp))
        }
        Text("Equivalente aproximado: ~${alphaToEur(saldo).fmt2()} € (1 α = ${ALPHA_TO_EUR_RATE.fmt2()} €)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            IMPORTES_RAPIDOS.forEach { importe ->
                val sel = cantidadTexto.trim() == importe.toString()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.background)
                        .border(1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                        .clickable { cantidadTexto = importe.toString() }
                        .padding(vertical = 6.dp)
                ) {
                    Text("$importe", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = cantidadTexto,
                onValueChange = { cantidadTexto = it },
                label = { Text("ALPHA", fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.38f)
            )
            OutlinedTextField(
                value = conceptoTexto,
                onValueChange = { conceptoTexto = it },
                label = { Text("Concepto (opcional)", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.62f)
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                enabled = !procesando,
                onClick = { lanzar(true) },
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.ArrowDownward, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ingresar", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            }
            OutlinedButton(
                enabled = !procesando,
                onClick = { lanzar(false) },
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.Default.ArrowUpward, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Retirar", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}