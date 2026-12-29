package org.openmusic.resonance.data

import android.content.Context
import org.openmusic.resonance.data.model.EqualizerPresets
import org.openmusic.resonance.data.model.RepeatMode
import org.openmusic.resonance.data.model.SortOrder
import org.openmusic.resonance.data.model.ThemeMode
import org.openmusic.resonance.data.model.VisualizerStyle

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.BARS,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val showDemoTracks: Boolean = true,
    val eqEnabled: Boolean = true,
    val eqPresetId: String = EqualizerPresets.WARM_ANALOG.id,
    val eqBandLevels: List<Float> = EqualizerPresets.WARM_ANALOG.bandLevels,
    val bassBoost: Float = EqualizerPresets.WARM_ANALOG.bassBoost,
    val virtualizer: Float = EqualizerPresets.WARM_ANALOG.virtualizer,
    val playbackSpeed: Float = 1.0f,
    val jamendoClientId: String = "",
    val spotifyClientId: String = ""
)

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("resonance_prefs", Context.MODE_PRIVATE)

    fun load(): AppPreferences {
        val levelsRaw = prefs.getString("eq_band_levels", null)
        val parsedLevels = levelsRaw
            ?.split(",")
            ?.mapNotNull { it.toFloatOrNull()?.coerceIn(-1f, 1f) }
            ?.takeIf { it.isNotEmpty() }
            ?: EqualizerPresets.WARM_ANALOG.bandLevels

        return AppPreferences(
            themeMode = enumOrDefault(prefs.getString("theme_mode", null), ThemeMode.DARK),
            visualizerStyle = enumOrDefault(prefs.getString("visualizer_style", null), VisualizerStyle.BARS),
            sortOrder = enumOrDefault(prefs.getString("sort_order", null), SortOrder.TITLE),
            shuffleEnabled = prefs.getBoolean("shuffle_enabled", false),
            repeatMode = enumOrDefault(prefs.getString("repeat_mode", null), RepeatMode.ALL),
            showDemoTracks = prefs.getBoolean("show_demo_tracks", true),
            eqEnabled = prefs.getBoolean("eq_enabled", true),
            eqPresetId = prefs.getString("eq_preset_id", EqualizerPresets.WARM_ANALOG.id)
                ?: EqualizerPresets.WARM_ANALOG.id,
            eqBandLevels = parsedLevels,
            bassBoost = prefs.getFloat("bass_boost", EqualizerPresets.WARM_ANALOG.bassBoost).coerceIn(0f, 1f),
            virtualizer = prefs.getFloat("virtualizer", EqualizerPresets.WARM_ANALOG.virtualizer).coerceIn(0f, 1f),
            playbackSpeed = prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 2.0f),
            jamendoClientId = prefs.getString("jamendo_client_id", "") ?: "",
            spotifyClientId = prefs.getString("spotify_client_id", "") ?: ""
        )
    }

    fun save(p: AppPreferences) {
        prefs.edit()
            .putString("theme_mode", p.themeMode.name)
            .putString("visualizer_style", p.visualizerStyle.name)
            .putString("sort_order", p.sortOrder.name)
            .putBoolean("shuffle_enabled", p.shuffleEnabled)
            .putString("repeat_mode", p.repeatMode.name)
            .putBoolean("show_demo_tracks", p.showDemoTracks)
            .putBoolean("eq_enabled", p.eqEnabled)
            .putString("eq_preset_id", p.eqPresetId)
            .putString("eq_band_levels", p.eqBandLevels.joinToString(","))
            .putFloat("bass_boost", p.bassBoost)
            .putFloat("virtualizer", p.virtualizer)
            .putFloat("playback_speed", p.playbackSpeed)
            .putString("jamendo_client_id", p.jamendoClientId)
            .putString("spotify_client_id", p.spotifyClientId)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}
