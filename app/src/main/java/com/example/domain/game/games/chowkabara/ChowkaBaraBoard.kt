package com.example.domain.game.games.chowkabara

data class GridCell(val row: Int, val col: Int)

object ChowkaBaraBoard {
    const val FINISH_STEP = 24
    const val INNER_RING_START_STEP = 16

    val safeCells: Set<GridCell> = setOf(
        GridCell(0, 2),
        GridCell(2, 0),
        GridCell(4, 2),
        GridCell(2, 4),
        GridCell(2, 2)
    )

    private val southPath: List<GridCell> = listOf(
        // Outer anti-clockwise from South home (4,2) -> 16 steps (0..15)
        GridCell(4, 2),
        GridCell(4, 3),
        GridCell(4, 4),
        GridCell(3, 4),
        GridCell(2, 4),
        GridCell(1, 4),
        GridCell(0, 4),
        GridCell(0, 3),
        GridCell(0, 2),
        GridCell(0, 1),
        GridCell(0, 0),
        GridCell(1, 0),
        GridCell(2, 0),
        GridCell(3, 0),
        GridCell(4, 0),
        GridCell(4, 1),
        // Inner clockwise ring (16..23)
        GridCell(3, 1),
        GridCell(2, 1),
        GridCell(1, 1),
        GridCell(1, 2),
        GridCell(1, 3),
        GridCell(2, 3),
        GridCell(3, 3),
        GridCell(3, 2),
        // Center Mane (24)
        GridCell(2, 2)
    )

    private fun rotateCcw90(cell: GridCell): GridCell = GridCell(4 - cell.col, cell.row)

    private val eastPath: List<GridCell> = southPath.map(::rotateCcw90)
    private val northPath: List<GridCell> = eastPath.map(::rotateCcw90)
    private val westPath: List<GridCell> = northPath.map(::rotateCcw90)

    init {
        require(southPath.size == 25)
        require(southPath.distinct().size == 25)
        require(northPath.distinct().size == 25)
        require(eastPath.distinct().size == 25)
        require(westPath.distinct().size == 25)
    }

    /**
     * For 2 players: seats sit opposite (South vs North).
     * For 3 or 4 players: South, East, North, West clockwise around board.
     */
    fun getPathForSeat(seatIndex: Int, totalPlayers: Int): List<GridCell> =
        if (totalPlayers == 2) {
            if (seatIndex == 0) southPath else northPath
        } else {
            when (seatIndex) {
                0 -> southPath
                1 -> eastPath
                2 -> northPath
                else -> westPath
            }
        }

    fun getHomeCellForSeat(seatIndex: Int, totalPlayers: Int): GridCell =
        getPathForSeat(seatIndex, totalPlayers).first()

    fun getCellAtStep(seatIndex: Int, totalPlayers: Int, step: Int): GridCell {
        val path = getPathForSeat(seatIndex, totalPlayers)
        return path[step.coerceIn(0, FINISH_STEP)]
    }
}
