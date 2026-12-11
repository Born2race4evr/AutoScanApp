package com.example.autoscanapp.ui.components.cart

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CardPaymentDialog(
    totalEuros: Double,
    cashbackAlpha: Double,
    onDismiss: () -> Unit,
    onPagoAutorizado: (ultimosCuatroDigitos: String) -> Unit
) {
    var titular by remember { mutableStateOf("") }
    var numeroTarjeta by remember { mutableStateOf("") }
    var caducidad by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var errorValidacion by remember { mutableStateOf<String?>(null) }

    fun validarYConfirmar() {
        val titularLimpio = titular.trim()
        val digitosTarjeta = numeroTarjeta.filter { it.isDigit() }
        val digitosCaducidad = caducidad.filter { it.isDigit() }
        val digitosCvv = cvv.filter { it.isDigit() }

        if (titularLimpio.length < 3) {
            errorValidacion = "Introduce el nombre del titular de la tarjeta."
            return
        }
        if (digitosTarjeta.length != 16) {
            errorValidacion = "El número de tarjeta debe tener 16 dígitos."
            return
        }
        if (digitosCaducidad.length != 4) {
            errorValidacion = "Introduce una fecha de caducidad válida (MM/AA)."
            return
        }

        val mes = digitosCaducidad.substring(0, 2).toIntOrNull() ?: 0
        val anio = digitosCaducidad.substring(2, 4).toIntOrNull() ?: 0
        if (mes !in 1..12) {
            errorValidacion = "El mes de caducidad debe estar entre 01 y 12."
            return
        }
        if (anio < 26 || (anio == 26 && mes < 12)) {
            errorValidacion = "La tarjeta está caducada."
            return
        }
        if (digitosCvv.length != 3) {
            errorValidacion = "El código CVV debe tener 3 dígitos."
            return
        }

        errorValidacion = null
        onPagoAutorizado(digitosTarjeta.takeLast(4))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CreditCard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pasarela de Pago Segura",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Resumen del cargo y recompensa
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Importe a cargar",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = String.format("%.2f €", totalEuros),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Cashback wallet",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "+${String.format("%.2f", cashbackAlpha)} ALPHA",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF16A34A)
                        )
                    }
                }

                OutlinedTextField(
                    value = titular,
                    onValueChange = {
                        titular = it
                        errorValidacion = null
                    },
                    label = { Text("Titular de la tarjeta") },
                    placeholder = { Text("Ej. Julio Peris") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formatearNumeroTarjeta(numeroTarjeta),
                    onValueChange = { input ->
                        val soloDigitos = input.filter { it.isDigit() }.take(16)
                        numeroTarjeta = soloDigitos
                        errorValidacion = null
                    },
                    label = { Text("Número de tarjeta") },
                    placeholder = { Text("0000 0000 0000 0000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = formatearCaducidad(caducidad),
                        onValueChange = { input ->
                            val soloDigitos = input.filter { it.isDigit() }.take(4)
                            caducidad = soloDigitos
                            errorValidacion = null
                        },
                        label = { Text("Caducidad") },
                        placeholder = { Text("MM/AA") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = cvv,
                        onValueChange = { input ->
                            cvv = input.filter { it.isDigit() }.take(3)
                            errorValidacion = null
                        },
                        label = { Text("CVV") },
                        placeholder = { Text("123") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                errorValidacion?.let { msg ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = msg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Transacción cifrada SSL • AutoScan Pay",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = ::validarYConfirmar,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = "Autorizar ${String.format("%.2f", totalEuros)} €",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancelar",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    )
}

private fun formatearNumeroTarjeta(digitos: String): String {
    return digitos.chunked(4).joinToString(" ")
}

private fun formatearCaducidad(digitos: String): String {
    return if (digitos.length <= 2) digitos
    else "${digitos.substring(0, 2)}/${digitos.substring(2)}"
}