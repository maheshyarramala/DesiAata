package com.example.feature.traditional.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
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
import com.example.core.animation.CaptureAnimation.drawMilestonePulse
import com.example.core.animation.LocalAnimationPreferences
import com.example.core.animation.PieceMotionType
import com.example.core.animation.PieceMovementAnimator
import com.example.core.animation.rememberGameAnimationController
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersBoardCatalog
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersGameState
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersRuleset
import com.example.domain.game.games.snakesandladders.SnakesTransitionType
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
    val board = remember(ruleset.boardConfigId) {
        SnakesAndLaddersBoardCatalog.getConfig(ruleset.boardConfigId)
    }
    val textMeasurer = rememberTextMeasurer()
    val numberStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = if (board.rows >= 10) 9.sp else 11.sp,
        fontWeight = FontWeight.SemiBold
    )

    val cachedLabels = remember(board, numberStyle, textMeasurer) {
        buildMap {
            for (r in 0 until board.rows) {
                for (c in 0 until board.cols) {
                    val sq = board.squareAtGrid(r, c)
                    put(
                        sq,
                        textMeasurer.measure(
                            text = sq.toString(),
                            style = numberStyle.merge(
                                TextStyle(
                                    color = if (sq == board.finishSquare) Color(0xFF4A1E08) else Color(0xFF3E2B14)
                                )
                            )
                        )
                    )
                }
            }
        }
    }

    val animPrefs = LocalAnimationPreferences.current
    val animKey = state.lastMove?.let { "${it.moveNumber}_${it.fromSquare}_${it.intermediateSquare}_${it.toSquare}" }
    val baseDuration = when (state.lastMove?.transitionType) {
        SnakesTransitionType.LADDER, SnakesTransitionType.SNAKE -> 400
        SnakesTransitionType.OVERSHOOT_BOUNCE -> 360
        else -> 300
    }
    val moveController = rememberGameAnimationController(
        triggerKey = animKey,
        shouldAnimate = state.lastMove != null,
        baseDurationMs = baseDuration
    )

    val tileLight = Color(0xFFF6ECD7)
    val tileWarm = Color(0xFFE7D3AF)
    val tileAccent = Color(0xFFDFC191)
    val ladderWood = Color(0xFF8C4C16)
    val ladderHighlight = Color(0xFFF4C56A)
    val snakeBody = Color(0xFF1A634E)
    val snakeBelly = Color(0xFF53BA8E)
    val snakeHead = Color(0xFFAD3220)

    Tabletop3DBoardFrame(inlayColor = HeritageBoardPalette.BrassBright, modifier = modifier) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .cachedBoardSurface(
                    woodLight = HeritageBoardPalette.TeakLight,
                    woodDark = HeritageBoardPalette.TeakDark,
                    inlayColor = HeritageBoardPalette.BrassBright
                ) {
                    val minSide = minOf(size.width, size.height)
                    val pad = minSide * 0.04f
                    val boardSpan = minSide - pad * 2f
                    val cellW = boardSpan / board.cols.toFloat()
                    val cellH = boardSpan / board.rows.toFloat()

                    fun sqCenter(sq: Int): Offset {
                        val (nx, ny) = board.centerOfSquare(sq)
                        return Offset(pad + nx * boardSpan, pad + ny * boardSpan)
                    }

                    for (r in 0 until board.rows) {
                        for (c in 0 until board.cols) {
                            val sq = board.squareAtGrid(r, c)
                            val topLeft = Offset(pad + c * cellW, pad + r * cellH)
                            val bg = when {
                                sq == board.finishSquare -> Color(0xFFE7C271)
                                sq in board.ladders -> Color(0xFFE2ECD2)
                                sq in board.snakes -> Color(0xFFF3D2C8)
                                (r + c) % 2 == 0 -> tileLight
                                (sq % 10 == 0) -> tileAccent
                                else -> tileWarm
                            }
                            drawRect(color = bg, topLeft = topLeft, size = Size(cellW, cellH))
                            drawRect(Color(0xFF7D5A14).copy(alpha = 0.28f), topLeft = topLeft, size = Size(cellW, cellH), style = Stroke(0.75.dp.toPx()))
                            if (sq == board.finishSquare) {
                                drawLotusMandala(
                                    center = Offset(topLeft.x + cellW / 2f, topLeft.y + cellH / 2f),
                                    radius = minOf(cellW, cellH) * 0.42f,
                                    petalColor = Color(0xFFFAF0D8),
                                    accentColor = Color(0xFF8C3B19),
                                    petalCount = 8
                                )
                            }
                            cachedLabels[sq]?.let { textLayout ->
                                drawText(
                                    textLayoutResult = textLayout,
                                    topLeft = Offset(topLeft.x + 2.5.dp.toPx(), topLeft.y + 1.5.dp.toPx())
                                )
                            }
                        }
                    }

                    board.ladders.values.forEach { ladder ->
                        val start = sqCenter(ladder.startSquare)
                        val end = sqCenter(ladder.endSquare)
                        val dx = end.x - start.x
                        val dy = end.y - start.y
                        val length = hypot(dx, dy).coerceAtLeast(1f)
                        val perpX = -(dy / length) * (cellW * 0.22f)
                        val perpY = (dx / length) * (cellW * 0.22f)
                        val railWidth = maxOf(2.4.dp.toPx(), cellW * 0.1f)
                        val shadowOff = Offset(1.5.dp.toPx(), 2.dp.toPx())

                        drawLine(Color.Black.copy(alpha = 0.22f), Offset(start.x + perpX, start.y + perpY) + shadowOff, Offset(end.x + perpX, end.y + perpY) + shadowOff, strokeWidth = railWidth, cap = StrokeCap.Round)
                        drawLine(Color.Black.copy(alpha = 0.22f), Offset(start.x - perpX, start.y - perpY) + shadowOff, Offset(end.x - perpX, end.y - perpY) + shadowOff, strokeWidth = railWidth, cap = StrokeCap.Round)
                        drawLine(ladderWood, Offset(start.x + perpX, start.y + perpY), Offset(end.x + perpX, end.y + perpY), strokeWidth = railWidth, cap = StrokeCap.Round)
                        drawLine(ladderWood, Offset(start.x - perpX, start.y - perpY), Offset(end.x - perpX, end.y - perpY), strokeWidth = railWidth, cap = StrokeCap.Round)

                        val rungCount = ((length / (cellH * 0.55f)).toInt()).coerceIn(3, 12)
                        for (i in 1 until rungCount) {
                            val t = i / rungCount.toFloat()
                            val rx = start.x + dx * t
                            val ry = start.y + dy * t
                            drawLine(ladderHighlight, Offset(rx + perpX, ry + perpY), Offset(rx - perpX, ry - perpY), strokeWidth = railWidth * 0.68f, cap = StrokeCap.Round)
                        }
                    }

                    val scaleDash = PathEffect.dashPathEffect(floatArrayOf(cellW * 0.14f, cellW * 0.14f))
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
                            quadraticTo(ctrl1.x, ctrl1.y, mid.x, mid.y)
                            quadraticTo(ctrl2.x, ctrl2.y, tail.x, tail.y)
                        }
                        val bodyW = maxOf(4.2.dp.toPx(), cellW * 0.19f)
                        drawPath(path, color = Color.Black.copy(alpha = 0.22f), style = Stroke(width = bodyW * 1.12f, cap = StrokeCap.Round))
                        drawPath(path, color = snakeBody, style = Stroke(width = bodyW, cap = StrokeCap.Round))
                        drawPath(path, color = snakeBelly.copy(alpha = 0.78f), style = Stroke(width = bodyW * 0.42f, cap = StrokeCap.Round, pathEffect = scaleDash))

                        val dirX = -cos(angle)
                        val dirY = -sin(angle)
                        drawLine(
                            Color(0xFFD9382E),
                            Offset(head.x + dirX * cellW * 0.2f, head.y + dirY * cellW * 0.2f),
                            Offset(head.x + dirX * cellW * 0.34f, head.y + dirY * cellW * 0.34f),
                            strokeWidth = maxOf(1.dp.toPx(), cellW * 0.04f),
                            cap = StrokeCap.Round
                        )
                        drawCircle(Color.Black.copy(alpha = 0.3f), radius = cellW * 0.24f, center = Offset(head.x, head.y + 1.5.dp.toPx()))
                        drawCircle(snakeHead, radius = cellW * 0.23f, center = head)
                        drawCircle(Color(0xFFFFD56B), radius = cellW * 0.23f, center = head, style = Stroke(maxOf(0.8.dp.toPx(), cellW * 0.03f)))
                        drawCircle(Color.White, radius = cellW * 0.06f, center = Offset(head.x - cellW * 0.07f, head.y - cellW * 0.05f))
                        drawCircle(Color.White, radius = cellW * 0.06f, center = Offset(head.x + cellW * 0.07f, head.y - cellW * 0.05f))
                        drawCircle(Color(0xFF1A120D), radius = cellW * 0.028f, center = Offset(head.x - cellW * 0.07f, head.y - cellW * 0.05f))
                        drawCircle(Color(0xFF1A120D), radius = cellW * 0.028f, center = Offset(head.x + cellW * 0.07f, head.y - cellW * 0.05f))
                    }
                }
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_SNAKES_AND_LADDERS")
                .semantics {
                    contentDescription = "Paramapada Sopanam ${board.rows} by ${board.cols} board, ${state.players.size} players"
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.04f
            val boardSpan = minSide - pad * 2f
            val cellW = boardSpan / board.cols.toFloat()
            val cellH = boardSpan / board.rows.toFloat()

            fun sqCenter(sq: Int): Offset {
                val (nx, ny) = board.centerOfSquare(sq)
                return Offset(pad + nx * boardSpan, pad + ny * boardSpan)
            }

            fun offBoardStartCenter(seatIndex: Int): Offset =
                Offset(pad + (0.06f + seatIndex * 0.07f) * boardSpan, pad + boardSpan - cellH * 0.22f)

            val progress = moveController.value
            val motionScale = animPrefs.motionScale()
            val lastMove = state.lastMove
            val grouped = state.players.groupBy { state.playerPositions[it.seatIndex] ?: 0 }
            val pawnR = cellW * 0.26f

            state.players.forEach { player ->
                val sq = state.playerPositions[player.seatIndex] ?: 0
                val isMovingSeat = lastMove?.seatIndex == player.seatIndex && progress < 1f
                val targetCenter = if (sq <= 0) {
                    offBoardStartCenter(player.seatIndex)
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

                var airLift = 0f
                var tokenScale = 1f
                val center = if (isMovingSeat) {
                    val hasSpecialTransition = lastMove.transitionType == SnakesTransitionType.LADDER ||
                        lastMove.transitionType == SnakesTransitionType.SNAKE ||
                        lastMove.transitionType == SnakesTransitionType.OVERSHOOT_BOUNCE
                    val startSq = lastMove.fromSquare
                    val midSq = lastMove.intermediateSquare.coerceAtLeast(1)

                    // Build square-by-square hopping waypoints from startSq to midSq
                    val hopWaypoints = buildList {
                        add(if (startSq <= 0) offBoardStartCenter(player.seatIndex) else sqCenter(startSq))
                        if (midSq > startSq) {
                            val clampedStart = (startSq + 1).coerceAtLeast(1)
                            val maxHopSq = minOf(midSq, board.finishSquare)
                            for (stepSq in clampedStart..maxHopSq) {
                                add(sqCenter(stepSq))
                            }
                        } else {
                            add(sqCenter(midSq))
                        }
                    }

                    if (!hasSpecialTransition || progress < 0.52f) {
                        val hopT = if (hasSpecialTransition) (progress / 0.52f).coerceIn(0f, 1f) else progress
                        val (hopPos, hopLift) = PieceMovementAnimator.positionAlongPath(
                            waypoints = hopWaypoints,
                            progress = hopT,
                            motionScale = motionScale,
                            hopHeightPerStep = cellH * 0.34f
                        )
                        airLift = hopLift
                        hopPos
                    } else {
                        val transT = ((progress - 0.52f) / 0.48f).coerceIn(0f, 1f)
                        val midCenter = sqCenter(midSq)
                        val motionType = when (lastMove.transitionType) {
                            SnakesTransitionType.LADDER -> PieceMotionType.LADDER_CLIMB
                            SnakesTransitionType.SNAKE -> PieceMotionType.SNAKE_SLIDE
                            SnakesTransitionType.OVERSHOOT_BOUNCE -> PieceMotionType.ARC_JUMP
                            else -> PieceMotionType.SLIDE
                        }
                        airLift = PieceMovementAnimator.airLiftAt(transT, motionType, boardSpan, motionScale)
                        tokenScale = PieceMovementAnimator.scaleAt(transT, motionType, motionScale)
                        PieceMovementAnimator.positionAt(
                            from = midCenter,
                            to = targetCenter,
                            progress = transT,
                            motionType = motionType,
                            motionScale = motionScale,
                            waveAmplitude = cellW * 0.45f
                        )
                    }
                } else targetCenter

                if (isMovingSeat) {
                    val isFinish = sq == board.finishSquare
                    val pulseColor = when {
                        isFinish -> HeritageBoardPalette.BrassBright
                        lastMove.transitionType == SnakesTransitionType.LADDER -> Color(0xFF4CAF50)
                        lastMove.transitionType == SnakesTransitionType.SNAKE -> Color(0xFFE0522B)
                        else -> HeritageBoardPalette.BrassBright
                    }
                    if (isFinish || lastMove.transitionType == SnakesTransitionType.LADDER || lastMove.transitionType == SnakesTransitionType.SNAKE) {
                        drawMilestonePulse(targetCenter, pawnR, progress, pulseColor, isFinish, animPrefs)
                    } else if (animPrefs.enabled) {
                        drawLandingRipple(targetCenter, pawnR, progress)
                    }
                }

                val isActive = player.seatIndex == state.activeSeatIndex
                if (isActive) {
                    drawSelectionRing(center, pawnR * 1.28f, HeritageBoardPalette.BrassBright)
                }
                drawSculptedToken(
                    center = center,
                    radius = pawnR * tokenScale,
                    primaryColor = Color(player.colorToken.primaryHex),
                    darkColor = Color(player.colorToken.darkHex),
                    rimColor = Color(0xFFF6E7C1),
                    isSelected = isActive,
                    airLift = airLift
                )
            }
        }
    }
}
