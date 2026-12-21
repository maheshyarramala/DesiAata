package com.example.core.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class GoldParticleSpec(
    val xFraction: Float,
    val yStartFraction: Float,
    val radiusDp: Float,
    val driftAmplitude: Float,
    val phaseOffset: Float,
    val fallSpeed: Float,
    val isIvory: Boolean
)

/**
 * Restrained antique-gold celebration shimmer rendered inside victory dialogs/banners.
 * Runs a single finite sweep (no infinite battery drain) and disables motion cleanly when requested.
 */
@Composable
fun VictoryGoldShimmerOverlay(
    triggerKey: Any?,
    modifier: Modifier = Modifier
) {
    val prefs = LocalAnimationPreferences.current
    if (!prefs.shouldAnimateParticles) return

    val particles = remember {
        listOf(
            GoldParticleSpec(0.10f, 0.22f, 3.0f, 10f, 0.0f, 0.42f, false),
            GoldParticleSpec(0.20f, 0.14f, 2.5f, 14f, 0.8f, 0.55f, true),
            GoldParticleSpec(0.32f, 0.26f, 3.5f, 9f, 1.5f, 0.38f, false),
            GoldParticleSpec(0.45f, 0.10f, 2.2f, 12f, 2.1f, 0.50f, false),
            GoldParticleSpec(0.58f, 0.18f, 3.2f, 11f, 2.9f, 0.46f, true),
            GoldParticleSpec(0.70f, 0.12f, 2.6f, 13f, 3.5f, 0.52f, false),
            GoldParticleSpec(0.82f, 0.24f, 3.0f, 8f, 4.2f, 0.40f, true),
            GoldParticleSpec(0.92f, 0.16f, 2.4f, 10f, 5.0f, 0.48f, false),
            GoldParticleSpec(0.16f, 0.40f, 2.0f, 9f, 1.2f, 0.32f, false),
            GoldParticleSpec(0.38f, 0.36f, 2.2f, 11f, 2.4f, 0.35f, true),
            GoldParticleSpec(0.64f, 0.38f, 2.0f, 10f, 3.8f, 0.33f, false),
            GoldParticleSpec(0.86f, 0.42f, 2.4f, 8f, 4.7f, 0.36f, false)
        )
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing)
        )
    }

    val gold = Color(0xFFF3CC76)
    val ivory = Color(0xFFFFF5DF)

    Canvas(modifier = modifier) {
        val t = progress.value
        val fade = when {
            t < 0.15f -> t / 0.15f
            t > 0.72f -> ((1f - t) / 0.28f).coerceIn(0f, 1f)
            else -> 1f
        }
        if (fade <= 0.01f) return@Canvas

        particles.forEach { p ->
            val x = size.width * p.xFraction + (sin(t * PI * 2.0 + p.phaseOffset) * p.driftAmplitude).toFloat()
            val y = size.height * (p.yStartFraction + t * p.fallSpeed)
            val shimmer = (0.55f + 0.45f * cos(t * PI * 3.0 + p.phaseOffset)).toFloat()
            drawCircle(
                color = (if (p.isIvory) ivory else gold).copy(alpha = fade * shimmer * 0.72f),
                radius = p.radiusDp.dp.toPx() * (0.8f + 0.25f * shimmer),
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Computes a smooth entrance scale and alpha for victory / result banners.
 */
@Composable
fun rememberVictoryEntranceProgress(triggerKey: Any?): Float {
    val prefs = LocalAnimationPreferences.current
    val anim = remember { Animatable(if (prefs.enabled) 0f else 1f) }
    LaunchedEffect(triggerKey, prefs.enabled, prefs.intensity) {
        if (!prefs.enabled) {
            anim.snapTo(1f)
        } else {
            anim.snapTo(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = prefs.durationMs(340),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
    return anim.value
}
