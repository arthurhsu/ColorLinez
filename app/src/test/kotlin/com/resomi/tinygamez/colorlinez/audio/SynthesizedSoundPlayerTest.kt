package com.resomi.tinygamez.colorlinez.audio

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SynthesizedSoundPlayerTest {
    private class FakeAudioTrack(
        val sampleCount: Int,
    ) : PcmAudioTrack {
        var replayCount: Int = 0
        var stopCount: Int = 0
        var releaseCount: Int = 0

        override fun replay() {
            replayCount++
        }

        override fun stopSafely() {
            stopCount++
        }

        override fun releaseSafely() {
            releaseCount++
        }
    }

    private class FakeTrackFactory(
        private val minBytes: Int = 4096,
        private val failCreation: Boolean = false,
    ) : PcmAudioTrackFactory {
        val createdTracks = mutableListOf<FakeAudioTrack>()

        override fun minBufferBytes(): Int = minBytes

        override fun createStaticTrack(samples: ShortArray): PcmAudioTrack? {
            if (failCreation) return null
            val track = FakeAudioTrack(samples.size)
            createdTracks.add(track)
            return track
        }
    }

    @Test
    fun play_reusesCachedTrackAcrossRepeatedHopsAndCapsPoolAtTen() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val factory = FakeTrackFactory(minBytes = 4096)
        val player = SynthesizedSoundPlayer(factory, dispatcher)

        repeat(14) { player.play(SoundCue.HOP) }
        for (cue in SoundCue.entries) {
            player.play(cue)
        }
        for (count in 5..12) {
            player.playClear(count)
        }
        testScheduler.advanceUntilIdle()

        assertEquals(SynthesizedSoundPlayer.MAX_POOL_SIZE, factory.createdTracks.size)
        assertEquals(15, factory.createdTracks.first().replayCount)
        assertTrue(factory.createdTracks.all { it.sampleCount * 2 >= 4096 })
        player.release()
        testScheduler.advanceUntilIdle()
    }

    @Test
    fun setMuted_suppressesPlaybackAndStopsActiveTracks() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val factory = FakeTrackFactory()
        val player = SynthesizedSoundPlayer(factory, dispatcher)

        player.play(SoundCue.HIGH_SCORE_FANFARE)
        testScheduler.advanceUntilIdle()
        assertEquals(1, factory.createdTracks.single().replayCount)

        player.setMuted(true)
        player.play(SoundCue.SELECT)
        testScheduler.advanceUntilIdle()

        assertEquals(1, factory.createdTracks.size)
        assertEquals(1, factory.createdTracks.single().stopCount)

        player.setMuted(false)
        player.play(SoundCue.SELECT)
        testScheduler.advanceUntilIdle()
        assertEquals(2, factory.createdTracks.size)
        assertEquals(1, factory.createdTracks[1].replayCount)

        player.release()
        testScheduler.advanceUntilIdle()
    }

    @Test
    fun cancelAll_dropsPendingQueuedPlaysAndStopsPooledTracks() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val factory = FakeTrackFactory()
        val player = SynthesizedSoundPlayer(factory, dispatcher)

        player.play(SoundCue.SELECT)
        testScheduler.advanceUntilIdle()

        player.play(SoundCue.HIGH_SCORE_FANFARE)
        player.cancelAll()
        testScheduler.advanceUntilIdle()

        // Queued fanfare was dropped by generation bump; existing SELECT track was stopped.
        assertEquals(1, factory.createdTracks.size)
        assertEquals(1, factory.createdTracks.single().stopCount)

        player.release()
        testScheduler.advanceUntilIdle()
    }

    @Test
    fun release_releasesAllTracksOnceAndIgnoresSubsequentCalls() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val factory = FakeTrackFactory()
        val player = SynthesizedSoundPlayer(factory, dispatcher)

        player.play(SoundCue.SELECT)
        player.playClear(6)
        testScheduler.advanceUntilIdle()

        player.release()
        player.release()
        player.play(SoundCue.HOP)
        player.cancelAll()
        testScheduler.advanceUntilIdle()

        assertEquals(2, factory.createdTracks.size)
        assertTrue(factory.createdTracks.all { it.releaseCount == 1 })
    }

    @Test
    fun play_toleratesFailedTrackCreationWithoutThrowing() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val factory = FakeTrackFactory(failCreation = true)
        val player = SynthesizedSoundPlayer(factory, dispatcher)

        player.play(SoundCue.SELECT)
        player.playClear(5)
        player.cancelAll()
        player.release()
        testScheduler.advanceUntilIdle()

        assertTrue(factory.createdTracks.isEmpty())
    }
}
