package com.example.feature.pulimeka.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.animation.VictoryGoldShimmerOverlay
import com.example.core.animation.rememberVictoryEntranceProgress
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.withScriptFallback
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaWinner

@Composable
fun PuliMekaRulesDialog(
    ruleset: PuliMekaRuleset,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = ruleset.displayName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = ruleset.description, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "• Goats place 1 piece per turn until all ${ruleset.totalGoats} are placed.\n• Tigers slide along adjacent edges or leap over a goat onto an empty landing node to capture.\n• Tigers win at ${ruleset.captureThreshold} captures. Goats win by blocking all 3 Tigers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("play_rules_close_button")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
fun PuliMekaRestartConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restart Match?") },
        text = {
            Text("This will start a fresh board with 3 Tigers and 15 Goats using the current ruleset and player names.")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_restart_button")
            ) {
                Text("Restart")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PuliMekaExitConfirmDialog(
    isCompleted: Boolean,
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isCompleted) "Leave Match?" else "Pause & Exit Match?") },
        text = {
            Text(
                if (isCompleted) {
                    "Return to the game overview screen."
                } else {
                    "Your current board state and move history are saved locally. You can resume anytime from Home or Puli Meka."
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmExit,
                modifier = Modifier.testTag("confirm_exit_button")
            ) {
                Text(if (isCompleted) "Leave" else "Save & Exit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep Playing")
            }
        }
    )
}

@Composable
fun PuliMekaVictoryDialog(
    state: PuliMekaGameState,
    assignment: PuliMekaPlayerAssignment,
    onOpenReplay: (String) -> Unit,
    onPlayAgain: () -> Unit,
    onExitToGames: () -> Unit
) {
    val winner = state.winner
    val headline = when (winner) {
        is PuliMekaWinner.PlayerVictory -> "${assignment.nameFor(winner.winner)} (${winner.winner.displayName}) Wins!"
        is PuliMekaWinner.Draw -> "Match Drawn"
        null -> "Match Complete"
    }
    val reason = when (winner) {
        is PuliMekaWinner.PlayerVictory -> winner.reason
        is PuliMekaWinner.Draw -> winner.reason
        null -> ""
    }
    val icon = if (winner is PuliMekaWinner.Draw) Icons.Rounded.Handshake else Icons.Rounded.EmojiEvents
    val entrance = rememberVictoryEntranceProgress(state.matchId)

    AlertDialog(
        onDismissRequest = {},
        modifier = Modifier.graphicsLayer {
            val scale = 0.94f + 0.06f * entrance
            scaleX = scale
            scaleY = scale
            alpha = entrance
        },
        icon = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                contentAlignment = Alignment.Center
            ) {
                if (winner is PuliMekaWinner.PlayerVictory) {
                    VictoryGoldShimmerOverlay(
                        triggerKey = state.matchId,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        title = {
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.withScriptFallback(headline),
                modifier = Modifier.testTag("victory_dialog_title")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = reason, style = MaterialTheme.typography.bodyMedium)
                if (assignment.isAiMatch) {
                    val difficultyLabel = assignment.aiDifficulty?.displayName ?: "AI"
                    val vsLabel = "${assignment.nameFor(assignment.humanRole)} (${assignment.humanRole.displayName}) vs AI ($difficultyLabel)"
                    Text(
                        text = vsLabel,
                        style = MaterialTheme.typography.labelLarge.withScriptFallback(vsLabel),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Moves: ${state.moveCount}", style = DesiAataThemeTokens.typography.counterSmall)
                    Text("Captured: ${state.capturedGoatCount}", style = DesiAataThemeTokens.typography.counterSmall)
                }
                if (assignment.isPracticeMode) {
                    Text(
                        text = "Practice Mode match — saved for replay without altering competitive records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { onOpenReplay(state.matchId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("victory_replay_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Replay, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Review Moves (Replay)")
                    }
                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("victory_play_again_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.RestartAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Again")
                    }
                    OutlinedButton(
                        onClick = onExitToGames,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("victory_exit_button")
                    ) {
                        Text("Back to Overview")
                    }
                }
            }
        },
        confirmButton = {}
    )
}
