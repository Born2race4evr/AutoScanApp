package com.example.autoscanapp.ui.components.cart

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.data.alphaToEur

enum class MetodoPago {
    CRIPTO_ALPHA,
    DINERO_REAL
}

@Composable
fun CartCheckoutCard(
    cantidadPiezas: Int,
    saldoActual: Double,
    totalAlpha: Double,
    cashbackAlpha: Double,
    metodoPago: MetodoPago,
    procesando: Boolean,
    usuarioCargado: Boolean,
    onMetodoPagoChange: (MetodoPago) -> Unit,
    onConfirmarCompra: () -> Unit,
    modifier: Modifier = Modifier
) {
    val esPagoCripto = metodoPago == MetodoPago.CRIPTO_ALPHA
    val totalEuros = alphaToEur(totalAlpha)
    val saldoInsuficiente = esPagoCripto && totalAlpha > saldoActual
    val saldoFinal = if (esPagoCripto) {
        (saldoActual - totalAlpha).coerceAtLeast(0.0)
    } else {
        saldoActual + cashbackAlpha
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = "MÉTODO DE PAGO",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MetodoPagoOption(
                titulo = "Cripto (\$ALPHA)",
                subtitulo = "Descuenta de wallet",
                icon = Icons.Outlined.AccountBalanceWallet,
                seleccionado = esPagoCripto,
                enabled = !procesando,
                onClick = { onMetodoPagoChange(MetodoPago.CRIPTO_ALPHA) },
                modifier = Modifier.weight(1f)
            )
            MetodoPagoOption(
                titulo = "Dinero real (€)",
                subtitulo = "+15% en \$ALPHA",
                icon = Icons.Outlined.CreditCard,
                seleccionado = !esPagoCripto,
                enabled = !procesando,
                onClick = { onMetodoPagoChange(MetodoPago.DINERO_REAL) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Saldo \$ALPHA actual",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )
            Text(
                text = String.format("%.2f ALPHA", saldoActual),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "Total ($cantidadPiezas piezas)",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (esPagoCripto) {
                        String.format("%.2f ALPHA", totalAlpha)
                    } else {
                        String.format("%.2f €", totalEuros)
                    },
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (esPagoCripto) {
                        "(~${String.format("%.2f", totalEuros)} € • Sin gas)"
                    } else {
                        "Recompensa: +${String.format("%.2f", cashbackAlpha)} ALPHA"
                    },
                    fontSize = 11.sp,
                    fontWeight = if (esPagoCripto) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (esPagoCripto) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    } else {
                        Color(0xFF16A34A)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Saldo \$ALPHA tras compra",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Text(
                text = when {
                    saldoInsuficiente -> "Saldo insuficiente"
                    esPagoCripto -> String.format("%.2f ALPHA", saldoFinal)
                    else -> String.format("%.2f ALPHA (+%.2f)", saldoFinal, cashbackAlpha)
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (saldoInsuficiente) MaterialTheme.colorScheme.primary else Color(0xFF16A34A)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            enabled = !procesando && !saldoInsuficiente && usuarioCargado,
            onClick = onConfirmarCompra,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (procesando) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        saldoInsuficiente -> "SALDO \$ALPHA INSUFICIENTE"
                        esPagoCripto -> "PAGAR ${String.format("%.2f", totalAlpha)} ALPHA"
                        else -> "PAGAR ${String.format("%.2f", totalEuros)} € (+${String.format("%.2f", cashbackAlpha)} α)"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun MetodoPagoOption(
    titulo: String,
    subtitulo: String,
    icon: ImageVector,
    seleccionado: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (seleccionado) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    val bgColor = if (seleccionado) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(
                width = if (seleccionado) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = titulo,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitulo,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            maxLines = 1
        )
    }
}