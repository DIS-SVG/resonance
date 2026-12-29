package org.openmusic.resonance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openmusic.resonance.data.OnlineCatalogClient

class OnlineCatalogClientTest {
    @Test
    fun parseAudiusTracks_extractsMetadataAndStreamUrl() {
        val json = """
            {
              "data": [
                {
                  "id": "abc123",
                  "title": "Sunset Pulse",
                  "genre": "Electronic",
                  "duration": 215,
                  "user": { "name": "Nova Beats" },
                  "artwork": { "480x480": "https://cdn.example.com/art.jpg" }
                }
              ]
            }
        """.trimIndent()
        val tracks = OnlineCatalogClient.parseAudiusTracks(json)
        assertEquals(1, tracks.size)
        val t = tracks.single()
        assertEquals("audius_abc123", t.id)
        assertEquals("Sunset Pulse", t.title)
        assertEquals("Nova Beats", t.artist)
        assertEquals(215_000L, t.durationMs)
        assertEquals("FULL", t.sourceLabel)
        assertTrue(t.isOnline)
        assertFalse(t.isLiveStream)
        assertTrue(t.uri.contains("/tracks/abc123/stream"))
        assertEquals("https://cdn.example.com/art.jpg", t.artworkUri)
    }

    @Test
    fun parseRadioStations_marksLiveStreamAndSkipsInvalidUrls() {
        val json = """
            [
              {
                "stationuuid": "st-1",
                "name": "Lofi Night FM",
                "url_resolved": "https://stream.example.com/lofi.mp3",
                "country": "India",
                "tags": "lofi,chill",
                "favicon": "https://stream.example.com/icon.png"
              },
              {
                "stationuuid": "st-bad",
                "name": "Broken",
                "url_resolved": ""
              }
            ]
        """.trimIndent()
        val stations = OnlineCatalogClient.parseRadioStations(json)
        assertEquals(1, stations.size)
        val s = stations.single()
        assertEquals("radio_st-1", s.id)
        assertEquals("Lofi Night FM", s.title)
        assertEquals("LIVE", s.sourceLabel)
        assertTrue(s.isLiveStream)
        assertTrue(s.isOnline)
    }

    @Test
    fun parseItunesTracks_extracts30sPreviewAndUpgradesArtwork() {
        val json = """
            {
              "results": [
                {
                  "trackId": 98765,
                  "trackName": "Muqabala",
                  "artistName": "A.R. Rahman",
                  "collectionName": "Classic Hits",
                  "primaryGenreName": "Soundtrack",
                  "previewUrl": "https://audio-ssl.itunes.apple.com/preview.m4a",
                  "artworkUrl100": "https://is1-ssl.mzstatic.com/image/100x100bb.jpg"
                }
              ]
            }
        """.trimIndent()
        val tracks = OnlineCatalogClient.parseItunesTracks(json)
        assertEquals(1, tracks.size)
        val t = tracks.single()
        assertEquals("itunes_98765", t.id)
        assertEquals("Muqabala", t.title)
        assertEquals("30S", t.sourceLabel)
        assertEquals(30_000L, t.durationMs)
        assertEquals("https://is1-ssl.mzstatic.com/image/600x600bb.jpg", t.artworkUri)
    }

    @Test
    fun parseArchiveDocs_extractsIdentifierAndLazyUri() {
        val json = """
            {
              "response": {
                "docs": [
                  {
                    "identifier": "DesmondJones2017-05-26",
                    "title": "Live at Bell's Brewery",
                    "creator": "Desmond Jones",
                    "year": "2017"
                  }
                ]
              }
            }
        """.trimIndent()
        val list = OnlineCatalogClient.parseArchiveDocs(json)
        assertEquals(1, list.size)
        val t = list.single()
        assertEquals("archive_DesmondJones2017-05-26", t.id)
        assertEquals("archive://DesmondJones2017-05-26", t.uri)
        assertEquals("ARCHIVE", t.sourceLabel)
        assertEquals("Desmond Jones · 2017", t.artist)
    }

    @Test
    fun parseJamendoTracks_extractsCreativeCommonsStream() {
        val json = """
            {
              "results": [
                {
                  "id": "554433",
                  "name": "Velvet Static",
                  "artist_name": "Kite",
                  "album_name": "Open Sessions",
                  "duration": 182,
                  "audio": "https://mp3d.jamendo.com/track.mp3",
                  "image": "https://usercontent.jamendo.com/cover.jpg"
                }
              ]
            }
        """.trimIndent()
        val list = OnlineCatalogClient.parseJamendoTracks(json)
        assertEquals(1, list.size)
        assertEquals("CC-FULL", list.single().sourceLabel)
        assertEquals(182_000L, list.single().durationMs)
    }

    @Test
    fun spotifyPkceHelper_generatesChallengeAndAuthUrl() {
        val verifier = org.openmusic.resonance.data.SpotifyPkceHelper.generateCodeVerifier()
        val challenge = org.openmusic.resonance.data.SpotifyPkceHelper.codeChallengeS256(verifier)
        assertTrue(verifier.length == 64)
        assertTrue(challenge.isNotBlank())
        assertFalse(challenge.contains("="))
        val url = org.openmusic.resonance.data.SpotifyPkceHelper.buildAuthorizationUrl("demo_client_id", challenge)
        assertTrue(url.startsWith("https://accounts.spotify.com/authorize?"))
        assertTrue(url.contains("code_challenge_method=S256"))
        assertTrue(url.contains("client_id=demo_client_id"))
    }
}
