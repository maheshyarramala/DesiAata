package com.example.feature.traditional.boards

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.domain.game.games.ashtachamma.AshtaCell
import com.example.domain.game.games.ashtachamma.AshtaChammaBoardCatalog
import com.example.domain.game.games.ashtachamma.AshtaChammaGameState
import com.example.domain.game.games.ashtachamma.AshtaChammaRuleset

@Composable
fun AshtaChammaBoardCanvas(
    state: AshtaChammaGameState,
    ruleset: AshtaChammaRuleset,
    legalTokenIndices: Set<Int>,
    interactive: Boolean,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val board = remember(ruleset.boardDimension) {
        AshtaChammaBoardCatalog.forDimension(ruleset.boardDimension)
    }
    val dim = board.dimension
    val pulse by rememberInfiniteTransition(label = "ac_pulse").animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse"
    )

    val totalPlayers = state.players.size
    val activeSeat = state.activeSeatIndex

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.large)
            .border(2.dp, extended.boardInlayLine.copy(alpha = 0.7f), MaterialTheme.shapes.large)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_ASHTA_CHAMMA")
                .semantics {
                    contentDescription = "Ashta Chamma ${dim} by ${dim} courtyard board"
                }
                .pointerInput(state, legalTokenIndices, interactive, dim) {
                    if (!interactive || legalTokenIndices.isEmpty()) return@pointerInput
                    detectTapGestures { tap ->
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.04f
                        val cellSize = (minSide - pad * 2f) / dim.toFloat()
                        val col = ((tap.x - pad) / cellSize).toInt().coerceIn(0, dim - 1)
                        val row = ((tap.y - pad) / cellSize).toInt().coerceIn(0, dim - 1)
                        val tapped = AshtaCell(row, col)
                        val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                        val matching = legalTokenIndices.firstOrNull { idx ->
                            val s = activeSteps.getOrNull(idx) ?: return@firstOrNull false
                            if (s in 0 until board.finishStep) {
                                board.getCellAtStep(activeSeat, totalPlayers, s) == tapped
                            } else false
                        }
                        if (matching != null) {
                            onTokenTapped(matching)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.04f
            val span = minSide - pad * 2f
            val cellSize = span / dim.toFloat()
            val mid = dim / 2

            drawRect(Color(0xFF2B1C14))

            for (r in 0 until dim) {
                for (c in 0 until dim) {
                    val cell = AshtaCell(r, c)
                    val tl = Offset(pad + c * cellSize, pad + r * cellSize)
                    val isCenter = r == mid && c == mid
                    val isSafe = cell in board.safeCells
                    val bg = when {
                        isCenter -> Color(0xFFD6A84B)
                        isSafe -> Color(0xFFE7D3AF)
                        (r == 0 || r == dim - 1 || c == 0 || c == dim - 1) -> Color(0xFFF6ECD7)
                        else -> Color(0xFFEFE1C6)
                    }
                    drawRect(bg, topLeft = tl, size = Size(cellSize, cellSize))
                    drawRect(Color(0xFF6B280D).copy(alpha = 0.45f), topLeft = tl, size = Size(cellSize, cellSize), style = Stroke(1.2.dp.toPx()))

                    if (isSafe) {
                        val inset = cellSize * 0.16f
                        drawLine(
                            Color(0xFF8C3B19).copy(alpha = 0.78f),
                            Offset(tl.x + inset, tl.y + inset),
                            Offset(tl.x + cellSize - inset, tl.y + cellSize - inset),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            Color(0xFF8C3B19).copy(alpha = 0.78f),
                            Offset(tl.x + cellSize - inset, tl.y + inset),
                            Offset(tl.x + inset, tl.y + cellSize - inset),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Highlight inner ring gate line
            drawRect(
                color = Color(0xFFB73D2A).copy(alpha = 0.75f),
                topLeft = Offset(pad + cellSize, pad + cellSize),
                size = Size(cellSize * (dim - 2), cellSize * (dim - 2)),
                style = Stroke(2.2.dp.toPx())
            )

            // Legal target squares for currently selected queued roll
            val selectedRoll = if (!state.isAwaitingThrow) state.pendingRollQueue.getOrNull(state.selectedRollIndex) else null
            if (selectedRoll != null && legalTokenIndices.isNotEmpty()) {
                val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                legalTokenIndices.forEach { idx ->
                    val cur = activeSteps.getOrNull(idx) ?: return@forEach
                    val targetStep = (if (cur < 0) 0 else cur + selectedRoll).coerceAtMost(board.finishStep)
                    val destCell = board.getCellAtStep(activeSeat, totalPlayers, targetStep)
                    val center = Offset(pad + (destCell.col + 0.5f) * cellSize, pad + (destCell.row + 0.5f) * cellSize)
                    drawCircle(extended.success.copy(alpha = 0.25f), radius = cellSize * 0.34f, center = center)
                    drawCircle(extended.success, radius = cellSize * 0.34f, center = center, style = Stroke(2.dp.toPx()))
                }
            }

            data class Placed(val seat: Int, val tokenIndex: Int, val cell: AshtaCell)
            val placed = mutableListOf<Placed>()
            state.players.forEach { p ->
                state.tokenSteps[p.seatIndex].orEmpty().forEachIndexed { idx, step ->
                    if (step >= 0) {
                        placed += Placed(p.seatIndex, idx, board.getCellAtStep(p.seatIndex, totalPlayers, step))
                    }
                }
            }

            placed.groupBy { it.cell }.forEach { (cell, list) ->
                val cellCenter = Offset(pad + (cell.col + 0.5f) * cellSize, pad + (cell.row + 0.5f) * cellSize)
                val r = if (list.size <= 1) cellSize * 0.26f else cellSize * 0.16f
                list.forEachIndexed { index, token ->
                    val offset = if (list.size == 1) Offset.Zero else {
                        val ox = if (index % 2 == 0) -r * 0.95f else r * 0.95f
                        val oy = if ((index / 2) % 2 == 0) -r * 0.85f else r * 0.85f
                        Offset(ox, oy)
                    }
                    val center = cellCenter + offset
                    val player = state.players.firstOrNull { it.seatIndex == token.seat }
                    val fill = Color(player?.colorToken?.primaryHex ?: 0xFFD6A84B)
                    val dark = Color(player?.colorToken?.darkHex ?: 0xFF7D5A14)
                    val isMovable = token.seat == activeSeat && token.tokenIndex in legalTokenIndices

                    if (isMovable) {
                        drawCircle(extended.success.copy(alpha = 0.35f), radius = r * 1.48f * pulse, center = center)
                        drawCircle(extended.success, radius = r * 1.32f, center = center, style = Stroke(2.dp.toPx()))
                    }
                    drawCircle(Color.Black.copy(alpha = 0.36f), radius = r * 1.05f, center = center.copy(y = center.y + 2.dp.toPx()))
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.78f), fill, dark)),
                        radius = r,
                        center = center
                    )
                    drawCircle(Color(0xFF101827), radius = r, center = center, style = Stroke(1.3.dp.toPx()))
                }
            }
        }
    }
}
