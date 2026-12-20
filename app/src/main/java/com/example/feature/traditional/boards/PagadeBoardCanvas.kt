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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.domain.game.games.pagade.PagadeBoard
import com.example.domain.game.games.pagade.PagadeCell
import com.example.domain.game.games.pagade.PagadeGameState

@Composable
fun PagadeBoardCanvas(
    state: PagadeGameState,
    legalTokenIndices: Set<Int>,
    interactive: Boolean,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val pulse by rememberInfiniteTransition(label = "pagade_pulse").animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse"
    )

    val grid = PagadeBoard.GRID_SIZE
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
                .testTag("board_canvas_PAGADE")
                .semantics {
                    contentDescription = "Pagade Karnataka Chaupar cross board with 8 Katte flower castles"
                }
                .pointerInput(state, legalTokenIndices, interactive) {
                    if (!interactive || legalTokenIndices.isEmpty()) return@pointerInput
                    detectTapGestures { tap ->
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.025f
                        val cellSize = (minSide - pad * 2f) / grid.toFloat()
                        val col = ((tap.x - pad) / cellSize).toInt().coerceIn(0, grid - 1)
                        val row = ((tap.y - pad) / cellSize).toInt().coerceIn(0, grid - 1)
                        val tapped = PagadeCell(row, col)
                        val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                        val matching = legalTokenIndices.firstOrNull { idx ->
                            val s = activeSteps.getOrNull(idx) ?: return@firstOrNull false
                            if (s >= 0) {
                                PagadeBoard.getCellAtStep(activeSeat, totalPlayers, s) == tapped
                            } else false
                        }
                        if (matching != null) {
                            onTokenTapped(matching)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.025f
            val span = minSide - pad * 2f
            val cellSize = span / grid.toFloat()

            // Rich Karnataka sandalwood & burgundy Chaupar cloth
            drawRect(Color(0xFF311814))

            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    if (!PagadeBoard.isPlayableCrossCell(r, c)) continue
                    val cell = PagadeCell(r, c)
                    val tl = Offset(pad + c * cellSize, pad + r * cellSize)
                    val isMane = r in 8..10 && c in 8..10
                    val isFlower = cell in PagadeBoard.flowerSafeCells
                    val isHomeCol = (c == 9 && r in 1..7) || (c == 9 && r in 11..17) || (r == 9 && c in 1..7) || (r == 9 && c in 11..17)
                    val bg = when {
                        isMane -> Color(0xFFD6A84B)
                        isFlower -> Color(0xFFE7C271)
                        isHomeCol -> Color(0xFFEAD4AC)
                        (r + c) % 2 == 0 -> Color(0xFFF6ECD7)
                        else -> Color(0xFFEEDDC0)
                    }
                    drawRect(bg, topLeft = tl, size = Size(cellSize, cellSize))
                    drawRect(Color(0xFF6B280D).copy(alpha = 0.45f), topLeft = tl, size = Size(cellSize, cellSize), style = Stroke(0.8.dp.toPx()))

                    if (isFlower) {
                        val ctr = Offset(tl.x + cellSize * 0.5f, tl.y + cellSize * 0.5f)
                        drawCircle(Color(0xFFB73D2A), radius = cellSize * 0.24f, center = ctr, style = Stroke(1.3.dp.toPx()))
                        drawCircle(Color(0xFFB73D2A), radius = cellSize * 0.09f, center = ctr)
                    }
                }
            }

            drawRect(
                color = Color(0xFF7D5A14),
                topLeft = Offset(pad + 8 * cellSize, pad + 8 * cellSize),
                size = Size(cellSize * 3f, cellSize * 3f),
                style = Stroke(2.dp.toPx())
            )

            // Legal move targets
            val stepAmt = when {
                state.pendingDice.isEmpty() -> null
                state.useCombinedDice && state.pendingDice.size == 2 -> state.pendingDice.sum()
                else -> state.pendingDice.getOrNull(state.selectedDieIndex)
            }
            if (stepAmt != null && legalTokenIndices.isNotEmpty()) {
                val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                legalTokenIndices.forEach { idx ->
                    val s = activeSteps.getOrNull(idx) ?: return@forEach
                    val targetStep = (if (s < 0) 0 else s + stepAmt).coerceAtMost(PagadeBoard.FINISH_STEP)
                    val dest = PagadeBoard.getCellAtStep(activeSeat, totalPlayers, targetStep)
                    val ctr = Offset(pad + (dest.col + 0.5f) * cellSize, pad + (dest.row + 0.5f) * cellSize)
                    drawCircle(extended.success.copy(alpha = 0.35f), radius = cellSize * 0.48f, center = ctr)
                    drawCircle(extended.success, radius = cellSize * 0.48f, center = ctr, style = Stroke(1.8.dp.toPx()))
                }
            }

            data class Placed(val seat: Int, val tokenIndex: Int, val cell: PagadeCell)
            val placed = mutableListOf<Placed>()
            state.players.forEach { p ->
                state.tokenSteps[p.seatIndex].orEmpty().forEachIndexed { idx, step ->
                    if (step >= 0) {
                        placed += Placed(p.seatIndex, idx, PagadeBoard.getCellAtStep(p.seatIndex, totalPlayers, step))
                    }
                }
            }
            placed.groupBy { it.cell }.forEach { (cell, list) ->
                val cellCenter = Offset(pad + (cell.col + 0.5f) * cellSize, pad + (cell.row + 0.5f) * cellSize)
                // Draw Jodi shield ring if 2+ same-player tokens share a non-Mane cell
                val hasJodi = list.groupBy { it.seat }.any { it.value.size >= 2 } && !(cell.row in 8..10 && cell.col in 8..10)
                if (hasJodi) {
                    drawCircle(Color(0xFFF4C56A), radius = cellSize * 0.46f, center = cellCenter, style = Stroke(1.8.dp.toPx()))
                }

                val r = if (list.size <= 1) cellSize * 0.36f else cellSize * 0.24f
                list.forEachIndexed { index, token ->
                    val offset = if (list.size == 1) Offset.Zero else {
                        val ox = if (index % 2 == 0) -r * 0.85f else r * 0.85f
                        val oy = if ((index / 2) % 2 == 0) -r * 0.8f else r * 0.8f
                        Offset(ox, oy)
                    }
                    val center = cellCenter + offset
                    val player = state.players.firstOrNull { it.seatIndex == token.seat }
                    val fill = Color(player?.colorToken?.primaryHex ?: 0xFFD6A84B)
                    val dark = Color(player?.colorToken?.darkHex ?: 0xFF7D5A14)
                    val isMovable = token.seat == activeSeat && token.tokenIndex in legalTokenIndices

                    if (isMovable) {
                        drawCircle(extended.success.copy(alpha = 0.4f), radius = r * 1.6f * pulse, center = center)
                        drawCircle(extended.success, radius = r * 1.4f, center = center, style = Stroke(1.8.dp.toPx()))
                    }
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.8f), fill, dark)),
                        radius = r,
                        center = center
                    )
                    drawCircle(Color(0xFF101827), radius = r, center = center, style = Stroke(1.1.dp.toPx()))
                }
            }
        }
    }
}
