package com.example.core.animation

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Motion styles tailored to individual DesiAata board game mechanics.
 * Pure visualization helpers — never compute legal moves or alter game rules.
 */
enum class PieceMotionType {
    SLIDE,
    ARC_JUMP,
    DROP_IN,
    FLYING,
    LADDER_CLIMB,
    SNAKE_SLIDE
}

object PieceMovementAnimator {

    /**
     * Computes the interpolated 2D board coordinate from [from] to [to] for normalized [progress] in [0f, 1f].
     */
    fun positionAt(
        from: Offset,
        to: Offset,
        progress: Float,
        motionType: PieceMotionType,
        motionScale: Float = 1f,
        waveAmplitude: Float = 0f
    ): Offset {
        val t = progress.coerceIn(0f, 1f)
        if (t >= 1f || motionType == PieceMotionType.DROP_IN) return to
        if (t <= 0f) return from

        val dx = to.x - from.x
        val dy = to.y - from.y
        val baseX = from.x + dx * t
        val baseY = from.y + dy * t

        return when (motionType) {
            PieceMotionType.SNAKE_SLIDE -> {
                val len = hypot(dx, dy).coerceAtLeast(1f)
                val nx = -dy / len
                val ny = dx / len
                val amp = waveAmplitude * motionScale
                val sway = (sin(t * PI * 2.0) * amp * sin(t * PI)).toFloat()
                Offset(baseX + nx * sway, baseY + ny * sway)
            }
            PieceMotionType.LADDER_CLIMB -> {
                // Slight rhythmic step feel mimicking climbing wooden rungs
                val stepped = (t + sin(t * PI * 6.0).toFloat() * 0.018f * motionScale).coerceIn(0f, 1f)
                Offset(from.x + dx * stepped, from.y + dy * stepped)
            }
            else -> Offset(baseX, baseY)
        }
    }

    /**
     * Computes vertical lift offset (in pixels) above the board plane to give crisp 3D elevation during motion.
     */
    fun airLiftAt(
        progress: Float,
        motionType: PieceMotionType,
        boardSpan: Float,
        motionScale: Float = 1f
    ): Float {
        if (motionScale <= 0f) return 0f
        val t = progress.coerceIn(0f, 1f)
        if (t >= 1f) return 0f
        val arc = sin(t * PI).toFloat()

        return when (motionType) {
            PieceMotionType.SLIDE -> arc * boardSpan * 0.032f * motionScale
            PieceMotionType.ARC_JUMP -> arc * boardSpan * 0.090f * motionScale
            PieceMotionType.FLYING -> arc * boardSpan * 0.135f * motionScale
            PieceMotionType.DROP_IN -> (1f - t) * (1f - t) * boardSpan * 0.078f * motionScale
            PieceMotionType.LADDER_CLIMB -> arc * boardSpan * 0.045f * motionScale
            PieceMotionType.SNAKE_SLIDE -> arc * boardSpan * 0.025f * motionScale
        }
    }

    /**
     * Computes subtle piece scale factor during movement or placement.
     */
    fun scaleAt(
        progress: Float,
        motionType: PieceMotionType,
        motionScale: Float = 1f
    ): Float {
        if (motionScale <= 0f) return 1f
        val t = progress.coerceIn(0f, 1f)
        if (t >= 1f) return 1f
        val arc = sin(t * PI).toFloat()

        return when (motionType) {
            PieceMotionType.DROP_IN -> {
                // Soft elastic pop on placement
                val base = 0.80f + 0.20f * t
                val settle = sin(t * PI).toFloat() * 0.08f * motionScale
                base + settle
            }
            PieceMotionType.ARC_JUMP -> 1f + arc * 0.15f * motionScale
            PieceMotionType.FLYING -> 1f + arc * 0.20f * motionScale
            PieceMotionType.SLIDE -> 1f + arc * 0.07f * motionScale
            PieceMotionType.LADDER_CLIMB -> 1f + arc * 0.10f * motionScale
            PieceMotionType.SNAKE_SLIDE -> 1f - arc * 0.06f * motionScale
        }
    }

    /**
     * Helper to interpolate a multi-square hop path (e.g., race tracks and Snakes & Ladders).
     * Walks smoothly along the ordered waypoint list [waypoints] using normalized [progress].
     */
    fun positionAlongPath(
        waypoints: List<Offset>,
        progress: Float,
        motionScale: Float = 1f,
        hopHeightPerStep: Float = 0f
    ): Pair<Offset, Float> {
        if (waypoints.isEmpty()) return Offset.Zero to 0f
        if (waypoints.size == 1) return waypoints.first() to 0f
        val t = progress.coerceIn(0f, 1f)
        if (t >= 1f) return waypoints.last() to 0f
        if (t <= 0f) return waypoints.first() to 0f

        val segmentCount = waypoints.size - 1
        val scaled = t * segmentCount
        val segIndex = scaled.toInt().coerceIn(0, segmentCount - 1)
        val rawLocalT = (scaled - segIndex).coerceIn(0f, 1f)
        // Smooth per-step easing so each tile hop lifts briskly and settles with weight
        val localT = rawLocalT * rawLocalT * (3f - 2f * rawLocalT)
        val a = waypoints[segIndex]
        val b = waypoints[segIndex + 1]
        val pos = Offset(a.x + (b.x - a.x) * localT, a.y + (b.y - a.y) * localT)
        val lift = sin(rawLocalT * PI).toFloat() * hopHeightPerStep * motionScale
        return pos to lift
    }

    /**
     * Subtle lift-linked scale pop during multi-step hops so moving tokens feel tactile & weighted.
     */
    fun hopScaleAt(
        waypoints: List<Offset>,
        progress: Float,
        motionScale: Float = 1f
    ): Float {
        if (motionScale <= 0f || waypoints.size < 2) return 1f
        val t = progress.coerceIn(0f, 1f)
        if (t >= 1f || t <= 0f) return 1f
        val segmentCount = waypoints.size - 1
        val scaled = t * segmentCount
        val rawLocalT = (scaled - scaled.toInt().coerceIn(0, segmentCount - 1)).coerceIn(0f, 1f)
        return 1f + sin(rawLocalT * PI).toFloat() * 0.11f * motionScale
    }

    /**
     * Slight sinusoidal phase helper useful for gentle breathing highlights on active/chain pieces.
     */
    fun pulseWave(phase01: Float): Float = (0.5f + 0.5f * cos(phase01 * 2f * PI.toFloat()))
}
