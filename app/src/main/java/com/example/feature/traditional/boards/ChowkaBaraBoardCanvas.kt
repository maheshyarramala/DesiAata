package com.example.feature.traditional.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.animation.CaptureAnimation.drawCaptureGhostAndImpact
import com.example.core.animation.CaptureAnimation.drawMilestonePulse
import com.example.core.animation.LocalAnimationPreferences
import com.example.core.animation.PieceMovementAnimator
import com.example.core.animation.rememberActivePulsePhase
import com.example.core.animation.rememberGameAnimationController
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
    val animPrefs = LocalAnimationPreferences.current
    val badgeLayouts = rememberCountBadgeLayouts()
    val currentState by rememberUpdatedState(state)
    val currentLegal by rememberUpdatedState(legalTokenIndices)
    val currentOnTokenTapped by rememberUpdatedState(onTokenTapped)

    val lastMove = state.lastMove
    val isTokenMove = lastMove?.tokenIndex != null && lastMove.toStep != null
    val animKey = lastMove?.takeIf { isTokenMove }?.let { "${it.moveNumber}_${it.seatIndex}_${it.tokenIndex}_${it.toStep}" }
    val moveController = rememberGameAnimationController(
        triggerKey = animKey,
        shouldAnimate = isTokenMove,
        baseDurationMs = if (lastMove?.capturedTokens?.isNotEmpty() == true) 380 else 320
    )

    val totalPlayers = state.players.size
    val activeSeat = state.activeSeatIndex
    val innerGateUnlocked = !ruleset.requireCaptureForInnerRing || (state.capturesBySeat[activeSeat] ?: 0) > 0
    val pulsePhase = rememberActivePulsePhase(active = legalTokenIndices.isNotEmpty())
    val pulseWave = PieceMovementAnimator.pulseWave(pulsePhase)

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
                    val pad = minSide * 0.048f
                    val span = minSide - pad * 2f
                    val cellSize = span / 5f

                    for (r in 0..4) {
                        for (c in 0..4) {
                            val cell = GridCell(r, c)
                            val tl = Offset(pad + c * cellSize, pad + r * cellSize)
                            val isCenter = r == 2 && c == 2
                            val isSafe = cell in ChowkaBaraBoard.safeCells
                            val isInnerRing = r in 1..3 && c in 1..3 && !isCenter
                            val cellBg = when {
                                isCenter -> Color(0xFFD6A84B)
                                isSafe -> Color(0xFFEBD3A3)
                                isInnerRing -> Color(0xFFF6ECD7)
                                else -> Color(0xFFEEE0C3)
                            }
                            drawRect(cellBg, topLeft = tl, size = Size(cellSize, cellSize))
                            drawLine(Color.White.copy(alpha = 0.25f), tl, Offset(tl.x + cellSize, tl.y), strokeWidth = 1.dp.toPx())
                            drawRect(
                                Color(0xFF5D3D1A).copy(alpha = 0.52f),
                                topLeft = tl,
                                size = Size(cellSize, cellSize),
                                style = Stroke(1.3.dp.toPx())
                            )

                            if (isCenter) {
                                drawLotusMandala(
                                    center = Offset(tl.x + cellSize / 2f, tl.y + cellSize / 2f),
                                    radius = cellSize * 0.44f,
                                    petalColor = Color(0xFFFAF0D8),
                                    accentColor = Color(0xFF8C3B19),
                                    petalCount = 8
                                )
                            } else if (isSafe) {
                                drawSafeCrossEmblem(tl, cellSize, Color(0xFF8C3B19).copy(alpha = 0.78f))
                            }
                        }
                    }

                    // Faint corner spiral direction chevrons (counter-clockwise travel around the outer ring)
                    val chevColor = Color(0xFF7D5A14).copy(alpha = 0.44f)
                    val chevSize = cellSize * 0.16f
                    drawDirectionalChevron(
                        Offset(pad + 4.78f * cellSize, pad + 4.22f * cellSize), 0f, -1f, chevSize, chevColor
                    )
                    drawDirectionalChevron(
                        Offset(pad + 4.22f * cellSize, pad + 0.22f * cellSize), -1f, 0f, chevSize, chevColor
                    )
                    drawDirectionalChevron(
                        Offset(pad + 0.22f * cellSize, pad + 0.78f * cellSize), 0f, 1f, chevSize, chevColor
                    )
                    drawDirectionalChevron(
                        Offset(pad + 0.78f * cellSize, pad + 4.78f * cellSize), 1f, 0f, chevSize, chevColor
                    )

                    drawRect(
                        color = Color(0xFF7D5A14),
                        topLeft = Offset(pad + cellSize, pad + cellSize),
                        size = Size(cellSize * 3f, cellSize * 3f),
                        style = Stroke(2.2.dp.toPx())
                    )
                }
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_CHOWKA_BARA")
                .semantics {
                    contentDescription = "Chowka Bara 5 by 5 spiral board with 5 safe crossed squares"
                }
                .pointerInput(interactive) {
                    if (!interactive) return@pointerInput
                    detectTapGestures { tap ->
                        val activeState = currentState
                        val activeLegal = currentLegal
                        if (activeLegal.isEmpty()) return@detectTapGestures
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.048f
                        val cellSize = (minSide - pad * 2f) / 5f
                        val col = ((tap.x - pad) / cellSize).toInt().coerceIn(0, 4)
                        val row = ((tap.y - pad) / cellSize).toInt().coerceIn(0, 4)
                        val tappedCell = GridCell(row, col)
                        val seat = activeState.activeSeatIndex
                        val count = activeState.players.size
                        val activeTokens = activeState.tokenSteps[seat].orEmpty()
                        val matchingToken = activeLegal.firstOrNull { idx ->
                            val step = activeTokens.getOrNull(idx) ?: return@firstOrNull false
                            if (step in 0 until ChowkaBaraBoard.FINISH_STEP) {
                                ChowkaBaraBoard.getCellAtStep(seat, count, step) == tappedCell
                            } else false
                        }
                        if (matchingToken != null) {
                            currentOnTokenTapped(matchingToken)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.048f
            val span = minSide - pad * 2f
            val cellSize = span / 5f

            val progress = moveController.value
            val motionScale = animPrefs.motionScale()

            fun cellCenterOffset(cell: GridCell): Offset =
                Offset(pad + (cell.col + 0.5f) * cellSize, pad + (cell.row + 0.5f) * cellSize)

            // Warm antique-gold Inner Gate unlock border glow once active player earns entry
            if (innerGateUnlocked) {
                drawRect(
                    color = HeritageBoardPalette.BrassBright.copy(alpha = 0.65f),
                    topLeft = Offset(pad + cellSize, pad + cellSize),
                    size = Size(cellSize * 3f, cellSize * 3f),
                    style = Stroke(2.6.dp.toPx())
                )
            }

            // Fading hop trail along squares traversed on the most recent move
            if (isTokenMove && lastMove != null) {
                val fromS = (lastMove.fromStep ?: 0).coerceAtLeast(0)
                val toS = (lastMove.toStep ?: 0).coerceAtLeast(fromS)
                if (toS > fromS) {
                    val trailPts = (fromS..toS).map { s ->
                        cellCenterOffset(ChowkaBaraBoard.getCellAtStep(lastMove.seatIndex, totalPlayers, s))
                    }
                    drawHopTrail(
                        waypoints = trailPts,
                        progress = progress,
                        strokeWidth = maxOf(2.4.dp.toPx(), cellSize * 0.06f)
                    )
                }
            }

            // Capture impact burst on destination cell when opponent tokens were knocked home
            if (isTokenMove && lastMove != null && lastMove.capturedTokens.isNotEmpty() && progress < 1f) {
                val capStep = lastMove.toStep ?: 0
                val capCell = ChowkaBaraBoard.getCellAtStep(lastMove.seatIndex, totalPlayers, capStep)
                val capturedSeat = lastMove.capturedTokens.first().first
                val capturedColor = Color(
                    state.players.firstOrNull { it.seatIndex == capturedSeat }?.colorToken?.primaryHex ?: 0xFFE0522B
                )
                drawCaptureGhostAndImpact(
                    center = cellCenterOffset(capCell),
                    baseRadius = cellSize * 0.25f,
                    progress = progress,
                    pieceColor = capturedColor,
                    preferences = animPrefs
                )
            }

            val pending = state.pendingRollValue
            if (pending != null && legalTokenIndices.isNotEmpty()) {
                val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                legalTokenIndices.forEach { idx ->
                    val s = activeSteps.getOrNull(idx) ?: return@forEach
                    val targetStep = (if (s < 0) 0 else s + pending).coerceAtMost(ChowkaBaraBoard.FINISH_STEP)
                    val destCell = ChowkaBaraBoard.getCellAtStep(activeSeat, totalPlayers, targetStep)
                    drawLegalHalo(cellCenterOffset(destCell), cellSize * 0.34f, extended.success, 0.85f)
                }
            }

            val byCell = mutableMapOf<GridCell, MutableList<Pair<Int, Int>>>()
            var movingEntry: Triple<Int, Int, GridCell>? = null
            state.players.forEach { player ->
                val steps = state.tokenSteps[player.seatIndex].orEmpty()
                steps.forEachIndexed { tokenIdx, step ->
                    val cell = if (step >= 0) {
                        ChowkaBaraBoard.getCellAtStep(player.seatIndex, totalPlayers, step)
                    } else {
                        ChowkaBaraBoard.getHomeCellForSeat(player.seatIndex, totalPlayers)
                    }
                    val isMoving = isTokenMove &&
                        lastMove != null &&
                        lastMove.seatIndex == player.seatIndex &&
                        lastMove.tokenIndex == tokenIdx &&
                        progress < 1f
                    if (isMoving) {
                        movingEntry = Triple(player.seatIndex, tokenIdx, cell)
                    } else {
                        byCell.getOrPut(cell) { mutableListOf() }.add(player.seatIndex to tokenIdx)
                    }
                }
            }

            // Draw stationary tokens grouped cleanly by seat (single token + crisp ×N badge avoids border/X crowding)
            byCell.forEach { (cell, list) ->
                val cellCenter = cellCenterOffset(cell)
                val seatGroups = list.groupBy { it.first }.entries.toList()
                val r = if (seatGroups.size <= 1) cellSize * 0.275f else cellSize * 0.175f
                seatGroups.forEachIndexed { groupIdx, (seat, seatTokens) ->
                    val offset = if (seatGroups.size == 1) Offset.Zero else {
                        val ox = if (groupIdx % 2 == 0) -r * 0.96f else r * 0.96f
                        val oy = if ((groupIdx / 2) % 2 == 0) -r * 0.72f else r * 0.72f
                        Offset(ox, oy)
                    }
                    val center = cellCenter + offset
                    val player = state.players.firstOrNull { it.seatIndex == seat }
                    val isMovable = seat == activeSeat && seatTokens.any { it.second in legalTokenIndices }
                    if (isMovable) {
                        drawSelectionRing(center, r * 1.25f, HeritageBoardPalette.BrassBright, pulseWave)
                    }
                    drawSculptedToken(
                        center = center,
                        radius = r,
                        primaryColor = Color(player?.colorToken?.primaryHex ?: 0xFFD6A84B),
                        darkColor = Color(player?.colorToken?.darkHex ?: 0xFF7D5A14),
                        rimColor = Color(0xFFF6E7C1),
                        isSelected = isMovable,
                        airLift = 0f
                    )
                    if (seatTokens.size >= 2) {
                        drawCountBadge(
                            center = Offset(center.x + r * 0.74f, center.y - r * 0.74f),
                            radius = maxOf(8.5.dp.toPx(), r * 0.44f),
                            count = seatTokens.size,
                            layouts = badgeLayouts
                        )
                    }
                }
            }

            // Draw animating token on top so hops arc cleanly above stacks
            movingEntry?.let { (seat, tokenIdx, destCell) ->
                val targetCenter = cellCenterOffset(destCell)
                val r = cellSize * 0.275f
                val fromS = lastMove?.fromStep ?: -1
                val toS = lastMove?.toStep ?: 0
                val waypoints = if (fromS < 0) {
                    listOf(
                        cellCenterOffset(ChowkaBaraBoard.getHomeCellForSeat(seat, totalPlayers)),
                        targetCenter
                    )
                } else {
                    buildList {
                        for (s in fromS..toS) {
                            add(cellCenterOffset(ChowkaBaraBoard.getCellAtStep(seat, totalPlayers, s)))
                        }
                    }.let { pts ->
                        if (pts.size >= 2) pts.dropLast(1) + targetCenter else listOf(targetCenter)
                    }
                }
                val (pos, lift) = PieceMovementAnimator.positionAlongPath(
                    waypoints = waypoints,
                    progress = progress,
                    motionScale = motionScale,
                    hopHeightPerStep = cellSize * 0.28f
                )
                val hopScale = PieceMovementAnimator.hopScaleAt(waypoints, progress, motionScale)
                val isHome = toS >= ChowkaBaraBoard.FINISH_STEP
                val isSafe = destCell in ChowkaBaraBoard.safeCells
                if (isHome || isSafe) {
                    drawMilestonePulse(targetCenter, r, progress, HeritageBoardPalette.BrassBright, isHome, animPrefs)
                } else if (animPrefs.enabled) {
                    drawLandingRipple(targetCenter, r, progress)
                }
                val player = state.players.firstOrNull { it.seatIndex == seat }
                val isMovable = seat == activeSeat && tokenIdx in legalTokenIndices
                if (isMovable) {
                    drawSelectionRing(pos, r * 1.26f * hopScale, HeritageBoardPalette.BrassBright, pulseWave)
                }
                drawSculptedToken(
                    center = pos,
                    radius = r * hopScale,
                    primaryColor = Color(player?.colorToken?.primaryHex ?: 0xFFD6A84B),
                    darkColor = Color(player?.colorToken?.darkHex ?: 0xFF7D5A14),
                    rimColor = Color(0xFFF6E7C1),
                    isSelected = isMovable,
                    airLift = lift
                )
            }
        }
    }
}
