package com.example.feature.traditional.boards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.animation.AnimatedCounterText
import com.example.core.animation.rememberCowrieRollAnimators
import com.example.core.animation.rememberDiceRollAnimator
import com.example.core.animation.tactilePressScale
import com.example.core.animation.turnSwitchPulse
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
    val extended = DesiAataThemeTokens.colors
    val hasRoll = spec.lastRollLabel != null || spec.diceValues.isNotEmpty() || spec.cowrieShellsUp.isNotEmpty()
    val rollKey = "${spec.lastRollLabel}_${spec.diceValues.joinToString(",")}_${spec.cowrieShellsUp.joinToString(",")}"
    val diceVisual = rememberDiceRollAnimator(rollKey = rollKey, hasRollValue = hasRoll)
    val cowrieCount = when (spec.mechanism) {
        RollMechanism.FOUR_COWRIES -> 4
        RollMechanism.SIX_COWRIES -> 6
        else -> 1
    }
    val cowrieVisuals = rememberCowrieRollAnimators(
        rollKey = rollKey,
        shellCount = cowrieCount,
        hasRollValue = hasRoll
    )
    val rollInteraction = remember { MutableInteractionSource() }
    val passInteraction = remember { MutableInteractionSource() }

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
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sculpted cowrie / ivory die / stick-dice visual tray
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (spec.mechanism) {
                        RollMechanism.FOUR_COWRIES, RollMechanism.SIX_COWRIES -> {
                            val shells = spec.cowrieShellsUp.ifEmpty {
                                List(cowrieCount) { false }
                            }
                            shells.forEachIndexed { idx, mouthUp ->
                                val v = cowrieVisuals.getOrNull(idx)
                                CowrieShellChip(
                                    mouthUp = mouthUp,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            if (v != null) {
                                                scaleX = v.scaleX
                                                scaleY = v.scaleY
                                                translationY = v.translationY
                                                rotationZ = v.rotationZ
                                            }
                                        }
                                        .semantics {
                                            contentDescription = if (mouthUp) "Cowrie up" else "Cowrie down"
                                        }
                                )
                            }
                            spec.lastRollLabel?.let { lbl ->
                                Spacer(modifier = Modifier.width(2.dp))
                                AnimatedCounterText(
                                    valueText = lbl,
                                    style = DesiAataThemeTokens.typography.counterSmall,
                                    color = extended.goldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            spec.bonusLabel?.let { bonus ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = extended.goldAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = bonus,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = extended.goldAccent,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        RollMechanism.SIX_SIDED_DIE -> {
                            val dieVal = spec.diceValues.firstOrNull()
                            IvoryDieBadge(
                                value = dieVal,
                                modifier = Modifier
                                    .size(44.dp)
                                    .graphicsLayer {
                                        scaleX = diceVisual.scale
                                        scaleY = diceVisual.scale
                                        translationY = diceVisual.translationY
                                        rotationZ = diceVisual.rotationZ
                                    }
                                    .semantics {
                                        contentDescription = if (dieVal != null) "Die shows $dieVal" else "Roll die"
                                    }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            AnimatedCounterText(
                                valueText = dieVal?.toString() ?: "Roll",
                                style = DesiAataThemeTokens.typography.counterMedium,
                                color = if (dieVal != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            spec.bonusLabel?.let { bonus ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = extended.goldAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = bonus,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = extended.goldAccent,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        RollMechanism.TWO_STICK_DICE -> {
                            val pair = spec.diceValues.ifEmpty { listOf(0, 0) }
                            pair.forEachIndexed { idx, value ->
                                val selected = !spec.isCombinedSelected && idx == spec.selectedRollIndex && spec.diceValues.isNotEmpty()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF6F0E4),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.2.dp,
                                        color = if (selected) extended.goldAccent else Color(0xFFC5963E)
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .width(44.dp)
                                        .graphicsLayer {
                                            scaleX = diceVisual.scale
                                            scaleY = diceVisual.scale
                                            translationY = diceVisual.translationY
                                            rotationZ = if (idx == 0) diceVisual.rotationZ else -diceVisual.rotationZ
                                        }
                                        .clip(RoundedCornerShape(10.dp))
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
                                    label = { Text("+${spec.diceValues.sum()}") },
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
                            interactionSource = passInteraction,
                            modifier = Modifier
                                .height(48.dp)
                                .tactilePressScale(passInteraction)
                                .testTag("play_pass_turn_button")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Pass turn", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Pass")
                        }
                    }

                    Button(
                        onClick = onRollClick,
                        enabled = interactive && spec.canRollNow,
                        interactionSource = rollInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.goldAccent,
                            contentColor = Color(0xFF101827)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .turnSwitchPulse(if (interactive && spec.canRollNow) spec.rollButtonLabel else null)
                            .tactilePressScale(rollInteraction)
                            .testTag("play_roll_button")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(spec.rollButtonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (spec.queuedRolls.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    spec.queuedRolls.forEachIndexed { idx, value ->
                        FilterChip(
                            selected = idx == spec.selectedRollIndex,
                            onClick = { onSelectQueuedRoll(idx) },
                            label = { Text(value.toString(), fontWeight = FontWeight.SemiBold) },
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
private fun IvoryDieBadge(value: Int?, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val pad = 2.dp.toPx()
                val rectSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val radius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                val bodyBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFCF5), Color(0xFFEBDDC3)),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                val rimStroke = Stroke(width = 1.6.dp.toPx())
                val emptyStroke = Stroke(1.5.dp.toPx())
                val cx = size.width / 2f
                val cy = size.height / 2f
                val off = size.minDimension * 0.23f
                val pipR = size.minDimension * 0.088f
                val pipColor = if (value == 1 || value == 6) Color(0xFF9C2F1E) else Color(0xFF1F2735)
                val pips = when (value) {
                    1 -> listOf(Offset(cx, cy))
                    2 -> listOf(Offset(cx - off, cy - off), Offset(cx + off, cy + off))
                    3 -> listOf(Offset(cx - off, cy - off), Offset(cx, cy), Offset(cx + off, cy + off))
                    4 -> listOf(
                        Offset(cx - off, cy - off), Offset(cx + off, cy - off),
                        Offset(cx - off, cy + off), Offset(cx + off, cy + off)
                    )
                    5 -> listOf(
                        Offset(cx - off, cy - off), Offset(cx + off, cy - off),
                        Offset(cx, cy),
                        Offset(cx - off, cy + off), Offset(cx + off, cy + off)
                    )
                    6 -> listOf(
                        Offset(cx - off, cy - off), Offset(cx + off, cy - off),
                        Offset(cx - off, cy), Offset(cx + off, cy),
                        Offset(cx - off, cy + off), Offset(cx + off, cy + off)
                    )
                    else -> emptyList()
                }
                onDrawBehind {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.28f),
                        topLeft = Offset(pad, pad + 2.dp.toPx()),
                        size = rectSize,
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        brush = bodyBrush,
                        topLeft = Offset(pad, pad),
                        size = rectSize,
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = Color(0xFFC5963E),
                        topLeft = Offset(pad, pad),
                        size = rectSize,
                        cornerRadius = radius,
                        style = rimStroke
                    )
                    pips.forEach { p ->
                        drawCircle(color = pipColor, radius = pipR, center = p)
                    }
                    if (value == null) {
                        drawCircle(
                            color = Color(0xFFC5963E).copy(alpha = 0.55f),
                            radius = pipR * 1.1f,
                            center = Offset(cx, cy),
                            style = emptyStroke
                        )
                    }
                }
            }
    )
}

@Composable
private fun CowrieShellChip(
    mouthUp: Boolean,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(width = 22.dp, height = 30.dp)
            .drawWithCache {
                val w = size.width - 2.dp.toPx()
                val h = size.height - 2.dp.toPx()
                val topLeft = Offset(1.dp.toPx(), 1.dp.toPx())
                val shellSize = Size(w, h)
                val shellBrush = if (mouthUp) {
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFDF8), Color(0xFFF0E4CC), Color(0xFFC7B08A)),
                        center = Offset(size.width * 0.42f, size.height * 0.36f),
                        radius = h * 0.72f
                    )
                } else {
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFE7C78C), Color(0xFFB58847), Color(0xFF7D5826)),
                        center = Offset(size.width * 0.36f, size.height * 0.32f),
                        radius = h * 0.75f
                    )
                }
                val outlineStroke = Stroke(1.1.dp.toPx())
                val slitStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val midX = size.width / 2f
                val slit = Path().apply {
                    moveTo(midX, size.height * 0.20f)
                    quadraticTo(midX - 1.6.dp.toPx(), size.height * 0.5f, midX, size.height * 0.80f)
                }
                onDrawBehind {
                    drawOval(
                        color = Color.Black.copy(alpha = 0.25f),
                        topLeft = Offset(topLeft.x, topLeft.y + 1.5.dp.toPx()),
                        size = shellSize
                    )
                    drawOval(brush = shellBrush, topLeft = topLeft, size = shellSize)
                    drawOval(
                        color = Color(0xFF5D3D1A).copy(alpha = 0.85f),
                        topLeft = topLeft,
                        size = shellSize,
                        style = outlineStroke
                    )
                    if (mouthUp) {
                        drawPath(path = slit, color = Color(0xFF3E2610), style = slitStroke)
                        for (i in 1..3) {
                            val ty = size.height * (0.28f + i * 0.11f)
                            drawLine(
                                color = Color(0xFF8C6B3D).copy(alpha = 0.55f),
                                start = Offset(midX - 2.6.dp.toPx(), ty),
                                end = Offset(midX + 1.8.dp.toPx(), ty),
                                strokeWidth = 0.8.dp.toPx()
                            )
                        }
                    } else {
                        drawOval(
                            color = Color.White.copy(alpha = 0.28f),
                            topLeft = Offset(size.width * 0.30f, size.height * 0.18f),
                            size = Size(w * 0.24f, h * 0.32f)
                        )
                    }
                }
            }
    )
}
