package com.example.core.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.CancellationException

/**
 * Reusable lifecycle-safe animation controller for board transitions.
 * Cancels obsolete animations automatically when [triggerKey] changes (rapid moves, undo, restart)
 * and snaps immediately to completion when animations are disabled.
 */
class GameAnimationController(
    val progress: Animatable<Float, AnimationVector1D> = Animatable(1f)
) {
    val value: Float
        get() = progress.value

    val isRunning: Boolean
        get() = progress.isRunning

    suspend fun play(
        baseDurationMs: Int,
        preferences: AnimationPreferences,
        easing: Easing = FastOutSlowInEasing
    ) {
        val scaledDuration = preferences.durationMs(baseDurationMs)
        if (scaledDuration <= 0) {
            progress.snapTo(1f)
            return
        }
        try {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = scaledDuration, easing = easing)
            )
        } catch (cancel: CancellationException) {
            throw cancel
        }
    }

    suspend fun snapComplete() {
        progress.snapTo(1f)
    }
}

@Composable
fun rememberGameAnimationController(
    triggerKey: Any?,
    shouldAnimate: Boolean,
    baseDurationMs: Int = 280,
    easing: Easing = FastOutSlowInEasing
): GameAnimationController {
    val prefs = LocalAnimationPreferences.current
    val controller = remember { GameAnimationController() }

    LaunchedEffect(triggerKey, shouldAnimate, prefs.enabled, prefs.intensity) {
        if (!shouldAnimate || triggerKey == null) {
            controller.snapComplete()
            return@LaunchedEffect
        }
        controller.play(
            baseDurationMs = baseDurationMs,
            preferences = prefs,
            easing = easing
        )
    }
    return controller
}
