package com.example.autoscanapp.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Transaccion(
    val id: String = "",
    @SerialName("usuario_id") val usuarioId: String = "",
    val concepto: String = "",
    val cantidad: Double = 0.0,
    @SerialName("es_ingreso") val esIngreso: Boolean = false,
    val fecha: String? = null
) {
    // Clasifica el movimiento para filtros e iconos sin requerir columna extra en Supabase
    val tipoMovimiento: String
        get() = when {
            esIngreso -> "INGRESO"
            concepto.startsWith("Compra:", ignoreCase = true) -> "COMPRA"
            else -> "RETIRO"
        }
}

@Serializable
data class NuevaTransaccion(
    @SerialName("usuario_id") val usuarioId: String,
    val concepto: String,
    val cantidad: Double,
    @SerialName("es_ingreso") val esIngreso: Boolean
)