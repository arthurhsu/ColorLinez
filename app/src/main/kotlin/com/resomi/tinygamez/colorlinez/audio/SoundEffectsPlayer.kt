package com.resomi.tinygamez.colorlinez.audio

/** Playback contract for ColorLinez gameplay sound effects. */
interface SoundEffectsPlayer {
    fun play(cue: SoundCue)

    fun playClear(clearedCount: Int)

    fun setMuted(muted: Boolean)

    fun cancelAll()

    fun release()
}

/** No-op sound player used in Compose previews and isolated unit tests. */
object NoOpSoundEffectsPlayer : SoundEffectsPlayer {
    override fun play(cue: SoundCue) = Unit

    override fun playClear(clearedCount: Int) = Unit

    override fun setMuted(muted: Boolean) = Unit

    override fun cancelAll() = Unit

    override fun release() = Unit
}
