package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiEngineerRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

sealed class LocalVoiceIntent {
    data object LapPass : LocalVoiceIntent()
    data object SelfCrash : LocalVoiceIntent()
    data class RivalCrash(val rivalName: String) : LocalVoiceIntent()
    data object BatteryStatus : LocalVoiceIntent()
    data object PaceStatus : LocalVoiceIntent()
    data class SetupDiagnostic(val symptom: String, val advice: String) : LocalVoiceIntent()
    data class FreeTalk(val transcript: String) : LocalVoiceIntent()
}

class AiEngineerRepository {

    private fun createModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val engineerPrimary by lazy {
        createModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemPrompt = "Eres el ingeniero de pista cercano de Metropolitano MX (motos RC Losi Promoto MX/SM y RC Rally). Responde en español natural y directo en máximo 1 o 2 frases cortas, listas para leerse por radio."
        )
    }

    private val engineerFallback by lazy {
        createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemPrompt = "Eres el ingeniero de pista cercano de Metropolitano MX (motos RC Losi Promoto MX/SM y RC Rally). Responde en español natural y directo en máximo 1 o 2 frases cortas, listas para leerse por radio."
        )
    }

    private val jefaPrimary by lazy {
        createModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemPrompt = "Eres la Jefa de Equipo de Metropolitano MX. Analizas telemetría de vueltas, setups Promoto MX/SM y RC Rally, desgaste de baterías LiPo y fotos de neumáticos. Da recomendaciones precisas, concretas y accionables en español."
        )
    }

    private val jefaFallback by lazy {
        createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemPrompt = "Eres la Jefa de Equipo de Metropolitano MX. Analizas telemetría de vueltas, setups Promoto MX/SM y RC Rally, desgaste de baterías LiPo y fotos de neumáticos. Da recomendaciones precisas, concretas y accionables en español."
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * 0 ms instant local command & mechanical diagnostic parser.
     */
    fun parseLocalVoiceCommand(rawTranscript: String, isRally: Boolean): LocalVoiceIntent {
        val text = rawTranscript.trim().lowercase()

        // 1. Lap crossing
        if (Regex("\\b(paso|meta|vuelta|giro)\\b").containsMatchIn(text) && !text.contains("cómo")) {
            return LocalVoiceIntent.LapPass
        }

        // 2. Rival crash vs own crash
        val crashRegex = Regex("(ca[ií]da|vuelco|salida de pista)\\s+([a-záéíóúñ0-9]+)")
        val rivalMatch = crashRegex.find(text)
        if (rivalMatch != null) {
            val target = rivalMatch.groupValues[2]
            if (target !in listOf("mía", "propia", "en", "por", "de")) {
                return LocalVoiceIntent.RivalCrash(target.uppercase())
            }
        }
        if (text.contains("caída") || text.contains("caida") || text.contains("me caí") ||
            text.contains("vuelco") || text.contains("salida de pista")
        ) {
            return LocalVoiceIntent.SelfCrash
        }

        // 3. Battery status
        if (text.contains("batería") || text.contains("bateria") || text.contains("lipo")) {
            return LocalVoiceIntent.BatteryStatus
        }

        // 4. Pace / session check
        if (text.contains("cómo voy") || text.contains("como voy") ||
            text.contains("analiza la tanda") || text.contains("ritmo") || text.contains("tiempos")
        ) {
            return LocalVoiceIntent.PaceStatus
        }

        // 5. Mechanical diagnostic (only on real symptoms)
        val diagAdvice = matchMechanicalSymptom(text, isRally)
        if (diagAdvice != null) {
            return LocalVoiceIntent.SetupDiagnostic(text, diagAdvice)
        }

        return LocalVoiceIntent.FreeTalk(rawTranscript)
    }

    private fun matchMechanicalSymptom(text: String, isRally: Boolean): String? {
        return when {
            text.contains("rebota") ->
                if (isRally) "Si rebota en baches, sube 50 cSt la densidad de aceite en amortiguadores y abre un punto el rebote."
                else "Si rebota en dubbies, sube 5wt el aceite de amortiguador trasero y revisa que el muelle no esté demasiado precargado."
            text.contains("se va de delante") || text.contains("subvira") ->
                if (isRally) "Si se va de delante, baja a 5000 cSt el diferencial delantero y da 0.5 grados más de camber negativo."
                else "Si se va de delante al entrar, sube 2mm la horquilla en las tijas para cargar más peso en el neumático delantero."
            text.contains("nerviosa") || text.contains("inestable") ->
                if (isRally) "Para calmar la trasera, sube a 2.5° el toe-in trasero y endurece ligeramente el diferencial central."
                else "Si la notas nerviosa, sube un punto la velocidad del giroscopio trasero o alarga 1mm los lean bars."
            text.contains("hace tope") || text.contains("tope") ->
                "Si hace tope en recepciones, sube 5wt el aceite de horquilla y aumenta 2mm la precarga de muelle."
            text.contains("no gira") ->
                if (isRally) "Para mejorar el giro en entrada, abre 1° de toe-out delantero y ablanda el diferencial delantero."
                else "Si le cuesta tumbar y no gira, recorta 1.5mm los lean bars y baja ligeramente la velocidad del giroscopio."
            text.contains("lean bar") ->
                "Ajuste rápido de Lean Bars: acorta 1–2 mm para mayor inclinación en curvas cerradas o alarga para frenar deslizamientos."
            text.contains("giroscopio") || text.contains("gyro") ->
                "En Promoto, subir el giroscopio da estabilidad en recta y dubbies; bajarlo agiliza el cambio de dirección en horquillas."
            else -> null
        }
    }

    suspend fun askConversationalEngineer(
        transcript: String,
        pilotContext: String,
        isDemoMode: Boolean
    ): Result<String> {
        if (isDemoMode) {
            return Result.success(
                "Modo Demo activo: recibido \"$transcript\". Concéntrate en trazar limpio la horquilla de meta y mantener el ritmo."
            )
        }
        return try {
            val prompt = "Contexto piloto: $pilotContext\nMensaje del piloto por radio: $transcript"
            val reply = runWithFallback(engineerPrimary, engineerFallback) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    if (!chunk.text.isNullOrEmpty()) sb.append(chunk.text)
                }
                sb.toString().trim()
            }
            if (reply.isBlank()) Result.failure(IllegalStateException("Respuesta vacía"))
            else Result.success(reply)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Engineer AI error", e)
            Result.failure(e)
        }
    }

    suspend fun fetchTrackWeather(
        latitude: Double?,
        longitude: Double?,
        circuitName: String,
        isDemoMode: Boolean
    ): Result<String> {
        if (isDemoMode) {
            return Result.success(
                "Clima Demo ($circuitName): 23°C despejado, humedad 42%, viento suave 8 km/h. Agarre óptimo en arcilla seca; recomendable Setup Seco."
            )
        }
        return try {
            val locText = if (latitude != null && longitude != null) {
                "coordenadas GPS lat=$latitude, lon=$longitude"
            } else {
                "circuito $circuitName (Madrid / Metropolitano MX)"
            }
            val prompt = "Evalúa condiciones típicas y recomendaciones de pista/neumáticos/aceite RC para $locText en esta época del año ($circuitName). Responde en 3 líneas claras: temperatura/terreno estimado, adherencia esperada y ajuste de setup recomendado."
            val reply = runWithFallback(jefaPrimary, jefaFallback) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    if (!chunk.text.isNullOrEmpty()) sb.append(chunk.text)
                }
                sb.toString().trim()
            }
            if (reply.isBlank()) Result.failure(IllegalStateException("Sin respuesta meteorológica"))
            else Result.success(reply)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Weather AI error", e)
            Result.failure(e)
        }
    }

    suspend fun askJefaDeEquipo(
        query: String,
        fullPilotContext: String,
        tireBitmap: Bitmap? = null,
        isDemoMode: Boolean
    ): Result<String> {
        if (isDemoMode) {
            return Result.success(
                "Aviso Modo Demo (sin consumo de cuota ni Gemini): Análisis local — Tu mejor ritmo está en el tramo central. Revisa que la LiPo no pase de la vuelta 9 sin recambio y verifica que la corona de tacos no tenga desgaste redondeado."
            )
        }
        return try {
            val reply = runWithFallback(jefaPrimary, jefaFallback) { model ->
                val promptContent = content {
                    text("Contexto completo del piloto y garaje:\n$fullPilotContext\n\nConsulta a la Jefa de Equipo:\n$query")
                    if (tireBitmap != null) {
                        image(tireBitmap)
                    }
                }
                val sb = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    if (!chunk.text.isNullOrEmpty()) sb.append(chunk.text)
                }
                sb.toString().trim()
            }
            if (reply.isBlank()) Result.failure(IllegalStateException("La Jefa no devolvió texto."))
            else Result.success(reply)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Jefa AI error", e)
            Result.failure(e)
        }
    }
}
