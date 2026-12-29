package org.openmusic.resonance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.openmusic.resonance.BuildConfig
import org.openmusic.resonance.data.model.ThemeMode
import org.openmusic.resonance.data.model.VisualizerStyle

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    visualizerStyle: VisualizerStyle,
    showDemoTracks: Boolean,
    localTrackCount: Int,
    jamendoClientId: String,
    spotifyClientId: String,
    onThemeModeChange: (ThemeMode) -> Unit,
    onVisualizerStyleChange: (VisualizerStyle) -> Unit,
    onToggleDemoTracks: (Boolean) -> Unit,
    onSaveCatalogKeys: (String, String) -> Unit,
    onConnectSpotify: (String) -> Unit,
    onRescanLibrary: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var jamendoDraft by androidx.compose.runtime.remember(jamendoClientId) {
        androidx.compose.runtime.mutableStateOf(jamendoClientId)
    }
    var spotifyDraft by androidx.compose.runtime.remember(spotifyClientId) {
        androidx.compose.runtime.mutableStateOf(spotifyClientId)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 160.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "SETTINGS",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Appearance, catalog keys, and open-source licenses",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("APPEARANCE", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text("DEFAULT VISUALIZER", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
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
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("OPTIONAL CATALOG KEYS", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Stored locally on device — zero embedded secrets or tracking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = jamendoDraft,
                        onValueChange = { jamendoDraft = it },
                        label = { Text("Jamendo client_id (Creative Commons)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = spotifyDraft,
                        onValueChange = { spotifyDraft = it },
                        label = { Text("Spotify Client ID (OAuth PKCE)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        androidx.compose.material3.Button(
                            onClick = { onSaveCatalogKeys(jamendoDraft.trim(), spotifyDraft.trim()) },
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("SAVE KEYS")
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveCatalogKeys(jamendoDraft.trim(), spotifyDraft.trim())
                                onConnectSpotify(spotifyDraft.trim())
                            },
                            enabled = spotifyDraft.isNotBlank(),
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("SPOTIFY LOGIN")
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("LIBRARY", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show bundled demo tracks", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Three original 44.1 kHz stereo WAV tracks built into the app",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = showDemoTracks, onCheckedChange = onToggleDemoTracks)
                    }
                    Text(
                        text = "Detected local tracks: $localTrackCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onRescanLibrary, shape = RoundedCornerShape(0.dp), modifier = Modifier.weight(1f)) {
                            Text("Rescan device")
                        }
                        OutlinedButton(onClick = onClearHistory, shape = RoundedCornerShape(0.dp), modifier = Modifier.weight(1f)) {
                            Text("Clear history")
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ABOUT RESONANCE", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} · Free & Open Source",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Zero ads, zero tracking. Lyrics via LRCLIB (+ auto-generated fallback), public-domain companion video via Archive.org, streaming via Audius / Radio Browser / Jamendo / iTunes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "License: MIT OR Apache-2.0 OR GPL-3.0-only",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
