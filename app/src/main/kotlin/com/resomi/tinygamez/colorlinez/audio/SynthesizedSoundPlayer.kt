package com.resomi.tinygamez.colorlinez.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Thin static-track seam allowing JVM unit testing without Android audio framework mocks. */
internal interface PcmAudioTrack {
    fun replay()

    fun stopSafely()

    fun releaseSafely()
}

/** Factory creating static PCM audio tracks and querying hardware minimum buffer size. */
internal interface PcmAudioTrackFactory {
    fun minBufferBytes(): Int

    fun createStaticTrack(samples: ShortArray): PcmAudioTrack?
}

internal object AndroidPcmAudioTrackFactory : PcmAudioTrackFactory {
    override fun minBufferBytes(): Int = runCatching {
        AudioTrack.getMinBufferSize(
            ToneSynthesizer.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
    }.getOrDefault(0).coerceAtLeast(0)

    override fun createStaticTrack(samples: ShortArray): PcmAudioTrack? = runCatching {
        val byteCount = samples.size * ToneSynthesizer.BYTES_PER_SAMPLE
        if (byteCount <= 0) return null

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(ToneSynthesizer.SAMPLE_RATE_HZ)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(byteCount)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            return null
        }

        val written = track.write(samples, 0, samples.size)
        if (written <= 0) {
            runCatching { track.release() }
            return null
        }

        AndroidStaticAudioTrack(track)
    }.getOrNull()
}

private class AndroidStaticAudioTrack(
    private val track: AudioTrack,
) : PcmAudioTrack {
    override fun replay() {
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
                track.stop()
            } else if (track.playState == AudioTrack.PLAYSTATE_PAUSED) {
                track.stop()
            }
            track.reloadStaticData()
            track.play()
        }
    }

    override fun stopSafely() {
        runCatching {
            if (track.playState != AudioTrack.PLAYSTATE_STOPPED) {
                track.pause()
                track.stop()
            }
        }
    }

    override fun releaseSafely() {
        runCatching {
            if (track.playState != AudioTrack.PLAYSTATE_STOPPED) {
                track.pause()
                track.stop()
            }
            track.release()
        }
    }
}

/**
 * Pooled static-buffer [SoundEffectsPlayer] serialized onto a single-threaded dispatcher.
 * Lazily caches at most 10 static tracks (5 base cues + 5 clamped clear tiers) and safely
 * tolerates audio-less environments.
 */
class SynthesizedSoundPlayer internal constructor(
    private val trackFactory: PcmAudioTrackFactory,
    dispatcher: CoroutineDispatcher,
) : SoundEffectsPlayer {
    @OptIn(ExperimentalCoroutinesApi::class)
    constructor() : this(
        trackFactory = AndroidPcmAudioTrackFactory,
        dispatcher = Dispatchers.IO.limitedParallelism(1),
    )

    private sealed interface CueKey {
        data class Base(val cue: SoundCue) : CueKey

        data class ClearTier(val tierIndex: Int) : CueKey
    }

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val muted = AtomicBoolean(false)
    private val released = AtomicBoolean(false)
    private val playbackGeneration = AtomicLong(0L)

    // Accessed exclusively on the single-threaded serialized dispatcher.
    private val trackPool = HashMap<CueKey, PcmAudioTrack>(MAX_POOL_SIZE)
    private var cachedMinBufferBytes: Int? = null

    override fun play(cue: SoundCue) {
        enqueuePlay(CueKey.Base(cue))
    }

    override fun playClear(clearedCount: Int) {
        enqueuePlay(CueKey.ClearTier(ToneSynthesizer.clearTierIndex(clearedCount)))
    }

    override fun setMuted(muted: Boolean) {
        this.muted.set(muted)
        if (muted) {
            cancelAll()
        }
    }

    override fun cancelAll() {
        playbackGeneration.incrementAndGet()
        if (released.get()) return
        scope.launch {
            if (released.get()) return@launch
            for (track in trackPool.values) {
                runCatching { track.stopSafely() }
            }
        }
    }

    override fun release() {
        if (!released.compareAndSet(false, true)) return
        playbackGeneration.incrementAndGet()
        scope.launch {
            for (track in trackPool.values) {
                runCatching { track.releaseSafely() }
            }
            trackPool.clear()
            scope.cancel()
        }
    }

    private fun enqueuePlay(key: CueKey) {
        if (released.get() || muted.get()) return
        val generation = playbackGeneration.get()
        scope.launch {
            if (released.get() || muted.get() || playbackGeneration.get() != generation) {
                return@launch
            }
            val track = getOrCreateTrack(key) ?: return@launch
            runCatching { track.replay() }
        }
    }

    private fun getOrCreateTrack(key: CueKey): PcmAudioTrack? {
        trackPool[key]?.let { return it }
        if (trackPool.size >= MAX_POOL_SIZE) return null

        val minBytes = cachedMinBufferBytes ?: runCatching {
            trackFactory.minBufferBytes().coerceAtLeast(0)
        }.getOrDefault(0).also { cachedMinBufferBytes = it }

        val samples = when (key) {
            is CueKey.Base -> ToneSynthesizer.synthesize(key.cue, minBufferBytes = minBytes)
            is CueKey.ClearTier -> ToneSynthesizer.synthesizeClear(
                clearedCount = key.tierIndex + 5,
                minBufferBytes = minBytes,
            )
        }
        val created = runCatching { trackFactory.createStaticTrack(samples) }.getOrNull()
            ?: return null
        trackPool[key] = created
        return created
    }

    internal companion object {
        const val MAX_POOL_SIZE: Int = 10
    }
}
