package com.resomi.tinygamez.colorlinez.audio

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneSynthesizerTest {
    @Test
    fun synthesize_allCuesProduceNonSilentClickFreeWaveforms() {
        for (cue in SoundCue.entries) {
            val pcm = ToneSynthesizer.synthesize(cue)
            assertTrue("Cue $cue must be non-empty", pcm.isNotEmpty())
            assertEquals("Attack envelope for $cue must start at zero", 0.toShort(), pcm.first())
            assertTrue(
                "Cue $cue must contain audible non-zero energy",
                pcm.any { abs(it.toInt()) > 500 },
            )
        }
    }

    @Test
    fun synthesize_zeroPadsShortHopCueToMeetMinBufferBytes() {
        val natural = ToneSynthesizer.synthesize(SoundCue.HOP, minBufferBytes = 0)
        // 35 ms at 44.1 kHz = 1543 samples (3086 bytes), smaller than typical 4096-byte minBuffer
        assertEquals(1543, natural.size)

        val padded = ToneSynthesizer.synthesize(SoundCue.HOP, minBufferBytes = 4097)
        // 4097 bytes rounds up to 2049 samples = 4098 bytes (even 16-bit frame alignment)
        assertEquals(2049, padded.size)
        assertTrue(padded.size * ToneSynthesizer.BYTES_PER_SAMPLE >= 4097)
        for (i in natural.size until padded.size) {
            assertEquals("Trailing padding sample $i must be silence", 0.toShort(), padded[i])
        }
    }

    @Test
    fun clearTierIndex_clampsBelowFiveAndAboveNine() {
        assertEquals(0, ToneSynthesizer.clearTierIndex(0))
        assertEquals(0, ToneSynthesizer.clearTierIndex(5))
        assertEquals(1, ToneSynthesizer.clearTierIndex(6))
        assertEquals(2, ToneSynthesizer.clearTierIndex(7))
        assertEquals(3, ToneSynthesizer.clearTierIndex(8))
        assertEquals(4, ToneSynthesizer.clearTierIndex(9))
        assertEquals(4, ToneSynthesizer.clearTierIndex(15))
    }

    @Test
    fun synthesizeClear_scalesPitchAcrossTiersAndClampsHighCounts() {
        val tier5 = ToneSynthesizer.synthesizeClear(5)
        val tier6 = ToneSynthesizer.synthesizeClear(6)
        val tier9 = ToneSynthesizer.synthesizeClear(9)
        val tier14 = ToneSynthesizer.synthesizeClear(14)

        assertFalse(tier5.contentEquals(tier6))
        assertFalse(tier6.contentEquals(tier9))
        assertTrue(tier9.contentEquals(tier14))
    }

    @Test
    fun synthesize_fanfareHasExpected535msDuration() {
        val fanfare = ToneSynthesizer.synthesize(SoundCue.HIGH_SCORE_FANFARE)
        val expectedSamples = (535 * ToneSynthesizer.SAMPLE_RATE_HZ) / 1000
        assertEquals(expectedSamples, fanfare.size)
    }
}
