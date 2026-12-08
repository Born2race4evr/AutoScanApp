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

object GeminiScannerService {

    // Reutilizo el cliente HTTP de Ktor 3 (cero conflictos con Supabase)
    private val httpClient = HttpClient(Android)
    private val jsonParser = Json { ignoreUnknownKeys = true }

    suspend fun analizarImagen(bitmap: Bitmap): List<PiezaDetectada> = withContext(Dispatchers.IO) {
        // Comprimo el Bitmap a JPEG y lo pasamos a Base64 para enviarlo en el JSON
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        val imagenBase64 = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)

        val prompt = """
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

        // Contruyo el JSON que espera la API de Gemini
        val requestBody = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", prompt) })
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

        // Lista de modelos de gemini que podemos probar en paralelo
        val modelos = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-3.7-flash",
            "gemini-3.6-flash",
            "gemini-flash-lite-latest",
            "gemini-3.8-flash"
        )

        var responseBody = ""
        var exito = false

        for (modelo in modelos) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelo:generateContent?key=${BuildConfig.GEMINI_API_KEY}"
            val response = httpClient.post(url) {
                contentType(ContentType.Application.Json)
                setBody(requestBody)
            }
            responseBody = response.bodyAsText()

            if (response.status.isSuccess()) {
                exito = true
                break
            } else if (response.status.value == 503 || response.status.value == 404) {
                // Si este modelo está saturado o no disponible, probamos el siguiente
                continue
            } else {
                throw Exception("Error HTTP ${response.status.value}")
            }
        }

        if (!exito) {
            throw Exception("Todos los modelos están saturados ahora mismo. Inténtalo en unos segundos.")
        }

        // Extraigo el texto generado de candidates[0].content.parts[0].text
        val root = jsonParser.parseToJsonElement(responseBody).jsonObject
        val textoRaw = root["candidates"]
            ?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")
            ?.jsonObject?.get("parts")
            ?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("text")
            ?.jsonPrimitive?.content
            ?: "[]"

        val textoLimpio = textoRaw
            .replace("```json", "")
            .replace("```", "")
            .trim()

        // Convierto el JSON limpio a la lista de PiezaDetectada
        jsonParser.decodeFromString<List<PiezaDetectada>>(textoLimpio)
    }
}