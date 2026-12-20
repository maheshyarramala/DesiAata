package com.example.domain.game.games.pachisi

data class PachisiCell(val row: Int, val col: Int)

object PachisiBoard {
    const val GRID_SIZE = 19
    const val FINISH_STEP = 83
    const val HOME_COLUMN_RETURN_START_STEP = 76

    /** 12 embroidered Chira castle safe squares (3 per arm). */
    val castleSafeCells: Set<PachisiCell>
    val charkoniCells: Set<PachisiCell>
    private val seatPaths: List<List<PachisiCell>>

    init {
        val center = buildSet {
            for (r in 8..10) for (c in 8..10) add(PachisiCell(r, c))
        }
        charkoniCells = center

        val southCastles = listOf(
            PachisiCell(15, 9),
            PachisiCell(14, 10),
            PachisiCell(14, 8)
        )
        fun rotateCcw90(c: PachisiCell) = PachisiCell((GRID_SIZE - 1) - c.col, c.row)

        val eastCastles = southCastles.map(::rotateCcw90)
        val northCastles = eastCastles.map(::rotateCcw90)
        val westCastles = northCastles.map(::rotateCcw90)
        castleSafeCells = (southCastles + eastCastles + northCastles + westCastles).toSet()

        val southPath = buildSouthPath()
        require(southPath.size == FINISH_STEP + 1) { "Expected 84 path cells, found ${southPath.size}" }
        val eastPath = southPath.map(::rotateCcw90)
        val northPath = eastPath.map(::rotateCcw90)
        val westPath = northPath.map(::rotateCcw90)
        seatPaths = listOf(southPath, eastPath, northPath, westPath)
    }

    fun isPlayableCrossCell(row: Int, col: Int): Boolean {
        val inVerticalArm = col in 8..10
        val inHorizontalArm = row in 8..10
        return inVerticalArm || inHorizontalArm
    }

    fun getPathForSeat(seatIndex: Int, totalPlayers: Int): List<PachisiCell> =
        if (totalPlayers == 2) {
            if (seatIndex == 0) seatPaths[0] else seatPaths[2]
        } else {
            seatPaths[seatIndex.coerceIn(0, 3)]
        }

    fun getCellAtStep(seatIndex: Int, totalPlayers: Int, step: Int): PachisiCell =
        getPathForSeat(seatIndex, totalPlayers)[step.coerceIn(0, FINISH_STEP)]

    private fun buildSouthPath(): List<PachisiCell> {
        val list = mutableListOf<PachisiCell>()
        // 0..7: Descend down South center lane (11,9)..(18,9)
        for (r in 11..18) list += PachisiCell(r, 9)
        // 8..15: Up South right edge (18,10)..(11,10)
        for (r in 18 downTo 11) list += PachisiCell(r, 10)
        // 16..23: East bottom (10,11)..(10,18)
        for (c in 11..18) list += PachisiCell(10, c)
        // 24: East tip (9,18)
        list += PachisiCell(9, 18)
        // 25..32: East top (8,18)..(8,11)
        for (c in 18 downTo 11) list += PachisiCell(8, c)
        // 33..40: North right (7,10)..(0,10)
        for (r in 7 downTo 0) list += PachisiCell(r, 10)
        // 41: North tip (0,9)
        list += PachisiCell(0, 9)
        // 42..49: North left (0,8)..(7,8)
        for (r in 0..7) list += PachisiCell(r, 8)
        // 50..57: West top (8,7)..(8,0)
        for (c in 7 downTo 0) list += PachisiCell(8, c)
        // 58: West tip (9,0)
        list += PachisiCell(9, 0)
        // 59..66: West bottom (10,0)..(10,7)
        for (c in 0..7) list += PachisiCell(10, c)
        // 67..74: South left (11,8)..(18,8)
        for (r in 11..18) list += PachisiCell(r, 8)
        // 75..82: Turn onto South tip (18,9) and ascend home column (17,9)..(11,9)
        for (r in 18 downTo 11) list += PachisiCell(r, 9)
        // 83: Central Charkoni finish
        list += PachisiCell(9, 9)
        return list
    }
}
