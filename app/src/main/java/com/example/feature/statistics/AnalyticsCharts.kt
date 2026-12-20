package com.example.feature.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.model.GameId
import com.example.domain.statistics.DifficultyWinRatePoint
import com.example.domain.statistics.GamePerformanceBreakdown
import com.example.domain.statistics.TrendPoint
import java.util.Locale

@Composable
fun OutcomeBreakdownDonutChart(
    wins: Int,
    losses: Int,
    draws: Int,
    winPercentage: Float,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val winColor = extended.success
    val lossColor = MaterialTheme.colorScheme.error
    val drawColor = extended.goldAccent
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val total = (wins + losses + draws).coerceAtLeast(0)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_outcome_donut"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier.size(132.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(124.dp)) {
                val strokePx = 18.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val topLeft = Offset(inset, inset)

                if (total == 0) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                } else {
                    var startAngle = -90f
                    val segments = listOf(
                        wins to winColor,
                        draws to drawColor,
                        losses to lossColor
                    )
                    segments.forEach { (count, color) ->
                        if (count > 0) {
                            val sweep = (count.toFloat() / total.toFloat()) * 360f
                            drawArc(
                                color = color,
                                startAngle = startAngle,
                                sweepAngle = (sweep - if (total > count) 2.5f else 0f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format(Locale.US, "%.0f%%", winPercentage),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Win Rate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChartLegendRow(label = "Wins", value = wins, color = winColor)
            ChartLegendRow(label = "Losses", value = losses, color = lossColor)
            ChartLegendRow(label = "Draws", value = draws, color = drawColor)
        }
    }
}

@Composable
private fun ChartLegendRow(
    label: String,
    value: Int,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun PerGameWinRateBarChart(
    breakdowns: List<GamePerformanceBreakdown>,
    displayNames: Map<GameId, String>,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val barColor = extended.goldAccent
    val winColor = extended.success
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_per_game_bars"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (breakdowns.isEmpty()) {
            Text(
                text = "No completed matches in this filter range yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            breakdowns.forEach { item ->
                val title = displayNames[item.gameId] ?: item.gameId.name
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${item.wins}W / ${item.totalMatches}M (${String.format(Locale.US, "%.0f%%", item.winPercentage)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.goldAccent
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    ) {
                        val radius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        drawRoundRect(
                            color = trackColor,
                            size = size,
                            cornerRadius = radius
                        )
                        val fillWidth = (size.width * (item.winPercentage / 100f)).coerceIn(0f, size.width)
                        if (fillWidth > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(listOf(barColor, winColor)),
                                size = Size(fillWidth, size.height),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiDifficultyWinRateChart(
    points: List<DifficultyWinRatePoint>,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val barColor = extended.terracottaAccent
    val accentColor = extended.goldAccent
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val hasAnyAiMatches = points.any { it.matches > 0 }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_ai_difficulty"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!hasAnyAiMatches) {
            Text(
                text = "Play offline matches against AI to unlock difficulty win-rate telemetry.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .padding(horizontal = 8.dp)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.44f).coerceAtMost(44.dp.toPx())

                // Baseline
                drawLine(
                    color = trackColor,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.5.dp.toPx()
                )

                points.forEachIndexed { index, point ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    // Background track
                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.45f),
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius
                    )
                    if (point.matches > 0) {
                        val heightFraction = (point.winPercentage / 100f).coerceIn(0.06f, 1f)
                        val barH = size.height * heightFraction
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(accentColor, barColor)),
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = radius
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                points.forEach { point ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = point.difficulty.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (point.matches > 0) {
                                "${point.wins}/${point.matches} (${String.format(Locale.US, "%.0f%%", point.winPercentage)})"
                            } else {
                                "0 games"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MatchTrendLineChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val lineColor = extended.goldAccent
    val pointColor = extended.success
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_win_trend"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (points.isEmpty()) {
            Text(
                text = "Complete matches across sessions to visualize your recent win-rate trend.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Horizontal reference grid lines (0%, 50%, 100%)
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = size.height * (1f - fraction)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) {
                        size.width / 2f
                    } else {
                        (idx.toFloat() / (points.size - 1).toFloat()) * size.width
                    }
                    val y = size.height * (1f - (pt.winPercentage / 100f).coerceIn(0f, 1f))
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val areaPath = Path().apply {
                        moveTo(coords.first().x, size.height)
                        coords.forEach { lineTo(it.x, it.y) }
                        lineTo(coords.last().x, size.height)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
                        )
                    )

                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        coords.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEach { pt ->
                    drawCircle(color = pointColor, radius = 5.dp.toPx(), center = pt)
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = pt
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEach { pt ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${pt.wins}/${pt.matches}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
