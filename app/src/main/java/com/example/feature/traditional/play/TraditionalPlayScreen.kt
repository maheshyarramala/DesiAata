package com.example.feature.traditional.play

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.remember
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.History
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
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import com.example.feature.traditional.TraditionalSessionSnapshot
import com.example.feature.traditional.boards.ActivePawnsStrip
import com.example.feature.traditional.boards.TraditionalBoardRenderer
import com.example.feature.traditional.boards.TraditionalRollTray

@Composable
fun TraditionalPlayRouteScreen(
    onExitToOverview: () -> Unit,
    onOpenReplay: (gameIdKey: String, matchId: String) -> Unit,
    onCompletedExit: () -> Unit = onExitToOverview,
    viewModel: TraditionalPlayViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = !uiState.isCompleted && !uiState.showExitConfirm) {
        if (uiState.confirmExitEnabled) {
            viewModel.onEvent(TraditionalPlayEvent.ShowExitDialog(true))
        } else {
            viewModel.saveAndExit(onExitToOverview)
        }
    }

    TraditionalPlayScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onConfirmExit = { viewModel.saveAndExit(onExitToOverview) },
        onOpenReplay = onOpenReplay,
        onDirectExitAfterComplete = onCompletedExit
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TraditionalPlayScreen(
    uiState: TraditionalPlayUiState,
    onEvent: (TraditionalPlayEvent) -> Unit,
    onConfirmExit: () -> Unit,
    onOpenReplay: (gameIdKey: String, matchId: String) -> Unit,
    onDirectExitAfterComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val spacing = DesiAataThemeTokens.spacing
    val snap = uiState.snapshot

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.gameDisplayName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleText = buildString {
                            if (snap?.matchConfig?.matchMode == MatchMode.HUMAN_VS_AI) {
                                if (snap.gameId == GameId.SNAKES_AND_LADDERS) {
                                    append("vs Auto Bot")
                                } else {
                                    val diffLabel = AIDifficulty.fromStorageKey(snap.matchConfig.aiDifficulty)?.displayName ?: "AI"
                                    append("vs $diffLabel")
                                }
                            } else {
                                append("Local")
                            }
                            if (snap?.matchConfig?.isPracticeMode == true) {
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
                                uiState.confirmExitEnabled -> onEvent(TraditionalPlayEvent.ShowExitDialog(true))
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
                        onClick = { onEvent(TraditionalPlayEvent.ShowHistoryDialog(true)) },
                        modifier = Modifier.testTag("play_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Move history"
                        )
                    }
                    IconButton(
                        onClick = { onEvent(TraditionalPlayEvent.ToggleSound) },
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
                        onClick = { onEvent(TraditionalPlayEvent.ShowRulesDialog(true)) },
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
        if (uiState.isLoading || snap == null) {
            LoadingStateView(
                message = "Setting up ${uiState.gameDisplayName} board…",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        val interactive = !uiState.isPaused && !uiState.isCompleted && !uiState.isAiTurn && !uiState.isAiThinking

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
                        TraditionalBoardRenderer(
                            snapshot = snap,
                            interactive = interactive,
                            onNodeTapped = { onEvent(TraditionalPlayEvent.NodeTapped(it)) },
                            onTokenTapped = { onEvent(TraditionalPlayEvent.TokenTapped(it)) },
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
                        TurnHudCard(snapshot = snap)
                        TraditionalAiThinkingBanner(
                            visible = uiState.isAiThinking,
                            statusText = uiState.aiStatusText
                        )
                        TraditionalFeedbackBanner(message = uiState.feedbackMessage)
                        snap.rollTray?.let { spec ->
                            TraditionalRollTray(
                                spec = spec,
                                interactive = interactive,
                                onRollClick = { onEvent(TraditionalPlayEvent.RollPressed) },
                                onSelectQueuedRoll = { onEvent(TraditionalPlayEvent.SelectQueuedRoll(it)) },
                                onSelectPagadeMode = { idx, comb ->
                                    onEvent(TraditionalPlayEvent.SelectPagadeMode(idx, comb))
                                },
                                onPassTurn = { onEvent(TraditionalPlayEvent.PassTurnPressed) }
                            )
                        }
                        ActivePawnsStrip(
                            snapshot = snap,
                            interactive = interactive,
                            onTokenTapped = { onEvent(TraditionalPlayEvent.TokenTapped(it)) }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        TraditionalControlBar(uiState = uiState, onEvent = onEvent)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TurnHudCard(snapshot = snap)
                    // Reserved compact slot keeps board locked in place without covering top squares
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TraditionalAiThinkingBanner(
                            visible = uiState.isAiThinking,
                            statusText = uiState.aiStatusText
                        )
                        if (!uiState.isAiThinking) {
                            TraditionalFeedbackBanner(message = uiState.feedbackMessage)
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
                        TraditionalBoardRenderer(
                            snapshot = snap,
                            interactive = interactive,
                            onNodeTapped = { onEvent(TraditionalPlayEvent.NodeTapped(it)) },
                            onTokenTapped = { onEvent(TraditionalPlayEvent.TokenTapped(it)) }
                        )
                    }

                    ActivePawnsStrip(
                        snapshot = snap,
                        interactive = interactive,
                        onTokenTapped = { onEvent(TraditionalPlayEvent.TokenTapped(it)) }
                    )

                    snap.rollTray?.let { spec ->
                        TraditionalRollTray(
                            spec = spec,
                            interactive = interactive,
                            onRollClick = { onEvent(TraditionalPlayEvent.RollPressed) },
                            onSelectQueuedRoll = { onEvent(TraditionalPlayEvent.SelectQueuedRoll(it)) },
                            onSelectPagadeMode = { idx, comb ->
                                onEvent(TraditionalPlayEvent.SelectPagadeMode(idx, comb))
                            },
                            onPassTurn = { onEvent(TraditionalPlayEvent.PassTurnPressed) }
                        )
                    }

                    TraditionalControlBar(uiState = uiState, onEvent = onEvent)
                }
            }

            AnimatedVisibility(
                visible = uiState.isPaused,
                enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.94f),
                exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.96f)
            ) {
                TraditionalPausedOverlay(
                    onResume = { onEvent(TraditionalPlayEvent.ResumeMatch) },
                    onExit = {
                        if (uiState.confirmExitEnabled) {
                            onEvent(TraditionalPlayEvent.ShowExitDialog(true))
                        } else {
                            onConfirmExit()
                        }
                    }
                )
            }
        }
    }

    if (uiState.showRulesDialog && snap != null) {
        TraditionalRulesDialog(
            gameDisplayName = uiState.gameDisplayName,
            snapshot = snap,
            onDismiss = { onEvent(TraditionalPlayEvent.ShowRulesDialog(false)) }
        )
    }

    if (uiState.showHistoryDialog) {
        TraditionalMoveHistoryDialog(
            moves = uiState.moves,
            onDismiss = { onEvent(TraditionalPlayEvent.ShowHistoryDialog(false)) }
        )
    }

    if (uiState.showRestartConfirm) {
        TraditionalRestartConfirmDialog(
            gameDisplayName = uiState.gameDisplayName,
            onConfirm = { onEvent(TraditionalPlayEvent.ConfirmRestartMatch) },
            onDismiss = { onEvent(TraditionalPlayEvent.ShowRestartDialog(false)) }
        )
    }

    if (uiState.showExitConfirm) {
        TraditionalExitConfirmDialog(
            isCompleted = uiState.isCompleted,
            gameDisplayName = uiState.gameDisplayName,
            onConfirmExit = onConfirmExit,
            onDismiss = { onEvent(TraditionalPlayEvent.ShowExitDialog(false)) }
        )
    }

    if (uiState.isCompleted && snap != null) {
        TraditionalVictoryDialog(
            snapshot = snap,
            onOpenReplay = onOpenReplay,
            onPlayAgain = { onEvent(TraditionalPlayEvent.ConfirmRestartMatch) },
            onExitToOverview = onDirectExitAfterComplete
        )
    }
}

@Composable
private fun TurnHudCard(snapshot: TraditionalSessionSnapshot) {
    val prefs = LocalAnimationPreferences.current
    val activeConfig = snapshot.activePlayerConfig
    val activeColor = Color(activeConfig?.colorToken?.primaryHex ?: 0xFFF3CC76)
    val glowBorder by animateColorAsState(
        targetValue = activeColor.copy(alpha = 0.85f),
        animationSpec = tween(prefs.durationMs(260)),
        label = "traditional_turn_glow"
    )
    val cardShape = RoundedCornerShape(16.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .turnSwitchPulse(snapshot.activeSeatIndex)
            .border(width = 1.4.dp, color = glowBorder, shape = cardShape)
            .testTag("play_hud_card"),
        shape = cardShape,
        color = Color(0xFF192233)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(1.5.dp, Color(0xFFFFF4D6).copy(alpha = 0.85f), CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val teamTag = activeConfig?.teamIndex?.let { " • Team ${it + 1}" }.orEmpty()
                        val aiTag = if (activeConfig?.isAi == true) " [AI]" else ""
                        val turnTitle = "${snapshot.currentPlayerName}$teamTag$aiTag"
                        Text(
                            text = turnTitle,
                            style = DesiAataThemeTokens.typography.turnIndicator
                                .copy(fontWeight = FontWeight.Bold)
                                .withScriptFallback(turnTitle),
                            color = Color(0xFFFFF4D6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("play_turn_indicator")
                        )
                        AnimatedContent(
                            targetState = snapshot.turnHint,
                            transitionSpec = {
                                fadeIn(tween(prefs.durationMs(180))) togetherWith fadeOut(tween(prefs.durationMs(110)))
                            },
                            label = "traditional_turn_hint"
                        ) { hint ->
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC5B9A5),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    text = snapshot.currentPhaseLabel,
                    containerColor = Color(0xFF2E261A),
                    contentColor = Color(0xFFF3CC76),
                    modifier = Modifier.testTag("play_phase_pill")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                snapshot.hudMetrics.forEach { metric ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.05f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(metric.testTag)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            AnimatedCounterText(
                                valueText = metric.value,
                                style = DesiAataThemeTokens.typography.counterMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFFF4D6),
                                maxLines = 1
                            )
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB5A996),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TraditionalAiThinkingBanner(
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
private fun TraditionalFeedbackBanner(message: String?) {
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
private fun TraditionalControlBar(
    uiState: TraditionalPlayUiState,
    onEvent: (TraditionalPlayEvent) -> Unit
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
            onClick = { onEvent(TraditionalPlayEvent.UndoLastMove) },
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
                    if (uiState.isPaused) TraditionalPlayEvent.ResumeMatch else TraditionalPlayEvent.PauseMatch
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
                    onEvent(TraditionalPlayEvent.ShowRestartDialog(true))
                } else {
                    onEvent(TraditionalPlayEvent.ConfirmRestartMatch)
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
private fun TraditionalPausedOverlay(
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
            modifier = Modifier.fillMaxWidth(0.86f),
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
