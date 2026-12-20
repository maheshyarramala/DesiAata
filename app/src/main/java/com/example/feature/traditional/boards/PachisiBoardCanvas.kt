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
import com.example.domain.game.games.pachisi.PachisiBoard
import com.example.domain.game.games.pachisi.PachisiCell
import com.example.domain.game.games.pachisi.PachisiGameState

@Composable
fun PachisiBoardCanvas(
    state: PachisiGameState,
    legalTokenIndices: Set<Int>,
    interactive: Boolean,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val pulse by rememberInfiniteTransition(label = "pachisi_pulse").animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse"
    )

    val grid = PachisiBoard.GRID_SIZE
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
                .testTag("board_canvas_PACHISI")
                .semantics {
                    contentDescription = "Pachisi royal four-arm cross cloth board with 12 Chira castles"
                }
                .pointerInput(state, legalTokenIndices, interactive) {
                    if (!interactive || legalTokenIndices.isEmpty()) return@pointerInput
                    detectTapGestures { tap ->
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.025f
                        val cellSize = (minSide - pad * 2f) / grid.toFloat()
                        val col = ((tap.x - pad) / cellSize).toInt().coerceIn(0, grid - 1)
                        val row = ((tap.y - pad) / cellSize).toInt().coerceIn(0, grid - 1)
                        val tapped = PachisiCell(row, col)
                        val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                        val matching = legalTokenIndices.firstOrNull { idx ->
                            val s = activeSteps.getOrNull(idx) ?: return@firstOrNull false
                            if (s >= 0) {
                                PachisiBoard.getCellAtStep(activeSeat, totalPlayers, s) == tapped
                            } else {
                                tapped in PachisiBoard.charkoniCells
                            }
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

            // Rich royal navy cloth backdrop
            drawRect(Color(0xFF162238))

            // Corner decorative embroidery zones
            val cornerSize = cellSize * 7.6f
            val cornerInset = pad + cellSize * 0.2f
            listOf(
                Offset(cornerInset, cornerInset),
                Offset(size.width - cornerInset - cornerSize, cornerInset),
                Offset(cornerInset, size.height - cornerInset - cornerSize),
                Offset(size.width - cornerInset - cornerSize, size.height - cornerInset - cornerSize)
            ).forEach { tl ->
                drawRect(Color(0xFF1D2E4A), topLeft = tl, size = Size(cornerSize, cornerSize))
                drawRect(Color(0xFFD6A84B).copy(alpha = 0.22f), topLeft = tl, size = Size(cornerSize, cornerSize), style = Stroke(1.dp.toPx()))
            }

            // Cross arm squares
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    if (!PachisiBoard.isPlayableCrossCell(r, c)) continue
                    val cell = PachisiCell(r, c)
                    val tl = Offset(pad + c * cellSize, pad + r * cellSize)
                    val isCharkoni = cell in PachisiBoard.charkoniCells
                    val isCastle = cell in PachisiBoard.castleSafeCells
                    val isCenterReturn = (c == 9 && r in 1..7) || (c == 9 && r in 11..17) || (r == 9 && c in 1..7) || (r == 9 && c in 11..17)
                    val bg = when {
                        isCharkoni -> Color(0xFFD6A84B)
                        isCastle -> Color(0xFFE4B95A)
                        isCenterReturn -> Color(0xFFE7D3AF)
                        (r + c) % 2 == 0 -> Color(0xFFF6ECD7)
                        else -> Color(0xFFECDEC0)
                    }
                    drawRect(bg, topLeft = tl, size = Size(cellSize, cellSize))
                    drawRect(Color(0xFF5D3D1A).copy(alpha = 0.45f), topLeft = tl, size = Size(cellSize, cellSize), style = Stroke(0.8.dp.toPx()))

                    if (isCastle) {
                        val ins = cellSize * 0.16f
                        drawLine(Color(0xFF8C3B19), Offset(tl.x + ins, tl.y + ins), Offset(tl.x + cellSize - ins, tl.y + cellSize - ins), strokeWidth = 1.6.dp.toPx())
                        drawLine(Color(0xFF8C3B19), Offset(tl.x + cellSize - ins, tl.y + ins), Offset(tl.x + ins, tl.y + cellSize - ins), strokeWidth = 1.6.dp.toPx())
                    }
                }
            }

            // Central Charkoni frame
            drawRect(
                color = Color(0xFF7D5A14),
                topLeft = Offset(pad + 8 * cellSize, pad + 8 * cellSize),
                size = Size(cellSize * 3f, cellSize * 3f),
                style = Stroke(2.dp.toPx())
            )

            // Legal move targets
            val pending = state.pendingRollValue
            if (pending != null && legalTokenIndices.isNotEmpty()) {
                val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                legalTokenIndices.forEach { idx ->
                    val s = activeSteps.getOrNull(idx) ?: return@forEach
                    val targetStep = (if (s < 0) 0 else s + pending).coerceAtMost(PachisiBoard.FINISH_STEP)
                    val destCell = PachisiBoard.getCellAtStep(activeSeat, totalPlayers, targetStep)
                    val center = Offset(pad + (destCell.col + 0.5f) * cellSize, pad + (destCell.row + 0.5f) * cellSize)
                    drawCircle(extended.success.copy(alpha = 0.35f), radius = cellSize * 0.48f, center = center)
                    drawCircle(extended.success, radius = cellSize * 0.48f, center = center, style = Stroke(1.8.dp.toPx()))
                }
            }

            // Render active tokens on cross (reserve tokens sit in corner Charkoni markers / chips below)
            data class Placed(val seat: Int, val tokenIndex: Int, val cell: PachisiCell)
            val placed = mutableListOf<Placed>()
            state.players.forEach { p ->
                state.tokenSteps[p.seatIndex].orEmpty().forEachIndexed { idx, step ->
                    if (step >= 0) {
                        placed += Placed(p.seatIndex, idx, PachisiBoard.getCellAtStep(p.seatIndex, totalPlayers, step))
                    }
                }
            }
            placed.groupBy { it.cell }.forEach { (cell, list) ->
                val cellCenter = Offset(pad + (cell.col + 0.5f) * cellSize, pad + (cell.row + 0.5f) * cellSize)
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
