package com.example.autoscanapp.models

data class MarketItem(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val precioCripto: Double,
    val enVentaPorUsuario: Boolean = false
)