package org.openmusic.resonance.data

import org.json.JSONArray
import org.json.JSONObject
import org.openmusic.resonance.data.model.Playlist
import java.io.File
import java.util.UUID

data class LibraryState(
    val playlists: List<Playlist> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val recentIds: List<String> = emptyList()
)

/**
 * Lightweight, zero-dependency JSON persistence for playlists, favorites, and listening history.
 * Accepts a plain [File] so it can be unit-tested cleanly on the JVM.
 */
class LibraryRepository(private val file: File) {

    fun load(): LibraryState {
        if (!file.exists()) return LibraryState()
        return runCatching {
            val raw = file.readText()
            if (raw.isBlank()) return LibraryState()
            decode(raw)
        }.getOrDefault(LibraryState())
    }

    fun save(state: LibraryState) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(encode(state))
        if (!tmp.renameTo(file)) {
            file.writeText(encode(state))
            tmp.delete()
        }
    }

    fun createPlaylist(state: LibraryState, name: String, initialTrackIds: List<String> = emptyList()): LibraryState {
        val cleanName = name.trim().ifEmpty { return state }
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            trackIds = initialTrackIds.distinct()
        )
        return state.copy(playlists = state.playlists + playlist).also(::save)
    }

    fun renamePlaylist(state: LibraryState, playlistId: String, newName: String): LibraryState {
        val cleanName = newName.trim().ifEmpty { return state }
        return state.copy(
            playlists = state.playlists.map {
                if (it.id == playlistId) it.copy(name = cleanName) else it
            }
        ).also(::save)
    }

    fun deletePlaylist(state: LibraryState, playlistId: String): LibraryState {
        return state.copy(playlists = state.playlists.filterNot { it.id == playlistId }).also(::save)
    }

    fun addTrackToPlaylist(state: LibraryState, playlistId: String, trackId: String): LibraryState {
        return state.copy(
            playlists = state.playlists.map { playlist ->
                if (playlist.id == playlistId && trackId !in playlist.trackIds) {
                    playlist.copy(trackIds = playlist.trackIds + trackId)
                } else {
                    playlist
                }
            }
        ).also(::save)
    }

    fun removeTrackFromPlaylist(state: LibraryState, playlistId: String, trackId: String): LibraryState {
        return state.copy(
            playlists = state.playlists.map { playlist ->
                if (playlist.id == playlistId) {
                    playlist.copy(trackIds = playlist.trackIds.filterNot { it == trackId })
                } else {
                    playlist
                }
            }
        ).also(::save)
    }

    fun toggleFavorite(state: LibraryState, trackId: String): LibraryState {
        val updated = if (trackId in state.favoriteIds) {
            state.favoriteIds - trackId
        } else {
            state.favoriteIds + trackId
        }
        return state.copy(favoriteIds = updated).also(::save)
    }

    fun recordRecent(state: LibraryState, trackId: String, maxItems: Int = 25): LibraryState {
        val updated = (listOf(trackId) + state.recentIds.filterNot { it == trackId }).take(maxItems)
        return state.copy(recentIds = updated).also(::save)
    }

    fun seedDefaultsIfEmpty(state: LibraryState, demoTrackIds: List<String>): LibraryState {
        if (state.playlists.isNotEmpty() || demoTrackIds.isEmpty()) return state
        val starter = Playlist(
            id = "starter_late_night",
            name = "Late Night Sessions",
            trackIds = demoTrackIds
        )
        return state.copy(
            playlists = listOf(starter),
            favoriteIds = setOf(demoTrackIds.first())
        ).also(::save)
    }

    internal fun encode(state: LibraryState): String {
        val root = JSONObject()
        val playlistsArr = JSONArray()
        state.playlists.forEach { playlist ->
            val obj = JSONObject().apply {
                put("id", playlist.id)
                put("name", playlist.name)
                put("createdAtMs", playlist.createdAtMs)
                put("trackIds", JSONArray(playlist.trackIds))
            }
            playlistsArr.put(obj)
        }
        root.put("playlists", playlistsArr)
        root.put("favoriteIds", JSONArray(state.favoriteIds.toList()))
        root.put("recentIds", JSONArray(state.recentIds))
        return root.toString(2)
    }

    internal fun decode(raw: String): LibraryState {
        val root = JSONObject(raw)
        val playlistsArr = root.optJSONArray("playlists") ?: JSONArray()
        val playlists = buildList {
            for (i in 0 until playlistsArr.length()) {
                val obj = playlistsArr.optJSONObject(i) ?: continue
                val idsArr = obj.optJSONArray("trackIds") ?: JSONArray()
                val trackIds = buildList {
                    for (j in 0 until idsArr.length()) {
                        val id = idsArr.optString(j)
                        if (id.isNotBlank()) add(id)
                    }
                }
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isNotBlank() && name.isNotBlank()) {
                    add(
                        Playlist(
                            id = id,
                            name = name,
                            trackIds = trackIds,
                            createdAtMs = obj.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }
        }
        val favArr = root.optJSONArray("favoriteIds") ?: JSONArray()
        val favs = buildSet {
            for (i in 0 until favArr.length()) {
                val id = favArr.optString(i)
                if (id.isNotBlank()) add(id)
            }
        }
        val recentArr = root.optJSONArray("recentIds") ?: JSONArray()
        val recents = buildList {
            for (i in 0 until recentArr.length()) {
                val id = recentArr.optString(i)
                if (id.isNotBlank()) add(id)
            }
        }
        return LibraryState(playlists = playlists, favoriteIds = favs, recentIds = recents)
    }
}
