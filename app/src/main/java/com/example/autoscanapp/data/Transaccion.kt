package com.example.autoscanapp.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Transaccion(
    val id: String = "",
    @SerialName("usuario_id") val usuarioId: String = "",
    val tipo: String,  // "INGRESO", "RETIRO" o "COMPRA"
    val concepto: String,
    val cantidad: Double,
    @SerialName("created_at") val fecha: String? = null
)

@Serializable
data class NuevaTransaccion(
    @SerialName("usuario_id") val usuarioId: String,
    val tipo: String,
    val concepto: String,
    val cantidad: Double
)