package com.resomi.tinygamez.colorlinez.domain

import kotlin.random.Random

/** Pure Kotlin rules engine for ColorLinez. */
object GameEngine {
    const val MIN_LINE_LENGTH: Int = 5
    const val INITIAL_BALL_COUNT: Int = 5
    const val SPAWN_COUNT: Int = 3
    private const val MAX_INITIAL_RETRIES: Int = 10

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
     * Generates a fresh 9×9 board with [INITIAL_BALL_COUNT] random balls and
     * [SPAWN_COUNT] previewed upcoming colors. Guarantees no initial 5-in-a-row.
     */
    fun createInitialState(random: Random = Random.Default): InitialGameState {
        var board = Board.EMPTY
        var spawned: Set<GridPos> = emptySet()

        repeat(MAX_INITIAL_RETRIES) {
            val colors = drawRandomColors(INITIAL_BALL_COUNT, random)
            val (candidateBoard, candidatePositions) = placeColorsRandomly(
                board = Board.EMPTY,
                colors = colors,
                random = random,
            )
            board = candidateBoard
            spawned = candidatePositions
            if (findLineClearGroups(board).isEmpty()) {
                return InitialGameState(
                    board = board,
                    spawnedPositions = spawned,
                    nextColors = drawRandomColors(SPAWN_COUNT, random),
                )
            }
        }

        // Deterministic fallback: flip one ball in the remaining 5-in-a-row so the
        // opening board is strictly guaranteed to contain zero qualifying lines.
        val remainingGroup = findLineClearGroups(board).firstOrNull()
        if (remainingGroup != null) {
            val flipPos = remainingGroup.positions.first()
            val allColors = BallColor.entries
            val nextColor = allColors[(remainingGroup.color.ordinal + 1) % allColors.size]
            board = board.withCell(flipPos, nextColor)
        }

        return InitialGameState(
            board = board,
            spawnedPositions = spawned,
            nextColors = drawRandomColors(SPAWN_COUNT, random),
        )
    }

    /**
     * Places up to [SPAWN_COUNT] balls from [incomingColors] onto random empty cells,
     * resolves any lucky 5+ line clears, refills 3 balls if a lucky clear empties the
     * board, and evaluates game-over after lucky-clear resolution.
     */
    fun applyComputerSpawn(
        board: Board,
        incomingColors: List<BallColor>,
        random: Random = Random.Default,
    ): SpawnResult {
        require(incomingColors.size == SPAWN_COUNT) {
            "Expected $SPAWN_COUNT incoming colors, got ${incomingColors.size}"
        }
        val toPlace = incomingColors.take(minOf(SPAWN_COUNT, board.emptyCount))
        val (boardAfterSpawn, spawnedPositions) = placeColorsRandomly(
            board = board,
            colors = toPlace,
            random = random,
        )
        val nextColors = drawRandomColors(SPAWN_COUNT, random)

        val luckyClearGroups = findLineClearGroups(boardAfterSpawn)
        val boardAfterLuckyClears = clearGroups(boardAfterSpawn, luckyClearGroups)
        val totalLuckyPoints = luckyClearGroups.sumOf { it.points }

        if (luckyClearGroups.isNotEmpty() && boardAfterLuckyClears.isEmpty) {
            val (refilledBoard, refillPositions) = placeColorsRandomly(
                board = boardAfterLuckyClears,
                colors = nextColors,
                random = random,
            )
            return SpawnResult(
                boardAfterSpawn = boardAfterSpawn,
                spawnedPositions = spawnedPositions,
                nextColors = nextColors,
                luckyClearGroups = luckyClearGroups,
                boardAfterLuckyClears = boardAfterLuckyClears,
                totalLuckyPoints = totalLuckyPoints,
                emptyBoardRefillPositions = refillPositions,
                finalBoard = refilledBoard,
                finalNextColors = drawRandomColors(SPAWN_COUNT, random),
                isGameOver = false,
            )
        }

        return SpawnResult(
            boardAfterSpawn = boardAfterSpawn,
            spawnedPositions = spawnedPositions,
            nextColors = nextColors,
            luckyClearGroups = luckyClearGroups,
            boardAfterLuckyClears = boardAfterLuckyClears,
            totalLuckyPoints = totalLuckyPoints,
            emptyBoardRefillPositions = emptySet(),
            finalBoard = boardAfterLuckyClears,
            finalNextColors = nextColors,
            isGameOver = boardAfterLuckyClears.isFull,
        )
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
