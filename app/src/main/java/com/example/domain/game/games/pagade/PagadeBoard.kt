package com.example.domain.game.games.pagade

data class PagadeCell(val row: Int, val col: Int)

object PagadeBoard {
    const val GRID_SIZE = 19
    const val FINISH_STEP = 75
    const val HOME_COLUMN_START_STEP = 68

    /** 8 traditional Katte flower safe squares (2 per arm). */
    val flowerSafeCells: Set<PagadeCell>
    private val seatPaths: List<List<PagadeCell>>

    init {
        val southFlowers = listOf(
            PagadeCell(12, 10),
            PagadeCell(15, 8)
        )
        fun rotateCw90(c: PagadeCell) = PagadeCell(c.col, (GRID_SIZE - 1) - c.row)

        val westFlowers = southFlowers.map(::rotateCw90)
        val northFlowers = westFlowers.map(::rotateCw90)
        val eastFlowers = northFlowers.map(::rotateCw90)
        flowerSafeCells = (southFlowers + westFlowers + northFlowers + eastFlowers).toSet()

        val southPath = buildSouthClockwisePath()
        require(southPath.size == FINISH_STEP + 1) { "Expected 76 steps, got ${southPath.size}" }
        val westPath = southPath.map(::rotateCw90)
        val northPath = westPath.map(::rotateCw90)
        val eastPath = northPath.map(::rotateCw90)
        seatPaths = listOf(southPath, westPath, northPath, eastPath)
    }

    fun isPlayableCrossCell(row: Int, col: Int): Boolean =
        row in 8..10 || col in 8..10

    fun getPathForSeat(seatIndex: Int, totalPlayers: Int): List<PagadeCell> =
        if (totalPlayers == 2) {
            if (seatIndex == 0) seatPaths[0] else seatPaths[2]
        } else {
            seatPaths[seatIndex.coerceIn(0, 3)]
        }

    fun getCellAtStep(seatIndex: Int, totalPlayers: Int, step: Int): PagadeCell =
        getPathForSeat(seatIndex, totalPlayers)[step.coerceIn(0, FINISH_STEP)]

    /**
     * Clockwise Chaupar path starting at outer arm entry (12,10) going down South right edge -> tip ->
     * up South left -> West -> North -> East -> ascending South center column (17,9..11,9) -> Mane (9,9).
     */
    private fun buildSouthClockwisePath(): List<PagadeCell> {
        val list = mutableListOf<PagadeCell>()
        // 0..6: South right descending (12,10)..(18,10)
        for (r in 12..18) list += PagadeCell(r, 10)
        // 7: South tip (18,9)
        list += PagadeCell(18, 9)
        // 8..15: South left ascending (18,8)..(11,8)
        for (r in 18 downTo 11) list += PagadeCell(r, 8)
        // 16..23: West bottom (10,7)..(10,0)
        for (c in 7 downTo 0) list += PagadeCell(10, c)
        // 24: West tip (9,0)
        list += PagadeCell(9, 0)
        // 25..32: West top (8,0)..(8,7)
        for (c in 0..7) list += PagadeCell(8, c)
        // 33..40: North left (7,8)..(0,8)
        for (r in 7 downTo 0) list += PagadeCell(r, 8)
        // 41: North tip (0,9)
        list += PagadeCell(0, 9)
        // 42..49: North right (0,10)..(7,10)
        for (r in 0..7) list += PagadeCell(r, 10)
        // 50..57: East top (8,11)..(8,18)
        for (c in 11..18) list += PagadeCell(8, c)
        // 58: East tip (9,18)
        list += PagadeCell(9, 18)
        // 59..66: East bottom (10,18)..(10,11)
        for (c in 18 downTo 11) list += PagadeCell(10, c)
        // 67: South right top corner (11,10)
        list += PagadeCell(11, 10)
        // 68..74: Ascend home center column (17,9)..(11,9) — note: step 68 connects clockwise into home column!
        for (r in 17 downTo 11) list += PagadeCell(r, 9)
        // 75: Central Mane finish
        list += PagadeCell(9, 9)
        return list
    }
}
