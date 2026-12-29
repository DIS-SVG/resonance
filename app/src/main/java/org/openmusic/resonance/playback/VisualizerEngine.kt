package org.openmusic.resonance.playback

import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.sin

data class VisualizerFrame(
    val spectrum: List<Float> = List(32) { 0.08f },
    val waveform: List<Float> = List(48) { 0f },
    val isLiveHardware: Boolean = false
)

/**
 * Provides real-time spectrum and waveform frames.
 * Uses Android's hardware [Visualizer] FFT when RECORD_AUDIO permission is granted and supported,
 * and smoothly falls back to a musical tempo/EQ-reactive visualizer otherwise.
 */
class VisualizerEngine(private val context: Context) {
    private var visualizer: Visualizer? = null
    private var attachedSessionId: Int = 0
    private var smoothSpectrum = FloatArray(32) { 0.06f }
    private var smoothWaveform = FloatArray(48) { 0f }

    private val _frame = MutableStateFlow(VisualizerFrame())
    val frame: StateFlow<VisualizerFrame> = _frame.asStateFlow()

    @Volatile
    private var lastHardwareUpdateMs: Long = 0L

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun attachToSession(sessionId: Int) {
        if (!hasAudioPermission() || sessionId <= 0 || sessionId == attachedSessionId) return
        release()
        attachedSessionId = sessionId
        try {
            val v = Visualizer(sessionId).apply {
                val range = Visualizer.getCaptureSizeRange()
                captureSize = range[1].coerceAtMost(256)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform == null || waveform.isEmpty()) return
                            val step = (waveform.size / smoothWaveform.size).coerceAtLeast(1)
                            var energy = 0f
                            for (i in smoothWaveform.indices) {
                                val sample = ((waveform[(i * step).coerceAtMost(waveform.lastIndex)].toInt() and 0xFF) - 128) / 128f
                                smoothWaveform[i] = smoothWaveform[i] * 0.45f + sample * 0.55f
                                energy += abs(sample)
                            }
                            if (energy > 0.08f) {
                                lastHardwareUpdateMs = System.currentTimeMillis()
                                _frame.value = VisualizerFrame(
                                    spectrum = smoothSpectrum.toList(),
                                    waveform = smoothWaveform.toList(),
                                    isLiveHardware = true
                                )
                            }
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || fft.size < 4) return
                            val binCount = smoothSpectrum.size
                            val usableBins = (fft.size / 2) - 1
                            var total = 0f
                            for (i in 0 until binCount) {
                                val fftIdx = ((i.toFloat() / binCount) * (usableBins - 1)).toInt().coerceIn(1, usableBins - 1)
                                val re = fft[2 * fftIdx].toFloat()
                                val im = fft[2 * fftIdx + 1].toFloat()
                                val mag = hypot(re, im)
                                val db = (10.0 * log10((mag * mag + 1.0))).toFloat()
                                val norm = ((db - 6f) / 34f).coerceIn(0.04f, 1f)
                                smoothSpectrum[i] = smoothSpectrum[i] * 0.48f + norm * 0.52f
                                total += norm
                            }
                            if (total > binCount * 0.055f) {
                                lastHardwareUpdateMs = System.currentTimeMillis()
                                _frame.value = VisualizerFrame(
                                    spectrum = smoothSpectrum.toList(),
                                    waveform = smoothWaveform.toList(),
                                    isLiveHardware = true
                                )
                            }
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    true,
                    true
                )
                enabled = true
            }
            visualizer = v
        } catch (_: Exception) {
            release()
        }
    }

    /** Called smoothly on UI tick (~30 fps) to animate fallback spectrum or decay smoothly when paused. */
    fun tick(
        isPlaying: Boolean,
        positionMs: Long,
        bpm: Int,
        eqBandLevels: List<Float>,
        eqEnabled: Boolean,
        bassBoost: Float
    ) {
        val usingLive = visualizer != null && (System.currentTimeMillis() - lastHardwareUpdateMs) < 380L
        if (usingLive) return

        val t = positionMs / 1000.0
        val beatHz = bpm.coerceIn(55, 160) / 60.0
        val beatPulse = if (isPlaying) {
            val phase = (t * beatHz) % 1.0
            Math.exp(-phase * 5.0).toFloat()
        } else 0f

        for (i in smoothSpectrum.indices) {
            val target = if (!isPlaying) {
                0.04f
            } else {
                val freqPos = i.toFloat() / (smoothSpectrum.size - 1)
                val eqGain = if (eqEnabled && eqBandLevels.isNotEmpty()) {
                    val bPos = freqPos * (eqBandLevels.size - 1)
                    val lo = bPos.toInt().coerceIn(0, eqBandLevels.lastIndex)
                    val hi = (lo + 1).coerceIn(0, eqBandLevels.lastIndex)
                    val frac = bPos - lo
                    val level = eqBandLevels[lo] * (1f - frac) + eqBandLevels[hi] * frac
                    (1f + level * 0.42f + if (freqPos < 0.25f) bassBoost * 0.35f else 0f).coerceIn(0.45f, 1.55f)
                } else 1f

                // Warm low-to-high acoustic rolloff + subtle harmonic motion
                val rolloff = 0.88f - freqPos * 0.42f
                val wave1 = 0.5 + 0.5 * sin(t * (2.6 + i * 0.43) + i * 0.55)
                val wave2 = 0.5 + 0.5 * cos(t * (1.7 + i * 0.29) - i * 0.31)
                val kick = if (freqPos < 0.32f) beatPulse * (1f - freqPos * 2.2f) * 0.42f else beatPulse * 0.08f
                ((wave1 * 0.52 + wave2 * 0.30).toFloat() * rolloff + kick) * eqGain * 0.85f
            }.coerceIn(0.04f, 0.98f)

            val smoothing = if (target > smoothSpectrum[i]) 0.55f else 0.78f
            smoothSpectrum[i] = smoothSpectrum[i] * smoothing + target * (1f - smoothing)
        }

        for (i in smoothWaveform.indices) {
            val target = if (!isPlaying) {
                0f
            } else {
                val x = i.toFloat() / smoothWaveform.size
                val env = sin(Math.PI * x).toFloat()
                val s = sin(t * 9.0 + x * 14.0) * 0.45 +
                    sin(t * 16.5 - x * 23.0) * 0.28 +
                    cos(t * 4.5 + x * 7.0) * 0.22
                (s.toFloat() * env * (0.65f + beatPulse * 0.45f)).coerceIn(-0.95f, 0.95f)
            }
            smoothWaveform[i] = smoothWaveform[i] * 0.48f + target * 0.52f
        }

        _frame.value = VisualizerFrame(
            spectrum = smoothSpectrum.toList(),
            waveform = smoothWaveform.toList(),
            isLiveHardware = false
        )
    }

    fun release() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        attachedSessionId = 0
    }
}
