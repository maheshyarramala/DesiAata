package com.example.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.model.GameId

@Composable
fun GameBoardVectorArt(
    gameId: GameId,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val boardBrush = Brush.linearGradient(
        colors = listOf(extended.boardWoodLight, extended.boardWoodDark)
    )
    val inlay = extended.boardInlayLine
    val terracotta = extended.terracottaAccent
    val ivory = Color(0xFFF6F0E4)
    val emerald = extended.success

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(boardBrush)
            .border(
                width = 1.dp,
                color = inlay.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.medium
            )
            .semantics { this.contentDescription = contentDescription }
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (gameId) {
                GameId.PULI_MEKA -> drawPuliMekaBoard(inlay, terracotta, ivory)
                GameId.CHOWKA_BARA -> drawChowkaBaraBoard(inlay, terracotta, ivory)
                GameId.ASHTA_CHAMMA -> drawAshtaChammaBoard(inlay, terracotta, ivory, emerald)
                GameId.NAVAKANKARI -> drawNavakankariBoard(inlay, terracotta, ivory)
                GameId.PACHISI -> drawPachisiBoard(inlay, terracotta, ivory, emerald)
                GameId.SNAKES_AND_LADDERS -> drawSnakesAndLaddersBoard(inlay, terracotta, emerald, ivory)
                GameId.PAGADE -> drawPagadeBoard(inlay, terracotta, ivory)
                GameId.ALQUERQUE -> drawAlquerqueBoard(inlay, terracotta, ivory)
            }
        }
    }
}

private fun DrawScope.drawPuliMekaBoard(inlay: Color, tiger: Color, goat: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
    val apex = Offset(w * 0.5f, h * 0.08f)
    val topLeft = Offset(w * 0.14f, h * 0.34f)
    val topRight = Offset(w * 0.86f, h * 0.34f)
    val botLeft = Offset(w * 0.08f, h * 0.90f)
    val botRight = Offset(w * 0.92f, h * 0.90f)

    // Triangle peak to base corners
    drawLine(inlay, apex, botLeft, strokeWidth = stroke.width)
    drawLine(inlay, apex, botRight, strokeWidth = stroke.width)
    drawLine(inlay, apex, Offset(w * 0.5f, h * 0.90f), strokeWidth = stroke.width)

    // Horizontal mountain levels
    val yLevels = listOf(0.34f, 0.53f, 0.72f, 0.90f)
    yLevels.forEachIndexed { idx, yf ->
        val inset = (3 - idx) * 0.06f
        val lx = w * (0.08f + inset)
        val rx = w * (0.92f - inset)
        drawLine(inlay, Offset(lx, h * yf), Offset(rx, h * yf), strokeWidth = stroke.width)
    }

    // Inner verticals
    drawLine(inlay, topLeft, Offset(w * 0.25f, h * 0.90f), strokeWidth = stroke.width)
    drawLine(inlay, topRight, Offset(w * 0.75f, h * 0.90f), strokeWidth = stroke.width)

    // 3 Tigers near apex
    val rTiger = size.minDimension * 0.068f
    drawCircle(tiger, rTiger, apex)
    drawCircle(inlay, rTiger, apex, style = Stroke(1.2.dp.toPx()))
    drawCircle(tiger, rTiger, Offset(w * 0.37f, h * 0.34f))
    drawCircle(tiger, rTiger, Offset(w * 0.63f, h * 0.34f))

    // Goats along lower lines
    val rGoat = size.minDimension * 0.052f
    listOf(
        Offset(w * 0.30f, h * 0.72f),
        Offset(w * 0.50f, h * 0.72f),
        Offset(w * 0.70f, h * 0.72f),
        Offset(w * 0.25f, h * 0.90f),
        Offset(w * 0.50f, h * 0.90f),
        Offset(w * 0.75f, h * 0.90f)
    ).forEach { pos ->
        drawCircle(goat, rGoat, pos)
    }
}

private fun DrawScope.drawChowkaBaraBoard(inlay: Color, accent: Color, ivory: Color) {
    val grid = 5
    val pad = size.minDimension * 0.08f
    val boardSize = size.minDimension - pad * 2
    val originX = (size.width - boardSize) / 2f
    val originY = (size.height - boardSize) / 2f
    val cell = boardSize / grid
    val stroke = 1.3.dp.toPx()

    drawRect(inlay, Offset(originX, originY), Size(boardSize, boardSize), style = Stroke(stroke))
    for (i in 1 until grid) {
        drawLine(inlay, Offset(originX + i * cell, originY), Offset(originX + i * cell, originY + boardSize), stroke)
        drawLine(inlay, Offset(originX, originY + i * cell), Offset(originX + boardSize, originY + i * cell), stroke)
    }
    // Safe crossed cells (mid edges + center)
    val safeCells = listOf(2 to 0, 0 to 2, 4 to 2, 2 to 4, 2 to 2)
    safeCells.forEach { (cx, cy) ->
        val x = originX + cx * cell
        val y = originY + cy * cell
        if (cx == 2 && cy == 2) {
            drawRect(accent.copy(alpha = 0.55f), Offset(x + 2, y + 2), Size(cell - 4, cell - 4))
        }
        drawLine(inlay, Offset(x, y), Offset(x + cell, y + cell), stroke)
        drawLine(inlay, Offset(x + cell, y), Offset(x, y + cell), stroke)
    }
    drawCircle(ivory, cell * 0.24f, Offset(originX + 2.5f * cell, originY + 0.5f * cell))
    drawCircle(accent, cell * 0.24f, Offset(originX + 2.5f * cell, originY + 4.5f * cell))
}

private fun DrawScope.drawAshtaChammaBoard(inlay: Color, accent: Color, ivory: Color, emerald: Color) {
    drawChowkaBaraBoard(inlay, accent, ivory)
    val boardSize = size.minDimension * 0.84f
    val originX = (size.width - boardSize) / 2f
    val originY = (size.height - boardSize) / 2f
    val cell = boardSize / 5f
    drawCircle(emerald, cell * 0.22f, Offset(originX + 0.5f * cell, originY + 2.5f * cell))
    drawCircle(inlay, cell * 0.22f, Offset(originX + 4.5f * cell, originY + 2.5f * cell))
}

private fun DrawScope.drawNavakankariBoard(inlay: Color, accent: Color, ivory: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxHalf = size.minDimension * 0.42f
    val stroke = 1.4.dp.toPx()

    val rings = listOf(1f, 0.66f, 0.34f)
    rings.forEach { factor ->
        val half = maxHalf * factor
        drawRect(
            color = inlay,
            topLeft = Offset(cx - half, cy - half),
            size = Size(half * 2, half * 2),
            style = Stroke(stroke)
        )
    }
    // Midpoint connectors
    val inner = maxHalf * 0.34f
    drawLine(inlay, Offset(cx, cy - maxHalf), Offset(cx, cy - inner), stroke)
    drawLine(inlay, Offset(cx, cy + inner), Offset(cx, cy + maxHalf), stroke)
    drawLine(inlay, Offset(cx - maxHalf, cy), Offset(cx - inner, cy), stroke)
    drawLine(inlay, Offset(cx + inner, cy), Offset(cx + maxHalf, cy), stroke)

    val r = size.minDimension * 0.055f
    drawCircle(ivory, r, Offset(cx - maxHalf, cy - maxHalf))
    drawCircle(ivory, r, Offset(cx, cy - maxHalf))
    drawCircle(ivory, r, Offset(cx + maxHalf, cy - maxHalf))
    drawCircle(accent, r, Offset(cx - maxHalf * 0.66f, cy))
    drawCircle(accent, r, Offset(cx + maxHalf * 0.66f, cy + maxHalf * 0.66f))
}

private fun DrawScope.drawPachisiBoard(inlay: Color, accent: Color, ivory: Color, emerald: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val armLen = size.minDimension * 0.42f
    val armHalfW = size.minDimension * 0.14f
    val stroke = 1.3.dp.toPx()

    // Central Charkoni square
    drawRect(
        color = accent.copy(alpha = 0.45f),
        topLeft = Offset(cx - armHalfW, cy - armHalfW),
        size = Size(armHalfW * 2, armHalfW * 2)
    )
    drawRect(
        color = inlay,
        topLeft = Offset(cx - armHalfW, cy - armHalfW),
        size = Size(armHalfW * 2, armHalfW * 2),
        style = Stroke(stroke)
    )
    // 4 Arms
    drawRect(inlay, Offset(cx - armHalfW, cy - armLen), Size(armHalfW * 2, armLen - armHalfW), style = Stroke(stroke))
    drawRect(inlay, Offset(cx - armHalfW, cy + armHalfW), Size(armHalfW * 2, armLen - armHalfW), style = Stroke(stroke))
    drawRect(inlay, Offset(cx - armLen, cy - armHalfW), Size(armLen - armHalfW, armHalfW * 2), style = Stroke(stroke))
    drawRect(inlay, Offset(cx + armHalfW, cy - armHalfW), Size(armLen - armHalfW, armHalfW * 2), style = Stroke(stroke))

    // Cross lines inside arms
    drawLine(inlay, Offset(cx, cy - armLen), Offset(cx, cy - armHalfW), stroke * 0.8f)
    drawLine(inlay, Offset(cx, cy + armHalfW), Offset(cx, cy + armLen), stroke * 0.8f)
    drawLine(inlay, Offset(cx - armLen, cy), Offset(cx - armHalfW, cy), stroke * 0.8f)
    drawLine(inlay, Offset(cx + armHalfW, cy), Offset(cx + armLen, cy), stroke * 0.8f)

    // Pawns
    val r = size.minDimension * 0.05f
    drawCircle(ivory, r, Offset(cx - armHalfW * 0.45f, cy - armLen * 0.72f))
    drawCircle(emerald, r, Offset(cx + armLen * 0.72f, cy - armHalfW * 0.45f))
    drawCircle(accent, r, Offset(cx + armHalfW * 0.45f, cy + armLen * 0.72f))
}

private fun DrawScope.drawSnakesAndLaddersBoard(
    inlay: Color,
    accent: Color,
    emerald: Color,
    ivory: Color
) {
    val boardSize = size.minDimension * 0.84f
    val ox = (size.width - boardSize) / 2f
    val oy = (size.height - boardSize) / 2f
    val cell = boardSize / 4f
    val stroke = 1.1.dp.toPx()

    drawRect(inlay, Offset(ox, oy), Size(boardSize, boardSize), style = Stroke(stroke))
    for (i in 1 until 4) {
        drawLine(inlay.copy(alpha = 0.5f), Offset(ox + i * cell, oy), Offset(ox + i * cell, oy + boardSize), stroke)
        drawLine(inlay.copy(alpha = 0.5f), Offset(ox, oy + i * cell), Offset(ox + boardSize, oy + i * cell), stroke)
    }
    // Ladder
    val l1Start = Offset(ox + cell * 0.7f, oy + cell * 3.5f)
    val l1End = Offset(ox + cell * 1.4f, oy + cell * 1.2f)
    val l2Start = Offset(ox + cell * 1.1f, oy + cell * 3.5f)
    val l2End = Offset(ox + cell * 1.8f, oy + cell * 1.2f)
    drawLine(inlay, l1Start, l1End, 2.dp.toPx())
    drawLine(inlay, l2Start, l2End, 2.dp.toPx())
    for (step in 1..4) {
        val t = step / 5f
        val p1 = Offset(l1Start.x + (l1End.x - l1Start.x) * t, l1Start.y + (l1End.y - l1Start.y) * t)
        val p2 = Offset(l2Start.x + (l2End.x - l2Start.x) * t, l2Start.y + (l2End.y - l2Start.y) * t)
        drawLine(inlay, p1, p2, 1.5.dp.toPx())
    }
    // Serpent S-curve
    val snake = Path().apply {
        moveTo(ox + cell * 3.2f, oy + cell * 0.6f)
        cubicTo(
            ox + cell * 2.1f, oy + cell * 1.4f,
            ox + cell * 3.9f, oy + cell * 2.4f,
            ox + cell * 2.6f, oy + cell * 3.4f
        )
    }
    drawPath(snake, color = emerald, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(accent, 3.5.dp.toPx(), Offset(ox + cell * 3.2f, oy + cell * 0.6f))
    drawCircle(ivory, 3.dp.toPx(), Offset(ox + cell * 0.5f, oy + cell * 0.5f))
}

private fun DrawScope.drawPagadeBoard(inlay: Color, accent: Color, ivory: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    // Two long carved dice + central cross preview
    val dieW = size.width * 0.52f
    val dieH = size.height * 0.22f
    val stroke = 1.4.dp.toPx()

    drawRoundRect(
        color = accent.copy(alpha = 0.35f),
        topLeft = Offset(cx - dieW / 2f, cy - dieH * 1.15f),
        size = Size(dieW, dieH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = inlay,
        topLeft = Offset(cx - dieW / 2f, cy - dieH * 1.15f),
        size = Size(dieW, dieH),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(stroke)
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.35f),
        topLeft = Offset(cx - dieW / 2f, cy + dieH * 0.15f),
        size = Size(dieW, dieH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = inlay,
        topLeft = Offset(cx - dieW / 2f, cy + dieH * 0.15f),
        size = Size(dieW, dieH),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(stroke)
    )
    // Pip dots
    val pipR = 2.6.dp.toPx()
    for (i in -1..1) {
        drawCircle(ivory, pipR, Offset(cx + i * dieW * 0.24f, cy - dieH * 0.65f))
    }
    drawCircle(ivory, pipR, Offset(cx - dieW * 0.22f, cy + dieH * 0.65f))
    drawCircle(ivory, pipR, Offset(cx + dieW * 0.22f, cy + dieH * 0.65f))
}

private fun DrawScope.drawAlquerqueBoard(inlay: Color, accent: Color, ivory: Color) {
    val boardSize = size.minDimension * 0.84f
    val ox = (size.width - boardSize) / 2f
    val oy = (size.height - boardSize) / 2f
    val step = boardSize / 4f
    val stroke = 1.2.dp.toPx()

    for (i in 0..4) {
        drawLine(inlay, Offset(ox + i * step, oy), Offset(ox + i * step, oy + boardSize), stroke)
        drawLine(inlay, Offset(ox, oy + i * step), Offset(ox + boardSize, oy + i * step), stroke)
    }
    // Alquerque full diagonals
    drawLine(inlay, Offset(ox, oy), Offset(ox + boardSize, oy + boardSize), stroke)
    drawLine(inlay, Offset(ox + boardSize, oy), Offset(ox, oy + boardSize), stroke)
    drawLine(inlay, Offset(ox + 2 * step, oy), Offset(ox + boardSize, oy + 2 * step), stroke)
    drawLine(inlay, Offset(ox, oy + 2 * step), Offset(ox + 2 * step, oy + boardSize), stroke)
    drawLine(inlay, Offset(ox + 2 * step, oy), Offset(ox, oy + 2 * step), stroke)
    drawLine(inlay, Offset(ox + boardSize, oy + 2 * step), Offset(ox + 2 * step, oy + boardSize), stroke)

    val r = size.minDimension * 0.048f
    for (col in 0..4) {
        drawCircle(ivory, r, Offset(ox + col * step, oy))
        drawCircle(accent, r, Offset(ox + col * step, oy + boardSize))
    }
}
