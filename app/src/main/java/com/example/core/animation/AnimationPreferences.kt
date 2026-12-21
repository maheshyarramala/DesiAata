package com.example.core.animation

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf

enum class AnimationIntensity(val displayName: String, val durationFactor: Float) {
    STANDARD("Standard", 1.0f),
    REDUCED("Reduced", 0.55f);

    companion object {
        fun fromName(name: String?): AnimationIntensity =
            entries.firstOrNull { it.name == name } ?: STANDARD
    }
}

@Immutable
data class AnimationPreferences(
    val enabled: Boolean = true,
    val intensity: AnimationIntensity = AnimationIntensity.STANDARD,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    val isReduced: Boolean
        get() = enabled && intensity == AnimationIntensity.REDUCED

    val shouldAnimateParticles: Boolean
        get() = enabled && intensity == AnimationIntensity.STANDARD

    val shouldUseSpringBounce: Boolean
        get() = enabled && intensity == AnimationIntensity.STANDARD

    /**
     * Scales a base duration (in milliseconds) according to the active preferences.
     * Returns 0 when animations are disabled so state changes snap immediately.
     */
    fun durationMs(baseMs: Int): Int {
        if (!enabled || baseMs <= 0) return 0
        return (baseMs * intensity.durationFactor).toInt().coerceAtLeast(1)
    }

    /**
     * Scales lift/offset amplitudes so reduced motion remains calm and readable.
     */
    fun motionScale(): Float = when {
        !enabled -> 0f
        intensity == AnimationIntensity.REDUCED -> 0.4f
        else -> 1f
    }
}

val LocalAnimationPreferences = compositionLocalOf { AnimationPreferences() }
