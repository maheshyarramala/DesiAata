package com.example.feature.tutorial

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.DesiPrimaryButton
import com.example.core.designsystem.components.DesiSecondaryButton
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.model.GameId
import com.example.domain.game.games.alquerque.AlquerqueBoard
import com.example.domain.game.games.navakankari.NavakankariBoard
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.tutorial.TutorialAction
import com.example.domain.tutorial.TutorialPreviewPiece
import kotlin.math.hypot

@Composable
fun InteractiveTutorialRouteScreen(
    onBackClick: () -> Unit,
    onStartPlaying: (GameId) -> Unit,
    viewModel: TutorialViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    InteractiveTutorialScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onNodeTapped = viewModel::onNodeTapped,
        onRollAction = viewModel::onRollActionTapped,
        onNext = viewModel::onNextStep,
        onPrevious = viewModel::onPreviousStep,
        onRestart = viewModel::onRestartTutorial,
        onStartPlaying = { onStartPlaying(uiState.tutorial.gameId) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveTutorialScreen(
    uiState: TutorialUiState,
    onBackClick: () -> Unit,
    onNodeTapped: (String) -> Unit,
    onRollAction: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRestart: () -> Unit,
    onStartPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    val progress = if (uiState.isCompleted) {
        1f
    } else {
        (uiState.currentStepIndex + 1).toFloat() / uiState.totalSteps.toFloat().coerceAtLeast(1f)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.tutorial.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.tutorial.estimatedMinutes} min • Guided Practice (Unranked)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("tutorial_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Exit tutorial"
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text("Skip")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .verticalScroll(rememberScrollState())
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.extraSmall),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            if (uiState.isCompleted) {
                TutorialCompletionCard(
                    gameTitle = uiState.tutorial.title,
                    rulesetSummary = uiState.tutorial.rulesetSummary,
                    onRestart = onRestart,
                    onStartPlaying = onStartPlaying
                )
            } else {
                val step = uiState.currentStep
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "Step ${uiState.currentStepIndex + 1} of ${uiState.totalSteps}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = Icons.Rounded.School
                    )
                    TextButton(
                        onClick = onRestart,
                        modifier = Modifier.testTag("tutorial_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restart")
                    }
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tutorial_step_card"
                ) { animatedStep ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(spacing.md),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = animatedStep.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = animatedStep.instruction,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = animatedStep.ruleNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Real Interactive Board Preview Canvas
                TutorialInteractiveBoard(
                    gameId = uiState.tutorial.gameId,
                    highlightedNodeIds = step.highlightedNodeIds,
                    previewPieces = step.previewPieces,
                    onNodeTapped = onNodeTapped,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .testTag("tutorial_board_canvas")
                )

                val rollAction = step.requiredAction as? TutorialAction.RollAction
                if (rollAction != null) {
                    DesiPrimaryButton(
                        text = uiState.simulatedRollLabel ?: rollAction.buttonLabel,
                        icon = Icons.Rounded.Casino,
                        onClick = onRollAction,
                        animationsEnabled = uiState.animationsEnabled,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "tutorial_roll_button"
                    )
                }

                uiState.feedbackMessage?.let { msg ->
                    val bg = if (uiState.isFeedbackError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        extended.successContainer
                    }
                    val fg = if (uiState.isFeedbackError) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        extended.onSuccessContainer
                    }
                    Surface(
                        color = bg,
                        contentColor = fg,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tutorial_feedback_banner")
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    DesiSecondaryButton(
                        text = "Previous",
                        onClick = onPrevious,
                        enabled = uiState.currentStepIndex > 0,
                        animationsEnabled = uiState.animationsEnabled,
                        modifier = Modifier.weight(1f),
                        testTag = "tutorial_prev_button"
                    )
                    val isLast = uiState.currentStepIndex == uiState.totalSteps - 1
                    DesiPrimaryButton(
                        text = if (isLast) "Finish" else "Next",
                        icon = if (isLast) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = onNext,
                        enabled = uiState.canProceed,
                        animationsEnabled = uiState.animationsEnabled,
                        modifier = Modifier.weight(1f),
                        testTag = "tutorial_next_button"
                    )
                }

                // Helpful quick-confirm fallback for small screens when a TapNode step is shown
                val tapAction = step.requiredAction as? TutorialAction.TapNode
                if (tapAction != null && !uiState.stepActionCompleted) {
                    OutlinedButton(
                        onClick = { onNodeTapped(tapAction.expectedNodeId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tutorial_guided_tap_button")
                    ) {
                        Text("Tap Guided Node (${tapAction.expectedNodeId})")
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialCompletionCard(
    gameTitle: String,
    rulesetSummary: String,
    onRestart: () -> Unit,
    onStartPlaying: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tutorial_completion_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = extended.success,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = "Tutorial Complete!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "You mastered $gameTitle based on $rulesetSummary. Ready for a real offline match?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Tutorial practice does not affect competitive wins or leaderboard rank.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onStartPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tutorial_start_playing_button")
            ) {
                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Play Now (Offline)")
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Replay Tutorial")
            }
        }
    }
}

private data class CanvasNodePoint(
    val id: String,
    val nx: Float,
    val ny: Float
)

@Composable
private fun TutorialInteractiveBoard(
    gameId: GameId,
    highlightedNodeIds: Set<String>,
    previewPieces: List<TutorialPreviewPiece>,
    onNodeTapped: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val boardBrush = Brush.linearGradient(listOf(extended.boardWoodLight, extended.boardWoodDark))
    val inlay = extended.boardInlayLine
    val gold = extended.goldAccent
    val terracotta = extended.terracottaAccent
    val ivory = Color(0xFFF6F0E4)

    val (nodes, edges) = when (gameId) {
        GameId.PULI_MEKA -> {
            val topo = PuliMekaStandardBoard.topology
            topo.nodes.map { CanvasNodePoint(it.id, it.normalizedX, it.normalizedY) } to
                topo.edges.map { it.fromNodeId to it.toNodeId }
        }
        GameId.NAVAKANKARI -> {
            NavakankariBoard.nodes.map { CanvasNodePoint(it.id, it.normalizedX, it.normalizedY) } to
                NavakankariBoard.edges
        }
        GameId.ALQUERQUE -> {
            AlquerqueBoard.nodes.map { CanvasNodePoint(it.id, it.normalizedX, it.normalizedY) } to
                AlquerqueBoard.edges
        }
        else -> {
            val pts = mutableListOf<CanvasNodePoint>()
            val edg = mutableListOf<Pair<String, String>>()
            for (r in 0..4) {
                for (c in 0..4) {
                    pts += CanvasNodePoint("$c,$r", 0.12f + c * 0.19f, 0.12f + r * 0.19f)
                    if (c < 4) edg += "$c,$r" to "${c + 1},$r"
                    if (r < 4) edg += "$c,$r" to "$c,${r + 1}"
                }
            }
            pts to edg
        }
    }
    val nodeMap = nodes.associateBy { it.id }

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(boardBrush)
            .border(1.5.dp, inlay.copy(alpha = 0.55f), MaterialTheme.shapes.large)
            .padding(14.dp)
            .semantics { contentDescription = "Interactive tutorial board for $gameId" }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(nodes) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val nearest = nodes.minByOrNull { pt ->
                            hypot(offset.x - pt.nx * w, offset.y - pt.ny * h)
                        }
                        if (nearest != null) {
                            val dist = hypot(offset.x - nearest.nx * w, offset.y - nearest.ny * h)
                            if (dist <= 48.dp.toPx()) {
                                onNodeTapped(nearest.id)
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val stroke = 2.dp.toPx()

            edges.forEach { (a, b) ->
                val pa = nodeMap[a] ?: return@forEach
                val pb = nodeMap[b] ?: return@forEach
                drawLine(
                    color = inlay.copy(alpha = 0.72f),
                    start = Offset(pa.nx * w, pa.ny * h),
                    end = Offset(pb.nx * w, pb.ny * h),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }

            nodes.forEach { pt ->
                val center = Offset(pt.nx * w, pt.ny * h)
                val isHighlight = pt.id in highlightedNodeIds
                if (isHighlight) {
                    drawCircle(
                        color = gold.copy(alpha = 0.28f),
                        radius = 22.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = gold,
                        radius = 16.dp.toPx(),
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
                drawCircle(
                    color = if (isHighlight) gold else inlay.copy(alpha = 0.9f),
                    radius = if (isHighlight) 7.dp.toPx() else 4.5.dp.toPx(),
                    center = center
                )
            }

            previewPieces.forEach { piece ->
                val pt = nodeMap[piece.nodeId] ?: return@forEach
                val center = Offset(pt.nx * w, pt.ny * h)
                val pieceColor = if (piece.isPrimary) ivory else terracotta
                val borderColor = if (piece.isHighlighted) gold else Color(0xFF101827)
                drawCircle(
                    color = Color(0x66000000),
                    radius = 15.dp.toPx(),
                    center = center + Offset(0f, 3.dp.toPx())
                )
                drawCircle(
                    color = pieceColor,
                    radius = 14.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = borderColor,
                    radius = 14.dp.toPx(),
                    center = center,
                    style = Stroke(width = if (piece.isHighlighted) 3.dp.toPx() else 2.dp.toPx())
                )
                drawCircle(
                    color = borderColor.copy(alpha = 0.7f),
                    radius = 4.dp.toPx(),
                    center = center
                )
            }
        }
    }
}
