package com.resomi.tinygamez.colorlinez.domain

import kotlin.random.Random

/** Pure Kotlin rules engine for ColorLinez. */
object GameEngine {
    const val MIN_LINE_LENGTH: Int = 5
    const val SPAWN_COUNT: Int = 3

    private val ORTHOGONAL_DIRS: Array<IntArray> = arrayOf(
        intArrayOf(-1, 0),
        intArrayOf(1, 0),
        intArrayOf(0, -1),
        intArrayOf(0, 1),
    )

    private val LINE_AXES: Array<IntArray> = arrayOf(
        intArrayOf(0, 1),
        intArrayOf(1, 0),
        intArrayOf(1, 1),
        intArrayOf(1, -1),
    )

    /** Quadratic combo scoring: `n * (n - 3)` for `n >= 5`, otherwise `0`. */
    fun calculatePoints(clearedCount: Int): Int =
        if (clearedCount >= MIN_LINE_LENGTH) clearedCount * (clearedCount - 3) else 0

    /**
     * Finds all horizontal, vertical, and diagonal runs of at least [MIN_LINE_LENGTH]
     * same-color balls, grouping overlapping or adjacent qualifying cells of the same
     * color into 8-connected components scored independently with [calculatePoints].
     */
    fun findLineClearGroups(board: Board): List<LineClearGroup> {
        val runsByColor = HashMap<BallColor, MutableSet<GridPos>>()

        for (row in 0 until Board.SIZE) {
            for (col in 0 until Board.SIZE) {
                val color = board.cells[row * Board.SIZE + col] ?: continue
                for (axis in LINE_AXES) {
                    val dr = axis[0]
                    val dc = axis[1]
                    val prevRow = row - dr
                    val prevCol = col - dc
                    if (GridPos.isInBounds(prevRow, prevCol) &&
                        board.cells[prevRow * Board.SIZE + prevCol] == color
                    ) {
                        continue
                    }

                    val run = ArrayList<GridPos>()
                    var r = row
                    var c = col
                    while (GridPos.isInBounds(r, c) && board.cells[r * Board.SIZE + c] == color) {
                        run.add(GridPos(r, c))
                        r += dr
                        c += dc
                    }
                    if (run.size >= MIN_LINE_LENGTH) {
                        runsByColor.getOrPut(color) { HashSet() }.addAll(run)
                    }
                }
            }
        }

        if (runsByColor.isEmpty()) return emptyList()

        val groups = ArrayList<LineClearGroup>()
        for ((color, qualifyingSet) in runsByColor) {
            val visited = HashSet<GridPos>()
            for (start in qualifyingSet) {
                if (!visited.add(start)) continue
                val component = ArrayList<GridPos>()
                val queue = ArrayDeque<GridPos>()
                queue.addLast(start)

                while (queue.isNotEmpty()) {
                    val cur = queue.removeFirst()
                    component.add(cur)
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            if (dr == 0 && dc == 0) continue
                            val nr = cur.row + dr
                            val nc = cur.col + dc
                            if (!GridPos.isInBounds(nr, nc)) continue
                            val neighbor = GridPos(nr, nc)
                            if (neighbor in qualifyingSet && visited.add(neighbor)) {
                                queue.addLast(neighbor)
                            }
                        }
                    }
                }

                component.sort()
                groups.add(
                    LineClearGroup(
                        color = color,
                        positions = component,
                        points = calculatePoints(component.size),
                    ),
                )
            }
        }

        groups.sortBy { it.positions.first() }
        return groups
    }

    /**
     * Validates and applies a player move from [from] to [to]. Returns `null` if no
     * valid 4-way path exists. If clearing removes all balls from the board, spawns
     * [nextColors] onto 3 random cells so the player always has movable balls.
     */
    fun applyPlayerMove(
        board: Board,
        from: GridPos,
        to: GridPos,
        nextColors: List<BallColor>,
        random: Random = Random.Default,
    ): MoveResult? {
        require(nextColors.size == SPAWN_COUNT) {
            "Expected $SPAWN_COUNT previewed colors, got ${nextColors.size}"
        }
        val path = findShortestPath(board, from, to) ?: return null
        val movingColor = board[from] ?: return null
        val boardAfterMove = board.withCells(mapOf(from to null, to to movingColor))

        val clearGroups = findLineClearGroups(boardAfterMove)
        val boardAfterClear = clearGroups(boardAfterMove, clearGroups)
        val totalPoints = clearGroups.sumOf { it.points }

        if (clearGroups.isNotEmpty() && boardAfterClear.isEmpty) {
            val (refilledBoard, refillPositions) = placeColorsRandomly(
                board = boardAfterClear,
                colors = nextColors,
                random = random,
            )
            return MoveResult(
                path = path,
                boardAfterMove = boardAfterMove,
                clearGroups = clearGroups,
                boardAfterClear = boardAfterClear,
                totalPoints = totalPoints,
                emptyBoardRefillPositions = refillPositions,
                boardAfterRefill = refilledBoard,
                nextColorsAfterRefill = drawRandomColors(SPAWN_COUNT, random),
            )
        }

        return MoveResult(
            path = path,
            boardAfterMove = boardAfterMove,
            clearGroups = clearGroups,
            boardAfterClear = boardAfterClear,
            totalPoints = totalPoints,
            emptyBoardRefillPositions = emptySet(),
            boardAfterRefill = boardAfterClear,
            nextColorsAfterRefill = null,
        )
    }

    internal fun clearGroups(board: Board, groups: List<LineClearGroup>): Board {
        if (groups.isEmpty()) return board
        val removals = HashMap<GridPos, BallColor?>()
        for (group in groups) {
            for (pos in group.positions) {
                removals[pos] = null
            }
        }
        return board.withCells(removals)
    }

    internal fun drawRandomColors(count: Int, random: Random): List<BallColor> {
        val allColors = BallColor.entries
        return List(count) { allColors[random.nextInt(allColors.size)] }
    }

    internal fun placeColorsRandomly(
        board: Board,
        colors: List<BallColor>,
        random: Random,
    ): Pair<Board, Set<GridPos>> {
        val available = board.emptyPositions().toMutableList()
        val placements = LinkedHashMap<GridPos, BallColor?>()
        val placedPositions = LinkedHashSet<GridPos>()
        for (color in colors) {
            if (available.isEmpty()) break
            val pickIndex = random.nextInt(available.size)
            val chosen = available.removeAt(pickIndex)
            placements[chosen] = color
            placedPositions.add(chosen)
        }
        return board.withCells(placements) to placedPositions
    }

    /**
     * Finds the shortest unblocked 4-way orthogonal path from [from] (which must
     * hold a ball) to an empty [to] cell. Returns the destination-inclusive step
     * list excluding [from], or `null` when no valid path exists.
     */
    fun findShortestPath(
        board: Board,
        from: GridPos,
        to: GridPos,
    ): List<GridPos>? {
        if (from == to || board[from] == null || board[to] != null) return null

        val visited = BooleanArray(Board.CELL_COUNT)
        val parent = IntArray(Board.CELL_COUNT) { -1 }
        val queue = ArrayDeque<Int>()

        val startIndex = from.index
        val targetIndex = to.index
        visited[startIndex] = true
        queue.addLast(startIndex)

        while (queue.isNotEmpty()) {
            val currentIndex = queue.removeFirst()
            if (currentIndex == targetIndex) {
                return reconstructPath(parent, startIndex, targetIndex)
            }

            val row = currentIndex / Board.SIZE
            val col = currentIndex % Board.SIZE
            for (dir in ORTHOGONAL_DIRS) {
                val nextRow = row + dir[0]
                val nextCol = col + dir[1]
                if (!GridPos.isInBounds(nextRow, nextCol)) continue
                val nextIndex = nextRow * Board.SIZE + nextCol
                if (visited[nextIndex] || board.cells[nextIndex] != null) continue
                visited[nextIndex] = true
                parent[nextIndex] = currentIndex
                queue.addLast(nextIndex)
            }
        }
        return null
    }

    private fun reconstructPath(
        parent: IntArray,
        startIndex: Int,
        targetIndex: Int,
    ): List<GridPos> {
        val reversed = ArrayList<GridPos>()
        var cursor = targetIndex
        while (cursor != startIndex && cursor != -1) {
            reversed.add(GridPos.fromIndex(cursor))
            cursor = parent[cursor]
        }
        reversed.reverse()
        return reversed
    }
}
