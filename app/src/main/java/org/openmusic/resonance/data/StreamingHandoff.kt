package org.openmusic.resonance.data

import java.net.URLEncoder

data class StreamingHandoffLink(
    val label: String,
    val url: String
)

/**
 * Generates legal one-tap search/handoff URLs to official streaming apps so users
 * can listen to full-length commercial songs on their preferred platform.
 */
object StreamingHandoff {
    fun linksFor(title: String, artist: String): List<StreamingHandoffLink> {
        val cleanArtist = artist
            .substringBefore("·")
            .replace("Unknown Artist", "", ignoreCase = true)
            .trim()
        val query = "$title $cleanArtist".trim()
        val encoded = URLEncoder.encode(query, "UTF-8")
        return listOf(
            StreamingHandoffLink("Spotify", "https://open.spotify.com/search/$encoded"),
            StreamingHandoffLink("YouTube Music", "https://music.youtube.com/search?q=$encoded"),
            StreamingHandoffLink("JioSaavn", "https://www.jiosaavn.com/search/song/$encoded"),
            StreamingHandoffLink("Apple Music", "https://music.apple.com/search?term=$encoded")
        )
    }

    /**
     * Round-robin interleaves results from multiple catalogs so a unified "All Sources"
     * query surfaces full tracks, live radio, public-domain recordings, and previews together.
     */
    fun <T> interleave(lists: List<List<T>>): List<T> {
        val maxLen = lists.maxOfOrNull { it.size } ?: return emptyList()
        return buildList {
            for (i in 0 until maxLen) {
                for (list in lists) {
                    if (i < list.size) add(list[i])
                }
            }
        }
    }
}
