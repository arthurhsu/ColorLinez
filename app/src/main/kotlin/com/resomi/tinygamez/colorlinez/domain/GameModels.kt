package com.resomi.tinygamez.colorlinez.domain

/** The seven distinct ball colors used on the ColorLinez board. */
enum class BallColor {
    RED,
    YELLOW,
    BLUE,
    GREEN,
    CYAN,
    MAGENTA,
    BROWN,
}

/** Bounds-checked coordinate on the 9×9 ColorLinez board. */
data class GridPos(
    val row: Int,
    val col: Int,
) : Comparable<GridPos> {
    init {
        require(row in 0 until Board.SIZE) {
            "Row must be in 0 until ${Board.SIZE}, got $row"
        }
        require(col in 0 until Board.SIZE) {
            "Col must be in 0 until ${Board.SIZE}, got $col"
        }
    }

    /** Row-major flat index in `0 until Board.CELL_COUNT`. */
    val index: Int
        get() = row * Board.SIZE + col

    override fun compareTo(other: GridPos): Int {
        val rowDiff = row.compareTo(other.row)
        return if (rowDiff != 0) rowDiff else col.compareTo(other.col)
    }

    companion object {
        fun isInBounds(row: Int, col: Int): Boolean =
            row in 0 until Board.SIZE && col in 0 until Board.SIZE

        fun fromIndex(index: Int): GridPos {
            require(index in 0 until Board.CELL_COUNT) {
                "Index must be in 0 until ${Board.CELL_COUNT}, got $index"
            }
            return GridPos(row = index / Board.SIZE, col = index % Board.SIZE)
        }
    }
}

/** Immutable 9×9 game board backed by a flat 81-element row-major cell list. */
class Board(cells: List<BallColor?> = List(CELL_COUNT) { null }) {
    val cells: List<BallColor?> = cells.toList()

    init {
        require(this.cells.size == CELL_COUNT) {
            "Board must contain exactly $CELL_COUNT cells, got ${this.cells.size}"
        }
    }

    val ballCount: Int = this.cells.count { it != null }
    val emptyCount: Int get() = CELL_COUNT - ballCount
    val isFull: Boolean get() = ballCount == CELL_COUNT
    val isEmpty: Boolean get() = ballCount == 0

    operator fun get(pos: GridPos): BallColor? = cells[pos.index]

    operator fun get(row: Int, col: Int): BallColor? = this[GridPos(row, col)]

    fun withCell(pos: GridPos, color: BallColor?): Board {
        if (cells[pos.index] == color) return this
        val updated = cells.toMutableList()
        updated[pos.index] = color
        return Board(updated)
    }

    fun withCells(updates: Map<GridPos, BallColor?>): Board {
        if (updates.isEmpty()) return this
        var changed = false
        val updated = cells.toMutableList()
        for ((pos, color) in updates) {
            if (updated[pos.index] != color) {
                updated[pos.index] = color
                changed = true
            }
        }
        return if (changed) Board(updated) else this
    }

    /** Returns all empty positions in deterministic row-major `(row, col)` order. */
    fun emptyPositions(): List<GridPos> = buildList(emptyCount) {
        for (index in cells.indices) {
            if (cells[index] == null) {
                add(GridPos.fromIndex(index))
            }
        }
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Board && cells == other.cells)

    override fun hashCode(): Int = cells.hashCode()

    override fun toString(): String = "Board(ballCount=$ballCount, emptyCount=$emptyCount)"

    companion object {
        const val SIZE: Int = 9
        const val CELL_COUNT: Int = SIZE * SIZE
        val EMPTY: Board = Board()
    }
}

/** A connected same-color group of balls cleared together, sorted row-major. */
data class LineClearGroup(
    val color: BallColor,
    val positions: List<GridPos>,
    val points: Int,
) {
    init {
        require(positions.size >= GameEngine.MIN_LINE_LENGTH) {
            "LineClearGroup must contain at least ${GameEngine.MIN_LINE_LENGTH} positions"
        }
        require(points >= 0) { "Points must be non-negative, got $points" }
    }

    /** Deterministic anchor cell used to position the floating score toast. */
    val anchorPos: GridPos
        get() = positions[positions.size / 2]
}

/** Result of a valid player move, including any line clears and empty-board refill. */
data class MoveResult(
    val path: List<GridPos>,
    val boardAfterMove: Board,
    val clearGroups: List<LineClearGroup>,
    val boardAfterClear: Board,
    val totalPoints: Int,
    val emptyBoardRefillPositions: Set<GridPos>,
    val boardAfterRefill: Board,
    val nextColorsAfterRefill: List<BallColor>?,
) {
    val didClear: Boolean
        get() = clearGroups.isNotEmpty()

    val clearedPositions: Set<GridPos>
        get() = clearGroups.flatMapTo(LinkedHashSet()) { it.positions }
}

/** Opening state of a newly started ColorLinez game. */
data class InitialGameState(
    val board: Board,
    val spawnedPositions: Set<GridPos>,
    val nextColors: List<BallColor>,
)

/** Result of the computer's 3-ball spawn, including lucky clears and game-over state. */
data class SpawnResult(
    val boardAfterSpawn: Board,
    val spawnedPositions: Set<GridPos>,
    val nextColors: List<BallColor>,
    val luckyClearGroups: List<LineClearGroup>,
    val boardAfterLuckyClears: Board,
    val totalLuckyPoints: Int,
    val emptyBoardRefillPositions: Set<GridPos>,
    val finalBoard: Board,
    val finalNextColors: List<BallColor>,
    val isGameOver: Boolean,
) {
    val didLuckyClear: Boolean
        get() = luckyClearGroups.isNotEmpty()

    val luckyClearedPositions: Set<GridPos>
        get() = luckyClearGroups.flatMapTo(LinkedHashSet()) { it.positions }
}
