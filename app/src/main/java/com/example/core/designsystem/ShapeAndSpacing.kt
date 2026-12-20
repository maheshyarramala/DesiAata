package com.example.core.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val DesiAataShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Immutable
data class DesiSpacing(
    val none: Dp = 0.dp,
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp
)

@Immutable
data class DesiElevation(
    val none: Dp = 0.dp,
    val level1: Dp = 1.dp,
    val level2: Dp = 3.dp,
    val level3: Dp = 6.dp
)

@Immutable
data class DesiTouchTargets(
    val minimum: Dp = 48.dp,
    val primaryButtonHeight: Dp = 52.dp,
    val secondaryButtonHeight: Dp = 48.dp,
    val chipMinHeight: Dp = 40.dp
)

@Immutable
data class DesiMotionTokens(
    val quickDurationMs: Int = 160,
    val standardDurationMs: Int = 260,
    val emphasisDurationMs: Int = 360,
    val diceRollDurationMs: Int = 480,
    val turnTransitionMs: Int = 220,
    val screenTransitionMs: Int = 240,
    val celebrationDurationMs: Int = 650
) {
    fun <T> standardSpring(animationsEnabled: Boolean = true) =
        if (animationsEnabled) {
            spring<T>(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        } else {
            tween<T>(durationMillis = 0)
        }

    fun <T> crispTween(durationMs: Int = standardDurationMs, animationsEnabled: Boolean = true) =
        tween<T>(durationMillis = if (animationsEnabled) durationMs else 0)
}

val LocalDesiSpacing = staticCompositionLocalOf { DesiSpacing() }
val LocalDesiElevation = staticCompositionLocalOf { DesiElevation() }
val LocalDesiTouchTargets = staticCompositionLocalOf { DesiTouchTargets() }
val LocalDesiMotion = staticCompositionLocalOf { DesiMotionTokens() }
