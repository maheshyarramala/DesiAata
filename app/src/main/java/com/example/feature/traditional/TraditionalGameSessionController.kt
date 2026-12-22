package com.example.feature.traditional

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.TraditionalMoveRecord
import com.example.domain.game.TraditionalSavedMatch
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.RandomSource
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.SystemRandomSource
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.alquerque.AlquerqueActionType
import com.example.domain.game.games.alquerque.AlquerqueBoard
import com.example.domain.game.games.alquerque.AlquerqueEngine
import com.example.domain.game.games.alquerque.AlquerqueGameState
import com.example.domain.game.games.alquerque.AlquerqueMove
import com.example.domain.game.games.alquerque.AlquerqueRuleset
import com.example.domain.game.games.ashtachamma.AshtaChammaActionType
import com.example.domain.game.games.ashtachamma.AshtaChammaEngine
import com.example.domain.game.games.ashtachamma.AshtaChammaGameState
import com.example.domain.game.games.ashtachamma.AshtaChammaMove
import com.example.domain.game.games.ashtachamma.AshtaChammaRuleset
import com.example.domain.game.games.chowkabara.ChowkaBaraActionType
import com.example.domain.game.games.chowkabara.ChowkaBaraEngine
import com.example.domain.game.games.chowkabara.ChowkaBaraGameState
import com.example.domain.game.games.chowkabara.ChowkaBaraMove
import com.example.domain.game.games.chowkabara.ChowkaBaraRuleset
import com.example.domain.game.games.navakankari.NavakankariActionType
import com.example.domain.game.games.navakankari.NavakankariEngine
import com.example.domain.game.games.navakankari.NavakankariGameState
import com.example.domain.game.games.navakankari.NavakankariMove
import com.example.domain.game.games.navakankari.NavakankariPhase
import com.example.domain.game.games.navakankari.NavakankariRuleset
import com.example.domain.game.games.pachisi.PachisiActionType
import com.example.domain.game.games.pachisi.PachisiEngine
import com.example.domain.game.games.pachisi.PachisiGameState
import com.example.domain.game.games.pachisi.PachisiMove
import com.example.domain.game.games.pachisi.PachisiRuleset
import com.example.domain.game.games.pagade.PagadeActionType
import com.example.domain.game.games.pagade.PagadeEngine
import com.example.domain.game.games.pagade.PagadeGameState
import com.example.domain.game.games.pagade.PagadeMove
import com.example.domain.game.games.pagade.PagadeRuleset
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersBoardCatalog
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersEngine
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersGameState
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersMove
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersRuleset
import com.example.domain.game.games.snakesandladders.SnakesTransitionType
import com.example.feature.pulimeka.audio.PuliMekaSoundEffect
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

sealed interface TraditionalEngineStateHolder {
    data class Navakankari(
        val state: NavakankariGameState,
        val ruleset: NavakankariRuleset
    ) : TraditionalEngineStateHolder

    data class Alquerque(
        val state: AlquerqueGameState,
        val ruleset: AlquerqueRuleset
    ) : TraditionalEngineStateHolder

    data class SnakesAndLadders(
        val state: SnakesAndLaddersGameState,
        val ruleset: SnakesAndLaddersRuleset
    ) : TraditionalEngineStateHolder

    data class ChowkaBara(
        val state: ChowkaBaraGameState,
        val ruleset: ChowkaBaraRuleset
    ) : TraditionalEngineStateHolder

    data class AshtaChamma(
        val state: AshtaChammaGameState,
        val ruleset: AshtaChammaRuleset
    ) : TraditionalEngineStateHolder

    data class Pachisi(
        val state: PachisiGameState,
        val ruleset: PachisiRuleset
    ) : TraditionalEngineStateHolder

    data class Pagade(
        val state: PagadeGameState,
        val ruleset: PagadeRuleset
    ) : TraditionalEngineStateHolder
}

enum class RollMechanism {
    SIX_SIDED_DIE,
    FOUR_COWRIES,
    SIX_COWRIES,
    TWO_STICK_DICE
}

data class RollTraySpec(
    val mechanism: RollMechanism,
    val canRollNow: Boolean,
    val rollButtonLabel: String,
    val lastRollLabel: String?,
    val cowrieShellsUp: List<Boolean> = emptyList(),
    val diceValues: List<Int> = emptyList(),
    val queuedRolls: List<Int> = emptyList(),
    val selectedRollIndex: Int = 0,
    val isCombinedSelected: Boolean = false,
    val canCombineDice: Boolean = false,
    val canPassTurn: Boolean = false,
    val bonusLabel: String? = null
)

data class HudMetricItem(
    val label: String,
    val value: String,
    val testTag: String
)

data class TraditionalSessionSnapshot(
    val matchId: String,
    val gameId: GameId,
    val ruleset: RulesetSpec,
    val matchConfig: TraditionalMatchConfig,
    val holder: TraditionalEngineStateHolder,
    val selectedNodeId: String? = null,
    val highlightedLegalNodes: Set<String> = emptySet(),
    val highlightedCaptureNodes: Set<String> = emptySet(),
    val legalTokenIndices: Set<Int> = emptySet(),
    val activeSeatIndex: Int,
    val currentPlayerName: String,
    val currentPhaseLabel: String,
    val turnHint: String,
    val rollTray: RollTraySpec? = null,
    val hudMetrics: List<HudMetricItem>,
    val lastRollSummary: String? = null,
    val moveCount: Int,
    val captureCount: Int,
    val isCompleted: Boolean,
    val winnerSeatIndex: Int? = null,
    val winnerName: String? = null,
    val endReason: String? = null,
    val startedAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    val activePlayerConfig: TraditionalPlayerConfig?
        get() = matchConfig.players.firstOrNull { it.seatIndex == activeSeatIndex }

    val isAiTurn: Boolean
        get() = !isCompleted && (activePlayerConfig?.isAi == true)
}

sealed interface TraditionalSessionActionResult {
    data class Updated(
        val snapshot: TraditionalSessionSnapshot,
        val appendedMoves: List<TraditionalMoveRecord> = emptyList(),
        val soundEffect: PuliMekaSoundEffect = PuliMekaSoundEffect.MOVE
    ) : TraditionalSessionActionResult

    data class Invalid(
        val message: String
    ) : TraditionalSessionActionResult
}

@Singleton
class TraditionalGameSessionController @Inject constructor(
    private val navakankariEngine: NavakankariEngine,
    private val alquerqueEngine: AlquerqueEngine,
    private val snakesEngine: SnakesAndLaddersEngine,
    private val chowkaBaraEngine: ChowkaBaraEngine,
    private val ashtaChammaEngine: AshtaChammaEngine,
    private val pachisiEngine: PachisiEngine,
    private val pagadeEngine: PagadeEngine
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getAvailableRulesets(gameId: GameId): List<RulesetSpec> = when (gameId) {
        GameId.NAVAKANKARI -> navakankariEngine.availableRulesets
        GameId.ALQUERQUE -> alquerqueEngine.availableRulesets
        GameId.SNAKES_AND_LADDERS -> snakesEngine.availableRulesets
        GameId.CHOWKA_BARA -> chowkaBaraEngine.availableRulesets
        GameId.ASHTA_CHAMMA -> ashtaChammaEngine.availableRulesets
        GameId.PACHISI -> pachisiEngine.availableRulesets
        GameId.PAGADE -> pagadeEngine.availableRulesets
        GameId.PULI_MEKA -> emptyList()
    }

    fun getRuleset(gameId: GameId, rulesetId: String?): RulesetSpec = when (gameId) {
        GameId.NAVAKANKARI -> navakankariEngine.getRuleset(rulesetId.orEmpty())
        GameId.ALQUERQUE -> alquerqueEngine.getRuleset(rulesetId.orEmpty())
        GameId.SNAKES_AND_LADDERS -> snakesEngine.getRuleset(rulesetId.orEmpty())
        GameId.CHOWKA_BARA -> chowkaBaraEngine.getRuleset(rulesetId.orEmpty())
        GameId.ASHTA_CHAMMA -> ashtaChammaEngine.getRuleset(rulesetId.orEmpty())
        GameId.PACHISI -> pachisiEngine.getRuleset(rulesetId.orEmpty())
        GameId.PAGADE -> pagadeEngine.getRuleset(rulesetId.orEmpty())
        GameId.PULI_MEKA -> error("Puli Meka uses PuliMekaEngine")
    }

    fun supportsPlayerCount(gameId: GameId): List<Int> = when (gameId) {
        GameId.NAVAKANKARI, GameId.ALQUERQUE -> listOf(2)
        GameId.SNAKES_AND_LADDERS, GameId.CHOWKA_BARA, GameId.ASHTA_CHAMMA -> listOf(2, 3, 4)
        GameId.PACHISI, GameId.PAGADE -> listOf(2, 4)
        GameId.PULI_MEKA -> listOf(2)
    }

    fun initializeSession(
        gameId: GameId,
        matchId: String,
        rulesetId: String?,
        matchConfig: TraditionalMatchConfig,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TraditionalSessionSnapshot {
        val holder: TraditionalEngineStateHolder = when (gameId) {
            GameId.NAVAKANKARI -> {
                val r = navakankariEngine.getRuleset(rulesetId.orEmpty())
                TraditionalEngineStateHolder.Navakankari(
                    navakankariEngine.initializeMatch(matchId, r, matchConfig.players, nowEpochMs),
                    r
                )
            }
            GameId.ALQUERQUE -> {
                val r = alquerqueEngine.getRuleset(rulesetId.orEmpty())
                TraditionalEngineStateHolder.Alquerque(
                    alquerqueEngine.initializeMatch(matchId, r, matchConfig.players, nowEpochMs),
                    r
                )
            }
            GameId.SNAKES_AND_LADDERS -> {
                val r = snakesEngine.getRuleset(rulesetId.orEmpty())
                TraditionalEngineStateHolder.SnakesAndLadders(
                    snakesEngine.initializeMatch(matchId, r, matchConfig.players, nowEpochMs),
                    r
                )
            }
            GameId.CHOWKA_BARA -> {
                val r = chowkaBaraEngine.getRuleset(rulesetId.orEmpty())
                TraditionalEngineStateHolder.ChowkaBara(
                    chowkaBaraEngine.initializeMatch(matchId, r, matchConfig.players, nowEpochMs),
                    r
                )
            }
            GameId.ASHTA_CHAMMA -> {
                val r = ashtaChammaEngine.getRuleset(rulesetId.orEmpty())
                TraditionalEngineStateHolder.AshtaChamma(
                    ashtaChammaEngine.initializeMatch(matchId, r, matchConfig.players, nowEpochMs),
                    r
                )
            }
            GameId.PACHISI -> {
                val r = pachisiEngine.getRuleset(rulesetId.orEmpty())
                TraditionalEngineStateHolder.Pachisi(
                    pachisiEngine.initializeMatch(matchId, r, matchConfig.players, nowEpochMs),
                    r
                )
            }
            GameId.PAGADE -> {
                val r = pagadeEngine.getRuleset(rulesetId.orEmpty())
                TraditionalEngineStateHolder.Pagade(
                    pagadeEngine.initializeMatch(matchId, r, matchConfig.players, nowEpochMs),
                    r
                )
            }
            GameId.PULI_MEKA -> error("Puli Meka uses dedicated engine.")
        }
        return buildSnapshot(
            matchId = matchId,
            matchConfig = matchConfig,
            holder = holder,
            selectedNodeId = null,
            startedAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun restoreFromSaved(saved: TraditionalSavedMatch): TraditionalSessionSnapshot {
        val holder: TraditionalEngineStateHolder = when (saved.gameId) {
            GameId.NAVAKANKARI -> TraditionalEngineStateHolder.Navakankari(
                json.decodeFromString(saved.serializedStateJson),
                json.decodeFromString(saved.serializedRulesetJson)
            )
            GameId.ALQUERQUE -> TraditionalEngineStateHolder.Alquerque(
                json.decodeFromString(saved.serializedStateJson),
                json.decodeFromString(saved.serializedRulesetJson)
            )
            GameId.SNAKES_AND_LADDERS -> TraditionalEngineStateHolder.SnakesAndLadders(
                json.decodeFromString(saved.serializedStateJson),
                json.decodeFromString(saved.serializedRulesetJson)
            )
            GameId.CHOWKA_BARA -> TraditionalEngineStateHolder.ChowkaBara(
                json.decodeFromString(saved.serializedStateJson),
                json.decodeFromString(saved.serializedRulesetJson)
            )
            GameId.ASHTA_CHAMMA -> TraditionalEngineStateHolder.AshtaChamma(
                json.decodeFromString(saved.serializedStateJson),
                json.decodeFromString(saved.serializedRulesetJson)
            )
            GameId.PACHISI -> TraditionalEngineStateHolder.Pachisi(
                json.decodeFromString(saved.serializedStateJson),
                json.decodeFromString(saved.serializedRulesetJson)
            )
            GameId.PAGADE -> TraditionalEngineStateHolder.Pagade(
                json.decodeFromString(saved.serializedStateJson),
                json.decodeFromString(saved.serializedRulesetJson)
            )
            GameId.PULI_MEKA -> error("Puli Meka uses dedicated engine.")
        }
        return buildSnapshot(
            matchId = saved.matchId,
            matchConfig = saved.matchConfig,
            holder = holder,
            selectedNodeId = null,
            startedAtEpochMs = saved.startedAtEpochMs,
            updatedAtEpochMs = saved.updatedAtEpochMs
        )
    }

    fun reconstructAtMoveCount(
        saved: TraditionalSavedMatch,
        stepCount: Int
    ): Pair<TraditionalSessionSnapshot, Boolean> {
        val clamped = stepCount.coerceIn(0, saved.moves.size)
        val subset = saved.moves.sortedBy { it.moveNumber }.take(clamped)
        var verified = true
        val holder: TraditionalEngineStateHolder = when (saved.gameId) {
            GameId.NAVAKANKARI -> {
                val r = json.decodeFromString<NavakankariRuleset>(saved.serializedRulesetJson)
                val moves = subset.map { json.decodeFromString<NavakankariMove>(it.serializedMoveJson) }
                when (val res = navakankariEngine.reconstructFromMoves(saved.matchId, r, saved.matchConfig.players, moves, saved.startedAtEpochMs)) {
                    is EngineActionOutcome.Success -> TraditionalEngineStateHolder.Navakankari(res.newState, r)
                    is EngineActionOutcome.Failure -> {
                        verified = false
                        TraditionalEngineStateHolder.Navakankari(
                            navakankariEngine.initializeMatch(saved.matchId, r, saved.matchConfig.players, saved.startedAtEpochMs),
                            r
                        )
                    }
                }
            }
            GameId.ALQUERQUE -> {
                val r = json.decodeFromString<AlquerqueRuleset>(saved.serializedRulesetJson)
                val moves = subset.map { json.decodeFromString<AlquerqueMove>(it.serializedMoveJson) }
                when (val res = alquerqueEngine.reconstructFromMoves(saved.matchId, r, saved.matchConfig.players, moves, saved.startedAtEpochMs)) {
                    is EngineActionOutcome.Success -> TraditionalEngineStateHolder.Alquerque(res.newState, r)
                    is EngineActionOutcome.Failure -> {
                        verified = false
                        TraditionalEngineStateHolder.Alquerque(
                            alquerqueEngine.initializeMatch(saved.matchId, r, saved.matchConfig.players, saved.startedAtEpochMs),
                            r
                        )
                    }
                }
            }
            GameId.SNAKES_AND_LADDERS -> {
                val r = json.decodeFromString<SnakesAndLaddersRuleset>(saved.serializedRulesetJson)
                val moves = subset.map { json.decodeFromString<SnakesAndLaddersMove>(it.serializedMoveJson) }
                when (val res = snakesEngine.reconstructFromMoves(saved.matchId, r, saved.matchConfig.players, moves, saved.startedAtEpochMs)) {
                    is EngineActionOutcome.Success -> TraditionalEngineStateHolder.SnakesAndLadders(res.newState, r)
                    is EngineActionOutcome.Failure -> {
                        verified = false
                        TraditionalEngineStateHolder.SnakesAndLadders(
                            snakesEngine.initializeMatch(saved.matchId, r, saved.matchConfig.players, saved.startedAtEpochMs),
                            r
                        )
                    }
                }
            }
            GameId.CHOWKA_BARA -> {
                val r = json.decodeFromString<ChowkaBaraRuleset>(saved.serializedRulesetJson)
                val moves = subset.map { json.decodeFromString<ChowkaBaraMove>(it.serializedMoveJson) }
                when (val res = chowkaBaraEngine.reconstructFromMoves(saved.matchId, r, saved.matchConfig.players, moves, saved.startedAtEpochMs)) {
                    is EngineActionOutcome.Success -> TraditionalEngineStateHolder.ChowkaBara(res.newState, r)
                    is EngineActionOutcome.Failure -> {
                        verified = false
                        TraditionalEngineStateHolder.ChowkaBara(
                            chowkaBaraEngine.initializeMatch(saved.matchId, r, saved.matchConfig.players, saved.startedAtEpochMs),
                            r
                        )
                    }
                }
            }
            GameId.ASHTA_CHAMMA -> {
                val r = json.decodeFromString<AshtaChammaRuleset>(saved.serializedRulesetJson)
                val moves = subset.map { json.decodeFromString<AshtaChammaMove>(it.serializedMoveJson) }
                when (val res = ashtaChammaEngine.reconstructFromMoves(saved.matchId, r, saved.matchConfig.players, moves, saved.startedAtEpochMs)) {
                    is EngineActionOutcome.Success -> TraditionalEngineStateHolder.AshtaChamma(res.newState, r)
                    is EngineActionOutcome.Failure -> {
                        verified = false
                        TraditionalEngineStateHolder.AshtaChamma(
                            ashtaChammaEngine.initializeMatch(saved.matchId, r, saved.matchConfig.players, saved.startedAtEpochMs),
                            r
                        )
                    }
                }
            }
            GameId.PACHISI -> {
                val r = json.decodeFromString<PachisiRuleset>(saved.serializedRulesetJson)
                val moves = subset.map { json.decodeFromString<PachisiMove>(it.serializedMoveJson) }
                when (val res = pachisiEngine.reconstructFromMoves(saved.matchId, r, saved.matchConfig.players, moves, saved.startedAtEpochMs)) {
                    is EngineActionOutcome.Success -> TraditionalEngineStateHolder.Pachisi(res.newState, r)
                    is EngineActionOutcome.Failure -> {
                        verified = false
                        TraditionalEngineStateHolder.Pachisi(
                            pachisiEngine.initializeMatch(saved.matchId, r, saved.matchConfig.players, saved.startedAtEpochMs),
                            r
                        )
                    }
                }
            }
            GameId.PAGADE -> {
                val r = json.decodeFromString<PagadeRuleset>(saved.serializedRulesetJson)
                val moves = subset.map { json.decodeFromString<PagadeMove>(it.serializedMoveJson) }
                when (val res = pagadeEngine.reconstructFromMoves(saved.matchId, r, saved.matchConfig.players, moves, saved.startedAtEpochMs)) {
                    is EngineActionOutcome.Success -> TraditionalEngineStateHolder.Pagade(res.newState, r)
                    is EngineActionOutcome.Failure -> {
                        verified = false
                        TraditionalEngineStateHolder.Pagade(
                            pagadeEngine.initializeMatch(saved.matchId, r, saved.matchConfig.players, saved.startedAtEpochMs),
                            r
                        )
                    }
                }
            }
            GameId.PULI_MEKA -> error("Puli Meka uses dedicated replay")
        }

        val snapshot = buildSnapshot(
            matchId = saved.matchId,
            matchConfig = saved.matchConfig,
            holder = holder,
            selectedNodeId = null,
            startedAtEpochMs = saved.startedAtEpochMs,
            updatedAtEpochMs = saved.updatedAtEpochMs
        )
        return snapshot to verified
    }

    fun handleNodeTap(
        snapshot: TraditionalSessionSnapshot,
        nodeId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TraditionalSessionActionResult {
        if (snapshot.isCompleted) return TraditionalSessionActionResult.Invalid("Match is already complete.")
        return when (val holder = snapshot.holder) {
            is TraditionalEngineStateHolder.Navakankari ->
                handleNavakankariTap(snapshot, holder.state, holder.ruleset, nodeId, nowEpochMs)
            is TraditionalEngineStateHolder.Alquerque ->
                handleAlquerqueTap(snapshot, holder.state, holder.ruleset, nodeId, nowEpochMs)
            else -> TraditionalSessionActionResult.Invalid("Tap a highlighted pawn or roll button.")
        }
    }

    private fun handleNavakankariTap(
        snapshot: TraditionalSessionSnapshot,
        state: NavakankariGameState,
        ruleset: NavakankariRuleset,
        nodeId: String,
        nowEpochMs: Long
    ): TraditionalSessionActionResult {
        val seat = state.activeSeatIndex
        val playerName = snapshot.currentPlayerName

        if (state.pendingCaptureBySeat == seat) {
            val move = NavakankariMove(
                seatIndex = seat,
                moveNumber = state.moveCount + 1,
                turnNumber = state.turnNumber,
                actionType = NavakankariActionType.CAPTURE,
                toNodeId = nodeId,
                timestampEpochMs = nowEpochMs
            )
            return applyNavakankariMove(snapshot, state, ruleset, move, playerName, nowEpochMs)
        }

        val toPlace = state.piecesToPlace[seat] ?: 0
        if (toPlace > 0) {
            val move = NavakankariMove(
                seatIndex = seat,
                moveNumber = state.moveCount + 1,
                turnNumber = state.turnNumber,
                actionType = NavakankariActionType.PLACE,
                toNodeId = nodeId,
                timestampEpochMs = nowEpochMs
            )
            return applyNavakankariMove(snapshot, state, ruleset, move, playerName, nowEpochMs)
        }

        // Movement / Flying phase
        val selected = snapshot.selectedNodeId
        if (selected == null) {
            if (state.boardOccupancy[nodeId] != seat) {
                return TraditionalSessionActionResult.Invalid("Select one of your own stones to move.")
            }
            val legalMovesForNode = navakankariEngine.getLegalActions(state, ruleset)
                .filter { it.fromNodeId == nodeId }
            if (legalMovesForNode.isEmpty()) {
                return TraditionalSessionActionResult.Invalid("That stone has no empty adjacent points.")
            }
            return TraditionalSessionActionResult.Updated(
                snapshot = buildSnapshot(
                    matchId = snapshot.matchId,
                    matchConfig = snapshot.matchConfig,
                    holder = TraditionalEngineStateHolder.Navakankari(state, ruleset),
                    selectedNodeId = nodeId,
                    startedAtEpochMs = snapshot.startedAtEpochMs,
                    updatedAtEpochMs = snapshot.updatedAtEpochMs
                ),
                appendedMoves = emptyList(),
                soundEffect = PuliMekaSoundEffect.PLACE_GOAT
            )
        }

        if (nodeId == selected) {
            return TraditionalSessionActionResult.Updated(
                snapshot = buildSnapshot(
                    matchId = snapshot.matchId,
                    matchConfig = snapshot.matchConfig,
                    holder = TraditionalEngineStateHolder.Navakankari(state, ruleset),
                    selectedNodeId = null,
                    startedAtEpochMs = snapshot.startedAtEpochMs,
                    updatedAtEpochMs = snapshot.updatedAtEpochMs
                )
            )
        }

        if (state.boardOccupancy[nodeId] == seat) {
            val legalMovesForNode = navakankariEngine.getLegalActions(state, ruleset)
                .filter { it.fromNodeId == nodeId }
            if (legalMovesForNode.isEmpty()) {
                return TraditionalSessionActionResult.Invalid("That stone is blocked.")
            }
            return TraditionalSessionActionResult.Updated(
                snapshot = buildSnapshot(
                    matchId = snapshot.matchId,
                    matchConfig = snapshot.matchConfig,
                    holder = TraditionalEngineStateHolder.Navakankari(state, ruleset),
                    selectedNodeId = nodeId,
                    startedAtEpochMs = snapshot.startedAtEpochMs,
                    updatedAtEpochMs = snapshot.updatedAtEpochMs
                )
            )
        }

        val ownCount = state.boardOccupancy.count { it.value == seat }
        val actionType = if (ruleset.allowFlyingAtThree && ownCount == 3) {
            NavakankariActionType.FLY
        } else {
            NavakankariActionType.MOVE
        }
        val move = NavakankariMove(
            seatIndex = seat,
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            actionType = actionType,
            fromNodeId = selected,
            toNodeId = nodeId,
            timestampEpochMs = nowEpochMs
        )
        return applyNavakankariMove(snapshot, state, ruleset, move, playerName, nowEpochMs)
    }

    private fun applyNavakankariMove(
        snapshot: TraditionalSessionSnapshot,
        state: NavakankariGameState,
        ruleset: NavakankariRuleset,
        move: NavakankariMove,
        playerName: String,
        nowEpochMs: Long
    ): TraditionalSessionActionResult {
        return when (val outcome = navakankariEngine.applyAction(state, move, ruleset, nowEpochMs)) {
            is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
            is EngineActionOutcome.Success -> {
                val nextState = outcome.newState
                val recorded = nextState.lastMove!!
                val record = TraditionalMoveRecord(
                    moveNumber = recorded.moveNumber,
                    turnNumber = recorded.turnNumber,
                    seatIndex = recorded.seatIndex,
                    playerName = playerName,
                    actionType = recorded.actionType.name,
                    actionSummary = formatNavakankariSummary(recorded),
                    rollSummary = null,
                    serializedMoveJson = json.encodeToString(recorded),
                    timestampEpochMs = recorded.timestampEpochMs
                )
                val nextSnap = buildSnapshot(
                    matchId = snapshot.matchId,
                    matchConfig = snapshot.matchConfig,
                    holder = TraditionalEngineStateHolder.Navakankari(nextState, ruleset),
                    selectedNodeId = null,
                    startedAtEpochMs = snapshot.startedAtEpochMs,
                    updatedAtEpochMs = nowEpochMs
                )
                val sfx = when {
                    nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                    recorded.actionType == NavakankariActionType.CAPTURE || recorded.formedMillLines.isNotEmpty() ->
                        PuliMekaSoundEffect.CAPTURE
                    recorded.actionType == NavakankariActionType.PLACE -> PuliMekaSoundEffect.PLACE_GOAT
                    else -> PuliMekaSoundEffect.MOVE
                }
                TraditionalSessionActionResult.Updated(nextSnap, listOf(record), sfx)
            }
        }
    }

    private fun handleAlquerqueTap(
        snapshot: TraditionalSessionSnapshot,
        state: AlquerqueGameState,
        ruleset: AlquerqueRuleset,
        nodeId: String,
        nowEpochMs: Long
    ): TraditionalSessionActionResult {
        val seat = state.activeSeatIndex
        val playerName = snapshot.currentPlayerName
        val forcedSource = state.activeChainNodeId
        val selected = forcedSource ?: snapshot.selectedNodeId

        if (selected == null) {
            if (state.boardOccupancy[nodeId] != seat) {
                return TraditionalSessionActionResult.Invalid("Select one of your own stones.")
            }
            val legalForSource = alquerqueEngine.getLegalActions(state, ruleset)
                .filter { it.fromNodeId == nodeId }
            if (legalForSource.isEmpty()) {
                val msg = if (ruleset.mandatoryCapture && alquerqueEngine.hasAnyCaptureAvailable(state)) {
                    "Capture is mandatory — pick a stone that can jump an opponent."
                } else {
                    "That stone has no legal moves."
                }
                return TraditionalSessionActionResult.Invalid(msg)
            }
            return TraditionalSessionActionResult.Updated(
                snapshot = buildSnapshot(
                    matchId = snapshot.matchId,
                    matchConfig = snapshot.matchConfig,
                    holder = TraditionalEngineStateHolder.Alquerque(state, ruleset),
                    selectedNodeId = nodeId,
                    startedAtEpochMs = snapshot.startedAtEpochMs,
                    updatedAtEpochMs = snapshot.updatedAtEpochMs
                ),
                soundEffect = PuliMekaSoundEffect.PLACE_GOAT
            )
        }

        if (forcedSource == null && nodeId == selected) {
            return TraditionalSessionActionResult.Updated(
                snapshot = buildSnapshot(
                    matchId = snapshot.matchId,
                    matchConfig = snapshot.matchConfig,
                    holder = TraditionalEngineStateHolder.Alquerque(state, ruleset),
                    selectedNodeId = null,
                    startedAtEpochMs = snapshot.startedAtEpochMs,
                    updatedAtEpochMs = snapshot.updatedAtEpochMs
                )
            )
        }

        if (forcedSource == null && state.boardOccupancy[nodeId] == seat) {
            val legalForSource = alquerqueEngine.getLegalActions(state, ruleset)
                .filter { it.fromNodeId == nodeId }
            if (legalForSource.isEmpty()) {
                return TraditionalSessionActionResult.Invalid(
                    if (ruleset.mandatoryCapture && alquerqueEngine.hasAnyCaptureAvailable(state)) {
                        "Capture is mandatory — choose a stone with a jump."
                    } else "Selected stone cannot move."
                )
            }
            return TraditionalSessionActionResult.Updated(
                snapshot = buildSnapshot(
                    matchId = snapshot.matchId,
                    matchConfig = snapshot.matchConfig,
                    holder = TraditionalEngineStateHolder.Alquerque(state, ruleset),
                    selectedNodeId = nodeId,
                    startedAtEpochMs = snapshot.startedAtEpochMs,
                    updatedAtEpochMs = snapshot.updatedAtEpochMs
                )
            )
        }

        val matchingJump = AlquerqueBoard.findJump(selected, nodeId)
        val actionType = if (matchingJump != null) AlquerqueActionType.JUMP_CAPTURE else AlquerqueActionType.STEP
        val move = AlquerqueMove(
            seatIndex = seat,
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            actionType = actionType,
            fromNodeId = selected,
            toNodeId = nodeId,
            timestampEpochMs = nowEpochMs
        )
        return when (val outcome = alquerqueEngine.applyAction(state, move, ruleset, nowEpochMs)) {
            is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
            is EngineActionOutcome.Success -> {
                val nextState = outcome.newState
                val recorded = nextState.lastMove!!
                val record = TraditionalMoveRecord(
                    moveNumber = recorded.moveNumber,
                    turnNumber = recorded.turnNumber,
                    seatIndex = recorded.seatIndex,
                    playerName = playerName,
                    actionType = recorded.actionType.name,
                    actionSummary = formatAlquerqueSummary(recorded),
                    rollSummary = null,
                    serializedMoveJson = json.encodeToString(recorded),
                    timestampEpochMs = recorded.timestampEpochMs
                )
                val nextSnap = buildSnapshot(
                    matchId = snapshot.matchId,
                    matchConfig = snapshot.matchConfig,
                    holder = TraditionalEngineStateHolder.Alquerque(nextState, ruleset),
                    selectedNodeId = nextState.activeChainNodeId,
                    startedAtEpochMs = snapshot.startedAtEpochMs,
                    updatedAtEpochMs = nowEpochMs
                )
                val sfx = when {
                    nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                    recorded.actionType == AlquerqueActionType.JUMP_CAPTURE -> PuliMekaSoundEffect.CAPTURE
                    else -> PuliMekaSoundEffect.MOVE
                }
                TraditionalSessionActionResult.Updated(nextSnap, listOf(record), sfx)
            }
        }
    }

    fun performRollAction(
        snapshot: TraditionalSessionSnapshot,
        randomSource: RandomSource = SystemRandomSource,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TraditionalSessionActionResult {
        if (snapshot.isCompleted) return TraditionalSessionActionResult.Invalid("Match is already complete.")
        val playerName = snapshot.currentPlayerName

        return when (val holder = snapshot.holder) {
            is TraditionalEngineStateHolder.SnakesAndLadders -> {
                val rolled = snakesEngine.rollDice(randomSource)
                val move = snakesEngine.buildMoveForDice(holder.state, rolled, holder.ruleset, nowEpochMs)
                when (val outcome = snakesEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = "ROLL_${recorded.transitionType.name}",
                            actionSummary = nextState.lastOutcomeMessage ?: "Rolled ${recorded.diceValue}",
                            rollSummary = "Die ${recorded.diceValue}",
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.transitionType == SnakesTransitionType.LADDER -> PuliMekaSoundEffect.CAPTURE
                            recorded.transitionType == SnakesTransitionType.SNAKE ||
                                recorded.transitionType == SnakesTransitionType.THREE_SIXES_FORFEIT -> PuliMekaSoundEffect.INVALID_MOVE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.SnakesAndLadders(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.ChowkaBara -> {
                val move = chowkaBaraEngine.throwCowries(holder.state, holder.ruleset, randomSource, nowEpochMs)
                when (val outcome = chowkaBaraEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = "$playerName threw cowries: ${recorded.rolledValue}",
                            rollSummary = "${recorded.rolledValue}",
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.ChowkaBara(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            PuliMekaSoundEffect.PLACE_GOAT
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.AshtaChamma -> {
                val move = ashtaChammaEngine.throwCowries(holder.state, holder.ruleset, randomSource, nowEpochMs)
                when (val outcome = ashtaChammaEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = "$playerName threw cowries: ${recorded.rolledValue}",
                            rollSummary = "${recorded.rolledValue}",
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.AshtaChamma(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            PuliMekaSoundEffect.PLACE_GOAT
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.Pachisi -> {
                val move = pachisiEngine.throwCowries(holder.state, holder.ruleset, randomSource, nowEpochMs)
                when (val outcome = pachisiEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = "$playerName cast 6 cowries: ${recorded.rolledValue}",
                            rollSummary = "${recorded.rolledValue}",
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.Pachisi(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            PuliMekaSoundEffect.PLACE_GOAT
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.Pagade -> {
                val move = pagadeEngine.rollStickDice(holder.state, holder.ruleset, randomSource, nowEpochMs)
                when (val outcome = pagadeEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val diceStr = recorded.stickDicePair.joinToString(" & ")
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = "$playerName rolled stick dice: $diceStr",
                            rollSummary = diceStr,
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.Pagade(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            PuliMekaSoundEffect.PLACE_GOAT
                        )
                    }
                }
            }

            else -> TraditionalSessionActionResult.Invalid("This game does not use dice or cowries.")
        }
    }

    fun handleTokenTap(
        snapshot: TraditionalSessionSnapshot,
        tokenIndex: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TraditionalSessionActionResult {
        if (snapshot.isCompleted) return TraditionalSessionActionResult.Invalid("Match is already complete.")
        val playerName = snapshot.currentPlayerName

        return when (val holder = snapshot.holder) {
            is TraditionalEngineStateHolder.ChowkaBara -> {
                val state = holder.state
                val move = ChowkaBaraMove(
                    seatIndex = state.activeSeatIndex,
                    moveNumber = state.moveCount + 1,
                    turnNumber = state.turnNumber,
                    actionType = ChowkaBaraActionType.MOVE_TOKEN,
                    rolledValue = state.pendingRollValue,
                    tokenIndex = tokenIndex,
                    timestampEpochMs = nowEpochMs
                )
                when (val outcome = chowkaBaraEngine.applyAction(state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val capNote = if (recorded.capturedTokens.isNotEmpty()) " (Captured!)" else ""
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = "Moved pawn #${tokenIndex + 1} (${recorded.fromStep} → ${recorded.toStep})$capNote",
                            rollSummary = recorded.rolledValue?.toString(),
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.capturedTokens.isNotEmpty() -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.ChowkaBara(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.AshtaChamma -> {
                val state = holder.state
                val qIdx = state.selectedRollIndex.coerceIn(0, (state.pendingRollQueue.size - 1).coerceAtLeast(0))
                val move = AshtaChammaMove(
                    seatIndex = state.activeSeatIndex,
                    moveNumber = state.moveCount + 1,
                    turnNumber = state.turnNumber,
                    actionType = AshtaChammaActionType.MOVE_TOKEN,
                    rolledValue = state.pendingRollQueue.getOrNull(qIdx),
                    rollQueueIndex = qIdx,
                    tokenIndex = tokenIndex,
                    timestampEpochMs = nowEpochMs
                )
                when (val outcome = ashtaChammaEngine.applyAction(state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val capNote = if (recorded.capturedTokens.isNotEmpty()) " (Captured!)" else ""
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = "Moved pawn #${tokenIndex + 1} with ${recorded.rolledValue}$capNote",
                            rollSummary = recorded.rolledValue?.toString(),
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.capturedTokens.isNotEmpty() -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.AshtaChamma(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.Pachisi -> {
                val state = holder.state
                val move = PachisiMove(
                    seatIndex = state.activeSeatIndex,
                    moveNumber = state.moveCount + 1,
                    turnNumber = state.turnNumber,
                    actionType = PachisiActionType.MOVE_TOKEN,
                    rolledValue = state.pendingRollValue,
                    tokenIndex = tokenIndex,
                    timestampEpochMs = nowEpochMs
                )
                when (val outcome = pachisiEngine.applyAction(state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val capNote = if (recorded.capturedTokens.isNotEmpty()) " (Captured!)" else ""
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = "Moved pawn #${tokenIndex + 1} (${recorded.fromStep} → ${recorded.toStep})$capNote",
                            rollSummary = recorded.rolledValue?.toString(),
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.capturedTokens.isNotEmpty() -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.Pachisi(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.Pagade -> {
                val state = holder.state
                val actionType = if (state.useCombinedDice && state.pendingDice.size == 2) {
                    PagadeActionType.MOVE_COMBINED_DICE
                } else {
                    PagadeActionType.MOVE_SINGLE_DIE
                }
                val dieIdx = if (actionType == PagadeActionType.MOVE_SINGLE_DIE) {
                    state.selectedDieIndex.coerceIn(0, (state.pendingDice.size - 1).coerceAtLeast(0))
                } else null
                val move = PagadeMove(
                    seatIndex = state.activeSeatIndex,
                    moveNumber = state.moveCount + 1,
                    turnNumber = state.turnNumber,
                    actionType = actionType,
                    diceIndexUsed = dieIdx,
                    tokenIndex = tokenIndex,
                    timestampEpochMs = nowEpochMs
                )
                when (val outcome = pagadeEngine.applyAction(state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val capNote = if (recorded.capturedTokens.isNotEmpty()) " (Captured!)" else ""
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = "Moved pawn #${tokenIndex + 1} by ${recorded.stepValueUsed}$capNote",
                            rollSummary = recorded.stepValueUsed?.toString(),
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.capturedTokens.isNotEmpty() -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.Pagade(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            else -> TraditionalSessionActionResult.Invalid("Select intersections on the board.")
        }
    }

    fun performPassTurn(
        snapshot: TraditionalSessionSnapshot,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TraditionalSessionActionResult {
        val holder = snapshot.holder as? TraditionalEngineStateHolder.Pachisi
            ?: return TraditionalSessionActionResult.Invalid("Pass is only available in Pachisi.")
        val move = PachisiMove(
            seatIndex = holder.state.activeSeatIndex,
            moveNumber = holder.state.moveCount + 1,
            turnNumber = holder.state.turnNumber,
            actionType = PachisiActionType.PASS_TURN,
            rolledValue = holder.state.pendingRollValue,
            timestampEpochMs = nowEpochMs
        )
        return when (val outcome = pachisiEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
            is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
            is EngineActionOutcome.Success -> {
                val nextState = outcome.newState
                val recorded = nextState.lastMove!!
                val record = TraditionalMoveRecord(
                    moveNumber = recorded.moveNumber,
                    turnNumber = recorded.turnNumber,
                    seatIndex = recorded.seatIndex,
                    playerName = snapshot.currentPlayerName,
                    actionType = recorded.actionType.name,
                    actionSummary = "${snapshot.currentPlayerName} passed turn",
                    rollSummary = recorded.rolledValue?.toString(),
                    serializedMoveJson = json.encodeToString(recorded),
                    timestampEpochMs = recorded.timestampEpochMs
                )
                TraditionalSessionActionResult.Updated(
                    buildSnapshot(
                        snapshot.matchId,
                        snapshot.matchConfig,
                        TraditionalEngineStateHolder.Pachisi(nextState, holder.ruleset),
                        null,
                        snapshot.startedAtEpochMs,
                        nowEpochMs
                    ),
                    listOf(record),
                    PuliMekaSoundEffect.MOVE
                )
            }
        }
    }

    fun selectQueuedRoll(
        snapshot: TraditionalSessionSnapshot,
        queueIndex: Int
    ): TraditionalSessionSnapshot {
        val holder = snapshot.holder as? TraditionalEngineStateHolder.AshtaChamma ?: return snapshot
        if (queueIndex !in holder.state.pendingRollQueue.indices) return snapshot
        val updatedState = holder.state.copy(selectedRollIndex = queueIndex)
        return buildSnapshot(
            snapshot.matchId,
            snapshot.matchConfig,
            TraditionalEngineStateHolder.AshtaChamma(updatedState, holder.ruleset),
            null,
            snapshot.startedAtEpochMs,
            snapshot.updatedAtEpochMs
        )
    }

    fun selectPagadeDieMode(
        snapshot: TraditionalSessionSnapshot,
        dieIndex: Int,
        useCombined: Boolean
    ): TraditionalSessionSnapshot {
        val holder = snapshot.holder as? TraditionalEngineStateHolder.Pagade ?: return snapshot
        val updatedState = holder.state.copy(
            selectedDieIndex = dieIndex.coerceIn(0, (holder.state.pendingDice.size - 1).coerceAtLeast(0)),
            useCombinedDice = useCombined && holder.state.pendingDice.size == 2 && holder.ruleset.allowCombinedDiceMove
        )
        return buildSnapshot(
            snapshot.matchId,
            snapshot.matchConfig,
            TraditionalEngineStateHolder.Pagade(updatedState, holder.ruleset),
            null,
            snapshot.startedAtEpochMs,
            snapshot.updatedAtEpochMs
        )
    }

    fun performTraditionalAiMove(
        snapshot: TraditionalSessionSnapshot,
        aiMove: GameMove,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TraditionalSessionActionResult {
        if (snapshot.isCompleted) {
            return TraditionalSessionActionResult.Invalid("Match is already complete.")
        }
        val playerName = snapshot.currentPlayerName

        return when (val holder = snapshot.holder) {
            is TraditionalEngineStateHolder.Navakankari -> {
                val move = (aiMove as? NavakankariMove)
                    ?: return TraditionalSessionActionResult.Invalid("Incompatible AI move for Navakankari.")
                applyNavakankariMove(snapshot, holder.state, holder.ruleset, move, playerName, nowEpochMs)
            }

            is TraditionalEngineStateHolder.Alquerque -> {
                val move = (aiMove as? AlquerqueMove)
                    ?: return TraditionalSessionActionResult.Invalid("Incompatible AI move for Alquerque.")
                when (val outcome = alquerqueEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = formatAlquerqueSummary(recorded),
                            rollSummary = null,
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.actionType == AlquerqueActionType.JUMP_CAPTURE -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                matchId = snapshot.matchId,
                                matchConfig = snapshot.matchConfig,
                                holder = TraditionalEngineStateHolder.Alquerque(nextState, holder.ruleset),
                                selectedNodeId = nextState.activeChainNodeId,
                                startedAtEpochMs = snapshot.startedAtEpochMs,
                                updatedAtEpochMs = nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.SnakesAndLadders -> {
                val move = (aiMove as? SnakesAndLaddersMove)
                    ?: return TraditionalSessionActionResult.Invalid("Incompatible AI move for Snakes & Ladders.")
                when (val outcome = snakesEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = "ROLL_${recorded.transitionType.name}",
                            actionSummary = nextState.lastOutcomeMessage ?: "Rolled ${recorded.diceValue}",
                            rollSummary = "Die ${recorded.diceValue}",
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.transitionType == SnakesTransitionType.LADDER -> PuliMekaSoundEffect.CAPTURE
                            recorded.transitionType == SnakesTransitionType.SNAKE ||
                                recorded.transitionType == SnakesTransitionType.THREE_SIXES_FORFEIT ->
                                PuliMekaSoundEffect.INVALID_MOVE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.SnakesAndLadders(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.ChowkaBara -> {
                val move = (aiMove as? ChowkaBaraMove)
                    ?: return TraditionalSessionActionResult.Invalid("Incompatible AI move for Chowka Bara.")
                when (val outcome = chowkaBaraEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val summary = if (recorded.actionType == ChowkaBaraActionType.THROW_COWRIES) {
                            "$playerName threw cowries: ${recorded.rolledValue}"
                        } else {
                            val capNote = if (recorded.capturedTokens.isNotEmpty()) " (Captured!)" else ""
                            "Moved pawn #${(recorded.tokenIndex ?: 0) + 1} (${recorded.fromStep} → ${recorded.toStep})$capNote"
                        }
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = summary,
                            rollSummary = recorded.rolledValue?.toString(),
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.actionType == ChowkaBaraActionType.THROW_COWRIES -> PuliMekaSoundEffect.PLACE_GOAT
                            recorded.capturedTokens.isNotEmpty() -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.ChowkaBara(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.AshtaChamma -> {
                val move = (aiMove as? AshtaChammaMove)
                    ?: return TraditionalSessionActionResult.Invalid("Incompatible AI move for Ashta Chamma.")
                when (val outcome = ashtaChammaEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val summary = if (recorded.actionType == AshtaChammaActionType.THROW_COWRIES) {
                            "$playerName threw cowries: ${recorded.rolledValue}"
                        } else {
                            val capNote = if (recorded.capturedTokens.isNotEmpty()) " (Captured!)" else ""
                            "Moved pawn #${(recorded.tokenIndex ?: 0) + 1} with ${recorded.rolledValue}$capNote"
                        }
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = summary,
                            rollSummary = recorded.rolledValue?.toString(),
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.actionType == AshtaChammaActionType.THROW_COWRIES -> PuliMekaSoundEffect.PLACE_GOAT
                            recorded.capturedTokens.isNotEmpty() -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.AshtaChamma(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.Pachisi -> {
                val move = (aiMove as? PachisiMove)
                    ?: return TraditionalSessionActionResult.Invalid("Incompatible AI move for Pachisi.")
                when (val outcome = pachisiEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val summary = when (recorded.actionType) {
                            PachisiActionType.THROW_COWRIES -> "$playerName cast 6 cowries: ${recorded.rolledValue}"
                            PachisiActionType.PASS_TURN -> "$playerName passed turn"
                            PachisiActionType.MOVE_TOKEN -> {
                                val capNote = if (recorded.capturedTokens.isNotEmpty()) " (Captured!)" else ""
                                "Moved pawn #${(recorded.tokenIndex ?: 0) + 1} (${recorded.fromStep} → ${recorded.toStep})$capNote"
                            }
                        }
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = summary,
                            rollSummary = recorded.rolledValue?.toString(),
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.actionType == PachisiActionType.THROW_COWRIES -> PuliMekaSoundEffect.PLACE_GOAT
                            recorded.capturedTokens.isNotEmpty() -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.Pachisi(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }

            is TraditionalEngineStateHolder.Pagade -> {
                val move = (aiMove as? PagadeMove)
                    ?: return TraditionalSessionActionResult.Invalid("Incompatible AI move for Pagade.")
                when (val outcome = pagadeEngine.applyAction(holder.state, move, holder.ruleset, nowEpochMs)) {
                    is EngineActionOutcome.Failure -> TraditionalSessionActionResult.Invalid(outcome.message)
                    is EngineActionOutcome.Success -> {
                        val nextState = outcome.newState
                        val recorded = nextState.lastMove!!
                        val summary = if (recorded.actionType == PagadeActionType.ROLL_STICK_DICE) {
                            "$playerName rolled stick dice: ${recorded.stickDicePair.joinToString(" & ")}"
                        } else {
                            val capNote = if (recorded.capturedTokens.isNotEmpty()) " (Captured!)" else ""
                            "Moved pawn #${(recorded.tokenIndex ?: 0) + 1} by ${recorded.stepValueUsed}$capNote"
                        }
                        val rollSummary = if (recorded.actionType == PagadeActionType.ROLL_STICK_DICE) {
                            recorded.stickDicePair.joinToString(" & ")
                        } else {
                            recorded.stepValueUsed?.toString()
                        }
                        val record = TraditionalMoveRecord(
                            moveNumber = recorded.moveNumber,
                            turnNumber = recorded.turnNumber,
                            seatIndex = recorded.seatIndex,
                            playerName = playerName,
                            actionType = recorded.actionType.name,
                            actionSummary = summary,
                            rollSummary = rollSummary,
                            serializedMoveJson = json.encodeToString(recorded),
                            timestampEpochMs = recorded.timestampEpochMs
                        )
                        val sfx = when {
                            nextState.isTerminal -> PuliMekaSoundEffect.VICTORY
                            recorded.actionType == PagadeActionType.ROLL_STICK_DICE -> PuliMekaSoundEffect.PLACE_GOAT
                            recorded.capturedTokens.isNotEmpty() -> PuliMekaSoundEffect.CAPTURE
                            else -> PuliMekaSoundEffect.MOVE
                        }
                        TraditionalSessionActionResult.Updated(
                            buildSnapshot(
                                snapshot.matchId,
                                snapshot.matchConfig,
                                TraditionalEngineStateHolder.Pagade(nextState, holder.ruleset),
                                null,
                                snapshot.startedAtEpochMs,
                                nowEpochMs
                            ),
                            listOf(record),
                            sfx
                        )
                    }
                }
            }
        }
    }

    fun toSavedMatch(
        snapshot: TraditionalSessionSnapshot,
        moves: List<TraditionalMoveRecord>,
        isPaused: Boolean = false
    ): TraditionalSavedMatch {
        val status = when {
            snapshot.isCompleted -> TraditionalMatchStatus.COMPLETED
            isPaused -> TraditionalMatchStatus.PAUSED
            else -> TraditionalMatchStatus.IN_PROGRESS
        }
        val (rulesetJson, stateJson) = when (val h = snapshot.holder) {
            is TraditionalEngineStateHolder.Navakankari ->
                json.encodeToString(h.ruleset) to json.encodeToString(h.state.copy(matchStatus = status))
            is TraditionalEngineStateHolder.Alquerque ->
                json.encodeToString(h.ruleset) to json.encodeToString(h.state.copy(matchStatus = status))
            is TraditionalEngineStateHolder.SnakesAndLadders ->
                json.encodeToString(h.ruleset) to json.encodeToString(h.state.copy(matchStatus = status))
            is TraditionalEngineStateHolder.ChowkaBara ->
                json.encodeToString(h.ruleset) to json.encodeToString(h.state.copy(matchStatus = status))
            is TraditionalEngineStateHolder.AshtaChamma ->
                json.encodeToString(h.ruleset) to json.encodeToString(h.state.copy(matchStatus = status))
            is TraditionalEngineStateHolder.Pachisi ->
                json.encodeToString(h.ruleset) to json.encodeToString(h.state.copy(matchStatus = status))
            is TraditionalEngineStateHolder.Pagade ->
                json.encodeToString(h.ruleset) to json.encodeToString(h.state.copy(matchStatus = status))
        }
        val resolvedMode = if (
            snapshot.matchConfig.matchMode == MatchMode.HUMAN_VS_AI ||
            snapshot.matchConfig.players.any { it.isAi }
        ) {
            MatchMode.HUMAN_VS_AI
        } else {
            MatchMode.HUMAN_VS_HUMAN
        }
        val resolvedDifficulty = AIDifficulty.fromStorageKey(snapshot.matchConfig.aiDifficulty)

        return TraditionalSavedMatch(
            matchId = snapshot.matchId,
            gameId = snapshot.gameId,
            rulesetId = snapshot.ruleset.rulesetId,
            rulesetVersion = snapshot.ruleset.version,
            serializedRulesetJson = rulesetJson,
            serializedStateJson = stateJson,
            matchConfig = snapshot.matchConfig,
            matchMode = resolvedMode,
            aiDifficulty = resolvedDifficulty,
            currentPlayerIndex = snapshot.activeSeatIndex,
            currentPlayerName = snapshot.currentPlayerName,
            currentPhase = snapshot.currentPhaseLabel,
            lastRollSummary = snapshot.lastRollSummary,
            moveCount = snapshot.moveCount,
            captureCount = snapshot.captureCount,
            matchStatus = status,
            winnerSeatIndex = snapshot.winnerSeatIndex,
            winnerName = snapshot.winnerName,
            winnerReason = snapshot.endReason,
            startedAtEpochMs = snapshot.startedAtEpochMs,
            updatedAtEpochMs = snapshot.updatedAtEpochMs,
            completedAtEpochMs = if (snapshot.isCompleted) snapshot.updatedAtEpochMs else null,
            moves = moves
        )
    }

    private fun buildSnapshot(
        matchId: String,
        matchConfig: TraditionalMatchConfig,
        holder: TraditionalEngineStateHolder,
        selectedNodeId: String?,
        startedAtEpochMs: Long,
        updatedAtEpochMs: Long
    ): TraditionalSessionSnapshot {
        fun playerName(seat: Int): String =
            matchConfig.players.firstOrNull { it.seatIndex == seat }?.displayName ?: "Player ${seat + 1}"

        return when (holder) {
            is TraditionalEngineStateHolder.Navakankari -> {
                val st = holder.state
                val r = holder.ruleset
                val legalMoves = navakankariEngine.getLegalActions(st, r)
                val legalNodes: Set<String>
                val captureNodes: Set<String>
                when {
                    st.pendingCaptureBySeat != null -> {
                        legalNodes = emptySet()
                        captureNodes = legalMoves.map { it.toNodeId }.toSet()
                    }
                    (st.piecesToPlace[st.activeSeatIndex] ?: 0) > 0 -> {
                        legalNodes = legalMoves.map { it.toNodeId }.toSet()
                        captureNodes = emptySet()
                    }
                    selectedNodeId != null -> {
                        legalNodes = legalMoves.filter { it.fromNodeId == selectedNodeId }.map { it.toNodeId }.toSet()
                        captureNodes = emptySet()
                    }
                    else -> {
                        legalNodes = emptySet()
                        captureNodes = emptySet()
                    }
                }
                val hint = when {
                    st.isTerminal -> st.endReason ?: "Match complete"
                    st.pendingCaptureBySeat != null -> "Mill formed! Tap a highlighted opponent stone to capture."
                    (st.piecesToPlace[st.activeSeatIndex] ?: 0) > 0 -> "Tap any empty point to place a stone."
                    selectedNodeId != null -> "Tap a highlighted green point to move."
                    st.currentPhase == NavakankariPhase.FLYING -> "Flying unlocked (3 stones)! Select a stone to fly anywhere."
                    else -> "Select one of your stones to slide along a line."
                }
                val p0Left = st.piecesToPlace[0] ?: 0
                val p1Left = st.piecesToPlace[1] ?: 0
                val totalCaps = st.capturedCounts.values.sum()
                TraditionalSessionSnapshot(
                    matchId = matchId,
                    gameId = GameId.NAVAKANKARI,
                    ruleset = r,
                    matchConfig = matchConfig,
                    holder = holder,
                    selectedNodeId = selectedNodeId,
                    highlightedLegalNodes = legalNodes,
                    highlightedCaptureNodes = captureNodes,
                    activeSeatIndex = st.activeSeatIndex,
                    currentPlayerName = playerName(st.activeSeatIndex),
                    currentPhaseLabel = st.currentPhase.name.lowercase().replaceFirstChar { it.uppercase() },
                    turnHint = hint,
                    hudMetrics = listOf(
                        HudMetricItem("Reserve", "$p0Left / $p1Left", "hud_reserve"),
                        HudMetricItem("On Board", "${st.boardOccupancy.count { it.value == 0 }}v${st.boardOccupancy.count { it.value == 1 }}", "hud_on_board"),
                        HudMetricItem("Captured", totalCaps.toString(), "hud_captures"),
                        HudMetricItem("Moves", st.moveCount.toString(), "hud_moves")
                    ),
                    moveCount = st.moveCount,
                    captureCount = totalCaps,
                    isCompleted = st.isTerminal,
                    winnerSeatIndex = st.winnerSeatIndex,
                    winnerName = st.winnerSeatIndex?.let(::playerName),
                    endReason = st.endReason,
                    startedAtEpochMs = startedAtEpochMs,
                    updatedAtEpochMs = updatedAtEpochMs
                )
            }

            is TraditionalEngineStateHolder.Alquerque -> {
                val st = holder.state
                val r = holder.ruleset
                val activeSource = st.activeChainNodeId ?: selectedNodeId
                val legalMoves = alquerqueEngine.getLegalActions(st, r)
                val filtered = if (activeSource != null) {
                    legalMoves.filter { it.fromNodeId == activeSource }
                } else emptyList()
                val captureTargets = filtered.filter { it.actionType == AlquerqueActionType.JUMP_CAPTURE }.map { it.toNodeId }.toSet()
                val stepTargets = filtered.filter { it.actionType == AlquerqueActionType.STEP }.map { it.toNodeId }.toSet()
                val mustCapture = r.mandatoryCapture && alquerqueEngine.hasAnyCaptureAvailable(st)
                val hint = when {
                    st.isTerminal -> st.endReason ?: "Match complete"
                    st.activeChainNodeId != null -> "Multi-capture! Continue jumping with stone at ${st.activeChainNodeId}."
                    activeSource != null -> "Tap a highlighted landing intersection."
                    mustCapture -> "Capture is mandatory — tap a stone that can leap an opponent."
                    else -> "Select a stone to step or leap over an opponent."
                }
                val totalCaps = st.capturedCounts.values.sum()
                TraditionalSessionSnapshot(
                    matchId = matchId,
                    gameId = GameId.ALQUERQUE,
                    ruleset = r,
                    matchConfig = matchConfig,
                    holder = holder,
                    selectedNodeId = activeSource,
                    highlightedLegalNodes = stepTargets,
                    highlightedCaptureNodes = captureTargets,
                    activeSeatIndex = st.activeSeatIndex,
                    currentPlayerName = playerName(st.activeSeatIndex),
                    currentPhaseLabel = if (st.activeChainNodeId != null) "Multi-Jump" else "Battle",
                    turnHint = hint,
                    hudMetrics = listOf(
                        HudMetricItem("Stones", "${st.boardOccupancy.count { it.value == 0 }}v${st.boardOccupancy.count { it.value == 1 }}", "hud_stones"),
                        HudMetricItem("Captured", "${st.capturedCounts[0] ?: 0}-${st.capturedCounts[1] ?: 0}", "hud_captures"),
                        HudMetricItem("No-Cap", "${st.movesSinceCapture}/${r.noCaptureDrawLimit}", "hud_nocap"),
                        HudMetricItem("Moves", st.moveCount.toString(), "hud_moves")
                    ),
                    moveCount = st.moveCount,
                    captureCount = totalCaps,
                    isCompleted = st.isTerminal,
                    winnerSeatIndex = st.winnerSeatIndex,
                    winnerName = st.winnerSeatIndex?.let(::playerName),
                    endReason = st.endReason,
                    startedAtEpochMs = startedAtEpochMs,
                    updatedAtEpochMs = updatedAtEpochMs
                )
            }

            is TraditionalEngineStateHolder.SnakesAndLadders -> {
                val st = holder.state
                val r = holder.ruleset
                val board = SnakesAndLaddersBoardCatalog.getConfig(r.boardConfigId)
                val leaderPos = st.playerPositions.values.maxOrNull() ?: 0
                val currentPos = st.playerPositions[st.activeSeatIndex] ?: 0
                val lastSnl = st.lastMove
                val shortTurnHint = when {
                    st.isTerminal -> st.endReason ?: "Match complete"
                    lastSnl == null -> "${playerName(st.activeSeatIndex)}: roll the die"
                    lastSnl.transitionType == SnakesTransitionType.LADDER -> {
                        val mover = if (st.players.firstOrNull { it.seatIndex == lastSnl.seatIndex }?.isAi == true) "Bot" else playerName(lastSnl.seatIndex)
                        "$mover: ${lastSnl.diceValue} → Ladder to ${lastSnl.toSquare}"
                    }
                    lastSnl.transitionType == SnakesTransitionType.SNAKE -> {
                        val mover = if (st.players.firstOrNull { it.seatIndex == lastSnl.seatIndex }?.isAi == true) "Bot" else playerName(lastSnl.seatIndex)
                        "$mover: ${lastSnl.diceValue} → Snake to ${lastSnl.toSquare}"
                    }
                    lastSnl.transitionType == SnakesTransitionType.OVERSHOOT_BOUNCE -> {
                        val mover = if (st.players.firstOrNull { it.seatIndex == lastSnl.seatIndex }?.isAi == true) "Bot" else playerName(lastSnl.seatIndex)
                        "$mover: bounced to ${lastSnl.toSquare}"
                    }
                    else -> {
                        val mover = if (st.players.firstOrNull { it.seatIndex == lastSnl.seatIndex }?.isAi == true) "Bot" else playerName(lastSnl.seatIndex)
                        "$mover rolled ${lastSnl.diceValue} → ${lastSnl.toSquare}"
                    }
                }
                val bonusTag = when {
                    st.isTerminal -> null
                    st.consecutiveSixes >= r.maxConsecutiveSixes - 1 && st.consecutiveSixes > 0 ->
                        "${st.consecutiveSixes}/${r.maxConsecutiveSixes} sixes"
                    lastSnl?.grantsExtraTurn == true && lastSnl.seatIndex == st.activeSeatIndex ->
                        "Roll Again!"
                    else -> null
                }
                TraditionalSessionSnapshot(
                    matchId = matchId,
                    gameId = GameId.SNAKES_AND_LADDERS,
                    ruleset = r,
                    matchConfig = matchConfig,
                    holder = holder,
                    activeSeatIndex = st.activeSeatIndex,
                    currentPlayerName = playerName(st.activeSeatIndex),
                    currentPhaseLabel = "Sq $currentPos/${board.finishSquare}",
                    turnHint = shortTurnHint,
                    rollTray = RollTraySpec(
                        mechanism = RollMechanism.SIX_SIDED_DIE,
                        canRollNow = !st.isTerminal,
                        rollButtonLabel = "Roll Die",
                        lastRollLabel = st.lastDiceValue?.toString(),
                        diceValues = st.lastDiceValue?.let(::listOf).orEmpty(),
                        bonusLabel = bonusTag
                    ),
                    hudMetrics = listOf(
                        HudMetricItem("At Square", "$currentPos", "hud_square"),
                        HudMetricItem("Leader", "$leaderPos/${board.finishSquare}", "hud_leader"),
                        HudMetricItem("6s Streak", "${st.consecutiveSixes}/${r.maxConsecutiveSixes}", "hud_sixes"),
                        HudMetricItem("Rolls", st.moveCount.toString(), "hud_moves")
                    ),
                    lastRollSummary = st.lastDiceValue?.let { "Die $it" },
                    moveCount = st.moveCount,
                    captureCount = 0,
                    isCompleted = st.isTerminal,
                    winnerSeatIndex = st.winnerSeatIndex,
                    winnerName = st.winnerSeatIndex?.let(::playerName),
                    endReason = st.endReason,
                    startedAtEpochMs = startedAtEpochMs,
                    updatedAtEpochMs = updatedAtEpochMs
                )
            }

            is TraditionalEngineStateHolder.ChowkaBara -> {
                val st = holder.state
                val r = holder.ruleset
                val legalTokens = st.pendingRollValue?.let { roll ->
                    chowkaBaraEngine.getLegalTokenMoves(st, roll, r).mapNotNull { it.tokenIndex }.toSet()
                }.orEmpty()
                val finishedActive = st.tokenSteps[st.activeSeatIndex]?.count { it >= 24 } ?: 0
                val totalCaps = st.capturesBySeat.values.sum()
                val cbHint = when {
                    st.isTerminal -> st.endReason ?: "Match complete"
                    st.pendingRollValue == null -> "Roll the cowries"
                    legalTokens.isNotEmpty() -> "Pick a pawn (+${st.pendingRollValue})"
                    else -> "No moves — passing"
                }
                val cbBonus = when {
                    st.isTerminal -> null
                    st.pendingRollValue == 8 || st.pendingRollValue == 4 -> "Extra Roll!"
                    else -> null
                }
                TraditionalSessionSnapshot(
                    matchId = matchId,
                    gameId = GameId.CHOWKA_BARA,
                    ruleset = r,
                    matchConfig = matchConfig,
                    holder = holder,
                    legalTokenIndices = legalTokens,
                    activeSeatIndex = st.activeSeatIndex,
                    currentPlayerName = playerName(st.activeSeatIndex),
                    currentPhaseLabel = if (st.pendingRollValue == null) "Roll" else "Move +${st.pendingRollValue}",
                    turnHint = cbHint,
                    rollTray = RollTraySpec(
                        mechanism = RollMechanism.FOUR_COWRIES,
                        canRollNow = !st.isTerminal && st.pendingRollValue == null,
                        rollButtonLabel = "Cast 4 Cowries",
                        lastRollLabel = st.lastRollValue?.let {
                            when (it) {
                                8 -> "Ashta (8)"
                                4 -> "Chowka (4)"
                                else -> "Rolled $it"
                            }
                        },
                        cowrieShellsUp = st.lastCowrieShells,
                        bonusLabel = cbBonus
                    ),
                    hudMetrics = listOf(
                        HudMetricItem("Home", "$finishedActive/${r.tokensPerPlayer}", "hud_finished"),
                        HudMetricItem("Captures", "${st.capturesBySeat[st.activeSeatIndex] ?: 0}", "hud_captures"),
                        HudMetricItem("Inner Gate", if (!r.requireCaptureForInnerRing || (st.capturesBySeat[st.activeSeatIndex] ?: 0) > 0) "Open" else "Locked", "hud_gate"),
                        HudMetricItem("Actions", st.moveCount.toString(), "hud_moves")
                    ),
                    lastRollSummary = st.lastRollValue?.toString(),
                    moveCount = st.moveCount,
                    captureCount = totalCaps,
                    isCompleted = st.isTerminal,
                    winnerSeatIndex = st.winnerSeatIndex,
                    winnerName = st.winnerSeatIndex?.let(::playerName),
                    endReason = st.endReason,
                    startedAtEpochMs = startedAtEpochMs,
                    updatedAtEpochMs = updatedAtEpochMs
                )
            }

            is TraditionalEngineStateHolder.AshtaChamma -> {
                val st = holder.state
                val r = holder.ruleset
                val selectedQ = st.selectedRollIndex.coerceIn(0, (st.pendingRollQueue.size - 1).coerceAtLeast(0))
                val activeRoll = if (!st.isAwaitingThrow) st.pendingRollQueue.getOrNull(selectedQ) else null
                val legalTokens = if (activeRoll != null) {
                    ashtaChammaEngine.getLegalTokenMovesForRoll(st, activeRoll, selectedQ, r)
                        .mapNotNull { it.tokenIndex }.toSet()
                } else emptySet()
                val finishStep = (r.boardDimension * r.boardDimension) - 1
                val finishedActive = st.tokenSteps[st.activeSeatIndex]?.count { it >= finishStep } ?: 0
                val totalCaps = st.capturesBySeat.values.sum()
                val acHint = when {
                    st.isTerminal -> st.endReason ?: "Match complete"
                    st.isAwaitingThrow -> "Roll the cowries"
                    activeRoll != null && legalTokens.isNotEmpty() -> "Pick a pawn (+$activeRoll)"
                    else -> "Pick a roll chip"
                }
                val acBonus = when {
                    st.isTerminal -> null
                    st.lastRollValue == 8 || st.lastRollValue == 4 -> "Extra Roll!"
                    else -> null
                }
                TraditionalSessionSnapshot(
                    matchId = matchId,
                    gameId = GameId.ASHTA_CHAMMA,
                    ruleset = r,
                    matchConfig = matchConfig,
                    holder = holder,
                    legalTokenIndices = legalTokens,
                    activeSeatIndex = st.activeSeatIndex,
                    currentPlayerName = playerName(st.activeSeatIndex),
                    currentPhaseLabel = if (st.isAwaitingThrow) "Roll" else "Move",
                    turnHint = acHint,
                    rollTray = RollTraySpec(
                        mechanism = RollMechanism.FOUR_COWRIES,
                        canRollNow = !st.isTerminal && st.isAwaitingThrow,
                        rollButtonLabel = "Throw 4 Cowries",
                        lastRollLabel = st.lastRollValue?.let {
                            when (it) {
                                8 -> "Ashta (8)"
                                4 -> "Chamma (4)"
                                else -> "Rolled $it"
                            }
                        },
                        cowrieShellsUp = st.lastCowrieShells,
                        queuedRolls = st.pendingRollQueue,
                        selectedRollIndex = selectedQ,
                        bonusLabel = acBonus
                    ),
                    hudMetrics = listOf(
                        HudMetricItem("Home", "$finishedActive/${r.tokensPerPlayer}", "hud_finished"),
                        HudMetricItem("Captures", "${st.capturesBySeat[st.activeSeatIndex] ?: 0}", "hud_captures"),
                        HudMetricItem("Inner Gate", if (!r.requiresCaptureForInnerRing || (st.capturesBySeat[st.activeSeatIndex] ?: 0) > 0) "Open" else "Locked", "hud_gate"),
                        HudMetricItem("Actions", st.moveCount.toString(), "hud_moves")
                    ),
                    lastRollSummary = st.lastRollValue?.toString(),
                    moveCount = st.moveCount,
                    captureCount = totalCaps,
                    isCompleted = st.isTerminal,
                    winnerSeatIndex = st.winnerSeatIndex,
                    winnerName = st.winnerSeatIndex?.let(::playerName),
                    endReason = st.endReason,
                    startedAtEpochMs = startedAtEpochMs,
                    updatedAtEpochMs = updatedAtEpochMs
                )
            }

            is TraditionalEngineStateHolder.Pachisi -> {
                val st = holder.state
                val r = holder.ruleset
                val legalTokens = st.pendingRollValue?.let { roll ->
                    pachisiEngine.getLegalTokenMoves(st, roll, r).mapNotNull { it.tokenIndex }.toSet()
                }.orEmpty()
                val finishedActive = st.tokenSteps[st.activeSeatIndex]?.count { it >= 83 } ?: 0
                val totalCaps = st.capturesBySeat.values.sum()
                val pacHint = when {
                    st.isTerminal -> st.endReason ?: "Match complete"
                    st.pendingRollValue == null -> "Cast 6 cowries"
                    legalTokens.isNotEmpty() -> "Pick a pawn (+${st.pendingRollValue})"
                    else -> "Pass or wait"
                }
                val pacBonus = when {
                    st.isTerminal -> null
                    st.pendingRollValue == 25 || st.pendingRollValue == 10 || st.pendingRollValue == 6 -> "Extra Roll!"
                    else -> null
                }
                TraditionalSessionSnapshot(
                    matchId = matchId,
                    gameId = GameId.PACHISI,
                    ruleset = r,
                    matchConfig = matchConfig,
                    holder = holder,
                    legalTokenIndices = legalTokens,
                    activeSeatIndex = st.activeSeatIndex,
                    currentPlayerName = playerName(st.activeSeatIndex),
                    currentPhaseLabel = if (st.pendingRollValue == null) "Roll" else "Move +${st.pendingRollValue}",
                    turnHint = pacHint,
                    rollTray = RollTraySpec(
                        mechanism = RollMechanism.SIX_COWRIES,
                        canRollNow = !st.isTerminal && st.pendingRollValue == null,
                        rollButtonLabel = "Cast 6 Cowries",
                        lastRollLabel = st.lastRollValue?.let {
                            when (it) {
                                25 -> "Pachis (25)"
                                10 -> "Dus (10)"
                                6 -> "Chhakka (6)"
                                else -> "Rolled $it"
                            }
                        },
                        cowrieShellsUp = st.lastCowrieShells,
                        canPassTurn = !st.isTerminal && st.pendingRollValue != null && r.allowVoluntaryPass,
                        bonusLabel = pacBonus
                    ),
                    hudMetrics = listOf(
                        HudMetricItem("Charkoni", "$finishedActive/${r.tokensPerPlayer}", "hud_finished"),
                        HudMetricItem("Captures", "${st.capturesBySeat[st.activeSeatIndex] ?: 0}", "hud_captures"),
                        HudMetricItem("Turn", st.turnNumber.toString(), "hud_turn"),
                        HudMetricItem("Actions", st.moveCount.toString(), "hud_moves")
                    ),
                    lastRollSummary = st.lastRollValue?.toString(),
                    moveCount = st.moveCount,
                    captureCount = totalCaps,
                    isCompleted = st.isTerminal,
                    winnerSeatIndex = st.winnerSeatIndex,
                    winnerName = st.winnerSeatIndex?.let(::playerName),
                    endReason = st.endReason,
                    startedAtEpochMs = startedAtEpochMs,
                    updatedAtEpochMs = updatedAtEpochMs
                )
            }

            is TraditionalEngineStateHolder.Pagade -> {
                val st = holder.state
                val r = holder.ruleset
                val legalTokens = when {
                    st.pendingDice.isEmpty() -> emptySet()
                    st.useCombinedDice && st.pendingDice.size == 2 ->
                        pagadeEngine.getLegalCombinedMoves(st, r).mapNotNull { it.tokenIndex }.toSet()
                    else -> {
                        val idx = st.selectedDieIndex.coerceIn(0, st.pendingDice.size - 1)
                        pagadeEngine.getLegalMovesForDie(st, idx, r).mapNotNull { it.tokenIndex }.toSet()
                    }
                }
                val finishedActive = st.tokenSteps[st.activeSeatIndex]?.count { it >= 75 } ?: 0
                val totalCaps = st.capturesBySeat.values.sum()
                val pagHint = when {
                    st.isTerminal -> st.endReason ?: "Match complete"
                    st.pendingDice.isEmpty() -> "Roll stick dice"
                    legalTokens.isNotEmpty() -> "Pick a pawn"
                    else -> "Pick a die"
                }
                TraditionalSessionSnapshot(
                    matchId = matchId,
                    gameId = GameId.PAGADE,
                    ruleset = r,
                    matchConfig = matchConfig,
                    holder = holder,
                    legalTokenIndices = legalTokens,
                    activeSeatIndex = st.activeSeatIndex,
                    currentPlayerName = playerName(st.activeSeatIndex),
                    currentPhaseLabel = if (st.pendingDice.isEmpty()) "Roll" else "Move",
                    turnHint = pagHint,
                    rollTray = RollTraySpec(
                        mechanism = RollMechanism.TWO_STICK_DICE,
                        canRollNow = !st.isTerminal && st.pendingDice.isEmpty(),
                        rollButtonLabel = "Roll Stick Dice",
                        lastRollLabel = if (st.lastDicePair.isNotEmpty()) {
                            "Paga: ${st.lastDicePair.joinToString(" + ")}"
                        } else null,
                        diceValues = st.pendingDice,
                        selectedRollIndex = st.selectedDieIndex,
                        isCombinedSelected = st.useCombinedDice,
                        canCombineDice = r.allowCombinedDiceMove &&
                            st.pendingDice.size == 2 &&
                            pagadeEngine.getLegalCombinedMoves(st, r).isNotEmpty()
                    ),
                    hudMetrics = listOf(
                        HudMetricItem("Mane", "$finishedActive/${r.tokensPerPlayer}", "hud_finished"),
                        HudMetricItem("Captures", "${st.capturesBySeat[st.activeSeatIndex] ?: 0}", "hud_captures"),
                        HudMetricItem("Turn", st.turnNumber.toString(), "hud_turn"),
                        HudMetricItem("Actions", st.moveCount.toString(), "hud_moves")
                    ),
                    lastRollSummary = if (st.lastDicePair.isNotEmpty()) st.lastDicePair.joinToString("&") else null,
                    moveCount = st.moveCount,
                    captureCount = totalCaps,
                    isCompleted = st.isTerminal,
                    winnerSeatIndex = st.winnerSeatIndex,
                    winnerName = st.winnerSeatIndex?.let(::playerName),
                    endReason = st.endReason,
                    startedAtEpochMs = startedAtEpochMs,
                    updatedAtEpochMs = updatedAtEpochMs
                )
            }
        }
    }

    private fun formatNavakankariSummary(move: NavakankariMove): String = when (move.actionType) {
        NavakankariActionType.PLACE -> "Placed stone at ${move.toNodeId}" +
            if (move.formedMillLines.isNotEmpty()) " (Mill!)" else ""
        NavakankariActionType.MOVE -> "Moved ${move.fromNodeId} → ${move.toNodeId}" +
            if (move.formedMillLines.isNotEmpty()) " (Mill!)" else ""
        NavakankariActionType.FLY -> "Flew ${move.fromNodeId} → ${move.toNodeId}" +
            if (move.formedMillLines.isNotEmpty()) " (Mill!)" else ""
        NavakankariActionType.CAPTURE -> "Captured opponent stone at ${move.toNodeId}"
    }

    private fun formatAlquerqueSummary(move: AlquerqueMove): String = when (move.actionType) {
        AlquerqueActionType.STEP -> "Stepped ${move.fromNodeId} → ${move.toNodeId}"
        AlquerqueActionType.JUMP_CAPTURE -> "Jumped ${move.fromNodeId} → ${move.toNodeId} (captured ${move.capturedNodeId})"
        AlquerqueActionType.END_CHAIN -> "Ended multi-capture chain"
    }
}
