package com.example.feature.traditional.play

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIConfiguration
import com.example.domain.ai.AIDifficulty
import com.example.domain.ai.AISearchLimits
import com.example.domain.ai.AIThinkingState
import com.example.domain.ai.GameAIEngine
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.TraditionalMoveRecord
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.player.PlayerRepository
import com.example.feature.pulimeka.audio.PuliMekaSoundEffect
import com.example.feature.pulimeka.audio.PuliMekaSoundPlayer
import com.example.feature.traditional.TraditionalGameSessionController
import com.example.feature.traditional.TraditionalSessionActionResult
import com.example.feature.traditional.TraditionalSessionSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class TraditionalPlayUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val gameDisplayName: String = "",
    val snapshot: TraditionalSessionSnapshot? = null,
    val moves: List<TraditionalMoveRecord> = emptyList(),
    val isPaused: Boolean = false,
    val soundEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val confirmExitEnabled: Boolean = true,
    val confirmRestartEnabled: Boolean = true,
    val aiThinkingState: AIThinkingState = AIThinkingState.Idle,
    val feedbackMessage: String? = null,
    val showRulesDialog: Boolean = false,
    val showHistoryDialog: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val showExitConfirm: Boolean = false,
    val competitiveLabel: String? = null
) {
    val isCompleted: Boolean
        get() = snapshot?.isCompleted == true

    val isAiTurn: Boolean
        get() = !isPaused && snapshot?.isAiTurn == true

    val isAiThinking: Boolean
        get() = aiThinkingState is AIThinkingState.Thinking

    val aiStatusText: String?
        get() = when (val st = aiThinkingState) {
            is AIThinkingState.Thinking -> if (st.isChanceOnly) {
                "${st.playerName} is rolling…"
            } else {
                "${st.playerName} (${st.difficulty.displayName}) is thinking…"
            }
            else -> null
        }

    val canUndo: Boolean
        get() {
            val snap = snapshot ?: return false
            if (!snap.matchConfig.isPracticeMode || moves.isEmpty() || isPaused || isCompleted || isAiThinking) {
                return false
            }
            val hasAi = snap.matchConfig.players.any { it.isAi }
            return if (!hasAi) {
                true
            } else {
                moves.any { move ->
                    snap.matchConfig.players.firstOrNull { it.seatIndex == move.seatIndex }?.isAi == false
                }
            }
        }
}

sealed interface TraditionalPlayEvent {
    data class NodeTapped(val nodeId: String) : TraditionalPlayEvent
    data object RollPressed : TraditionalPlayEvent
    data class TokenTapped(val tokenIndex: Int) : TraditionalPlayEvent
    data object PassTurnPressed : TraditionalPlayEvent
    data class SelectQueuedRoll(val queueIndex: Int) : TraditionalPlayEvent
    data class SelectPagadeMode(val dieIndex: Int, val useCombined: Boolean) : TraditionalPlayEvent
    data object UndoLastMove : TraditionalPlayEvent
    data object PauseMatch : TraditionalPlayEvent
    data object ResumeMatch : TraditionalPlayEvent
    data class ShowRulesDialog(val show: Boolean) : TraditionalPlayEvent
    data class ShowHistoryDialog(val show: Boolean) : TraditionalPlayEvent
    data class ShowRestartDialog(val show: Boolean) : TraditionalPlayEvent
    data object ConfirmRestartMatch : TraditionalPlayEvent
    data class ShowExitDialog(val show: Boolean) : TraditionalPlayEvent
    data object ToggleSound : TraditionalPlayEvent
    data object DismissFeedback : TraditionalPlayEvent
}

@HiltViewModel
class TraditionalPlayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gameRepository: GameRepository,
    private val matchRepository: TraditionalMatchRepository,
    private val playerRepository: PlayerRepository,
    private val sessionController: TraditionalGameSessionController,
    private val soundPlayer: PuliMekaSoundPlayer,
    private val gameAIEngine: GameAIEngine,
    private val competitiveRepository: com.example.domain.competitive.CompetitiveRepository
) : ViewModel() {

    private val gameIdKey: String = checkNotNull(savedStateHandle["gameId"])
    private val matchId: String = checkNotNull(savedStateHandle["matchId"])
    private val gameId: GameId = GameId.fromKey(gameIdKey) ?: GameId.CHOWKA_BARA

    private val _uiState = MutableStateFlow(
        TraditionalPlayUiState(gameDisplayName = gameId.stableKey.replace("_", " "))
    )
    val uiState: StateFlow<TraditionalPlayUiState> = _uiState.asStateFlow()

    private var aiTurnJob: Job? = null

    init {
        loadMatch()
    }

    override fun onCleared() {
        aiTurnJob?.cancel()
        aiTurnJob = null
        super.onCleared()
    }

    private fun loadMatch() {
        viewModelScope.launch {
            val game = runCatching {
                gameRepository.ensureCatalogSeeded()
                gameRepository.observeGame(gameId).first()
            }.getOrNull()
            val prefs = runCatching { playerRepository.observeUserPreferences().first() }.getOrNull()
            val saved = matchRepository.getMatchById(matchId)

            if (saved != null) {
                val restored = sessionController.restoreFromSaved(saved)
                val wasPaused = saved.matchStatus == TraditionalMatchStatus.PAUSED
                if (wasPaused) {
                    val unpaused = sessionController.toSavedMatch(restored, saved.moves, isPaused = false)
                    matchRepository.saveMatchSnapshot(unpaused)
                }
                val linkLabel = runCatching {
                    competitiveRepository.getMatchLinkLabel(saved.matchId)
                }.getOrNull()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        notFound = false,
                        gameDisplayName = game?.displayName ?: it.gameDisplayName,
                        snapshot = restored,
                        moves = saved.moves.sortedBy { m -> m.moveNumber },
                        isPaused = false,
                        soundEnabled = prefs?.soundEnabled ?: true,
                        animationsEnabled = prefs?.animationsEnabled ?: true,
                        confirmExitEnabled = prefs?.confirmExitEnabled ?: true,
                        confirmRestartEnabled = prefs?.confirmRestartEnabled ?: true,
                        aiThinkingState = AIThinkingState.Idle,
                        competitiveLabel = linkLabel
                    )
                }
                if (restored.isAiTurn) {
                    maybeScheduleAiTurn()
                }
            } else {
                val fallbackConfig = TraditionalMatchConfig(
                    isPracticeMode = false,
                    players = listOf(
                        TraditionalPlayerConfig(0, "Player 1", TraditionalColorToken.AMBER_GOLD),
                        TraditionalPlayerConfig(1, "Player 2", TraditionalColorToken.TERRACOTTA)
                    )
                )
                val fresh = sessionController.initializeSession(
                    gameId = gameId,
                    matchId = matchId,
                    rulesetId = null,
                    matchConfig = fallbackConfig
                )
                matchRepository.saveMatchSnapshot(
                    sessionController.toSavedMatch(fresh, emptyList(), isPaused = false)
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        notFound = false,
                        gameDisplayName = game?.displayName ?: it.gameDisplayName,
                        snapshot = fresh,
                        moves = emptyList(),
                        isPaused = false,
                        soundEnabled = prefs?.soundEnabled ?: true,
                        animationsEnabled = prefs?.animationsEnabled ?: true,
                        confirmExitEnabled = prefs?.confirmExitEnabled ?: true,
                        confirmRestartEnabled = prefs?.confirmRestartEnabled ?: true,
                        aiThinkingState = AIThinkingState.Idle
                    )
                }
            }
        }
    }

    fun onEvent(event: TraditionalPlayEvent) {
        when (event) {
            is TraditionalPlayEvent.NodeTapped -> applyHumanAction { snapshot ->
                sessionController.handleNodeTap(snapshot, event.nodeId)
            }
            TraditionalPlayEvent.RollPressed -> applyHumanAction { snapshot ->
                sessionController.performRollAction(snapshot)
            }
            is TraditionalPlayEvent.TokenTapped -> applyHumanAction { snapshot ->
                sessionController.handleTokenTap(snapshot, event.tokenIndex)
            }
            TraditionalPlayEvent.PassTurnPressed -> applyHumanAction { snapshot ->
                sessionController.performPassTurn(snapshot)
            }
            is TraditionalPlayEvent.SelectQueuedRoll -> {
                val current = _uiState.value
                val snap = current.snapshot ?: return
                if (current.isPaused || current.isCompleted || current.isAiTurn || current.isAiThinking) return
                val updated = sessionController.selectQueuedRoll(snap, event.queueIndex)
                _uiState.update { it.copy(snapshot = updated, feedbackMessage = null) }
            }
            is TraditionalPlayEvent.SelectPagadeMode -> {
                val current = _uiState.value
                val snap = current.snapshot ?: return
                if (current.isPaused || current.isCompleted || current.isAiTurn || current.isAiThinking) return
                val updated = sessionController.selectPagadeDieMode(snap, event.dieIndex, event.useCombined)
                _uiState.update { it.copy(snapshot = updated, feedbackMessage = null) }
            }
            TraditionalPlayEvent.UndoLastMove -> handleUndo()
            TraditionalPlayEvent.PauseMatch -> setPaused(true)
            TraditionalPlayEvent.ResumeMatch -> setPaused(false)
            is TraditionalPlayEvent.ShowRulesDialog -> _uiState.update { it.copy(showRulesDialog = event.show) }
            is TraditionalPlayEvent.ShowHistoryDialog -> _uiState.update { it.copy(showHistoryDialog = event.show) }
            is TraditionalPlayEvent.ShowRestartDialog -> _uiState.update { it.copy(showRestartConfirm = event.show) }
            TraditionalPlayEvent.ConfirmRestartMatch -> restartMatch()
            is TraditionalPlayEvent.ShowExitDialog -> _uiState.update { it.copy(showExitConfirm = event.show) }
            TraditionalPlayEvent.ToggleSound -> toggleSound()
            TraditionalPlayEvent.DismissFeedback -> _uiState.update { it.copy(feedbackMessage = null) }
        }
    }

    private fun applyHumanAction(
        action: (TraditionalSessionSnapshot) -> TraditionalSessionActionResult
    ) {
        val current = _uiState.value
        val snap = current.snapshot ?: return
        if (current.isPaused || current.isCompleted || current.isAiTurn || current.isAiThinking) return
        applySessionResult(action(snap), current)
    }

    private fun applySessionResult(
        result: TraditionalSessionActionResult,
        current: TraditionalPlayUiState
    ) {
        when (result) {
            is TraditionalSessionActionResult.Invalid -> {
                soundPlayer.play(PuliMekaSoundEffect.INVALID_MOVE, current.soundEnabled)
                _uiState.update {
                    it.copy(
                        aiThinkingState = AIThinkingState.Idle,
                        feedbackMessage = result.message
                    )
                }
            }

            is TraditionalSessionActionResult.Updated -> {
                soundPlayer.play(result.soundEffect, current.soundEnabled)
                val nextMoves = (current.moves + result.appendedMoves).sortedBy { it.moveNumber }
                _uiState.update {
                    it.copy(
                        snapshot = result.snapshot,
                        moves = nextMoves,
                        aiThinkingState = AIThinkingState.Idle,
                        feedbackMessage = null
                    )
                }
                if (result.appendedMoves.isNotEmpty() || result.snapshot.isCompleted) {
                    val savedMatch = sessionController.toSavedMatch(
                        snapshot = result.snapshot,
                        moves = nextMoves,
                        isPaused = false
                    )
                    viewModelScope.launch {
                        if (result.snapshot.isCompleted) {
                            matchRepository.recordCompletedMatch(savedMatch)
                            val endMs = savedMatch.completedAtEpochMs ?: savedMatch.updatedAtEpochMs
                            val participants = savedMatch.matchConfig.players
                                .filter { !it.isAi && !it.playerId.isNullOrBlank() }
                                .mapNotNull { it.playerId }
                                .ifEmpty {
                                    listOfNotNull(
                                        runCatching { playerRepository.observeActivePlayer().first().playerId }.getOrNull()
                                    )
                                }
                            competitiveRepository.onRealMatchCompleted(
                                gameMatchId = savedMatch.matchId,
                                gameId = savedMatch.gameId,
                                winnerSeatIndex = savedMatch.winnerSeatIndex,
                                winnerName = savedMatch.winnerName,
                                isDraw = savedMatch.winnerSeatIndex == null,
                                isPracticeMode = savedMatch.matchConfig.isPracticeMode,
                                moveCount = savedMatch.moveCount,
                                durationMs = (endMs - savedMatch.startedAtEpochMs).coerceAtLeast(1_000L),
                                participatingPlayerIds = participants,
                                completedAtEpochMs = endMs
                            )
                        } else {
                            matchRepository.saveMatchSnapshot(savedMatch)
                        }
                    }
                }
                if (!current.isPaused && result.snapshot.isAiTurn) {
                    maybeScheduleAiTurn()
                }
            }
        }
    }

    private fun maybeScheduleAiTurn() {
        val current = _uiState.value
        val snap = current.snapshot ?: return
        if (current.isPaused || snap.isCompleted || !snap.isAiTurn) return

        val expectedMatchId = snap.matchId
        val expectedMoveCount = snap.moveCount
        val expectedSeat = snap.activeSeatIndex
        val aiPlayerName = snap.currentPlayerName
        val difficulty = AIDifficulty.fromStorageKey(snap.matchConfig.aiDifficulty) ?: AIDifficulty.MEDIUM
        val isChanceOnly = snap.gameId == GameId.SNAKES_AND_LADDERS

        aiTurnJob?.cancel()
        aiTurnJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    aiThinkingState = AIThinkingState.Thinking(
                        seatIndex = expectedSeat,
                        playerName = aiPlayerName,
                        difficulty = difficulty,
                        isChanceOnly = isChanceOnly
                    )
                )
            }
            try {
                val minPacingMs = if (current.animationsEnabled) 380L else 60L
                val startTime = System.currentTimeMillis()
                val aiConfig = AIConfiguration(
                    gameId = snap.gameId,
                    difficulty = difficulty,
                    limits = AISearchLimits.forDifficulty(difficulty),
                    seatIndex = expectedSeat,
                    isChanceOnly = isChanceOnly
                )
                val aiResult = gameAIEngine.selectTraditionalAction(snap.holder, aiConfig)
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed < minPacingMs) {
                    delay(minPacingMs - elapsed)
                }

                val latestUi = _uiState.value
                val latestSnap = latestUi.snapshot ?: return@launch
                if (latestUi.isPaused ||
                    latestSnap.isCompleted ||
                    latestSnap.matchId != expectedMatchId ||
                    latestSnap.moveCount != expectedMoveCount ||
                    latestSnap.activeSeatIndex != expectedSeat
                ) {
                    _uiState.update { it.copy(aiThinkingState = AIThinkingState.Idle) }
                    return@launch
                }

                val actionResult = sessionController.performTraditionalAiMove(
                    snapshot = latestSnap,
                    aiMove = aiResult.selectedAction
                )
                applySessionResult(actionResult, latestUi)
            } catch (ce: CancellationException) {
                _uiState.update { it.copy(aiThinkingState = AIThinkingState.Idle) }
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        aiThinkingState = AIThinkingState.Error(t.message ?: "AI move failed"),
                        feedbackMessage = t.message ?: "AI could not evaluate a legal move."
                    )
                }
            }
        }
    }

    private fun cancelAiTurn() {
        aiTurnJob?.cancel()
        aiTurnJob = null
        _uiState.update { it.copy(aiThinkingState = AIThinkingState.Idle) }
    }

    private fun handleUndo() {
        val current = _uiState.value
        val snap = current.snapshot ?: return
        if (!current.canUndo) {
            soundPlayer.play(PuliMekaSoundEffect.INVALID_MOVE, current.soundEnabled)
            _uiState.update {
                it.copy(
                    feedbackMessage = if (!snap.matchConfig.isPracticeMode) {
                        "Undo is only available in Practice Mode."
                    } else {
                        "No move available to undo."
                    }
                )
            }
            return
        }

        cancelAiTurn()
        val hasAi = snap.matchConfig.players.any { it.isAi }
        val trimmedMoves = if (hasAi) {
            val lastHumanIdx = current.moves.indexOfLast { move ->
                snap.matchConfig.players.firstOrNull { it.seatIndex == move.seatIndex }?.isAi == false
            }
            if (lastHumanIdx >= 0) current.moves.take(lastHumanIdx) else current.moves.dropLast(1)
        } else {
            current.moves.dropLast(1)
        }

        val currentSaved = sessionController.toSavedMatch(snap, trimmedMoves, isPaused = false)
        val (restoredSnap, verified) = sessionController.reconstructAtMoveCount(currentSaved, trimmedMoves.size)
        if (!verified) {
            soundPlayer.play(PuliMekaSoundEffect.INVALID_MOVE, current.soundEnabled)
            _uiState.update { it.copy(feedbackMessage = "Unable to undo move safely.") }
            return
        }

        val syncedSnap = restoredSnap.copy(updatedAtEpochMs = System.currentTimeMillis())
        _uiState.update {
            it.copy(
                snapshot = syncedSnap,
                moves = trimmedMoves,
                aiThinkingState = AIThinkingState.Idle,
                feedbackMessage = null
            )
        }
        viewModelScope.launch {
            matchRepository.saveMatchSnapshot(
                sessionController.toSavedMatch(syncedSnap, trimmedMoves, isPaused = false)
            )
        }
        if (syncedSnap.isAiTurn) {
            maybeScheduleAiTurn()
        }
    }

    private fun setPaused(paused: Boolean) {
        val current = _uiState.value
        val snap = current.snapshot ?: return
        if (snap.isCompleted) return
        if (paused) {
            cancelAiTurn()
        }
        _uiState.update { it.copy(isPaused = paused, feedbackMessage = null) }
        viewModelScope.launch {
            matchRepository.saveMatchSnapshot(
                sessionController.toSavedMatch(snap, current.moves, isPaused = paused)
            )
        }
        if (!paused && snap.isAiTurn) {
            maybeScheduleAiTurn()
        }
    }

    private fun restartMatch() {
        cancelAiTurn()
        val current = _uiState.value
        val oldSnap = current.snapshot ?: return
        val newMatchId = "${oldSnap.gameId.stableKey.lowercase()}_${UUID.randomUUID()}"
        val freshSnap = sessionController.initializeSession(
            gameId = oldSnap.gameId,
            matchId = newMatchId,
            rulesetId = oldSnap.ruleset.rulesetId,
            matchConfig = oldSnap.matchConfig
        )
        _uiState.update {
            it.copy(
                snapshot = freshSnap,
                moves = emptyList(),
                isPaused = false,
                showRestartConfirm = false,
                aiThinkingState = AIThinkingState.Idle,
                feedbackMessage = null
            )
        }
        viewModelScope.launch {
            if (!oldSnap.isCompleted) {
                matchRepository.deleteMatch(oldSnap.matchId)
            }
            matchRepository.saveMatchSnapshot(
                sessionController.toSavedMatch(freshSnap, emptyList(), isPaused = false)
            )
        }
        if (freshSnap.isAiTurn) {
            maybeScheduleAiTurn()
        }
    }

    fun saveAndExit(onExitReady: () -> Unit) {
        cancelAiTurn()
        val current = _uiState.value
        val snap = current.snapshot
        if (snap == null) {
            onExitReady()
            return
        }
        viewModelScope.launch {
            if (!snap.isCompleted) {
                matchRepository.saveMatchSnapshot(
                    sessionController.toSavedMatch(snap, current.moves, isPaused = true)
                )
            }
            _uiState.update { it.copy(showExitConfirm = false) }
            onExitReady()
        }
    }

    private fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch {
            playerRepository.updateSoundEnabled(next)
        }
    }
}
