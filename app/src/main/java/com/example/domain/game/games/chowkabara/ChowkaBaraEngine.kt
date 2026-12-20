package com.example.domain.game.games.chowkabara

import com.example.core.model.GameId
import com.example.domain.game.engine.CowrieShellThrower
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.RandomSource
import com.example.domain.game.engine.TraditionalGameEngine
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChowkaBaraEngine @Inject constructor() :
    TraditionalGameEngine<ChowkaBaraRuleset, ChowkaBaraGameState, ChowkaBaraMove> {

    override val gameId: GameId = GameId.CHOWKA_BARA
    override val engineVersion: String = "1.0.0"
    override val defaultRuleset: ChowkaBaraRuleset = ChowkaBaraRulesetCatalog.CLASSIC_5X5_CAPTURE_GATE
    override val availableRulesets: List<ChowkaBaraRuleset> = ChowkaBaraRulesetCatalog.ALL_RULESETS

    override fun initializeMatch(
        matchId: String,
        ruleset: ChowkaBaraRuleset,
        players: List<TraditionalPlayerConfig>,
        nowEpochMs: Long
    ): ChowkaBaraGameState {
        require(players.size in 2..4) { "Chowka Bara supports 2 to 4 players." }
        val startStep = if (ruleset.startOnHomeSafeCell) 0 else -1
        val initialTokens = players.associate { it.seatIndex to List(ruleset.tokensPerPlayer) { startStep } }
        val initialCaptures = players.associate { it.seatIndex to 0 }
        return ChowkaBaraGameState(
            matchId = matchId,
            rulesetId = ruleset.rulesetId,
            engineVersion = ruleset.version,
            players = players,
            tokenSteps = initialTokens,
            capturesBySeat = initialCaptures,
            activeSeatIndex = 0,
            statusMessage = "${players[0].displayName}: cast 4 cowrie shells.",
            matchStatus = TraditionalMatchStatus.IN_PROGRESS,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun throwCowries(
        state: ChowkaBaraGameState,
        ruleset: ChowkaBaraRuleset,
        randomSource: RandomSource,
        nowEpochMs: Long = System.currentTimeMillis()
    ): ChowkaBaraMove {
        val shells = CowrieShellThrower.throwShells(4, randomSource)
        val mouthsUp = shells.count { it }
        val value = ruleset.cowrieValueMap[mouthsUp] ?: mouthsUp.coerceAtLeast(1)
        return ChowkaBaraMove(
            seatIndex = state.activeSeatIndex,
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            actionType = ChowkaBaraActionType.THROW_COWRIES,
            cowrieShellsUp = shells,
            rolledValue = value,
            timestampEpochMs = nowEpochMs
        )
    }

    fun getLegalTokenMoves(
        state: ChowkaBaraGameState,
        rollValue: Int,
        ruleset: ChowkaBaraRuleset
    ): List<ChowkaBaraMove> {
        val seat = state.activeSeatIndex
        val tokens = state.tokenSteps[seat].orEmpty()
        val hasCaptured = (state.capturesBySeat[seat] ?: 0) > 0
        val totalPlayers = state.players.size
        val nextMoveNum = state.moveCount + 1

        return tokens.indices.mapNotNull { tokenIdx ->
            val currentStep = tokens[tokenIdx]
            if (currentStep >= ChowkaBaraBoard.FINISH_STEP) return@mapNotNull null

            val targetStep = if (currentStep < 0) {
                if (rollValue in ruleset.entryRolls) 0 else return@mapNotNull null
            } else {
                currentStep + rollValue
            }

            if (targetStep > ChowkaBaraBoard.FINISH_STEP) {
                if (ruleset.exactFinishRequired) return@mapNotNull null
            }
            val clampedTarget = targetStep.coerceAtMost(ChowkaBaraBoard.FINISH_STEP)

            if (ruleset.requireCaptureForInnerRing &&
                clampedTarget >= ChowkaBaraBoard.INNER_RING_START_STEP &&
                !hasCaptured
            ) {
                return@mapNotNull null
            }

            val destCell = ChowkaBaraBoard.getCellAtStep(seat, totalPlayers, clampedTarget)
            if (!ruleset.allowOwnTokensSharing && clampedTarget < ChowkaBaraBoard.FINISH_STEP) {
                val occupiedByOwn = tokens.any { it == clampedTarget }
                if (occupiedByOwn) return@mapNotNull null
            }

            val captures = if (destCell !in ChowkaBaraBoard.safeCells) {
                findOpponentTokensAtCell(state, seat, destCell)
            } else {
                emptyList()
            }

            ChowkaBaraMove(
                seatIndex = seat,
                moveNumber = nextMoveNum,
                turnNumber = state.turnNumber,
                actionType = ChowkaBaraActionType.MOVE_TOKEN,
                rolledValue = rollValue,
                tokenIndex = tokenIdx,
                fromStep = currentStep,
                toStep = clampedTarget,
                capturedTokens = captures
            )
        }
    }

    override fun getLegalActions(
        state: ChowkaBaraGameState,
        ruleset: ChowkaBaraRuleset
    ): List<ChowkaBaraMove> {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return emptyList()
        val pendingRoll = state.pendingRollValue
        return if (pendingRoll == null) {
            // Possible roll throws (1, 2, 3, 4, 8)
            ruleset.cowrieValueMap.values.distinct().sorted().map { v ->
                ChowkaBaraMove(
                    seatIndex = state.activeSeatIndex,
                    moveNumber = state.moveCount + 1,
                    turnNumber = state.turnNumber,
                    actionType = ChowkaBaraActionType.THROW_COWRIES,
                    rolledValue = v
                )
            }
        } else {
            getLegalTokenMoves(state, pendingRoll, ruleset)
        }
    }

    override fun validateAction(
        state: ChowkaBaraGameState,
        action: ChowkaBaraMove,
        ruleset: ChowkaBaraRuleset
    ): String? {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return "Match is completed."
        if (action.moveNumber != state.moveCount + 1) return "Stale move number."
        if (action.seatIndex != state.activeSeatIndex) return "Not this player's turn."

        return when (action.actionType) {
            ChowkaBaraActionType.THROW_COWRIES -> {
                if (state.pendingRollValue != null) return "Move a token using your rolled ${state.pendingRollValue} first."
                val roll = action.rolledValue ?: return "Missing cowrie value."
                if (roll !in ruleset.cowrieValueMap.values) return "Invalid cowrie roll value $roll."
                null
            }
            ChowkaBaraActionType.MOVE_TOKEN -> {
                val pending = state.pendingRollValue ?: return "Throw the cowrie shells first."
                if (action.rolledValue != null && action.rolledValue != pending) {
                    return "Move roll must match pending throw $pending."
                }
                val tokenIdx = action.tokenIndex ?: return "Select a token to move."
                val legalMoves = getLegalTokenMoves(state, pending, ruleset)
                if (legalMoves.none { it.tokenIndex == tokenIdx }) {
                    val hasCaptured = (state.capturesBySeat[action.seatIndex] ?: 0) > 0
                    val currentStep = state.tokenSteps[action.seatIndex]?.getOrNull(tokenIdx)
                    return if (currentStep != null &&
                        currentStep + pending >= ChowkaBaraBoard.INNER_RING_START_STEP &&
                        ruleset.requireCaptureForInnerRing &&
                        !hasCaptured
                    ) {
                        "Capture at least 1 opponent token before entering the inner spiral."
                    } else {
                        "Selected token cannot legally move $pending steps."
                    }
                }
                null
            }
        }
    }

    override fun applyAction(
        state: ChowkaBaraGameState,
        action: ChowkaBaraMove,
        ruleset: ChowkaBaraRuleset,
        nowEpochMs: Long
    ): EngineActionOutcome<ChowkaBaraGameState> {
        val error = validateAction(state, action, ruleset)
        if (error != null) {
            return EngineActionOutcome.Failure("INVALID_CHOWKA_BARA_ACTION", error)
        }

        val playerName = state.players.first { it.seatIndex == action.seatIndex }.displayName
        val ts = if (action.timestampEpochMs == 0L) nowEpochMs else action.timestampEpochMs

        return when (action.actionType) {
            ChowkaBaraActionType.THROW_COWRIES -> {
                val rolled = action.rolledValue!!
                val legalMoves = getLegalTokenMoves(state, rolled, ruleset)
                val stamped = action.copy(timestampEpochMs = ts)
                val bonusFromRoll = rolled in ruleset.bonusTurnRolls

                if (legalMoves.isEmpty()) {
                    val nextSeat = (state.activeSeatIndex + 1) % state.players.size
                    val nextTurn = if (nextSeat == 0) state.turnNumber + 1 else state.turnNumber
                    val nextName = state.players.first { it.seatIndex == nextSeat }.displayName
                    EngineActionOutcome.Success(
                        state.copy(
                            activeSeatIndex = nextSeat,
                            pendingRollValue = null,
                            lastCowrieShells = action.cowrieShellsUp,
                            lastRollValue = rolled,
                            pendingBonusThrow = false,
                            statusMessage = "$playerName rolled $rolled (no legal move). $nextName's turn.",
                            moveCount = state.moveCount + 1,
                            turnNumber = nextTurn,
                            moveHistory = state.moveHistory + stamped,
                            lastMove = stamped,
                            updatedAtEpochMs = ts
                        )
                    )
                } else {
                    EngineActionOutcome.Success(
                        state.copy(
                            pendingRollValue = rolled,
                            lastCowrieShells = action.cowrieShellsUp,
                            lastRollValue = rolled,
                            pendingBonusThrow = bonusFromRoll,
                            statusMessage = "$playerName rolled $rolled. Tap a highlighted token to move.",
                            moveCount = state.moveCount + 1,
                            moveHistory = state.moveHistory + stamped,
                            lastMove = stamped,
                            updatedAtEpochMs = ts
                        )
                    )
                }
            }

            ChowkaBaraActionType.MOVE_TOKEN -> {
                val pending = state.pendingRollValue!!
                val chosen = getLegalTokenMoves(state, pending, ruleset)
                    .first { it.tokenIndex == action.tokenIndex }
                    .copy(timestampEpochMs = ts)

                val newTokenSteps = state.tokenSteps.mapValues { it.value.toMutableList() }.toMutableMap()
                val newCaptures = state.capturesBySeat.toMutableMap()

                newTokenSteps.getValue(action.seatIndex)[chosen.tokenIndex!!] = chosen.toStep!!

                val resetStep = if (ruleset.startOnHomeSafeCell) 0 else -1
                chosen.capturedTokens.forEach { (oppSeat, oppTokenIdx) ->
                    newTokenSteps.getValue(oppSeat)[oppTokenIdx] = resetStep
                    newCaptures[action.seatIndex] = (newCaptures[action.seatIndex] ?: 0) + 1
                }

                val capturedAny = chosen.capturedTokens.isNotEmpty()
                val bonusTurn = state.pendingBonusThrow || (ruleset.bonusTurnOnCapture && capturedAny)
                val immutableSteps = newTokenSteps.mapValues { it.value.toList() }
                val stamped = chosen

                val preWinState = state.copy(
                    tokenSteps = immutableSteps,
                    capturesBySeat = newCaptures.toMap(),
                    pendingRollValue = null,
                    pendingBonusThrow = false,
                    moveCount = state.moveCount + 1,
                    moveHistory = state.moveHistory + stamped,
                    lastMove = stamped,
                    updatedAtEpochMs = ts
                )

                val result = evaluateResult(preWinState, ruleset)
                if (result is GameResult.Winner) {
                    return EngineActionOutcome.Success(
                        preWinState.copy(
                            matchStatus = TraditionalMatchStatus.COMPLETED,
                            winnerSeatIndex = result.winningSeatIndex,
                            endReason = result.reason,
                            statusMessage = result.reason
                        )
                    )
                }

                val nextSeat = if (bonusTurn) state.activeSeatIndex else (state.activeSeatIndex + 1) % state.players.size
                val nextTurn = if (!bonusTurn && nextSeat == 0) state.turnNumber + 1 else state.turnNumber
                val nextName = state.players.first { it.seatIndex == nextSeat }.displayName
                val msg = when {
                    bonusTurn && capturedAny -> "$playerName captured a rival and earned a bonus throw!"
                    bonusTurn -> "$playerName earned a bonus throw for rolling $pending!"
                    else -> "$nextName's turn — cast the cowrie shells."
                }

                EngineActionOutcome.Success(
                    preWinState.copy(
                        activeSeatIndex = nextSeat,
                        turnNumber = nextTurn,
                        statusMessage = msg
                    )
                )
            }
        }
    }

    override fun evaluateResult(
        state: ChowkaBaraGameState,
        ruleset: ChowkaBaraRuleset
    ): GameResult {
        val winner = state.tokenSteps.entries.firstOrNull { (_, steps) ->
            steps.size == ruleset.tokensPerPlayer && steps.all { it >= ChowkaBaraBoard.FINISH_STEP }
        }
        return if (winner != null) {
            val player = state.players.first { it.seatIndex == winner.key }
            GameResult.Winner(
                winningSeatIndex = winner.key,
                winningPlayerId = player.displayName,
                reason = "${player.displayName} guided all ${ruleset.tokensPerPlayer} pawns home to the center!"
            )
        } else {
            GameResult.InProgress
        }
    }

    override fun reconstructFromMoves(
        matchId: String,
        ruleset: ChowkaBaraRuleset,
        players: List<TraditionalPlayerConfig>,
        moves: List<ChowkaBaraMove>,
        createdAtEpochMs: Long
    ): EngineActionOutcome<ChowkaBaraGameState> {
        var current = initializeMatch(matchId, ruleset, players, createdAtEpochMs)
        for (move in moves.sortedBy { it.moveNumber }) {
            when (val outcome = applyAction(current, move, ruleset, move.timestampEpochMs)) {
                is EngineActionOutcome.Success -> current = outcome.newState
                is EngineActionOutcome.Failure -> return outcome
            }
        }
        return EngineActionOutcome.Success(current)
    }

    private fun findOpponentTokensAtCell(
        state: ChowkaBaraGameState,
        movingSeat: Int,
        cell: GridCell
    ): List<Pair<Int, Int>> {
        val totalPlayers = state.players.size
        val hits = mutableListOf<Pair<Int, Int>>()
        state.tokenSteps.forEach { (seat, steps) ->
            if (seat != movingSeat) {
                steps.forEachIndexed { idx, step ->
                    if (step in 0 until ChowkaBaraBoard.FINISH_STEP) {
                        val oppCell = ChowkaBaraBoard.getCellAtStep(seat, totalPlayers, step)
                        if (oppCell == cell) {
                            hits += seat to idx
                        }
                    }
                }
            }
        }
        return hits
    }
}
