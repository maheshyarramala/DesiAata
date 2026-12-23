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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.animation.CaptureAnimation.drawCaptureGhostAndImpact
import com.example.core.animation.LocalAnimationPreferences
import com.example.core.animation.PieceMotionType
import com.example.core.animation.PieceMovementAnimator
import com.example.core.animation.rememberActivePulsePhase
import com.example.core.animation.rememberGameAnimationController
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.domain.game.games.navakankari.NavakankariActionType
import com.example.domain.game.games.navakankari.NavakankariBoard
import com.example.domain.game.games.navakankari.NavakankariGameState
import kotlin.math.hypot

@Composable
fun NavakankariBoardCanvas(
    state: NavakankariGameState,
    selectedNodeId: String?,
    legalNodes: Set<String>,
    captureNodes: Set<String>,
    interactive: Boolean,
    onNodeTapped: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val animPrefs = LocalAnimationPreferences.current
    val animKey = state.lastMove?.let { "${it.moveNumber}_${it.actionType}_${it.fromNodeId}_${it.toNodeId}" }
    val baseDuration = when (state.lastMove?.actionType) {
        NavakankariActionType.FLY -> 360
        NavakankariActionType.PLACE -> 240
        NavakankariActionType.CAPTURE -> 280
        else -> 270
    }
    val moveController = rememberGameAnimationController(
        triggerKey = animKey,
        shouldAnimate = state.lastMove != null,
        baseDurationMs = baseDuration
    )

    val currentOnNodeTapped by rememberUpdatedState(onNodeTapped)
    val pulsePhase = rememberActivePulsePhase(active = selectedNodeId != null || captureNodes.isNotEmpty())
    val pulseWave = PieceMovementAnimator.pulseWave(pulsePhase)
    val p0Color = Color(state.players.getOrNull(0)?.colorToken?.primaryHex ?: 0xFFD6A84B)
    val p0Dark = Color(state.players.getOrNull(0)?.colorToken?.darkHex ?: 0xFF7D5A14)
    val p1Color = Color(state.players.getOrNull(1)?.colorToken?.primaryHex ?: 0xFFC47C42)
    val p1Dark = Color(state.players.getOrNull(1)?.colorToken?.darkHex ?: 0xFF6B280D)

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
                    val pad = minSide * 0.055f
                    val span = minSide - pad * 2f

                    fun nodePos(id: String): Offset? {
                        val n = NavakankariBoard.nodesById[id] ?: return null
                        return Offset(pad + n.normalizedX * span, pad + n.normalizedY * span)
                    }

                    drawLotusMandala(
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = span * 0.115f,
                        petalColor = HeritageBoardPalette.BrassBright.copy(alpha = 0.24f),
                        accentColor = HeritageBoardPalette.BrassBright.copy(alpha = 0.54f),
                        petalCount = 8
                    )

                    val edgeStroke = maxOf(2.2.dp.toPx(), span * 0.0075f)
                    NavakankariBoard.edges.forEach { (a, b) ->
                        val s = nodePos(a) ?: return@forEach
                        val e = nodePos(b) ?: return@forEach
                        drawLine(Color.Black.copy(alpha = 0.42f), Offset(s.x, s.y + 1.6.dp.toPx()), Offset(e.x, e.y + 1.6.dp.toPx()), strokeWidth = edgeStroke * 1.5f, cap = StrokeCap.Round)
                        drawLine(HeritageBoardPalette.BrassMid, s, e, strokeWidth = edgeStroke, cap = StrokeCap.Round)
                        drawLine(HeritageBoardPalette.BrassBright.copy(alpha = 0.5f), Offset(s.x, s.y - 0.5.dp.toPx()), Offset(e.x, e.y - 0.5.dp.toPx()), strokeWidth = edgeStroke * 0.35f, cap = StrokeCap.Round)
                    }

                    val socketR = span * 0.022f
                    NavakankariBoard.nodes.forEach { node ->
                        val pos = nodePos(node.id) ?: return@forEach
                        drawCircle(Color.Black.copy(alpha = 0.45f), radius = socketR * 1.2f, center = Offset(pos.x, pos.y + 0.8.dp.toPx()))
                        drawCircle(Color(0xFF2B170A), radius = socketR * 1.1f, center = pos)
                        drawCircle(HeritageBoardPalette.BrassBright.copy(alpha = 0.78f), radius = socketR, center = pos, style = Stroke(1.4.dp.toPx()))
                        drawCircle(Color(0xFF4A2A14), radius = socketR * 0.42f, center = pos)
                    }
                }
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_canvas_NAVAKANKARI")
                .semantics {
                    contentDescription = "Navakankari 24-point three-ring board with ${state.boardOccupancy.size} stones placed"
                }
                .pointerInput(interactive) {
                    if (!interactive) return@pointerInput
                    detectTapGestures { tap ->
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.055f
                        val span = minSide - pad * 2f
                        val hitRadius = maxOf(48.dp.toPx() * 0.55f, span * 0.07f)
                        var bestId: String? = null
                        var bestDist = Float.MAX_VALUE
                        NavakankariBoard.nodes.forEach { node ->
                            val cx = pad + node.normalizedX * span
                            val cy = pad + node.normalizedY * span
                            val d = hypot(tap.x - cx, tap.y - cy)
                            if (d < bestDist) {
                                bestDist = d
                                bestId = node.id
                            }
                        }
                        if (bestId != null && bestDist <= hitRadius) {
                            currentOnNodeTapped(bestId)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.055f
            val span = minSide - pad * 2f
            val edgeStroke = maxOf(2.2.dp.toPx(), span * 0.0075f)

            fun nodePos(id: String): Offset? {
                val n = NavakankariBoard.nodesById[id] ?: return null
                return Offset(pad + n.normalizedX * span, pad + n.normalizedY * span)
            }

            val progress = moveController.value
            val stoneR = span * 0.042f
            val motionScale = animPrefs.motionScale()

            // Animated mill formation golden highlight bar with soft outer glow
            state.lastFormedMills.forEach { line ->
                if (line.size == 3) {
                    val pA = nodePos(line[0])
                    val pC = nodePos(line[2])
                    if (pA != null && pC != null) {
                        val pulseAlpha = if (animPrefs.enabled && progress < 1f) {
                            0.55f + 0.4f * (1f - progress)
                        } else 0.85f
                        val widthMul = if (animPrefs.enabled && progress < 1f) {
                            2.5f + 1.4f * (1f - progress) * motionScale
                        } else 2.5f
                        drawLine(Color(0xFFFFD56B).copy(alpha = pulseAlpha * 0.28f), pA, pC, strokeWidth = edgeStroke * (widthMul + 2.4f), cap = StrokeCap.Round)
                        drawLine(Color(0xFFFFD56B).copy(alpha = pulseAlpha), pA, pC, strokeWidth = edgeStroke * widthMul, cap = StrokeCap.Round)
                    }
                }
            }

            state.lastMove?.let { last ->
                val fromP = last.fromNodeId?.let(::nodePos)
                val toP = nodePos(last.toNodeId)
                if (fromP != null && toP != null) {
                    val wakeEnd = if (progress < 1f) {
                        Offset(fromP.x + (toP.x - fromP.x) * progress, fromP.y + (toP.y - fromP.y) * progress)
                    } else toP
                    drawLine(
                        HeritageBoardPalette.BrassBright.copy(alpha = if (progress < 1f) 0.62f else 0.28f),
                        fromP,
                        wakeEnd,
                        strokeWidth = edgeStroke * 1.9f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(HeritageBoardPalette.BrassBright.copy(alpha = if (progress < 1f) 0.48f else 0.24f), radius = span * 0.016f, center = fromP)
                }
                if (last.actionType == NavakankariActionType.CAPTURE && toP != null && progress < 1f) {
                    val capturedSeatColor = if (last.seatIndex == 0) p1Color else p0Color
                    drawCaptureGhostAndImpact(
                        center = toP,
                        baseRadius = stoneR,
                        progress = progress,
                        pieceColor = capturedSeatColor,
                        preferences = animPrefs
                    )
                }
            }

            // Show crisp minimal capture rings, flying preview arcs & selected-only move dots
            val highlightR = span * 0.042f
            captureNodes.forEach { id ->
                nodePos(id)?.let {
                    drawSelectionRing(it, highlightR * 0.94f, Color(0xFFFF5A52), pulseWave)
                    drawCircle(Color(0xFFFF5A52), radius = highlightR * 0.22f, center = it)
                }
            }
            if (selectedNodeId != null) {
                val activeSeat = state.activeSeatIndex
                val isFlyingMode = (state.piecesToPlace[activeSeat] ?: 0) == 0 &&
                    state.boardOccupancy.count { it.value == activeSeat } == 3
                val selectedPos = nodePos(selectedNodeId)
                if (isFlyingMode && selectedPos != null) {
                    legalNodes.asSequence().filter { it !in captureNodes }.take(6).forEach { id ->
                        nodePos(id)?.let { dest ->
                            drawDashedArcPreview(
                                from = selectedPos,
                                to = dest,
                                liftPx = span * 0.08f,
                                color = extended.success.copy(alpha = 0.72f),
                                strokeWidth = 1.9.dp.toPx()
                            )
                        }
                    }
                }
                legalNodes.forEach { id -> if (id !in captureNodes) nodePos(id)?.let { drawLegalHalo(it, highlightR, extended.success, 0.95f) } }
            }

            val lastMotionType = when (state.lastMove?.actionType) {
                NavakankariActionType.FLY -> PieceMotionType.FLYING
                NavakankariActionType.PLACE -> PieceMotionType.DROP_IN
                else -> PieceMotionType.SLIDE
            }

            state.boardOccupancy.forEach { (nodeId, seat) ->
                val targetPos = nodePos(nodeId) ?: return@forEach
                val isAnimTarget = state.lastMove?.toNodeId == nodeId &&
                    state.lastMove.actionType != NavakankariActionType.CAPTURE &&
                    progress < 1f
                val animFromId = if (isAnimTarget) state.lastMove.fromNodeId else null
                val animCenter = if (animFromId != null) {
                    val startPos = nodePos(animFromId)
                    if (startPos != null) {
                        PieceMovementAnimator.positionAt(
                            from = startPos,
                            to = targetPos,
                            progress = progress,
                            motionType = lastMotionType,
                            motionScale = motionScale
                        )
                    } else targetPos
                } else targetPos

                val airLift = if (isAnimTarget) {
                    PieceMovementAnimator.airLiftAt(progress, lastMotionType, span, motionScale)
                } else 0f

                if (isAnimTarget && animPrefs.enabled) {
                    drawLandingRipple(targetPos, stoneR, progress)
                }

                val isSelected = selectedNodeId == nodeId
                val animScale = if (isAnimTarget) {
                    PieceMovementAnimator.scaleAt(progress, lastMotionType, motionScale)
                } else if (isSelected) 1.07f else 1f
                if (isSelected) {
                    drawSelectionRing(animCenter, stoneR * 1.24f, HeritageBoardPalette.BrassBright, pulseWave)
                }
                drawSculptedToken(
                    center = animCenter,
                    radius = stoneR * animScale,
                    primaryColor = if (seat == 0) p0Color else p1Color,
                    darkColor = if (seat == 0) p0Dark else p1Dark,
                    rimColor = Color(0xFFF6E7C1),
                    isSelected = isSelected,
                    airLift = airLift
                )
            }
        }
    }
}
