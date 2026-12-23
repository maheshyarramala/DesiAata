package com.example.feature.traditional.boards

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.animation.LocalAnimationPreferences
import com.example.core.animation.tactilePressScale
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.domain.game.games.ashtachamma.AshtaChammaBoardCatalog
import com.example.domain.game.games.chowkabara.ChowkaBaraBoard
import com.example.domain.game.games.pachisi.PachisiBoard
import com.example.domain.game.games.pagade.PagadeBoard
import com.example.feature.traditional.TraditionalEngineStateHolder
import com.example.feature.traditional.TraditionalSessionSnapshot

@Composable
fun TraditionalBoardRenderer(
    snapshot: TraditionalSessionSnapshot,
    interactive: Boolean,
    onNodeTapped: (String) -> Unit,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    when (val holder = snapshot.holder) {
        is TraditionalEngineStateHolder.Navakankari -> NavakankariBoardCanvas(
            state = holder.state,
            selectedNodeId = snapshot.selectedNodeId,
            legalNodes = snapshot.highlightedLegalNodes,
            captureNodes = snapshot.highlightedCaptureNodes,
            interactive = interactive,
            onNodeTapped = onNodeTapped,
            modifier = modifier
        )

        is TraditionalEngineStateHolder.Alquerque -> AlquerqueBoardCanvas(
            state = holder.state,
            selectedNodeId = snapshot.selectedNodeId,
            legalNodes = snapshot.highlightedLegalNodes,
            captureNodes = snapshot.highlightedCaptureNodes,
            interactive = interactive,
            onNodeTapped = onNodeTapped,
            modifier = modifier
        )

        is TraditionalEngineStateHolder.SnakesAndLadders -> SnakesAndLaddersBoardCanvas(
            state = holder.state,
            ruleset = holder.ruleset,
            modifier = modifier
        )

        is TraditionalEngineStateHolder.ChowkaBara -> ChowkaBaraBoardCanvas(
            state = holder.state,
            ruleset = holder.ruleset,
            legalTokenIndices = snapshot.legalTokenIndices,
            interactive = interactive,
            onTokenTapped = onTokenTapped,
            modifier = modifier
        )

        is TraditionalEngineStateHolder.AshtaChamma -> AshtaChammaBoardCanvas(
            state = holder.state,
            ruleset = holder.ruleset,
            legalTokenIndices = snapshot.legalTokenIndices,
            interactive = interactive,
            onTokenTapped = onTokenTapped,
            modifier = modifier
        )

        is TraditionalEngineStateHolder.Pachisi -> PachisiBoardCanvas(
            state = holder.state,
            legalTokenIndices = snapshot.legalTokenIndices,
            interactive = interactive,
            onTokenTapped = onTokenTapped,
            modifier = modifier
        )

        is TraditionalEngineStateHolder.Pagade -> PagadeBoardCanvas(
            state = holder.state,
            legalTokenIndices = snapshot.legalTokenIndices,
            interactive = interactive,
            onTokenTapped = onTokenTapped,
            modifier = modifier
        )
    }
}

@Composable
fun ActivePawnsStrip(
    snapshot: TraditionalSessionSnapshot,
    interactive: Boolean,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSteps: List<Int>
    val finishStep: Int
    when (val h = snapshot.holder) {
        is TraditionalEngineStateHolder.ChowkaBara -> {
            activeSteps = h.state.tokenSteps[snapshot.activeSeatIndex].orEmpty()
            finishStep = ChowkaBaraBoard.FINISH_STEP
        }
        is TraditionalEngineStateHolder.AshtaChamma -> {
            activeSteps = h.state.tokenSteps[snapshot.activeSeatIndex].orEmpty()
            finishStep = AshtaChammaBoardCatalog.forDimension(h.ruleset.boardDimension).finishStep
        }
        is TraditionalEngineStateHolder.Pachisi -> {
            activeSteps = h.state.tokenSteps[snapshot.activeSeatIndex].orEmpty()
            finishStep = PachisiBoard.FINISH_STEP
        }
        is TraditionalEngineStateHolder.Pagade -> {
            activeSteps = h.state.tokenSteps[snapshot.activeSeatIndex].orEmpty()
            finishStep = PagadeBoard.FINISH_STEP
        }
        else -> return
    }

    if (activeSteps.isEmpty()) return
    val activeColor = Color(
        snapshot.matchConfig.players.firstOrNull { it.seatIndex == snapshot.activeSeatIndex }?.colorToken?.primaryHex
            ?: 0xFFD6A84B
    )
    val extended = DesiAataThemeTokens.colors
    val animPrefs = LocalAnimationPreferences.current
    val transitionDuration = if (animPrefs.enabled) animPrefs.durationMs(180) else 0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_pawns_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        activeSteps.forEachIndexed { idx, step ->
            val isLegal = interactive && idx in snapshot.legalTokenIndices
            val isHome = step >= finishStep
            val statusText = when {
                isHome -> "Home"
                step < 0 -> "Out"
                else -> "#$step"
            }
            val chipInteraction = remember { MutableInteractionSource() }
            val chipBgColor by animateColorAsState(
                targetValue = when {
                    isLegal -> extended.successContainer
                    isHome -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.surface
                },
                animationSpec = tween(transitionDuration),
                label = "pawn_chip_bg_$idx"
            )
            val chipBorderColor by animateColorAsState(
                targetValue = if (isLegal) extended.success else MaterialTheme.colorScheme.outlineVariant,
                animationSpec = tween(transitionDuration),
                label = "pawn_chip_border_$idx"
            )
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .tactilePressScale(chipInteraction)
                    .clip(MaterialTheme.shapes.small)
                    .semantics {
                        contentDescription = "Pawn ${idx + 1}, $statusText${if (isLegal) ", movable" else ""}"
                    }
                    .clickable(
                        enabled = isLegal,
                        interactionSource = chipInteraction,
                        indication = LocalIndication.current
                    ) { onTokenTapped(idx) }
                    .testTag("pawn_chip_$idx"),
                shape = MaterialTheme.shapes.small,
                color = chipBgColor,
                border = BorderStroke(
                    width = if (isLegal) 2.dp else 1.dp,
                    color = chipBorderColor
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(1.dp, Color(0xFF101827), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF101827),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isLegal) "▶ $statusText" else statusText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isLegal) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isLegal) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
