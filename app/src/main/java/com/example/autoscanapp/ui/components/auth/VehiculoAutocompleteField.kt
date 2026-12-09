package com.example.autoscanapp.ui.components.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private val MODELOS_VEHICULOS = listOf(
    "Audi A1 Sportback",
    "Audi A3 8P",
    "Audi A3 Sportback (8V)",
    "Audi A3 8Y",
    "Audi S3 / RS3",
    "Audi A4 B8 / B9",
    "Audi A5 Coupé / Sportback",
    "Audi TT Mk2 / Mk3",
    "BMW Serie 1 (F20 / F40)",
    "BMW Serie 3 (E46 / E90 / F30 / G20)",
    "BMW M2 / M3 / M4",
    "Cupra León",
    "Cupra Formentor",
    "Ford Fiesta ST",
    "Ford Focus ST / RS",
    "Ford Mustang GT",
    "Honda Civic Type R (FK8 / FL5)",
    "Hyundai i20 N",
    "Hyundai i30 N",
    "Mazda MX-5 Miata (ND)",
    "Mercedes-Benz Clase A (W176 / W177)",
    "Mercedes-AMG A35 / A45",
    "MINI Cooper S / JCW",
    "Nissan 350Z / 370Z",
    "Nissan GT-R R35",
    "Peugeot 208 GTI",
    "Peugeot 308 GTI",
    "Porsche 911 (991 / 992)",
    "Porsche 718 Cayman / Boxster",
    "Renault Clio RS",
    "Renault Mégane RS",
    "SEAT Ibiza FR / Cupra",
    "SEAT León FR / Cupra (5F)",
    "Subaru Impreza WRX STI",
    "Toyota GR Yaris",
    "Toyota GR86 / GT86",
    "Toyota Supra (A90)",
    "Volkswagen Polo GTI",
    "Volkswagen Golf GTI (Mk6 / Mk7 / Mk8)",
    "Volkswagen Golf R (Mk7 / Mk8)",
    "Volkswagen Scirocco R"
)

@Composable
fun VehiculoAutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tieneFoco by remember { mutableStateOf(false) }
    var anchoCampoPx by remember { mutableIntStateOf(0) }
    var altoCampoPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    val sugerencias = remember(value) {
        val consulta = value.trim()
        if (consulta.isEmpty()) {
            emptyList()
        } else {
            MODELOS_VEHICULOS
                .filter {
                    it.contains(consulta, ignoreCase = true) &&
                            !it.equals(consulta, ignoreCase = true)
                }
                .take(5)
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                tieneFoco = true
            },
            label = { Text("Tu vehículo (ej: Audi A3 8V)") },
            supportingText = {
                Text(
                    text = "Elige una sugerencia o escribe tu modelo libremente",
                    fontSize = 11.sp
                )
            },
            singleLine = true,
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.DirectionsCar, contentDescription = null)
            },
            trailingIcon = {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = "Limpiar vehículo",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged {
                    anchoCampoPx = it.width
                    altoCampoPx = it.height
                }
                .onFocusChanged { tieneFoco = it.isFocused }
        )

        if (tieneFoco && sugerencias.isNotEmpty() && anchoCampoPx > 0) {
            val anchoDp = with(density) { anchoCampoPx.toDp() }
            val offsetY = altoCampoPx - with(density) { 14.dp.roundToPx() }

            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, offsetY),
                onDismissRequest = { tieneFoco = false },
                properties = PopupProperties(focusable = false)
            ) {
                Column(
                    modifier = Modifier
                        .width(anchoDp)
                        .shadow(elevation = 8.dp, shape = RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    sugerencias.forEachIndexed { index, modelo ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onValueChange(modelo)
                                    tieneFoco = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = modelo,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (index < sugerencias.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                            )
                        }
                    }
                }
            }
        }
    }
}