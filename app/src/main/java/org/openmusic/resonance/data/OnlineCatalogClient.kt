package org.openmusic.resonance.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.openmusic.resonance.data.model.Track
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class DiscoverSource(val label: String, val subtitle: String) {
    ALL("All Sources", "Search Audius, Archive.org, Radio & iTunes at once"),
    AUDIUS("Full Tracks", "Free full-length songs via Audius"),
    ARCHIVE("Archive.org", "Public-domain audio & live concerts"),
    RADIO("Live Radio", "Worldwide live stations via Radio Browser"),
    JAMENDO("Jamendo CC", "Creative Commons full tracks (BYO client_id)"),
    ITUNES("30s Previews", "Commercial catalog previews via iTunes"),
    SPOTIFY("My Spotify", "Browse your own playlists via OAuth PKCE")
}

/**
 * Fetches free, legal audio catalogs using stdlib [HttpURLConnection] and `org.json`:
 * - Audius: free full-length indie/creator tracks (no key)
 * - Internet Archive: public-domain & live concert MP3 recordings (no key)
 * - Radio Browser: live internet radio streams worldwide (no key)
 * - Jamendo: Creative Commons full-length tracks (optional user-supplied free client_id)
 * - iTunes Search: official 30-second song previews from the commercial catalog (no key)
 */
object OnlineCatalogClient {
    private const val AUDIUS_BASE = "https://api.audius.co/v1"
    private const val AUDIUS_APP_NAME = "resonance"
    private const val ARCHIVE_SEARCH_URL = "https://archive.org/advancedsearch.php"
    private const val ARCHIVE_META_URL = "https://archive.org/metadata"
    private const val ARCHIVE_DOWNLOAD_URL = "https://archive.org/download"
    private const val RADIO_BASE = "https://de1.api.radio-browser.info/json"
    private const val JAMENDO_BASE = "https://api.jamendo.com/v3.0/tracks/"
    private const val ITUNES_BASE = "https://itunes.apple.com/search"

    private const val ACCENT_ORANGE = 0xFFF78522
    private const val ACCENT_SAGE = 0xFFA4C29F
    private const val ACCENT_GREEN = 0xFF175C3C
    private const val ACCENT_RED = 0xFFB42323

    suspend fun fetchAudiusTrending(genre: String? = null, limit: Int = 25): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val genreParam = genre?.takeIf { it.isNotBlank() && it != "All" }
                    ?.let { "&genre=${encode(it)}" } ?: ""
                val raw = httpGet("$AUDIUS_BASE/tracks/trending?app_name=$AUDIUS_APP_NAME&limit=$limit$genreParam")
                parseAudiusTracks(raw)
            }
        }

    suspend fun searchAudius(query: String, limit: Int = 25): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (query.isBlank()) return@runCatching fetchAudiusTrending(limit = limit).getOrThrow()
                val raw = httpGet("$AUDIUS_BASE/tracks/search?query=${encode(query)}&app_name=$AUDIUS_APP_NAME&limit=$limit")
                parseAudiusTracks(raw)
            }
        }

    suspend fun searchInternetArchive(query: String, limit: Int = 20): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val subject = query.trim().ifEmpty { "jazz" }
                val q = "mediatype:audio AND (${subject}) AND format:MP3"
                val url = "$ARCHIVE_SEARCH_URL?q=${encode(q)}&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&fl%5B%5D=year&sort%5B%5D=downloads+desc&rows=$limit&output=json"
                val raw = httpGet(url)
                parseArchiveDocs(raw)
            }
        }

    /** Resolves an Internet Archive identifier into its first playable MP3 stream URL. */
    suspend fun resolveArchiveMp3Url(identifier: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = httpGet("$ARCHIVE_META_URL/${encode(identifier)}")
                val files = JSONObject(raw).optJSONArray("files") ?: JSONArray()
                var firstMp3: String? = null
                for (i in 0 until files.length()) {
                    val f = files.optJSONObject(i) ?: continue
                    val name = f.optString("name")
                    if (name.endsWith(".mp3", ignoreCase = true)) {
                        firstMp3 = "$ARCHIVE_DOWNLOAD_URL/$identifier/${encodePath(name)}"
                        break
                    }
                }
                firstMp3 ?: throw IllegalStateException("No playable MP3 found in archive item")
            }
        }

    suspend fun fetchRadioStations(query: String = "", limit: Int = 25): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = if (query.isBlank()) {
                    "$RADIO_BASE/stations/topvote/$limit"
                } else {
                    "$RADIO_BASE/stations/search?name=${encode(query)}&hidebroken=true&order=votes&reverse=true&limit=$limit"
                }
                val raw = httpGet(url)
                parseRadioStations(raw)
            }
        }

    suspend fun fetchJamendoTracks(
        clientId: String,
        query: String = "",
        limit: Int = 25
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching {
            val cid = clientId.trim()
            if (cid.isEmpty()) throw IllegalStateException("Add your free Jamendo client_id in Settings to unlock Creative Commons tracks.")
            val searchParam = if (query.isNotBlank()) "&search=${encode(query)}" else "&order=popularity_week"
            val url = "$JAMENDO_BASE?client_id=${encode(cid)}&format=json&limit=$limit&audioformat=mp32$searchParam"
            val raw = httpGet(url)
            parseJamendoTracks(raw)
        }
    }

    suspend fun searchItunesPreviews(query: String, limit: Int = 25): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val term = query.trim().ifEmpty { "A.R. Rahman" }
                val raw = httpGet("$ITUNES_BASE?term=${encode(term)}&media=music&entity=song&limit=$limit")
                parseItunesTracks(raw)
            }
        }

    internal fun parseAudiusTracks(rawJson: String): List<Track> {
        val data = JSONObject(rawJson).optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                val userObj = obj.optJSONObject("user")
                val artist = userObj?.optString("name")?.takeIf { it.isNotBlank() } ?: "Independent Artist"
                val genre = obj.optString("genre").takeIf { it.isNotBlank() } ?: "Audius"
                val durationSec = obj.optLong("duration", 0L).coerceAtLeast(0L)
                val artworkObj = obj.optJSONObject("artwork")
                val artworkUrl = artworkObj?.optString("480x480")?.takeIf { it.startsWith("http") }
                    ?: artworkObj?.optString("150x150")?.takeIf { it.startsWith("http") }
                val streamUrl = "$AUDIUS_BASE/tracks/$id/stream?app_name=$AUDIUS_APP_NAME"
                add(
                    Track(
                        id = "audius_$id",
                        title = title,
                        artist = artist,
                        album = "Audius · $genre",
                        durationMs = durationSec * 1000L,
                        uri = streamUrl,
                        artworkUri = artworkUrl,
                        genre = genre,
                        isDemo = false,
                        bpm = 104,
                        accentHex = ACCENT_ORANGE,
                        mimeType = "audio/mpeg",
                        sourceLabel = "FULL",
                        isLiveStream = false,
                        isOnline = true
                    )
                )
            }
        }
    }

    internal fun parseArchiveDocs(rawJson: String): List<Track> {
        val docs = JSONObject(rawJson).optJSONObject("response")?.optJSONArray("docs") ?: JSONArray()
        return buildList {
            for (i in 0 until docs.length()) {
                val obj = docs.optJSONObject(i) ?: continue
                val identifier = obj.optString("identifier").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: identifier
                val rawCreator = obj.opt("creator")
                val creator = when (rawCreator) {
                    is JSONArray -> (0 until rawCreator.length()).joinToString(", ") { rawCreator.optString(it) }
                    is String -> rawCreator
                    else -> ""
                }.ifBlank { "Internet Archive" }
                val year = obj.optString("year").takeIf { it.isNotBlank() }
                add(
                    Track(
                        id = "archive_$identifier",
                        title = title,
                        artist = if (year != null) "$creator · $year" else creator,
                        album = "Internet Archive",
                        durationMs = 0L,
                        // Lazily resolved to the first MP3 on tap via resolveArchiveMp3Url()
                        uri = "archive://$identifier",
                        artworkUri = "https://archive.org/services/img/$identifier",
                        genre = "Public Domain",
                        isDemo = false,
                        bpm = 90,
                        accentHex = ACCENT_SAGE,
                        mimeType = "audio/mpeg",
                        sourceLabel = "ARCHIVE",
                        isLiveStream = false,
                        isOnline = true
                    )
                )
            }
        }
    }

    internal fun parseJamendoTracks(rawJson: String): List<Track> {
        val results = JSONObject(rawJson).optJSONArray("results") ?: JSONArray()
        return buildList {
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val audioUrl = obj.optString("audio").takeIf { it.startsWith("http") } ?: continue
                val title = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                val artist = obj.optString("artist_name").ifBlank { "Jamendo Artist" }
                val album = obj.optString("album_name").ifBlank { "Creative Commons" }
                val durationSec = obj.optLong("duration", 0L).coerceAtLeast(0L)
                val art = obj.optString("image").takeIf { it.startsWith("http") }
                add(
                    Track(
                        id = "jamendo_$id",
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = durationSec * 1000L,
                        uri = audioUrl,
                        artworkUri = art,
                        genre = "Creative Commons",
                        isDemo = false,
                        bpm = 98,
                        accentHex = ACCENT_GREEN,
                        mimeType = "audio/mpeg",
                        sourceLabel = "CC-FULL",
                        isLiveStream = false,
                        isOnline = true
                    )
                )
            }
        }
    }

    internal fun parseRadioStations(rawJson: String): List<Track> {
        val arr = JSONArray(rawJson)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uuid = obj.optString("stationuuid").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name").trim().takeIf { it.isNotBlank() } ?: continue
                val streamUrl = obj.optString("url_resolved").ifBlank { obj.optString("url") }
                if (!streamUrl.startsWith("http")) continue
                val country = obj.optString("country").ifBlank { "Global" }
                val tags = obj.optString("tags").split(",").firstOrNull()?.trim().orEmpty().ifBlank { "Radio" }
                val favicon = obj.optString("favicon").takeIf { it.startsWith("http") }
                add(
                    Track(
                        id = "radio_$uuid",
                        title = name,
                        artist = "$country · $tags",
                        album = "Live Internet Radio",
                        durationMs = 0L,
                        uri = streamUrl,
                        artworkUri = favicon,
                        genre = tags,
                        isDemo = false,
                        bpm = 96,
                        accentHex = ACCENT_RED,
                        mimeType = "audio/mpeg",
                        sourceLabel = "LIVE",
                        isLiveStream = true,
                        isOnline = true
                    )
                )
            }
        }
    }

    internal fun parseItunesTracks(rawJson: String): List<Track> {
        val results = JSONObject(rawJson).optJSONArray("results") ?: JSONArray()
        return buildList {
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val previewUrl = obj.optString("previewUrl").takeIf { it.startsWith("http") } ?: continue
                val trackId = obj.optLong("trackId", 0L)
                if (trackId == 0L) continue
                val title = obj.optString("trackName").takeIf { it.isNotBlank() } ?: continue
                val artist = obj.optString("artistName").ifBlank { "Unknown Artist" }
                val album = obj.optString("collectionName").ifBlank { "Single" }
                val genre = obj.optString("primaryGenreName").ifBlank { "Music" }
                val art = obj.optString("artworkUrl100")
                    .replace("100x100bb", "600x600bb")
                    .takeIf { it.startsWith("http") }
                add(
                    Track(
                        id = "itunes_$trackId",
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = 30_000L,
                        uri = previewUrl,
                        artworkUri = art,
                        genre = genre,
                        isDemo = false,
                        bpm = 100,
                        accentHex = ACCENT_SAGE,
                        mimeType = "audio/mp4",
                        sourceLabel = "30S",
                        isLiveStream = false,
                        isOnline = true
                    )
                )
            }
        }
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 9000
            setRequestProperty("User-Agent", "ResonanceOpenMusicPlayer/1.0")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } } ?: ""
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            return body
        } finally {
            conn.disconnect()
        }
    }

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8")
    private fun encodePath(s: String): String =
        s.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
}
