package com.example.autoscanapp.data

import kotlinx.serialization.Serializable

@Serializable
data class Usuario(
    val id: String = "",
    val nombre: String,
    val saldo: Double
)