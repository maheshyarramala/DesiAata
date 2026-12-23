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
import com.example.core.animation.CaptureAnimation.drawMilestonePulse
import com.example.core.animation.LocalAnimationPreferences
import com.example.core.animation.PieceMotionType
import com.example.core.animation.PieceMovementAnimator
import com.example.core.animation.rememberActivePulsePhase
import com.example.core.animation.rememberGameAnimationController
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.domain.game.games.alquerque.AlquerqueBoard
import com.example.domain.game.games.alquerque.AlquerqueGameState
import kotlin.math.hypot

@Composable
fun AlquerqueBoardCanvas(
    state: AlquerqueGameState,
    selectedNodeId: String?,
    legalNodes: Set<String>,
    captureNodes: Set<String>,
    interactive: Boolean,
    onNodeTapped: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val animPrefs = LocalAnimationPreferences.current
    val animKey = state.lastMove?.let { "${it.moveNumber}_${it.fromNodeId}_${it.toNodeId}_${it.capturedNodeId}" }
    val baseDuration = if (state.lastMove?.capturedNodeId != null) 340 else 260
    val moveController = rememberGameAnimationController(
        triggerKey = animKey,
        shouldAnimate = state.lastMove != null,
        baseDurationMs = baseDuration
    )

    val currentOnNodeTapped by rememberUpdatedState(onNodeTapped)
    val pulsePhase = rememberActivePulsePhase(
        active = selectedNodeId != null || captureNodes.isNotEmpty() || state.activeChainNodeId != null
    )
    val pulseWave = PieceMovementAnimator.pulseWave(pulsePhase)
    val p0Color = Color(state.players.getOrNull(0)?.colorToken?.primaryHex ?: 0xFFF6F0E4)
    val p0Dark = Color(state.players.getOrNull(0)?.colorToken?.darkHex ?: 0xFF9C8862)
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
                    val pad = minSide * 0.065f
                    val span = minSide - pad * 2f

                    fun nodePos(id: String): Offset? {
                        val n = AlquerqueBoard.nodesById[id] ?: return null
                        return Offset(pad + n.normalizedX * span, pad + n.normalizedY * span)
                    }

                    drawCircle(
                        color = HeritageBoardPalette.BrassBright.copy(alpha = 0.28f),
                        radius = span * 0.065f,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(1.4.dp.toPx())
                    )

                    val edgeStroke = maxOf(2.2.dp.toPx(), span * 0.0075f)
                    AlquerqueBoard.edges.forEach { (a, b) ->
                        val s = nodePos(a) ?: return@forEach
                        val e = nodePos(b) ?: return@forEach
                        drawLine(Color.Black.copy(alpha = 0.42f), Offset(s.x, s.y + 1.6.dp.toPx()), Offset(e.x, e.y + 1.6.dp.toPx()), strokeWidth = edgeStroke * 1.5f, cap = StrokeCap.Round)
                        drawLine(HeritageBoardPalette.BrassMid, s, e, strokeWidth = edgeStroke, cap = StrokeCap.Round)
                        drawLine(HeritageBoardPalette.BrassBright.copy(alpha = 0.5f), Offset(s.x, s.y - 0.5.dp.toPx()), Offset(e.x, e.y - 0.5.dp.toPx()), strokeWidth = edgeStroke * 0.35f, cap = StrokeCap.Round)
                    }

                    val socketR = span * 0.022f
                    AlquerqueBoard.nodes.forEach { node ->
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
                .testTag("board_canvas_ALQUERQUE")
                .semantics {
                    contentDescription = "Alquerque 5x5 diagonal board with ${state.boardOccupancy.size} stones remaining"
                }
                .pointerInput(interactive) {
                    if (!interactive) return@pointerInput
                    detectTapGestures { tap ->
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.065f
                        val span = minSide - pad * 2f
                        val hitRadius = maxOf(48.dp.toPx() * 0.55f, span * 0.075f)
                        var bestId: String? = null
                        var bestDist = Float.MAX_VALUE
                        AlquerqueBoard.nodes.forEach { node ->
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
            val pad = minSide * 0.065f
            val span = minSide - pad * 2f
            val edgeStroke = maxOf(2.2.dp.toPx(), span * 0.0075f)

            fun nodePos(id: String): Offset? {
                val n = AlquerqueBoard.nodesById[id] ?: return null
                return Offset(pad + n.normalizedX * span, pad + n.normalizedY * span)
            }

            val stoneR = span * 0.043f
            val progress = moveController.value
            val motionScale = animPrefs.motionScale()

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
                last.capturedNodeId?.let(::nodePos)?.let { capP ->
                    if (progress < 1f) {
                        val capturedColor = if (last.seatIndex == 0) p1Color else p0Color
                        drawCaptureGhostAndImpact(
                            center = capP,
                            baseRadius = stoneR,
                            progress = progress,
                            pieceColor = capturedColor,
                            preferences = animPrefs
                        )
                    } else {
                        drawCircle(Color(0xFFFF5A52).copy(alpha = 0.58f), radius = span * 0.036f, center = capP, style = Stroke(2.dp.toPx()))
                    }
                }
            }

            val highlightR = span * 0.044f
            val selectedPos = selectedNodeId?.let(::nodePos)
            captureNodes.forEach { id ->
                nodePos(id)?.let { destPos ->
                    if (selectedPos != null) {
                        drawDashedArcPreview(
                            from = selectedPos,
                            to = destPos,
                            liftPx = span * 0.085f,
                            color = Color(0xFFFF5A52),
                            strokeWidth = 2.2.dp.toPx()
                        )
                    }
                    drawSelectionRing(destPos, highlightR * 0.96f, Color(0xFFFF5A52), pulseWave)
                    drawCircle(Color(0xFFFF5A52), radius = highlightR * 0.24f, center = destPos)
                }
            }
            if (selectedNodeId != null) {
                legalNodes.forEach { id -> if (id !in captureNodes) nodePos(id)?.let { drawLegalHalo(it, highlightR, extended.success, 0.95f) } }
            }

            val lastMotionType = if (state.lastMove?.capturedNodeId != null) PieceMotionType.ARC_JUMP else PieceMotionType.SLIDE

            state.boardOccupancy.forEach { (nodeId, seat) ->
                val targetPos = nodePos(nodeId) ?: return@forEach
                val isAnimTarget = state.lastMove?.toNodeId == nodeId && progress < 1f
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

                if (isAnimTarget) {
                    if (state.lastMove.capturedNodeId != null) {
                        drawMilestonePulse(targetPos, stoneR, progress, Color(0xFFFF5A52), false, animPrefs)
                    } else if (animPrefs.enabled) {
                        drawLandingRipple(targetPos, stoneR, progress)
                    }
                }

                val isSelected = selectedNodeId == nodeId
                val isChainActive = state.activeChainNodeId == nodeId
                val scale = if (isAnimTarget) {
                    PieceMovementAnimator.scaleAt(progress, lastMotionType, motionScale)
                } else if (isSelected || isChainActive) 1.07f else 1f

                if (isChainActive) {
                    drawSelectionRing(animCenter, stoneR * 1.38f, Color(0xFFFF5A52), pulseWave)
                }
                if (isSelected) {
                    val haloColor = if (isChainActive) Color(0xFFFF5A52) else HeritageBoardPalette.BrassBright
                    drawSelectionRing(animCenter, stoneR * 1.24f, haloColor, pulseWave)
                }

                drawSculptedToken(
                    center = animCenter,
                    radius = stoneR * scale,
                    primaryColor = if (seat == 0) p0Color else p1Color,
                    darkColor = if (seat == 0) p0Dark else p1Dark,
                    rimColor = HeritageBoardPalette.BrassBright,
                    isSelected = isSelected || isChainActive,
                    airLift = airLift
                )
            }
        }
    }
}
