package com.example.domain.game.games.pagade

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
class PagadeEngine @Inject constructor() :
    TraditionalGameEngine<PagadeRuleset, PagadeGameState, PagadeMove> {

    override val gameId: GameId = GameId.PAGADE
    override val engineVersion: String = "1.0.0"
    override val defaultRuleset: PagadeRuleset = PagadeRulesetCatalog.KARNATAKA_CLASSIC
    override val availableRulesets: List<PagadeRuleset> = PagadeRulesetCatalog.ALL_RULESETS

    override fun initializeMatch(
        matchId: String,
        ruleset: PagadeRuleset,
        players: List<TraditionalPlayerConfig>,
        nowEpochMs: Long
    ): PagadeGameState {
        require(players.size == 2 || players.size == 4) { "Pagade supports 2 or 4 players." }
        val initialTokens = players.associate { it.seatIndex to List(ruleset.tokensPerPlayer) { -1 } }
        val initialCaptures = players.associate { it.seatIndex to 0 }
        return PagadeGameState(
            matchId = matchId,
            rulesetId = ruleset.rulesetId,
            engineVersion = ruleset.version,
            players = players,
            tokenSteps = initialTokens,
            capturesBySeat = initialCaptures,
            activeSeatIndex = 0,
            statusMessage = "${players[0].displayName}: roll the two stick dice (Paga).",
            matchStatus = TraditionalMatchStatus.IN_PROGRESS,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun rollStickDice(
        state: PagadeGameState,
        ruleset: PagadeRuleset,
        randomSource: RandomSource,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PagadeMove {
        val faces = ruleset.stickDieFaces
        val d1 = faces[randomSource.nextInt(faces.size)]
        val d2 = faces[randomSource.nextInt(faces.size)]
        return PagadeMove(
            seatIndex = state.activeSeatIndex,
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            actionType = PagadeActionType.ROLL_STICK_DICE,
            stickDicePair = listOf(d1, d2),
            timestampEpochMs = nowEpochMs
        )
    }

    fun getLegalMovesForDie(
        state: PagadeGameState,
        dieIndex: Int,
        ruleset: PagadeRuleset
    ): List<PagadeMove> {
        val value = state.pendingDice.getOrNull(dieIndex) ?: return emptyList()
        return buildTokenMoves(
            state = state,
            stepValue = value,
            actionType = PagadeActionType.MOVE_SINGLE_DIE,
            dieIndexUsed = dieIndex,
            isDoubles = state.lastDicePair.size == 2 && state.lastDicePair[0] == state.lastDicePair[1],
            ruleset = ruleset
        )
    }

    fun getLegalCombinedMoves(
        state: PagadeGameState,
        ruleset: PagadeRuleset
    ): List<PagadeMove> {
        if (!ruleset.allowCombinedDiceMove || state.pendingDice.size != 2) return emptyList()
        val combined = state.pendingDice.sum()
        return buildTokenMoves(
            state = state,
            stepValue = combined,
            actionType = PagadeActionType.MOVE_COMBINED_DICE,
            dieIndexUsed = null,
            isDoubles = state.lastDicePair.size == 2 && state.lastDicePair[0] == state.lastDicePair[1],
            ruleset = ruleset
        )
    }

    private fun buildTokenMoves(
        state: PagadeGameState,
        stepValue: Int,
        actionType: PagadeActionType,
        dieIndexUsed: Int?,
        isDoubles: Boolean,
        ruleset: PagadeRuleset
    ): List<PagadeMove> {
        val seat = state.activeSeatIndex
        val tokens = state.tokenSteps[seat].orEmpty()
        val allReserve = tokens.all { it < 0 }
        val totalPlayers = state.players.size
        val nextMoveNum = state.moveCount + 1

        return tokens.indices.mapNotNull { tokenIdx ->
            val currentStep = tokens[tokenIdx]
            if (currentStep >= PagadeBoard.FINISH_STEP) return@mapNotNull null

            val targetStep = if (currentStep < 0) {
                val singleAllows = stepValue in ruleset.entryDieValues
                val canEnter = singleAllows || isDoubles || (ruleset.firstPawnFreeEntry && allReserve)
                if (canEnter && actionType == PagadeActionType.MOVE_SINGLE_DIE) 0 else return@mapNotNull null
            } else {
                currentStep + stepValue
            }

            if (targetStep > PagadeBoard.FINISH_STEP && ruleset.exactFinishRequired) {
                return@mapNotNull null
            }
            val clampedTarget = targetStep.coerceAtMost(PagadeBoard.FINISH_STEP)
            val destCell = PagadeBoard.getCellAtStep(seat, totalPlayers, clampedTarget)

            val isHomeColumn = clampedTarget >= PagadeBoard.HOME_COLUMN_START_STEP
            val isSafe = isHomeColumn || destCell in PagadeBoard.flowerSafeCells

            val captures = if (!isSafe) {
                findCapturableOpponentTokensAtCell(state, seat, destCell, ruleset)
            } else {
                emptyList()
            }

            // If destination holds an opponent Jodi (2+ stacked pawns) and Jodi shield is active,
            // a single moving pawn cannot land/capture there unless safe cell.
            if (!isSafe && ruleset.jodiShieldEnabled) {
                val hasOpponentJodi = opponentHasJodiAt(state, seat, destCell)
                if (hasOpponentJodi) return@mapNotNull null
            }

            PagadeMove(
                seatIndex = seat,
                moveNumber = nextMoveNum,
                turnNumber = state.turnNumber,
                actionType = actionType,
                stepValueUsed = stepValue,
                diceIndexUsed = dieIndexUsed,
                tokenIndex = tokenIdx,
                fromStep = currentStep,
                toStep = clampedTarget,
                capturedTokens = captures
            )
        }
    }

    override fun getLegalActions(
        state: PagadeGameState,
        ruleset: PagadeRuleset
    ): List<PagadeMove> {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return emptyList()
        if (state.pendingDice.isEmpty()) {
            val faces = ruleset.stickDieFaces
            return faces.flatMap { d1 ->
                faces.map { d2 ->
                    PagadeMove(
                        seatIndex = state.activeSeatIndex,
                        moveNumber = state.moveCount + 1,
                        turnNumber = state.turnNumber,
                        actionType = PagadeActionType.ROLL_STICK_DICE,
                        stickDicePair = listOf(d1, d2)
                    )
                }
            }
        }
        val singleMoves = state.pendingDice.indices.flatMap { getLegalMovesForDie(state, it, ruleset) }
        val combined = getLegalCombinedMoves(state, ruleset)
        return singleMoves + combined
    }

    override fun validateAction(
        state: PagadeGameState,
        action: PagadeMove,
        ruleset: PagadeRuleset
    ): String? {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return "Match is completed."
        if (action.moveNumber != state.moveCount + 1) return "Stale move number."
        if (action.seatIndex != state.activeSeatIndex) return "Not this player's turn."

        return when (action.actionType) {
            PagadeActionType.ROLL_STICK_DICE -> {
                if (state.pendingDice.isNotEmpty()) return "Spend your current stick dice (${state.pendingDice.joinToString("+")}) first."
                if (action.stickDicePair.size != 2 || action.stickDicePair.any { it !in ruleset.stickDieFaces }) {
                    return "Invalid stick-dice pair."
                }
                null
            }
            PagadeActionType.MOVE_SINGLE_DIE -> {
                val dieIdx = action.diceIndexUsed ?: return "Missing die index."
                if (dieIdx !in state.pendingDice.indices) return "Invalid die selection."
                val tokenIdx = action.tokenIndex ?: return "Select a pawn."
                val legal = getLegalMovesForDie(state, dieIdx, ruleset)
                if (legal.none { it.tokenIndex == tokenIdx }) {
                    "Selected pawn cannot move ${state.pendingDice[dieIdx]} steps."
                } else null
            }
            PagadeActionType.MOVE_COMBINED_DICE -> {
                if (!ruleset.allowCombinedDiceMove) return "Combined dice move is disabled."
                if (state.pendingDice.size != 2) return "Both stick dice are required to combine."
                val tokenIdx = action.tokenIndex ?: return "Select a pawn."
                val legal = getLegalCombinedMoves(state, ruleset)
                if (legal.none { it.tokenIndex == tokenIdx }) {
                    "Selected pawn cannot move combined ${state.pendingDice.sum()} steps."
                } else null
            }
        }
    }

    override fun applyAction(
        state: PagadeGameState,
        action: PagadeMove,
        ruleset: PagadeRuleset,
        nowEpochMs: Long
    ): EngineActionOutcome<PagadeGameState> {
        val error = validateAction(state, action, ruleset)
        if (error != null) {
            return EngineActionOutcome.Failure("INVALID_PAGADE_ACTION", error)
        }
        val playerName = state.players.first { it.seatIndex == action.seatIndex }.displayName
        val ts = if (action.timestampEpochMs == 0L) nowEpochMs else action.timestampEpochMs

        return when (action.actionType) {
            PagadeActionType.ROLL_STICK_DICE -> {
                val pair = action.stickDicePair
                val stamped = action.copy(timestampEpochMs = ts)
                val isDoubles = pair[0] == pair[1]
                val candidate = state.copy(
                    pendingDice = pair,
                    selectedDieIndex = 0,
                    useCombinedDice = false,
                    lastDicePair = pair,
                    pendingBonusRoll = isDoubles && ruleset.bonusRollOnDoubles,
                    moveCount = state.moveCount + 1,
                    moveHistory = state.moveHistory + stamped,
                    lastMove = stamped,
                    updatedAtEpochMs = ts
                )
                val legal = getLegalActions(candidate, ruleset)
                if (legal.isEmpty()) {
                    val nextSeat = (state.activeSeatIndex + 1) % state.players.size
                    val nextTurn = if (nextSeat == 0) state.turnNumber + 1 else state.turnNumber
                    val nextName = state.players.first { it.seatIndex == nextSeat }.displayName
                    EngineActionOutcome.Success(
                        candidate.copy(
                            activeSeatIndex = nextSeat,
                            pendingDice = emptyList(),
                            pendingBonusRoll = false,
                            turnNumber = nextTurn,
                            statusMessage = "$playerName rolled ${pair[0]} & ${pair[1]} (no legal moves). $nextName's turn."
                        )
                    )
                } else {
                    val firstValidDie = pair.indices.firstOrNull {
                        getLegalMovesForDie(candidate, it, ruleset).isNotEmpty()
                    } ?: 0
                    val defaultCombined = pair.indices.all { getLegalMovesForDie(candidate, it, ruleset).isEmpty() } &&
                        getLegalCombinedMoves(candidate, ruleset).isNotEmpty()
                    EngineActionOutcome.Success(
                        candidate.copy(
                            selectedDieIndex = firstValidDie,
                            useCombinedDice = defaultCombined,
                            statusMessage = "$playerName rolled ${pair[0]} & ${pair[1]}. Split across pawns or combine (${pair.sum()})."
                        )
                    )
                }
            }

            PagadeActionType.MOVE_SINGLE_DIE, PagadeActionType.MOVE_COMBINED_DICE -> {
                val chosen = if (action.actionType == PagadeActionType.MOVE_SINGLE_DIE) {
                    getLegalMovesForDie(state, action.diceIndexUsed!!, ruleset)
                        .first { it.tokenIndex == action.tokenIndex }
                } else {
                    getLegalCombinedMoves(state, ruleset)
                        .first { it.tokenIndex == action.tokenIndex }
                }.copy(timestampEpochMs = ts)

                val newTokens = state.tokenSteps.mapValues { it.value.toMutableList() }.toMutableMap()
                val newCaptures = state.capturesBySeat.toMutableMap()
                newTokens.getValue(action.seatIndex)[chosen.tokenIndex!!] = chosen.toStep!!

                chosen.capturedTokens.forEach { (oppSeat, oppIdx) ->
                    newTokens.getValue(oppSeat)[oppIdx] = -1
                    newCaptures[action.seatIndex] = (newCaptures[action.seatIndex] ?: 0) + 1
                }

                val remainingDice = if (action.actionType == PagadeActionType.MOVE_COMBINED_DICE) {
                    emptyList()
                } else {
                    state.pendingDice.toMutableList().also { it.removeAt(action.diceIndexUsed!!) }.toList()
                }

                val capturedAny = chosen.capturedTokens.isNotEmpty()
                val earnedBonus = state.pendingBonusRoll || (ruleset.bonusRollOnCapture && capturedAny)
                val baseAfterMove = state.copy(
                    tokenSteps = newTokens.mapValues { it.value.toList() },
                    capturesBySeat = newCaptures.toMap(),
                    pendingDice = remainingDice,
                    selectedDieIndex = 0,
                    useCombinedDice = false,
                    pendingBonusRoll = earnedBonus,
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
                            pendingDice = emptyList(),
                            pendingBonusRoll = false
                        )
                    )
                }

                val hasMoveWithRemaining = remainingDice.indices.any {
                    getLegalMovesForDie(baseAfterMove, it, ruleset).isNotEmpty()
                }

                if (remainingDice.isNotEmpty() && hasMoveWithRemaining) {
                    EngineActionOutcome.Success(
                        baseAfterMove.copy(
                            statusMessage = "$playerName: move remaining stick die (${remainingDice.joinToString(", ")})."
                        )
                    )
                } else if (earnedBonus) {
                    EngineActionOutcome.Success(
                        baseAfterMove.copy(
                            pendingDice = emptyList(),
                            pendingBonusRoll = false,
                            statusMessage = if (capturedAny) {
                                "$playerName captured a pawn! Bonus stick-dice roll."
                            } else {
                                "$playerName rolled doubles! Bonus stick-dice roll."
                            }
                        )
                    )
                } else {
                    val nextSeat = (state.activeSeatIndex + 1) % state.players.size
                    val nextTurn = if (nextSeat == 0) state.turnNumber + 1 else state.turnNumber
                    val nextName = state.players.first { it.seatIndex == nextSeat }.displayName
                    EngineActionOutcome.Success(
                        baseAfterMove.copy(
                            activeSeatIndex = nextSeat,
                            pendingDice = emptyList(),
                            pendingBonusRoll = false,
                            turnNumber = nextTurn,
                            statusMessage = "$nextName's turn — roll stick dice."
                        )
                    )
                }
            }
        }
    }

    override fun evaluateResult(
        state: PagadeGameState,
        ruleset: PagadeRuleset
    ): GameResult {
        val winner = state.tokenSteps.entries.firstOrNull { (_, steps) ->
            steps.size == ruleset.tokensPerPlayer && steps.all { it >= PagadeBoard.FINISH_STEP }
        }
        return if (winner != null) {
            val player = state.players.first { it.seatIndex == winner.key }
            GameResult.Winner(
                winningSeatIndex = winner.key,
                winningPlayerId = player.displayName,
                reason = "${player.displayName} guided all ${ruleset.tokensPerPlayer} pawns to the central Mane!"
            )
        } else {
            GameResult.InProgress
        }
    }

    override fun reconstructFromMoves(
        matchId: String,
        ruleset: PagadeRuleset,
        players: List<TraditionalPlayerConfig>,
        moves: List<PagadeMove>,
        createdAtEpochMs: Long
    ): EngineActionOutcome<PagadeGameState> {
        var current = initializeMatch(matchId, ruleset, players, createdAtEpochMs)
        for (move in moves.sortedBy { it.moveNumber }) {
            when (val outcome = applyAction(current, move, ruleset, move.timestampEpochMs)) {
                is EngineActionOutcome.Success -> current = outcome.newState
                is EngineActionOutcome.Failure -> return outcome
            }
        }
        return EngineActionOutcome.Success(current)
    }

    private fun opponentHasJodiAt(
        state: PagadeGameState,
        movingSeat: Int,
        cell: PagadeCell
    ): Boolean {
        val totalPlayers = state.players.size
        return state.tokenSteps.any { (seat, steps) ->
            if (seat == movingSeat) return@any false
            val countAtCell = steps.count { step ->
                step in 0 until PagadeBoard.HOME_COLUMN_START_STEP &&
                    PagadeBoard.getCellAtStep(seat, totalPlayers, step) == cell
            }
            countAtCell >= 2
        }
    }

    private fun findCapturableOpponentTokensAtCell(
        state: PagadeGameState,
        movingSeat: Int,
        cell: PagadeCell,
        ruleset: PagadeRuleset
    ): List<Pair<Int, Int>> {
        val totalPlayers = state.players.size
        val hits = mutableListOf<Pair<Int, Int>>()
        state.tokenSteps.forEach { (seat, steps) ->
            if (seat != movingSeat) {
                val atCell = steps.mapIndexedNotNull { idx, step ->
                    if (step in 0 until PagadeBoard.HOME_COLUMN_START_STEP &&
                        PagadeBoard.getCellAtStep(seat, totalPlayers, step) == cell
                    ) {
                        seat to idx
                    } else null
                }
                if (!(ruleset.jodiShieldEnabled && atCell.size >= 2)) {
                    hits += atCell
                }
            }
        }
        return hits
    }
}
