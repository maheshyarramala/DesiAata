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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Immutable
data class DiceRollVisualState(
    val scale: Float = 1f,
    val translationY: Float = 0f,
    val rotationZ: Float = 0f
)

/**
 * Drives a crisp, zero-lag 2D tumble, bounce, and settle animation for dice outcomes.
 * Strictly visualizes the authoritative engine outcome — never generates random values.
 */
@Composable
fun rememberDiceRollAnimator(
    rollKey: Any?,
    hasRollValue: Boolean
): DiceRollVisualState {
    val prefs = LocalAnimationPreferences.current
    val scale = remember { Animatable(1f) }
    val offsetY = remember { Animatable(0f) }
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(rollKey, hasRollValue, prefs.enabled, prefs.intensity) {
        if (!hasRollValue || !prefs.enabled) {
            scale.snapTo(1f)
            offsetY.snapTo(0f)
            rotation.snapTo(0f)
            return@LaunchedEffect
        }

        if (prefs.isReduced) {
            scale.snapTo(0.92f)
            offsetY.snapTo(0f)
            rotation.snapTo(0f)
            scale.animateTo(1f, tween(prefs.durationMs(200), easing = FastOutSlowInEasing))
            return@LaunchedEffect
        }

        coroutineScope {
            launch {
                scale.snapTo(0.76f)
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                offsetY.snapTo(-16f)
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                rotation.snapTo(-18f)
                rotation.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.58f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }

    return DiceRollVisualState(
        scale = scale.value,
        translationY = offsetY.value,
        rotationZ = rotation.value
    )
}
