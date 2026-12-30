package com.example.dsp

import android.media.audiofx.Visualizer
import android.util.Log
import com.example.data.EqConstants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.roundToInt

private const val TAG = "AudioVisualizer"

/**
 * Captures real-time FFT audio magnitudes from Android's Visualizer API (session 0)
 * and bins them logarithmically onto the 31 ISO center frequencies.
 * Requires RECORD_AUDIO permission to be granted by the user.
 */
class AudioVisualizerController {
    private var visualizer: Visualizer? = null

    private val _spectrumBins = MutableStateFlow(List(EqConstants.BAND_COUNT) { 0f })
    val spectrumBins: StateFlow<List<Float>> = _spectrumBins.asStateFlow()

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun start(sessionId: Int = 0) {
        if (visualizer != null) return
        try {
            val vz = Visualizer(sessionId).apply {
                val range = Visualizer.getCaptureSizeRange()
                captureSize = range[1].coerceAtMost(1024)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) = Unit

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || fft.size < 4) return
                            processFft(fft, samplingRate / 1000f)
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    false,
                    true
                )
                enabled = true
            }
            visualizer = vz
            _isCapturing.value = true
            _errorMessage.value = null
        } catch (e: Exception) {
            Log.w(TAG, "Visualizer unavailable on session $sessionId", e)
            _errorMessage.value = e.localizedMessage ?: "Audio visualizer unavailable on this device."
            _isCapturing.value = false
            stop()
        }
    }

    private fun processFft(fft: ByteArray, sampleRateHz: Float) {
        val binCount = fft.size / 2
        if (binCount <= 1) return
        val freqPerBin = sampleRateHz / fft.size.toFloat()
        val prev = _spectrumBins.value
        val next = MutableList(EqConstants.BAND_COUNT) { idx ->
            val targetHz = EqConstants.ISO_FREQUENCIES_HZ[idx]
            val startHz = if (idx == 0) 20f else (EqConstants.ISO_FREQUENCIES_HZ[idx - 1] + targetHz) / 2f
            val endHz = if (idx == EqConstants.BAND_COUNT - 1) sampleRateHz / 2f
            else (targetHz + EqConstants.ISO_FREQUENCIES_HZ[idx + 1]) / 2f

            val startBin = (startHz / freqPerBin).roundToInt().coerceIn(1, binCount - 1)
            val endBin = (endHz / freqPerBin).roundToInt().coerceIn(startBin, binCount - 1)

            var maxMag = 0f
            for (k in startBin..endBin) {
                val r = fft[k * 2].toFloat()
                val im = fft[k * 2 + 1].toFloat()
                val mag = hypot(r, im)
                if (mag > maxMag) maxMag = mag
            }
            // Convert raw magnitude to normalized 0..1 dB scale
            val db = if (maxMag > 0.5f) 20f * log10(maxMag / 128f) else -60f
            val normalized = ((db + 54f) / 54f).coerceIn(0f, 1f)
            // Fast attack, smooth decay
            val previous = prev.getOrElse(idx) { 0f }
            if (normalized >= previous) normalized else (previous * 0.78f + normalized * 0.22f)
        }
        _spectrumBins.value = next
    }

    fun stop() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        _isCapturing.value = false
        _spectrumBins.value = List(EqConstants.BAND_COUNT) { 0f }
    }
}
