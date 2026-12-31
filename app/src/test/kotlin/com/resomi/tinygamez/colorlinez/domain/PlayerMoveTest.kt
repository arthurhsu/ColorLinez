package com.resomi.tinygamez.colorlinez.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerMoveTest {
    private val previewColors = listOf(BallColor.RED, BallColor.GREEN, BallColor.BLUE)

    @Test
    fun applyPlayerMove_blockedPathReturnsNull() {
        val start = GridPos(0, 0)
        val target = GridPos(1, 1)
        val board = Board.EMPTY.withCells(
            mapOf(
                start to BallColor.RED,
                GridPos(0, 1) to BallColor.BLUE,
                GridPos(1, 0) to BallColor.BLUE,
            ),
        )
        assertNull(GameEngine.applyPlayerMove(board, start, target, previewColors, Random(1)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun applyPlayerMove_wrongPreviewColorCountThrows() {
        val board = Board.EMPTY.withCell(GridPos(0, 0), BallColor.RED)
        GameEngine.applyPlayerMove(board, GridPos(0, 0), GridPos(0, 1), listOf(BallColor.RED))
    }

    @Test
    fun applyPlayerMove_withoutLineClearMovesBallOnly() {
        val from = GridPos(0, 0)
        val to = GridPos(0, 3)
        val board = Board.EMPTY.withCell(from, BallColor.CYAN)

        val result = GameEngine.applyPlayerMove(board, from, to, previewColors, Random(42))
        assertNotNull(result)
        result!!
        assertEquals(3, result.path.size)
        assertFalse(result.didClear)
        assertEquals(0, result.totalPoints)
        assertNull(result.boardAfterMove[from])
        assertEquals(BallColor.CYAN, result.boardAfterMove[to])
        assertEquals(result.boardAfterMove, result.boardAfterClear)
        assertEquals(result.boardAfterClear, result.boardAfterRefill)
        assertTrue(result.emptyBoardRefillPositions.isEmpty())
        assertNull(result.nextColorsAfterRefill)
    }

    @Test
    fun applyPlayerMove_completingSixBallLineClearsAndScoresWithoutRefillWhenBallsRemain() {
        val board = Board.EMPTY.withCells(
            mapOf(
                GridPos(4, 1) to BallColor.CYAN,
                GridPos(4, 2) to BallColor.CYAN,
                GridPos(4, 4) to BallColor.CYAN,
                GridPos(4, 5) to BallColor.CYAN,
                GridPos(4, 6) to BallColor.CYAN,
                GridPos(1, 3) to BallColor.CYAN,
                GridPos(0, 0) to BallColor.BROWN,
            ),
        )

        val result = GameEngine.applyPlayerMove(
            board = board,
            from = GridPos(1, 3),
            to = GridPos(4, 3),
            nextColors = previewColors,
            random = Random(7),
        )
        assertNotNull(result)
        result!!
        assertTrue(result.didClear)
        assertEquals(18, result.totalPoints)
        assertEquals(6, result.clearedPositions.size)
        assertEquals(7, result.boardAfterMove.ballCount)
        assertEquals(1, result.boardAfterClear.ballCount)
        assertEquals(BallColor.BROWN, result.boardAfterClear[0, 0])
        assertTrue(result.emptyBoardRefillPositions.isEmpty())
        assertEquals(result.boardAfterClear, result.boardAfterRefill)
        assertNull(result.nextColorsAfterRefill)
    }

    @Test
    fun applyPlayerMove_clearingLastBallsTriggersThreeBallRefill() {
        val board = Board.EMPTY.withCells(
            mapOf(
                GridPos(4, 0) to BallColor.MAGENTA,
                GridPos(4, 1) to BallColor.MAGENTA,
                GridPos(4, 2) to BallColor.MAGENTA,
                GridPos(4, 3) to BallColor.MAGENTA,
                GridPos(2, 4) to BallColor.MAGENTA,
            ),
        )

        val result = GameEngine.applyPlayerMove(
            board = board,
            from = GridPos(2, 4),
            to = GridPos(4, 4),
            nextColors = previewColors,
            random = Random(99),
        )
        assertNotNull(result)
        result!!
        assertTrue(result.didClear)
        assertEquals(10, result.totalPoints)
        assertTrue(result.boardAfterClear.isEmpty)
        assertEquals(3, result.emptyBoardRefillPositions.size)
        assertEquals(3, result.boardAfterRefill.ballCount)
        assertEquals(
            previewColors.toSet(),
            result.emptyBoardRefillPositions.mapNotNull { result.boardAfterRefill[it] }.toSet(),
        )
        assertNotNull(result.nextColorsAfterRefill)
        assertEquals(3, result.nextColorsAfterRefill!!.size)
    }
}
