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

    val grid = PagadeBoard.GRID_SIZE
    val totalPlayers = state.players.size
    val activeSeat = state.activeSeatIndex
    val pulsePhase = rememberActivePulsePhase(active = legalTokenIndices.isNotEmpty())
    val pulseWave = PieceMovementAnimator.pulseWave(pulsePhase)

    Tabletop3DBoardFrame(
        inlayColor = Color(0xFFD6A84B),
        cabinetEdgeColor = Color(0xFF1F0D0B),
        cabinetTopHighlight = Color(0xFF633028),
        modifier = modifier
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .cachedBoardSurface(
                    woodLight = Color(0xFF4B231D),
                    woodDark = Color(0xFF28120F),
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
                        drawRect(Color(0xFF391915), topLeft = tl, size = Size(cornerSize, cornerSize))
                        drawRect(Color(0xFFD6A84B).copy(alpha = 0.25f), topLeft = tl, size = Size(cornerSize, cornerSize), style = Stroke(1.dp.toPx()))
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
                                drawLotusMandala(
                                    center = Offset(tl.x + cellSize * 0.5f, tl.y + cellSize * 0.5f),
                                    radius = cellSize * 0.4f,
                                    petalColor = Color(0xFFB73D2A).copy(alpha = 0.72f),
                                    accentColor = Color(0xFF6B280D),
                                    petalCount = 6
                                )
                            }
                        }
                    }

                    val maneTL = Offset(pad + 8 * cellSize, pad + 8 * cellSize)
                    drawRect(Color(0xFFD6A84B), topLeft = maneTL, size = Size(cellSize * 3f, cellSize * 3f))
                    drawLotusMandala(
                        center = Offset(maneTL.x + cellSize * 1.5f, maneTL.y + cellSize * 1.5f),
                        radius = cellSize * 1.32f,
                        petalColor = Color(0xFFFAF0D8),
                        accentColor = Color(0xFF8C3B19),
                        petalCount = 8
                    )
                    drawRect(Color(0xFF7D5A14), topLeft = maneTL, size = Size(cellSize * 3f, cellSize * 3f), style = Stroke(2.dp.toPx()))
                }
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_PAGADE")
                .semantics {
                    contentDescription = "Pagade Karnataka Chaupar cross board with 8 Katte flower castles"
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
                        val tapped = PagadeCell(row, col)
                        val seat = activeState.activeSeatIndex
                        val count = activeState.players.size
                        val activeSteps = activeState.tokenSteps[seat].orEmpty()
                        val matching = activeLegal.firstOrNull { idx ->
                            val s = activeSteps.getOrNull(idx) ?: return@firstOrNull false
                            if (s >= 0) {
                                PagadeBoard.getCellAtStep(seat, count, s) == tapped
                            } else false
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

            fun cellCenterOffset(cell: PagadeCell): Offset =
                Offset(pad + (cell.col + 0.5f) * cellSize, pad + (cell.row + 0.5f) * cellSize)

            // Fading hop trail along squares traversed on the most recent move
            if (isTokenMove && lastMove != null) {
                val fromS = (lastMove.fromStep ?: 0).coerceAtLeast(0)
                val toS = (lastMove.toStep ?: 0).coerceAtLeast(fromS)
                if (toS > fromS) {
                    val trailPts = (fromS..toS).map { s ->
                        cellCenterOffset(PagadeBoard.getCellAtStep(lastMove.seatIndex, totalPlayers, s))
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
                val capCell = PagadeBoard.getCellAtStep(lastMove.seatIndex, totalPlayers, capStep)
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
                    drawLegalHalo(cellCenterOffset(dest), cellSize * 0.48f, extended.success, 0.85f)
                }
            }

            val byCell = mutableMapOf<PagadeCell, MutableList<Pair<Int, Int>>>()
            var movingEntry: Triple<Int, Int, PagadeCell>? = null
            state.players.forEach { p ->
                state.tokenSteps[p.seatIndex].orEmpty().forEachIndexed { idx, step ->
                    if (step >= 0) {
                        val cell = PagadeBoard.getCellAtStep(p.seatIndex, totalPlayers, step)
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
                val hasJodi = list.groupBy { it.first }.any { it.value.size >= 2 } && !(cell.row in 8..10 && cell.col in 8..10)
                if (hasJodi) {
                    // Refined double-stroke antique-gold shield halo marking protected Jodi pairs
                    drawCircle(Color(0xFFF4C56A).copy(alpha = 0.22f), radius = cellSize * 0.50f, center = cellCenter)
                    drawCircle(Color(0xFFF4C56A).copy(alpha = 0.90f), radius = cellSize * 0.46f, center = cellCenter, style = Stroke(1.8.dp.toPx()))
                    drawCircle(Color(0xFFFFF2C6).copy(alpha = 0.55f), radius = cellSize * 0.40f, center = cellCenter, style = Stroke(0.9.dp.toPx()))
                }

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
                            add(cellCenterOffset(PagadeBoard.getCellAtStep(seat, totalPlayers, s)))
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
                val isHome = toS >= PagadeBoard.FINISH_STEP
                val isSafe = destCell in PagadeBoard.flowerSafeCells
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
