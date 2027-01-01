package com.resomi.tinygamez.colorlinez.domain

/** Pure Kotlin rules engine for ColorLinez. */
object GameEngine {
    private val ORTHOGONAL_DIRS: Array<IntArray> = arrayOf(
        intArrayOf(-1, 0),
        intArrayOf(1, 0),
        intArrayOf(0, -1),
        intArrayOf(0, 1),
    )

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
