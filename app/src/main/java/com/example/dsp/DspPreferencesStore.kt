package com.example.dsp

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.DspSettings
import com.example.data.EqConstants
import com.example.data.ReverbRoom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonicDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sonic31_dsp_state"
)

class DspPreferencesStore(private val context: Context) {
    private object Keys {
        val BANDS_CSV = stringPreferencesKey("bands_csv")
        val PREAMP_DB = floatPreferencesKey("preamp_db")
        val LIMITER_ENABLED = booleanPreferencesKey("limiter_enabled")
        val LIMITER_THRESHOLD = floatPreferencesKey("limiter_threshold_db")
        val BASS_BOOST = intPreferencesKey("bass_boost_strength")
        val TREBLE_BOOST = floatPreferencesKey("treble_boost_db")
        val BALANCE = floatPreferencesKey("channel_balance")
        val NOISE_GATE_ENABLED = booleanPreferencesKey("noise_gate_enabled")
        val NOISE_GATE_THRESHOLD = floatPreferencesKey("noise_gate_threshold_db")
        val COMPRESSOR_ENABLED = booleanPreferencesKey("compressor_enabled")
        val COMPRESSOR_RATIO = floatPreferencesKey("compressor_ratio")
        val SPATIAL_ENABLED = booleanPreferencesKey("spatial_enabled")
        val VIRTUALIZER_STRENGTH = intPreferencesKey("virtualizer_strength")
        val STEREO_WIDTH = floatPreferencesKey("stereo_width")
        val REVERB_ROOM = stringPreferencesKey("reverb_room")
        val IS_BYPASSED = booleanPreferencesKey("is_bypassed")
        val GLOBAL_ENABLED = booleanPreferencesKey("global_enabled")
        val FINE_CONTROL = booleanPreferencesKey("fine_control")
        val ACTIVE_PRESET_NAME = stringPreferencesKey("active_preset_name")
    }

    val settingsFlow: Flow<DspSettings> = context.sonicDataStore.data.map { prefs ->
        DspSettings(
            bandGainsDb = prefs[Keys.BANDS_CSV]?.let(EqConstants::decodeBands)
                ?: EqConstants.FLAT_BANDS,
            preAmpDb = prefs[Keys.PREAMP_DB] ?: 0f,
            limiterEnabled = prefs[Keys.LIMITER_ENABLED] ?: true,
            limiterThresholdDb = prefs[Keys.LIMITER_THRESHOLD] ?: -2.0f,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            trebleBoostDb = prefs[Keys.TREBLE_BOOST] ?: 0f,
            balance = prefs[Keys.BALANCE] ?: 0f,
            noiseGateEnabled = prefs[Keys.NOISE_GATE_ENABLED] ?: false,
            noiseGateThresholdDb = prefs[Keys.NOISE_GATE_THRESHOLD] ?: -55f,
            compressorEnabled = prefs[Keys.COMPRESSOR_ENABLED] ?: false,
            compressorRatio = prefs[Keys.COMPRESSOR_RATIO] ?: 3.0f,
            spatialEnabled = prefs[Keys.SPATIAL_ENABLED] ?: false,
            virtualizerStrength = prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0,
            stereoWidth = prefs[Keys.STEREO_WIDTH] ?: 0.5f,
            reverbRoom = ReverbRoom.fromName(prefs[Keys.REVERB_ROOM]),
            isBypassed = prefs[Keys.IS_BYPASSED] ?: false,
            globalEnabled = prefs[Keys.GLOBAL_ENABLED] ?: true,
            fineControl = prefs[Keys.FINE_CONTROL] ?: false,
            activePresetName = prefs[Keys.ACTIVE_PRESET_NAME] ?: "Flat"
        )
    }

    suspend fun save(settings: DspSettings) {
        context.sonicDataStore.edit { prefs ->
            prefs[Keys.BANDS_CSV] = EqConstants.encodeBands(settings.bandGainsDb)
            prefs[Keys.PREAMP_DB] = settings.preAmpDb
            prefs[Keys.LIMITER_ENABLED] = settings.limiterEnabled
            prefs[Keys.LIMITER_THRESHOLD] = settings.limiterThresholdDb
            prefs[Keys.BASS_BOOST] = settings.bassBoostStrength
            prefs[Keys.TREBLE_BOOST] = settings.trebleBoostDb
            prefs[Keys.BALANCE] = settings.balance
            prefs[Keys.NOISE_GATE_ENABLED] = settings.noiseGateEnabled
            prefs[Keys.NOISE_GATE_THRESHOLD] = settings.noiseGateThresholdDb
            prefs[Keys.COMPRESSOR_ENABLED] = settings.compressorEnabled
            prefs[Keys.COMPRESSOR_RATIO] = settings.compressorRatio
            prefs[Keys.SPATIAL_ENABLED] = settings.spatialEnabled
            prefs[Keys.VIRTUALIZER_STRENGTH] = settings.virtualizerStrength
            prefs[Keys.STEREO_WIDTH] = settings.stereoWidth
            prefs[Keys.REVERB_ROOM] = settings.reverbRoom.name
            prefs[Keys.IS_BYPASSED] = settings.isBypassed
            prefs[Keys.GLOBAL_ENABLED] = settings.globalEnabled
            prefs[Keys.FINE_CONTROL] = settings.fineControl
            prefs[Keys.ACTIVE_PRESET_NAME] = settings.activePresetName
        }
    }
}
