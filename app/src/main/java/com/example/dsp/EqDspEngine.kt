package com.example.dsp

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.data.DspSettings
import com.example.data.EqConstants
import com.example.data.ReverbRoom
import kotlin.math.abs
import kotlin.math.sqrt

private const val TAG = "EqDspEngine"
private const val GLOBAL_SESSION_ID = 0
private const val PRIORITY = 100

/**
 * Hardware-backed 31-band DSP audio engine.
 * Uses Android's DynamicsProcessing API (API 28+) for true 31-band ISO third-octave precision,
 * multi-band compression, noise gate, L/R channel balance, pre-amp, and master brick-wall limiter.
 * Falls back gracefully to the legacy Equalizer API on API < 28 or restricted devices.
 */
class EqDspEngine {
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var legacyEqualizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null

    private var currentSessionId: Int = GLOBAL_SESSION_ID

    var isDynamicsProcessingSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        private set
    var isGlobalAttached: Boolean = false
        private set
    var engineMode: String = "Standby"
        private set
    var lastError: String? = null
        private set

    fun attach(sessionId: Int = GLOBAL_SESSION_ID, initialSettings: DspSettings) {
        release()
        currentSessionId = sessionId
        lastError = null

        val dpOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            attachDynamicsProcessing(sessionId)
        } else {
            false
        }

        if (!dpOk) {
            attachLegacyEqualizer(sessionId)
        }

        attachAuxiliaryEffects(sessionId)

        isGlobalAttached = (dpOk || legacyEqualizer != null) && sessionId == GLOBAL_SESSION_ID
        engineMode = when {
            dpOk -> "31-Band DynamicsProcessing (Session $sessionId)"
            legacyEqualizer != null -> "Legacy Equalizer Fallback (Session $sessionId)"
            else -> "DSP Preview Mode (Session unavailable)"
        }

        applySettings(initialSettings)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun attachDynamicsProcessing(sessionId: Int): Boolean {
        return try {
            val config = DynamicsProcessing.Config.Builder(
                /* variant = */ DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                /* channelCount = */ 2,
                /* preEqInUse = */ true,
                /* preEqBandCount = */ EqConstants.BAND_COUNT,
                /* mbcInUse = */ true,
                /* mbcBandCount = */ 3,
                /* postEqInUse = */ false,
                /* postEqBandCount = */ 0,
                /* limiterInUse = */ true
            )
                .setPreferredFrameDuration(10f)
                .build()

            val dp = DynamicsProcessing(PRIORITY, sessionId, config)

            // Initialize 31 ISO third-octave bands with geometric midpoint cutoffs
            val eqBands = EqConstants.ISO_FREQUENCIES_HZ
            for (i in eqBands.indices) {
                val cutoffHz = if (i < eqBands.lastIndex) {
                    sqrt((eqBands[i] * eqBands[i + 1]).toDouble()).toFloat()
                } else {
                    20000f
                }
                val band = DynamicsProcessing.EqBand(true, cutoffHz, 0f)
                dp.setPreEqBandAllChannelsTo(i, band)
            }

            // Initialize 3-band MBC (Low 250 Hz, Mid 2.5 kHz, High 20 kHz)
            val mbcCutoffs = floatArrayOf(250f, 2500f, 20000f)
            mbcCutoffs.forEachIndexed { idx, cutoff ->
                val band = DynamicsProcessing.MbcBand(
                    /* enabled = */ false,
                    /* cutoffFrequency = */ cutoff,
                    /* attackTime = */ 8f,
                    /* releaseTime = */ 120f,
                    /* ratio = */ 3f,
                    /* threshold = */ -18f,
                    /* kneeWidth = */ 4f,
                    /* noiseGateThreshold = */ -90f,
                    /* expanderRatio = */ 1f,
                    /* preGain = */ 0f,
                    /* postGain = */ 0f
                )
                dp.setMbcBandAllChannelsTo(idx, band)
            }

            dp.enabled = true
            dynamicsProcessing = dp
            isDynamicsProcessingSupported = true
            true
        } catch (e: Exception) {
            Log.w(TAG, "DynamicsProcessing attach failed on session $sessionId", e)
            lastError = e.localizedMessage
            dynamicsProcessing = null
            false
        }
    }

    private fun attachLegacyEqualizer(sessionId: Int) {
        try {
            val eq = Equalizer(PRIORITY, sessionId).apply { enabled = true }
            legacyEqualizer = eq
        } catch (e: Exception) {
            Log.w(TAG, "Legacy Equalizer attach failed on session $sessionId", e)
            if (lastError == null) lastError = e.localizedMessage
            legacyEqualizer = null
        }
    }

    private fun attachAuxiliaryEffects(sessionId: Int) {
        try {
            bassBoost = BassBoost(PRIORITY, sessionId).apply { enabled = false }
        } catch (e: Exception) {
            Log.w(TAG, "BassBoost unavailable on session $sessionId", e)
            bassBoost = null
        }
        try {
            @Suppress("DEPRECATION")
            virtualizer = Virtualizer(PRIORITY, sessionId).apply { enabled = false }
        } catch (e: Exception) {
            Log.w(TAG, "Virtualizer unavailable on session $sessionId", e)
            virtualizer = null
        }
        try {
            presetReverb = PresetReverb(PRIORITY, sessionId).apply { enabled = false }
        } catch (e: Exception) {
            Log.w(TAG, "PresetReverb unavailable on session $sessionId", e)
            presetReverb = null
        }
    }

    fun applySettings(settings: DspSettings) {
        val active = settings.globalEnabled && !settings.isBypassed

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            applyDynamicsProcessing(settings, active)
        }
        applyLegacyEqualizer(settings, active)
        applyAuxiliaryEffects(settings, active)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun applyDynamicsProcessing(settings: DspSettings, active: Boolean) {
        val dp = dynamicsProcessing ?: return
        try {
            dp.enabled = active
            if (!active) return

            // Pre-amp + L/R channel balance
            val bal = settings.balance.coerceIn(-1f, 1f)
            val leftTrimDb = if (bal > 0f) -bal * 12f else 0f
            val rightTrimDb = if (bal < 0f) bal * 12f else 0f
            dp.setInputGainbyChannel(0, (settings.preAmpDb + leftTrimDb).coerceIn(-24f, 12f))
            dp.setInputGainbyChannel(1, (settings.preAmpDb + rightTrimDb).coerceIn(-24f, 12f))

            // 31-band ISO graphic equalizer (+ treble tilt boost)
            val effectiveBands = settings.effectiveBandsDb()
            val eqBands = EqConstants.ISO_FREQUENCIES_HZ
            for (i in 0 until EqConstants.BAND_COUNT) {
                val cutoffHz = if (i < eqBands.lastIndex) {
                    sqrt((eqBands[i] * eqBands[i + 1]).toDouble()).toFloat()
                } else {
                    20000f
                }
                val band = DynamicsProcessing.EqBand(
                    true,
                    cutoffHz,
                    effectiveBands[i]
                )
                dp.setPreEqBandAllChannelsTo(i, band)
            }

            // Multi-Band Compressor + Noise Gate
            val mbcActive = settings.compressorEnabled || settings.noiseGateEnabled
            val mbcCutoffs = floatArrayOf(250f, 2500f, 20000f)
            val ratio = if (settings.compressorEnabled) settings.compressorRatio.coerceIn(1f, 10f) else 1f
            val compThreshold = if (settings.compressorEnabled) -18f else 0f
            val gateThreshold = if (settings.noiseGateEnabled) {
                settings.noiseGateThresholdDb.coerceIn(-90f, -15f)
            } else -90f
            val expanderRatio = if (settings.noiseGateEnabled) 4f else 1f

            mbcCutoffs.forEachIndexed { idx, cutoff ->
                val band = DynamicsProcessing.MbcBand(
                    /* enabled = */ mbcActive,
                    /* cutoffFrequency = */ cutoff,
                    /* attackTime = */ if (idx == 0) 15f else 6f,
                    /* releaseTime = */ if (idx == 0) 180f else 100f,
                    /* ratio = */ ratio,
                    /* threshold = */ compThreshold,
                    /* kneeWidth = */ 4f,
                    /* noiseGateThreshold = */ gateThreshold,
                    /* expanderRatio = */ expanderRatio,
                    /* preGain = */ 0f,
                    /* postGain = */ if (settings.compressorEnabled) 1.5f else 0f
                )
                dp.setMbcBandAllChannelsTo(idx, band)
            }

            // Master Brick-wall Limiter
            val limiter = DynamicsProcessing.Limiter(
                /* inUse = */ true,
                /* enabled = */ settings.limiterEnabled,
                /* linkGroup = */ 0,
                /* attackTime = */ 4f,
                /* releaseTime = */ 60f,
                /* ratio = */ 10f,
                /* threshold = */ settings.limiterThresholdDb.coerceIn(-12f, 0f),
                /* postGain = */ 0f
            )
            dp.setLimiterAllChannelsTo(limiter)
        } catch (e: Exception) {
            Log.w(TAG, "Failed updating DynamicsProcessing params", e)
            lastError = e.localizedMessage
        }
    }

    private fun applyLegacyEqualizer(settings: DspSettings, active: Boolean) {
        val eq = legacyEqualizer ?: return
        try {
            eq.enabled = active
            if (!active) return
            val bandRange = eq.bandLevelRange
            val minMb = bandRange[0].toFloat()
            val maxMb = bandRange[1].toFloat()
            val effective = settings.effectiveBandsDb()
            val count = eq.numberOfBands.toInt()
            for (b in 0 until count) {
                val centerHz = eq.getCenterFreq(b.toShort()) / 1000f
                val nearestIdx = EqConstants.ISO_FREQUENCIES_HZ.indices.minByOrNull {
                    abs(EqConstants.ISO_FREQUENCIES_HZ[it] - centerHz)
                } ?: 0
                val targetMb = (effective[nearestIdx] * 100f + settings.preAmpDb * 50f)
                    .coerceIn(minMb, maxMb)
                    .toInt()
                    .toShort()
                eq.setBandLevel(b.toShort(), targetMb)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed updating legacy Equalizer", e)
        }
    }

    private fun applyAuxiliaryEffects(settings: DspSettings, active: Boolean) {
        try {
            bassBoost?.let { bb ->
                val strength = settings.bassBoostStrength.coerceIn(0, 1000).toShort()
                val shouldEnable = active && strength > 0
                bb.enabled = shouldEnable
                if (shouldEnable && bb.strengthSupported) {
                    bb.setStrength(strength)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "BassBoost update failed", e)
        }

        try {
            @Suppress("DEPRECATION")
            virtualizer?.let { vz ->
                val effectiveStrength = if (settings.spatialEnabled) {
                    ((settings.virtualizerStrength * 0.7f) + (settings.stereoWidth * 300f))
                        .toInt().coerceIn(0, 1000).toShort()
                } else {
                    0
                }
                val shouldEnable = active && effectiveStrength > 0
                vz.enabled = shouldEnable
                if (shouldEnable && vz.strengthSupported) {
                    vz.setStrength(effectiveStrength)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Virtualizer update failed", e)
        }

        try {
            presetReverb?.let { rv ->
                val shouldEnable = active && settings.spatialEnabled && settings.reverbRoom != ReverbRoom.NONE
                rv.enabled = shouldEnable
                if (shouldEnable) {
                    rv.preset = settings.reverbRoom.androidPreset
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "PresetReverb update failed", e)
        }
    }

    fun release() {
        runCatching { dynamicsProcessing?.release() }
        runCatching { legacyEqualizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { presetReverb?.release() }
        dynamicsProcessing = null
        legacyEqualizer = null
        bassBoost = null
        virtualizer = null
        presetReverb = null
        isGlobalAttached = false
    }
}
