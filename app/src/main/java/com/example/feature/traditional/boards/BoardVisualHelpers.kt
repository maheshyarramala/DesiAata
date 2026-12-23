package com.example.feature.traditional.boards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Warm rich teak & honey-walnut heritage tones (pop dramatically against the navy Jaali backdrop)
internal object HeritageBoardPalette {
    val TeakLight = Color(0xFF9C6639)
    val TeakMid = Color(0xFF6B4121)
    val TeakDark = Color(0xFF3E220F)
    val BrassBright = Color(0xFFF3CC76)
    val BrassMid = Color(0xFFC9963B)
    val BrassDeep = Color(0xFF7B5416)
    val CabinetTop = Color(0xFF7A4B26)
    val CabinetFront = Color(0xFF2B1609)
    val CabinetShadow = Color(0xFF120803)
}

/**
 * Luxury 3D wooden tabletop cabinet with crisp extruded front lip, brass bevel trim,
 * and lightweight layered ambient shadow — zero perspective-warp or offscreen lag during play.
 */
@Composable
internal fun Tabletop3DBoardFrame(
    inlayColor: Color = HeritageBoardPalette.BrassBright,
    cabinetEdgeColor: Color = HeritageBoardPalette.CabinetFront,
    cabinetTopHighlight: Color = HeritageBoardPalette.CabinetTop,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val outerShape = RoundedCornerShape(22.dp)
    val innerShape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            // Soft layered ambient shadow drawn cleanly beneath the slab (no expensive 24dp blur per frame)
            .drawWithCache {
                val outerR = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                val wideR = CornerRadius(26.dp.toPx(), 26.dp.toPx())
                val cabBrush = Brush.verticalGradient(
                    0.0f to cabinetTopHighlight,
                    0.80f to cabinetEdgeColor,
                    1.0f to HeritageBoardPalette.CabinetShadow
                )
                val borderBrush = Brush.verticalGradient(
                    listOf(inlayColor.copy(alpha = 0.90f), inlayColor.copy(alpha = 0.34f))
                )
                val lipStroke = Stroke(width = 1.6.dp.toPx())
                onDrawBehind {
                    // Two soft stacked 2D contact shadows create rich floating 3D depth at 60fps
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.22f),
                        topLeft = Offset(-3.dp.toPx(), 10.dp.toPx()),
                        size = Size(size.width + 6.dp.toPx(), size.height + 2.dp.toPx()),
                        cornerRadius = wideR
                    )
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.36f),
                        topLeft = Offset(0f, 5.dp.toPx()),
                        size = Size(size.width, size.height),
                        cornerRadius = outerR
                    )
                    // Extruded wooden cabinet slab body + top highlight + front thickness lip
                    drawRoundRect(brush = cabBrush, cornerRadius = outerR)
                    // Subtle machined highlight along top lip for carved 3D edge feel
                    drawLine(
                        color = Color(0xFFFFE5B2).copy(alpha = 0.28f),
                        start = Offset(20.dp.toPx(), 1.5.dp.toPx()),
                        end = Offset(size.width - 20.dp.toPx(), 1.5.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawRoundRect(
                        brush = borderBrush,
                        cornerRadius = outerR,
                        style = lipStroke
                    )
                }
            }
            .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 10.dp)
    ) {
        // Inner sunken playing surface bevel
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.65f), inlayColor.copy(alpha = 0.55f))
                    ),
                    shape = innerShape
                ),
            content = content
        )
    }
}

/**
 * Static cached board surface with rich overhead spotlight, organic wood planks,
 * beveled inner shadow, double brass inlay, and chamfered corner rivets.
 * Avoids CompositingStrategy.Offscreen to prevent costly RGBA framebuffer blits on animations.
 */
internal fun Modifier.cachedBoardSurface(
    woodLight: Color,
    woodDark: Color,
    inlayColor: Color,
    drawWoodGrain: Boolean = true,
    drawCornerMedallions: Boolean = true,
    extraStaticDraw: DrawScope.() -> Unit = {}
): Modifier = this
    .drawWithCache {
        val minSide = minOf(size.width, size.height)
        val surfaceBrush = Brush.radialGradient(
            colors = listOf(woodLight, woodDark),
            center = Offset(size.width * 0.45f, size.height * 0.24f),
            radius = maxOf(size.width, size.height) * 0.92f
        )
        val vignetteBrush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.36f)),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = minSide * 0.72f
        )
        val topSheenBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFEBC2).copy(alpha = 0.16f), Color.Transparent),
            startY = 0f,
            endY = minSide * 0.22f
        )
        val innerShadowBrush = Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
            startY = 0f,
            endY = minSide * 0.06f
        )
        val outerInset = minSide * 0.020f
        val innerInset = minSide * 0.032f
        val outerCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        val innerCorner = CornerRadius(9.dp.toPx(), 9.dp.toPx())
        val outerStroke = Stroke(width = 1.7.dp.toPx())
        val innerStroke = Stroke(width = 0.9.dp.toPx())

        onDrawBehind {
            drawRect(brush = surfaceBrush)
            if (drawWoodGrain) {
                val plankCount = 5
                for (p in 1 until plankCount) {
                    val py = size.height * (p / plankCount.toFloat())
                    drawLine(
                        color = Color.Black.copy(alpha = 0.11f),
                        start = Offset(0f, py),
                        end = Offset(size.width, py),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    drawLine(
                        color = Color(0xFFFFDFB0).copy(alpha = 0.05f),
                        start = Offset(0f, py + 1.5.dp.toPx()),
                        end = Offset(size.width, py + 1.5.dp.toPx()),
                        strokeWidth = 0.9.dp.toPx()
                    )
                }
                val grainLines = 18
                for (i in 1..grainLines) {
                    val y = size.height * (i / (grainLines + 1f))
                    val alpha = if (i % 3 == 0) 0.095f else 0.042f
                    drawLine(
                        color = if (i % 5 == 0) Color(0xFFFFE5B8).copy(alpha = 0.045f) else Color.Black.copy(alpha = alpha),
                        start = Offset(0f, y),
                        end = Offset(size.width, y + (if (i % 2 == 0) 3.5.dp.toPx() else -2.5.dp.toPx())),
                        strokeWidth = if (i % 2 == 0) 1.3.dp.toPx() else 0.7.dp.toPx()
                    )
                }
            }
            // Overhead warm lamp glow + inner sunken shadow vignette
            drawRect(brush = topSheenBrush)
            drawRect(brush = vignetteBrush)
            drawRect(brush = innerShadowBrush)

            // Double carved brass frame
            drawRoundRect(
                color = inlayColor.copy(alpha = 0.68f),
                topLeft = Offset(outerInset, outerInset),
                size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
                cornerRadius = outerCorner,
                style = outerStroke
            )
            drawRoundRect(
                color = inlayColor.copy(alpha = 0.28f),
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                cornerRadius = innerCorner,
                style = innerStroke
            )
            if (drawCornerMedallions) {
                val mOff = minSide * 0.036f
                val r = maxOf(3.dp.toPx(), minSide * 0.015f)
                drawCornerStud(Offset(mOff, mOff), r, inlayColor)
                drawCornerStud(Offset(size.width - mOff, mOff), r, inlayColor)
                drawCornerStud(Offset(mOff, size.height - mOff), r, inlayColor)
                drawCornerStud(Offset(size.width - mOff, size.height - mOff), r, inlayColor)
            }
            extraStaticDraw()
        }
    }

private fun DrawScope.drawCornerStud(c: Offset, r: Float, inlayColor: Color) {
    drawCircle(Color.Black.copy(alpha = 0.45f), radius = r * 1.35f, center = Offset(c.x, c.y + 1.4.dp.toPx()))
    drawCircle(HeritageBoardPalette.BrassDeep, radius = r * 1.15f, center = Offset(c.x, c.y + 0.6.dp.toPx()))
    drawCircle(inlayColor, radius = r, center = c)
    drawCircle(Color(0xFFFFF4D2).copy(alpha = 0.85f), radius = r * 0.42f, center = Offset(c.x - r * 0.24f, c.y - r * 0.24f))
}

/**
 * Zero-allocation 3D carved game piece with extruded base cylinder, detached airborne shadow,
 * overhead rim highlight, and glossy specular cap.
 */
internal fun DrawScope.drawSculptedToken(
    center: Offset,
    radius: Float,
    primaryColor: Color,
    darkColor: Color,
    rimColor: Color = Color(0xFFF6E7C1),
    isSelected: Boolean = false,
    airLift: Float = 0f
) {
    val lift = airLift + if (isSelected) radius * 0.26f else 0f
    val pieceCenter = Offset(center.x, center.y - lift)
    val shadowSpread = 1.07f + (lift / maxOf(radius, 1f)) * 0.26f
    val shadowAlpha = (0.42f - (lift / maxOf(radius, 1f)) * 0.14f).coerceIn(0.16f, 0.44f)

    // Detached cast shadow resting on the board below
    drawCircle(
        color = Color.Black.copy(alpha = shadowAlpha),
        radius = radius * shadowSpread,
        center = Offset(
            x = center.x + radius * 0.10f + lift * 0.22f,
            y = center.y + radius * 0.22f + lift * 0.16f
        )
    )
    // Thick extruded cylinder wall (3D disc side)
    drawCircle(
        color = darkColor,
        radius = radius,
        center = Offset(pieceCenter.x, pieceCenter.y + radius * 0.22f)
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.28f),
        radius = radius * 0.99f,
        center = Offset(pieceCenter.x, pieceCenter.y + radius * 0.11f)
    )
    // Main turned dome
    drawCircle(color = primaryColor, radius = radius, center = pieceCenter)
    // Soft overhead lit crown
    drawCircle(
        color = Color.White.copy(alpha = 0.24f),
        radius = radius * 0.72f,
        center = Offset(pieceCenter.x - radius * 0.12f, pieceCenter.y - radius * 0.18f)
    )
    // Outer brass/ivory bevel ring
    drawCircle(
        color = rimColor.copy(alpha = 0.92f),
        radius = radius,
        center = pieceCenter,
        style = Stroke(width = maxOf(1.3f, radius * 0.13f))
    )
    // Inner engraved groove
    drawCircle(
        color = darkColor.copy(alpha = 0.52f),
        radius = radius * 0.56f,
        center = pieceCenter,
        style = Stroke(width = maxOf(0.9f, radius * 0.08f))
    )
    // Glossy specular glint
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.21f,
        center = Offset(pieceCenter.x - radius * 0.29f, pieceCenter.y - radius * 0.30f)
    )
}

/**
 * Clean, understated modern dot target for valid movement destinations (never noisy bullseyes).
 */
internal fun DrawScope.drawLegalHalo(
    center: Offset,
    radius: Float,
    color: Color,
    intensity: Float = 0.85f
) {
    drawCircle(
        color = color.copy(alpha = 0.20f * intensity),
        radius = radius * 0.72f,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.92f * intensity),
        radius = radius * 0.32f,
        center = center
    )
}

/**
 * Crisp subtle ring for selected pieces or capture targets, with optional breathing pulse.
 */
internal fun DrawScope.drawSelectionRing(
    center: Offset,
    radius: Float,
    color: Color,
    pulseWave01: Float = 0f
) {
    val radiusMul = 1f + pulseWave01 * 0.08f
    val outerAlpha = 0.20f + pulseWave01 * 0.14f
    drawCircle(
        color = color.copy(alpha = outerAlpha),
        radius = radius * (1.14f + pulseWave01 * 0.12f),
        center = center
    )
    drawCircle(
        color = color.copy(alpha = (0.86f + pulseWave01 * 0.12f).coerceIn(0f, 1f)),
        radius = radius * radiusMul,
        center = center,
        style = Stroke(width = maxOf(2.2.dp.toPx(), radius * 0.13f))
    )
}

/**
 * Soft expanding ripple rendered briefly as a piece lands after a 3D jump or drop.
 */
internal fun DrawScope.drawLandingRipple(
    center: Offset,
    baseRadius: Float,
    progress: Float,
    color: Color = HeritageBoardPalette.BrassBright
) {
    if (progress <= 0.65f || progress >= 1f) return
    val t = ((progress - 0.65f) / 0.35f).coerceIn(0f, 1f)
    drawCircle(
        color = color.copy(alpha = (1f - t) * 0.65f),
        radius = baseRadius * (1.05f + t * 0.95f),
        center = center,
        style = Stroke(width = maxOf(1.dp.toPx(), baseRadius * 0.12f * (1f - t)))
    )
}

/**
 * Heritage lotus mandala drawn into a single reused Path (cached static layer only).
 */
internal fun DrawScope.drawLotusMandala(
    center: Offset,
    radius: Float,
    petalColor: Color,
    accentColor: Color,
    petalCount: Int = 8
) {
    drawCircle(
        color = accentColor.copy(alpha = 0.22f),
        radius = radius * 0.98f,
        center = center
    )
    val allPetals = Path()
    for (i in 0 until petalCount) {
        val angle = (2.0 * PI * i) / petalCount
        val tipX = center.x + (cos(angle) * radius * 0.88f).toFloat()
        val tipY = center.y + (sin(angle) * radius * 0.88f).toFloat()
        val leftAngle = angle - 0.32
        val rightAngle = angle + 0.32
        allPetals.moveTo(center.x, center.y)
        allPetals.quadraticTo(
            center.x + (cos(leftAngle) * radius * 0.52f).toFloat(),
            center.y + (sin(leftAngle) * radius * 0.52f).toFloat(),
            tipX,
            tipY
        )
        allPetals.quadraticTo(
            center.x + (cos(rightAngle) * radius * 0.52f).toFloat(),
            center.y + (sin(rightAngle) * radius * 0.52f).toFloat(),
            center.x,
            center.y
        )
        allPetals.close()
    }
    drawPath(allPetals, color = petalColor.copy(alpha = 0.76f))
    drawPath(allPetals, color = accentColor.copy(alpha = 0.65f), style = Stroke(width = maxOf(0.8f, radius * 0.045f)))
    drawCircle(color = accentColor, radius = radius * 0.24f, center = center)
    drawCircle(color = Color(0xFFFFF4D6), radius = radius * 0.11f, center = center)
}

internal fun DrawScope.drawSafeCrossEmblem(
    topLeft: Offset,
    cellSize: Float,
    color: Color
) {
    val inset = cellSize * 0.15f
    val stroke = maxOf(1.4.dp.toPx(), cellSize * 0.048f)
    drawLine(
        color = color,
        start = Offset(topLeft.x + inset, topLeft.y + inset),
        end = Offset(topLeft.x + cellSize - inset, topLeft.y + cellSize - inset),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(topLeft.x + cellSize - inset, topLeft.y + inset),
        end = Offset(topLeft.x + inset, topLeft.y + cellSize - inset),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
    val ctr = Offset(topLeft.x + cellSize / 2f, topLeft.y + cellSize / 2f)
    drawCircle(color = color.copy(alpha = 0.85f), radius = maxOf(2.dp.toPx(), cellSize * 0.08f), center = ctr)
}

/**
 * Pre-measured compact labels ("×2".."×6") cached once per composition for zero-allocation stack badges.
 */
@Composable
internal fun rememberCountBadgeLayouts(): Map<Int, TextLayoutResult> {
    val measurer = rememberTextMeasurer()
    return remember(measurer) {
        val style = TextStyle(
            color = Color(0xFFFFF5DC),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
        (2..6).associateWith { count ->
            measurer.measure("×$count", style)
        }
    }
}

/**
 * Crisp dark-navy brass-rimmed count badge drawn neatly at a stacked token's corner.
 */
internal fun DrawScope.drawCountBadge(
    center: Offset,
    radius: Float,
    count: Int,
    layouts: Map<Int, TextLayoutResult>,
    accentColor: Color = HeritageBoardPalette.BrassBright
) {
    if (count < 2) return
    val layout = layouts[count.coerceAtMost(6)] ?: return
    val textW = layout.size.width.toFloat()
    val textH = layout.size.height.toFloat()
    val badgeR = maxOf(radius, maxOf(textW, textH) * 0.64f)

    drawCircle(
        color = Color.Black.copy(alpha = 0.45f),
        radius = badgeR * 1.12f,
        center = Offset(center.x, center.y + 1.dp.toPx())
    )
    drawCircle(
        color = Color(0xFF141D2E),
        radius = badgeR,
        center = center
    )
    drawCircle(
        color = accentColor.copy(alpha = 0.92f),
        radius = badgeR,
        center = center,
        style = Stroke(width = maxOf(1.1.dp.toPx(), badgeR * 0.14f))
    )
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(center.x - textW / 2f, center.y - textH / 2f)
    )
}

/**
 * Smooth quadratic Bezier dashed arc preview for tiger jumps, Alquerque captures, and Navakankari flying moves.
 */
internal fun DrawScope.drawDashedArcPreview(
    from: Offset,
    to: Offset,
    liftPx: Float,
    color: Color,
    strokeWidth: Float = 2.2.dp.toPx(),
    segments: Int = 10
) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val dist = hypot(dx, dy)
    if (dist < 4f) return
    val midX = (from.x + to.x) * 0.5f
    val midY = (from.y + to.y) * 0.5f - liftPx
    val ctrl = Offset(midX, midY)

    // Subtle soft shadow under the arc
    for (i in 0 until segments step 2) {
        val t0 = i.toFloat() / segments.toFloat()
        val t1 = ((i + 1).coerceAtMost(segments)).toFloat() / segments.toFloat()
        val p0 = quadPoint(from, ctrl, to, t0)
        val p1 = quadPoint(from, ctrl, to, t1)
        drawLine(
            color = color.copy(alpha = 0.85f),
            start = p0,
            end = p1,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
    // Small arrowhead near destination pointing into the landing ring
    val nearEnd = quadPoint(from, ctrl, to, 0.86f)
    val ax = to.x - nearEnd.x
    val ay = to.y - nearEnd.y
    val alen = hypot(ax, ay).coerceAtLeast(0.001f)
    val ux = ax / alen
    val uy = ay / alen
    val px = -uy
    val py = ux
    val tip = Offset(to.x - ux * (strokeWidth * 2.1f), to.y - uy * (strokeWidth * 2.1f))
    val wingLen = strokeWidth * 2.8f
    val wingSpread = strokeWidth * 1.9f
    drawLine(
        color = color.copy(alpha = 0.92f),
        start = tip,
        end = Offset(tip.x - ux * wingLen + px * wingSpread, tip.y - uy * wingLen + py * wingSpread),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color.copy(alpha = 0.92f),
        start = tip,
        end = Offset(tip.x - ux * wingLen - px * wingSpread, tip.y - uy * wingLen - py * wingSpread),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
}

private fun quadPoint(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    )
}

/**
 * Faint understated directional chevron showing spiral travel direction on race boards.
 */
internal fun DrawScope.drawDirectionalChevron(
    center: Offset,
    dirX: Float,
    dirY: Float,
    sizePx: Float,
    color: Color,
    strokeWidth: Float = 1.6.dp.toPx()
) {
    val len = hypot(dirX, dirY).coerceAtLeast(0.001f)
    val ux = dirX / len
    val uy = dirY / len
    val px = -uy
    val py = ux
    val tip = Offset(center.x + ux * sizePx * 0.45f, center.y + uy * sizePx * 0.45f)
    val left = Offset(center.x - ux * sizePx * 0.45f + px * sizePx * 0.55f, center.y - uy * sizePx * 0.45f + py * sizePx * 0.55f)
    val right = Offset(center.x - ux * sizePx * 0.45f - px * sizePx * 0.55f, center.y - uy * sizePx * 0.45f - py * sizePx * 0.55f)
    drawLine(color = color, start = left, end = tip, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(color = color, start = right, end = tip, strokeWidth = strokeWidth, cap = StrokeCap.Round)
}

/**
 * Restrained fading antique-gold hop trail behind the squares traversed by the most recent move.
 * When [progress] < 1f, the trail visibly draws itself behind the moving piece.
 */
internal fun DrawScope.drawHopTrail(
    waypoints: List<Offset>,
    progress: Float,
    strokeWidth: Float,
    color: Color = HeritageBoardPalette.BrassBright
) {
    if (waypoints.size < 2) return
    val baseFade = if (progress < 1f) 0.64f else 0.24f
    val segCount = waypoints.size - 1
    val head = progress.coerceIn(0f, 1f) * segCount
    for (i in 0 until segCount) {
        if (i >= head) break
        val segFill = (head - i).coerceIn(0f, 1f)
        val ageRatio = (i + 1).toFloat() / segCount.toFloat()
        val segAlpha = baseFade * (0.32f + 0.68f * ageRatio)
        val start = waypoints[i]
        val endRaw = waypoints[i + 1]
        val end = if (segFill < 1f) {
            Offset(start.x + (endRaw.x - start.x) * segFill, start.y + (endRaw.y - start.y) * segFill)
        } else {
            endRaw
        }
        drawLine(
            color = color.copy(alpha = segAlpha),
            start = start,
            end = end,
            strokeWidth = strokeWidth * (0.75f + 0.35f * ageRatio),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color.copy(alpha = segAlpha * 0.85f),
            radius = strokeWidth * 0.72f,
            center = start
        )
    }
}

