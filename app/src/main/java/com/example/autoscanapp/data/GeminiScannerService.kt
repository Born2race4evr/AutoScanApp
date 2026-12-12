package com.example.autoscanapp.data

import android.graphics.Bitmap
import android.util.Base64
import com.example.autoscanapp.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream

@Serializable
data class PiezaDetectada(
    val nombre: String,
    val detalle: String,
    val categoria: String,
    val descripcion: String = "Sin descripción detallada disponible.",
    val compatibilidad: String = "Compatibilidad universal o por confirmar."
)

// Lista de modelos con fallback automático ante saturación (503) o indisponibilidad (404)
private val MODELOS_GEMINI = listOf(
    "gemini-3.5-flash-lite",
    "gemini-3.1-flash-lite",
    "gemini-3.7-flash",
    "gemini-3.6-flash",
    "gemini-flash-lite-latest",
    "gemini-3.8-flash"
)

private val PROMPT_ESCANER = """
    Eres un ingeniero y tasador especialista en recambios y componentes de automoción para la app AutoScan.
    Analiza la imagen con precisión técnica e identifica hasta 3 piezas o subconjuntos específicos visibles (nunca digas solo "Llanta", "Faro" o "Paragolpes" a secas).
    Especifica siempre que sea visible: posición (delantera/trasera, izq/der), tipo/diseño, material (aluminio forjado, fibra de carbono, policarbonato, ABS, acero, etc.) y detalles técnicos concretos.

    Responde ÚNICAMENTE con un array JSON válido, sin markdown ni texto adicional:
    [
      {
        "nombre": "Nombre técnico específico (ej: Llanta forjada multirradio delantera, Faro LED matriz con firma diurna)",
        "detalle": "Dato técnico concreto: acabado, diámetro/posición o tipo (máx 45 caracteres)",
        "categoria": "Carrocería | Llantas | Motor | Interior",
        "descripcion": "Explica qué componente exacto es, su función en el vehículo, diseño visible y material probable en 2-3 frases técnicas pero claras.",
        "compatibilidad": "Indica tipo de anclaje, plataforma/modelo si es reconocible o criterios exactos de compatibilidad (ej: buje/tornillería, lado izquierdo/derecho, generación o motorización)."
      }
    ]
    Si no se aprecian piezas de coche con claridad, devuelve [].
""".trimIndent()

object GeminiScannerService {

    private val httpClient = HttpClient(Android)
    private val jsonParser = Json { ignoreUnknownKeys = true }

    /** Analiza una fotografía de vehículo con Gemini Vision y devuelve hasta 3 piezas identificadas. */
    suspend fun analizarImagen(bitmap: Bitmap): List<PiezaDetectada> = withContext(Dispatchers.IO) {
        // 1. Codificar el Bitmap en JPEG Base64
        val imagenBase64 = ByteArrayOutputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        }

        // 2. Construir el cuerpo JSON multimodal para la API de Gemini
        val requestBody = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", PROMPT_ESCANER) })
                        add(buildJsonObject {
                            put("inline_data", buildJsonObject {
                                put("mime_type", "image/jpeg")
                                put("data", imagenBase64)
                            })
                        })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("maxOutputTokens", 2048)
                put("responseMimeType", "application/json")
            })
        }.toString()

        // 3. Intentar con cada modelo de la lista hasta obtener respuesta válida
        val responseBody = MODELOS_GEMINI.firstNotNullOfOrNull { modelo ->
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelo:generateContent?key=${BuildConfig.GEMINI_API_KEY}"
            val response = httpClient.post(url) {
                contentType(ContentType.Application.Json)
                setBody(requestBody)
            }

            when {
                response.status.isSuccess() -> response.bodyAsText()
                response.status.value == 503 || response.status.value == 404 -> null
                else -> throw Exception("Error HTTP ${response.status.value}")
            }
        } ?: throw Exception("Todos los modelos están saturados ahora mismo. Inténtalo en unos segundos.")

        // 4. Extraer y deserializar el JSON de piezas detectadas
        val textoRaw = jsonParser.parseToJsonElement(responseBody)
            .jsonObject["candidates"]
            ?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")
            ?.jsonObject?.get("parts")
            ?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("text")
            ?.jsonPrimitive?.content
            ?: "[]"

        val textoLimpio = textoRaw
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        jsonParser.decodeFromString(textoLimpio)
    }
}