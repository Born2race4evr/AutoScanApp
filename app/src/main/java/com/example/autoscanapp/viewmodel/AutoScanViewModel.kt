package com.example.autoscanapp.viewmodel

import androidx.lifecycle.ViewModel
import com.example.autoscanapp.models.MarketItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AutoScanViewModel : ViewModel() {

    private val _saldoCripto = MutableStateFlow(0.0)
    // Estado público inmutable que leerá la interfaz (Jetpack Compose) sin poder alterarlo
    val saldoCripto: StateFlow<Double> = _saldoCripto.asStateFlow()

    private val _resultadosEscaneo = MutableStateFlow<List<MarketItem>>(emptyList())
    val resultadosEscaneo: StateFlow<List<MarketItem>> = _resultadosEscaneo.asStateFlow()

    private val _mensajeUi = MutableStateFlow("")
    val mensajeUi: StateFlow<String> = _mensajeUi.asStateFlow()

    fun escanearImagen() {
        _mensajeUi.update { "Analizando telemetría visual..." }

        // Creación de lista inmutable con los resultados detectados
        val piezasDetectadas = listOf(
            MarketItem("1", "Difusor Deportivo Audi A3", "Fibra de carbono, ajuste MQB 8V", 450.0),
            MarketItem("2", "Llantas 18\" Apex Race", "Anclaje 5x112 ET45", 850.0)
        )

        _resultadosEscaneo.update { piezasDetectadas }
        _mensajeUi.update { "Escaneo completado: 2 piezas detectadas." }
    }

    /**
     * Procesa la venta de una pieza: suma el saldo, la retira de la lista
     * y notifica a la UI de forma reactiva.
     */
    fun venderPieza(pieza: MarketItem) {
        _saldoCripto.update { it + pieza.precioCripto }

        // Filtramos la lista eliminando el objeto vendido mediante una expresión lambda
        _resultadosEscaneo.update { actual -> actual.filter { it.id != pieza.id } }
        _mensajeUi.update { "Venta confirmada: +${pieza.precioCripto} \$ASCP" }
    }

    /**
     * Valida el saldo antes de realizar la compra y actualiza los flujos de estado.
     */
    fun comprarPieza(pieza: MarketItem) {
        if (_saldoCripto.value >= pieza.precioCripto) {
            _saldoCripto.update { it - pieza.precioCripto }
            _mensajeUi.update { "Compra procesada: -${pieza.precioCripto} \$ASCP" }
        } else {
            _mensajeUi.update { "Saldo insuficiente para adquirir esta pieza." }
        }
    }

    /**
     * Reinicia el mensaje de estado para limpiar el banner de la pantalla.
     */
    fun limpiarMensaje() {
        _mensajeUi.update { "" }
    }
}