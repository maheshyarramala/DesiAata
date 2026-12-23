package com.example.feature.traditional.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
    val animPrefs = LocalAnimationPreferences.current
    val badgeLayouts = rememberCountBadgeLayouts()
    val board = remember(ruleset.boardDimension) {
        AshtaChammaBoardCatalog.forDimension(ruleset.boardDimension)
    }
    val dim = board.dimension
    val currentState by rememberUpdatedState(state)
    val currentLegal by rememberUpdatedState(legalTokenIndices)
    val currentBoard by rememberUpdatedState(board)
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
    val innerGateUnlocked = !ruleset.requiresCaptureForInnerRing || (state.capturesBySeat[activeSeat] ?: 0) > 0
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
                    val cellSize = span / dim.toFloat()
                    val mid = dim / 2

                    for (r in 0 until dim) {
                        for (c in 0 until dim) {
                            val cell = AshtaCell(r, c)
                            val tl = Offset(pad + c * cellSize, pad + r * cellSize)
                            val isCenter = r == mid && c == mid
                            val isSafe = cell in board.safeCells
                            val bg = when {
                                isCenter -> Color(0xFFD6A84B)
                                isSafe -> Color(0xFFEBD3A3)
                                (r == 0 || r == dim - 1 || c == 0 || c == dim - 1) -> Color(0xFFF6ECD7)
                                else -> Color(0xFFEFE1C6)
                            }
                            drawRect(bg, topLeft = tl, size = Size(cellSize, cellSize))
                            drawLine(Color.White.copy(alpha = 0.25f), tl, Offset(tl.x + cellSize, tl.y), strokeWidth = 1.dp.toPx())
                            drawRect(
                                Color(0xFF6B280D).copy(alpha = 0.45f),
                                topLeft = tl,
                                size = Size(cellSize, cellSize),
                                style = Stroke(1.2.dp.toPx())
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
                                drawSafeCrossEmblem(tl, cellSize, Color(0xFF8C3B19).copy(alpha = 0.8f))
                            }
                        }
                    }

                    // Faint outer corner chevrons showing counter-clockwise spiral direction
                    val chevColor = Color(0xFF7D5A14).copy(alpha = 0.44f)
                    val chevSize = cellSize * 0.16f
                    val last = dim.toFloat()
                    drawDirectionalChevron(
                        Offset(pad + (last - 0.22f) * cellSize, pad + (last - 0.78f) * cellSize), 0f, -1f, chevSize, chevColor
                    )
                    drawDirectionalChevron(
                        Offset(pad + (last - 0.78f) * cellSize, pad + 0.22f * cellSize), -1f, 0f, chevSize, chevColor
                    )
                    drawDirectionalChevron(
                        Offset(pad + 0.22f * cellSize, pad + 0.78f * cellSize), 0f, 1f, chevSize, chevColor
                    )
                    drawDirectionalChevron(
                        Offset(pad + 0.78f * cellSize, pad + (last - 0.22f) * cellSize), 1f, 0f, chevSize, chevColor
                    )

                    drawRect(
                        color = Color(0xFFB73D2A).copy(alpha = 0.78f),
                        topLeft = Offset(pad + cellSize, pad + cellSize),
                        size = Size(cellSize * (dim - 2), cellSize * (dim - 2)),
                        style = Stroke(2.2.dp.toPx())
                    )
                }
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_ASHTA_CHAMMA")
                .semantics {
                    contentDescription = "Ashta Chamma $dim by $dim courtyard board"
                }
                .pointerInput(interactive) {
                    if (!interactive) return@pointerInput
                    detectTapGestures { tap ->
                        val activeState = currentState
                        val activeLegal = currentLegal
                        val activeBoard = currentBoard
                        if (activeLegal.isEmpty()) return@detectTapGestures
                        val d = activeBoard.dimension
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.048f
                        val cellSize = (minSide - pad * 2f) / d.toFloat()
                        val col = ((tap.x - pad) / cellSize).toInt().coerceIn(0, d - 1)
                        val row = ((tap.y - pad) / cellSize).toInt().coerceIn(0, d - 1)
                        val tapped = AshtaCell(row, col)
                        val seat = activeState.activeSeatIndex
                        val count = activeState.players.size
                        val activeSteps = activeState.tokenSteps[seat].orEmpty()
                        val matching = activeLegal.firstOrNull { idx ->
                            val s = activeSteps.getOrNull(idx) ?: return@firstOrNull false
                            if (s in 0 until activeBoard.finishStep) {
                                activeBoard.getCellAtStep(seat, count, s) == tapped
                            } else false
                        }
                        if (matching != null) {
                            currentOnTokenTapped(matching)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.048f
            val span = minSide - pad * 2f
            val cellSize = span / dim.toFloat()

            val progress = moveController.value
            val motionScale = animPrefs.motionScale()

            fun cellCenterOffset(cell: AshtaCell): Offset =
                Offset(pad + (cell.col + 0.5f) * cellSize, pad + (cell.row + 0.5f) * cellSize)

            // Warm antique-gold Inner Gate unlock border glow once active player earns entry
            if (innerGateUnlocked) {
                drawRect(
                    color = HeritageBoardPalette.BrassBright.copy(alpha = 0.65f),
                    topLeft = Offset(pad + cellSize, pad + cellSize),
                    size = Size(cellSize * (dim - 2), cellSize * (dim - 2)),
                    style = Stroke(2.6.dp.toPx())
                )
            }

            // Fading hop trail along squares traversed on the most recent move
            if (isTokenMove && lastMove != null) {
                val fromS = (lastMove.fromStep ?: 0).coerceAtLeast(0)
                val toS = (lastMove.toStep ?: 0).coerceAtLeast(fromS)
                if (toS > fromS) {
                    val trailPts = (fromS..toS).map { s ->
                        cellCenterOffset(board.getCellAtStep(lastMove.seatIndex, totalPlayers, s))
                    }
                    drawHopTrail(
                        waypoints = trailPts,
                        progress = progress,
                        strokeWidth = maxOf(2.4.dp.toPx(), cellSize * 0.06f)
                    )
                }
            }

            if (isTokenMove && lastMove != null && lastMove.capturedTokens.isNotEmpty() && progress < 1f) {
                val capStep = lastMove.toStep ?: 0
                val capCell = board.getCellAtStep(lastMove.seatIndex, totalPlayers, capStep)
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

            val selectedRoll = if (!state.isAwaitingThrow) state.pendingRollQueue.getOrNull(state.selectedRollIndex) else null
            if (selectedRoll != null && legalTokenIndices.isNotEmpty()) {
                val activeSteps = state.tokenSteps[activeSeat].orEmpty()
                legalTokenIndices.forEach { idx ->
                    val cur = activeSteps.getOrNull(idx) ?: return@forEach
                    val targetStep = (if (cur < 0) 0 else cur + selectedRoll).coerceAtMost(board.finishStep)
                    val destCell = board.getCellAtStep(activeSeat, totalPlayers, targetStep)
                    drawLegalHalo(cellCenterOffset(destCell), cellSize * 0.34f, extended.success, 0.85f)
                }
            }

            val byCell = mutableMapOf<AshtaCell, MutableList<Pair<Int, Int>>>()
            var movingEntry: Triple<Int, Int, AshtaCell>? = null
            state.players.forEach { p ->
                state.tokenSteps[p.seatIndex].orEmpty().forEachIndexed { idx, step ->
                    if (step >= 0) {
                        val cell = board.getCellAtStep(p.seatIndex, totalPlayers, step)
                        val isMoving = isTokenMove &&
                            lastMove != null &&
                            lastMove.seatIndex == p.seatIndex &&
                            lastMove.tokenIndex == idx &&
                            progress < 1f
                        if (isMoving) {
                            movingEntry = Triple(p.seatIndex, idx, cell)
                        } else {
                            byCell.getOrPut(cell) { mutableListOf() }.add(p.seatIndex to idx)
                        }
                    }
                }
            }

            byCell.forEach { (cell, list) ->
                val cellCenter = cellCenterOffset(cell)
                val seatGroups = list.groupBy { it.first }.entries.toList()
                val r = if (seatGroups.size <= 1) cellSize * 0.275f else cellSize * 0.17f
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

            movingEntry?.let { (seat, tokenIdx, destCell) ->
                val targetCenter = cellCenterOffset(destCell)
                val r = cellSize * 0.275f
                val fromS = lastMove?.fromStep ?: -1
                val toS = lastMove?.toStep ?: 0
                val waypoints = if (fromS < 0) {
                    listOf(
                        cellCenterOffset(board.getCellAtStep(seat, totalPlayers, 0)),
                        targetCenter
                    )
                } else {
                    buildList {
                        for (s in fromS..toS) {
                            add(cellCenterOffset(board.getCellAtStep(seat, totalPlayers, s)))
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
                val isHome = toS >= board.finishStep
                val isSafe = destCell in board.safeCells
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
