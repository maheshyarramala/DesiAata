package com.example.feature.traditional.boards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.feature.traditional.RollMechanism
import com.example.feature.traditional.RollTraySpec

@Composable
fun TraditionalRollTray(
    spec: RollTraySpec,
    interactive: Boolean,
    onRollClick: () -> Unit,
    onSelectQueuedRoll: (Int) -> Unit,
    onSelectPagadeMode: (dieIndex: Int, useCombined: Boolean) -> Unit,
    onPassTurn: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("play_roll_tray"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Visual shell / die display
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (spec.mechanism) {
                        RollMechanism.FOUR_COWRIES, RollMechanism.SIX_COWRIES -> {
                            val shells = spec.cowrieShellsUp.ifEmpty {
                                val count = if (spec.mechanism == RollMechanism.FOUR_COWRIES) 4 else 6
                                List(count) { false }
                            }
                            shells.forEach { mouthUp ->
                                CowrieShellChip(mouthUp = mouthUp)
                            }
                            spec.lastRollLabel?.let { lbl ->
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = lbl,
                                    style = DesiAataThemeTokens.typography.counterSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        RollMechanism.SIX_SIDED_DIE -> {
                            val dieVal = spec.diceValues.firstOrNull()
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = Color(0xFFF6F0E4),
                                border = BorderStroke(1.5.dp, Color(0xFFC5963E)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = dieVal?.toString() ?: "–",
                                        style = DesiAataThemeTokens.typography.counterMedium,
                                        color = Color(0xFF101827)
                                    )
                                }
                            }
                            Text(
                                text = spec.lastRollLabel ?: "Ready to roll",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        RollMechanism.TWO_STICK_DICE -> {
                            val pair = spec.diceValues.ifEmpty { listOf(0, 0) }
                            pair.forEachIndexed { idx, value ->
                                val selected = !spec.isCombinedSelected && idx == spec.selectedRollIndex && spec.diceValues.isNotEmpty()
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF6F0E4),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFC5963E)
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .width(44.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable(enabled = interactive && spec.diceValues.isNotEmpty()) {
                                            onSelectPagadeMode(idx, false)
                                        }
                                        .testTag("pagade_die_chip_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (value == 0) "–" else value.toString(),
                                            style = DesiAataThemeTokens.typography.counterMedium,
                                            color = Color(0xFF101827)
                                        )
                                    }
                                }
                            }
                            if (spec.canCombineDice) {
                                FilterChip(
                                    selected = spec.isCombinedSelected,
                                    onClick = { onSelectPagadeMode(0, !spec.isCombinedSelected) },
                                    label = { Text("Sum ${spec.diceValues.sum()}") },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("pagade_combine_chip")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (spec.canPassTurn) {
                        OutlinedButton(
                            onClick = onPassTurn,
                            enabled = interactive,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("play_pass_turn_button")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pass")
                        }
                    }

                    Button(
                        onClick = onRollClick,
                        enabled = interactive && spec.canRollNow,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("play_roll_button")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(spec.rollButtonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Ashta Chamma queued rolls strip (when player rolled 4/8 and queued multiple rolls)
            if (spec.queuedRolls.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Queue:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    spec.queuedRolls.forEachIndexed { idx, value ->
                        FilterChip(
                            selected = idx == spec.selectedRollIndex,
                            onClick = { onSelectQueuedRoll(idx) },
                            label = { Text(value.toString()) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ashta_queue_chip_$idx")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CowrieShellChip(mouthUp: Boolean) {
    Canvas(modifier = Modifier.size(width = 20.dp, height = 28.dp)) {
        val fill = if (mouthUp) Color(0xFFFDF8EE) else Color(0xFFC49E62)
        drawOval(
            color = fill,
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx())
        )
        drawOval(
            color = Color(0xFF5D3D1A),
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
            style = Stroke(1.2.dp.toPx())
        )
        if (mouthUp) {
            drawLine(
                color = Color(0xFF3E2B14),
                start = Offset(size.width / 2f, size.height * 0.2f),
                end = Offset(size.width / 2f, size.height * 0.8f),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
