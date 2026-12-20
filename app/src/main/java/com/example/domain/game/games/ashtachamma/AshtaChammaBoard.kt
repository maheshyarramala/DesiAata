package com.example.domain.game.games.ashtachamma

data class AshtaCell(val row: Int, val col: Int)

class AshtaChammaBoardLayout(val dimension: Int) {
    val finishStep: Int = (dimension * dimension) - 1
    val innerRingStartStep: Int = if (dimension == 5) 16 else 40

    val safeCells: Set<AshtaCell>
    private val seatPaths: List<List<AshtaCell>>

    init {
        require(dimension == 5 || dimension == 7) { "Ashta Chamma supports 5x5 or 7x7 boards." }
        val mid = dimension / 2
        safeCells = if (dimension == 5) {
            setOf(
                AshtaCell(0, mid),
                AshtaCell(mid, 0),
                AshtaCell(dimension - 1, mid),
                AshtaCell(mid, dimension - 1),
                AshtaCell(mid, mid)
            )
        } else {
            setOf(
                AshtaCell(0, mid),
                AshtaCell(mid, 0),
                AshtaCell(dimension - 1, mid),
                AshtaCell(mid, dimension - 1),
                AshtaCell(1, 1),
                AshtaCell(1, 5),
                AshtaCell(5, 5),
                AshtaCell(5, 1),
                AshtaCell(mid, mid)
            )
        }

        val southPath = buildSouthSpiralPath(dimension)
        require(southPath.size == dimension * dimension)
        require(southPath.distinct().size == dimension * dimension)

        fun rotateCcw90(c: AshtaCell) = AshtaCell((dimension - 1) - c.col, c.row)
        val eastPath = southPath.map(::rotateCcw90)
        val northPath = eastPath.map(::rotateCcw90)
        val westPath = northPath.map(::rotateCcw90)
        seatPaths = listOf(southPath, eastPath, northPath, westPath)
    }

    fun getPathForSeat(seatIndex: Int, totalPlayers: Int): List<AshtaCell> =
        if (totalPlayers == 2) {
            if (seatIndex == 0) seatPaths[0] else seatPaths[2]
        } else {
            seatPaths[seatIndex.coerceIn(0, 3)]
        }

    fun getCellAtStep(seatIndex: Int, totalPlayers: Int, step: Int): AshtaCell {
        val path = getPathForSeat(seatIndex, totalPlayers)
        return path[step.coerceIn(0, finishStep)]
    }

    private fun buildSouthSpiralPath(dim: Int): List<AshtaCell> {
        if (dim == 5) {
            return listOf(
                AshtaCell(4, 2), AshtaCell(4, 3), AshtaCell(4, 4), AshtaCell(3, 4),
                AshtaCell(2, 4), AshtaCell(1, 4), AshtaCell(0, 4), AshtaCell(0, 3),
                AshtaCell(0, 2), AshtaCell(0, 1), AshtaCell(0, 0), AshtaCell(1, 0),
                AshtaCell(2, 0), AshtaCell(3, 0), AshtaCell(4, 0), AshtaCell(4, 1),
                AshtaCell(3, 1), AshtaCell(2, 1), AshtaCell(1, 1), AshtaCell(1, 2),
                AshtaCell(1, 3), AshtaCell(2, 3), AshtaCell(3, 3), AshtaCell(3, 2),
                AshtaCell(2, 2)
            )
        }
        // 7x7 three-ring spiral starting at (6, 3):
        val cells = mutableListOf<AshtaCell>()
        // Outer ring anti-clockwise (24 cells)
        for (c in 3..6) cells += AshtaCell(6, c)
        for (r in 5 downTo 0) cells += AshtaCell(r, 6)
        for (c in 5 downTo 0) cells += AshtaCell(0, c)
        for (r in 1..6) cells += AshtaCell(r, 0)
        for (c in 1..2) cells += AshtaCell(6, c)
        // Middle ring clockwise (16 cells) from (5,2) -> (5,1) -> up col 1 -> across row 1 -> down col 5 -> (5,5..5,3)
        cells += AshtaCell(5, 2)
        cells += AshtaCell(5, 1)
        for (r in 4 downTo 1) cells += AshtaCell(r, 1)
        for (c in 2..5) cells += AshtaCell(1, c)
        for (r in 2..5) cells += AshtaCell(r, 5)
        for (c in 4 downTo 3) cells += AshtaCell(5, c)
        // Inner ring anti-clockwise (8 cells) from (4,3) -> (4,4) -> up col 4 -> row 2 -> down col 2 -> (4,2)
        cells += AshtaCell(4, 3)
        cells += AshtaCell(4, 4)
        cells += AshtaCell(3, 4)
        cells += AshtaCell(2, 4)
        cells += AshtaCell(2, 3)
        cells += AshtaCell(2, 2)
        cells += AshtaCell(3, 2)
        cells += AshtaCell(4, 2)
        // Center sanctuary
        cells += AshtaCell(3, 3)
        return cells
    }
}

object AshtaChammaBoardCatalog {
    val BOARD_5X5 = AshtaChammaBoardLayout(5)
    val BOARD_7X7 = AshtaChammaBoardLayout(7)

    fun forDimension(dim: Int): AshtaChammaBoardLayout =
        if (dim == 7) BOARD_7X7 else BOARD_5X5
}
