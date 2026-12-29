package org.openmusic.resonance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.openmusic.resonance.data.model.EqualizerPresets
import org.openmusic.resonance.data.model.RepeatMode

class EqualizerPresetsTest {
    @Test
    fun repeatMode_cyclesOffAllOneOff() {
        assertEquals(RepeatMode.ALL, RepeatMode.OFF.next())
        assertEquals(RepeatMode.ONE, RepeatMode.ALL.next())
        assertEquals(RepeatMode.OFF, RepeatMode.ONE.next())
    }

    @Test
    fun resampleLevels_interpolatesAcrossBandCounts() {
        val curve = listOf(-1f, 0f, 1f)
        val same = EqualizerPresets.resampleLevels(curve, 3)
        assertEquals(curve, same)

        val five = EqualizerPresets.resampleLevels(curve, 5)
        assertEquals(5, five.size)
        assertEquals(-1f, five[0], 0.001f)
        assertEquals(-0.5f, five[1], 0.001f)
        assertEquals(0f, five[2], 0.001f)
        assertEquals(0.5f, five[3], 0.001f)
        assertEquals(1f, five[4], 0.001f)

        val single = EqualizerPresets.resampleLevels(curve, 1)
        assertEquals(listOf(0f), single)
    }

    @Test
    fun presetsContainWarmAnalogAndByIdLookupWorks() {
        val warm = EqualizerPresets.byId("warm")
        assertNotNull(warm)
        assertEquals("Warm Analog", warm?.name)
        assertEquals(5, warm?.bandLevels?.size)
    }
}
