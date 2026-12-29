package org.openmusic.resonance.data

import android.content.Context
import org.openmusic.resonance.R
import org.openmusic.resonance.data.model.Track

/**
 * Provides bundled, original, royalty-free stereo WAV tracks synthesized by
 * `tools/generate_demo_tracks.py`, so Resonance is immediately playable on first launch.
 */
object DemoTrackProvider {
    fun getDemoTracks(context: Context): List<Track> {
        val pkg = context.packageName
        return listOf(
            Track(
                id = "demo_amber_drift",
                title = "Amber Drift",
                artist = "Resonance Studio",
                album = "Open Waves Vol. I",
                durationMs = 20_000L,
                uri = "android.resource://$pkg/${R.raw.amber_drift}",
                artworkResId = R.drawable.cover_amber_drift,
                genre = "Ambient",
                isDemo = true,
                bpm = 72,
                accentHex = 0xFFE88D4F,
                dateAddedSec = 1_700_000_300L,
                mimeType = "audio/wav"
            ),
            Track(
                id = "demo_midnight_cassette",
                title = "Midnight Cassette",
                artist = "Resonance Studio",
                album = "Open Waves Vol. I",
                durationMs = 19_000L,
                uri = "android.resource://$pkg/${R.raw.midnight_cassette}",
                artworkResId = R.drawable.cover_midnight_cassette,
                genre = "Lo-Fi",
                isDemo = true,
                bpm = 82,
                accentHex = 0xFF6EA3B8,
                dateAddedSec = 1_700_000_200L,
                mimeType = "audio/wav"
            ),
            Track(
                id = "demo_pine_echo",
                title = "Pine Echo",
                artist = "Resonance Studio",
                album = "Open Waves Vol. I",
                durationMs = 20_000L,
                uri = "android.resource://$pkg/${R.raw.pine_echo}",
                artworkResId = R.drawable.cover_pine_echo,
                genre = "Acoustic",
                isDemo = true,
                bpm = 88,
                accentHex = 0xFF8AA882,
                dateAddedSec = 1_700_000_100L,
                mimeType = "audio/wav"
            )
        )
    }
}
