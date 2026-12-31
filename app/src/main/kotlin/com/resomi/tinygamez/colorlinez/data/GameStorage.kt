package com.resomi.tinygamez.colorlinez.data

import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GameEngine

/** Serializable active-game snapshot persisted across sessions. */
data class ActiveGameSnapshot(
    val board: Board,
    val nextColors: List<BallColor>,
    val score: Int,
    val prevBestBeforeRun: Int,
    val isGameOver: Boolean,
) {
    init {
        require(nextColors.size == GameEngine.SPAWN_COUNT) {
            "Expected ${GameEngine.SPAWN_COUNT} next colors, got ${nextColors.size}"
        }
        require(score >= 0) { "Score must be non-negative, got $score" }
        require(prevBestBeforeRun >= 0) {
            "Previous best must be non-negative, got $prevBestBeforeRun"
        }
    }
}

/** Combined state returned on startup, isolating best score and mute from board corruption. */
data class LoadedGameState(
    val activeGame: ActiveGameSnapshot?,
    val bestScore: Int,
    val isMuted: Boolean,
)

/** Persistence abstraction for ColorLinez game state, best score, and mute preference. */
interface GameStorage {
    suspend fun load(): LoadedGameState

    suspend fun saveActiveGame(snapshot: ActiveGameSnapshot, bestScore: Int)

    suspend fun saveMuted(isMuted: Boolean)
}

/** Default in-memory no-op storage for previews and isolated unit tests. */
object NoOpGameStorage : GameStorage {
    override suspend fun load(): LoadedGameState =
        LoadedGameState(activeGame = null, bestScore = 0, isMuted = false)

    override suspend fun saveActiveGame(snapshot: ActiveGameSnapshot, bestScore: Int) = Unit

    override suspend fun saveMuted(isMuted: Boolean) = Unit
}
