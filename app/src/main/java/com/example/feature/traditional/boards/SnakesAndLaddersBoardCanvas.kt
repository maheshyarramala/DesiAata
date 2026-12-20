package com.example.feature.traditional.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersBoardCatalog
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersGameState
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersRuleset
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun SnakesAndLaddersBoardCanvas(
    state: SnakesAndLaddersGameState,
    ruleset: SnakesAndLaddersRuleset,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val board = remember(ruleset.boardConfigId) {
        SnakesAndLaddersBoardCatalog.getConfig(ruleset.boardConfigId)
    }
    val textMeasurer = rememberTextMeasurer()
    val numberStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = if (board.rows >= 10) 9.sp else 11.sp,
        fontWeight = FontWeight.SemiBold
    )

    val slideAnim = remember { Animatable(1f) }
    val animKey = state.lastMove?.let { "${it.moveNumber}_${it.fromSquare}_${it.toSquare}" }
    LaunchedEffect(animKey) {
        if (state.lastMove != null) {
            slideAnim.snapTo(0f)
            slideAnim.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
    }

    val tileLight = Color(0xFFF6ECD7)
    val tileWarm = Color(0xFFE7D3AF)
    val tileAccent = Color(0xFFDFC191)
    val ladderWood = Color(0xFF9E5A1E)
    val ladderHighlight = Color(0xFFF4C56A)
    val snakeBody = Color(0xFF1F6E58)
    val snakeBelly = Color(0xFF4CAF84)
    val snakeHead = Color(0xFFB73D2A)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.large)
            .border(2.dp, extended.boardInlayLine.copy(alpha = 0.7f), MaterialTheme.shapes.large)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_SNAKES_AND_LADDERS")
                .semantics {
                    contentDescription = "Paramapada Sopanam ${board.rows} by ${board.cols} board, ${state.players.size} players"
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.03f
            val boardSpan = minSide - pad * 2f
            val cellW = boardSpan / board.cols.toFloat()
            val cellH = boardSpan / board.rows.toFloat()

            fun sqCenter(sq: Int): Offset {
                val (nx, ny) = board.centerOfSquare(sq)
                return Offset(pad + nx * boardSpan, pad + ny * boardSpan)
            }

            drawRect(extended.boardWoodDark)

            // 1. Alternating boustrophedon tiles + numbers
            for (r in 0 until board.rows) {
                for (c in 0 until board.cols) {
                    val sq = board.squareAtGrid(r, c)
                    val topLeft = Offset(pad + c * cellW, pad + r * cellH)
                    val bg = when {
                        sq == board.finishSquare -> Color(0xFFE7C271)
                        sq in board.ladders -> Color(0xFFE6EBD8)
                        sq in board.snakes -> Color(0xFFF2D6CE)
                        (r + c) % 2 == 0 -> tileLight
                        (sq % 10 == 0) -> tileAccent
                        else -> tileWarm
                    }
                    drawRect(color = bg, topLeft = topLeft, size = Size(cellW, cellH))
                    drawRect(
                        color = Color(0xFF7D5A14).copy(alpha = 0.25f),
                        topLeft = topLeft,
                        size = Size(cellW, cellH),
                        style = Stroke(0.75.dp.toPx())
                    )
                    val textLayout = textMeasurer.measure(
                        text = sq.toString(),
                        style = numberStyle.merge(
                            TextStyle(
                                color = if (sq == board.finishSquare) Color(0xFF101827) else Color(0xFF3E2B14)
                            )
                        )
                    )
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(topLeft.x + 3.dp.toPx(), topLeft.y + 2.dp.toPx())
                    )
                }
            }

            // 2. Draw Ladders of Virtue
            board.ladders.values.forEach { ladder ->
                val start = sqCenter(ladder.startSquare)
                val end = sqCenter(ladder.endSquare)
                val dx = end.x - start.x
                val dy = end.y - start.y
                val length = hypot(dx, dy).coerceAtLeast(1f)
                val ux = dx / length
                val uy = dy / length
                val perpX = -uy * (cellW * 0.22f)
                val perpY = ux * (cellW * 0.22f)

                val railWidth = maxOf(2.4.dp.toPx(), cellW * 0.1f)
                drawLine(ladderWood, Offset(start.x + perpX, start.y + perpY), Offset(end.x + perpX, end.y + perpY), strokeWidth = railWidth, cap = StrokeCap.Round)
                drawLine(ladderWood, Offset(start.x - perpX, start.y - perpY), Offset(end.x - perpX, end.y - perpY), strokeWidth = railWidth, cap = StrokeCap.Round)

                val rungCount = ((length / (cellH * 0.55f)).toInt()).coerceIn(3, 12)
                for (i in 1 until rungCount) {
                    val t = i / rungCount.toFloat()
                    val rx = start.x + dx * t
                    val ry = start.y + dy * t
                    drawLine(
                        color = ladderHighlight,
                        start = Offset(rx + perpX, ry + perpY),
                        end = Offset(rx - perpX, ry - perpY),
                        strokeWidth = railWidth * 0.7f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 3. Draw Serpents (curved S-waves from head to tail)
            board.snakes.values.forEach { snake ->
                val head = sqCenter(snake.startSquare)
                val tail = sqCenter(snake.endSquare)
                val dx = tail.x - head.x
                val dy = tail.y - head.y
                val len = hypot(dx, dy).coerceAtLeast(1f)
                val angle = atan2(dy, dx)
                val nx = -sin(angle)
                val ny = cos(angle)
                val amp = minOf(cellW * 0.65f, len * 0.18f)

                val path = Path().apply {
                    moveTo(head.x, head.y)
                    val ctrl1 = Offset(head.x + dx * 0.28f + nx * amp, head.y + dy * 0.28f + ny * amp)
                    val mid = Offset(head.x + dx * 0.5f, head.y + dy * 0.5f)
                    val ctrl2 = Offset(head.x + dx * 0.74f - nx * amp, head.y + dy * 0.74f - ny * amp)
                    quadraticBezierTo(ctrl1.x, ctrl1.y, mid.x, mid.y)
                    quadraticBezierTo(ctrl2.x, ctrl2.y, tail.x, tail.y)
                }
                drawPath(path, color = snakeBody, style = Stroke(width = maxOf(4.dp.toPx(), cellW * 0.18f), cap = StrokeCap.Round))
                drawPath(path, color = snakeBelly.copy(alpha = 0.72f), style = Stroke(width = maxOf(1.8.dp.toPx(), cellW * 0.08f), cap = StrokeCap.Round))
                drawCircle(snakeHead, radius = cellW * 0.22f, center = head)
                drawCircle(Color.White, radius = cellW * 0.055f, center = Offset(head.x - cellW * 0.07f, head.y - cellW * 0.05f))
                drawCircle(Color.White, radius = cellW * 0.055f, center = Offset(head.x + cellW * 0.07f, head.y - cellW * 0.05f))
            }

            // 4. Player pawns (grouped cleanly per square)
            val progress = slideAnim.value
            val grouped = state.players.groupBy { state.playerPositions[it.seatIndex] ?: 0 }
            val pawnR = cellW * 0.26f

            state.players.forEach { player ->
                val sq = state.playerPositions[player.seatIndex] ?: 0
                val isMovingSeat = state.lastMove?.seatIndex == player.seatIndex && progress < 1f
                val targetCenter = if (sq <= 0) {
                    Offset(pad + (0.06f + player.seatIndex * 0.07f) * boardSpan, pad + boardSpan - cellH * 0.22f)
                } else {
                    val base = sqCenter(sq)
                    val peers = grouped[sq].orEmpty()
                    val idxInPeers = peers.indexOfFirst { it.seatIndex == player.seatIndex }.coerceAtLeast(0)
                    val offsetSpread = if (peers.size <= 1) Offset.Zero else {
                        val ox = if (idxInPeers % 2 == 0) -pawnR * 0.6f else pawnR * 0.6f
                        val oy = if (idxInPeers < 2) -pawnR * 0.5f else pawnR * 0.5f
                        Offset(ox, oy)
                    }
                    base + offsetSpread
                }

                val center = if (isMovingSeat && state.lastMove != null && state.lastMove.fromSquare > 0) {
                    val startC = sqCenter(state.lastMove.fromSquare)
                    val midC = sqCenter(state.lastMove.intermediateSquare)
                    if (progress < 0.5f) {
                        val t = progress * 2f
                        Offset(startC.x + (midC.x - startC.x) * t, startC.y + (midC.y - startC.y) * t)
                    } else {
                        val t = (progress - 0.5f) * 2f
                        Offset(midC.x + (targetCenter.x - midC.x) * t, midC.y + (targetCenter.y - midC.y) * t)
                    }
                } else targetCenter

                val fill = Color(player.colorToken.primaryHex)
                val dark = Color(player.colorToken.darkHex)
                if (player.seatIndex == state.activeSeatIndex) {
                    drawCircle(Color(0xFFF4C56A).copy(alpha = 0.4f), radius = pawnR * 1.45f, center = center)
                }
                drawCircle(Color.Black.copy(alpha = 0.4f), radius = pawnR * 1.05f, center = center.copy(y = center.y + pawnR * 0.16f))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.8f), fill, dark)),
                    radius = pawnR,
                    center = center
                )
                drawCircle(Color(0xFF101827), radius = pawnR, center = center, style = Stroke(1.4.dp.toPx()))
            }
        }
    }
}
