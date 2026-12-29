package org.openmusic.resonance.data.model

import androidx.annotation.DrawableRes

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: String,
    val artworkUri: String? = null,
    @DrawableRes val artworkResId: Int? = null,
    val genre: String = "Unknown",
    val isDemo: Boolean = false,
    val bpm: Int = 92,
    val accentHex: Long = 0xFFE88D4F,
    val dateAddedSec: Long = 0L,
    val mimeType: String = "audio/wav",
    val sourceLabel: String = "",
    val isLiveStream: Boolean = false,
    val isOnline: Boolean = false
)

data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

enum class RepeatMode {
    OFF, ALL, ONE;

    fun next(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

enum class SortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration"),
    RECENT("Recently Added")
}

enum class ThemeMode(val label: String) {
    DARK("Studio Dark"),
    LIGHT("Paper Light"),
    SYSTEM("System")
}

enum class VisualizerStyle(val label: String) {
    BARS("Spectrum"),
    WAVE("Waveform"),
    RADIAL("Vinyl Pulse")
}

data class EqualizerPreset(
    val id: String,
    val name: String,
    /** Normalized band levels in range [-1f, 1f], mapped to device min..max millibels. */
    val bandLevels: List<Float>,
    val bassBoost: Float = 0f,
    val virtualizer: Float = 0f
)

data class EqualizerBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val level: Float // normalized -1f..1f
)

object EqualizerPresets {
    val DEFAULT_FREQS_HZ = listOf(60, 230, 910, 3600, 14000)

    val FLAT = EqualizerPreset(
        id = "flat",
        name = "Flat",
        bandLevels = listOf(0f, 0f, 0f, 0f, 0f),
        bassBoost = 0f,
        virtualizer = 0f
    )

    val WARM_ANALOG = EqualizerPreset(
        id = "warm",
        name = "Warm Analog",
        bandLevels = listOf(0.32f, 0.20f, 0.05f, -0.08f, -0.15f),
        bassBoost = 0.28f,
        virtualizer = 0.22f
    )

    val BASS_BOOST = EqualizerPreset(
        id = "bass",
        name = "Bass Boost",
        bandLevels = listOf(0.68f, 0.42f, 0.0f, 0.08f, 0.14f),
        bassBoost = 0.65f,
        virtualizer = 0.15f
    )

    val VOCAL_CLARITY = EqualizerPreset(
        id = "vocal",
        name = "Vocal",
        bandLevels = listOf(-0.18f, 0.08f, 0.44f, 0.36f, 0.10f),
        bassBoost = 0.05f,
        virtualizer = 0.30f
    )

    val ACOUSTIC = EqualizerPreset(
        id = "acoustic",
        name = "Acoustic",
        bandLevels = listOf(0.24f, 0.16f, 0.10f, 0.26f, 0.32f),
        bassBoost = 0.18f,
        virtualizer = 0.40f
    )

    val LATE_NIGHT = EqualizerPreset(
        id = "night",
        name = "Late Night",
        bandLevels = listOf(0.38f, 0.10f, -0.16f, -0.10f, 0.06f),
        bassBoost = 0.35f,
        virtualizer = 0.50f
    )

    val ALL = listOf(FLAT, WARM_ANALOG, BASS_BOOST, VOCAL_CLARITY, ACOUSTIC, LATE_NIGHT)

    fun byId(id: String): EqualizerPreset? = ALL.firstOrNull { it.id == id }

    /** Resamples a 5-band preset curve onto an arbitrary device band count (e.g., 5, 7, 10). */
    fun resampleLevels(presetLevels: List<Float>, targetCount: Int): List<Float> {
        if (targetCount <= 0) return emptyList()
        if (presetLevels.isEmpty()) return List(targetCount) { 0f }
        if (presetLevels.size == targetCount) return presetLevels
        if (targetCount == 1) return listOf(presetLevels[presetLevels.size / 2])
        return List(targetCount) { idx ->
            val pos = idx.toFloat() / (targetCount - 1) * (presetLevels.size - 1)
            val low = pos.toInt().coerceIn(0, presetLevels.size - 1)
            val high = (low + 1).coerceIn(0, presetLevels.size - 1)
            val frac = pos - low
            (presetLevels[low] * (1f - frac) + presetLevels[high] * frac).coerceIn(-1f, 1f)
        }
    }
}

data class SleepTimerOption(val label: String, val minutes: Int) {
    companion object {
        val OPTIONS = listOf(
            SleepTimerOption("Off", 0),
            SleepTimerOption("5 min", 5),
            SleepTimerOption("15 min", 15),
            SleepTimerOption("30 min", 30),
            SleepTimerOption("60 min", 60)
        )
    }
}
