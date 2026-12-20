package com.example.domain.game.games.snakesandladders

data class BoardLink(
    val startSquare: Int,
    val endSquare: Int,
    val name: String,
    val isLadder: Boolean
)

data class SnakesAndLaddersBoardConfig(
    val configId: String,
    val rows: Int,
    val cols: Int,
    val startSquare: Int = 0,
    val finishSquare: Int = rows * cols,
    val ladders: Map<Int, BoardLink>,
    val snakes: Map<Int, BoardLink>,
    val specialBlessingSquares: Set<Int> = emptySet()
) {
    init {
        require(rows >= 4 && cols >= 4) { "Board dimensions must be at least 4x4." }
        require(finishSquare == rows * cols) { "Finish square must equal rows * cols." }
        ladders.values.forEach { ladder ->
            require(ladder.isLadder)
            require(ladder.startSquare in 1 until finishSquare) { "Invalid ladder start ${ladder.startSquare}" }
            require(ladder.endSquare in (ladder.startSquare + 1)..finishSquare) { "Ladder must ascend" }
        }
        snakes.values.forEach { snake ->
            require(!snake.isLadder)
            require(snake.startSquare in 2 until finishSquare) { "Invalid snake start ${snake.startSquare}" }
            require(snake.endSquare in 1 until snake.startSquare) { "Snake must descend" }
        }
        val overlap = ladders.keys intersect snakes.keys
        require(overlap.isEmpty()) { "Squares cannot start both a snake and a ladder: $overlap" }
        val allStarts = ladders.keys + snakes.keys
        ladders.values.forEach {
            require(it.endSquare !in allStarts) { "Chained transition at ${it.endSquare} is disallowed." }
        }
        snakes.values.forEach {
            require(it.endSquare !in allStarts) { "Chained transition at ${it.endSquare} is disallowed." }
        }
    }

    /**
     * Traditional alternating boustrophedon layout:
     * Row 0 (bottom) goes left-to-right (1..cols), Row 1 goes right-to-left (cols+1..2*cols), etc.
     * Returns normalized (x, y) center in [0f, 1f] with y=0 at top, y=1 at bottom.
     */
    fun centerOfSquare(square: Int): Pair<Float, Float> {
        val clamped = square.coerceIn(1, finishSquare)
        val zeroBased = clamped - 1
        val rowFromBottom = zeroBased / cols
        val indexInRow = zeroBased % cols
        val col = if (rowFromBottom % 2 == 0) indexInRow else (cols - 1 - indexInRow)
        val rowFromTop = (rows - 1) - rowFromBottom
        val x = (col + 0.5f) / cols.toFloat()
        val y = (rowFromTop + 0.5f) / rows.toFloat()
        return x to y
    }

    fun squareAtGrid(rowFromTop: Int, col: Int): Int {
        val rowFromBottom = (rows - 1) - rowFromTop
        val indexInRow = if (rowFromBottom % 2 == 0) col else (cols - 1 - col)
        return rowFromBottom * cols + indexInRow + 1
    }
}

object SnakesAndLaddersBoardCatalog {

    val TRADITIONAL_100 = SnakesAndLaddersBoardConfig(
        configId = "board_paramapada_100",
        rows = 10,
        cols = 10,
        ladders = listOf(
            BoardLink(4, 25, "Sraddha (Faith)", true),
            BoardLink(13, 46, "Dana (Generosity)", true),
            BoardLink(33, 49, "Daya (Compassion)", true),
            BoardLink(42, 63, "Satya (Truth)", true),
            BoardLink(50, 69, "Vidya (Knowledge)", true),
            BoardLink(62, 81, "Tapas (Discipline)", true),
            BoardLink(74, 92, "Bhakti (Devotion)", true),
            BoardLink(80, 97, "Jnana (Wisdom)", true)
        ).associateBy { it.startSquare },
        snakes = listOf(
            BoardLink(27, 5, "Krodha (Anger)", false),
            BoardLink(40, 3, "Lobha (Greed)", false),
            BoardLink(43, 18, "Moha (Delusion)", false),
            BoardLink(54, 31, "Ahankara (Pride)", false),
            BoardLink(66, 45, "Irshya (Envy)", false),
            BoardLink(76, 58, "Alasya (Sloth)", false),
            BoardLink(89, 53, "Mada (Arrogance)", false),
            BoardLink(99, 41, "Pramada (Heedlessness)", false)
        ).associateBy { it.startSquare },
        specialBlessingSquares = setOf(100)
    )

    val QUICK_64 = SnakesAndLaddersBoardConfig(
        configId = "board_paramapada_64",
        rows = 8,
        cols = 8,
        ladders = listOf(
            BoardLink(3, 19, "Faith", true),
            BoardLink(11, 30, "Charity", true),
            BoardLink(22, 43, "Truth", true),
            BoardLink(35, 55, "Knowledge", true),
            BoardLink(46, 61, "Devotion", true)
        ).associateBy { it.startSquare },
        snakes = listOf(
            BoardLink(16, 4, "Anger", false),
            BoardLink(29, 9, "Greed", false),
            BoardLink(42, 20, "Pride", false),
            BoardLink(52, 27, "Envy", false),
            BoardLink(62, 37, "Heedlessness", false)
        ).associateBy { it.startSquare },
        specialBlessingSquares = setOf(64)
    )

    fun getConfig(configId: String): SnakesAndLaddersBoardConfig = when (configId) {
        QUICK_64.configId -> QUICK_64
        else -> TRADITIONAL_100
    }
}
