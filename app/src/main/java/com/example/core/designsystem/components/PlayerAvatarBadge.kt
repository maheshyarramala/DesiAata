package com.example.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.model.PlayerAvatar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun resolvePlayerTokenColor(token: String?, fallback: Color): Color = when (token) {
    "AMBER_GOLD" -> Color(0xFFD99B26)
    "CRIMSON_SINDUR" -> Color(0xFFD64545)
    "PEACOCK_TEAL" -> Color(0xFF1F9D8B)
    "ROYAL_INDIGO" -> Color(0xFF4B6FE8)
    "EMERALD_LEAF" -> Color(0xFF2E9F64)
    "MARIGOLD_SAFFRON" -> Color(0xFFEA7B2D)
    else -> fallback
}

@Composable
fun PlayerAvatarBadge(
    avatar: PlayerAvatar,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    accentColorToken: String? = null
) {
    val extended = DesiAataThemeTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val crestColor = resolvePlayerTokenColor(
        token = accentColorToken,
        fallback = if (isSelected) primary else extended.goldAccent
    )
    val secondaryColor = extended.success
    val bgBrush = Brush.radialGradient(
        colors = listOf(
            crestColor.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.surface
        )
    )

    Box(
        modifier = modifier
            .semantics { contentDescription = avatar.displayName }
            .clip(CircleShape)
            .background(bgBrush)
            .border(
                width = if (isSelected) 2.5.dp else 1.25.dp,
                color = if (isSelected) crestColor else crestColor.copy(alpha = 0.45f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = size.minDimension / 2f

            // Outer heritage double ring
            drawCircle(
                color = crestColor.copy(alpha = 0.26f),
                radius = r * 0.94f,
                style = Stroke(width = 1.2.dp.toPx())
            )

            when (avatar) {
                PlayerAvatar.TIGER_CREST -> drawTigerCrest(cx, cy, r, crestColor, secondaryColor)
                PlayerAvatar.ROYAL_ELEPHANT -> drawRoyalElephant(cx, cy, r, crestColor, secondaryColor)
                PlayerAvatar.LOTUS_SEAL -> drawLotusSeal(cx, cy, r, crestColor, secondaryColor)
                PlayerAvatar.PEACOCK_CROWN -> drawPeacockCrown(cx, cy, r, crestColor, secondaryColor)
                PlayerAvatar.CHAKRA_SHIELD -> drawChakraShield(cx, cy, r, crestColor, secondaryColor)
                PlayerAvatar.WOODEN_DIE -> drawWoodenDie(cx, cy, r, crestColor, secondaryColor)
                PlayerAvatar.COWRIE_SHELL -> drawCowrieShell(cx, cy, r, crestColor, secondaryColor)
                PlayerAvatar.TEMPLE_ARCH -> drawTempleArch(cx, cy, r, crestColor, secondaryColor)
            }
        }
    }
}

private fun DrawScope.drawTigerCrest(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    secondary: Color
) {
    val stroke = Stroke(width = r * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val head = Path().apply {
        moveTo(cx - r * 0.48f, cy - r * 0.18f)
        lineTo(cx - r * 0.56f, cy - r * 0.56f)
        lineTo(cx - r * 0.22f, cy - r * 0.38f)
        lineTo(cx + r * 0.22f, cy - r * 0.38f)
        lineTo(cx + r * 0.56f, cy - r * 0.56f)
        lineTo(cx + r * 0.48f, cy - r * 0.18f)
        lineTo(cx + r * 0.52f, cy + r * 0.16f)
        lineTo(cx + r * 0.25f, cy + r * 0.54f)
        lineTo(cx, cy + r * 0.62f)
        lineTo(cx - r * 0.25f, cy + r * 0.54f)
        lineTo(cx - r * 0.52f, cy + r * 0.16f)
        close()
    }
    drawPath(head, color = accent.copy(alpha = 0.22f))
    drawPath(head, color = accent, style = stroke)

    // Forehead stripes
    drawLine(accent, Offset(cx, cy - r * 0.34f), Offset(cx, cy - r * 0.12f), strokeWidth = r * 0.09f, cap = StrokeCap.Round)
    drawLine(accent, Offset(cx - r * 0.18f, cy - r * 0.30f), Offset(cx - r * 0.12f, cy - r * 0.16f), strokeWidth = r * 0.08f, cap = StrokeCap.Round)
    drawLine(accent, Offset(cx + r * 0.18f, cy - r * 0.30f), Offset(cx + r * 0.12f, cy - r * 0.16f), strokeWidth = r * 0.08f, cap = StrokeCap.Round)

    // Eyes
    drawCircle(secondary, radius = r * 0.09f, center = Offset(cx - r * 0.22f, cy + r * 0.02f))
    drawCircle(secondary, radius = r * 0.09f, center = Offset(cx + r * 0.22f, cy + r * 0.02f))

    // Nose triangle & whisker marks
    val nose = Path().apply {
        moveTo(cx - r * 0.13f, cy + r * 0.20f)
        lineTo(cx + r * 0.13f, cy + r * 0.20f)
        lineTo(cx, cy + r * 0.34f)
        close()
    }
    drawPath(nose, color = accent)
    drawLine(accent, Offset(cx, cy + r * 0.34f), Offset(cx, cy + r * 0.48f), strokeWidth = r * 0.08f, cap = StrokeCap.Round)
}

private fun DrawScope.drawRoyalElephant(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    secondary: Color
) {
    val stroke = Stroke(width = r * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Ornate ear + dome
    val silhouette = Path().apply {
        moveTo(cx - r * 0.48f, cy - r * 0.22f)
        quadraticTo(cx - r * 0.62f, cy - r * 0.56f, cx - r * 0.16f, cy - r * 0.52f)
        quadraticTo(cx + r * 0.28f, cy - r * 0.56f, cx + r * 0.46f, cy - r * 0.24f)
        quadraticTo(cx + r * 0.56f, cy + r * 0.04f, cx + r * 0.36f, cy + r * 0.24f)
        lineTo(cx + r * 0.26f, cy + r * 0.14f)
        lineTo(cx + r * 0.24f, cy + r * 0.52f)
        quadraticTo(cx + r * 0.36f, cy + r * 0.66f, cx + r * 0.14f, cy + r * 0.64f)
        quadraticTo(cx + r * 0.02f, cy + r * 0.56f, cx + r * 0.04f, cy + r * 0.22f)
        lineTo(cx - r * 0.22f, cy + r * 0.24f)
        quadraticTo(cx - r * 0.54f, cy + r * 0.18f, cx - r * 0.48f, cy - r * 0.22f)
        close()
    }
    drawPath(silhouette, color = accent.copy(alpha = 0.22f))
    drawPath(silhouette, color = accent, style = stroke)
    // Tusk
    val tusk = Path().apply {
        moveTo(cx + r * 0.24f, cy + r * 0.20f)
        quadraticTo(cx + r * 0.54f, cy + r * 0.32f, cx + r * 0.46f, cy + r * 0.48f)
    }
    drawPath(tusk, color = Color(0xFFF6EFE0), style = Stroke(width = r * 0.09f, cap = StrokeCap.Round))
    // Tilak gem & eye
    drawCircle(secondary, radius = r * 0.10f, center = Offset(cx + r * 0.06f, cy - r * 0.30f))
    drawCircle(accent, radius = r * 0.07f, center = Offset(cx + r * 0.20f, cy - r * 0.08f))
}

private fun DrawScope.drawLotusSeal(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    secondary: Color
) {
    val stroke = Stroke(width = r * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val baseY = cy + r * 0.36f
    // Side petals
    val leftOuter = Path().apply {
        moveTo(cx, baseY)
        quadraticTo(cx - r * 0.70f, cy + r * 0.10f, cx - r * 0.56f, cy - r * 0.26f)
        quadraticTo(cx - r * 0.20f, cy - r * 0.10f, cx, baseY)
    }
    val rightOuter = Path().apply {
        moveTo(cx, baseY)
        quadraticTo(cx + r * 0.70f, cy + r * 0.10f, cx + r * 0.56f, cy - r * 0.26f)
        quadraticTo(cx + r * 0.20f, cy - r * 0.10f, cx, baseY)
    }
    val leftInner = Path().apply {
        moveTo(cx, baseY)
        quadraticTo(cx - r * 0.46f, cy - r * 0.12f, cx - r * 0.30f, cy - r * 0.46f)
        quadraticTo(cx - r * 0.06f, cy - r * 0.18f, cx, baseY)
    }
    val rightInner = Path().apply {
        moveTo(cx, baseY)
        quadraticTo(cx + r * 0.46f, cy - r * 0.12f, cx + r * 0.30f, cy - r * 0.46f)
        quadraticTo(cx + r * 0.06f, cy - r * 0.18f, cx, baseY)
    }
    val centerPetal = Path().apply {
        moveTo(cx, baseY)
        quadraticTo(cx - r * 0.26f, cy - r * 0.16f, cx, cy - r * 0.60f)
        quadraticTo(cx + r * 0.26f, cy - r * 0.16f, cx, baseY)
    }
    listOf(leftOuter, rightOuter, leftInner, rightInner).forEach {
        drawPath(it, color = accent.copy(alpha = 0.20f))
        drawPath(it, color = accent, style = stroke)
    }
    drawPath(centerPetal, color = secondary.copy(alpha = 0.28f))
    drawPath(centerPetal, color = accent, style = stroke)
    // Water line
    drawLine(secondary, Offset(cx - r * 0.48f, cy + r * 0.50f), Offset(cx + r * 0.48f, cy + r * 0.50f), strokeWidth = r * 0.09f, cap = StrokeCap.Round)
}

private fun DrawScope.drawPeacockCrown(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    secondary: Color
) {
    val fanAngles = listOf(-60f, -30f, 0f, 30f, 60f)
    val base = Offset(cx, cy + r * 0.44f)
    fanAngles.forEach { deg ->
        val rad = (deg - 90f) * (PI / 180.0)
        val tip = Offset(
            x = cx + (cos(rad) * r * 0.66f).toFloat(),
            y = cy + r * 0.22f + (sin(rad) * r * 0.68f).toFloat()
        )
        drawLine(accent, base, tip, strokeWidth = r * 0.08f, cap = StrokeCap.Round)
        drawCircle(secondary, radius = r * 0.13f, center = tip)
        drawCircle(accent, radius = r * 0.06f, center = tip)
    }
    // Crown base arc
    val crown = Path().apply {
        moveTo(cx - r * 0.36f, cy + r * 0.48f)
        lineTo(cx - r * 0.22f, cy + r * 0.22f)
        lineTo(cx, cy + r * 0.34f)
        lineTo(cx + r * 0.22f, cy + r * 0.22f)
        lineTo(cx + r * 0.36f, cy + r * 0.48f)
        close()
    }
    drawPath(crown, color = accent.copy(alpha = 0.28f))
    drawPath(crown, color = accent, style = Stroke(width = r * 0.10f, join = StrokeJoin.Round))
}

private fun DrawScope.drawChakraShield(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    secondary: Color
) {
    val shield = Path().apply {
        moveTo(cx, cy - r * 0.62f)
        lineTo(cx + r * 0.50f, cy - r * 0.38f)
        lineTo(cx + r * 0.42f, cy + r * 0.20f)
        lineTo(cx, cy + r * 0.64f)
        lineTo(cx - r * 0.42f, cy + r * 0.20f)
        lineTo(cx - r * 0.50f, cy - r * 0.38f)
        close()
    }
    drawPath(shield, color = accent.copy(alpha = 0.18f))
    drawPath(shield, color = accent, style = Stroke(width = r * 0.10f, join = StrokeJoin.Round))

    val wheelR = r * 0.30f
    drawCircle(secondary, radius = wheelR, center = Offset(cx, cy), style = Stroke(width = r * 0.08f))
    for (i in 0 until 8) {
        val rad = i * (PI / 4.0)
        val end = Offset(cx + (cos(rad) * wheelR).toFloat(), cy + (sin(rad) * wheelR).toFloat())
        drawLine(accent, Offset(cx, cy), end, strokeWidth = r * 0.06f, cap = StrokeCap.Round)
    }
    drawCircle(accent, radius = r * 0.08f, center = Offset(cx, cy))
}

private fun DrawScope.drawWoodenDie(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    secondary: Color
) {
    // Long traditional Pasha / Chausar stick die + face pips
    val topLeft = Offset(cx - r * 0.44f, cy - r * 0.44f)
    val boxSize = Size(r * 0.88f, r * 0.88f)
    drawRoundRect(
        color = accent.copy(alpha = 0.22f),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = CornerRadius(r * 0.20f, r * 0.20f)
    )
    drawRoundRect(
        color = accent,
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = CornerRadius(r * 0.20f, r * 0.20f),
        style = Stroke(width = r * 0.10f)
    )
    // Five carved pips
    val pipR = r * 0.08f
    drawCircle(secondary, radius = pipR, center = Offset(cx, cy))
    drawCircle(accent, radius = pipR, center = Offset(cx - r * 0.22f, cy - r * 0.22f))
    drawCircle(accent, radius = pipR, center = Offset(cx + r * 0.22f, cy - r * 0.22f))
    drawCircle(accent, radius = pipR, center = Offset(cx - r * 0.22f, cy + r * 0.22f))
    drawCircle(accent, radius = pipR, center = Offset(cx + r * 0.22f, cy + r * 0.22f))
}

private fun DrawScope.drawCowrieShell(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    secondary: Color
) {
    val shell = Path().apply {
        moveTo(cx, cy - r * 0.60f)
        cubicTo(cx + r * 0.56f, cy - r * 0.44f, cx + r * 0.56f, cy + r * 0.44f, cx, cy + r * 0.60f)
        cubicTo(cx - r * 0.56f, cy + r * 0.44f, cx - r * 0.56f, cy - r * 0.44f, cx, cy - r * 0.60f)
        close()
    }
    drawPath(shell, color = Color(0xFFF3E8D2).copy(alpha = 0.22f))
    drawPath(shell, color = accent, style = Stroke(width = r * 0.11f, join = StrokeJoin.Round))

    // Central cowrie mouth slit & teeth
    val slit = Path().apply {
        moveTo(cx, cy - r * 0.44f)
        quadraticTo(cx + r * 0.08f, cy, cx, cy + r * 0.44f)
    }
    drawPath(slit, color = secondary, style = Stroke(width = r * 0.09f, cap = StrokeCap.Round))
    for (step in listOf(-0.28f, -0.10f, 0.10f, 0.28f)) {
        drawLine(
            accent,
            Offset(cx - r * 0.16f, cy + r * step),
            Offset(cx + r * 0.16f, cy + r * step),
            strokeWidth = r * 0.06f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawTempleArch(
    cx: Float,
    cy: Float,
    r: Float,
    accent: Color,
    secondary: Color
) {
    val stroke = Stroke(width = r * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Stepped gopuram outline
    val arch = Path().apply {
        moveTo(cx - r * 0.50f, cy + r * 0.54f)
        lineTo(cx - r * 0.50f, cy + r * 0.12f)
        lineTo(cx - r * 0.36f, cy + r * 0.12f)
        lineTo(cx - r * 0.36f, cy - r * 0.14f)
        lineTo(cx - r * 0.22f, cy - r * 0.14f)
        lineTo(cx - r * 0.22f, cy - r * 0.36f)
        lineTo(cx, cy - r * 0.62f)
        lineTo(cx + r * 0.22f, cy - r * 0.36f)
        lineTo(cx + r * 0.22f, cy - r * 0.14f)
        lineTo(cx + r * 0.36f, cy - r * 0.14f)
        lineTo(cx + r * 0.36f, cy + r * 0.12f)
        lineTo(cx + r * 0.50f, cy + r * 0.12f)
        lineTo(cx + r * 0.50f, cy + r * 0.54f)
        close()
    }
    drawPath(arch, color = accent.copy(alpha = 0.20f))
    drawPath(arch, color = accent, style = stroke)
    // Inner doorway arch
    val doorway = Path().apply {
        moveTo(cx - r * 0.18f, cy + r * 0.54f)
        lineTo(cx - r * 0.18f, cy + r * 0.14f)
        quadraticTo(cx, cy - r * 0.04f, cx + r * 0.18f, cy + r * 0.14f)
        lineTo(cx + r * 0.18f, cy + r * 0.54f)
    }
    drawPath(doorway, color = secondary, style = stroke)
    // Kalash finial dot
    drawCircle(secondary, radius = r * 0.08f, center = Offset(cx, cy - r * 0.66f))
}
