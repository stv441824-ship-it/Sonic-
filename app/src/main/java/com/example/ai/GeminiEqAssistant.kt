package com.example.ai

import android.util.Log
import com.example.data.AiEqSuggestion
import com.example.data.EqConstants
import com.example.data.ReverbRoom
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject

private const val TAG = "GeminiEqAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Gemini AI Auto-EQ Engine backed by Firebase AI Logic.
 * Uses the exact user-specified mastering engineer system instruction and strict JSON schema:
 * preset_name, description, preamp_db, limiter_enabled, bass_boost, virtualizer,
 * spatial_sound, reverb_preset, and bands (31 ISO third-octave gains).
 */
class GeminiEqAssistant {

    private val eqSchema = Schema.obj(
        properties = mapOf(
            "preset_name" to Schema.string(
                description = "Concise preset name (e.g., 'Phonk Deep Punch')"
            ),
            "description" to Schema.string(
                description = "Short acoustic engineering description of the sound profile"
            ),
            "preamp_db" to Schema.double(
                description = "Pre-amp gain in dB (-12.0 to +12.0). Keep slightly negative (-2.0 to -6.0) when boosting bass heavily to prevent clipping."
            ),
            "limiter_enabled" to Schema.boolean(
                description = "Whether the master brick-wall limiter should be enabled"
            ),
            "bass_boost" to Schema.integer(
                description = "Android AudioEffect BassBoost strength from 0 to 1000"
            ),
            "virtualizer" to Schema.integer(
                description = "Android AudioEffect Virtualizer strength from 0 to 1000"
            ),
            "spatial_sound" to Schema.boolean(
                description = "Whether 3D spatial sound / stereo widening should be enabled"
            ),
            "reverb_preset" to Schema.enumeration(
                values = listOf("NONE", "SMALL_ROOM", "MEDIUM_HALL", "LARGE_HALL", "PLATE"),
                description = "Android PresetReverb acoustic room preset"
            ),
            "bands" to Schema.array(
                items = Schema.double(description = "dB gain from -12.0 to +12.0"),
                description = "EXACTLY 31 numbers representing dB gain from -12.0 to +12.0 for ISO standard frequencies: [20, 25, 31.5, 40, 50, 63, 80, 100, 125, 160, 200, 250, 315, 400, 500, 630, 800, 1000, 1250, 1600, 2000, 2500, 3150, 4000, 5000, 6300, 8000, 10000, 12500, 16000, 20000] Hz."
            )
        ),
        optionalProperties = listOf("description")
    )

    private val systemPrompt = content {
        text(
            """
            You are an expert audio mastering engineer. Based on the user's request (e.g., punchy bass, Phonk, home theater, clear vocals, spatial sound), generate a safe and balanced 31-band equalizer preset.

            Rules:
            1. Always return ONLY valid JSON matching the schema below. No extra text or markdown.
            2. The `bands` array must contain exactly 31 numbers representing dB gain from -12.0 to +12.0 for ISO standard frequencies: [20, 25, 31.5, 40, 50, 63, 80, 100, 125, 160, 200, 250, 315, 400, 500, 630, 800, 1000, 1250, 1600, 2000, 2500, 3150, 4000, 5000, 6300, 8000, 10000, 12500, 16000, 20000] Hz.
            3. Keep `preamp_db` slightly negative (e.g., -2.0 to -6.0) if bass bands are heavily boosted, to prevent audio clipping/distortion.
            4. `bass_boost` and `virtualizer` range from 0 to 1000 (Android AudioEffect scale).
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = eqSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun generatePreset(
        userPrompt: String,
        onProgress: (receivedChars: Int) -> Unit = {}
    ): AiEqSuggestion {
        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty preset response.")
        }

        return parseSuggestionJson(rawJson)
    }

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

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
