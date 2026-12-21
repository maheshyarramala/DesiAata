package com.example.feature.traditional.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.animation.VictoryGoldShimmerOverlay
import com.example.core.animation.rememberVictoryEntranceProgress
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.withScriptFallback
import com.example.domain.game.TraditionalMoveRecord
import com.example.feature.traditional.TraditionalSessionSnapshot

@Composable
fun TraditionalRulesDialog(
    gameDisplayName: String,
    snapshot: TraditionalSessionSnapshot,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "$gameDisplayName • ${snapshot.ruleset.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = snapshot.ruleset.description, style = MaterialTheme.typography.bodyMedium)
                snapshot.ruleset.ruleHighlights.forEachIndexed { idx, bullet ->
                    Text(
                        text = "${idx + 1}. $bullet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
fun TraditionalMoveHistoryDialog(
    moves: List<TraditionalMoveRecord>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Move History (${moves.size})") },
        text = {
            if (moves.isEmpty()) {
                Text(
                    text = "No moves or rolls have been recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .testTag("play_history_dialog"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(moves.asReversed(), key = { it.moveNumber }) { move ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${move.moveNumber} • ${move.actionSummary}",
                                    style = DesiAataThemeTokens.typography.moveLogEntry,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(
                                    text = move.playerName,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun TraditionalRestartConfirmDialog(
    gameDisplayName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restart $gameDisplayName?") },
        text = {
            Text("This will reset the board and start a fresh match using the current ruleset and players.")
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
fun TraditionalExitConfirmDialog(
    isCompleted: Boolean,
    gameDisplayName: String,
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isCompleted) "Leave Match?" else "Pause & Exit Match?") },
        text = {
            Text(
                if (isCompleted) {
                    "Return to the $gameDisplayName overview screen."
                } else {
                    "Your current board state and move history are saved locally. You can resume anytime from Home or $gameDisplayName."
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
fun TraditionalVictoryDialog(
    snapshot: TraditionalSessionSnapshot,
    onOpenReplay: (gameIdKey: String, matchId: String) -> Unit,
    onPlayAgain: () -> Unit,
    onExitToOverview: () -> Unit
) {
    val winnerName = snapshot.winnerName
    val headline = if (winnerName != null) {
        "$winnerName Wins!"
    } else {
        "Match Drawn"
    }
    val reason = snapshot.endReason ?: "Match completed."
    val icon = if (winnerName == null) Icons.Rounded.Handshake else Icons.Rounded.EmojiEvents
    val entrance = rememberVictoryEntranceProgress(snapshot.matchId)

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
                if (winnerName != null) {
                    VictoryGoldShimmerOverlay(
                        triggerKey = snapshot.matchId,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Actions: ${snapshot.moveCount}", style = DesiAataThemeTokens.typography.counterSmall)
                    Text("Captures: ${snapshot.captureCount}", style = DesiAataThemeTokens.typography.counterSmall)
                }
                if (snapshot.matchConfig.isPracticeMode) {
                    Text(
                        text = "Practice Mode match — saved for replay without altering competitive records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { onOpenReplay(snapshot.gameId.stableKey, snapshot.matchId) },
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
                        onClick = onExitToOverview,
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
