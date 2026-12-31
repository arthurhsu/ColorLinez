package com.resomi.tinygamez.colorlinez.domain

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PathfindingTest {
    @Test
    fun findShortestPath_sameSourceAndTargetReturnsNull() {
        val start = GridPos(4, 4)
        val board = Board.EMPTY.withCell(start, BallColor.RED)
        assertNull(GameEngine.findShortestPath(board, start, start))
    }

    @Test
    fun findShortestPath_emptySourceReturnsNull() {
        assertNull(GameEngine.findShortestPath(Board.EMPTY, GridPos(0, 0), GridPos(0, 1)))
    }

    @Test
    fun findShortestPath_occupiedTargetReturnsNull() {
        val start = GridPos(0, 0)
        val target = GridPos(0, 1)
        val board = Board.EMPTY.withCells(
            mapOf(start to BallColor.RED, target to BallColor.BLUE),
        )
        assertNull(GameEngine.findShortestPath(board, start, target))
    }

    @Test
    fun findShortestPath_adjacentCellReturnsSingleStep() {
        val start = GridPos(4, 4)
        val target = GridPos(4, 5)
        val board = Board.EMPTY.withCell(start, BallColor.GREEN)

        assertEquals(listOf(target), GameEngine.findShortestPath(board, start, target))
    }

    @Test
    fun findShortestPath_openBoardMatchesManhattanDistance() {
        val start = GridPos(0, 0)
        val target = GridPos(8, 8)
        val board = Board.EMPTY.withCell(start, BallColor.CYAN)

        val path = GameEngine.findShortestPath(board, start, target)
        assertNotNull(path)
        assertEquals(16, path!!.size)
        assertValidOrthogonalPath(board, start, target, path)
    }

    @Test
    fun findShortestPath_navigatesAroundWall() {
        val start = GridPos(4, 2)
        val target = GridPos(4, 6)
        val walls = (1..7).associate { row -> GridPos(row, 4) to BallColor.BROWN }
        val board = Board.EMPTY.withCells(walls + (start to BallColor.YELLOW))

        val path = GameEngine.findShortestPath(board, start, target)
        assertNotNull(path)
        // Must detour around row 0 or row 8: 4 up + 4 right + 4 down = 12 steps
        assertEquals(12, path!!.size)
        assertValidOrthogonalPath(board, start, target, path)
    }

    @Test
    fun findShortestPath_disallowsDiagonalSqueezing() {
        val start = GridPos(0, 0)
        val target = GridPos(1, 1)
        val board = Board.EMPTY.withCells(
            mapOf(
                start to BallColor.RED,
                GridPos(0, 1) to BallColor.BLUE,
                GridPos(1, 0) to BallColor.BLUE,
            ),
        )
        assertNull(GameEngine.findShortestPath(board, start, target))
    }

    @Test
    fun findShortestPath_completelyWalledOffTargetReturnsNull() {
        val start = GridPos(0, 0)
        val target = GridPos(4, 4)
        val enclosure = mapOf(
            start to BallColor.MAGENTA,
            GridPos(3, 4) to BallColor.GREEN,
            GridPos(5, 4) to BallColor.GREEN,
            GridPos(4, 3) to BallColor.GREEN,
            GridPos(4, 5) to BallColor.GREEN,
        )
        val board = Board.EMPTY.withCells(enclosure)
        assertNull(GameEngine.findShortestPath(board, start, target))
    }

    private fun assertValidOrthogonalPath(
        board: Board,
        start: GridPos,
        target: GridPos,
        path: List<GridPos>,
    ) {
        assertEquals(target, path.last())
        var prev = start
        for (step in path) {
            assertNull("Path step $step must be empty", board[step])
            val dist = abs(step.row - prev.row) + abs(step.col - prev.col)
            assertEquals("Step $prev -> $step must be 4-way orthogonal", 1, dist)
            prev = step
        }
        assertTrue(path.distinct().size == path.size)
    }
}
