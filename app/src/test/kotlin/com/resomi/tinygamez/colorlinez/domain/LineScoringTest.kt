package com.resomi.tinygamez.colorlinez.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineScoringTest {
    @Test
    fun calculatePoints_matchesQuadraticScale() {
        assertEquals(0, GameEngine.calculatePoints(0))
        assertEquals(0, GameEngine.calculatePoints(4))
        assertEquals(10, GameEngine.calculatePoints(5))
        assertEquals(18, GameEngine.calculatePoints(6))
        assertEquals(28, GameEngine.calculatePoints(7))
        assertEquals(40, GameEngine.calculatePoints(8))
        assertEquals(54, GameEngine.calculatePoints(9))
        assertEquals(70, GameEngine.calculatePoints(10))
    }

    @Test
    fun findLineClearGroups_ignoresFourInARow() {
        val board = Board.EMPTY.withCells(
            (0..3).associate { col -> GridPos(0, col) to BallColor.RED },
        )
        assertTrue(GameEngine.findLineClearGroups(board).isEmpty())
    }

    @Test
    fun findLineClearGroups_detectsHorizontalVerticalAndBothDiagonals() {
        val horizontal = Board.EMPTY.withCells(
            (2..6).associate { col -> GridPos(4, col) to BallColor.CYAN },
        )
        val hGroups = GameEngine.findLineClearGroups(horizontal)
        assertEquals(1, hGroups.size)
        assertEquals(10, hGroups.first().points)
        assertEquals(GridPos(4, 4), hGroups.first().anchorPos)

        val vertical = Board.EMPTY.withCells(
            (1..6).associate { row -> GridPos(row, 3) to BallColor.GREEN },
        )
        val vGroups = GameEngine.findLineClearGroups(vertical)
        assertEquals(1, vGroups.size)
        assertEquals(6, vGroups.first().positions.size)
        assertEquals(18, vGroups.first().points)

        val mainDiag = Board.EMPTY.withCells(
            (0..6).associate { i -> GridPos(i, i) to BallColor.BLUE },
        )
        val d1Groups = GameEngine.findLineClearGroups(mainDiag)
        assertEquals(1, d1Groups.size)
        assertEquals(7, d1Groups.first().positions.size)
        assertEquals(28, d1Groups.first().points)

        val antiDiag = Board.EMPTY.withCells(
            (0..7).associate { i -> GridPos(i, 7 - i) to BallColor.MAGENTA },
        )
        val d2Groups = GameEngine.findLineClearGroups(antiDiag)
        assertEquals(1, d2Groups.size)
        assertEquals(8, d2Groups.first().positions.size)
        assertEquals(40, d2Groups.first().points)
    }

    @Test
    fun findLineClearGroups_mergesIntersectingSameColorLinesIntoOneCombo() {
        val horizontal = (2..6).map { col -> GridPos(4, col) }
        val vertical = (2..6).map { row -> GridPos(row, 4) }
        val board = Board.EMPTY.withCells((horizontal + vertical).associateWith { BallColor.RED })

        val groups = GameEngine.findLineClearGroups(board)
        assertEquals(1, groups.size)
        assertEquals(9, groups.first().positions.size)
        assertEquals(54, groups.first().points)
        assertEquals(groups.first().positions.sorted(), groups.first().positions)
    }

    @Test
    fun findLineClearGroups_scoresDisjointSameColorLinesIndependently() {
        val topLine = (0..4).associate { col -> GridPos(0, col) to BallColor.YELLOW }
        val bottomLine = (4..8).associate { col -> GridPos(8, col) to BallColor.YELLOW }
        val board = Board.EMPTY.withCells(topLine + bottomLine)

        val groups = GameEngine.findLineClearGroups(board)
        assertEquals(2, groups.size)
        assertEquals(10, groups[0].points)
        assertEquals(10, groups[1].points)
        assertEquals(GridPos(0, 0), groups[0].positions.first())
        assertEquals(GridPos(8, 4), groups[1].positions.first())
    }

    @Test
    fun findLineClearGroups_scoresDifferentColorSimultaneousLinesIndependently() {
        val redLine = (0..4).associate { col -> GridPos(1, col) to BallColor.RED }
        val brownLine = (0..4).associate { col -> GridPos(2, col) to BallColor.BROWN }
        val board = Board.EMPTY.withCells(redLine + brownLine)

        val groups = GameEngine.findLineClearGroups(board)
        assertEquals(2, groups.size)
        assertEquals(BallColor.RED, groups[0].color)
        assertEquals(BallColor.BROWN, groups[1].color)
        assertEquals(20, groups.sumOf { it.points })
    }

    @Test
    fun findLineClearGroups_doesNotIncludeNonQualifyingAdjacentTailBalls() {
        // Horizontal 5-line at row 4 cols 0..4 plus a perpendicular 2-ball stub at (5,0),(6,0)
        val placements = buildMap {
            for (col in 0..4) put(GridPos(4, col), BallColor.BLUE)
            put(GridPos(5, 0), BallColor.BLUE)
            put(GridPos(6, 0), BallColor.BLUE)
        }
        val groups = GameEngine.findLineClearGroups(Board.EMPTY.withCells(placements))
        assertEquals(1, groups.size)
        assertEquals(5, groups.first().positions.size)
        assertEquals(10, groups.first().points)
    }
}
