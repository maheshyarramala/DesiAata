package com.example.domain.game.games.ashtachamma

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
class AshtaChammaEngine @Inject constructor() :
    TraditionalGameEngine<AshtaChammaRuleset, AshtaChammaGameState, AshtaChammaMove> {

    override val gameId: GameId = GameId.ASHTA_CHAMMA
    override val engineVersion: String = "1.0.0"
    override val defaultRuleset: AshtaChammaRuleset = AshtaChammaRulesetCatalog.STANDARD_5X5
    override val availableRulesets: List<AshtaChammaRuleset> = AshtaChammaRulesetCatalog.ALL_RULESETS

    override fun initializeMatch(
        matchId: String,
        ruleset: AshtaChammaRuleset,
        players: List<TraditionalPlayerConfig>,
        nowEpochMs: Long
    ): AshtaChammaGameState {
        require(players.size in 2..4) { "Ashta Chamma supports 2 to 4 players." }
        val startStep = if (ruleset.requireEntryRoll) -1 else 0
        val initialTokens = players.associate { it.seatIndex to List(ruleset.tokensPerPlayer) { startStep } }
        val initialCaptures = players.associate { it.seatIndex to 0 }
        return AshtaChammaGameState(
            matchId = matchId,
            rulesetId = ruleset.rulesetId,
            engineVersion = ruleset.version,
            boardDimension = ruleset.boardDimension,
            players = players,
            tokenSteps = initialTokens,
            capturesBySeat = initialCaptures,
            activeSeatIndex = 0,
            isAwaitingThrow = true,
            statusMessage = "${players[0].displayName}: throw cowrie shells (1, 4, or 8 enters a pawn).",
            matchStatus = TraditionalMatchStatus.IN_PROGRESS,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun throwCowries(
        state: AshtaChammaGameState,
        ruleset: AshtaChammaRuleset,
        randomSource: RandomSource,
        nowEpochMs: Long = System.currentTimeMillis()
    ): AshtaChammaMove {
        val shells = CowrieShellThrower.throwShells(4, randomSource)
        val mouthsUp = shells.count { it }
        val rolled = ruleset.cowrieMapping[mouthsUp] ?: mouthsUp.coerceAtLeast(1)
        return AshtaChammaMove(
            seatIndex = state.activeSeatIndex,
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            actionType = AshtaChammaActionType.THROW_COWRIES,
            cowrieShellsUp = shells,
            rolledValue = rolled,
            timestampEpochMs = nowEpochMs
        )
    }

    fun getLegalTokenMovesForRoll(
        state: AshtaChammaGameState,
        rollValue: Int,
        rollQueueIndex: Int,
        ruleset: AshtaChammaRuleset
    ): List<AshtaChammaMove> {
        val board = AshtaChammaBoardCatalog.forDimension(ruleset.boardDimension)
        val seat = state.activeSeatIndex
        val tokens = state.tokenSteps[seat].orEmpty()
        val hasCaptured = (state.capturesBySeat[seat] ?: 0) > 0
        val totalPlayers = state.players.size
        val nextMoveNum = state.moveCount + 1

        return tokens.indices.mapNotNull { tokenIdx ->
            val currentStep = tokens[tokenIdx]
            if (currentStep >= board.finishStep) return@mapNotNull null

            val targetStep = if (currentStep < 0) {
                if (!ruleset.requireEntryRoll || rollValue in ruleset.entryRolls) 0 else return@mapNotNull null
            } else {
                currentStep + rollValue
            }

            if (targetStep > board.finishStep && ruleset.exactFinishRequired) {
                return@mapNotNull null
            }
            val clampedTarget = targetStep.coerceAtMost(board.finishStep)

            if (ruleset.requiresCaptureForInnerRing &&
                clampedTarget >= board.innerRingStartStep &&
                !hasCaptured
            ) {
                return@mapNotNull null
            }

            val destCell = board.getCellAtStep(seat, totalPlayers, clampedTarget)
            if (!ruleset.allowFriendlyStacking && clampedTarget < board.finishStep) {
                if (tokens.any { it == clampedTarget }) return@mapNotNull null
            }

            val captures = if (destCell !in board.safeCells) {
                findOpponentTokensAtCell(state, seat, destCell, board)
            } else {
                emptyList()
            }

            AshtaChammaMove(
                seatIndex = seat,
                moveNumber = nextMoveNum,
                turnNumber = state.turnNumber,
                actionType = AshtaChammaActionType.MOVE_TOKEN,
                rolledValue = rollValue,
                rollQueueIndex = rollQueueIndex,
                tokenIndex = tokenIdx,
                fromStep = currentStep,
                toStep = clampedTarget,
                capturedTokens = captures
            )
        }
    }

    override fun getLegalActions(
        state: AshtaChammaGameState,
        ruleset: AshtaChammaRuleset
    ): List<AshtaChammaMove> {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return emptyList()
        if (state.isAwaitingThrow) {
            return ruleset.cowrieMapping.values.distinct().sorted().map { v ->
                AshtaChammaMove(
                    seatIndex = state.activeSeatIndex,
                    moveNumber = state.moveCount + 1,
                    turnNumber = state.turnNumber,
                    actionType = AshtaChammaActionType.THROW_COWRIES,
                    rolledValue = v
                )
            }
        }
        return state.pendingRollQueue.flatMapIndexed { qIdx, rollVal ->
            getLegalTokenMovesForRoll(state, rollVal, qIdx, ruleset)
        }
    }

    override fun validateAction(
        state: AshtaChammaGameState,
        action: AshtaChammaMove,
        ruleset: AshtaChammaRuleset
    ): String? {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return "Match is completed."
        if (action.moveNumber != state.moveCount + 1) return "Stale move number."
        if (action.seatIndex != state.activeSeatIndex) return "Not this player's turn."

        return when (action.actionType) {
            AshtaChammaActionType.THROW_COWRIES -> {
                if (!state.isAwaitingThrow) return "Spend your queued cowrie rolls first."
                val roll = action.rolledValue ?: return "Missing cowrie value."
                if (roll !in ruleset.cowrieMapping.values) return "Invalid cowrie roll $roll."
                null
            }
            AshtaChammaActionType.MOVE_TOKEN -> {
                if (state.isAwaitingThrow) return "Finish throwing cowries before moving."
                val qVal = state.pendingRollQueue.getOrNull(action.rollQueueIndex)
                    ?: return "No roll available at queue index ${action.rollQueueIndex}."
                if (action.rolledValue != null && action.rolledValue != qVal) {
                    return "Move roll does not match queued roll $qVal."
                }
                val tokenIdx = action.tokenIndex ?: return "Select a pawn to move."
                val legal = getLegalTokenMovesForRoll(state, qVal, action.rollQueueIndex, ruleset)
                if (legal.none { it.tokenIndex == tokenIdx }) {
                    val board = AshtaChammaBoardCatalog.forDimension(ruleset.boardDimension)
                    val curStep = state.tokenSteps[action.seatIndex]?.getOrNull(tokenIdx)
                    val hasCap = (state.capturesBySeat[action.seatIndex] ?: 0) > 0
                    return when {
                        curStep == -1 && qVal !in ruleset.entryRolls ->
                            "Pawns in reserve need ${ruleset.entryRolls.sorted().joinToString("/")} to enter."
                        curStep != null && curStep >= 0 && curStep + qVal >= board.innerRingStartStep &&
                            ruleset.requiresCaptureForInnerRing && !hasCap ->
                            "Capture an opponent pawn first to unlock the inner spiral."
                        else -> "That pawn cannot move $qVal spaces."
                    }
                }
                null
            }
        }
    }

    override fun applyAction(
        state: AshtaChammaGameState,
        action: AshtaChammaMove,
        ruleset: AshtaChammaRuleset,
        nowEpochMs: Long
    ): EngineActionOutcome<AshtaChammaGameState> {
        val error = validateAction(state, action, ruleset)
        if (error != null) {
            return EngineActionOutcome.Failure("INVALID_ASHTA_CHAMMA_ACTION", error)
        }

        val playerName = state.players.first { it.seatIndex == action.seatIndex }.displayName
        val ts = if (action.timestampEpochMs == 0L) nowEpochMs else action.timestampEpochMs

        return when (action.actionType) {
            AshtaChammaActionType.THROW_COWRIES -> {
                val rolled = action.rolledValue!!
                val stamped = action.copy(timestampEpochMs = ts)
                val isSpecial = rolled in ruleset.specialRepeatRolls
                val nextSpecialCount = if (isSpecial) state.consecutiveSpecialThrows + 1 else 0

                // Classic 3-consecutive special throws (e.g. 3 Ashtas/Chammas in a row) forfeits pending rolls
                if (isSpecial && nextSpecialCount > ruleset.maxConsecutiveSpecialThrows) {
                    val nextSeat = (state.activeSeatIndex + 1) % state.players.size
                    val nextTurn = if (nextSeat == 0) state.turnNumber + 1 else state.turnNumber
                    val nextName = state.players.first { it.seatIndex == nextSeat }.displayName
                    return EngineActionOutcome.Success(
                        state.copy(
                            activeSeatIndex = nextSeat,
                            pendingRollQueue = emptyList(),
                            selectedRollIndex = 0,
                            isAwaitingThrow = true,
                            consecutiveSpecialThrows = 0,
                            lastCowrieShells = action.cowrieShellsUp,
                            lastRollValue = rolled,
                            statusMessage = "$playerName threw too many special rolls—turn passes to $nextName.",
                            moveCount = state.moveCount + 1,
                            turnNumber = nextTurn,
                            moveHistory = state.moveHistory + stamped,
                            lastMove = stamped,
                            updatedAtEpochMs = ts
                        )
                    )
                }

                val updatedQueue = state.pendingRollQueue + rolled
                if (isSpecial && nextSpecialCount < ruleset.maxConsecutiveSpecialThrows) {
                    EngineActionOutcome.Success(
                        state.copy(
                            pendingRollQueue = updatedQueue,
                            selectedRollIndex = 0,
                            isAwaitingThrow = true,
                            consecutiveSpecialThrows = nextSpecialCount,
                            lastCowrieShells = action.cowrieShellsUp,
                            lastRollValue = rolled,
                            statusMessage = "$playerName rolled $rolled! Bonus throw granted (${updatedQueue.joinToString("+")} queued).",
                            moveCount = state.moveCount + 1,
                            moveHistory = state.moveHistory + stamped,
                            lastMove = stamped,
                            updatedAtEpochMs = ts
                        )
                    )
                } else {
                    val anyLegal = updatedQueue.indices.any { idx ->
                        getLegalTokenMovesForRoll(state, updatedQueue[idx], idx, ruleset).isNotEmpty()
                    }
                    if (!anyLegal) {
                        val nextSeat = (state.activeSeatIndex + 1) % state.players.size
                        val nextTurn = if (nextSeat == 0) state.turnNumber + 1 else state.turnNumber
                        val nextName = state.players.first { it.seatIndex == nextSeat }.displayName
                        EngineActionOutcome.Success(
                            state.copy(
                                activeSeatIndex = nextSeat,
                                pendingRollQueue = emptyList(),
                                selectedRollIndex = 0,
                                isAwaitingThrow = true,
                                consecutiveSpecialThrows = 0,
                                lastCowrieShells = action.cowrieShellsUp,
                                lastRollValue = rolled,
                                statusMessage = "$playerName rolled ${updatedQueue.joinToString("+")} with no legal moves. $nextName's turn.",
                                moveCount = state.moveCount + 1,
                                turnNumber = nextTurn,
                                moveHistory = state.moveHistory + stamped,
                                lastMove = stamped,
                                updatedAtEpochMs = ts
                            )
                        )
                    } else {
                        val firstLegalIdx = updatedQueue.indices.first { idx ->
                            getLegalTokenMovesForRoll(state, updatedQueue[idx], idx, ruleset).isNotEmpty()
                        }
                        EngineActionOutcome.Success(
                            state.copy(
                                pendingRollQueue = updatedQueue,
                                selectedRollIndex = firstLegalIdx,
                                isAwaitingThrow = false,
                                consecutiveSpecialThrows = 0,
                                lastCowrieShells = action.cowrieShellsUp,
                                lastRollValue = rolled,
                                statusMessage = "$playerName rolled $rolled. Spend queued rolls (${updatedQueue.joinToString(", ")}).",
                                moveCount = state.moveCount + 1,
                                moveHistory = state.moveHistory + stamped,
                                lastMove = stamped,
                                updatedAtEpochMs = ts
                            )
                        )
                    }
                }
            }

            AshtaChammaActionType.MOVE_TOKEN -> {
                val rollVal = state.pendingRollQueue[action.rollQueueIndex]
                val chosen = getLegalTokenMovesForRoll(state, rollVal, action.rollQueueIndex, ruleset)
                    .first { it.tokenIndex == action.tokenIndex }
                    .copy(timestampEpochMs = ts)

                val newTokens = state.tokenSteps.mapValues { it.value.toMutableList() }.toMutableMap()
                val newCaptures = state.capturesBySeat.toMutableMap()
                newTokens.getValue(action.seatIndex)[chosen.tokenIndex!!] = chosen.toStep!!

                val resetStep = if (ruleset.requireEntryRoll) -1 else 0
                chosen.capturedTokens.forEach { (oppSeat, oppTokenIdx) ->
                    newTokens.getValue(oppSeat)[oppTokenIdx] = resetStep
                    newCaptures[action.seatIndex] = (newCaptures[action.seatIndex] ?: 0) + 1
                }

                val remainingQueue = state.pendingRollQueue.toMutableList().also {
                    it.removeAt(action.rollQueueIndex)
                }.toList()

                val immutableTokens = newTokens.mapValues { it.value.toList() }
                val baseAfterMove = state.copy(
                    tokenSteps = immutableTokens,
                    capturesBySeat = newCaptures.toMap(),
                    pendingRollQueue = remainingQueue,
                    moveCount = state.moveCount + 1,
                    moveHistory = state.moveHistory + chosen,
                    lastMove = chosen,
                    updatedAtEpochMs = ts
                )

                val result = evaluateResult(baseAfterMove, ruleset)
                if (result is GameResult.Winner) {
                    return EngineActionOutcome.Success(
                        baseAfterMove.copy(
                            matchStatus = TraditionalMatchStatus.COMPLETED,
                            winnerSeatIndex = result.winningSeatIndex,
                            endReason = result.reason,
                            statusMessage = result.reason,
                            pendingRollQueue = emptyList(),
                            isAwaitingThrow = false
                        )
                    )
                }

                val capturedAny = chosen.capturedTokens.isNotEmpty()
                val grantThrowOnCapture = ruleset.bonusThrowOnCapture && capturedAny
                if (grantThrowOnCapture) {
                    return EngineActionOutcome.Success(
                        baseAfterMove.copy(
                            isAwaitingThrow = true,
                            selectedRollIndex = 0,
                            statusMessage = "$playerName captured a pawn! Bonus throw awarded."
                        )
                    )
                }

                val playableRemainingIdx = remainingQueue.indices.firstOrNull { idx ->
                    getLegalTokenMovesForRoll(baseAfterMove, remainingQueue[idx], idx, ruleset).isNotEmpty()
                }

                if (playableRemainingIdx != null) {
                    EngineActionOutcome.Success(
                        baseAfterMove.copy(
                            selectedRollIndex = playableRemainingIdx,
                            isAwaitingThrow = false,
                            statusMessage = "$playerName: ${remainingQueue.size} roll(s) left (${remainingQueue.joinToString(", ")})."
                        )
                    )
                } else {
                    val nextSeat = (state.activeSeatIndex + 1) % state.players.size
                    val nextTurn = if (nextSeat == 0) state.turnNumber + 1 else state.turnNumber
                    val nextName = state.players.first { it.seatIndex == nextSeat }.displayName
                    EngineActionOutcome.Success(
                        baseAfterMove.copy(
                            activeSeatIndex = nextSeat,
                            pendingRollQueue = emptyList(),
                            selectedRollIndex = 0,
                            isAwaitingThrow = true,
                            consecutiveSpecialThrows = 0,
                            turnNumber = nextTurn,
                            statusMessage = "$nextName's turn — throw cowrie shells."
                        )
                    )
                }
            }
        }
    }

    override fun evaluateResult(
        state: AshtaChammaGameState,
        ruleset: AshtaChammaRuleset
    ): GameResult {
        val board = AshtaChammaBoardCatalog.forDimension(ruleset.boardDimension)
        val winner = state.tokenSteps.entries.firstOrNull { (_, steps) ->
            steps.size == ruleset.tokensPerPlayer && steps.all { it >= board.finishStep }
        }
        return if (winner != null) {
            val p = state.players.first { it.seatIndex == winner.key }
            GameResult.Winner(
                winningSeatIndex = winner.key,
                winningPlayerId = p.displayName,
                reason = "${p.displayName} brought all ${ruleset.tokensPerPlayer} pawns home in Ashta Chamma!"
            )
        } else {
            GameResult.InProgress
        }
    }

    override fun reconstructFromMoves(
        matchId: String,
        ruleset: AshtaChammaRuleset,
        players: List<TraditionalPlayerConfig>,
        moves: List<AshtaChammaMove>,
        createdAtEpochMs: Long
    ): EngineActionOutcome<AshtaChammaGameState> {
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
        state: AshtaChammaGameState,
        movingSeat: Int,
        cell: AshtaCell,
        board: AshtaChammaBoardLayout
    ): List<Pair<Int, Int>> {
        val totalPlayers = state.players.size
        val hits = mutableListOf<Pair<Int, Int>>()
        state.tokenSteps.forEach { (seat, steps) ->
            if (seat != movingSeat) {
                steps.forEachIndexed { idx, step ->
                    if (step in 0 until board.finishStep) {
                        if (board.getCellAtStep(seat, totalPlayers, step) == cell) {
                            hits += seat to idx
                        }
                    }
                }
            }
        }
        return hits
    }
}
