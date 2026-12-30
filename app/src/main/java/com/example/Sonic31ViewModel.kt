package com.example

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiEqAssistant
import com.example.data.AiChatEntry
import com.example.data.AiEqSuggestion
import com.example.data.AiUiState
import com.example.data.AppTab
import com.example.data.DspEngineStatus
import com.example.data.DspSettings
import com.example.data.EqConstants
import com.example.data.EqDatabase
import com.example.data.EqPresetEntity
import com.example.data.EqRepository
import com.example.data.ReverbRoom
import com.example.dsp.AudioVisualizerController
import com.example.dsp.DspPreferencesStore
import com.example.dsp.EqualizerForegroundService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "Sonic31ViewModel"

class Sonic31ViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = DspPreferencesStore(application)
    private val repository = EqRepository(EqDatabase.getInstance(application).eqPresetDao())
    private val visualizerController = AudioVisualizerController()
    private val geminiAssistant = GeminiEqAssistant()

    private val _currentTab = MutableStateFlow(AppTab.EQ)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _settings = MutableStateFlow(DspSettings())
    val settings: StateFlow<DspSettings> = _settings.asStateFlow()

    val presets: StateFlow<List<EqPresetEntity>> = repository.allPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val engineStatus: StateFlow<DspEngineStatus> = EqualizerForegroundService.status
    val spectrumBins: StateFlow<List<Float>> = visualizerController.spectrumBins
    val visualizerActive: StateFlow<Boolean> = visualizerController.isCapturing
    val visualizerError: StateFlow<String?> = visualizerController.errorMessage

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _aiHistory = MutableStateFlow<List<AiChatEntry>>(emptyList())
    val aiHistory: StateFlow<List<AiChatEntry>> = _aiHistory.asStateFlow()

    private var persistJob: Job? = null
    private var nextEntryId = 1L

    init {
        viewModelScope.launch {
            repository.ensureBuiltInPresetsSeeded()
            val saved = prefsStore.settingsFlow.first()
            _settings.value = saved
            if (saved.globalEnabled) {
                EqualizerForegroundService.start(getApplication())
            }
            EqualizerForegroundService.pushLiveSettings(saved)
        }

        // Sync A/B bypass toggle triggered directly from the persistent notification action
        viewModelScope.launch {
            EqualizerForegroundService.bypassEvents.collect { bypassed ->
                if (bypassed != null && _settings.value.isBypassed != bypassed) {
                    _settings.value = _settings.value.copy(isBypassed = bypassed)
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    private fun updateSettings(transform: (DspSettings) -> DspSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        EqualizerForegroundService.pushLiveSettings(next)

        // Debounce disk writes while dragging faders smoothly
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(220)
            prefsStore.save(next)
        }
    }

    fun setBandGain(index: Int, gainDb: Float) {
        if (index !in 0 until EqConstants.BAND_COUNT) return
        val clamped = gainDb.coerceIn(EqConstants.MIN_GAIN_DB, EqConstants.MAX_GAIN_DB)
        updateSettings { current ->
            val updated = current.bandGainsDb.toMutableList()
            updated[index] = clamped
            current.copy(bandGainsDb = updated, activePresetName = "Custom")
        }
    }

    fun nudgeBand(index: Int, deltaDb: Float) {
        val current = _settings.value.bandGainsDb.getOrElse(index) { 0f }
        setBandGain(index, current + deltaDb)
    }

    fun sculptBandsAround(centerIndex: Int, targetGainDb: Float) {
        val clamped = targetGainDb.coerceIn(EqConstants.MIN_GAIN_DB, EqConstants.MAX_GAIN_DB)
        updateSettings { current ->
            val updated = current.bandGainsDb.toMutableList()
            updated[centerIndex] = clamped
            // Subtle neighbor smoothing for natural drag curve sculpting
            if (centerIndex > 0) {
                updated[centerIndex - 1] =
                    (updated[centerIndex - 1] * 0.65f + clamped * 0.35f)
                        .coerceIn(EqConstants.MIN_GAIN_DB, EqConstants.MAX_GAIN_DB)
            }
            if (centerIndex < EqConstants.BAND_COUNT - 1) {
                updated[centerIndex + 1] =
                    (updated[centerIndex + 1] * 0.65f + clamped * 0.35f)
                        .coerceIn(EqConstants.MIN_GAIN_DB, EqConstants.MAX_GAIN_DB)
            }
            current.copy(bandGainsDb = updated, activePresetName = "Custom")
        }
    }

    fun resetFlat() {
        updateSettings {
            it.copy(
                bandGainsDb = EqConstants.FLAT_BANDS,
                preAmpDb = 0f,
                bassBoostStrength = 0,
                trebleBoostDb = 0f,
                activePresetName = "Flat"
            )
        }
    }

    fun toggleBypass() = updateSettings { it.copy(isBypassed = !it.isBypassed) }
    fun toggleFineControl() = updateSettings { it.copy(fineControl = !it.fineControl) }

    fun toggleGlobalEnabled() {
        val enabling = !_settings.value.globalEnabled
        updateSettings { it.copy(globalEnabled = enabling) }
        if (enabling) {
            EqualizerForegroundService.start(getApplication())
        } else {
            EqualizerForegroundService.stop(getApplication())
        }
    }

    fun setPreAmp(db: Float) =
        updateSettings { it.copy(preAmpDb = db.coerceIn(EqConstants.MIN_PREAMP_DB, EqConstants.MAX_PREAMP_DB)) }

    fun setLimiterEnabled(enabled: Boolean) = updateSettings { it.copy(limiterEnabled = enabled) }
    fun setLimiterThreshold(db: Float) =
        updateSettings { it.copy(limiterThresholdDb = db.coerceIn(-12f, 0f)) }

    fun setBassBoost(strength: Int) =
        updateSettings { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }

    fun setTrebleBoost(db: Float) =
        updateSettings { it.copy(trebleBoostDb = db.coerceIn(0f, 12f)) }

    fun setBalance(balance: Float) =
        updateSettings { it.copy(balance = balance.coerceIn(-1f, 1f)) }

    fun setNoiseGateEnabled(enabled: Boolean) = updateSettings { it.copy(noiseGateEnabled = enabled) }
    fun setNoiseGateThreshold(db: Float) =
        updateSettings { it.copy(noiseGateThresholdDb = db.coerceIn(-80f, -20f)) }

    fun setCompressorEnabled(enabled: Boolean) = updateSettings { it.copy(compressorEnabled = enabled) }
    fun setCompressorRatio(ratio: Float) =
        updateSettings { it.copy(compressorRatio = ratio.coerceIn(1.5f, 8.0f)) }

    fun setSpatialEnabled(enabled: Boolean) = updateSettings { it.copy(spatialEnabled = enabled) }
    fun setVirtualizerStrength(strength: Int) =
        updateSettings {
            it.copy(
                virtualizerStrength = strength.coerceIn(0, 1000),
                spatialEnabled = if (strength > 0) true else it.spatialEnabled
            )
        }

    fun setStereoWidth(width: Float) =
        updateSettings { it.copy(stereoWidth = width.coerceIn(0f, 1f)) }

    fun setReverbRoom(room: ReverbRoom) =
        updateSettings {
            it.copy(
                reverbRoom = room,
                spatialEnabled = if (room != ReverbRoom.NONE) true else it.spatialEnabled
            )
        }

    fun applyPreset(preset: EqPresetEntity) {
        updateSettings { current ->
            current.copy(
                bandGainsDb = preset.decodedBands(),
                preAmpDb = preset.preAmpDb,
                bassBoostStrength = preset.bassBoost,
                trebleBoostDb = preset.trebleBoost,
                virtualizerStrength = preset.virtualizer,
                spatialEnabled = preset.virtualizer > 0 || preset.resolvedReverb() != ReverbRoom.NONE,
                limiterEnabled = preset.limiterEnabled,
                limiterThresholdDb = preset.limiterThresholdDb,
                reverbRoom = preset.resolvedReverb(),
                activePresetName = preset.name,
                isBypassed = false
            )
        }
    }

    fun applyAiSuggestion(suggestion: AiEqSuggestion) {
        updateSettings { current ->
            current.copy(
                bandGainsDb = EqConstants.normalizeBands(suggestion.bandGainsDb),
                preAmpDb = suggestion.preAmpDb,
                bassBoostStrength = suggestion.bassBoost,
                virtualizerStrength = suggestion.virtualizer,
                spatialEnabled = suggestion.spatialSound || suggestion.virtualizer > 0 || suggestion.reverbRoom != ReverbRoom.NONE,
                limiterEnabled = suggestion.limiterEnabled,
                reverbRoom = suggestion.reverbRoom,
                activePresetName = "AI: ${suggestion.presetName}",
                isBypassed = false
            )
        }
    }

    fun saveCustomPreset(name: String, description: String = "Custom 31-band studio curve") {
        viewModelScope.launch {
            val saved = repository.saveCustomPreset(name, description, _settings.value)
            updateSettings { it.copy(activePresetName = saved.name) }
        }
    }

    fun deleteCustomPreset(id: String) {
        viewModelScope.launch {
            repository.deleteCustomPreset(id)
        }
    }

    fun startVisualizer() {
        visualizerController.start(0)
    }

    fun stopVisualizer() {
        visualizerController.stop()
    }

    fun reattachGlobalService() {
        EqualizerForegroundService.start(getApplication())
        EqualizerForegroundService.reattach(getApplication())
    }

    fun requestAiEq(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        if (_aiState.value is AiUiState.Streaming) return

        val entryId = nextEntryId++
        _aiState.value = AiUiState.Streaming("Analyzing acoustics & tuning 31 bands…", 0)

        viewModelScope.launch {
            try {
                val suggestion = geminiAssistant.generatePreset(
                    userPrompt = clean,
                    onProgress = { chars ->
                        _aiState.value = AiUiState.Streaming(
                            statusText = "Streaming 31-band curve…",
                            receivedChars = chars
                        )
                    }
                )
                applyAiSuggestion(suggestion)
                val entry = AiChatEntry(id = entryId, prompt = clean, suggestion = suggestion)
                _aiHistory.value = listOf(entry) + _aiHistory.value
                _aiState.value = AiUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini Auto-EQ timed out", e)
                val msg = "Request timed out. Check your connection and retry."
                _aiHistory.value = listOf(AiChatEntry(entryId, clean, errorMessage = msg)) + _aiHistory.value
                _aiState.value = AiUiState.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Auto-EQ failed", e)
                val msg = e.localizedMessage ?: "Failed to generate AI EQ preset."
                _aiHistory.value = listOf(AiChatEntry(entryId, clean, errorMessage = msg)) + _aiHistory.value
                _aiState.value = AiUiState.Error(msg)
            }
        }
    }

    fun dismissAiError() {
        if (_aiState.value is AiUiState.Error) {
            _aiState.value = AiUiState.Idle
        }
    }

    override fun onCleared() {
        visualizerController.stop()
        super.onCleared()
    }
}
