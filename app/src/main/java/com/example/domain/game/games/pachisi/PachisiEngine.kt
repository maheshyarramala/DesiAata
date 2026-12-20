package com.example.domain.game.games.pachisi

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
class PachisiEngine @Inject constructor() :
    TraditionalGameEngine<PachisiRuleset, PachisiGameState, PachisiMove> {

    override val gameId: GameId = GameId.PACHISI
    override val engineVersion: String = "1.0.0"
    override val defaultRuleset: PachisiRuleset = PachisiRulesetCatalog.ROYAL_CROSS_SOLO
    override val availableRulesets: List<PachisiRuleset> = PachisiRulesetCatalog.ALL_RULESETS

    override fun initializeMatch(
        matchId: String,
        ruleset: PachisiRuleset,
        players: List<TraditionalPlayerConfig>,
        nowEpochMs: Long
    ): PachisiGameState {
        require(players.size == 2 || players.size == 4) { "Pachisi supports 2 or 4 players." }
        val configuredPlayers = if (ruleset.teamPartnershipEnabled && players.size == 4) {
            players.map { it.copy(teamIndex = it.seatIndex % 2) }
        } else {
            players
        }
        val initialTokens = configuredPlayers.associate { it.seatIndex to List(ruleset.tokensPerPlayer) { -1 } }
        val initialCaptures = configuredPlayers.associate { it.seatIndex to 0 }
        return PachisiGameState(
            matchId = matchId,
            rulesetId = ruleset.rulesetId,
            engineVersion = ruleset.version,
            players = configuredPlayers,
            tokenSteps = initialTokens,
            capturesBySeat = initialCaptures,
            activeSeatIndex = 0,
            statusMessage = "${configuredPlayers[0].displayName}: throw 6 cowries.",
            matchStatus = TraditionalMatchStatus.IN_PROGRESS,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun throwCowries(
        state: PachisiGameState,
        ruleset: PachisiRuleset,
        randomSource: RandomSource,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PachisiMove {
        val shells = CowrieShellThrower.throwShells(ruleset.cowrieCount, randomSource)
        val mouthsUp = shells.count { it }
        val rolled = ruleset.cowrieValueMap[mouthsUp] ?: mouthsUp.coerceAtLeast(2)
        return PachisiMove(
            seatIndex = state.activeSeatIndex,
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            actionType = PachisiActionType.THROW_COWRIES,
            cowrieShellsUp = shells,
            rolledValue = rolled,
            timestampEpochMs = nowEpochMs
        )
    }

    fun getLegalTokenMoves(
        state: PachisiGameState,
        rollValue: Int,
        ruleset: PachisiRuleset
    ): List<PachisiMove> {
        val seat = state.activeSeatIndex
        val tokens = state.tokenSteps[seat].orEmpty()
        val allReserve = tokens.all { it < 0 }
        val totalPlayers = state.players.size
        val nextMoveNum = state.moveCount + 1

        return tokens.indices.mapNotNull { tokenIdx ->
            val currentStep = tokens[tokenIdx]
            if (currentStep >= PachisiBoard.FINISH_STEP) return@mapNotNull null

            val targetStep = if (currentStep < 0) {
                val canEnter = rollValue in ruleset.graceThrows || (ruleset.firstTokenFreeEntry && allReserve)
                if (canEnter) 0 else return@mapNotNull null
            } else {
                currentStep + rollValue
            }

            if (targetStep > PachisiBoard.FINISH_STEP && ruleset.exactFinishRequired) {
                return@mapNotNull null
            }
            val clampedTarget = targetStep.coerceAtMost(PachisiBoard.FINISH_STEP)
            val destCell = PachisiBoard.getCellAtStep(seat, totalPlayers, clampedTarget)

            val isHomeReturnLane = clampedTarget in PachisiBoard.HOME_COLUMN_RETURN_START_STEP until PachisiBoard.FINISH_STEP
            val isSafe = clampedTarget == PachisiBoard.FINISH_STEP ||
                isHomeReturnLane ||
                destCell in PachisiBoard.castleSafeCells ||
                destCell in PachisiBoard.charkoniCells

            val captures = if (!isSafe) {
                findOpponentTokensAtCell(state, seat, destCell, ruleset)
            } else {
                emptyList()
            }

            PachisiMove(
                seatIndex = seat,
                moveNumber = nextMoveNum,
                turnNumber = state.turnNumber,
                actionType = PachisiActionType.MOVE_TOKEN,
                rolledValue = rollValue,
                tokenIndex = tokenIdx,
                fromStep = currentStep,
                toStep = clampedTarget,
                capturedTokens = captures
            )
        }
    }

    override fun getLegalActions(
        state: PachisiGameState,
        ruleset: PachisiRuleset
    ): List<PachisiMove> {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return emptyList()
        val pending = state.pendingRollValue
        if (pending == null) {
            return ruleset.cowrieValueMap.values.distinct().sorted().map { v ->
                PachisiMove(
                    seatIndex = state.activeSeatIndex,
                    moveNumber = state.moveCount + 1,
                    turnNumber = state.turnNumber,
                    actionType = PachisiActionType.THROW_COWRIES,
                    rolledValue = v
                )
            }
        }
        val tokenMoves = getLegalTokenMoves(state, pending, ruleset)
        return if (ruleset.allowVoluntaryPass) {
            tokenMoves + PachisiMove(
                seatIndex = state.activeSeatIndex,
                moveNumber = state.moveCount + 1,
                turnNumber = state.turnNumber,
                actionType = PachisiActionType.PASS_TURN,
                rolledValue = pending
            )
        } else {
            tokenMoves
        }
    }

    override fun validateAction(
        state: PachisiGameState,
        action: PachisiMove,
        ruleset: PachisiRuleset
    ): String? {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return "Match is completed."
        if (action.moveNumber != state.moveCount + 1) return "Stale move number."
        if (action.seatIndex != state.activeSeatIndex) return "Not this player's turn."

        return when (action.actionType) {
            PachisiActionType.THROW_COWRIES -> {
                if (state.pendingRollValue != null) return "Move a pawn or Pass your ${state.pendingRollValue} first."
                val roll = action.rolledValue ?: return "Missing cowrie value."
                if (roll !in ruleset.cowrieValueMap.values) return "Invalid 6-cowrie throw $roll."
                null
            }
            PachisiActionType.PASS_TURN -> {
                if (state.pendingRollValue == null) return "Throw cowries before passing."
                if (!ruleset.allowVoluntaryPass) return "Voluntary pass is disabled in this ruleset."
                null
            }
            PachisiActionType.MOVE_TOKEN -> {
                val pending = state.pendingRollValue ?: return "Throw cowries first."
                val tokenIdx = action.tokenIndex ?: return "Select a pawn."
                val legal = getLegalTokenMoves(state, pending, ruleset)
                if (legal.none { it.tokenIndex == tokenIdx }) {
                    val step = state.tokenSteps[action.seatIndex]?.getOrNull(tokenIdx)
                    return if (step == -1 && pending !in ruleset.graceThrows) {
                        "Need a grace throw (${ruleset.graceThrows.sorted().joinToString("/")}) to enter additional pawns."
                    } else {
                        "Selected pawn cannot legally move $pending steps."
                    }
                }
                null
            }
        }
    }

    override fun applyAction(
        state: PachisiGameState,
        action: PachisiMove,
        ruleset: PachisiRuleset,
        nowEpochMs: Long
    ): EngineActionOutcome<PachisiGameState> {
        val error = validateAction(state, action, ruleset)
        if (error != null) {
            return EngineActionOutcome.Failure("INVALID_PACHISI_ACTION", error)
        }
        val playerName = state.players.first { it.seatIndex == action.seatIndex }.displayName
        val ts = if (action.timestampEpochMs == 0L) nowEpochMs else action.timestampEpochMs

        return when (action.actionType) {
            PachisiActionType.THROW_COWRIES -> {
                val rolled = action.rolledValue!!
                val stamped = action.copy(timestampEpochMs = ts)
                val legal = getLegalTokenMoves(state, rolled, ruleset)
                val isGrace = rolled in ruleset.graceThrows

                if (legal.isEmpty()) {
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
                    val label = when (rolled) {
                        25 -> "25 (Pachis!)"
                        10 -> "10 (Dus!)"
                        else -> "$rolled"
                    }
                    EngineActionOutcome.Success(
                        state.copy(
                            pendingRollValue = rolled,
                            lastCowrieShells = action.cowrieShellsUp,
                            lastRollValue = rolled,
                            pendingBonusThrow = isGrace && ruleset.bonusThrowOnGrace,
                            statusMessage = "$playerName threw $label — tap a pawn to advance or Pass.",
                            moveCount = state.moveCount + 1,
                            moveHistory = state.moveHistory + stamped,
                            lastMove = stamped,
                            updatedAtEpochMs = ts
                        )
                    )
                }
            }

            PachisiActionType.PASS_TURN -> {
                val stamped = action.copy(rolledValue = state.pendingRollValue, timestampEpochMs = ts)
                val nextSeat = (state.activeSeatIndex + 1) % state.players.size
                val nextTurn = if (nextSeat == 0) state.turnNumber + 1 else state.turnNumber
                val nextName = state.players.first { it.seatIndex == nextSeat }.displayName
                EngineActionOutcome.Success(
                    state.copy(
                        activeSeatIndex = nextSeat,
                        pendingRollValue = null,
                        pendingBonusThrow = false,
                        statusMessage = "$playerName passed. $nextName's turn.",
                        moveCount = state.moveCount + 1,
                        turnNumber = nextTurn,
                        moveHistory = state.moveHistory + stamped,
                        lastMove = stamped,
                        updatedAtEpochMs = ts
                    )
                )
            }

            PachisiActionType.MOVE_TOKEN -> {
                val pending = state.pendingRollValue!!
                val chosen = getLegalTokenMoves(state, pending, ruleset)
                    .first { it.tokenIndex == action.tokenIndex }
                    .copy(timestampEpochMs = ts)

                val newTokens = state.tokenSteps.mapValues { it.value.toMutableList() }.toMutableMap()
                val newCaptures = state.capturesBySeat.toMutableMap()
                newTokens.getValue(action.seatIndex)[chosen.tokenIndex!!] = chosen.toStep!!

                chosen.capturedTokens.forEach { (oppSeat, oppIdx) ->
                    newTokens.getValue(oppSeat)[oppIdx] = -1
                    newCaptures[action.seatIndex] = (newCaptures[action.seatIndex] ?: 0) + 1
                }

                val capturedAny = chosen.capturedTokens.isNotEmpty()
                val bonusTurn = state.pendingBonusThrow || (ruleset.bonusThrowOnCapture && capturedAny)
                val immutableTokens = newTokens.mapValues { it.value.toList() }

                val preWin = state.copy(
                    tokenSteps = immutableTokens,
                    capturesBySeat = newCaptures.toMap(),
                    pendingRollValue = null,
                    pendingBonusThrow = false,
                    moveCount = state.moveCount + 1,
                    moveHistory = state.moveHistory + chosen,
                    lastMove = chosen,
                    updatedAtEpochMs = ts
                )

                val result = evaluateResult(preWin, ruleset)
                if (result is GameResult.Winner) {
                    return EngineActionOutcome.Success(
                        preWin.copy(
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
                    bonusTurn && capturedAny -> "$playerName captured a pawn and won a bonus throw!"
                    bonusTurn -> "$playerName earned a bonus throw for rolling $pending!"
                    else -> "$nextName's turn — cast 6 cowries."
                }
                EngineActionOutcome.Success(
                    preWin.copy(
                        activeSeatIndex = nextSeat,
                        turnNumber = nextTurn,
                        statusMessage = msg
                    )
                )
            }
        }
    }

    override fun evaluateResult(
        state: PachisiGameState,
        ruleset: PachisiRuleset
    ): GameResult {
        if (ruleset.teamPartnershipEnabled && state.players.size == 4) {
            val team0Finished = listOf(0, 2).all { seat ->
                state.tokenSteps[seat].orEmpty().all { it >= PachisiBoard.FINISH_STEP }
            }
            if (team0Finished) {
                return GameResult.Winner(
                    winningSeatIndex = 0,
                    winningPlayerId = "${state.players[0].displayName} & ${state.players[2].displayName}",
                    reason = "Team 1 (${state.players[0].displayName} & ${state.players[2].displayName}) returned all 8 pawns to the Charkoni!"
                )
            }
            val team1Finished = listOf(1, 3).all { seat ->
                state.tokenSteps[seat].orEmpty().all { it >= PachisiBoard.FINISH_STEP }
            }
            if (team1Finished) {
                return GameResult.Winner(
                    winningSeatIndex = 1,
                    winningPlayerId = "${state.players[1].displayName} & ${state.players[3].displayName}",
                    reason = "Team 2 (${state.players[1].displayName} & ${state.players[3].displayName}) returned all 8 pawns to the Charkoni!"
                )
            }
            return GameResult.InProgress
        }

        val winner = state.tokenSteps.entries.firstOrNull { (_, steps) ->
            steps.size == ruleset.tokensPerPlayer && steps.all { it >= PachisiBoard.FINISH_STEP }
        }
        return if (winner != null) {
            val player = state.players.first { it.seatIndex == winner.key }
            GameResult.Winner(
                winningSeatIndex = winner.key,
                winningPlayerId = player.displayName,
                reason = "${player.displayName} returned all ${ruleset.tokensPerPlayer} pawns to the central Charkoni!"
            )
        } else {
            GameResult.InProgress
        }
    }

    override fun reconstructFromMoves(
        matchId: String,
        ruleset: PachisiRuleset,
        players: List<TraditionalPlayerConfig>,
        moves: List<PachisiMove>,
        createdAtEpochMs: Long
    ): EngineActionOutcome<PachisiGameState> {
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
        state: PachisiGameState,
        movingSeat: Int,
        cell: PachisiCell,
        ruleset: PachisiRuleset
    ): List<Pair<Int, Int>> {
        val totalPlayers = state.players.size
        val movingTeam = state.players.firstOrNull { it.seatIndex == movingSeat }?.teamIndex
        val hits = mutableListOf<Pair<Int, Int>>()
        state.tokenSteps.forEach { (seat, steps) ->
            if (seat == movingSeat) return@forEach
            if (ruleset.teamPartnershipEnabled && movingTeam != null) {
                val otherTeam = state.players.firstOrNull { it.seatIndex == seat }?.teamIndex
                if (otherTeam == movingTeam) return@forEach
            }
            steps.forEachIndexed { idx, step ->
                if (step in 0 until PachisiBoard.HOME_COLUMN_RETURN_START_STEP) {
                    if (PachisiBoard.getCellAtStep(seat, totalPlayers, step) == cell) {
                        hits += seat to idx
                    }
                }
            }
        }
        return hits
    }
}
