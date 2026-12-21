package com.example.feature.pulimeka.play

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.game.games.pulimeka.PuliMekaActionResult
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaMatchStatus
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaPhase
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.pulimeka.ai.PuliMekaAI
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import com.example.domain.player.PlayerRepository
import com.example.feature.pulimeka.audio.PuliMekaSoundEffect
import com.example.feature.pulimeka.audio.PuliMekaSoundPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class PuliMekaPlayUiState(
    val isLoading: Boolean = true,
    val gameState: PuliMekaGameState? = null,
    val ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15,
    val topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
    val assignment: PuliMekaPlayerAssignment = PuliMekaPlayerAssignment(),
    val selectedNodeId: String? = null,
    val legalDestinations: Set<String> = emptySet(),
    val captureDestinations: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val confirmExitEnabled: Boolean = true,
    val confirmRestartEnabled: Boolean = true,
    val showRestartConfirm: Boolean = false,
    val showExitConfirm: Boolean = false,
    val showRulesDialog: Boolean = false,
    val feedbackMessage: String? = null,
    val isProcessingMove: Boolean = false,
    val isAiThinking: Boolean = false,
    val aiStatusText: String? = null,
    val competitiveLabel: String? = null
) {
    val isAiTurn: Boolean
        get() = gameState?.let {
            it.matchStatus == PuliMekaMatchStatus.IN_PROGRESS &&
                assignment.isAiTurn(it.currentPlayer)
        } == true

    val canUndo: Boolean
        get() = assignment.isPracticeMode &&
            !isAiThinking &&
            !isProcessingMove &&
            gameState?.matchStatus == PuliMekaMatchStatus.IN_PROGRESS &&
            gameState.moveHistory.isNotEmpty() &&
            (!assignment.isAiMatch || gameState.moveHistory.any { it.player == assignment.humanRole })

    val isPaused: Boolean
        get() = gameState?.matchStatus == PuliMekaMatchStatus.PAUSED

    val isCompleted: Boolean
        get() = gameState?.matchStatus == PuliMekaMatchStatus.COMPLETED
}

sealed interface PuliMekaPlayEvent {
    data class NodeTapped(val nodeId: String) : PuliMekaPlayEvent
    data object UndoLastMove : PuliMekaPlayEvent
    data object PauseMatch : PuliMekaPlayEvent
    data object ResumeMatch : PuliMekaPlayEvent
    data class ShowRestartDialog(val show: Boolean) : PuliMekaPlayEvent
    data object ConfirmRestartMatch : PuliMekaPlayEvent
    data class ShowExitDialog(val show: Boolean) : PuliMekaPlayEvent
    data class ShowRulesDialog(val show: Boolean) : PuliMekaPlayEvent
    data object ToggleSound : PuliMekaPlayEvent
    data object DismissFeedback : PuliMekaPlayEvent
}

@HiltViewModel
class PuliMekaPlayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val engine: PuliMekaEngine,
    private val matchRepository: PuliMekaMatchRepository,
    private val playerRepository: PlayerRepository,
    private val soundPlayer: PuliMekaSoundPlayer,
    private val puliMekaAI: PuliMekaAI,
    private val competitiveRepository: com.example.domain.competitive.CompetitiveRepository
) : ViewModel() {

    private val requestedMatchId: String? = savedStateHandle.get<String>("matchId")
    private val requestedRulesetId: String? = savedStateHandle.get<String>("rulesetId")

    private val _uiState = MutableStateFlow(PuliMekaPlayUiState())
    val uiState: StateFlow<PuliMekaPlayUiState> = _uiState.asStateFlow()

    private var aiTurnJob: Job? = null

    init {
        loadOrCreateMatch()
    }

    override fun onCleared() {
        aiTurnJob?.cancel()
        aiTurnJob = null
        super.onCleared()
    }

    private fun loadOrCreateMatch() {
        viewModelScope.launch {
            matchRepository.ensureRulesetsSeeded()
            val prefs = runCatching { playerRepository.observeUserPreferences().first() }.getOrNull()
            val savedMatch = requestedMatchId?.let { matchRepository.getMatchById(it) }
                ?: matchRepository.getActiveMatch()

            if (savedMatch != null) {
                val restoredState = if (savedMatch.state.matchStatus == PuliMekaMatchStatus.PAUSED) {
                    savedMatch.state.copy(matchStatus = PuliMekaMatchStatus.IN_PROGRESS)
                } else {
                    savedMatch.state
                }
                if (restoredState != savedMatch.state) {
                    matchRepository.saveMatchSnapshot(restoredState, savedMatch.assignment)
                }
                val linkLabel = runCatching {
                    competitiveRepository.getMatchLinkLabel(restoredState.matchId)
                }.getOrNull()
                updateWithNewGameState(
                    newState = restoredState,
                    ruleset = savedMatch.ruleset,
                    assignment = savedMatch.assignment,
                    soundEnabled = prefs?.soundEnabled ?: true,
                    confirmExitEnabled = prefs?.confirmExitEnabled ?: true,
                    confirmRestartEnabled = prefs?.confirmRestartEnabled ?: true
                )
                if (linkLabel != null) {
                    _uiState.update { it.copy(competitiveLabel = linkLabel) }
                }
            } else {
                val ruleset = matchRepository.getRuleset(
                    requestedRulesetId ?: PuliMekaRulesetCatalog.CLASSIC_3_VS_15.rulesetId
                )
                val matchId = "pm_${UUID.randomUUID()}"
                val freshState = engine.initializeGame(matchId = matchId, ruleset = ruleset)
                val assignment = PuliMekaPlayerAssignment()
                matchRepository.saveMatchSnapshot(freshState, assignment)
                updateWithNewGameState(
                    newState = freshState,
                    ruleset = ruleset,
                    assignment = assignment,
                    soundEnabled = prefs?.soundEnabled ?: true,
                    confirmExitEnabled = prefs?.confirmExitEnabled ?: true,
                    confirmRestartEnabled = prefs?.confirmRestartEnabled ?: true
                )
            }
        }
    }

    fun onEvent(event: PuliMekaPlayEvent) {
        when (event) {
            is PuliMekaPlayEvent.NodeTapped -> handleNodeTap(event.nodeId)
            PuliMekaPlayEvent.UndoLastMove -> handleUndo()
            PuliMekaPlayEvent.PauseMatch -> setPaused(true)
            PuliMekaPlayEvent.ResumeMatch -> setPaused(false)
            is PuliMekaPlayEvent.ShowRestartDialog -> _uiState.update { it.copy(showRestartConfirm = event.show) }
            PuliMekaPlayEvent.ConfirmRestartMatch -> restartMatch()
            is PuliMekaPlayEvent.ShowExitDialog -> _uiState.update { it.copy(showExitConfirm = event.show) }
            is PuliMekaPlayEvent.ShowRulesDialog -> _uiState.update { it.copy(showRulesDialog = event.show) }
            PuliMekaPlayEvent.ToggleSound -> toggleSound()
            PuliMekaPlayEvent.DismissFeedback -> _uiState.update { it.copy(feedbackMessage = null) }
        }
    }

    fun saveAndExit(onExitReady: () -> Unit) {
        cancelAiTurn()
        val current = _uiState.value
        val state = current.gameState
        if (state == null) {
            onExitReady()
            return
        }
        viewModelScope.launch {
            if (state.matchStatus == PuliMekaMatchStatus.IN_PROGRESS) {
                val paused = state.copy(
                    matchStatus = PuliMekaMatchStatus.PAUSED,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
                matchRepository.saveMatchSnapshot(paused, current.assignment)
            }
            _uiState.update { it.copy(showExitConfirm = false) }
            onExitReady()
        }
    }

    private fun handleNodeTap(nodeId: String) {
        val current = _uiState.value
        val state = current.gameState ?: return
        if (current.isProcessingMove || current.isAiThinking || current.isAiTurn) return
        if (state.matchStatus != PuliMekaMatchStatus.IN_PROGRESS || state.phase == PuliMekaPhase.COMPLETED) {
            return
        }

        // Phase 1 Goat turn: tap an empty node to place a goat (unless goats can move before placement & tapped own goat)
        if (state.phase == PuliMekaPhase.GOAT_PLACEMENT && state.currentPlayer == PuliMekaPlayer.GOAT) {
            if (current.ruleset.goatsMoveBeforePlacementComplete &&
                state.boardOccupancy[nodeId] == PuliMekaPieceType.GOAT
            ) {
                selectPiece(state, current.ruleset, current.topology, nodeId)
                return
            }
            if (current.selectedNodeId != null && !state.boardOccupancy.containsKey(nodeId) &&
                nodeId in current.legalDestinations
            ) {
                attemptMove(state, current, current.selectedNodeId, nodeId)
                return
            }

            _uiState.update { it.copy(isProcessingMove = true) }
            val result = engine.applyGoatPlacement(
                state = state,
                targetNodeId = nodeId,
                player = state.currentPlayer,
                topology = current.topology,
                ruleset = current.ruleset
            )
            handleActionResult(result, current)
            return
        }

        // Movement (or Tiger turn during Goat Placement)
        val currentPieceType = if (state.currentPlayer == PuliMekaPlayer.TIGER) {
            PuliMekaPieceType.TIGER
        } else {
            PuliMekaPieceType.GOAT
        }
        val tappedPiece = state.boardOccupancy[nodeId]
        val selected = current.selectedNodeId

        if (selected == null) {
            if (tappedPiece == currentPieceType) {
                selectPiece(state, current.ruleset, current.topology, nodeId)
            } else {
                soundPlayer.play(PuliMekaSoundEffect.INVALID_MOVE, current.soundEnabled)
                _uiState.update {
                    it.copy(
                        feedbackMessage = "Select one of ${current.assignment.nameFor(state.currentPlayer)}'s ${state.currentPlayer.displayName} pieces."
                    )
                }
            }
            return
        }

        if (selected == nodeId) {
            _uiState.update {
                it.copy(
                    selectedNodeId = null,
                    legalDestinations = emptySet(),
                    captureDestinations = emptySet(),
                    feedbackMessage = null
                )
            }
            return
        }

        if (tappedPiece == currentPieceType) {
            selectPiece(state, current.ruleset, current.topology, nodeId)
            return
        }

        attemptMove(state, current, selected, nodeId)
    }

    private fun selectPiece(
        state: PuliMekaGameState,
        ruleset: PuliMekaRuleset,
        topology: PuliMekaBoardTopology,
        nodeId: String
    ) {
        val legalForPiece = engine.getLegalMoves(state, topology, ruleset)
            .filter { it.fromNodeId == nodeId }
        val stepTargets = legalForPiece.map { it.toNodeId }.toSet()
        val captureTargets = legalForPiece
            .filter { it.moveType == PuliMekaMoveType.CAPTURE }
            .map { it.toNodeId }
            .toSet()

        _uiState.update {
            it.copy(
                selectedNodeId = nodeId,
                legalDestinations = stepTargets,
                captureDestinations = captureTargets,
                feedbackMessage = if (stepTargets.isEmpty()) {
                    "This piece has no legal moves available."
                } else {
                    null
                }
            )
        }
    }

    private fun attemptMove(
        state: PuliMekaGameState,
        current: PuliMekaPlayUiState,
        fromNodeId: String,
        toNodeId: String
    ) {
        _uiState.update { it.copy(isProcessingMove = true) }

        val pieceType = if (state.currentPlayer == PuliMekaPlayer.TIGER) {
            PuliMekaPieceType.TIGER
        } else {
            PuliMekaPieceType.GOAT
        }

        val captureTriple = engine.checkCapture(
            state = state,
            fromNodeId = fromNodeId,
            toNodeId = toNodeId,
            topology = current.topology,
            ruleset = current.ruleset
        )

        val candidateMove = if (captureTriple != null ||
            (state.currentPlayer == PuliMekaPlayer.TIGER &&
                current.topology.findJumpTriple(fromNodeId, toNodeId) != null)
        ) {
            PuliMekaMove(
                moveNumber = state.moveCount + 1,
                turnNumber = state.turnNumber,
                player = state.currentPlayer,
                pieceType = pieceType,
                moveType = PuliMekaMoveType.CAPTURE,
                fromNodeId = fromNodeId,
                toNodeId = toNodeId,
                capturedNodeId = captureTriple?.intermediateNodeId
            )
        } else {
            PuliMekaMove(
                moveNumber = state.moveCount + 1,
                turnNumber = state.turnNumber,
                player = state.currentPlayer,
                pieceType = pieceType,
                moveType = PuliMekaMoveType.MOVE,
                fromNodeId = fromNodeId,
                toNodeId = toNodeId
            )
        }

        val result = engine.applyMove(
            state = state,
            move = candidateMove,
            topology = current.topology,
            ruleset = current.ruleset
        )
        handleActionResult(result, current)
    }

    private fun handleActionResult(
        result: PuliMekaActionResult,
        current: PuliMekaPlayUiState
    ) {
        when (result) {
            is PuliMekaActionResult.Success -> {
                val newState = result.newState
                val soundEffect = when {
                    newState.matchStatus == PuliMekaMatchStatus.COMPLETED -> PuliMekaSoundEffect.VICTORY
                    newState.lastMove?.moveType == PuliMekaMoveType.CAPTURE -> PuliMekaSoundEffect.CAPTURE
                    newState.lastMove?.moveType == PuliMekaMoveType.PLACE_GOAT -> PuliMekaSoundEffect.PLACE_GOAT
                    else -> PuliMekaSoundEffect.MOVE
                }
                soundPlayer.play(soundEffect, current.soundEnabled)

                updateWithNewGameState(
                    newState = newState,
                    ruleset = current.ruleset,
                    assignment = current.assignment,
                    soundEnabled = current.soundEnabled
                )

                viewModelScope.launch {
                    if (newState.matchStatus == PuliMekaMatchStatus.COMPLETED) {
                        matchRepository.recordCompletedMatch(newState, current.assignment)
                        val isDraw = newState.winner is com.example.domain.game.games.pulimeka.PuliMekaWinner.Draw
                        val winnerName = (newState.winner as? com.example.domain.game.games.pulimeka.PuliMekaWinner.PlayerVictory)
                            ?.let { current.assignment.nameFor(it.winner) }
                        val winnerSeat = (newState.winner as? com.example.domain.game.games.pulimeka.PuliMekaWinner.PlayerVictory)
                            ?.let { if (it.winner == PuliMekaPlayer.TIGER) 0 else 1 }
                        val participants = buildList {
                            current.assignment.tigerPlayerId?.let { add(it) }
                            current.assignment.goatPlayerId?.let { add(it) }
                            if (isEmpty()) {
                                runCatching { playerRepository.observeActivePlayer().first().playerId }
                                    .getOrNull()?.let { add(it) }
                            }
                        }
                        competitiveRepository.onRealMatchCompleted(
                            gameMatchId = newState.matchId,
                            gameId = com.example.core.model.GameId.PULI_MEKA,
                            winnerSeatIndex = winnerSeat,
                            winnerName = winnerName,
                            isDraw = isDraw,
                            isPracticeMode = current.assignment.isPracticeMode,
                            moveCount = newState.moveCount,
                            durationMs = (newState.updatedAtEpochMs - newState.createdAtEpochMs).coerceAtLeast(1_000L),
                            participatingPlayerIds = participants,
                            completedAtEpochMs = newState.updatedAtEpochMs
                        )
                    } else {
                        matchRepository.saveMatchSnapshot(newState, current.assignment)
                    }
                }
            }
            is PuliMekaActionResult.Failure -> {
                soundPlayer.play(PuliMekaSoundEffect.INVALID_MOVE, current.soundEnabled)
                _uiState.update {
                    it.copy(
                        isProcessingMove = false,
                        isAiThinking = false,
                        aiStatusText = null,
                        feedbackMessage = result.message
                    )
                }
            }
        }
    }

    private fun handleUndo() {
        val current = _uiState.value
        val state = current.gameState ?: return
        if (!current.canUndo) {
            soundPlayer.play(PuliMekaSoundEffect.INVALID_MOVE, current.soundEnabled)
            _uiState.update {
                it.copy(
                    feedbackMessage = if (!current.assignment.isPracticeMode) {
                        "Undo is only available in Practice Mode."
                    } else {
                        "No move available to undo."
                    }
                )
            }
            return
        }

        cancelAiTurn()

        // In Human vs AI Practice Mode, roll back to the most recent state where it was the human's turn
        val trimmedMoves = if (current.assignment.isAiMatch) {
            val lastHumanIndex = state.moveHistory.indexOfLast { it.player == current.assignment.humanRole }
            if (lastHumanIndex >= 0) state.moveHistory.take(lastHumanIndex) else state.moveHistory.dropLast(1)
        } else {
            state.moveHistory.dropLast(1)
        }

        val reconstructed = engine.reconstructFromMoves(
            matchId = state.matchId,
            ruleset = current.ruleset,
            topology = current.topology,
            moves = trimmedMoves,
            createdAtEpochMs = state.createdAtEpochMs
        )

        if (reconstructed is PuliMekaActionResult.Success) {
            val restored = reconstructed.newState.copy(updatedAtEpochMs = System.currentTimeMillis())
            updateWithNewGameState(
                newState = restored,
                ruleset = current.ruleset,
                assignment = current.assignment,
                soundEnabled = current.soundEnabled
            )
            viewModelScope.launch {
                matchRepository.saveMatchSnapshot(restored, current.assignment)
            }
        }
    }

    private fun setPaused(paused: Boolean) {
        val current = _uiState.value
        val state = current.gameState ?: return
        if (state.matchStatus == PuliMekaMatchStatus.COMPLETED) return

        if (paused) {
            cancelAiTurn()
        }

        val nextStatus = if (paused) PuliMekaMatchStatus.PAUSED else PuliMekaMatchStatus.IN_PROGRESS
        val updated = state.copy(
            matchStatus = nextStatus,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        updateWithNewGameState(
            newState = updated,
            ruleset = current.ruleset,
            assignment = current.assignment,
            soundEnabled = current.soundEnabled
        )
        viewModelScope.launch {
            matchRepository.saveMatchSnapshot(updated, current.assignment)
        }
    }

    private fun restartMatch() {
        cancelAiTurn()
        val current = _uiState.value
        val newMatchId = "pm_${UUID.randomUUID()}"
        val freshState = engine.initializeGame(
            matchId = newMatchId,
            ruleset = current.ruleset,
            topology = current.topology
        )
        _uiState.update { it.copy(showRestartConfirm = false) }
        updateWithNewGameState(
            newState = freshState,
            ruleset = current.ruleset,
            assignment = current.assignment,
            soundEnabled = current.soundEnabled
        )
        viewModelScope.launch {
            current.gameState?.let { previous ->
                if (previous.matchStatus != PuliMekaMatchStatus.COMPLETED) {
                    matchRepository.deleteMatch(previous.matchId)
                }
            }
            matchRepository.saveMatchSnapshot(freshState, current.assignment)
        }
    }

    private fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch {
            playerRepository.updateSoundEnabled(next)
        }
    }

    private fun updateWithNewGameState(
        newState: PuliMekaGameState,
        ruleset: PuliMekaRuleset,
        assignment: PuliMekaPlayerAssignment,
        soundEnabled: Boolean,
        confirmExitEnabled: Boolean = _uiState.value.confirmExitEnabled,
        confirmRestartEnabled: Boolean = _uiState.value.confirmRestartEnabled
    ) {
        val aiTurnNow = newState.matchStatus == PuliMekaMatchStatus.IN_PROGRESS &&
            assignment.isAiTurn(newState.currentPlayer)

        val defaultPlacements = if (
            !aiTurnNow &&
            newState.matchStatus == PuliMekaMatchStatus.IN_PROGRESS &&
            newState.phase == PuliMekaPhase.GOAT_PLACEMENT &&
            newState.currentPlayer == PuliMekaPlayer.GOAT
        ) {
            engine.getLegalPlacements(newState, _uiState.value.topology, ruleset).toSet()
        } else {
            emptySet()
        }

        _uiState.update {
            it.copy(
                isLoading = false,
                gameState = newState,
                ruleset = ruleset,
                assignment = assignment,
                selectedNodeId = null,
                legalDestinations = defaultPlacements,
                captureDestinations = emptySet(),
                soundEnabled = soundEnabled,
                confirmExitEnabled = confirmExitEnabled,
                confirmRestartEnabled = confirmRestartEnabled,
                feedbackMessage = null,
                isProcessingMove = false,
                isAiThinking = false,
                aiStatusText = null
            )
        }

        if (aiTurnNow) {
            maybeScheduleAiTurn()
        }
    }

    private fun maybeScheduleAiTurn() {
        val snapshot = _uiState.value
        val state = snapshot.gameState ?: return
        val assignment = snapshot.assignment
        if (state.matchStatus != PuliMekaMatchStatus.IN_PROGRESS || state.phase == PuliMekaPhase.COMPLETED) {
            return
        }
        if (!assignment.isAiTurn(state.currentPlayer)) return

        val difficulty = assignment.aiDifficulty ?: PuliMekaDifficulty.MEDIUM
        val expectedMatchId = state.matchId
        val expectedMoveCount = state.moveCount
        val expectedPlayer = state.currentPlayer
        val aiName = assignment.nameFor(expectedPlayer)

        aiTurnJob?.cancel()
        aiTurnJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAiThinking = true,
                    aiStatusText = "$aiName is thinking…"
                )
            }
            try {
                val startMs = System.currentTimeMillis()
                val aiResult = puliMekaAI.selectMove(
                    state = state,
                    difficulty = difficulty,
                    topology = snapshot.topology,
                    ruleset = snapshot.ruleset
                )
                val elapsedMs = System.currentTimeMillis() - startMs
                if (elapsedMs < 320L) {
                    kotlinx.coroutines.delay(320L - elapsedMs)
                }

                // Re-verify immutable snapshot preconditions to guarantee no stale / duplicate turn application
                val latestUi = _uiState.value
                val latestState = latestUi.gameState ?: return@launch
                if (latestState.matchId != expectedMatchId ||
                    latestState.moveCount != expectedMoveCount ||
                    latestState.currentPlayer != expectedPlayer ||
                    latestState.matchStatus != PuliMekaMatchStatus.IN_PROGRESS
                ) {
                    _uiState.update { it.copy(isAiThinking = false, aiStatusText = null) }
                    return@launch
                }

                val actionResult = engine.applyMove(
                    state = latestState,
                    move = aiResult.selectedMove,
                    topology = latestUi.topology,
                    ruleset = latestUi.ruleset
                )
                handleActionResult(actionResult, latestUi)
            } catch (ce: CancellationException) {
                _uiState.update { it.copy(isAiThinking = false, aiStatusText = null) }
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isAiThinking = false,
                        aiStatusText = null,
                        feedbackMessage = t.message ?: "AI could not evaluate a legal move."
                    )
                }
            }
        }
    }

    private fun cancelAiTurn() {
        aiTurnJob?.cancel()
        aiTurnJob = null
        _uiState.update { it.copy(isAiThinking = false, aiStatusText = null) }
    }
}
