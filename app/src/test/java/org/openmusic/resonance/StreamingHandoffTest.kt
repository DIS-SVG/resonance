package org.openmusic.resonance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openmusic.resonance.data.StreamingHandoff

class StreamingHandoffTest {
    @Test
    fun linksFor_generatesOfficialLinksIncludingJioSaavnAndSpotify() {
        val links = StreamingHandoff.linksFor("Tere Bina", "A.R. Rahman · Bollywood")
        assertEquals(4, links.size)
        val labels = links.map { it.label }
        assertTrue("Spotify" in labels)
        assertTrue("YouTube Music" in labels)
        assertTrue("JioSaavn" in labels)
        assertTrue("Apple Music" in labels)
        assertTrue(links.first().url.contains("open.spotify.com/search/Tere+Bina"))
        assertTrue(links.first { it.label == "JioSaavn" }.url.contains("jiosaavn.com"))
    }

    @Test
    fun interleave_roundRobinsMultipleCatalogLists() {
        val a = listOf("a1", "a2", "a3")
        val b = listOf("b1")
        val c = listOf("c1", "c2")
        assertEquals(
            listOf("a1", "b1", "c1", "a2", "c2", "a3"),
            StreamingHandoff.interleave(listOf(a, b, c))
        )
    }
}
