package com.example.autoscanapp.ui.components.market

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.autoscanapp.data.PiezaMercado
import kotlin.math.cos
import kotlin.math.sin

private enum class TipoComponenteAuto {
    ALERON,
    SPLITTER_DIFUSOR,
    RETROVISOR,
    FARO_Y,
    LLANTA,
    FRENO_CCB,
    TORNILLERIA,
    ESCAPE,
    COLECTOR_ADMISION,
    MOTOR_ELECTRICO,
    FILTRO_AIRE,
    RADIADOR,
    VOLANTE,
    ASIENTO_BAQUET,
    DISPLAY_TELEMETRIA,
    TAPA_START_STOP,
    CONSOLA_CENTRAL,
    GENERICO_AUTO
}

private fun detectarTipoComponente(pieza: PiezaMercado): TipoComponenteAuto {
    val t = "${pieza.nombre} ${pieza.categoria}".lowercase()
    return when {
        "alerón" in t || "aleron" in t -> TipoComponenteAuto.ALERON
        "splitter" in t || "difusor" in t -> TipoComponenteAuto.SPLITTER_DIFUSOR
        "retrovisor" in t || "espejo" in t -> TipoComponenteAuto.RETROVISOR
        "faro" in t || "óptica" in t || "optica" in t -> TipoComponenteAuto.FARO_Y
        "disco" in t || "pinza" in t || "freno" in t -> TipoComponenteAuto.FRENO_CCB
        "tornillería" in t || "tornilleria" in t || "tapabujes" in t -> TipoComponenteAuto.TORNILLERIA
        "llanta" in t -> TipoComponenteAuto.LLANTA
        "escape" in t -> TipoComponenteAuto.ESCAPE
        "colector" in t || "admisión" in t || "admision" in t -> TipoComponenteAuto.COLECTOR_ADMISION
        "eléctrico" in t || "electrico" in t || "e-axle" in t -> TipoComponenteAuto.MOTOR_ELECTRICO
        "filtro" in t -> TipoComponenteAuto.FILTRO_AIRE
        "radiador" in t || "intercambiador" in t -> TipoComponenteAuto.RADIADOR
        "volante" in t -> TipoComponenteAuto.VOLANTE
        "asiento" in t || "baquet" in t -> TipoComponenteAuto.ASIENTO_BAQUET
        "display" in t || "pantalla" in t -> TipoComponenteAuto.DISPLAY_TELEMETRIA
        "start/stop" in t || "encendido" in t -> TipoComponenteAuto.TAPA_START_STOP
        "consola" in t -> TipoComponenteAuto.CONSOLA_CENTRAL
        else -> TipoComponenteAuto.GENERICO_AUTO
    }
}

@Composable
fun PiezaVectorIcon(
    pieza: PiezaMercado,
    tint: Color = MaterialTheme.colorScheme.tertiary,
    modifier: Modifier = Modifier.size(44.dp)
) {
    val tipo = detectarTipoComponente(pieza)

    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = size.minDimension * 0.04f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (tipo) {
            TipoComponenteAuto.ALERON -> drawAleron(tint, stroke)
            TipoComponenteAuto.SPLITTER_DIFUSOR -> drawSplitterDifusor(tint, stroke)
            TipoComponenteAuto.RETROVISOR -> drawRetrovisor(tint, stroke)
            TipoComponenteAuto.FARO_Y -> drawFaroY(tint, stroke, thinStroke)
            TipoComponenteAuto.LLANTA -> drawLlanta(tint, stroke, thinStroke)
            TipoComponenteAuto.FRENO_CCB -> drawFrenoCcb(tint, stroke, thinStroke)
            TipoComponenteAuto.TORNILLERIA -> drawTornilleria(tint, stroke, thinStroke)
            TipoComponenteAuto.ESCAPE -> drawEscape(tint, stroke)
            TipoComponenteAuto.COLECTOR_ADMISION -> drawColectorAdmision(tint, stroke, thinStroke)
            TipoComponenteAuto.MOTOR_ELECTRICO -> drawMotorElectrico(tint, stroke, thinStroke)
            TipoComponenteAuto.FILTRO_AIRE -> drawFiltroAire(tint, stroke, thinStroke)
            TipoComponenteAuto.RADIADOR -> drawRadiador(tint, stroke, thinStroke)
            TipoComponenteAuto.VOLANTE -> drawVolante(tint, stroke, thinStroke)
            TipoComponenteAuto.ASIENTO_BAQUET -> drawAsientoBaquet(tint, stroke, thinStroke)
            TipoComponenteAuto.DISPLAY_TELEMETRIA -> drawDisplayTelemetria(tint, stroke, thinStroke)
            TipoComponenteAuto.TAPA_START_STOP -> drawTapaStartStop(tint, stroke, thinStroke)
            TipoComponenteAuto.CONSOLA_CENTRAL -> drawConsolaCentral(tint, stroke, thinStroke)
            TipoComponenteAuto.GENERICO_AUTO -> drawLlanta(tint, stroke, thinStroke)
        }
    }
}

// 1. Alerón trasero activo con endplates y soportes
private fun DrawScope.drawAleron(color: Color, stroke: Stroke) {
    val w = size.width
    val h = size.height
    val wing = Path().apply {
        moveTo(w * 0.1f, h * 0.34f)
        quadraticTo(w * 0.5f, h * 0.24f, w * 0.9f, h * 0.34f)
        lineTo(w * 0.86f, h * 0.44f)
        quadraticTo(w * 0.5f, h * 0.36f, w * 0.14f, h * 0.44f)
        close()
    }
    drawPath(wing, color, style = stroke)
    // Endplates laterales
    drawLine(color, Offset(w * 0.1f, h * 0.25f), Offset(w * 0.12f, h * 0.52f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.9f, h * 0.25f), Offset(w * 0.88f, h * 0.52f), stroke.width, StrokeCap.Round)
    // Soportes centrales
    drawLine(color, Offset(w * 0.35f, h * 0.41f), Offset(w * 0.32f, h * 0.76f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.65f, h * 0.41f), Offset(w * 0.68f, h * 0.76f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.76f, h * 0.76f), stroke.width, StrokeCap.Round)
}

// 2. Splitter / Difusor con canalizadores verticales
private fun DrawScope.drawSplitterDifusor(color: Color, stroke: Stroke) {
    val w = size.width
    val h = size.height
    val base = Path().apply {
        moveTo(w * 0.08f, h * 0.46f)
        lineTo(w * 0.24f, h * 0.32f)
        lineTo(w * 0.76f, h * 0.32f)
        lineTo(w * 0.92f, h * 0.46f)
        lineTo(w * 0.84f, h * 0.62f)
        lineTo(w * 0.16f, h * 0.62f)
        close()
    }
    drawPath(base, color, style = stroke)
    // Aletas extractoras Venturi
    listOf(0.32f, 0.50f, 0.68f).forEach { rx ->
        drawLine(color, Offset(w * rx, h * 0.44f), Offset(w * rx, h * 0.74f), stroke.width, StrokeCap.Round)
    }
}

// 3. Retrovisor aerodinámico de doble brazo
private fun DrawScope.drawRetrovisor(color: Color, stroke: Stroke) {
    val w = size.width
    val h = size.height
    val housing = Path().apply {
        moveTo(w * 0.26f, h * 0.36f)
        quadraticTo(w * 0.55f, h * 0.20f, w * 0.86f, h * 0.32f)
        lineTo(w * 0.80f, h * 0.56f)
        lineTo(w * 0.26f, h * 0.52f)
        close()
    }
    drawPath(housing, color, style = stroke)
    // Doble brazo hacia anclaje puerta
    drawLine(color, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.16f, h * 0.74f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.52f, h * 0.54f), Offset(w * 0.28f, h * 0.76f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.12f, h * 0.76f), Offset(w * 0.34f, h * 0.76f), stroke.width, StrokeCap.Round)
}

// 4. Faro Full LED con firma lumínica en Y
private fun DrawScope.drawFaroY(color: Color, stroke: Stroke, thin: Stroke) {
    val w = size.width
    val h = size.height
    val shell = Path().apply {
        moveTo(w * 0.12f, h * 0.34f)
        lineTo(w * 0.88f, h * 0.24f)
        lineTo(w * 0.74f, h * 0.72f)
        lineTo(w * 0.14f, h * 0.64f)
        close()
    }
    drawPath(shell, color, style = thin)
    // Firma diurna en Y
    drawLine(color, Offset(w * 0.22f, h * 0.40f), Offset(w * 0.46f, h * 0.50f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.22f, h * 0.58f), Offset(w * 0.46f, h * 0.50f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.46f, h * 0.50f), Offset(w * 0.78f, h * 0.40f), stroke.width, StrokeCap.Round)
}

// 5. Llanta forjada multirradio
private fun DrawScope.drawLlanta(color: Color, stroke: Stroke, thin: Stroke) {
    val c = center
    val rOuter = size.minDimension * 0.40f
    val rInner = size.minDimension * 0.31f
    val rHub = size.minDimension * 0.09f

    drawCircle(color, rOuter, c, style = stroke)
    drawCircle(color, rInner, c, style = thin)
    drawCircle(color, rHub, c, style = stroke)

    for (i in 0 until 5) {
        val angle = Math.toRadians((i * 72.0) - 90.0)
        val x1 = c.x + (rHub * cos(angle)).toFloat()
        val y1 = c.y + (rHub * sin(angle)).toFloat()
        val x2 = c.x + (rInner * cos(angle)).toFloat()
        val y2 = c.y + (rInner * sin(angle)).toFloat()
        drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke.width, StrokeCap.Round)
    }
}

// 6. Disco de freno carbo-cerámico perforado + pinza monobloque
private fun DrawScope.drawFrenoCcb(color: Color, stroke: Stroke, thin: Stroke) {
    val c = Offset(size.width * 0.44f, size.height * 0.52f)
    val rDisc = size.minDimension * 0.36f
    val rBell = size.minDimension * 0.15f

    drawCircle(color, rDisc, c, style = stroke)
    drawCircle(color, rBell, c, style = thin)

    // Perforaciones del disco
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0)
        val px = c.x + (rDisc * 0.68f * cos(angle)).toFloat()
        val py = c.y + (rDisc * 0.68f * sin(angle)).toFloat()
        drawCircle(color, size.minDimension * 0.022f, Offset(px, py))
    }

    // Pinza fija lateral
    val caliper = Path().apply {
        moveTo(size.width * 0.68f, size.height * 0.18f)
        quadraticTo(size.width * 0.92f, size.height * 0.38f, size.width * 0.84f, size.height * 0.66f)
        lineTo(size.width * 0.68f, size.height * 0.60f)
        quadraticTo(size.width * 0.74f, size.height * 0.40f, size.width * 0.60f, size.height * 0.24f)
        close()
    }
    drawPath(caliper, color, style = stroke)
}

// 7. Tornillo de titanio
private fun DrawScope.drawTornilleria(color: Color, stroke: Stroke, thin: Stroke) {
    val w = size.width
    val h = size.height
    // Cabeza
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.28f, h * 0.16f),
        size = Size(w * 0.44f, h * 0.20f),
        cornerRadius = CornerRadius(6f, 6f),
        style = stroke
    )
    // Espárrago
    drawRect(
        color = color,
        topLeft = Offset(w * 0.38f, h * 0.36f),
        size = Size(w * 0.24f, h * 0.48f),
        style = stroke
    )
    // Hilos de rosca
    listOf(0.48f, 0.60f, 0.72f).forEach { ry ->
        drawLine(color, Offset(w * 0.38f, h * ry), Offset(w * 0.62f, h * (ry + 0.04f)), thin.width)
    }
}

// 8. Sistema de escape deportivo doble salida
private fun DrawScope.drawEscape(color: Color, stroke: Stroke) {
    val w = size.width
    val h = size.height
    // Silenciador central
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.24f, h * 0.36f),
        size = Size(w * 0.52f, h * 0.28f),
        cornerRadius = CornerRadius(12f, 12f),
        style = stroke
    )
    // Tubos de entrada superiores
    drawLine(color, Offset(w * 0.36f, h * 0.16f), Offset(w * 0.36f, h * 0.36f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.64f, h * 0.16f), Offset(w * 0.64f, h * 0.36f), stroke.width, StrokeCap.Round)
    // Colas dobles inferiores
    drawCircle(color, w * 0.09f, Offset(w * 0.36f, h * 0.76f), style = stroke)
    drawCircle(color, w * 0.09f, Offset(w * 0.64f, h * 0.76f), style = stroke)
    drawLine(color, Offset(w * 0.36f, h * 0.64f), Offset(w * 0.36f, h * 0.67f), stroke.width)
    drawLine(color, Offset(w * 0.64f, h * 0.64f), Offset(w * 0.64f, h * 0.67f), stroke.width)
}

// 9. Colector de admisión V12 con conductos
private fun DrawScope.drawColectorAdmision(color: Color, stroke: Stroke, thin: Stroke) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.14f, h * 0.22f),
        size = Size(w * 0.72f, h * 0.26f),
        cornerRadius = CornerRadius(14f, 14f),
        style = stroke
    )
    listOf(0.24f, 0.37f, 0.50f, 0.63f, 0.76f).forEach { rx ->
        drawLine(color, Offset(w * rx, h * 0.48f), Offset(w * rx, h * 0.78f), thin.width, StrokeCap.Round)
    }
    drawLine(color, Offset(w * 0.18f, h * 0.78f), Offset(w * 0.82f, h * 0.78f), stroke.width, StrokeCap.Round)
}

// 10. Motor eléctrico axial E-Axle
private fun DrawScope.drawMotorElectrico(color: Color, stroke: Stroke, thin: Stroke) {
    val c = center
    val r = size.minDimension * 0.36f
    drawCircle(color, r, c, style = stroke)
    drawCircle(color, r * 0.72f, c, style = thin)
    // Rayo central de alta tensión
    val bolt = Path().apply {
        moveTo(c.x + r * 0.08f, c.y - r * 0.42f)
        lineTo(c.x - r * 0.22f, c.y + r * 0.04f)
        lineTo(c.x + r * 0.02f, c.y + r * 0.04f)
        lineTo(c.x - r * 0.08f, c.y + r * 0.42f)
        lineTo(c.x + r * 0.22f, c.y - r * 0.04f)
        lineTo(c.x - r * 0.02f, c.y - r * 0.04f)
        close()
    }
    drawPath(bolt, color)
}

// 11. Filtro de aire cónico plisado
private fun DrawScope.drawFiltroAire(color: Color, stroke: Stroke, thin: Stroke) {
    val w = size.width
    val h = size.height
    val cone = Path().apply {
        moveTo(w * 0.30f, h * 0.22f)
        lineTo(w * 0.70f, h * 0.22f)
        lineTo(w * 0.80f, h * 0.68f)
        lineTo(w * 0.20f, h * 0.68f)
        close()
    }
    drawPath(cone, color, style = stroke)
    listOf(0.36f, 0.50f, 0.64f).forEach { rx ->
        drawLine(color, Offset(w * rx, h * 0.24f), Offset(w * rx, h * 0.66f), thin.width)
    }
    // Cuello de acople
    drawRect(color, Offset(w * 0.36f, h * 0.68f), Size(w * 0.28f, h * 0.14f), style = stroke)
}

// 12. Radiador / Intercambiador
private fun DrawScope.drawRadiador(color: Color, stroke: Stroke, thin: Stroke) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.16f, h * 0.24f),
        size = Size(w * 0.68f, h * 0.54f),
        cornerRadius = CornerRadius(8f, 8f),
        style = stroke
    )
    listOf(0.36f, 0.48f, 0.60f, 0.70f).forEach { ry ->
        drawLine(color, Offset(w * 0.20f, h * ry), Offset(w * 0.80f, h * ry), thin.width)
    }
    // Tapón superior y manguito inferior
    drawRect(color, Offset(w * 0.24f, h * 0.15f), Size(w * 0.14f, h * 0.09f), style = thin)
    drawRect(color, Offset(w * 0.64f, h * 0.78f), Size(w * 0.14f, h * 0.09f), style = thin)
}

// 13. Volante deportivo de competición con radios y buje
private fun DrawScope.drawVolante(color: Color, stroke: Stroke, thin: Stroke) {
    val c = center
    val r = size.minDimension * 0.38f
    drawCircle(color, r, c, style = stroke)
    drawCircle(color, r * 0.28f, c, style = thin)
    // Radios horizontales e inferior
    drawLine(color, Offset(c.x - r, c.y), Offset(c.x - r * 0.28f, c.y), stroke.width)
    drawLine(color, Offset(c.x + r * 0.28f, c.y), Offset(c.x + r, c.y), stroke.width)
    drawLine(color, Offset(c.x, c.y + r * 0.28f), Offset(c.x, c.y + r), stroke.width)
}

// 14. Asiento baquet deportivo
private fun DrawScope.drawAsientoBaquet(color: Color, stroke: Stroke, thin: Stroke) {
    val w = size.width
    val h = size.height
    val seat = Path().apply {
        moveTo(w * 0.30f, h * 0.16f)
        lineTo(w * 0.50f, h * 0.16f)
        lineTo(w * 0.56f, h * 0.62f)
        lineTo(w * 0.80f, h * 0.66f)
        lineTo(w * 0.78f, h * 0.82f)
        lineTo(w * 0.34f, h * 0.82f)
        lineTo(w * 0.26f, h * 0.34f)
        close()
    }
    drawPath(seat, color, style = stroke)
    // Paso de arnés superior
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.35f, h * 0.26f),
        size = Size(w * 0.10f, h * 0.10f),
        cornerRadius = CornerRadius(4f, 4f),
        style = thin
    )
}

// 15. Display táctil de telemetría
private fun DrawScope.drawDisplayTelemetria(color: Color, stroke: Stroke, thin: Stroke) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.12f, h * 0.26f),
        size = Size(w * 0.76f, h * 0.48f),
        cornerRadius = CornerRadius(10f, 10f),
        style = stroke
    )
    // Curva de telemetría
    val graph = Path().apply {
        moveTo(w * 0.22f, h * 0.58f)
        lineTo(w * 0.38f, h * 0.42f)
        lineTo(w * 0.52f, h * 0.52f)
        lineTo(w * 0.74f, h * 0.36f)
    }
    drawPath(graph, color, style = thin)
}

// 16. Tapa roja tipo aviación Start/Stop
private fun DrawScope.drawTapaStartStop(color: Color, stroke: Stroke, thin: Stroke) {
    val c = center
    val r = size.minDimension * 0.32f
    // Marco abatible superior
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width * 0.24f, size.height * 0.14f),
        size = Size(size.width * 0.52f, size.height * 0.72f),
        cornerRadius = CornerRadius(12f, 12f),
        style = thin
    )
    // Pulsador circular central
    drawCircle(color, r * 0.72f, Offset(c.x, c.y + size.height * 0.06f), style = stroke)
    drawLine(
        color,
        Offset(c.x, c.y - r * 0.25f),
        Offset(c.x, c.y + r * 0.18f),
        stroke.width,
        StrokeCap.Round
    )
}

// 17. Consola central flotante
private fun DrawScope.drawConsolaCentral(color: Color, stroke: Stroke, thin: Stroke) {
    val w = size.width
    val h = size.height
    val bridge = Path().apply {
        moveTo(w * 0.28f, h * 0.16f)
        lineTo(w * 0.72f, h * 0.16f)
        lineTo(w * 0.64f, h * 0.84f)
        lineTo(w * 0.36f, h * 0.84f)
        close()
    }
    drawPath(bridge, color, style = stroke)
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.38f, h * 0.26f),
        size = Size(w * 0.24f, h * 0.26f),
        cornerRadius = CornerRadius(6f, 6f),
        style = thin
    )
    drawCircle(color, w * 0.06f, Offset(w * 0.50f, h * 0.68f), style = thin)
}