package com.resomi.tinygamez.colorlinez.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Non-parameterized gameplay sound cues. */
enum class SoundCue {
    SELECT,
    HOP,
    BLOCKED,
    SPAWN,
    HIGH_SCORE_FANFARE,
}

/** Pure-Kotlin 44.1 kHz 16-bit mono PCM synthesizer for ColorLinez audio cues. */
object ToneSynthesizer {
    const val SAMPLE_RATE_HZ: Int = 44_100
    const val BYTES_PER_SAMPLE: Int = 2
    const val CLEAR_TIER_COUNT: Int = 5

    private const val MIN_CLEAR_COUNT: Int = 5
    private const val ATTACK_SECONDS: Double = 0.003
    private const val MAX_SHORT_DOUBLE: Double = Short.MAX_VALUE.toDouble()

    private enum class Waveform {
        SINE,
        TRIANGLE,
        SAWTOOTH,
    }

    private data class ToneSegment(
        val startMs: Int,
        val durationMs: Int,
        val startFreqHz: Double,
        val endFreqHz: Double,
        val waveform: Waveform,
        val amplitude: Double,
    )

    /** Maps a cleared-ball count to a bounded pitch tier in `0 until CLEAR_TIER_COUNT`. */
    fun clearTierIndex(clearedCount: Int): Int =
        (clearedCount - MIN_CLEAR_COUNT).coerceIn(0, CLEAR_TIER_COUNT - 1)

    /** Synthesizes a 16-bit mono PCM buffer for [cue], zero-padded to at least [minBufferBytes]. */
    fun synthesize(cue: SoundCue, minBufferBytes: Int = 0): ShortArray {
        val segments = when (cue) {
            SoundCue.SELECT -> listOf(
                ToneSegment(0, 60, 520.0, 660.0, Waveform.SINE, 0.24),
            )
            SoundCue.HOP -> listOf(
                ToneSegment(0, 35, 340.0, 420.0, Waveform.TRIANGLE, 0.18),
            )
            SoundCue.BLOCKED -> listOf(
                ToneSegment(0, 110, 165.0, 110.0, Waveform.SAWTOOTH, 0.18),
            )
            SoundCue.SPAWN -> listOf(
                ToneSegment(0, 50, 290.0, 360.0, Waveform.SINE, 0.20),
            )
            SoundCue.HIGH_SCORE_FANFARE -> listOf(
                ToneSegment(0, 120, 523.25, 523.25, Waveform.TRIANGLE, 0.26),
                ToneSegment(85, 120, 659.25, 659.25, Waveform.TRIANGLE, 0.26),
                ToneSegment(170, 120, 783.99, 783.99, Waveform.TRIANGLE, 0.26),
                ToneSegment(255, 280, 1046.50, 1046.50, Waveform.TRIANGLE, 0.26),
            )
        }
        return renderSegments(segments, minBufferBytes)
    }

    /** Synthesizes a pitch-scaled two-note chord for clearing [clearedCount] balls. */
    fun synthesizeClear(clearedCount: Int, minBufferBytes: Int = 0): ShortArray {
        val tier = clearTierIndex(clearedCount)
        val base = 440.0 + tier * 55.0
        val segments = listOf(
            ToneSegment(0, 120, base, base * 1.25, Waveform.SINE, 0.26),
            ToneSegment(70, 160, base * 1.5, base * 1.8, Waveform.SINE, 0.26),
        )
        return renderSegments(segments, minBufferBytes)
    }

    private fun renderSegments(
        segments: List<ToneSegment>,
        minBufferBytes: Int,
    ): ShortArray {
        val totalDurationMs = segments.maxOf { it.startMs + it.durationMs }
        val naturalSamples = (totalDurationMs * SAMPLE_RATE_HZ) / 1000
        val minSamples = if (minBufferBytes > 0) {
            (minBufferBytes + BYTES_PER_SAMPLE - 1) / BYTES_PER_SAMPLE
        } else {
            0
        }
        val totalSamples = max(naturalSamples, minSamples)
        val mix = DoubleArray(totalSamples)

        for (seg in segments) {
            val startSample = (seg.startMs * SAMPLE_RATE_HZ) / 1000
            val lengthSamples = (seg.durationMs * SAMPLE_RATE_HZ) / 1000
            if (lengthSamples <= 0) continue

            val attackSamples = max(1, (ATTACK_SECONDS * SAMPLE_RATE_HZ).roundToInt())
            var phase = 0.0
            for (i in 0 until lengthSamples) {
                val outIndex = startSample + i
                if (outIndex >= totalSamples) break

                val progress = i.toDouble() / lengthSamples.toDouble()
                val freq = seg.startFreqHz * (seg.endFreqHz / seg.startFreqHz).pow(progress)
                val attack = if (i < attackSamples) i.toDouble() / attackSamples.toDouble() else 1.0
                val decay = exp(-5.0 * progress)
                val sample = oscillator(seg.waveform, phase) * seg.amplitude * attack * decay

                mix[outIndex] += sample
                phase += (2.0 * PI * freq) / SAMPLE_RATE_HZ
                if (phase >= 2.0 * PI) phase -= 2.0 * PI
            }
        }

        return ShortArray(totalSamples) { i ->
            val clamped = mix[i].coerceIn(-1.0, 1.0)
            (clamped * MAX_SHORT_DOUBLE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun oscillator(waveform: Waveform, phaseRad: Double): Double {
        val normalized = (phaseRad / (2.0 * PI)) % 1.0
        return when (waveform) {
            Waveform.SINE -> sin(phaseRad)
            Waveform.TRIANGLE -> 1.0 - 4.0 * abs(normalized - 0.5)
            Waveform.SAWTOOTH -> 2.0 * normalized - 1.0
        }
    }
}
