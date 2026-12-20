package com.example.feature.traditional.boards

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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.DesiAataThemeTokens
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
    val moveAnim = remember { Animatable(1f) }
    val animKey = state.lastMove?.let { "${it.moveNumber}_${it.fromNodeId}_${it.toNodeId}" }

    LaunchedEffect(animKey) {
        if (state.lastMove != null) {
            moveAnim.snapTo(0f)
            moveAnim.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "navakankari_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val p0Color = Color(state.players.getOrNull(0)?.colorToken?.primaryHex ?: 0xFFD6A84B)
    val p0Dark = Color(state.players.getOrNull(0)?.colorToken?.darkHex ?: 0xFF7D5A14)
    val p1Color = Color(state.players.getOrNull(1)?.colorToken?.primaryHex ?: 0xFFC47C42)
    val p1Dark = Color(state.players.getOrNull(1)?.colorToken?.darkHex ?: 0xFF6B280D)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.large)
            .border(2.dp, extended.boardInlayLine.copy(alpha = 0.65f), MaterialTheme.shapes.large)
    ) {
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
                        val pad = minSide * 0.05f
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
                            onNodeTapped(bestId)
                        }
                    }
                }
        ) {
            val minSide = minOf(size.width, size.height)
            val pad = minSide * 0.05f
            val span = minSide - pad * 2f

            fun nodePos(id: String): Offset? {
                val n = NavakankariBoard.nodesById[id] ?: return null
                return Offset(pad + n.normalizedX * span, pad + n.normalizedY * span)
            }

            drawRect(
                brush = Brush.verticalGradient(
                    listOf(extended.boardWoodLight, extended.boardWoodDark, extended.boardWoodLight.copy(alpha = 0.94f))
                )
            )
            val frameInset = minSide * 0.024f
            drawRoundRect(
                color = extended.boardInlayLine.copy(alpha = 0.45f),
                topLeft = Offset(frameInset, frameInset),
                size = Size(size.width - frameInset * 2f, size.height - frameInset * 2f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(1.5.dp.toPx())
            )

            val edgeStroke = maxOf(2.dp.toPx(), span * 0.007f)
            NavakankariBoard.edges.forEach { (a, b) ->
                val s = nodePos(a) ?: return@forEach
                val e = nodePos(b) ?: return@forEach
                drawLine(
                    color = extended.boardInlayLine.copy(alpha = 0.85f),
                    start = s,
                    end = e,
                    strokeWidth = edgeStroke,
                    cap = StrokeCap.Round
                )
            }

            // Highlight newly formed mill lines in warm gold
            state.lastFormedMills.forEach { line ->
                if (line.size == 3) {
                    val pA = nodePos(line[0])
                    val pC = nodePos(line[2])
                    if (pA != null && pC != null) {
                        drawLine(
                            color = Color(0xFFFFD56B).copy(alpha = 0.78f),
                            start = pA,
                            end = pC,
                            strokeWidth = edgeStroke * 2.4f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Last move trail
            state.lastMove?.let { last ->
                val fromP = last.fromNodeId?.let(::nodePos)
                val toP = nodePos(last.toNodeId)
                if (fromP != null && toP != null) {
                    drawLine(
                        color = Color(0xFFF4C56A).copy(alpha = 0.55f),
                        start = fromP,
                        end = toP,
                        strokeWidth = edgeStroke * 1.9f,
                        cap = StrokeCap.Round
                    )
                }
            }

            val socketR = span * 0.02f
            val highlightR = span * 0.042f
            NavakankariBoard.nodes.forEach { node ->
                val pos = nodePos(node.id) ?: return@forEach
                drawCircle(Color(0xFF19100B), radius = socketR * 1.1f, center = pos)
                drawCircle(extended.boardInlayLine, radius = socketR, center = pos, style = Stroke(1.5.dp.toPx()))

                if (node.id in captureNodes) {
                    drawCircle(Color(0xFFEF5350).copy(alpha = 0.28f), radius = highlightR * pulse, center = pos)
                    drawCircle(Color(0xFFEF5350), radius = highlightR, center = pos, style = Stroke(2.6.dp.toPx()))
                } else if (node.id in legalNodes) {
                    drawCircle(extended.success.copy(alpha = 0.24f), radius = highlightR, center = pos)
                    drawCircle(extended.success, radius = highlightR * 0.9f, center = pos, style = Stroke(2.2.dp.toPx()))
                }
            }

            val stoneR = span * 0.039f
            val progress = moveAnim.value
            state.boardOccupancy.forEach { (nodeId, seat) ->
                val targetPos = nodePos(nodeId) ?: return@forEach
                val animCenter = if (state.lastMove?.toNodeId == nodeId && state.lastMove.fromNodeId != null && progress < 1f) {
                    val startPos = nodePos(state.lastMove.fromNodeId)
                    if (startPos != null) {
                        Offset(
                            startPos.x + (targetPos.x - startPos.x) * progress,
                            startPos.y + (targetPos.y - startPos.y) * progress
                        )
                    } else targetPos
                } else targetPos

                if (selectedNodeId == nodeId) {
                    drawCircle(Color(0xFFF4C56A).copy(alpha = 0.34f), radius = stoneR * 1.45f * pulse, center = animCenter)
                    drawCircle(Color(0xFFF4C56A), radius = stoneR * 1.28f, center = animCenter, style = Stroke(2.4.dp.toPx()))
                }

                val fill = if (seat == 0) p0Color else p1Color
                val dark = if (seat == 0) p0Dark else p1Dark
                drawCircle(Color.Black.copy(alpha = 0.36f), radius = stoneR * 1.05f, center = animCenter.copy(y = animCenter.y + stoneR * 0.14f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.85f), fill, dark),
                        center = Offset(animCenter.x - stoneR * 0.22f, animCenter.y - stoneR * 0.22f),
                        radius = stoneR * 1.25f
                    ),
                    radius = stoneR,
                    center = animCenter
                )
                drawCircle(Color(0xFFF6F0E4).copy(alpha = 0.78f), radius = stoneR, center = animCenter, style = Stroke(1.6.dp.toPx()))
                drawCircle(dark.copy(alpha = 0.55f), radius = stoneR * 0.44f, center = animCenter, style = Stroke(1.2.dp.toPx()))
            }
        }
    }
}
