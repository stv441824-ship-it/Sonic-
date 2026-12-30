package com.example.data

import kotlin.math.roundToInt

object EqConstants {
    const val BAND_COUNT = 31
    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f
    const val MIN_PREAMP_DB = -12f
    const val MAX_PREAMP_DB = 12f

    /** ISO 266 third-octave standard center frequencies (Hz) from 20 Hz to 20 kHz. */
    val ISO_FREQUENCIES_HZ: List<Float> = listOf(
        20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f,
        125f, 160f, 200f, 250f, 315f, 400f, 500f, 630f,
        800f, 1000f, 1250f, 1600f, 2000f, 2500f, 3150f, 4000f,
        5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
    )

    val BAND_LABELS: List<String> = listOf(
        "20", "25", "31.5", "40", "50", "63", "80", "100",
        "125", "160", "200", "250", "315", "400", "500", "630",
        "800", "1k", "1.25k", "1.6k", "2k", "2.5k", "3.15k", "4k",
        "5k", "6.3k", "8k", "10k", "12.5k", "16k", "20k"
    )

    val FLAT_BANDS: List<Float> = List(BAND_COUNT) { 0f }

    fun normalizeBands(raw: List<Float>): List<Float> =
        List(BAND_COUNT) { i ->
            (raw.getOrNull(i) ?: 0f).coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
        }

    fun formatDb(db: Float): String {
        val rounded = (db * 10f).roundToInt() / 10f
        val prefix = if (rounded > 0f) "+" else ""
        return if (rounded == 0f) "0.0" else "$prefix$rounded"
    }

    fun encodeBands(bands: List<Float>): String =
        normalizeBands(bands).joinToString(",") { "%.2f".format(it) }

    fun decodeBands(csv: String): List<Float> {
        if (csv.isBlank()) return FLAT_BANDS
        val parsed = csv.split(",").mapNotNull { it.trim().toFloatOrNull() }
        return normalizeBands(parsed)
    }
}

enum class ReverbRoom(val label: String, val androidPreset: Short) {
    NONE("Off", 0),
    SMALL_ROOM("Small Room", 1),
    MEDIUM_HALL("Medium Hall", 3),
    LARGE_HALL("Large Hall", 4),
    PLATE("Plate", 6);

    companion object {
        fun fromName(value: String?): ReverbRoom =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}

data class DspSettings(
    val bandGainsDb: List<Float> = EqConstants.FLAT_BANDS,
    val preAmpDb: Float = 0f,
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = -2.0f,
    val bassBoostStrength: Int = 0, // 0..1000
    val trebleBoostDb: Float = 0f, // 0..12
    val balance: Float = 0f, // -1f (L) .. +1f (R)
    val noiseGateEnabled: Boolean = false,
    val noiseGateThresholdDb: Float = -55f, // -80..-20
    val compressorEnabled: Boolean = false,
    val compressorRatio: Float = 3.0f, // 1.5..8.0
    val spatialEnabled: Boolean = false,
    val virtualizerStrength: Int = 0, // 0..1000
    val stereoWidth: Float = 0.5f, // 0f..1f
    val reverbRoom: ReverbRoom = ReverbRoom.NONE,
    val isBypassed: Boolean = false,
    val globalEnabled: Boolean = true,
    val fineControl: Boolean = false,
    val activePresetName: String = "Flat"
) {
    /** Computes effective per-band gain including smooth treble boost tilt. */
    fun effectiveBandsDb(): List<Float> =
        EqConstants.normalizeBands(bandGainsDb).mapIndexed { idx, gain ->
            val trebleTilt = if (idx >= 21 && trebleBoostDb > 0f) {
                val factor = (idx - 20) / 10f
                trebleBoostDb * factor
            } else 0f
            (gain + trebleTilt).coerceIn(EqConstants.MIN_GAIN_DB, EqConstants.MAX_GAIN_DB)
        }
}

data class DspEngineStatus(
    val serviceRunning: Boolean = false,
    val engineMode: String = "Initializing…",
    val globalSessionAttached: Boolean = false,
    val dynamicsProcessingSupported: Boolean = false,
    val activePlaybackSessions: Int = 0,
    val activeMediaApp: String? = null,
    val lastError: String? = null
)

data class AiEqSuggestion(
    val presetName: String,
    val explanation: String,
    val bandGainsDb: List<Float>,
    val preAmpDb: Float,
    val bassBoost: Int,
    val virtualizer: Int,
    val spatialSound: Boolean,
    val limiterEnabled: Boolean,
    val reverbRoom: ReverbRoom
)

data class AiChatEntry(
    val id: Long,
    val prompt: String,
    val suggestion: AiEqSuggestion? = null,
    val errorMessage: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Streaming(val statusText: String, val receivedChars: Int) : AiUiState
    data class Error(val message: String) : AiUiState
}

enum class AppTab {
    EQ,
    PRESETS,
    EFFECTS,
    GEMINI_AI
}
