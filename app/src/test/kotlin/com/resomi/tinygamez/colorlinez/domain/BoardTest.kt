package com.resomi.tinygamez.colorlinez.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardTest {
    @Test
    fun ballColor_containsAllSevenExpectedColorsInOrder() {
        assertEquals(
            listOf(
                BallColor.RED,
                BallColor.YELLOW,
                BallColor.BLUE,
                BallColor.GREEN,
                BallColor.CYAN,
                BallColor.MAGENTA,
                BallColor.BROWN,
            ),
            BallColor.entries,
        )
    }

    @Test
    fun gridPos_indexAndFromIndexRoundTripAcrossEntireBoard() {
        for (row in 0 until Board.SIZE) {
            for (col in 0 until Board.SIZE) {
                val pos = GridPos(row, col)
                val expectedIndex = row * Board.SIZE + col
                assertEquals(expectedIndex, pos.index)
                assertEquals(pos, GridPos.fromIndex(expectedIndex))
                assertTrue(GridPos.isInBounds(row, col))
            }
        }
    }

    @Test
    fun gridPos_isInBoundsRejectsOutOfRangeCoordinates() {
        assertFalse(GridPos.isInBounds(-1, 0))
        assertFalse(GridPos.isInBounds(0, -1))
        assertFalse(GridPos.isInBounds(Board.SIZE, 0))
        assertFalse(GridPos.isInBounds(0, Board.SIZE))
    }

    @Test(expected = IllegalArgumentException::class)
    fun gridPos_negativeRowThrows() {
        GridPos(-1, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun gridPos_outOfRangeColThrows() {
        GridPos(0, Board.SIZE)
    }

    @Test(expected = IllegalArgumentException::class)
    fun gridPos_negativeIndexThrows() {
        GridPos.fromIndex(-1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun gridPos_outOfRangeIndexThrows() {
        GridPos.fromIndex(Board.CELL_COUNT)
    }

    @Test
    fun gridPos_compareToOrdersRowMajor() {
        val unsorted = listOf(
            GridPos(2, 1),
            GridPos(0, 8),
            GridPos(2, 0),
            GridPos(0, 0),
        )
        assertEquals(
            listOf(
                GridPos(0, 0),
                GridPos(0, 8),
                GridPos(2, 0),
                GridPos(2, 1),
            ),
            unsorted.sorted(),
        )
    }

    @Test
    fun emptyBoard_has81EmptyCellsAndZeroBalls() {
        val board = Board.EMPTY
        assertEquals(Board.CELL_COUNT, board.cells.size)
        assertEquals(0, board.ballCount)
        assertEquals(Board.CELL_COUNT, board.emptyCount)
        assertTrue(board.isEmpty)
        assertFalse(board.isFull)
        assertEquals(Board.CELL_COUNT, board.emptyPositions().size)
        assertEquals(GridPos(0, 0), board.emptyPositions().first())
        assertEquals(GridPos(8, 8), board.emptyPositions().last())
    }

    @Test(expected = IllegalArgumentException::class)
    fun board_wrongCellCountThrows() {
        Board(List(Board.CELL_COUNT - 1) { null })
    }

    @Test
    fun board_defensivelyCopiesInputList() {
        val backing = MutableList<BallColor?>(Board.CELL_COUNT) { null }
        val board = Board(backing)
        backing[0] = BallColor.RED
        assertNull(board[0, 0])
        assertEquals(0, board.ballCount)
    }

    @Test
    fun withCell_returnsNewBoardWithoutMutatingOriginal() {
        val pos = GridPos(4, 5)
        val placed = Board.EMPTY.withCell(pos, BallColor.CYAN)

        assertNull(Board.EMPTY[pos])
        assertEquals(BallColor.CYAN, placed[pos])
        assertEquals(BallColor.CYAN, placed[4, 5])
        assertEquals(1, placed.ballCount)
        assertEquals(80, placed.emptyCount)
        assertFalse(placed.isEmpty)
        assertFalse(placed.isFull)
        assertFalse(pos in placed.emptyPositions())

        val cleared = placed.withCell(pos, null)
        assertEquals(Board.EMPTY, cleared)
    }

    @Test
    fun withCell_noOpReturnsSameInstance() {
        val board = Board.EMPTY.withCell(GridPos(1, 2), BallColor.GREEN)
        assertSame(board, board.withCell(GridPos(1, 2), BallColor.GREEN))
        assertSame(Board.EMPTY, Board.EMPTY.withCell(GridPos(0, 0), null))
    }

    @Test
    fun withCells_appliesBatchUpdatesAndHandlesNoOp() {
        val updates = mapOf(
            GridPos(0, 0) to BallColor.RED,
            GridPos(4, 4) to BallColor.BROWN,
            GridPos(8, 8) to BallColor.MAGENTA,
        )
        val board = Board.EMPTY.withCells(updates)

        assertEquals(3, board.ballCount)
        assertEquals(78, board.emptyCount)
        assertEquals(BallColor.RED, board[0, 0])
        assertEquals(BallColor.BROWN, board[4, 4])
        assertEquals(BallColor.MAGENTA, board[8, 8])
        assertSame(board, board.withCells(emptyMap()))
        assertSame(board, board.withCells(updates))
    }

    @Test
    fun fullBoard_reportsIsFullAndZeroEmptyPositions() {
        val full = Board(List(Board.CELL_COUNT) { BallColor.BLUE })
        assertTrue(full.isFull)
        assertFalse(full.isEmpty)
        assertEquals(Board.CELL_COUNT, full.ballCount)
        assertEquals(0, full.emptyCount)
        assertTrue(full.emptyPositions().isEmpty())
    }

    @Test
    fun board_structuralEqualityAndHashCode() {
        val first = Board.EMPTY.withCell(GridPos(3, 7), BallColor.YELLOW)
        val second = Board.EMPTY.withCell(GridPos(3, 7), BallColor.YELLOW)
        val third = Board.EMPTY.withCell(GridPos(3, 7), BallColor.RED)

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, third)
    }
}
