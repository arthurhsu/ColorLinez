package com.resomi.tinygamez.colorlinez.ui.game

import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GridPos

/** Platform haptic cues emitted by [GameViewModel] and performed in the UI layer. */
enum class HapticCue {
    SELECT,
    BLOCKED,
    CLEAR,
    HIGH_SCORE,
}

/** Transient floating score popup anchored over a cleared line on the board. */
data class FloatingScore(
    val pos: GridPos,
    val text: String,
    val id: Long,
)

/** Configurable animation durations; use [Instant] for deterministic tests. */
data class AnimationTimings(
    val hopTotalBudgetMs: Long = 260L,
    val minHopStepMs: Long = 24L,
    val maxHopStepMs: Long = 58L,
    val preSpawnPauseMs: Long = 80L,
    val clearMs: Long = 290L,
    val spawnMs: Long = 270L,
    val shakeMs: Long = 250L,
    val floatScoreMs: Long = 950L,
) {
    fun hopStepMs(pathLength: Int): Long {
        if (maxHopStepMs <= 0L) return 0L
        return (hopTotalBudgetMs / pathLength.coerceAtLeast(1))
            .coerceIn(minHopStepMs, maxHopStepMs)
    }

    companion object {
        val Default: AnimationTimings = AnimationTimings()
        val Instant: AnimationTimings = AnimationTimings(
            hopTotalBudgetMs = 0L,
            minHopStepMs = 0L,
            maxHopStepMs = 0L,
            preSpawnPauseMs = 0L,
            clearMs = 0L,
            spawnMs = 0L,
            shakeMs = 0L,
            floatScoreMs = 0L,
        )
    }
}

/** Immutable UI state exposed by [GameViewModel]. */
data class GameUiState(
    val board: Board = Board.EMPTY,
    val nextColors: List<BallColor> = listOf(BallColor.RED, BallColor.YELLOW, BallColor.BLUE),
    val score: Int = 0,
    val bestScore: Int = 0,
    val prevBestBeforeRun: Int = 0,
    val selectedPos: GridPos? = null,
    val spawningPositions: Set<GridPos> = emptySet(),
    val clearingPositions: Set<GridPos> = emptySet(),
    val shakingPos: GridPos? = null,
    val floatingScore: FloatingScore? = null,
    val statusMessage: String = STATUS_SELECT_BALL,
    val isAnimating: Boolean = false,
    val isGameOver: Boolean = false,
    val confettiEventId: Long? = null,
    val isMuted: Boolean = false,
    val isLoaded: Boolean = false,
) {
    val isNewBest: Boolean
        get() = score > 0 && score > prevBestBeforeRun

    val freeCellCount: Int
        get() = board.emptyCount

    companion object {
        const val STATUS_SELECT_BALL: String = "Select a ball to move"
        const val STATUS_SELECT_BALL_FIRST: String = "Select a ball first"
        const val STATUS_TAP_EMPTY_CELL: String = "Tap a reachable empty cell"
        const val STATUS_PATH_BLOCKED: String = "Path is blocked"
        const val STATUS_GAME_OVER: String = "Board full — Game Over"
    }
}
