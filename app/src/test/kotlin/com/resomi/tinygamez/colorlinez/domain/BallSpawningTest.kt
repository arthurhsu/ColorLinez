package com.resomi.tinygamez.colorlinez.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BallSpawningTest {
    @Test
    fun createInitialState_placesFiveBallsThreePreviewsAndNoInitialLines() {
        val state = GameEngine.createInitialState(Random(123))
        assertEquals(GameEngine.INITIAL_BALL_COUNT, state.board.ballCount)
        assertEquals(GameEngine.INITIAL_BALL_COUNT, state.spawnedPositions.size)
        assertEquals(GameEngine.SPAWN_COUNT, state.nextColors.size)
        assertTrue(GameEngine.findLineClearGroups(state.board).isEmpty())
    }

    @Test
    fun createInitialState_deterministicFallbackBreaksRiggedOpeningFiveInARow() {
        // Always returns 0 -> every attempt picks color RED at (0,0)..(0,4)
        val zeroRandom = object : Random() {
            override fun nextBits(bitCount: Int): Int = 0
            override fun nextInt(until: Int): Int = 0
        }

        val state = GameEngine.createInitialState(zeroRandom)
        assertEquals(5, state.board.ballCount)
        assertTrue(GameEngine.findLineClearGroups(state.board).isEmpty())
    }

    @Test
    fun applyComputerSpawn_placesExactColorMultisetOnEmptyCells() {
        val incoming = listOf(BallColor.RED, BallColor.RED, BallColor.CYAN)
        val result = GameEngine.applyComputerSpawn(Board.EMPTY, incoming, Random(5))

        assertEquals(3, result.spawnedPositions.size)
        assertEquals(3, result.boardAfterSpawn.ballCount)
        assertEquals(
            incoming.groupingBy { it }.eachCount(),
            result.spawnedPositions.mapNotNull { result.boardAfterSpawn[it] }.groupingBy { it }.eachCount(),
        )
        assertFalse(result.didLuckyClear)
        assertFalse(result.isGameOver)
        assertEquals(3, result.finalNextColors.size)
    }

    @Test
    fun applyComputerSpawn_fewerThanThreeEmptyCellsFillsBoardAndTriggersGameOver() {
        val fullCells = MutableList<BallColor?>(Board.CELL_COUNT) { idx ->
            val r = idx / Board.SIZE
            val c = idx % Board.SIZE
            // Alternating non-5-line pattern across 7 colors
            BallColor.entries[(r * 3 + c * 2 + (r % 2)) % BallColor.entries.size]
        }
        val gap1 = GridPos(0, 0)
        val gap2 = GridPos(8, 8)
        fullCells[gap1.index] = null
        fullCells[gap2.index] = null
        val board = Board(fullCells)
        val incoming = listOf(BallColor.BROWN, BallColor.MAGENTA, BallColor.YELLOW)

        val result = GameEngine.applyComputerSpawn(board, incoming, Random(11))
        assertEquals(2, result.spawnedPositions.size)
        assertEquals(setOf(gap1, gap2), result.spawnedPositions)
        assertFalse(result.didLuckyClear)
        assertTrue(result.finalBoard.isFull)
        assertTrue(result.isGameOver)
    }

    @Test
    fun applyComputerSpawn_luckyClearOnLastEmptyCellPreventsGameOverAndAwardsPoints() {
        // Fill entire board without lines, then build a 4-ball RED run with 1 empty cell at (0,4)
        val cells = MutableList<BallColor?>(Board.CELL_COUNT) { idx ->
            val r = idx / Board.SIZE
            val c = idx % Board.SIZE
            // Use colors 1..6 (skipping RED) so no accidental RED lines exist
            BallColor.entries[1 + ((r * 2 + c * 3) % 6)]
        }
        for (col in 0..3) {
            cells[GridPos(0, col).index] = BallColor.RED
        }
        cells[GridPos(0, 4).index] = null
        val board = Board(cells)
        assertTrue(GameEngine.findLineClearGroups(board).isEmpty())

        val incoming = listOf(BallColor.RED, BallColor.BLUE, BallColor.GREEN)
        val result = GameEngine.applyComputerSpawn(board, incoming, Random(1))

        assertEquals(setOf(GridPos(0, 4)), result.spawnedPositions)
        assertTrue(result.boardAfterSpawn.isFull)
        assertTrue(result.didLuckyClear)
        assertEquals(10, result.totalLuckyPoints)
        assertEquals(5, result.luckyClearedPositions.size)
        assertEquals(5, result.finalBoard.emptyCount)
        assertFalse(result.isGameOver)
    }

    @Test
    fun applyComputerSpawn_luckyClearEmptyingBoardTriggersThreeBallRefill() {
        // Only 4 GREEN balls at (0,0)..(0,3); rigged Random picks index 0 -> (0,4) for GREEN,
        // wait: after (0,4) is filled, next picks are (0,5) and (0,6) also GREEN -> 7-line clears ALL!
        val board = Board.EMPTY.withCells(
            (0..3).associate { col -> GridPos(0, col) to BallColor.GREEN },
        )
        val zeroRandom = object : Random() {
            override fun nextBits(bitCount: Int): Int = 0
            override fun nextInt(until: Int): Int = 0
        }
        val incoming = listOf(BallColor.GREEN, BallColor.GREEN, BallColor.GREEN)

        val result = GameEngine.applyComputerSpawn(board, incoming, zeroRandom)
        assertTrue(result.didLuckyClear)
        assertEquals(28, result.totalLuckyPoints)
        assertTrue(result.boardAfterLuckyClears.isEmpty)
        assertEquals(3, result.emptyBoardRefillPositions.size)
        assertEquals(3, result.finalBoard.ballCount)
        assertFalse(result.isGameOver)
    }
}
