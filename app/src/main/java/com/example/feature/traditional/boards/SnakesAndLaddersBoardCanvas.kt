package com.example.feature.traditional.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class SerpentPalette(
    val body: Color,
    val ridge: Color,
    val outline: Color,
    val hoodAccent: Color
)

private val EMERALD_SERPENT = SerpentPalette(
    body = Color(0xFF1A5D4A),
    ridge = Color(0xFF7AD1AA),
    outline = Color(0xFF0D2F26),
    hoodAccent = Color(0xFFE7C271)
)

private val BRONZE_SERPENT = SerpentPalette(
    body = Color(0xFF6B2D23),
    ridge = Color(0xFFE2A87C),
    outline = Color(0xFF3A1510),
    hoodAccent = Color(0xFFF3CC76)
)

/**
 * Evaluates a smooth symmetric S-curve between [head] and [tail] at normalized [t] in [0, 1].
 * Shared by both static serpent rendering and live pawn descent animation so pawns track the body accurately.
 */
private fun evalSerpentPoint(
    head: Offset,
    tail: Offset,
    amp: Float,
    t: Float
): Offset {
    val u = t.coerceIn(0f, 1f)
    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val angle = atan2(dy, dx)
    val nx = -sin(angle)
    val ny = cos(angle)
    // Gentle single S-wave tapering cleanly to zero at head & tail
    val sway = (sin(u * PI * 2.0) * amp * sin(u * PI)).toFloat()
    return Offset(head.x + dx * u + nx * sway, head.y + dy * u + ny * sway)
}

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
        fontSize = if (board.rows >= 10) 8.5.sp else 10.5.sp,
        fontWeight = FontWeight.Bold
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
                                    color = if (sq == board.finishSquare) Color(0xFF4A1E08) else Color(0xFF2E1E0F)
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
        SnakesTransitionType.LADDER, SnakesTransitionType.SNAKE -> 420
        SnakesTransitionType.OVERSHOOT_BOUNCE -> 360
        else -> 320
    }
    val moveController = rememberGameAnimationController(
        triggerKey = animKey,
        shouldAnimate = state.lastMove != null,
        baseDurationMs = baseDuration
    )

    val tileLight = Color(0xFFF6ECD7)
    val tileWarm = Color(0xFFE7D3AF)
    val tileAccent = Color(0xFFDEC18F)
    val ladderWood = Color(0xFF7D4518)
    val ladderHighlight = Color(0xFFEDC26C)
    val ladderCap = Color(0xFF532B0C)

    Tabletop3DBoardFrame(inlayColor = HeritageBoardPalette.BrassBright, modifier = modifier) {
        // Layer 1: Cached static tiles -> slim teak ladders -> tapered heritage serpents -> crisp readable numbers on top
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .cachedBoardSurface(
                    woodLight = HeritageBoardPalette.TeakLight,
                    woodDark = HeritageBoardPalette.TeakDark,
                    inlayColor = HeritageBoardPalette.BrassBright
                ) {
                    val minSide = minOf(size.width, size.height)
                    val pad = minSide * 0.032f
                    val boardSpan = minSide - pad * 2f
                    val cellW = boardSpan / board.cols.toFloat()
                    val cellH = boardSpan / board.rows.toFloat()

                    fun sqCenter(sq: Int): Offset {
                        val (nx, ny) = board.centerOfSquare(sq)
                        return Offset(pad + nx * boardSpan, pad + ny * boardSpan)
                    }

                    // 1) Board tiles
                    for (r in 0 until board.rows) {
                        for (c in 0 until board.cols) {
                            val sq = board.squareAtGrid(r, c)
                            val topLeft = Offset(pad + c * cellW, pad + r * cellH)
                            val bg = when {
                                sq == board.finishSquare -> Color(0xFFE6BE67)
                                sq in board.ladders -> Color(0xFFDFEAD0)
                                sq in board.snakes -> Color(0xFFF0D5CC)
                                (r + c) % 2 == 0 -> tileLight
                                (sq % 10 == 0) -> tileAccent
                                else -> tileWarm
                            }
                            drawRect(color = bg, topLeft = topLeft, size = Size(cellW, cellH))
                            drawRect(
                                color = Color(0xFF7D5A14).copy(alpha = 0.24f),
                                topLeft = topLeft,
                                size = Size(cellW, cellH),
                                style = Stroke(0.7.dp.toPx())
                            )
                            if (sq == board.finishSquare) {
                                drawLotusMandala(
                                    center = Offset(topLeft.x + cellW / 2f, topLeft.y + cellH / 2f),
                                    radius = minOf(cellW, cellH) * 0.44f,
                                    petalColor = Color(0xFFFFF6E3),
                                    accentColor = Color(0xFF8C3B19),
                                    petalCount = 8
                                )
                            }
                        }
                    }

                    // 2) Slim carved teak ladders with subtle shadow & brass-pinned rungs
                    board.ladders.values.forEach { ladder ->
                        val start = sqCenter(ladder.startSquare)
                        val end = sqCenter(ladder.endSquare)
                        val dx = end.x - start.x
                        val dy = end.y - start.y
                        val length = hypot(dx, dy).coerceAtLeast(1f)
                        val ux = dx / length
                        val uy = dy / length
                        // Shorten slightly at ends so ladder anchors cleanly inside cells
                        val pStart = Offset(start.x + ux * cellW * 0.08f, start.y + uy * cellH * 0.08f)
                        val pEnd = Offset(end.x - ux * cellW * 0.08f, end.y - uy * cellH * 0.08f)
                        val halfSpan = cellW * 0.165f
                        val perpX = -uy * halfSpan
                        val perpY = ux * halfSpan
                        val railWidth = maxOf(2.dp.toPx(), cellW * 0.078f)
                        val shadowOff = Offset(1.2.dp.toPx(), 1.6.dp.toPx())

                        // Soft shadow rails
                        drawLine(Color.Black.copy(alpha = 0.18f), Offset(pStart.x + perpX, pStart.y + perpY) + shadowOff, Offset(pEnd.x + perpX, pEnd.y + perpY) + shadowOff, strokeWidth = railWidth * 1.08f, cap = StrokeCap.Round)
                        drawLine(Color.Black.copy(alpha = 0.18f), Offset(pStart.x - perpX, pStart.y - perpY) + shadowOff, Offset(pEnd.x - perpX, pEnd.y - perpY) + shadowOff, strokeWidth = railWidth * 1.08f, cap = StrokeCap.Round)

                        // Rungs first so rails frame them cleanly
                        val rungCount = ((length / (cellH * 0.56f)).toInt()).coerceIn(3, 12)
                        for (i in 1 until rungCount) {
                            val t = i / rungCount.toFloat()
                            val rx = pStart.x + (pEnd.x - pStart.x) * t
                            val ry = pStart.y + (pEnd.y - pStart.y) * t
                            drawLine(Color.Black.copy(alpha = 0.16f), Offset(rx + perpX, ry + perpY) + Offset(0f, 1.dp.toPx()), Offset(rx - perpX, ry - perpY) + Offset(0f, 1.dp.toPx()), strokeWidth = railWidth * 0.72f, cap = StrokeCap.Round)
                            drawLine(ladderHighlight, Offset(rx + perpX, ry + perpY), Offset(rx - perpX, ry - perpY), strokeWidth = railWidth * 0.62f, cap = StrokeCap.Round)
                        }

                        // Rails + subtle bevel glint
                        drawLine(ladderWood, Offset(pStart.x + perpX, pStart.y + perpY), Offset(pEnd.x + perpX, pEnd.y + perpY), strokeWidth = railWidth, cap = StrokeCap.Round)
                        drawLine(ladderWood, Offset(pStart.x - perpX, pStart.y - perpY), Offset(pEnd.x - perpX, pEnd.y - perpY), strokeWidth = railWidth, cap = StrokeCap.Round)
                        drawLine(ladderHighlight.copy(alpha = 0.45f), Offset(pStart.x + perpX, pStart.y + perpY), Offset(pEnd.x + perpX, pEnd.y + perpY), strokeWidth = railWidth * 0.28f, cap = StrokeCap.Round)
                        drawLine(ladderHighlight.copy(alpha = 0.45f), Offset(pStart.x - perpX, pStart.y - perpY), Offset(pEnd.x - perpX, pEnd.y - perpY), strokeWidth = railWidth * 0.28f, cap = StrokeCap.Round)

                        // End-cap brass rivets
                        val capR = railWidth * 0.62f
                        drawCircle(ladderCap, radius = capR, center = Offset(pStart.x + perpX, pStart.y + perpY))
                        drawCircle(ladderCap, radius = capR, center = Offset(pStart.x - perpX, pStart.y - perpY))
                        drawCircle(ladderHighlight, radius = capR * 0.45f, center = Offset(pEnd.x + perpX, pEnd.y + perpY))
                        drawCircle(ladderHighlight, radius = capR * 0.45f, center = Offset(pEnd.x - perpX, pEnd.y - perpY))
                    }

                    // 3) Heritage tapered serpents (alternating royal emerald & antique bronze for instant traceability)
                    val sortedSnakes = board.snakes.values.sortedBy { it.startSquare }
                    sortedSnakes.forEachIndexed { idx, snake ->
                        val head = sqCenter(snake.startSquare)
                        val tail = sqCenter(snake.endSquare)
                        val len = hypot(tail.x - head.x, tail.y - head.y).coerceAtLeast(1f)
                        val amp = minOf(cellW * 0.48f, len * 0.14f)
                        val palette = if (idx % 2 == 0) EMERALD_SERPENT else BRONZE_SERPENT
                        drawHeritageSerpent(
                            head = head,
                            tail = tail,
                            amp = amp,
                            cellW = cellW,
                            palette = palette
                        )
                    }

                    // 4) Square numbers ALWAYS on top with subtle translucent parchment badge for crystal clarity
                    val pillRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    for (r in 0 until board.rows) {
                        for (c in 0 until board.cols) {
                            val sq = board.squareAtGrid(r, c)
                            val topLeft = Offset(pad + c * cellW, pad + r * cellH)
                            val textLayout = cachedLabels[sq] ?: continue
                            val textPos = Offset(topLeft.x + 2.dp.toPx(), topLeft.y + 1.2.dp.toPx())
                            val bgTint = when {
                                sq == board.finishSquare -> Color(0xFFFFF4D6).copy(alpha = 0.88f)
                                sq in board.ladders -> Color(0xFFEEF5E2).copy(alpha = 0.90f)
                                sq in board.snakes -> Color(0xFFFBE7E1).copy(alpha = 0.90f)
                                else -> Color(0xFFFFFAF0).copy(alpha = 0.78f)
                            }
                            drawRoundRect(
                                color = bgTint,
                                topLeft = Offset(textPos.x - 1.4.dp.toPx(), textPos.y - 0.5.dp.toPx()),
                                size = Size(
                                    textLayout.size.width + 2.8.dp.toPx(),
                                    textLayout.size.height + 0.8.dp.toPx()
                                ),
                                cornerRadius = pillRadius
                            )
                            drawText(textLayoutResult = textLayout, topLeft = textPos)
                        }
                    }
                }
        )

        // Layer 2: Dynamic hop trail, sculpted tokens, exact serpent/ladder animations, finish lotus bloom
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_SNAKES_AND_LADDERS")
                .semantics {
                    contentDescription = "Paramapada Sopanam ${board.rows} by ${board.cols} board, ${state.players.size} players"
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.032f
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
            val pawnR = cellW * 0.27f

            // Subtle fading antique-gold trail tracing the latest roll's path across the board
            if (lastMove != null && animPrefs.enabled) {
                val trailAlpha = (0.34f + (1f - progress) * 0.36f).coerceIn(0f, 0.7f)
                val startSq = lastMove.fromSquare
                val midSq = lastMove.intermediateSquare.coerceAtLeast(1)
                val trailStart = if (startSq <= 0) offBoardStartCenter(lastMove.seatIndex) else sqCenter(startSq)
                val maxHopSq = minOf(midSq, board.finishSquare)
                var prev = trailStart
                if (maxHopSq > startSq) {
                    val firstHop = (startSq + 1).coerceAtLeast(1)
                    for (sqStep in firstHop..maxHopSq) {
                        val next = sqCenter(sqStep)
                        drawLine(
                            color = HeritageBoardPalette.BrassBright.copy(alpha = trailAlpha * 0.65f),
                            start = prev,
                            end = next,
                            strokeWidth = maxOf(2.dp.toPx(), cellW * 0.08f),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = HeritageBoardPalette.BrassBright.copy(alpha = trailAlpha * 0.55f),
                            radius = cellW * 0.07f,
                            center = next
                        )
                        prev = next
                    }
                }
            }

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
                        val ox = if (idxInPeers % 2 == 0) -pawnR * 0.58f else pawnR * 0.58f
                        val oy = if (idxInPeers < 2) -pawnR * 0.48f else pawnR * 0.48f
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

                    if (!hasSpecialTransition || progress < 0.50f) {
                        val hopT = if (hasSpecialTransition) (progress / 0.50f).coerceIn(0f, 1f) else progress
                        val (hopPos, hopLift) = PieceMovementAnimator.positionAlongPath(
                            waypoints = hopWaypoints,
                            progress = hopT,
                            motionScale = motionScale,
                            hopHeightPerStep = cellH * 0.34f
                        )
                        airLift = hopLift
                        hopPos
                    } else {
                        val transT = ((progress - 0.50f) / 0.50f).coerceIn(0f, 1f)
                        val midCenter = sqCenter(midSq)
                        when (lastMove.transitionType) {
                            SnakesTransitionType.SNAKE -> {
                                val len = hypot(targetCenter.x - midCenter.x, targetCenter.y - midCenter.y).coerceAtLeast(1f)
                                val amp = minOf(cellW * 0.48f, len * 0.14f) * motionScale
                                airLift = PieceMovementAnimator.airLiftAt(transT, PieceMotionType.SNAKE_SLIDE, boardSpan, motionScale)
                                tokenScale = PieceMovementAnimator.scaleAt(transT, PieceMotionType.SNAKE_SLIDE, motionScale)
                                evalSerpentPoint(midCenter, targetCenter, amp, transT)
                            }
                            SnakesTransitionType.LADDER -> {
                                airLift = PieceMovementAnimator.airLiftAt(transT, PieceMotionType.LADDER_CLIMB, boardSpan, motionScale)
                                tokenScale = PieceMovementAnimator.scaleAt(transT, PieceMotionType.LADDER_CLIMB, motionScale)
                                PieceMovementAnimator.positionAt(
                                    from = midCenter,
                                    to = targetCenter,
                                    progress = transT,
                                    motionType = PieceMotionType.LADDER_CLIMB,
                                    motionScale = motionScale
                                )
                            }
                            SnakesTransitionType.OVERSHOOT_BOUNCE -> {
                                airLift = PieceMovementAnimator.airLiftAt(transT, PieceMotionType.ARC_JUMP, boardSpan, motionScale)
                                tokenScale = PieceMovementAnimator.scaleAt(transT, PieceMotionType.ARC_JUMP, motionScale)
                                PieceMovementAnimator.positionAt(
                                    from = midCenter,
                                    to = targetCenter,
                                    progress = transT,
                                    motionType = PieceMotionType.ARC_JUMP,
                                    motionScale = motionScale
                                )
                            }
                            else -> targetCenter
                        }
                    }
                } else targetCenter

                if (isMovingSeat) {
                    val isFinish = sq == board.finishSquare
                    val pulseColor = when {
                        isFinish -> HeritageBoardPalette.BrassBright
                        lastMove.transitionType == SnakesTransitionType.LADDER -> Color(0xFF4CAF50)
                        lastMove.transitionType == SnakesTransitionType.SNAKE -> Color(0xFFC95A42)
                        else -> HeritageBoardPalette.BrassBright
                    }
                    if (isFinish || lastMove.transitionType == SnakesTransitionType.LADDER || lastMove.transitionType == SnakesTransitionType.SNAKE) {
                        drawMilestonePulse(targetCenter, pawnR, progress, pulseColor, isFinish, animPrefs)
                    } else if (animPrefs.enabled) {
                        drawLandingRipple(targetCenter, pawnR, progress)
                    }
                }

                // Subtle finish-line golden halo when someone has reached square 100/64
                if (sq == board.finishSquare) {
                    drawCircle(
                        color = HeritageBoardPalette.BrassBright.copy(alpha = 0.36f),
                        radius = pawnR * 1.55f,
                        center = targetCenter,
                        style = Stroke(width = 2.dp.toPx())
                    )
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

/**
 * Draws a sleek, tapered heritage serpent polygon with subtle spine diamonds and a directional cobra head.
 * Zero cartoon googly eyes — harmonizes with the navy, ivory, brass, and teak board aesthetic.
 */
private fun DrawScope.drawHeritageSerpent(
    head: Offset,
    tail: Offset,
    amp: Float,
    cellW: Float,
    palette: SerpentPalette
) {
    val segments = 24
    val leftEdge = ArrayList<Offset>(segments + 1)
    val rightEdge = ArrayList<Offset>(segments + 1)
    val spinePoints = ArrayList<Offset>(segments + 1)

    val maxHalfW = maxOf(2.4.dp.toPx(), cellW * 0.095f)
    val minHalfW = maxOf(0.8.dp.toPx(), cellW * 0.022f)

    for (i in 0..segments) {
        val t = i / segments.toFloat()
        val p = evalSerpentPoint(head, tail, amp, t)
        val pNext = evalSerpentPoint(head, tail, amp, (t + 0.03f).coerceAtMost(1f))
        val pPrev = evalSerpentPoint(head, tail, amp, (t - 0.03f).coerceAtLeast(0f))
        val tdx = pNext.x - pPrev.x
        val tdy = pNext.y - pPrev.y
        val tLen = hypot(tdx, tdy).coerceAtLeast(0.001f)
        val nx = -tdy / tLen
        val ny = tdx / tLen
        // Slight swell near neck, tapering elegantly to pointed tail tip
        val taper = (1f - t * t * 0.88f).coerceIn(0.10f, 1f)
        val halfW = minHalfW + (maxHalfW - minHalfW) * taper
        spinePoints.add(p)
        leftEdge.add(Offset(p.x + nx * halfW, p.y + ny * halfW))
        rightEdge.add(Offset(p.x - nx * halfW, p.y - ny * halfW))
    }

    val bodyPath = Path().apply {
        moveTo(leftEdge.first().x, leftEdge.first().y)
        for (i in 1..segments) lineTo(leftEdge[i].x, leftEdge[i].y)
        for (i in segments downTo 0) lineTo(rightEdge[i].x, rightEdge[i].y)
        close()
    }

    // Soft cast shadow under serpent body
    val shadowOff = Offset(1.dp.toPx(), 1.6.dp.toPx())
    val shadowPath = Path().apply {
        moveTo(leftEdge.first().x + shadowOff.x, leftEdge.first().y + shadowOff.y)
        for (i in 1..segments) lineTo(leftEdge[i].x + shadowOff.x, leftEdge[i].y + shadowOff.y)
        for (i in segments downTo 0) lineTo(rightEdge[i].x + shadowOff.x, rightEdge[i].y + shadowOff.y)
        close()
    }
    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.20f))
    drawPath(bodyPath, color = palette.body.copy(alpha = 0.90f))
    drawPath(bodyPath, color = palette.outline.copy(alpha = 0.70f), style = Stroke(width = maxOf(0.8.dp.toPx(), cellW * 0.024f)))

    // Delicate repeating spine diamonds instead of harsh dashed lines
    for (i in 2 until segments - 1 step 3) {
        val sp = spinePoints[i]
        val r = maxOf(1.dp.toPx(), cellW * (0.042f * (1f - i / segments.toFloat() * 0.6f)))
        drawCircle(color = palette.ridge.copy(alpha = 0.68f), radius = r, center = sp)
    }

    // Stylized directional serpent head facing slightly backward up-slope along the tangent
    val nearHead = evalSerpentPoint(head, tail, amp, 0.05f)
    val fdx = head.x - nearHead.x
    val fdy = head.y - nearHead.y
    val fLen = hypot(fdx, fdy).coerceAtLeast(0.001f)
    val fx = fdx / fLen
    val fy = fdy / fLen
    val px = -fy
    val py = fx

    val headLen = cellW * 0.22f
    val headHalfW = cellW * 0.145f
    val snoutTip = Offset(head.x + fx * headLen * 0.68f, head.y + fy * headLen * 0.68f)
    val leftCheek = Offset(head.x + px * headHalfW - fx * headLen * 0.12f, head.y + py * headHalfW - fy * headLen * 0.12f)
    val rightCheek = Offset(head.x - px * headHalfW - fx * headLen * 0.12f, head.y - py * headHalfW - fy * headLen * 0.12f)
    val neckBack = Offset(head.x - fx * headLen * 0.42f, head.y - fy * headLen * 0.42f)

    // Subtle crimson tongue tip
    drawLine(
        color = Color(0xFFB83A28),
        start = snoutTip,
        end = Offset(snoutTip.x + fx * cellW * 0.11f, snoutTip.y + fy * cellW * 0.11f),
        strokeWidth = maxOf(0.9.dp.toPx(), cellW * 0.025f),
        cap = StrokeCap.Round
    )

    val headPath = Path().apply {
        moveTo(snoutTip.x, snoutTip.y)
        quadraticTo(
            leftCheek.x + fx * headLen * 0.35f,
            leftCheek.y + fy * headLen * 0.35f,
            leftCheek.x,
            leftCheek.y
        )
        quadraticTo(neckBack.x + px * headHalfW * 0.55f, neckBack.y + py * headHalfW * 0.55f, neckBack.x, neckBack.y)
        quadraticTo(neckBack.x - px * headHalfW * 0.55f, neckBack.y - py * headHalfW * 0.55f, rightCheek.x, rightCheek.y)
        quadraticTo(
            rightCheek.x + fx * headLen * 0.35f,
            rightCheek.y + fy * headLen * 0.35f,
            snoutTip.x,
            snoutTip.y
        )
        close()
    }
    drawPath(headPath, color = palette.body)
    drawPath(headPath, color = palette.hoodAccent.copy(alpha = 0.85f), style = Stroke(width = maxOf(0.9.dp.toPx(), cellW * 0.028f)))
    // Small refined antique-gold crown crest + subtle amber slit eyes
    drawCircle(palette.hoodAccent.copy(alpha = 0.78f), radius = cellW * 0.036f, center = Offset(head.x - fx * headLen * 0.05f, head.y - fy * headLen * 0.05f))
    val eyeOffSide = headHalfW * 0.46f
    val eyeOffFwd = headLen * 0.18f
    drawCircle(Color(0xFFFDF0C4), radius = cellW * 0.026f, center = Offset(head.x + px * eyeOffSide + fx * eyeOffFwd, head.y + py * eyeOffSide + fy * eyeOffFwd))
    drawCircle(Color(0xFFFDF0C4), radius = cellW * 0.026f, center = Offset(head.x - px * eyeOffSide + fx * eyeOffFwd, head.y - py * eyeOffSide + fy * eyeOffFwd))
    drawCircle(Color(0xFF1A0F0A), radius = cellW * 0.013f, center = Offset(head.x + px * eyeOffSide + fx * eyeOffFwd, head.y + py * eyeOffSide + fy * eyeOffFwd))
    drawCircle(Color(0xFF1A0F0A), radius = cellW * 0.013f, center = Offset(head.x - px * eyeOffSide + fx * eyeOffFwd, head.y - py * eyeOffSide + fy * eyeOffFwd))
}
