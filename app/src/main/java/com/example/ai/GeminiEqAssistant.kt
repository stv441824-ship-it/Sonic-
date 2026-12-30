package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.AiEqSuggestion
import com.example.data.EqConstants
import com.example.data.ReverbRoom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val TAG = "GeminiEqAssistant"
private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PLACEHOLDER_KEY = "MY_GEMINI_API_KEY"

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

/**
 * Direct Gemini Developer API client using BuildConfig.GEMINI_API_KEY (Secrets Gradle Plugin).
 * Streams structured JSON for all 31 ISO frequency bands + mastering DSP settings directly
 * without requiring Firebase App Check.
 */
class GeminiEqAssistant {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val systemInstructionText = """
        You are an expert audio mastering engineer. Based on the user's request (e.g., punchy bass, Phonk, home theater, clear vocals, spatial sound), generate a safe and balanced 31-band equalizer preset.

        Rules:
        1. Always return ONLY valid JSON matching the schema below. No extra text or markdown.
        2. The `bands` array must contain exactly 31 numbers representing dB gain from -12.0 to +12.0 for ISO standard frequencies: [20, 25, 31.5, 40, 50, 63, 80, 100, 125, 160, 200, 250, 315, 400, 500, 630, 800, 1000, 1250, 1600, 2000, 2500, 3150, 4000, 5000, 6300, 8000, 10000, 12500, 16000, 20000] Hz.
        3. Keep `preamp_db` slightly negative (e.g., -2.0 to -6.0) if bass bands are heavily boosted, to prevent audio clipping/distortion.
        4. `bass_boost` and `virtualizer` range from 0 to 1000 (Android AudioEffect scale).
    """.trimIndent()

    private fun buildResponseSchema(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject().apply {
                put("preset_name", JSONObject().put("type", "STRING"))
                put("description", JSONObject().put("type", "STRING"))
                put("preamp_db", JSONObject().put("type", "NUMBER"))
                put("limiter_enabled", JSONObject().put("type", "BOOLEAN"))
                put("bass_boost", JSONObject().put("type", "INTEGER"))
                put("virtualizer", JSONObject().put("type", "INTEGER"))
                put("spatial_sound", JSONObject().put("type", "BOOLEAN"))
                put(
                    "reverb_preset",
                    JSONObject().apply {
                        put("type", "STRING")
                        put(
                            "enum",
                            JSONArray(listOf("NONE", "SMALL_ROOM", "MEDIUM_HALL", "LARGE_HALL", "PLATE"))
                        )
                    }
                )
                put(
                    "bands",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("items", JSONObject().put("type", "NUMBER"))
                        put("minItems", 31)
                        put("maxItems", 31)
                    }
                )
            }
        )
        put(
            "required",
            JSONArray(
                listOf(
                    "preset_name",
                    "preamp_db",
                    "limiter_enabled",
                    "bass_boost",
                    "virtualizer",
                    "spatial_sound",
                    "reverb_preset",
                    "bands"
                )
            )
        )
    }

    private fun buildRequestBody(userPrompt: String, thinkingLevel: String): String {
        val root = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstructionText))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", userPrompt))
                        )
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("responseSchema", buildResponseSchema())
                    put("maxOutputTokens", 4096)
                    put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevel))
                }
            )
        }
        return root.toString()
    }

    suspend fun generatePreset(
        userPrompt: String,
        onProgress: (receivedChars: Int) -> Unit = {}
    ): AiEqSuggestion {
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
            throw IllegalStateException(
                "GEMINI_API_KEY is not configured. Add GEMINI_API_KEY in AI Studio Secrets (or GitHub Actions Secrets) and rebuild."
            )
        }

        val rawJson = runWithFallback { model, thinkingLevel ->
            streamGemini(
                apiKey = apiKey,
                model = model,
                thinkingLevel = thinkingLevel,
                userPrompt = userPrompt,
                onProgress = onProgress
            )
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty preset response.")
        }

        return parseSuggestionJson(rawJson)
    }

    private suspend fun streamGemini(
        apiKey: String,
        model: String,
        thinkingLevel: String,
        userPrompt: String,
        onProgress: (Int) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val bodyJson = buildRequestBody(userPrompt, thinkingLevel)
        val request = Request.Builder()
            .url("$BASE_URL/$model:streamGenerateContent?alt=sse")
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call = client.newCall(request)
        currentCoroutineContext()[kotlinx.coroutines.Job]?.invokeOnCompletion {
            if (it is CancellationException) call.cancel()
        }

        call.execute().use { response ->
            if (!response.isSuccessful) {
                val errorText = response.body?.string().orEmpty()
                val parsedMessage = parseApiError(errorText) ?: "HTTP ${response.code}"
                throw GeminiHttpException(response.code, parsedMessage)
            }

            val source = response.body?.source()
                ?: throw IOException("Empty response stream from Gemini API.")

            val buffer = StringBuilder()
            while (!source.exhausted()) {
                currentCoroutineContext().ensureActive()
                val line = source.readUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val payload = line.removePrefix("data:").trim()
                if (payload.isEmpty() || payload == "[DONE]") continue

                val chunkObj = JSONObject(payload)
                val candidates = chunkObj.optJSONArray("candidates") ?: continue
                if (candidates.length() == 0) continue
                val parts = candidates.getJSONObject(0)
                    .optJSONObject("content")
                    ?.optJSONArray("parts") ?: continue

                for (i in 0 until parts.length()) {
                    val part = parts.getJSONObject(i)
                    if (part.optBoolean("thought", false)) continue
                    val delta = part.optString("text", "")
                    if (delta.isNotEmpty()) {
                        buffer.append(delta)
                        onProgress(buffer.length)
                    }
                }
            }
            buffer.toString()
        }
    }

    private fun parseApiError(errorBody: String): String? =
        runCatching {
            JSONObject(errorBody).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun parseSuggestionJson(rawJson: String): AiEqSuggestion {
        val json = JSONObject(rawJson)
        val presetName = json.optString("preset_name", "AI Studio EQ").trim().ifEmpty { "AI Studio EQ" }
        val description = json.optString(
            "description",
            "Balanced 31-band mastering curve tuned to your request."
        ).trim().ifEmpty { "Balanced 31-band mastering curve tuned to your request." }

        val bandsArray = json.getJSONArray("bands")
        val rawBands = (0 until bandsArray.length()).map { idx ->
            bandsArray.optDouble(idx, 0.0).toFloat()
        }
        val bands = EqConstants.normalizeBands(rawBands)

        return AiEqSuggestion(
            presetName = presetName,
            explanation = description,
            bandGainsDb = bands,
            preAmpDb = json.optDouble("preamp_db", -2.0).toFloat()
                .coerceIn(EqConstants.MIN_PREAMP_DB, EqConstants.MAX_PREAMP_DB),
            bassBoost = json.optInt("bass_boost", 0).coerceIn(0, 1000),
            virtualizer = json.optInt("virtualizer", 0).coerceIn(0, 1000),
            spatialSound = json.optBoolean("spatial_sound", false),
            limiterEnabled = json.optBoolean("limiter_enabled", true),
            reverbRoom = ReverbRoom.fromName(json.optString("reverb_preset", "NONE"))
        )
    }

    private suspend fun <T> runWithFallback(
        block: suspend (model: String, thinkingLevel: String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(PRIMARY_MODEL, "LOW") }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GeminiHttpException) {
            if (!e.isTransient) throw e
            Log.w(TAG, "Primary model hit transient HTTP ${e.statusCode}; falling back", e)
        } catch (e: IOException) {
            Log.w(TAG, "Primary model hit network IO error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(FALLBACK_MODEL, "MINIMAL") }
    }

    private class GeminiHttpException(
        val statusCode: Int,
        message: String
    ) : Exception(message) {
        val isTransient: Boolean = statusCode == 429 || statusCode == 503 || statusCode == 504
    }
}
