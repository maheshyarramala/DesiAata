package com.example.core.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
data class CowrieShellVisualState(
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val translationY: Float = 0f,
    val rotationZ: Float = 0f
)

/**
 * Staggered cowrie-shell scatter & settling animation using pure 2D transforms.
 * Never fabricates cowrie results — only animates the authoritative shell orientations.
 */
@Composable
fun rememberCowrieRollAnimators(
    rollKey: Any?,
    shellCount: Int,
    hasRollValue: Boolean
): List<CowrieShellVisualState> {
    val prefs = LocalAnimationPreferences.current
    val safeCount = shellCount.coerceIn(1, 8)
    val progressList = remember(safeCount) { List(safeCount) { Animatable(1f) } }

    LaunchedEffect(rollKey, hasRollValue, safeCount, prefs.enabled, prefs.intensity) {
        if (!hasRollValue || !prefs.enabled) {
            progressList.forEach { it.snapTo(1f) }
            return@LaunchedEffect
        }
        progressList.forEachIndexed { index, anim ->
            launch {
                anim.snapTo(0f)
                if (!prefs.isReduced) {
                    delay(index * 24L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.62f,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                } else {
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(prefs.durationMs(180), easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    return progressList.mapIndexed { idx, anim ->
        val t = anim.value.coerceIn(0f, 1.15f)
        val inv = (1f - t.coerceAtMost(1f))
        if (!prefs.enabled || t == 1f) {
            CowrieShellVisualState()
        } else if (prefs.isReduced) {
            CowrieShellVisualState(
                scaleX = 0.88f + 0.12f * t.coerceAtMost(1f),
                scaleY = 0.88f + 0.12f * t.coerceAtMost(1f)
            )
        } else {
            val tiltDir = if (idx % 2 == 0) -1f else 1f
            // Crisp horizontal squeeze simulates shell tumbling onto wooden tray without expensive rotationX warp
            val flipScale = (0.35f + 0.65f * t.coerceAtMost(1f)).coerceAtLeast(0.35f)
            CowrieShellVisualState(
                scaleX = flipScale,
                scaleY = 0.86f + 0.14f * t.coerceAtMost(1f),
                translationY = -inv * (14f + (idx % 3) * 4f),
                rotationZ = tiltDir * inv * 16f
            )
        }
    }
}
