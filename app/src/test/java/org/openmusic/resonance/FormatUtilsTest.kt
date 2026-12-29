package org.openmusic.resonance

import org.junit.Assert.assertEquals
import org.junit.Test
import org.openmusic.resonance.data.model.SortOrder
import org.openmusic.resonance.data.model.Track
import org.openmusic.resonance.util.FormatUtils

class FormatUtilsTest {
    @Test
    fun formatDuration_handlesMinutesHoursAndNegativeValues() {
        assertEquals("0:00", FormatUtils.formatDuration(-500L))
        assertEquals("0:19", FormatUtils.formatDuration(19_000L))
        assertEquals("3:05", FormatUtils.formatDuration(185_400L))
        assertEquals("1:02:03", FormatUtils.formatDuration(3_723_000L))
    }

    @Test
    fun formatFrequencyHz_formatsHzAndKhz() {
        assertEquals("60 Hz", FormatUtils.formatFrequencyHz(60))
        assertEquals("910 Hz", FormatUtils.formatFrequencyHz(910))
        assertEquals("1 kHz", FormatUtils.formatFrequencyHz(1000))
        assertEquals("3.6 kHz", FormatUtils.formatFrequencyHz(3600))
        assertEquals("14 kHz", FormatUtils.formatFrequencyHz(14000))
    }

    @Test
    fun formatDecibels_addsSignAndClamps() {
        assertEquals("0.0 dB", FormatUtils.formatDecibels(0f, 12f))
        assertEquals("+6.0 dB", FormatUtils.formatDecibels(0.5f, 12f))
        assertEquals("-12.0 dB", FormatUtils.formatDecibels(-2f, 12f))
    }

    @Test
    fun formatTrackCount_pluralizesProperly() {
        assertEquals("0 tracks", FormatUtils.formatTrackCount(0))
        assertEquals("1 track", FormatUtils.formatTrackCount(1))
        assertEquals("3 tracks", FormatUtils.formatTrackCount(3))
    }

    @Test
    fun filterAndSortTracks_filtersAndSortsByMultipleCriteria() {
        val t1 = Track("1", "Zephyr", "Bono", "Sky", 120_000L, "u1", genre = "Ambient", dateAddedSec = 10)
        val t2 = Track("2", "Amber", "Alice", "Warm", 240_000L, "u2", genre = "Lo-Fi", dateAddedSec = 30)
        val t3 = Track("3", "Cedar", "Alice", "Woods", 180_000L, "u3", genre = "Acoustic", dateAddedSec = 20)
        val list = listOf(t1, t2, t3)

        assertEquals(listOf("2", "3", "1"), FormatUtils.filterAndSortTracks(list, "", SortOrder.TITLE).map { it.id })
        assertEquals(listOf("2", "3", "1"), FormatUtils.filterAndSortTracks(list, "", SortOrder.ARTIST).map { it.id })
        assertEquals(listOf("2", "3", "1"), FormatUtils.filterAndSortTracks(list, "", SortOrder.DURATION).map { it.id })
        assertEquals(listOf("2", "3", "1"), FormatUtils.filterAndSortTracks(list, "", SortOrder.RECENT).map { it.id })
        assertEquals(listOf("2"), FormatUtils.filterAndSortTracks(list, "lo-fi", SortOrder.TITLE).map { it.id })
        assertEquals(listOf("2", "3"), FormatUtils.filterAndSortTracks(list, "alice", SortOrder.TITLE).map { it.id })
    }
}
