package com.example.autoscanapp.ui.components.profile

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.data.Usuario
import com.example.autoscanapp.ui.components.auth.VehiculoAutocompleteField
import com.example.autoscanapp.ui.components.surfaceCard
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

@Composable
fun ProfileGarajeCard(
    usuario: Usuario,
    onUsuarioActualizado: (Usuario) -> Unit,
    onFeedback: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val accentRed = MaterialTheme.colorScheme.primary
    val innerBoxColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f)

    var editando by remember { mutableStateOf(false) }
    var nombreInput by remember(usuario.nombre) { mutableStateOf(usuario.nombre) }
    var vehiculoInput by remember(usuario.vehiculo) { mutableStateOf(usuario.vehiculo) }
    var guardando by remember { mutableStateOf(false) }

    /** Persiste los cambios de nombre y vehículo en Supabase y actualiza el estado global. */
    fun guardarCambios() {
        val nuevoNombre = nombreInput.trim().ifBlank { usuario.nombre }
        val nuevoVehiculo = vehiculoInput.trim().ifBlank { "Sin vehículo registrado" }

        scope.launch {
            guardando = true
            try {
                SupabaseClient.client
                    .from("usuarios")
                    .update({
                        set("nombre", nuevoNombre)
                        set("vehiculo", nuevoVehiculo)
                    }) {
                        filter { eq("id", usuario.id) }
                    }
                onUsuarioActualizado(usuario.copy(nombre = nuevoNombre, vehiculo = nuevoVehiculo))
                editando = false
                onFeedback("Vehículo y perfil actualizados.", true)
            } catch (e: Exception) {
                onFeedback("Error al guardar: ${e.message}", false)
            } finally {
                guardando = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .surfaceCard(radius = 18.dp)
            .padding(16.dp)
    ) {
        // Cabecera: título y acción CAMBIAR / CANCELAR
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "GARAJE ACTIVO",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
            )

            Text(
                text = if (editando) "CANCELAR" else "CAMBIAR",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentRed,
                modifier = Modifier.clickable {
                    editando = !editando
                    nombreInput = usuario.nombre
                    vehiculoInput = usuario.vehiculo
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!editando) {
            // Vista resumen del vehículo registrado
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .surfaceCard(radius = 12.dp, bg = innerBoxColor)
                    .padding(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 76.dp, height = 54.dp)
                        .surfaceCard(radius = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DirectionsCar,
                        contentDescription = null,
                        tint = accentRed,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = usuario.vehiculo.ifBlank { "Sin vehículo registrado" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Perfil técnico sincronizado",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Sensors,
                            contentDescription = null,
                            tint = accentRed,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "OBD-II Conectado",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentRed
                        )
                    }
                }
            }
        } else {
            // Formulario desplegable de edición
            OutlinedTextField(
                value = nombreInput,
                onValueChange = { nombreInput = it },
                label = { Text("Nombre del conductor") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            VehiculoAutocompleteField(
                value = vehiculoInput,
                onValueChange = { vehiculoInput = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = ::guardarCambios,
                enabled = !guardando,
                colors = ButtonDefaults.buttonColors(containerColor = accentRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                if (guardando) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = "GUARDAR CAMBIOS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}