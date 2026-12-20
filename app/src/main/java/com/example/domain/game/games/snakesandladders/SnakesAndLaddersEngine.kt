package com.example.domain.game.games.snakesandladders

import com.example.core.model.GameId
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.RandomSource
import com.example.domain.game.engine.TraditionalGameEngine
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SnakesAndLaddersEngine @Inject constructor() :
    TraditionalGameEngine<SnakesAndLaddersRuleset, SnakesAndLaddersGameState, SnakesAndLaddersMove> {

    override val gameId: GameId = GameId.SNAKES_AND_LADDERS
    override val engineVersion: String = "1.0.0"
    override val defaultRuleset: SnakesAndLaddersRuleset = SnakesAndLaddersRulesetCatalog.CLASSIC_PARAMAPADA_100
    override val availableRulesets: List<SnakesAndLaddersRuleset> = SnakesAndLaddersRulesetCatalog.ALL_RULESETS

    override fun initializeMatch(
        matchId: String,
        ruleset: SnakesAndLaddersRuleset,
        players: List<TraditionalPlayerConfig>,
        nowEpochMs: Long
    ): SnakesAndLaddersGameState {
        require(players.size in 2..4) { "Paramapada Sopanam supports 2 to 4 players." }
        val board = SnakesAndLaddersBoardCatalog.getConfig(ruleset.boardConfigId)
        val positions = players.associate { it.seatIndex to board.startSquare }
        return SnakesAndLaddersGameState(
            matchId = matchId,
            rulesetId = ruleset.rulesetId,
            engineVersion = ruleset.version,
            players = players,
            playerPositions = positions,
            activeSeatIndex = 0,
            consecutiveSixes = 0,
            matchStatus = TraditionalMatchStatus.IN_PROGRESS,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun rollDice(randomSource: RandomSource): Int = randomSource.nextInt(6) + 1

    fun buildMoveForDice(
        state: SnakesAndLaddersGameState,
        diceValue: Int,
        ruleset: SnakesAndLaddersRuleset,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SnakesAndLaddersMove {
        require(diceValue in 1..6) { "Dice value must be between 1 and 6." }
        val board = SnakesAndLaddersBoardCatalog.getConfig(ruleset.boardConfigId)
        val seat = state.activeSeatIndex
        val fromSquare = state.playerPositions[seat] ?: board.startSquare
        val moveNum = state.moveCount + 1

        if (diceValue == 6 && state.consecutiveSixes + 1 >= ruleset.maxConsecutiveSixes) {
            return SnakesAndLaddersMove(
                seatIndex = seat,
                moveNumber = moveNum,
                turnNumber = state.turnNumber,
                diceValue = diceValue,
                fromSquare = fromSquare,
                intermediateSquare = fromSquare,
                toSquare = fromSquare,
                transitionType = SnakesTransitionType.THREE_SIXES_FORFEIT,
                transitionLabel = "${ruleset.maxConsecutiveSixes} consecutive sixes — turn forfeited",
                grantsExtraTurn = false,
                timestampEpochMs = nowEpochMs
            )
        }

        if (ruleset.rollOneRequiredToEnter && fromSquare == 0 && diceValue != 1) {
            return SnakesAndLaddersMove(
                seatIndex = seat,
                moveNumber = moveNum,
                turnNumber = state.turnNumber,
                diceValue = diceValue,
                fromSquare = 0,
                intermediateSquare = 0,
                toSquare = 0,
                transitionType = SnakesTransitionType.NONE,
                transitionLabel = "Roll 1 to enter the board",
                grantsExtraTurn = ruleset.extraTurnOnSix && diceValue == 6,
                timestampEpochMs = nowEpochMs
            )
        }

        val rawTarget = fromSquare + diceValue
        val landedSquare: Int
        val initialTransition: SnakesTransitionType
        if (rawTarget > board.finishSquare) {
            if (ruleset.exactFinishRequired) {
                if (ruleset.bounceBackOnOvershoot) {
                    val excess = rawTarget - board.finishSquare
                    landedSquare = (board.finishSquare - excess).coerceAtLeast(1)
                    initialTransition = SnakesTransitionType.OVERSHOOT_BOUNCE
                } else {
                    return SnakesAndLaddersMove(
                        seatIndex = seat,
                        moveNumber = moveNum,
                        turnNumber = state.turnNumber,
                        diceValue = diceValue,
                        fromSquare = fromSquare,
                        intermediateSquare = fromSquare,
                        toSquare = fromSquare,
                        transitionType = SnakesTransitionType.OVERSHOOT_STAY,
                        transitionLabel = "Need exact ${board.finishSquare - fromSquare} to finish",
                        grantsExtraTurn = ruleset.extraTurnOnSix && diceValue == 6,
                        timestampEpochMs = nowEpochMs
                    )
                }
            } else {
                landedSquare = board.finishSquare
                initialTransition = SnakesTransitionType.NONE
            }
        } else {
            landedSquare = rawTarget
            initialTransition = SnakesTransitionType.NONE
        }

        val ladder = board.ladders[landedSquare]
        val snake = board.snakes[landedSquare]
        val (finalSquare, finalTransition, label) = when {
            ladder != null -> Triple(ladder.endSquare, SnakesTransitionType.LADDER, ladder.name)
            snake != null -> Triple(snake.endSquare, SnakesTransitionType.SNAKE, snake.name)
            initialTransition == SnakesTransitionType.OVERSHOOT_BOUNCE ->
                Triple(landedSquare, SnakesTransitionType.OVERSHOOT_BOUNCE, "Bounced back to $landedSquare")
            else -> Triple(landedSquare, SnakesTransitionType.NONE, null)
        }

        val won = finalSquare == board.finishSquare
        val extraTurn = !won && ruleset.extraTurnOnSix && diceValue == 6

        return SnakesAndLaddersMove(
            seatIndex = seat,
            moveNumber = moveNum,
            turnNumber = state.turnNumber,
            diceValue = diceValue,
            fromSquare = fromSquare,
            intermediateSquare = landedSquare,
            toSquare = finalSquare,
            transitionType = finalTransition,
            transitionLabel = label,
            grantsExtraTurn = extraTurn,
            timestampEpochMs = nowEpochMs
        )
    }

    override fun getLegalActions(
        state: SnakesAndLaddersGameState,
        ruleset: SnakesAndLaddersRuleset
    ): List<SnakesAndLaddersMove> {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return emptyList()
        return (1..6).map { die -> buildMoveForDice(state, die, ruleset, 0L) }
    }

    override fun validateAction(
        state: SnakesAndLaddersGameState,
        action: SnakesAndLaddersMove,
        ruleset: SnakesAndLaddersRuleset
    ): String? {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return "Match is completed."
        if (action.moveNumber != state.moveCount + 1) return "Stale move number."
        if (action.seatIndex != state.activeSeatIndex) return "Wrong player's turn."
        if (action.diceValue !in 1..6) return "Dice value must be 1..6."
        val expected = buildMoveForDice(state, action.diceValue, ruleset, action.timestampEpochMs)
        if (expected.toSquare != action.toSquare || expected.intermediateSquare != action.intermediateSquare) {
            return "Move destination does not match board rules for die ${action.diceValue}."
        }
        return null
    }

    override fun applyAction(
        state: SnakesAndLaddersGameState,
        action: SnakesAndLaddersMove,
        ruleset: SnakesAndLaddersRuleset,
        nowEpochMs: Long
    ): EngineActionOutcome<SnakesAndLaddersGameState> {
        val error = validateAction(state, action, ruleset)
        if (error != null) {
            return EngineActionOutcome.Failure("INVALID_PARAMAPADA_MOVE", error)
        }

        val resolved = buildMoveForDice(
            state = state,
            diceValue = action.diceValue,
            ruleset = ruleset,
            nowEpochMs = if (action.timestampEpochMs == 0L) nowEpochMs else action.timestampEpochMs
        )

        val positions = state.playerPositions.toMutableMap()
        positions[action.seatIndex] = resolved.toSquare

        val nextConsecutiveSixes = if (resolved.grantsExtraTurn && resolved.diceValue == 6) {
            state.consecutiveSixes + 1
        } else {
            0
        }
        val nextSeat = if (resolved.grantsExtraTurn) {
            state.activeSeatIndex
        } else {
            (state.activeSeatIndex + 1) % state.players.size
        }
        val nextTurn = if (!resolved.grantsExtraTurn && nextSeat == 0) {
            state.turnNumber + 1
        } else {
            state.turnNumber
        }

        val playerName = state.players.first { it.seatIndex == action.seatIndex }.displayName
        val summary = when (resolved.transitionType) {
            SnakesTransitionType.LADDER ->
                "$playerName rolled ${resolved.diceValue}, climbed ${resolved.transitionLabel} (${resolved.intermediateSquare} → ${resolved.toSquare})"
            SnakesTransitionType.SNAKE ->
                "$playerName rolled ${resolved.diceValue}, slid down ${resolved.transitionLabel} (${resolved.intermediateSquare} → ${resolved.toSquare})"
            SnakesTransitionType.OVERSHOOT_STAY ->
                "$playerName rolled ${resolved.diceValue} and stayed at ${resolved.toSquare}"
            SnakesTransitionType.OVERSHOOT_BOUNCE ->
                "$playerName rolled ${resolved.diceValue} and bounced to ${resolved.toSquare}"
            SnakesTransitionType.THREE_SIXES_FORFEIT ->
                "$playerName rolled a third 6 and forfeited the turn"
            SnakesTransitionType.NONE ->
                "$playerName rolled ${resolved.diceValue}: ${resolved.fromSquare} → ${resolved.toSquare}"
        }

        val candidate = state.copy(
            playerPositions = positions.toMap(),
            activeSeatIndex = nextSeat,
            consecutiveSixes = nextConsecutiveSixes,
            lastDiceValue = resolved.diceValue,
            lastOutcomeMessage = summary,
            moveCount = state.moveCount + 1,
            turnNumber = nextTurn,
            moveHistory = state.moveHistory + resolved,
            lastMove = resolved,
            updatedAtEpochMs = nowEpochMs
        )

        val result = evaluateResult(candidate, ruleset)
        return EngineActionOutcome.Success(
            when (result) {
                is GameResult.Winner -> candidate.copy(
                    matchStatus = TraditionalMatchStatus.COMPLETED,
                    winnerSeatIndex = result.winningSeatIndex,
                    endReason = result.reason
                )
                is GameResult.Draw -> candidate.copy(
                    matchStatus = TraditionalMatchStatus.COMPLETED,
                    endReason = result.reason
                )
                GameResult.InProgress -> candidate
            }
        )
    }

    override fun evaluateResult(
        state: SnakesAndLaddersGameState,
        ruleset: SnakesAndLaddersRuleset
    ): GameResult {
        val board = SnakesAndLaddersBoardCatalog.getConfig(ruleset.boardConfigId)
        val winnerEntry = state.playerPositions.entries.firstOrNull { it.value == board.finishSquare }
        return if (winnerEntry != null) {
            val winnerPlayer = state.players.first { it.seatIndex == winnerEntry.key }
            GameResult.Winner(
                winningSeatIndex = winnerEntry.key,
                winningPlayerId = winnerPlayer.displayName,
                reason = "${winnerPlayer.displayName} reached square ${board.finishSquare} (Paramapada)!"
            )
        } else {
            GameResult.InProgress
        }
    }

    override fun reconstructFromMoves(
        matchId: String,
        ruleset: SnakesAndLaddersRuleset,
        players: List<TraditionalPlayerConfig>,
        moves: List<SnakesAndLaddersMove>,
        createdAtEpochMs: Long
    ): EngineActionOutcome<SnakesAndLaddersGameState> {
        var current = initializeMatch(matchId, ruleset, players, createdAtEpochMs)
        for (move in moves.sortedBy { it.moveNumber }) {
            when (val outcome = applyAction(current, move, ruleset, move.timestampEpochMs)) {
                is EngineActionOutcome.Success -> current = outcome.newState
                is EngineActionOutcome.Failure -> return outcome
            }
        }
        return EngineActionOutcome.Success(current)
    }
}
