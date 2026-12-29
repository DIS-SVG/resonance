package org.openmusic.resonance.util

import org.openmusic.resonance.data.model.SortOrder
import org.openmusic.resonance.data.model.Track
import java.util.Locale

object FormatUtils {
    fun formatDuration(durationMs: Long): String {
        val safeSec = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = safeSec / 3600L
        val minutes = (safeSec % 3600L) / 60L
        val seconds = safeSec % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatFrequencyHz(hz: Int): String = when {
        hz >= 1000 -> {
            val khz = hz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()} kHz" else String.format(Locale.US, "%.1f kHz", khz)
        }
        else -> "$hz Hz"
    }

    fun formatDecibels(normalizedLevel: Float, maxDb: Float = 12f): String {
        val db = normalizedLevel.coerceIn(-1f, 1f) * maxDb
        val sign = if (db > 0.05f) "+" else ""
        return String.format(Locale.US, "%s%.1f dB", sign, db)
    }

    fun formatTrackCount(count: Int): String =
        if (count == 1) "1 track" else "$count tracks"

    fun filterAndSortTracks(
        tracks: List<Track>,
        query: String,
        sortOrder: SortOrder
    ): List<Track> {
        val q = query.trim().lowercase(Locale.US)
        val filtered = if (q.isEmpty()) {
            tracks
        } else {
            tracks.filter {
                it.title.lowercase(Locale.US).contains(q) ||
                    it.artist.lowercase(Locale.US).contains(q) ||
                    it.album.lowercase(Locale.US).contains(q) ||
                    it.genre.lowercase(Locale.US).contains(q)
            }
        }
        return when (sortOrder) {
            SortOrder.TITLE -> filtered.sortedBy { it.title.lowercase(Locale.US) }
            SortOrder.ARTIST -> filtered.sortedWith(
                compareBy({ it.artist.lowercase(Locale.US) }, { it.title.lowercase(Locale.US) })
            )
            SortOrder.ALBUM -> filtered.sortedWith(
                compareBy({ it.album.lowercase(Locale.US) }, { it.title.lowercase(Locale.US) })
            )
            SortOrder.DURATION -> filtered.sortedByDescending { it.durationMs }
            SortOrder.RECENT -> filtered.sortedByDescending { it.dateAddedSec }
        }
    }
}
