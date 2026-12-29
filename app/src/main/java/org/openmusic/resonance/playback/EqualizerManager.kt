package org.openmusic.resonance.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.openmusic.resonance.data.model.EqualizerBandInfo
import org.openmusic.resonance.data.model.EqualizerPreset
import org.openmusic.resonance.data.model.EqualizerPresets

data class EqualizerUiState(
    val enabled: Boolean = true,
    val hardwareAttached: Boolean = false,
    val selectedPresetId: String = EqualizerPresets.WARM_ANALOG.id,
    val bands: List<EqualizerBandInfo> = EqualizerPresets.DEFAULT_FREQS_HZ.mapIndexed { idx, freq ->
        EqualizerBandInfo(
            index = idx,
            centerFreqHz = freq,
            level = EqualizerPresets.WARM_ANALOG.bandLevels.getOrElse(idx) { 0f }
        )
    },
    val bassBoost: Float = EqualizerPresets.WARM_ANALOG.bassBoost,
    val virtualizer: Float = EqualizerPresets.WARM_ANALOG.virtualizer,
    val maxDb: Float = 12f
)

/**
 * Safely manages Android audio effects (Equalizer, BassBoost, Virtualizer)
 * attached to Media3 ExoPlayer's active audio session ID.
 * Falls back gracefully to virtual UI curves on devices/emulators where AudioFX is unavailable.
 */
class EqualizerManager {
    private var equalizer: Equalizer? = null
    private var bassBoostEffect: BassBoost? = null
    private var virtualizerEffect: Virtualizer? = null
    private var currentSessionId: Int = 0
    private var minLevelMb: Short = -1500
    private var maxLevelMb: Short = 1500

    private val _state = MutableStateFlow(EqualizerUiState())
    val state: StateFlow<EqualizerUiState> = _state.asStateFlow()

    fun restorePreferences(
        enabled: Boolean,
        presetId: String,
        bandLevels: List<Float>,
        bassBoost: Float,
        virtualizer: Float
    ) {
        val current = _state.value
        val resampled = EqualizerPresets.resampleLevels(bandLevels, current.bands.size)
        _state.value = current.copy(
            enabled = enabled,
            selectedPresetId = presetId,
            bands = current.bands.mapIndexed { idx, band ->
                band.copy(level = resampled.getOrElse(idx) { 0f })
            },
            bassBoost = bassBoost.coerceIn(0f, 1f),
            virtualizer = virtualizer.coerceIn(0f, 1f)
        )
        applyToHardware()
    }

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId

        val previousLevels = _state.value.bands.map { it.level }

        try {
            val eq = Equalizer(0, audioSessionId)
            val range = eq.bandLevelRange
            minLevelMb = range[0]
            maxLevelMb = range[1]
            val bandCount = eq.numberOfBands.toInt().coerceAtLeast(0)
            val resampled = EqualizerPresets.resampleLevels(previousLevels, bandCount)

            val bands = List(bandCount) { idx ->
                val centerHz = (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(20)
                EqualizerBandInfo(
                    index = idx,
                    centerFreqHz = centerHz,
                    level = resampled.getOrElse(idx) { 0f }
                )
            }
            equalizer = eq
            _state.value = _state.value.copy(
                hardwareAttached = true,
                bands = if (bands.isNotEmpty()) bands else _state.value.bands,
                maxDb = (maxLevelMb / 100f).coerceIn(6f, 24f)
            )
        } catch (_: Exception) {
            equalizer = null
            _state.value = _state.value.copy(hardwareAttached = false)
        }

        try {
            bassBoostEffect = BassBoost(0, audioSessionId)
        } catch (_: Exception) {
            bassBoostEffect = null
        }

        try {
            virtualizerEffect = Virtualizer(0, audioSessionId)
        } catch (_: Exception) {
            virtualizerEffect = null
        }

        applyToHardware()
    }

    fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(enabled = enabled)
        applyToHardware()
    }

    fun setBandLevel(index: Int, normalizedLevel: Float) {
        val clamped = normalizedLevel.coerceIn(-1f, 1f)
        val updatedBands = _state.value.bands.map {
            if (it.index == index) it.copy(level = clamped) else it
        }
        _state.value = _state.value.copy(
            selectedPresetId = "custom",
            bands = updatedBands
        )
        applyToHardware()
    }

    fun applyPreset(preset: EqualizerPreset) {
        val bands = _state.value.bands
        val resampled = EqualizerPresets.resampleLevels(preset.bandLevels, bands.size)
        _state.value = _state.value.copy(
            selectedPresetId = preset.id,
            bands = bands.mapIndexed { idx, band ->
                band.copy(level = resampled.getOrElse(idx) { 0f })
            },
            bassBoost = preset.bassBoost.coerceIn(0f, 1f),
            virtualizer = preset.virtualizer.coerceIn(0f, 1f)
        )
        applyToHardware()
    }

    fun setBassBoost(amount: Float) {
        _state.value = _state.value.copy(
            selectedPresetId = "custom",
            bassBoost = amount.coerceIn(0f, 1f)
        )
        applyToHardware()
    }

    fun setVirtualizer(amount: Float) {
        _state.value = _state.value.copy(
            selectedPresetId = "custom",
            virtualizer = amount.coerceIn(0f, 1f)
        )
        applyToHardware()
    }

    private fun applyToHardware() {
        val s = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = s.enabled
                s.bands.forEach { band ->
                    if (band.index < eq.numberOfBands) {
                        val mb = if (band.level >= 0f) {
                            (band.level * maxLevelMb).toInt()
                        } else {
                            (-band.level * minLevelMb).toInt()
                        }.coerceIn(minLevelMb.toInt(), maxLevelMb.toInt()).toShort()
                        eq.setBandLevel(band.index.toShort(), mb)
                    }
                }
            }
        }
        runCatching {
            bassBoostEffect?.let { bb ->
                bb.enabled = s.enabled && s.bassBoost > 0.01f
                if (bb.strengthSupported) {
                    bb.setStrength((s.bassBoost * 1000f).toInt().coerceIn(0, 1000).toShort())
                }
            }
        }
        runCatching {
            virtualizerEffect?.let { virt ->
                virt.enabled = s.enabled && s.virtualizer > 0.01f
                if (virt.strengthSupported) {
                    virt.setStrength((s.virtualizer * 1000f).toInt().coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoostEffect?.release() }
        runCatching { virtualizerEffect?.release() }
        equalizer = null
        bassBoostEffect = null
        virtualizerEffect = null
        currentSessionId = 0
    }
}
