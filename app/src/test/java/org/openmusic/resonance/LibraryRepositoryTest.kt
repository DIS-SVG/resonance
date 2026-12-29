package org.openmusic.resonance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openmusic.resonance.data.LibraryRepository
import org.openmusic.resonance.data.LibraryState
import java.io.File
import kotlin.io.path.createTempDirectory

class LibraryRepositoryTest {

    private fun tempRepo(): Pair<LibraryRepository, File> {
        val dir = createTempDirectory("resonance_test").toFile()
        val file = File(dir, "library.json")
        return LibraryRepository(file) to dir
    }

    @Test
    fun playlistCrudAndPersistenceRoundTrip() {
        val (repo, dir) = tempRepo()
        try {
            var state = LibraryState()
            state = repo.createPlaylist(state, "Morning Calm", listOf("t1"))
            val id = state.playlists.single().id
            state = repo.addTrackToPlaylist(state, id, "t2")
            // Adding duplicate should be ignored
            state = repo.addTrackToPlaylist(state, id, "t2")
            assertEquals(listOf("t1", "t2"), state.playlists.single().trackIds)

            state = repo.renamePlaylist(state, id, "Golden Morning")
            assertEquals("Golden Morning", state.playlists.single().name)

            val reloaded = repo.load()
            assertEquals(1, reloaded.playlists.size)
            assertEquals("Golden Morning", reloaded.playlists.single().name)
            assertEquals(listOf("t1", "t2"), reloaded.playlists.single().trackIds)

            state = repo.removeTrackFromPlaylist(reloaded, id, "t1")
            assertEquals(listOf("t2"), state.playlists.single().trackIds)

            state = repo.deletePlaylist(state, id)
            assertTrue(repo.load().playlists.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun favoritesRecentAndSeedingWorkCorrectly() {
        val (repo, dir) = tempRepo()
        try {
            var state = repo.seedDefaultsIfEmpty(LibraryState(), listOf("d1", "d2", "d3"))
            assertEquals(1, state.playlists.size)
            assertTrue("d1" in state.favoriteIds)

            state = repo.toggleFavorite(state, "d1")
            assertFalse("d1" in state.favoriteIds)

            state = repo.recordRecent(state, "d1")
            state = repo.recordRecent(state, "d2")
            state = repo.recordRecent(state, "d1")
            assertEquals(listOf("d1", "d2"), state.recentIds)

            val reloaded = repo.load()
            assertEquals(listOf("d1", "d2"), reloaded.recentIds)
            assertEquals(state.playlists.size, reloaded.playlists.size)
        } finally {
            dir.deleteRecursively()
        }
    }
}
