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
import com.example.domain.game.games.chowkabara.ChowkaBaraBoard
import com.example.domain.game.games.chowkabara.ChowkaBaraGameState
import com.example.domain.game.games.chowkabara.ChowkaBaraRuleset
import com.example.domain.game.games.chowkabara.GridCell

@Composable
fun ChowkaBaraBoardCanvas(
    state: ChowkaBaraGameState,
    ruleset: ChowkaBaraRuleset,
    legalTokenIndices: Set<Int>,
    interactive: Boolean,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val pulse by rememberInfiniteTransition(label = "cb_pulse").animateFloat(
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
                .testTag("board_canvas_CHOWKA_BARA")
                .semantics {
                    contentDescription = "Chowka Bara 5 by 5 spiral board with 5 safe crossed squares"
                }
                .pointerInput(state, legalTokenIndices, interactive) {
                    if (!interactive || legalTokenIndices.isEmpty()) return@pointerInput
                    detectTapGestures { tap ->
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.04f
                        val cellSize = (minSide - pad * 2f) / 5f
                        val col = ((tap.x - pad) / cellSize).toInt().coerceIn(0, 4)
                        val row = ((tap.y - pad) / cellSize).toInt().coerceIn(0, 4)
                        val tappedCell = GridCell(row, col)
                        val activeTokens = state.tokenSteps[activeSeat].orEmpty()
                        val matchingToken = legalTokenIndices.firstOrNull { idx ->
                            val step = activeTokens.getOrNull(idx) ?: return@firstOrNull false
                            if (step in 0 until ChowkaBaraBoard.FINISH_STEP) {
                                ChowkaBaraBoard.getCellAtStep(activeSeat, totalPlayers, step) == tappedCell
                            } else false
                        }
                        if (matchingToken != null) {
                            onTokenTapped(matchingToken)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.04f
            val span = minSide - pad * 2f
            val cellSize = span / 5f

            drawRect(extended.boardWoodDark)

            // 5x5 wooden/ivory cells & crossed Charkoni safe sanctuaries
            for (r in 0..4) {
                for (c in 0..4) {
                    val cell = GridCell(r, c)
                    val tl = Offset(pad + c * cellSize, pad + r * cellSize)
                    val isCenter = r == 2 && c == 2
                    val isSafe = cell in ChowkaBaraBoard.safeCells
                    val isInnerRing = r in 1..3 && c in 1..3 && !isCenter
                    val cellBg = when {
                        isCenter -> Color(0xFFD6A84B).copy(alpha = 0.85f)
                        isSafe -> Color(0xFFEBD9B4)
                        isInnerRing -> Color(0xFFF6ECD7)
                        else -> Color(0xFFEEE0C3)
                    }
                    drawRect(cellBg, topLeft = tl, size = Size(cellSize, cellSize))
                    drawRect(Color(0xFF5D3D1A).copy(alpha = 0.55f), topLeft = tl, size = Size(cellSize, cellSize), style = Stroke(1.4.dp.toPx()))

                    if (isSafe) {
                        val inset = cellSize * 0.14f
                        drawLine(
                            Color(0xFF8C3B19).copy(alpha = 0.72f),
                            Offset(tl.x + inset, tl.y + inset),
                            Offset(tl.x + cellSize - inset, tl.y + cellSize - inset),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            Color(0xFF8C3B19).copy(alpha = 0.72f),
                            Offset(tl.x + cellSize - inset, tl.y + inset),
                            Offset(tl.x + inset, tl.y + cellSize - inset),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Inner ring brass border
            drawRect(
                color = Color(0xFF7D5A14),
                topLeft = Offset(pad + cellSize, pad + cellSize),
                size = Size(cellSize * 3f, cellSize * 3f),
                style = Stroke(2.4.dp.toPx())
            )

            // Draw target destination highlights for legal moves
            val pending = state.pendingRollValue
            if (pending != null && legalTokenIndices.isNotEmpty()) {
                val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                legalTokenIndices.forEach { idx ->
                    val s = activeSteps.getOrNull(idx) ?: return@forEach
                    val targetStep = (if (s < 0) 0 else s + pending).coerceAtMost(ChowkaBaraBoard.FINISH_STEP)
                    val destCell = ChowkaBaraBoard.getCellAtStep(activeSeat, totalPlayers, targetStep)
                    val center = Offset(pad + (destCell.col + 0.5f) * cellSize, pad + (destCell.row + 0.5f) * cellSize)
                    drawCircle(extended.success.copy(alpha = 0.25f), radius = cellSize * 0.36f, center = center)
                    drawCircle(extended.success, radius = cellSize * 0.36f, center = center, style = Stroke(2.dp.toPx()))
                }
            }

            // Group all active tokens per GridCell so stacked tokens render cleanly side-by-side
            data class PlacedToken(val seat: Int, val tokenIndex: Int, val cell: GridCell)
            val placed = mutableListOf<PlacedToken>()
            state.players.forEach { player ->
                val steps = state.tokenSteps[player.seatIndex].orEmpty()
                steps.forEachIndexed { tokenIdx, step ->
                    val cell = if (step >= 0) {
                        ChowkaBaraBoard.getCellAtStep(player.seatIndex, totalPlayers, step)
                    } else {
                        ChowkaBaraBoard.getHomeCellForSeat(player.seatIndex, totalPlayers)
                    }
                    placed += PlacedToken(player.seatIndex, tokenIdx, cell)
                }
            }

            val byCell = placed.groupBy { it.cell }
            byCell.forEach { (cell, list) ->
                val cellCenter = Offset(pad + (cell.col + 0.5f) * cellSize, pad + (cell.row + 0.5f) * cellSize)
                val r = if (list.size <= 1) cellSize * 0.26f else cellSize * 0.17f
                list.forEachIndexed { index, token ->
                    val offset = if (list.size == 1) Offset.Zero else {
                        val angleOffsetX = if (index % 2 == 0) -r * 0.95f else r * 0.95f
                        val angleOffsetY = if ((index / 2) % 2 == 0) -r * 0.85f else r * 0.85f
                        Offset(angleOffsetX, angleOffsetY)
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
