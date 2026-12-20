package com.example.feature.pulimeka.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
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
    val moveAnimProgress = remember { Animatable(1f) }
    val lastAnimatedMoveKey = lastMove?.let { "${it.moveNumber}_${it.fromNodeId}_${it.toNodeId}" }

    LaunchedEffect(lastAnimatedMoveKey) {
        if (lastMove != null) {
            moveAnimProgress.snapTo(0f)
            moveAnimProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "selection_pulse")
    val selectionPulse by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val tigerPrimary = Color(0xFFD66A2D)
    val tigerDark = Color(0xFF6B280D)
    val tigerGold = Color(0xFFF4C56A)
    val goatIvory = Color(0xFFF8F1E3)
    val goatRim = Color(0xFFC5963E)
    val captureHighlight = Color(0xFFEF5350)
    val legalHighlight = extended.success

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.large)
            .border(
                width = 2.dp,
                color = extended.boardInlayLine.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.large
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("puli_meka_board_canvas")
                .semantics {
                    contentDescription =
                        "Puli Meka board with ${boardOccupancy.count { it.value == PuliMekaPieceType.TIGER }} tigers and ${boardOccupancy.count { it.value == PuliMekaPieceType.GOAT }} goats placed"
                }
                .pointerInput(topology, interactive) {
                    if (!interactive) return@pointerInput
                    detectTapGestures { tapOffset ->
                        val minSide = minOf(size.width, size.height).toFloat()
                        val pad = minSide * 0.06f
                        val boardSpan = minSide - (pad * 2f)
                        val hitRadius = maxOf(48.dp.toPx() * 0.55f, boardSpan * 0.075f)

                        var nearestId: String? = null
                        var nearestDist = Float.MAX_VALUE
                        topology.nodes.forEach { node ->
                            val cx = pad + node.normalizedX * boardSpan
                            val cy = pad + node.normalizedY * boardSpan
                            val dist = hypot(tapOffset.x - cx, tapOffset.y - cy)
                            if (dist < nearestDist) {
                                nearestDist = dist
                                nearestId = node.id
                            }
                        }
                        if (nearestId != null && nearestDist <= hitRadius) {
                            onNodeTapped(nearestId)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.06f
            val boardSpan = minSide - (pad * 2f)

            fun nodeOffset(nodeId: String): Offset? {
                val node = topology.getNode(nodeId) ?: return null
                return Offset(
                    x = pad + node.normalizedX * boardSpan,
                    y = pad + node.normalizedY * boardSpan
                )
            }

            // 1. Carved teakwood surface
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        extended.boardWoodLight,
                        extended.boardWoodDark,
                        extended.boardWoodLight.copy(alpha = 0.92f)
                    )
                )
            )

            // Subtle inner brass border frame
            val frameInset = minSide * 0.024f
            drawRoundRect(
                color = extended.boardInlayLine.copy(alpha = 0.42f),
                topLeft = Offset(frameInset, frameInset),
                size = Size(size.width - frameInset * 2f, size.height - frameInset * 2f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Subtle decorative wood grain bands
            for (band in 1..6) {
                val y = size.height * (band / 7f)
                drawLine(
                    color = Color.Black.copy(alpha = 0.08f),
                    start = Offset(frameInset, y),
                    end = Offset(size.width - frameInset, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // 2. Brass inlay edges connecting board intersections
            val edgeStroke = maxOf(2.dp.toPx(), boardSpan * 0.0065f)
            topology.edges.forEach { edge ->
                val start = nodeOffset(edge.fromNodeId) ?: return@forEach
                val end = nodeOffset(edge.toNodeId) ?: return@forEach
                drawLine(
                    color = extended.boardInlayLine.copy(alpha = 0.85f),
                    start = start,
                    end = end,
                    strokeWidth = edgeStroke,
                    cap = StrokeCap.Round
                )
            }

            // 3. Last move trail indicator
            if (lastMove != null) {
                val toPos = nodeOffset(lastMove.toNodeId)
                val fromPos = lastMove.fromNodeId?.let { nodeOffset(it) }
                if (fromPos != null && toPos != null) {
                    drawLine(
                        color = tigerGold.copy(alpha = 0.65f),
                        start = fromPos,
                        end = toPos,
                        strokeWidth = edgeStroke * 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = tigerGold.copy(alpha = 0.35f),
                        radius = boardSpan * 0.025f,
                        center = fromPos
                    )
                }
                if (lastMove.capturedNodeId != null) {
                    nodeOffset(lastMove.capturedNodeId)?.let { capturedPos ->
                        drawCircle(
                            color = captureHighlight.copy(alpha = 0.55f),
                            radius = boardSpan * 0.038f,
                            center = capturedPos,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // 4. Intersection sockets & legal destination rings
            val socketRadius = boardSpan * 0.022f
            val legalRingRadius = boardSpan * 0.041f
            topology.nodes.forEach { node ->
                val pos = nodeOffset(node.id) ?: return@forEach
                drawCircle(
                    color = Color(0xFF19100B),
                    radius = socketRadius * 1.15f,
                    center = pos
                )
                drawCircle(
                    color = extended.boardInlayLine.copy(alpha = 0.9f),
                    radius = socketRadius,
                    center = pos,
                    style = Stroke(width = 1.6.dp.toPx())
                )

                val isCaptureTarget = node.id in captureDestinations
                val isLegalTarget = node.id in legalDestinations
                if (isCaptureTarget) {
                    drawCircle(
                        color = captureHighlight.copy(alpha = 0.28f),
                        radius = legalRingRadius * 1.08f,
                        center = pos
                    )
                    drawCircle(
                        color = captureHighlight,
                        radius = legalRingRadius,
                        center = pos,
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                } else if (isLegalTarget) {
                    drawCircle(
                        color = legalHighlight.copy(alpha = 0.24f),
                        radius = legalRingRadius,
                        center = pos
                    )
                    drawCircle(
                        color = legalHighlight,
                        radius = legalRingRadius * 0.92f,
                        center = pos,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                }
            }

            // 5. Render pieces (animating the latest moved/placed piece)
            val pieceRadius = boardSpan * 0.043f
            val progress = moveAnimProgress.value

            boardOccupancy.forEach { (nodeId, pieceType) ->
                val targetPos = nodeOffset(nodeId) ?: return@forEach
                val isAnimatingTarget = lastMove?.toNodeId == nodeId && progress < 1f
                val drawCenter = if (isAnimatingTarget && lastMove?.fromNodeId != null) {
                    val startPos = nodeOffset(lastMove.fromNodeId)
                    if (startPos != null) {
                        Offset(
                            x = startPos.x + (targetPos.x - startPos.x) * progress,
                            y = startPos.y + (targetPos.y - startPos.y) * progress
                        )
                    } else targetPos
                } else {
                    targetPos
                }

                val isPlacementPop = isAnimatingTarget && lastMove?.moveType == PuliMekaMoveType.PLACE_GOAT
                val scale = when {
                    isPlacementPop -> 0.58f + (0.42f * progress)
                    selectedNodeId == nodeId -> 1.12f
                    else -> 1f
                }

                if (selectedNodeId == nodeId) {
                    drawCircle(
                        color = tigerGold.copy(alpha = 0.34f),
                        radius = pieceRadius * 1.45f * selectionPulse,
                        center = drawCenter
                    )
                    drawCircle(
                        color = tigerGold,
                        radius = pieceRadius * 1.32f,
                        center = drawCenter,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                when (pieceType) {
                    PuliMekaPieceType.TIGER -> drawTigerToken(
                        center = drawCenter,
                        radius = pieceRadius * scale,
                        primary = tigerPrimary,
                        dark = tigerDark,
                        gold = tigerGold
                    )
                    PuliMekaPieceType.GOAT -> drawGoatToken(
                        center = drawCenter,
                        radius = pieceRadius * 0.88f * scale,
                        ivory = goatIvory,
                        rim = goatRim,
                        dark = Color(0xFF3E2B14)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTigerToken(
    center: Offset,
    radius: Float,
    primary: Color,
    dark: Color,
    gold: Color
) {
    // Drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.38f),
        radius = radius * 1.05f,
        center = Offset(center.x, center.y + radius * 0.14f)
    )
    // Main carved bronze body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primary, dark),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.25f
        ),
        radius = radius,
        center = center
    )
    // Brass outer ring
    drawCircle(
        color = gold,
        radius = radius,
        center = center,
        style = Stroke(width = maxOf(1.8f, radius * 0.14f))
    )
    // Stylized tiger crown/claw stripes inside token
    val stripeStroke = maxOf(1.6f, radius * 0.12f)
    val crownPath = Path().apply {
        moveTo(center.x - radius * 0.44f, center.y + radius * 0.26f)
        lineTo(center.x - radius * 0.26f, center.y - radius * 0.30f)
        lineTo(center.x, center.y + radius * 0.04f)
        lineTo(center.x + radius * 0.26f, center.y - radius * 0.30f)
        lineTo(center.x + radius * 0.44f, center.y + radius * 0.26f)
    }
    drawPath(
        path = crownPath,
        color = gold,
        style = Stroke(width = stripeStroke, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawGoatToken(
    center: Offset,
    radius: Float,
    ivory: Color,
    rim: Color,
    dark: Color
) {
    // Drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.34f),
        radius = radius * 1.04f,
        center = Offset(center.x, center.y + radius * 0.12f)
    )
    // Warm ivory surface
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, ivory, Color(0xFFD9C7A7)),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 1.2f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = rim,
        radius = radius,
        center = center,
        style = Stroke(width = maxOf(1.6f, radius * 0.14f))
    )
    // Inner engraved rosette circle + dot
    drawCircle(
        color = dark.copy(alpha = 0.72f),
        radius = radius * 0.48f,
        center = center,
        style = Stroke(width = maxOf(1.2f, radius * 0.10f))
    )
    drawCircle(
        color = rim,
        radius = radius * 0.18f,
        center = center
    )
}
