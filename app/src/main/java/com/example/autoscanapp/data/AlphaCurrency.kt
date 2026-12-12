package com.example.autoscanapp.data

import kotlin.math.roundToInt

// Tasa de conversión del token interno: 1 $ALPHA = 0,20 €
const val ALPHA_TO_EUR_RATE = 0.20

// Porcentaje de recompensa en $ALPHA al pagar con dinero real (15 %)
const val CASHBACK_RATIO = 0.15

/** Convierte una cantidad de tokens $ALPHA a su equivalente en euros (€). */
fun alphaToEur(alpha: Double): Double = alpha * ALPHA_TO_EUR_RATE

/** Calcula la recompensa de cashback en $ALPHA redondeada a 2 decimales. */
fun calcularCashbackAlpha(alpha: Double): Double =
    ((alpha * CASHBACK_RATIO) * 100.0).roundToInt() / 100.0