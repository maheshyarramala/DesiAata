package com.example.core.animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.PI
import kotlin.math.sin

/**
 * Smooth vertical counter/score transition respecting [LocalAnimationPreferences].
 * Snaps immediately when animations are disabled.
 */
@Composable
fun AnimatedCounterText(
    valueText: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val prefs = LocalAnimationPreferences.current
    if (!prefs.enabled) {
        Text(
            text = valueText,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier
        )
        return
    }

    val duration = prefs.durationMs(220)
    val transitionSpec: ContentTransform = if (prefs.isReduced) {
        fadeIn(tween(duration, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(tween(duration / 2, easing = FastOutSlowInEasing))
    } else {
        (slideInVertically(tween(duration, easing = FastOutSlowInEasing)) { it / 2 } +
            fadeIn(tween(duration, easing = FastOutSlowInEasing))) togetherWith
            (slideOutVertically(tween(duration / 2, easing = FastOutSlowInEasing)) { -it / 2 } +
                fadeOut(tween(duration / 2, easing = FastOutSlowInEasing)))
    }

    AnimatedContent(
        targetState = valueText,
        transitionSpec = { transitionSpec },
        label = "counter_transition",
        modifier = modifier
    ) { target ->
        Text(
            text = target,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow
        )
    }
}

/**
 * Brief restrained horizontal shake triggered whenever [triggerKey] becomes non-null (e.g., invalid move).
 */
fun Modifier.invalidMoveShake(triggerKey: Any?): Modifier = composed {
    val prefs = LocalAnimationPreferences.current
    val shakeAnim = remember { Animatable(0f) }

    LaunchedEffect(triggerKey, prefs.enabled, prefs.intensity) {
        if (triggerKey != null && prefs.enabled && !prefs.isReduced) {
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = prefs.durationMs(260), easing = FastOutSlowInEasing)
            )
            shakeAnim.snapTo(0f)
        } else {
            shakeAnim.snapTo(0f)
        }
    }

    graphicsLayer {
        val p = shakeAnim.value
        translationX = if (p in 0.001f..0.999f) {
            (sin(p * PI * 4.0) * (1f - p) * 14f).toFloat()
        } else 0f
    }
}

/**
 * Gentle scale pop when an active player turn switches. Zero ongoing CPU/GPU cost after settling.
 */
fun Modifier.turnSwitchPulse(turnKey: Any?): Modifier = composed {
    val prefs = LocalAnimationPreferences.current
    val pulse = remember { Animatable(1f) }

    LaunchedEffect(turnKey, prefs.enabled, prefs.intensity) {
        if (!prefs.enabled || turnKey == null) {
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        val amp = if (prefs.isReduced) 0.985f else 0.965f
        pulse.snapTo(amp)
        pulse.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = prefs.durationMs(260),
                easing = FastOutSlowInEasing
            )
        )
    }

    graphicsLayer {
        scaleX = pulse.value
        scaleY = pulse.value
    }
}

/**
 * One-shot subtle tabletop settle when entering a game screen (zero ongoing cost after settling).
 */
fun Modifier.boardEntranceSettle(): Modifier = composed {
    val prefs = LocalAnimationPreferences.current
    val settle = remember { Animatable(if (prefs.enabled) 0f else 1f) }

    LaunchedEffect(prefs.enabled, prefs.intensity) {
        if (!prefs.enabled) {
            settle.snapTo(1f)
            return@LaunchedEffect
        }
        settle.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = prefs.durationMs(340),
                easing = FastOutSlowInEasing
            )
        )
    }

    graphicsLayer {
        val t = settle.value
        val startScale = if (prefs.isReduced) 0.985f else 0.955f
        val s = startScale + (1f - startScale) * t
        scaleX = s
        scaleY = s
        alpha = (0.35f + 0.65f * t).coerceIn(0f, 1f)
    }
}

/**
 * Subtle spring press scale tied to an existing [interactionSource] so control buttons feel tactile.
 */
fun Modifier.tactilePressScale(interactionSource: InteractionSource): Modifier = composed {
    val prefs = LocalAnimationPreferences.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && prefs.enabled) {
            if (prefs.isReduced) 0.98f else 0.95f
        } else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "tactile_press_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Breathing phase in [0f, 1f] that runs ONLY while [active] is true (zero idle CPU/battery cost).
 */
@Composable
fun rememberActivePulsePhase(active: Boolean, durationMs: Int = 1200): Float {
    val prefs = LocalAnimationPreferences.current
    if (!active || !prefs.enabled || prefs.isReduced) return 0f
    val transition = rememberInfiniteTransition(label = "selected_pulse_transition")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "selected_pulse_phase"
    )
    return phase
}

