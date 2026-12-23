package com.example.feature.pulimeka.play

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.feature.traditional.boards.HeritageBoardPalette
import com.example.feature.traditional.boards.Tabletop3DBoardFrame
import com.example.feature.traditional.boards.cachedBoardSurface
import com.example.feature.traditional.boards.drawDashedArcPreview
import com.example.feature.traditional.boards.drawLandingRipple
import com.example.feature.traditional.boards.drawLegalHalo
import com.example.feature.traditional.boards.drawSelectionRing
import kotlin.math.hypot

@Composable
fun PuliMekaBoardCanvas(
    topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
    boardOccupancy: Map<String, PuliMekaPieceType>,
    selectedNodeId: String?,
    legalDestinations: Set<String>,
    captureDestinations: Set<String>,
    lastMove: PuliMekaMove?,
    interactive: Boolean,
    onNodeTapped: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val animPrefs = LocalAnimationPreferences.current
    val lastAnimatedMoveKey = lastMove?.let { "${it.moveNumber}_${it.fromNodeId}_${it.toNodeId}_${it.capturedNodeId}" }
    val moveDurationMs = when {
        lastMove == null -> 0
        lastMove.capturedNodeId != null -> 340
        lastMove.moveType == PuliMekaMoveType.PLACE_GOAT -> 240
        else -> 280
    }
    val moveController = rememberGameAnimationController(
        triggerKey = lastAnimatedMoveKey,
        shouldAnimate = lastMove != null,
        baseDurationMs = moveDurationMs
    )
    val nodeMap = remember(topology) { topology.nodes.associateBy { it.id } }
    val goatHornsPath = remember { Path() }
    val pulsePhase = rememberActivePulsePhase(active = selectedNodeId != null)
    val pulseWave = PieceMovementAnimator.pulseWave(pulsePhase)

    val currentOnNodeTapped by rememberUpdatedState(onNodeTapped)
    val currentTopology by rememberUpdatedState(topology)

    val tigerLacquer = Color(0xFFC23B1B)
    val tigerDeep = Color(0xFF5A1607)
    val tigerGold = HeritageBoardPalette.BrassBright
    val goatIvory = Color(0xFFFBF5E8)
    val goatRim = Color(0xFFC6973E)
    val captureHighlight = Color(0xFFFF5A52)
    val legalHighlight = extended.success

    Tabletop3DBoardFrame(
        inlayColor = HeritageBoardPalette.BrassBright,
        modifier = modifier
    ) {
        // Layer 1: Warm honey-walnut teak surface with engraved brass channels & carved wells (cached once)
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
                    val boardSpan = minSide - (pad * 2f)

                    fun nodeOffset(nodeId: String): Offset? {
                        val node = topology.getNode(nodeId) ?: return null
                        return Offset(
                            x = pad + node.normalizedX * boardSpan,
                            y = pad + node.normalizedY * boardSpan
                        )
                    }

                    val edgeStroke = maxOf(2.4.dp.toPx(), boardSpan * 0.008f)
                    topology.edges.forEach { edge ->
                        val start = nodeOffset(edge.fromNodeId) ?: return@forEach
                        val end = nodeOffset(edge.toNodeId) ?: return@forEach
                        // Deep carved shadow groove
                        drawLine(
                            color = Color.Black.copy(alpha = 0.44f),
                            start = Offset(start.x, start.y + 1.8.dp.toPx()),
                            end = Offset(end.x, end.y + 1.8.dp.toPx()),
                            strokeWidth = edgeStroke * 1.55f,
                            cap = StrokeCap.Round
                        )
                        // Burnished brass bar
                        drawLine(
                            color = HeritageBoardPalette.BrassMid,
                            start = start,
                            end = end,
                            strokeWidth = edgeStroke,
                            cap = StrokeCap.Round
                        )
                        // Top specular glint line along brass inlay
                        drawLine(
                            color = HeritageBoardPalette.BrassBright.copy(alpha = 0.55f),
                            start = Offset(start.x, start.y - 0.5.dp.toPx()),
                            end = Offset(end.x, end.y - 0.5.dp.toPx()),
                            strokeWidth = edgeStroke * 0.35f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Recessed circular stone sockets — clean & serene even with zero hint overlays
                    val socketRadius = boardSpan * 0.024f
                    topology.nodes.forEach { node ->
                        val pos = nodeOffset(node.id) ?: return@forEach
                        drawCircle(Color.Black.copy(alpha = 0.48f), radius = socketRadius * 1.24f, center = Offset(pos.x, pos.y + 0.8.dp.toPx()))
                        drawCircle(Color(0xFF2B170A), radius = socketRadius * 1.1f, center = pos)
                        drawCircle(HeritageBoardPalette.BrassBright.copy(alpha = 0.78f), radius = socketRadius, center = pos, style = Stroke(1.4.dp.toPx()))
                        drawCircle(Color(0xFF4A2A14), radius = socketRadius * 0.42f, center = pos)
                    }
                }
        )

        // Layer 2: Dynamic 3D sculpted pieces, parabolic jump arcs, ripples & clean selected-only hints
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("puli_meka_board_canvas")
                .semantics {
                    contentDescription =
                        "Puli Meka board with ${boardOccupancy.count { it.value == PuliMekaPieceType.TIGER }} tigers and ${boardOccupancy.count { it.value == PuliMekaPieceType.GOAT }} goats placed"
                }
                .pointerInput(interactive) {
                    if (!interactive) return@pointerInput
                    detectTapGestures { tapOffset ->
                        val activeTopology = currentTopology
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.048f
                        val boardSpan = minSide - (pad * 2f)
                        val hitRadius = maxOf(48.dp.toPx() * 0.55f, boardSpan * 0.075f)

                        var nearestId: String? = null
                        var nearestDist = Float.MAX_VALUE
                        activeTopology.nodes.forEach { node ->
                            val cx = pad + node.normalizedX * boardSpan
                            val cy = pad + node.normalizedY * boardSpan
                            val dist = hypot(tapOffset.x - cx, tapOffset.y - cy)
                            if (dist < nearestDist) {
                                nearestDist = dist
                                nearestId = node.id
                            }
                        }
                        if (nearestId != null && nearestDist <= hitRadius) {
                            currentOnNodeTapped(nearestId)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.048f
            val boardSpan = minSide - (pad * 2f)
            val edgeStroke = maxOf(2.4.dp.toPx(), boardSpan * 0.008f)

            fun nodeOffset(nodeId: String): Offset? {
                val node = nodeMap[nodeId] ?: return null
                return Offset(
                    x = pad + node.normalizedX * boardSpan,
                    y = pad + node.normalizedY * boardSpan
                )
            }

            // Subtle last move trail + animated capture ghost removal
            val progress = moveController.value
            val pieceRadius = boardSpan * 0.052f
            if (lastMove != null) {
                val toPos = nodeOffset(lastMove.toNodeId)
                val fromPos = lastMove.fromNodeId?.let { nodeOffset(it) }
                if (fromPos != null && toPos != null) {
                    val wakeEnd = if (progress < 1f) {
                        Offset(
                            fromPos.x + (toPos.x - fromPos.x) * progress,
                            fromPos.y + (toPos.y - fromPos.y) * progress
                        )
                    } else toPos
                    drawLine(
                        color = tigerGold.copy(alpha = if (progress < 1f) 0.62f else 0.30f),
                        start = fromPos,
                        end = wakeEnd,
                        strokeWidth = edgeStroke * 1.9f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(tigerGold.copy(alpha = if (progress < 1f) 0.48f else 0.28f), radius = boardSpan * 0.018f, center = fromPos)
                }
                if (lastMove.capturedNodeId != null) {
                    nodeOffset(lastMove.capturedNodeId)?.let { capturedPos ->
                        if (progress < 1f) {
                            drawCaptureGhostAndImpact(
                                center = capturedPos,
                                baseRadius = pieceRadius * 0.88f,
                                progress = progress,
                                pieceColor = goatIvory,
                                preferences = animPrefs
                            )
                        } else {
                            drawCircle(captureHighlight.copy(alpha = 0.55f), radius = boardSpan * 0.032f, center = capturedPos, style = Stroke(2.dp.toPx()))
                        }
                    }
                }
            }

            // Show crisp minimal target shapes ONLY when a piece is selected to move (non-color distinction: solid dot vs thick capture ring + dashed leap arc)
            if (selectedNodeId != null) {
                val dotRadius = boardSpan * 0.044f
                val selectedPos = nodeOffset(selectedNodeId)
                captureDestinations.forEach { nodeId ->
                    nodeOffset(nodeId)?.let { destPos ->
                        if (selectedPos != null) {
                            drawDashedArcPreview(
                                from = selectedPos,
                                to = destPos,
                                liftPx = boardSpan * 0.085f,
                                color = captureHighlight,
                                strokeWidth = 2.2.dp.toPx()
                            )
                        }
                        drawSelectionRing(destPos, dotRadius * 0.96f, captureHighlight, pulseWave)
                        drawCircle(captureHighlight, radius = dotRadius * 0.24f, center = destPos)
                    }
                }
                legalDestinations.forEach { nodeId ->
                    if (nodeId !in captureDestinations) {
                        nodeOffset(nodeId)?.let { drawLegalHalo(it, dotRadius, legalHighlight, 0.95f) }
                    }
                }
            }

            val motionScale = animPrefs.motionScale()
            val lastMotionType = when {
                lastMove == null -> PieceMotionType.SLIDE
                lastMove.moveType == PuliMekaMoveType.PLACE_GOAT -> PieceMotionType.DROP_IN
                lastMove.capturedNodeId != null -> PieceMotionType.ARC_JUMP
                else -> PieceMotionType.SLIDE
            }

            boardOccupancy.forEach { (nodeId, pieceType) ->
                val targetPos = nodeOffset(nodeId) ?: return@forEach
                val isAnimatingTarget = lastMove?.toNodeId == nodeId && progress < 1f
                val moveFromId = if (isAnimatingTarget) lastMove.fromNodeId else null

                val drawCenter = if (moveFromId != null) {
                    val startPos = nodeOffset(moveFromId)
                    if (startPos != null) {
                        PieceMovementAnimator.positionAt(
                            from = startPos,
                            to = targetPos,
                            progress = progress,
                            motionType = lastMotionType,
                            motionScale = motionScale
                        )
                    } else targetPos
                } else {
                    targetPos
                }

                val airLift = if (isAnimatingTarget) {
                    PieceMovementAnimator.airLiftAt(progress, lastMotionType, boardSpan, motionScale)
                } else 0f

                if (isAnimatingTarget) {
                    when {
                        lastMove.capturedNodeId != null ->
                            drawMilestonePulse(targetPos, pieceRadius, progress, captureHighlight, false, animPrefs)
                        lastMove.moveType == PuliMekaMoveType.PLACE_GOAT ->
                            drawMilestonePulse(targetPos, pieceRadius * 0.92f, progress, tigerGold, false, animPrefs)
                        animPrefs.enabled ->
                            drawLandingRipple(targetPos, pieceRadius, progress, tigerGold)
                    }
                }

                val isSelected = selectedNodeId == nodeId
                val scale = when {
                    isAnimatingTarget -> PieceMovementAnimator.scaleAt(progress, lastMotionType, motionScale)
                    isSelected -> 1.09f
                    else -> 1f
                }

                if (isSelected) {
                    drawSelectionRing(drawCenter, pieceRadius * 1.24f, tigerGold, pulseWave)
                }

                when (pieceType) {
                    PuliMekaPieceType.TIGER -> draw3DTigerPiece(
                        center = drawCenter,
                        radius = pieceRadius * scale,
                        lacquer = tigerLacquer,
                        deep = tigerDeep,
                        gold = tigerGold,
                        lifted = isSelected,
                        airLift = airLift
                    )
                    PuliMekaPieceType.GOAT -> draw3DGoatPiece(
                        center = drawCenter,
                        radius = pieceRadius * 0.92f * scale,
                        ivory = goatIvory,
                        rim = goatRim,
                        dark = Color(0xFF4A2E14),
                        lifted = isSelected,
                        airLift = airLift,
                        hornsPath = goatHornsPath
                    )
                }
            }
        }
    }
}

/**
 * Ornate sculpted 3D Indian Tiger token (crimson-lacquer dome, sculpted ears, gold tiger stripes, amber eyes).
 */
private fun DrawScope.draw3DTigerPiece(
    center: Offset,
    radius: Float,
    lacquer: Color,
    deep: Color,
    gold: Color,
    lifted: Boolean,
    airLift: Float
) {
    val lift = airLift + if (lifted) radius * 0.28f else 0f
    val c = Offset(center.x, center.y - lift)
    val shadowScale = 1.06f + (lift / maxOf(radius, 1f)) * 0.25f
    val shadowAlpha = (0.45f - (lift / maxOf(radius, 1f)) * 0.15f).coerceIn(0.16f, 0.45f)

    // Detached board shadow
    drawCircle(
        color = Color.Black.copy(alpha = shadowAlpha),
        radius = radius * shadowScale,
        center = Offset(center.x + radius * 0.10f + lift * 0.2f, center.y + radius * 0.24f + lift * 0.14f)
    )
    // Extruded mahogany thickness base
    drawCircle(color = deep, radius = radius, center = Offset(c.x, c.y + radius * 0.22f))
    drawCircle(color = Color.Black.copy(alpha = 0.26f), radius = radius * 0.99f, center = Offset(c.x, c.y + radius * 0.11f))

    // Crimson-bronze dome
    drawCircle(color = lacquer, radius = radius, center = c)
    drawCircle(color = Color(0xFFFF8F52).copy(alpha = 0.24f), radius = radius * 0.72f, center = Offset(c.x - radius * 0.1f, c.y - radius * 0.18f))

    // Sculpted gold rim
    drawCircle(color = gold, radius = radius, center = c, style = Stroke(width = maxOf(1.6f, radius * 0.13f)))

    // Tiger head silhouette: rounded ears + forehead/cheek stripes + fierce eyes
    val earR = radius * 0.21f
    drawCircle(color = gold, radius = earR, center = Offset(c.x - radius * 0.44f, c.y - radius * 0.36f))
    drawCircle(color = deep, radius = earR * 0.56f, center = Offset(c.x - radius * 0.44f, c.y - radius * 0.36f))
    drawCircle(color = gold, radius = earR, center = Offset(c.x + radius * 0.44f, c.y - radius * 0.36f))
    drawCircle(color = deep, radius = earR * 0.56f, center = Offset(c.x + radius * 0.44f, c.y - radius * 0.36f))

    // Inner tiger face crest
    drawCircle(color = Color(0xFFE07A2F), radius = radius * 0.48f, center = Offset(c.x, c.y + radius * 0.04f))
    val stripe = maxOf(1.2f, radius * 0.085f)
    // Forehead stripes
    drawLine(deep, Offset(c.x, c.y - radius * 0.38f), Offset(c.x, c.y - radius * 0.16f), strokeWidth = stripe, cap = StrokeCap.Round)
    drawLine(deep, Offset(c.x - radius * 0.18f, c.y - radius * 0.32f), Offset(c.x - radius * 0.10f, c.y - radius * 0.16f), strokeWidth = stripe * 0.85f, cap = StrokeCap.Round)
    drawLine(deep, Offset(c.x + radius * 0.18f, c.y - radius * 0.32f), Offset(c.x + radius * 0.10f, c.y - radius * 0.16f), strokeWidth = stripe * 0.85f, cap = StrokeCap.Round)
    // Cheek stripes
    drawLine(deep, Offset(c.x - radius * 0.42f, c.y + radius * 0.10f), Offset(c.x - radius * 0.24f, c.y + radius * 0.14f), strokeWidth = stripe * 0.85f, cap = StrokeCap.Round)
    drawLine(deep, Offset(c.x + radius * 0.42f, c.y + radius * 0.10f), Offset(c.x + radius * 0.24f, c.y + radius * 0.14f), strokeWidth = stripe * 0.85f, cap = StrokeCap.Round)
    // Amber eyes
    drawCircle(Color(0xFFFFF2B8), radius = radius * 0.11f, center = Offset(c.x - radius * 0.18f, c.y + radius * 0.01f))
    drawCircle(Color(0xFFFFF2B8), radius = radius * 0.11f, center = Offset(c.x + radius * 0.18f, c.y + radius * 0.01f))
    drawCircle(Color(0xFF1A0803), radius = radius * 0.055f, center = Offset(c.x - radius * 0.18f, c.y + radius * 0.01f))
    drawCircle(Color(0xFF1A0803), radius = radius * 0.055f, center = Offset(c.x + radius * 0.18f, c.y + radius * 0.01f))
    // Nose triangle / dot
    drawCircle(deep, radius = radius * 0.09f, center = Offset(c.x, c.y + radius * 0.22f))
    // Specular glaze highlight
    drawCircle(Color.White.copy(alpha = 0.36f), radius = radius * 0.16f, center = Offset(c.x - radius * 0.34f, c.y - radius * 0.48f))
}

/**
 * Ornate sculpted 3D Ivory Goat token with curved gold horns & engraved emblem.
 */
private fun DrawScope.draw3DGoatPiece(
    center: Offset,
    radius: Float,
    ivory: Color,
    rim: Color,
    dark: Color,
    lifted: Boolean,
    airLift: Float,
    hornsPath: Path
) {
    val lift = airLift + if (lifted) radius * 0.24f else 0f
    val c = Offset(center.x, center.y - lift)
    val shadowScale = 1.05f + (lift / maxOf(radius, 1f)) * 0.24f
    val shadowAlpha = (0.42f - (lift / maxOf(radius, 1f)) * 0.14f).coerceIn(0.15f, 0.42f)

    drawCircle(
        color = Color.Black.copy(alpha = shadowAlpha),
        radius = radius * shadowScale,
        center = Offset(center.x + radius * 0.08f + lift * 0.18f, center.y + radius * 0.22f + lift * 0.14f)
    )
    drawCircle(color = Color(0xFFB3986D), radius = radius, center = Offset(c.x, c.y + radius * 0.20f))
    drawCircle(color = ivory, radius = radius, center = c)
    drawCircle(color = Color.White.copy(alpha = 0.5f), radius = radius * 0.65f, center = Offset(c.x - radius * 0.12f, c.y - radius * 0.16f))
    drawCircle(color = rim, radius = radius, center = c, style = Stroke(width = maxOf(1.5f, radius * 0.13f)))

    // Reuse a single pre-allocated Path for sculpted goat crest (sweeping horns + tapered bearded snout)
    hornsPath.reset()
    // Swept crescent horns rising cleanly above the brow
    hornsPath.moveTo(c.x - radius * 0.14f, c.y - radius * 0.08f)
    hornsPath.quadraticTo(c.x - radius * 0.24f, c.y - radius * 0.56f, c.x - radius * 0.58f, c.y - radius * 0.34f)
    hornsPath.moveTo(c.x + radius * 0.14f, c.y - radius * 0.08f)
    hornsPath.quadraticTo(c.x + radius * 0.24f, c.y - radius * 0.56f, c.x + radius * 0.58f, c.y - radius * 0.34f)
    drawPath(hornsPath, color = dark.copy(alpha = 0.90f), style = Stroke(width = maxOf(1.6f, radius * 0.135f), cap = StrokeCap.Round))

    // Gold horn glint highlight
    hornsPath.reset()
    hornsPath.moveTo(c.x - radius * 0.18f, c.y - radius * 0.18f)
    hornsPath.quadraticTo(c.x - radius * 0.28f, c.y - radius * 0.44f, c.x - radius * 0.46f, c.y - radius * 0.36f)
    hornsPath.moveTo(c.x + radius * 0.18f, c.y - radius * 0.18f)
    hornsPath.quadraticTo(c.x + radius * 0.28f, c.y - radius * 0.44f, c.x + radius * 0.46f, c.y - radius * 0.36f)
    drawPath(hornsPath, color = rim.copy(alpha = 0.72f), style = Stroke(width = maxOf(0.8f, radius * 0.05f), cap = StrokeCap.Round))

    // Sculpted small ears beneath horn base
    drawLine(
        color = dark.copy(alpha = 0.72f),
        start = Offset(c.x - radius * 0.22f, c.y - radius * 0.06f),
        end = Offset(c.x - radius * 0.48f, c.y + radius * 0.02f),
        strokeWidth = maxOf(1.2f, radius * 0.10f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = dark.copy(alpha = 0.72f),
        start = Offset(c.x + radius * 0.22f, c.y - radius * 0.06f),
        end = Offset(c.x + radius * 0.48f, c.y + radius * 0.02f),
        strokeWidth = maxOf(1.2f, radius * 0.10f),
        cap = StrokeCap.Round
    )

    // Tapered carved bronze goat face / shield + tiny goatee tip
    hornsPath.reset()
    hornsPath.moveTo(c.x - radius * 0.28f, c.y - radius * 0.08f)
    hornsPath.quadraticTo(c.x, c.y - radius * 0.18f, c.x + radius * 0.28f, c.y - radius * 0.08f)
    hornsPath.lineTo(c.x + radius * 0.14f, c.y + radius * 0.34f)
    hornsPath.lineTo(c.x, c.y + radius * 0.48f)
    hornsPath.lineTo(c.x - radius * 0.14f, c.y + radius * 0.34f)
    hornsPath.close()
    drawPath(hornsPath, color = rim.copy(alpha = 0.92f))
    drawPath(hornsPath, color = dark.copy(alpha = 0.80f), style = Stroke(width = maxOf(0.9f, radius * 0.065f)))
    // Crisp dark muzzle dot & subtle brow notch
    drawCircle(color = dark.copy(alpha = 0.82f), radius = radius * 0.07f, center = Offset(c.x, c.y + radius * 0.26f))
    drawCircle(color = ivory.copy(alpha = 0.75f), radius = radius * 0.08f, center = Offset(c.x - radius * 0.10f, c.y + radius * 0.02f))
    drawCircle(color = ivory.copy(alpha = 0.75f), radius = radius * 0.08f, center = Offset(c.x + radius * 0.10f, c.y + radius * 0.02f))
}
