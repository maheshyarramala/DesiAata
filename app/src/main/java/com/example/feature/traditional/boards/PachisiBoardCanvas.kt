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
        baseDurationMs = if (lastMove?.capturedTokens?.isNotEmpty() == true) 390 else 330
    )

    val grid = PachisiBoard.GRID_SIZE
    val totalPlayers = state.players.size
    val activeSeat = state.activeSeatIndex
    val pulsePhase = rememberActivePulsePhase(active = legalTokenIndices.isNotEmpty())
    val pulseWave = PieceMovementAnimator.pulseWave(pulsePhase)

    Tabletop3DBoardFrame(
        inlayColor = Color(0xFFD6A84B),
        cabinetEdgeColor = Color(0xFF0D1524),
        cabinetTopHighlight = Color(0xFF2B4166),
        modifier = modifier
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .cachedBoardSurface(
                    woodLight = Color(0xFF203252),
                    woodDark = Color(0xFF121C2E),
                    inlayColor = Color(0xFFD6A84B),
                    drawWoodGrain = false,
                    drawCornerMedallions = true
                ) {
                    val minSide = minOf(size.width, size.height)
                    val pad = minSide * 0.04f
                    val span = minSide - pad * 2f
                    val cellSize = span / grid.toFloat()

                    val cornerSize = cellSize * 7.2f
                    val cornerInset = pad + cellSize * 0.3f
                    listOf(
                        Offset(cornerInset, cornerInset),
                        Offset(size.width - cornerInset - cornerSize, cornerInset),
                        Offset(cornerInset, size.height - cornerInset - cornerSize),
                        Offset(size.width - cornerInset - cornerSize, size.height - cornerInset - cornerSize)
                    ).forEach { tl ->
                        drawRect(Color(0xFF1B2C49), topLeft = tl, size = Size(cornerSize, cornerSize))
                        drawRect(Color(0xFFD6A84B).copy(alpha = 0.28f), topLeft = tl, size = Size(cornerSize, cornerSize), style = Stroke(1.dp.toPx()))
                        drawLotusMandala(
                            center = Offset(tl.x + cornerSize / 2f, tl.y + cornerSize / 2f),
                            radius = cornerSize * 0.28f,
                            petalColor = Color(0xFFD6A84B).copy(alpha = 0.14f),
                            accentColor = Color(0xFFD6A84B).copy(alpha = 0.28f),
                            petalCount = 8
                        )
                    }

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
                                isCastle -> Color(0xFFE7BF66)
                                isCenterReturn -> Color(0xFFE6CFA4)
                                (r + c) % 2 == 0 -> Color(0xFFF6ECD7)
                                else -> Color(0xFFECDEC0)
                            }
                            drawRect(bg, topLeft = tl, size = Size(cellSize, cellSize))
                            drawRect(Color(0xFF5D3D1A).copy(alpha = 0.45f), topLeft = tl, size = Size(cellSize, cellSize), style = Stroke(0.8.dp.toPx()))
                            if (isCastle) {
                                drawSafeCrossEmblem(tl, cellSize, Color(0xFF8C3B19))
                            }
                        }
                    }

                    val centerTL = Offset(pad + 8 * cellSize, pad + 8 * cellSize)
                    drawRect(Color(0xFFD6A84B), topLeft = centerTL, size = Size(cellSize * 3f, cellSize * 3f))
                    drawLotusMandala(
                        center = Offset(centerTL.x + cellSize * 1.5f, centerTL.y + cellSize * 1.5f),
                        radius = cellSize * 1.32f,
                        petalColor = Color(0xFFFAF0D8),
                        accentColor = Color(0xFF8C3B19),
                        petalCount = 8
                    )
                    drawRect(Color(0xFF7D5A14), topLeft = centerTL, size = Size(cellSize * 3f, cellSize * 3f), style = Stroke(2.dp.toPx()))
                }
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_PACHISI")
                .semantics {
                    contentDescription = "Pachisi royal four-arm cross cloth board with 12 Chira castles"
                }
                .pointerInput(interactive) {
                    if (!interactive) return@pointerInput
                    detectTapGestures { tap ->
                        val activeState = currentState
                        val activeLegal = currentLegal
                        if (activeLegal.isEmpty()) return@detectTapGestures
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.04f
                        val cellSize = (minSide - pad * 2f) / grid.toFloat()
                        val col = ((tap.x - pad) / cellSize).toInt().coerceIn(0, grid - 1)
                        val row = ((tap.y - pad) / cellSize).toInt().coerceIn(0, grid - 1)
                        val tapped = PachisiCell(row, col)
                        val seat = activeState.activeSeatIndex
                        val count = activeState.players.size
                        val activeSteps = activeState.tokenSteps[seat].orEmpty()
                        val matching = activeLegal.firstOrNull { idx ->
                            val s = activeSteps.getOrNull(idx) ?: return@firstOrNull false
                            if (s >= 0) {
                                PachisiBoard.getCellAtStep(seat, count, s) == tapped
                            } else {
                                tapped in PachisiBoard.charkoniCells
                            }
                        }
                        if (matching != null) {
                            currentOnTokenTapped(matching)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.04f
            val span = minSide - pad * 2f
            val cellSize = span / grid.toFloat()

            val progress = moveController.value
            val motionScale = animPrefs.motionScale()

            fun cellCenterOffset(cell: PachisiCell): Offset =
                Offset(pad + (cell.col + 0.5f) * cellSize, pad + (cell.row + 0.5f) * cellSize)

            // Fading hop trail along squares traversed on the most recent move
            if (isTokenMove && lastMove != null) {
                val fromS = (lastMove.fromStep ?: 0).coerceAtLeast(0)
                val toS = (lastMove.toStep ?: 0).coerceAtLeast(fromS)
                if (toS > fromS) {
                    val trailPts = (fromS..toS).map { s ->
                        cellCenterOffset(PachisiBoard.getCellAtStep(lastMove.seatIndex, totalPlayers, s))
                    }
                    drawHopTrail(
                        waypoints = trailPts,
                        progress = progress,
                        strokeWidth = maxOf(1.8.dp.toPx(), cellSize * 0.11f)
                    )
                }
            }

            if (isTokenMove && lastMove != null && lastMove.capturedTokens.isNotEmpty() && progress < 1f) {
                val capStep = lastMove.toStep ?: 0
                val capCell = PachisiBoard.getCellAtStep(lastMove.seatIndex, totalPlayers, capStep)
                val capturedSeat = lastMove.capturedTokens.first().first
                val capturedColor = Color(
                    state.players.firstOrNull { it.seatIndex == capturedSeat }?.colorToken?.primaryHex ?: 0xFFE0522B
                )
                drawCaptureGhostAndImpact(
                    center = cellCenterOffset(capCell),
                    baseRadius = cellSize * 0.34f,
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
                    val targetStep = (if (s < 0) 0 else s + pending).coerceAtMost(PachisiBoard.FINISH_STEP)
                    val destCell = PachisiBoard.getCellAtStep(activeSeat, totalPlayers, targetStep)
                    drawLegalHalo(cellCenterOffset(destCell), cellSize * 0.48f, extended.success, 0.85f)
                }
            }

            val byCell = mutableMapOf<PachisiCell, MutableList<Pair<Int, Int>>>()
            var movingEntry: Triple<Int, Int, PachisiCell>? = null
            state.players.forEach { p ->
                state.tokenSteps[p.seatIndex].orEmpty().forEachIndexed { idx, step ->
                    if (step >= 0) {
                        val cell = PachisiBoard.getCellAtStep(p.seatIndex, totalPlayers, step)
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
            val boardCenter = Offset(size.width / 2f, size.height / 2f)
            byCell.forEach { (cell, list) ->
                val cellCenter = cellCenterOffset(cell)
                val seatGroups = list.groupBy { it.first }.entries.toList()
                val r = if (seatGroups.size <= 1) cellSize * 0.36f else cellSize * 0.24f
                seatGroups.forEachIndexed { groupIdx, (seat, seatTokens) ->
                    val offset = if (seatGroups.size == 1) Offset.Zero else {
                        val ox = if (groupIdx % 2 == 0) -r * 0.88f else r * 0.88f
                        val oy = if ((groupIdx / 2) % 2 == 0) -r * 0.72f else r * 0.72f
                        Offset(ox, oy)
                    }
                    val center = cellCenter + offset
                    val player = state.players.firstOrNull { it.seatIndex == seat }
                    val isMovable = seat == activeSeat && seatTokens.any { it.second in legalTokenIndices }
                    if (isMovable) {
                        drawSelectionRing(center, r * 1.32f, HeritageBoardPalette.BrassBright, pulseWave)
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
                            center = Offset(center.x + r * 0.72f, center.y - r * 0.72f),
                            radius = maxOf(7.5.dp.toPx(), r * 0.48f),
                            count = seatTokens.size,
                            layouts = badgeLayouts
                        )
                    }
                }
            }

            movingEntry?.let { (seat, tokenIdx, destCell) ->
                val targetCenter = cellCenterOffset(destCell)
                val r = cellSize * 0.36f
                val fromS = lastMove?.fromStep ?: -1
                val toS = lastMove?.toStep ?: 0
                val waypoints = if (fromS < 0) {
                    listOf(boardCenter, targetCenter)
                } else {
                    buildList {
                        for (s in fromS..toS) {
                            add(cellCenterOffset(PachisiBoard.getCellAtStep(seat, totalPlayers, s)))
                        }
                    }.let { pts ->
                        if (pts.size >= 2) pts.dropLast(1) + targetCenter else listOf(targetCenter)
                    }
                }
                val (pos, lift) = PieceMovementAnimator.positionAlongPath(
                    waypoints = waypoints,
                    progress = progress,
                    motionScale = motionScale,
                    hopHeightPerStep = cellSize * 0.30f
                )
                val hopScale = PieceMovementAnimator.hopScaleAt(waypoints, progress, motionScale)
                val isHome = toS >= PachisiBoard.FINISH_STEP
                val isSafe = destCell in PachisiBoard.castleSafeCells
                if (isHome || isSafe) {
                    drawMilestonePulse(targetCenter, r, progress, HeritageBoardPalette.BrassBright, isHome, animPrefs)
                } else if (animPrefs.enabled) {
                    drawLandingRipple(targetCenter, r, progress)
                }
                val player = state.players.firstOrNull { it.seatIndex == seat }
                val isMovable = seat == activeSeat && tokenIdx in legalTokenIndices
                if (isMovable) {
                    drawSelectionRing(pos, r * 1.32f * hopScale, HeritageBoardPalette.BrassBright, pulseWave)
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
