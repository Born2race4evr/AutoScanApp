package com.example.autoscanapp.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PiezaMercado(
    val id: String = "",
    val nombre: String,
    val categoria: String = "PIEZA",
    val descripcion: String = "Repuesto verificado por AutoScan IA...",
    val precio: Double,
    @SerialName("imagen_url") val imagenUrl: String? = null,
    val vendida: Boolean = false
)