package com.example.core.animation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Restrained, premium capture & milestone feedback drawn directly on Canvas (zero allocations).
 */
object CaptureAnimation {

    private val CaptureRed = Color(0xFFFF5A52)
    private val AntiqueGold = Color(0xFFF3CC76)

    /**
     * Renders a shrinking, fading ghost of the captured piece alongside a crisp expanding impact ring.
     */
    fun DrawScope.drawCaptureGhostAndImpact(
        center: Offset,
        baseRadius: Float,
        progress: Float,
        pieceColor: Color,
        preferences: AnimationPreferences
    ) {
        if (progress >= 1f) return
        val t = progress.coerceIn(0f, 1f)
        val fade = (1f - t).coerceIn(0f, 1f)

        if (!preferences.enabled) return

        // Shrinking ghost piece fading away cleanly
        val ghostRadius = baseRadius * (1f - t * 0.58f)
        if (ghostRadius > 1f && fade > 0.02f) {
            drawCircle(
                color = pieceColor.copy(alpha = fade * 0.72f),
                radius = ghostRadius,
                center = Offset(center.x, center.y - t * baseRadius * 0.35f * preferences.motionScale())
            )
            drawCircle(
                color = Color.White.copy(alpha = fade * 0.45f),
                radius = ghostRadius * 0.85f,
                center = Offset(center.x, center.y - t * baseRadius * 0.35f * preferences.motionScale()),
                style = Stroke(width = maxOf(1.dp.toPx(), baseRadius * 0.10f * fade))
            )
        }

        // Crisp expanding primary impact ring + trailing softer antique-gold ripple
        val scale = preferences.motionScale().coerceAtLeast(0.4f)
        drawCircle(
            color = CaptureRed.copy(alpha = fade * 0.80f),
            radius = baseRadius * (0.95f + t * 1.12f * scale),
            center = center,
            style = Stroke(width = maxOf(1.3.dp.toPx(), baseRadius * 0.17f * fade))
        )
        if (t > 0.14f) {
            val t2 = ((t - 0.14f) / 0.86f).coerceIn(0f, 1f)
            val fade2 = (1f - t2).coerceIn(0f, 1f)
            drawCircle(
                color = AntiqueGold.copy(alpha = fade2 * 0.55f),
                radius = baseRadius * (0.85f + t2 * 1.42f * scale),
                center = center,
                style = Stroke(width = maxOf(1.dp.toPx(), baseRadius * 0.10f * fade2))
            )
        }

        // Subtle gold impact sparks (only in Standard intensity)
        if (preferences.shouldAnimateParticles && t < 0.85f) {
            val sparkFade = (1f - t / 0.85f).coerceIn(0f, 1f)
            val sparkCount = 6
            val sparkDist = baseRadius * (0.7f + t * 1.25f)
            for (i in 0 until sparkCount) {
                val angle = (2.0 * PI * i) / sparkCount + 0.25
                val sx = center.x + (cos(angle) * sparkDist).toFloat()
                val sy = center.y + (sin(angle) * sparkDist).toFloat()
                drawCircle(
                    color = AntiqueGold.copy(alpha = sparkFade * 0.75f),
                    radius = maxOf(1.5.dp.toPx(), baseRadius * 0.10f * sparkFade),
                    center = Offset(sx, sy)
                )
            }
        }
    }

    /**
     * Soft golden ring burst when a token enters a safe square or completes its journey home.
     */
    fun DrawScope.drawMilestonePulse(
        center: Offset,
        baseRadius: Float,
        progress: Float,
        color: Color = AntiqueGold,
        isHomeArrival: Boolean = false,
        preferences: AnimationPreferences
    ) {
        if (!preferences.enabled || progress < 0.45f || progress >= 1f) return
        val t = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
        val fade = (1f - t).coerceIn(0f, 1f)
        val expansion = if (isHomeArrival) 1.55f else 1.15f
        drawCircle(
            color = color.copy(alpha = fade * (if (isHomeArrival) 0.85f else 0.62f)),
            radius = baseRadius * (0.9f + t * expansion * preferences.motionScale().coerceAtLeast(0.45f)),
            center = center,
            style = Stroke(width = maxOf(1.2.dp.toPx(), baseRadius * (if (isHomeArrival) 0.18f else 0.12f) * fade))
        )
        if (isHomeArrival && preferences.shouldAnimateParticles) {
            val dotCount = 8
            val dist = baseRadius * (0.85f + t * 1.5f)
            for (i in 0 until dotCount) {
                val a = (2.0 * PI * i) / dotCount
                drawCircle(
                    color = AntiqueGold.copy(alpha = fade * 0.82f),
                    radius = maxOf(1.4.dp.toPx(), baseRadius * 0.095f * fade),
                    center = Offset(center.x + (cos(a) * dist).toFloat(), center.y + (sin(a) * dist).toFloat())
                )
            }
            // Delicate 4-point antique-gold star glint along cardinal axes
            val rayInner = baseRadius * (0.45f + t * 0.45f)
            val rayOuter = baseRadius * (1.05f + t * 1.05f)
            val rayStroke = maxOf(1.2.dp.toPx(), baseRadius * 0.09f * fade)
            for (i in 0 until 4) {
                val a = (PI * 0.5) * i + 0.35
                val cx = cos(a).toFloat()
                val sy = sin(a).toFloat()
                drawLine(
                    color = Color(0xFFFFF4D2).copy(alpha = fade * 0.78f),
                    start = Offset(center.x + cx * rayInner, center.y + sy * rayInner),
                    end = Offset(center.x + cx * rayOuter, center.y + sy * rayOuter),
                    strokeWidth = rayStroke
                )
            }
        }
    }
}
