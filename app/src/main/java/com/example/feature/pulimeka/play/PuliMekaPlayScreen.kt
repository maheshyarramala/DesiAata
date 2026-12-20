package com.example.feature.pulimeka.play

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.designsystem.withScriptFallback
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaPhase
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.PuliMekaRuleset

@Composable
fun PuliMekaPlayRouteScreen(
    onExitToOverview: () -> Unit,
    onOpenReplay: (String) -> Unit,
    onCompletedExit: () -> Unit = onExitToOverview,
    viewModel: PuliMekaPlayViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = !uiState.isCompleted && !uiState.showExitConfirm) {
        if (uiState.confirmExitEnabled) {
            viewModel.onEvent(PuliMekaPlayEvent.ShowExitDialog(true))
        } else {
            viewModel.saveAndExit(onExitToOverview)
        }
    }

    PuliMekaPlayScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onConfirmExit = { viewModel.saveAndExit(onExitToOverview) },
        onOpenReplay = onOpenReplay,
        onDirectExitAfterComplete = onCompletedExit
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuliMekaPlayScreen(
    uiState: PuliMekaPlayUiState,
    onEvent: (PuliMekaPlayEvent) -> Unit,
    onConfirmExit: () -> Unit,
    onOpenReplay: (String) -> Unit,
    onDirectExitAfterComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val spacing = DesiAataThemeTokens.spacing

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Puli Meka",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleText = buildString {
                            if (uiState.assignment.isAiMatch) {
                                append("vs AI (${uiState.assignment.aiDifficulty?.displayName ?: "AI"})")
                            } else {
                                append(uiState.ruleset.displayName)
                            }
                            if (uiState.assignment.isPracticeMode) {
                                append(" • Practice")
                            }
                            uiState.competitiveLabel?.let { label ->
                                append(" • $label")
                            }
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            when {
                                uiState.isCompleted -> onDirectExitAfterComplete()
                                uiState.confirmExitEnabled -> onEvent(PuliMekaPlayEvent.ShowExitDialog(true))
                                else -> onConfirmExit()
                            }
                        },
                        modifier = Modifier.testTag("play_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onEvent(PuliMekaPlayEvent.ToggleSound) },
                        modifier = Modifier.testTag("play_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (uiState.soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = if (uiState.soundEnabled) "Mute sound" else "Enable sound"
                        )
                    }
                    IconButton(
                        onClick = { onEvent(PuliMekaPlayEvent.ShowRulesDialog(true)) },
                        modifier = Modifier.testTag("play_rules_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "View rules"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        val state = uiState.gameState
        if (uiState.isLoading || state == null) {
            LoadingStateView(
                message = "Setting up Puli Meka board…",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .padding(horizontal = spacing.md, vertical = spacing.sm)
        ) {
            val isLandscapeSplit = maxWidth >= 680.dp && maxWidth > maxHeight

            if (isLandscapeSplit) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        PuliMekaBoardCanvas(
                            topology = uiState.topology,
                            boardOccupancy = state.boardOccupancy,
                            selectedNodeId = uiState.selectedNodeId,
                            legalDestinations = uiState.legalDestinations,
                            captureDestinations = uiState.captureDestinations,
                            lastMove = state.lastMove,
                            interactive = !uiState.isPaused && !uiState.isCompleted && !uiState.isAiTurn && !uiState.isAiThinking,
                            onNodeTapped = { onEvent(PuliMekaPlayEvent.NodeTapped(it)) },
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        MatchHudHeader(
                            state = state,
                            ruleset = uiState.ruleset,
                            assignment = uiState.assignment,
                            selectedNodeId = uiState.selectedNodeId,
                            isAiTurn = uiState.isAiTurn
                        )
                        AiThinkingBanner(
                            visible = uiState.isAiThinking,
                            statusText = uiState.aiStatusText
                        )
                        FeedbackBanner(uiState.feedbackMessage)
                        Spacer(modifier = Modifier.weight(1f))
                        MatchControlBar(uiState = uiState, onEvent = onEvent)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MatchHudHeader(
                        state = state,
                        ruleset = uiState.ruleset,
                        assignment = uiState.assignment,
                        selectedNodeId = uiState.selectedNodeId,
                        isAiTurn = uiState.isAiTurn
                    )

                    AiThinkingBanner(
                        visible = uiState.isAiThinking,
                        statusText = uiState.aiStatusText
                    )

                    FeedbackBanner(uiState.feedbackMessage)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        PuliMekaBoardCanvas(
                            topology = uiState.topology,
                            boardOccupancy = state.boardOccupancy,
                            selectedNodeId = uiState.selectedNodeId,
                            legalDestinations = uiState.legalDestinations,
                            captureDestinations = uiState.captureDestinations,
                            lastMove = state.lastMove,
                            interactive = !uiState.isPaused && !uiState.isCompleted && !uiState.isAiTurn && !uiState.isAiThinking,
                            onNodeTapped = { onEvent(PuliMekaPlayEvent.NodeTapped(it)) }
                        )
                    }

                    MatchControlBar(uiState = uiState, onEvent = onEvent)
                }
            }

            if (uiState.isPaused) {
                PausedOverlay(
                    onResume = { onEvent(PuliMekaPlayEvent.ResumeMatch) },
                    onExit = {
                        if (uiState.confirmExitEnabled) {
                            onEvent(PuliMekaPlayEvent.ShowExitDialog(true))
                        } else {
                            onConfirmExit()
                        }
                    }
                )
            }
        }
    }

    if (uiState.showRulesDialog) {
        PuliMekaRulesDialog(
            ruleset = uiState.ruleset,
            onDismiss = { onEvent(PuliMekaPlayEvent.ShowRulesDialog(false)) }
        )
    }

    if (uiState.showRestartConfirm) {
        PuliMekaRestartConfirmDialog(
            onConfirm = { onEvent(PuliMekaPlayEvent.ConfirmRestartMatch) },
            onDismiss = { onEvent(PuliMekaPlayEvent.ShowRestartDialog(false)) }
        )
    }

    if (uiState.showExitConfirm) {
        PuliMekaExitConfirmDialog(
            isCompleted = uiState.isCompleted,
            onConfirmExit = onConfirmExit,
            onDismiss = { onEvent(PuliMekaPlayEvent.ShowExitDialog(false)) }
        )
    }

    if (uiState.isCompleted && uiState.gameState != null) {
        PuliMekaVictoryDialog(
            state = uiState.gameState,
            assignment = uiState.assignment,
            onOpenReplay = onOpenReplay,
            onPlayAgain = { onEvent(PuliMekaPlayEvent.ConfirmRestartMatch) },
            onExitToGames = onDirectExitAfterComplete
        )
    }
}

@Composable
private fun MatchHudHeader(
    state: PuliMekaGameState,
    ruleset: PuliMekaRuleset,
    assignment: PuliMekaPlayerAssignment,
    selectedNodeId: String?,
    isAiTurn: Boolean
) {
    val activePlayerName = assignment.nameFor(state.currentPlayer)
    val phaseText = when (state.phase) {
        PuliMekaPhase.GOAT_PLACEMENT -> "Goat Placement"
        PuliMekaPhase.MOVEMENT -> "Movement"
        PuliMekaPhase.COMPLETED -> "Completed"
        PuliMekaPhase.INITIALIZATION -> "Ready"
    }
    val actionHint = when {
        state.phase == PuliMekaPhase.COMPLETED -> "Match complete"
        isAiTurn -> "Waiting for $activePlayerName move…"
        state.phase == PuliMekaPhase.GOAT_PLACEMENT && state.currentPlayer == PuliMekaPlayer.GOAT ->
            "Tap any empty intersection to place a Goat"
        selectedNodeId != null -> "Tap a highlighted target node to move or capture"
        state.currentPlayer == PuliMekaPlayer.TIGER -> "Select a Tiger to move or leap over a Goat"
        else -> "Select a Goat to slide to an adjacent intersection"
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("play_hud_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val turnText = "$activePlayerName (${state.currentPlayer.displayName})"
                    Text(
                        text = turnText,
                        style = DesiAataThemeTokens.typography.turnIndicator.withScriptFallback(turnText),
                        color = if (state.currentPlayer == PuliMekaPlayer.TIGER) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("play_turn_indicator")
                    )
                    Text(
                        text = actionHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = phaseText,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("play_phase_pill")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HudCounterTile(
                    label = "To Place",
                    value = state.remainingGoatsToPlace.toString(),
                    tag = "hud_remaining_goats"
                )
                HudCounterTile(
                    label = "Captured",
                    value = "${state.capturedGoatCount}/${ruleset.captureThreshold}",
                    tag = "hud_captured_goats"
                )
                HudCounterTile(
                    label = "On Board",
                    value = state.goatPositions.size.toString(),
                    tag = "hud_goats_on_board"
                )
                HudCounterTile(
                    label = "Moves",
                    value = state.moveCount.toString(),
                    tag = "hud_move_count"
                )
            }
        }
    }
}

@Composable
private fun HudCounterTile(label: String, value: String, tag: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag(tag)
    ) {
        Text(
            text = value,
            style = DesiAataThemeTokens.typography.counterMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AiThinkingBanner(
    visible: Boolean,
    statusText: String?
) {
    AnimatedVisibility(visible = visible && statusText != null) {
        if (statusText != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.small
                    )
                    .testTag("play_ai_thinking_indicator"),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedbackBanner(message: String?) {
    AnimatedVisibility(visible = message != null) {
        if (message != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small
                    )
                    .testTag("play_feedback_banner"),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MatchControlBar(
    uiState: PuliMekaPlayUiState,
    onEvent: (PuliMekaPlayEvent) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("play_control_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(
            onClick = { onEvent(PuliMekaPlayEvent.UndoLastMove) },
            enabled = uiState.canUndo,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("play_undo_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (uiState.assignment.isPracticeMode) "Undo" else "Locked",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        FilledTonalButton(
            onClick = {
                onEvent(
                    if (uiState.isPaused) PuliMekaPlayEvent.ResumeMatch else PuliMekaPlayEvent.PauseMatch
                )
            },
            enabled = !uiState.isCompleted,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("play_pause_button")
        ) {
            Icon(
                imageVector = if (uiState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = if (uiState.isPaused) "Resume" else "Pause", maxLines = 1)
        }

        FilledTonalButton(
            onClick = {
                if (uiState.confirmRestartEnabled) {
                    onEvent(PuliMekaPlayEvent.ShowRestartDialog(true))
                } else {
                    onEvent(PuliMekaPlayEvent.ConfirmRestartMatch)
                }
            },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("play_restart_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "Restart", maxLines = 1)
        }
    }
}

@Composable
private fun PausedOverlay(
    onResume: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.84f))
            .testTag("play_paused_overlay"),
        contentAlignment = Alignment.Center
    ) {
        OutlinedCard(
            modifier = Modifier
                .fillMaxWidth(0.86f),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Match Paused",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Your board position is saved locally in DesiAata.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("paused_resume_button")
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Resume Match")
                }
                FilledTonalButton(
                    onClick = onExit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("paused_exit_button")
                ) {
                    Text("Save & Exit")
                }
            }
        }
    }
}
