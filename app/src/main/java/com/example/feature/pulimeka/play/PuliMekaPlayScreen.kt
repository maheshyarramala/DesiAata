package com.example.feature.pulimeka.play

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.remember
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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.animation.AnimatedCounterText
import com.example.core.animation.LocalAnimationPreferences
import com.example.core.animation.boardEntranceSettle
import com.example.core.animation.invalidMoveShake
import com.example.core.animation.tactilePressScale
import com.example.core.animation.turnSwitchPulse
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
                                append("2P Local")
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
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.drawBehind {
                    drawLine(
                        color = Color(0xFFF3CC76).copy(alpha = 0.22f),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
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
                .padding(horizontal = 10.dp, vertical = spacing.xs)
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
                            .fillMaxHeight()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFF3CC76).copy(alpha = 0.13f),
                                            Color(0xFF9C6639).copy(alpha = 0.05f),
                                            Color.Transparent
                                        ),
                                        center = center,
                                        radius = size.minDimension * 0.64f
                                    ),
                                    radius = size.minDimension * 0.64f,
                                    center = center
                                )
                            }
                            .boardEntranceSettle(),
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

                    // Reserved compact slot keeps board locked in place without covering top nodes
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AiThinkingBanner(
                            visible = uiState.isAiThinking,
                            statusText = uiState.aiStatusText
                        )
                        if (!uiState.isAiThinking) {
                            FeedbackBanner(uiState.feedbackMessage)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFF3CC76).copy(alpha = 0.14f),
                                            Color(0xFF9C6639).copy(alpha = 0.05f),
                                            Color.Transparent
                                        ),
                                        center = center,
                                        radius = size.minDimension * 0.66f
                                    ),
                                    radius = size.minDimension * 0.66f,
                                    center = center
                                )
                            }
                            .boardEntranceSettle(),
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

            AnimatedVisibility(
                visible = uiState.isPaused,
                enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.94f),
                exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.96f)
            ) {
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
    val isTigerTurn = state.currentPlayer == PuliMekaPlayer.TIGER
    val isGoatTurn = state.currentPlayer == PuliMekaPlayer.GOAT
    val phaseText = when (state.phase) {
        PuliMekaPhase.GOAT_PLACEMENT -> "Goat Placement"
        PuliMekaPhase.MOVEMENT -> "Movement"
        PuliMekaPhase.COMPLETED -> "Completed"
        PuliMekaPhase.INITIALIZATION -> "Ready"
    }
    val actionHint = when {
        state.phase == PuliMekaPhase.COMPLETED -> "Done"
        isAiTurn -> "Thinking…"
        state.phase == PuliMekaPhase.GOAT_PLACEMENT && isGoatTurn -> "Place Goat"
        selectedNodeId != null -> "Choose Target"
        isTigerTurn -> "Move / Capture"
        else -> "Move Goat"
    }

    val prefs = LocalAnimationPreferences.current
    val animMs = prefs.durationMs(260)
    val tigerBorder by animateColorAsState(
        targetValue = if (isTigerTurn) Color(0xFFFF8F42) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(animMs),
        label = "tiger_turn_border"
    )
    val goatBorder by animateColorAsState(
        targetValue = if (isGoatTurn) Color(0xFFF3CC76) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(animMs),
        label = "goat_turn_border"
    )
    val tigerBg by animateColorAsState(
        targetValue = if (isTigerTurn) Color(0xFF4A2013) else Color(0xFF192233),
        animationSpec = tween(animMs),
        label = "tiger_turn_bg"
    )
    val goatBg by animateColorAsState(
        targetValue = if (isGoatTurn) Color(0xFF3E3018) else Color(0xFF192233),
        animationSpec = tween(animMs),
        label = "goat_turn_bg"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("play_hud_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Sleek VS battle bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tiger side
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tigerBg,
                modifier = Modifier
                    .weight(1f)
                    .turnSwitchPulse(if (isTigerTurn) state.currentPlayer else null)
                    .border(
                        width = if (isTigerTurn) 1.6.dp else 1.dp,
                        color = tigerBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("hud_captured_goats"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        val r = size.minDimension * 0.48f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color(0xFF6B180B), radius = r, center = Offset(c.x, c.y + 1.5f))
                        drawCircle(Color(0xFFE0522B), radius = r, center = c)
                        drawCircle(Color(0xFFF3CC76), radius = r * 0.58f, center = Offset(c.x, c.y - r * 0.08f))
                        drawCircle(Color(0xFF2B0E06), radius = r * 0.16f, center = Offset(c.x - r * 0.2f, c.y - r * 0.1f))
                        drawCircle(Color(0xFF2B0E06), radius = r * 0.16f, center = Offset(c.x + r * 0.2f, c.y - r * 0.1f))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AnimatedCounterText(
                            valueText = "${state.capturedGoatCount}/${ruleset.captureThreshold}",
                            style = DesiAataThemeTokens.typography.counterMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFD8A8),
                            maxLines = 1
                        )
                        Text(
                            text = "Captured",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE0B48C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Center VS / Phase / Moves badge
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                StatusPill(
                    text = phaseText,
                    containerColor = Color(0xFF2E261A),
                    contentColor = Color(0xFFF3CC76),
                    modifier = Modifier.testTag("play_phase_pill")
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF192233),
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(10.dp))
                        .testTag("hud_move_count")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        AnimatedCounterText(
                            valueText = state.moveCount.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "Moves",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Goat side
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = goatBg,
                modifier = Modifier
                    .weight(1f)
                    .turnSwitchPulse(if (isGoatTurn) state.currentPlayer else null)
                    .border(
                        width = if (isGoatTurn) 1.6.dp else 1.dp,
                        color = goatBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_remaining_goats"),
                        horizontalAlignment = Alignment.End
                    ) {
                        AnimatedCounterText(
                            valueText = state.remainingGoatsToPlace.toString(),
                            style = DesiAataThemeTokens.typography.counterMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFF4D6),
                            maxLines = 1
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Left",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD5C4A0),
                                maxLines = 1
                            )
                            AnimatedCounterText(
                                valueText = "• ${state.goatPositions.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFF3CC76),
                                maxLines = 1,
                                modifier = Modifier.testTag("hud_goats_on_board")
                            )
                        }
                    }
                    Canvas(modifier = Modifier.size(22.dp)) {
                        val r = size.minDimension * 0.48f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color(0xFF9E8762), radius = r, center = Offset(c.x, c.y + 1.5f))
                        drawCircle(Color(0xFFFDF5E3), radius = r, center = c)
                        drawCircle(Color(0xFFD4A448), radius = r * 0.42f, center = Offset(c.x, c.y - r * 0.1f))
                    }
                }
            }
        }

        // Single-line compact turn status strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val turnText = "$activePlayerName (${state.currentPlayer.displayName})"
            Text(
                text = turnText,
                style = DesiAataThemeTokens.typography.turnIndicator.withScriptFallback(turnText),
                color = if (isTigerTurn) Color(0xFFFF9A5A) else Color(0xFFF3CC76),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .testTag("play_turn_indicator")
            )
            Spacer(modifier = Modifier.width(8.dp))
            AnimatedContent(
                targetState = actionHint,
                transitionSpec = {
                    fadeIn(tween(prefs.durationMs(180))) togetherWith fadeOut(tween(prefs.durationMs(120)))
                },
                label = "puli_action_hint"
            ) { hint ->
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AiThinkingBanner(
    visible: Boolean,
    statusText: String?
) {
    val prefs = LocalAnimationPreferences.current
    val fadeMs = prefs.durationMs(180)
    AnimatedVisibility(
        visible = visible && statusText != null,
        enter = fadeIn(tween(fadeMs)),
        exit = fadeOut(tween(fadeMs))
    ) {
        if (statusText != null) {
            Surface(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraLarge)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.extraLarge
                    )
                    .testTag("play_ai_thinking_indicator"),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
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
    val prefs = LocalAnimationPreferences.current
    val fadeMs = prefs.durationMs(180)
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(fadeMs)),
        exit = fadeOut(tween(fadeMs))
    ) {
        if (message != null) {
            Surface(
                modifier = Modifier
                    .invalidMoveShake(message)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.extraLarge
                    )
                    .testTag("play_feedback_banner"),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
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
    val pillShape = RoundedCornerShape(24.dp)
    val buttonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = Color(0xFF3E2918),
        contentColor = Color(0xFFFBE9C8),
        disabledContainerColor = Color(0xFF231D1A).copy(alpha = 0.72f),
        disabledContentColor = Color(0xFF8C7E6A)
    )
    val borderBrush = Brush.verticalGradient(
        listOf(Color(0xFFF3CC76).copy(alpha = 0.45f), Color(0xFF7B5416).copy(alpha = 0.2f))
    )

    val undoInteraction = remember { MutableInteractionSource() }
    val pauseInteraction = remember { MutableInteractionSource() }
    val restartInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .testTag("play_control_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(
            onClick = { onEvent(PuliMekaPlayEvent.UndoLastMove) },
            enabled = uiState.canUndo,
            interactionSource = undoInteraction,
            shape = pillShape,
            colors = buttonColors,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .tactilePressScale(undoInteraction)
                .border(1.dp, borderBrush, pillShape)
                .testTag("play_undo_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Undo",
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
            interactionSource = pauseInteraction,
            shape = pillShape,
            colors = buttonColors,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .tactilePressScale(pauseInteraction)
                .border(1.dp, borderBrush, pillShape)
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
            interactionSource = restartInteraction,
            shape = pillShape,
            colors = buttonColors,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .tactilePressScale(restartInteraction)
                .border(1.dp, borderBrush, pillShape)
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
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
                    text = "Paused",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Progress saved locally.",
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
