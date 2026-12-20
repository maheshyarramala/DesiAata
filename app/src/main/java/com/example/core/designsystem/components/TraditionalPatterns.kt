package com.example.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.DesiAataThemeTokens

/**
 * Subtle traditional Indian geometric jaali diamond lattice drawn behind containers.
 */
fun Modifier.indianJaaliPattern(
    tint: Color,
    cellSizeDp: Float = 28f
): Modifier = this.drawBehind {
    val step = cellSizeDp.dp.toPx()
    if (step <= 0f) return@drawBehind
    val half = step / 2f
    val stroke = Stroke(width = 1.dp.toPx())
    var x = 0f
    while (x <= size.width + step) {
        var y = 0f
        while (y <= size.height + step) {
            val path = Path().apply {
                moveTo(x, y - half * 0.45f)
                lineTo(x + half * 0.45f, y)
                lineTo(x, y + half * 0.45f)
                lineTo(x - half * 0.45f, y)
                close()
            }
            drawPath(path = path, color = tint, style = stroke)
            drawCircle(color = tint, radius = 1.2.dp.toPx(), center = Offset(x, y))
            y += step
        }
        x += step
    }
}

@Composable
fun HeritageOrnamentDivider(
    modifier: Modifier = Modifier
) {
    val gold = DesiAataThemeTokens.colors.goldAccent
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = outline
        )
        Canvas(modifier = Modifier.size(14.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(diamond, color = gold, style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(color = gold, radius = 2.dp.toPx(), center = Offset(cx, cy))
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = outline
        )
    }
}
