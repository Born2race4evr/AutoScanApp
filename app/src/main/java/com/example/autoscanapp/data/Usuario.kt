package com.example.autoscanapp.data

import kotlinx.serialization.Serializable

@Serializable
data class Usuario(
    val id: String = "",
    val nombre: String = "",
    val saldo: Double = 0.0,
    val email: String = "",
    val password: String = "",
    val vehiculo: String = "Sin vehículo registrado"
)

@Serializable
data class NuevoUsuario(
    val nombre: String,
    val email: String,
    val password: String,
    val vehiculo: String,
    val saldo: Double
)