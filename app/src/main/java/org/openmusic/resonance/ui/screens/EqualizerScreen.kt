package org.openmusic.resonance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.openmusic.resonance.data.model.EqualizerPreset
import org.openmusic.resonance.data.model.EqualizerPresets
import org.openmusic.resonance.data.model.VisualizerStyle
import org.openmusic.resonance.playback.EqualizerUiState
import org.openmusic.resonance.playback.VisualizerFrame
import org.openmusic.resonance.ui.components.AudioVisualizer
import org.openmusic.resonance.util.FormatUtils

@Composable
fun EqualizerScreen(
    eqState: EqualizerUiState,
    visualizerFrame: VisualizerFrame,
    visualizerStyle: VisualizerStyle,
    playbackSpeed: Float,
    accentColor: Color,
    hasLiveVizPermission: Boolean,
    onRequestMicForVisualizer: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandLevelChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onVirtualizerChange: (Float) -> Unit,
    onVisualizerStyleChange: (VisualizerStyle) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 160.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (eqState.hardwareAttached) "Hardware AudioFX active" else "Software curve active",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = eqState.enabled, onCheckedChange = onToggleEnabled)
            }
        }

        // Live visualizer preview card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AudioVisualizer(
                        frame = visualizerFrame,
                        style = visualizerStyle,
                        accentColor = accentColor,
                        secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VisualizerStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = visualizerStyle == style,
                                    onClick = { onVisualizerStyleChange(style) },
                                    label = { Text(style.label) }
                                )
                            }
                        }
                    }
                    if (!hasLiveVizPermission) {
                        OutlinedButton(
                            onClick = onRequestMicForVisualizer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enable Live Hardware FFT Visualizer")
                        }
                    } else {
                        Text(
                            text = if (visualizerFrame.isLiveHardware) "Live FFT capture enabled" else "Audio-reactive mode (plays with audio)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Preset strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Presets", style = MaterialTheme.typography.titleLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EqualizerPresets.ALL, key = { it.id }) { preset ->
                        FilterChip(
                            selected = eqState.selectedPresetId == preset.id,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.name) },
                            enabled = eqState.enabled
                        )
                    }
                }
            }
        }

        // Frequency bands card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Frequency Bands", style = MaterialTheme.typography.titleMedium)
                    eqState.bands.forEach { band ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = FormatUtils.formatFrequencyHz(band.centerFreqHz),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = FormatUtils.formatDecibels(band.level, eqState.maxDb),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (eqState.enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Slider(
                                value = band.level,
                                onValueChange = { onBandLevelChange(band.index, it) },
                                valueRange = -1f..1f,
                                enabled = eqState.enabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = accentColor,
                                    activeTrackColor = accentColor
                                )
                            )
                        }
                    }
                }
            }
        }

        // Spatial & Bass shaping
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Tone & Space", style = MaterialTheme.typography.titleMedium)
                    EffectSliderRow(
                        label = "Bass Boost",
                        valueText = "${(eqState.bassBoost * 100).toInt()}%",
                        value = eqState.bassBoost,
                        enabled = eqState.enabled,
                        accentColor = accentColor,
                        onValueChange = onBassBoostChange
                    )
                    EffectSliderRow(
                        label = "Spatial Virtualizer",
                        valueText = "${(eqState.virtualizer * 100).toInt()}%",
                        value = eqState.virtualizer,
                        enabled = eqState.enabled,
                        accentColor = accentColor,
                        onValueChange = onVirtualizerChange
                    )
                    Spacer(Modifier.height(2.dp))
                    EffectSliderRow(
                        label = "Playback Speed",
                        valueText = String.format(java.util.Locale.US, "%.2fx", playbackSpeed),
                        value = playbackSpeed,
                        valueRange = 0.5f..2.0f,
                        enabled = true,
                        accentColor = accentColor,
                        onValueChange = { v -> onPlaybackSpeedChange(((v * 20).toInt() / 20f).coerceIn(0.5f, 2.0f)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectSliderRow(
    label: String,
    valueText: String,
    value: Float,
    enabled: Boolean,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                valueText,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor
            )
        )
    }
}
