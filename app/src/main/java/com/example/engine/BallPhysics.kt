package com.example.engine

import com.example.model.BallState
import com.example.model.TrailPoint
import kotlin.math.hypot
import kotlin.math.min

/**
 * 2D ball physics in normalized field coordinates [-1..1] on both axes.
 * Handles tilt acceleration, manual touch steering through the same inertia/damping model,
 * speed clamping, soft boundary collisions, luminous trail history, and motor stability tracking.
 */
class BallPhysics {

    private var x = 0f
    private var y = 0f
    private var vx = 0f
    private var vy = 0f
    private var boundaryHitIntensity = 0f
    private val trail = ArrayDeque<TrailPoint>(MAX_TRAIL_POINTS)

    // Motor accuracy accumulators for the active task (kept strictly separate from learning accuracy)
    private var sampleCount = 0
    private var stabilityAccumulator = 0f
    private var boundaryHitsInTask = 0

    val ballRadiusNorm: Float = 0.055f

    fun resetToCenter(clearTrail: Boolean = true) {
        x = 0f
        y = 0f
        vx = 0f
        vy = 0f
        boundaryHitIntensity = 0f
        if (clearTrail) trail.clear()
    }

    fun resetTaskMotorMetrics() {
        sampleCount = 0
        stabilityAccumulator = 0f
        boundaryHitsInTask = 0
    }

    /**
     * Advances physics using sensor control vector OR manual target position.
     *
     * @param dtSec frame delta time in seconds
     * @param controlX normalized tilt acceleration X (-1.25..1.25)
     * @param controlY normalized tilt acceleration Y (-1.25..1.25)
     * @param manualTarget optional (normX, normY) when user drags in manual mode
     * @param speedScale adaptive speed multiplier
     * @param maxTrailLength trail length (shorter in reduced animation mode)
     */
    fun step(
        dtSec: Float,
        controlX: Float,
        controlY: Float,
        manualTarget: Pair<Float, Float>?,
        speedScale: Float,
        maxTrailLength: Int
    ): BallState {
        val dt = dtSec.coerceIn(0.001f, 0.05f)

        val ax: Float
        val ay: Float
        val damping: Float

        if (manualTarget != null) {
            // Smooth spring steering toward finger so manual mode shares physical feel & inertia
            val dx = manualTarget.first - x
            val dy = manualTarget.second - y
            val stiffness = 24f * speedScale
            ax = dx * stiffness
            ay = dy * stiffness
            damping = 7.5f
        } else {
            val accelGain = 4.6f * speedScale
            ax = controlX * accelGain
            ay = controlY * accelGain
            damping = 3.15f
        }

        // Semi-implicit Euler integration with exponential viscous damping
        vx += ax * dt
        vy += ay * dt

        val dampFactor = (1f - damping * dt).coerceIn(0.4f, 1f)
        vx *= dampFactor
        vy *= dampFactor

        // Clamp max speed for readable, predictable control
        val maxSpeed = 1.85f * speedScale
        val speed = hypot(vx.toDouble(), vy.toDouble()).toFloat()
        if (speed > maxSpeed && speed > 0.0001f) {
            val ratio = maxSpeed / speed
            vx *= ratio
            vy *= ratio
        }

        x += vx * dt
        y += vy * dt

        // Soft arena boundary collision (normalized box [-bound, bound])
        val bound = 1f - ballRadiusNorm - 0.02f
        var hit = false
        var hitStrength = 0f

        if (x < -bound) {
            x = -bound
            hitStrength = maxOf(hitStrength, (-vx / maxSpeed).coerceIn(0.15f, 1f))
            vx = -vx * 0.38f
            hit = true
        } else if (x > bound) {
            x = bound
            hitStrength = maxOf(hitStrength, (vx / maxSpeed).coerceIn(0.15f, 1f))
            vx = -vx * 0.38f
            hit = true
        }

        if (y < -bound) {
            y = -bound
            hitStrength = maxOf(hitStrength, (-vy / maxSpeed).coerceIn(0.15f, 1f))
            vy = -vy * 0.38f
            hit = true
        } else if (y > bound) {
            y = bound
            hitStrength = maxOf(hitStrength, (vy / maxSpeed).coerceIn(0.15f, 1f))
            vy = -vy * 0.38f
            hit = true
        }

        if (hit && hitStrength > 0.2f) {
            boundaryHitIntensity = maxOf(boundaryHitIntensity, hitStrength)
            boundaryHitsInTask++
        } else {
            boundaryHitIntensity = (boundaryHitIntensity - dt * 2.4f).coerceAtLeast(0f)
        }

        val finalSpeedNorm = (hypot(vx.toDouble(), vy.toDouble()).toFloat() / maxSpeed).coerceIn(0f, 1f)

        // Update trail
        if (maxTrailLength <= 0) {
            trail.clear()
        } else {
            if (trail.isEmpty() ||
                hypot((trail.last().normX - x).toDouble(), (trail.last().normY - y).toDouble()) > 0.012
            ) {
                trail.addLast(TrailPoint(x, y, finalSpeedNorm))
            }
            while (trail.size > maxTrailLength) {
                trail.removeFirst()
            }
        }

        return BallState(
            normX = x,
            normY = y,
            vx = vx,
            vy = vy,
            speedNorm = finalSpeedNorm,
            boundaryHitIntensity = boundaryHitIntensity,
            trail = trail.toList()
        )
    }

    /**
     * Records a motor precision sample relative to the active target (or nearest target).
     * Combines proximity steadiness and low wobble when holding inside a target.
     */
    fun recordMotorSample(
        distanceToBestTarget: Float,
        targetRadius: Float,
        isHoldingInside: Boolean
    ) {
        sampleCount++
        val score = if (isHoldingInside) {
            val centered = 1f - (distanceToBestTarget / targetRadius.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
            val calm = 1f - min(1f, hypot(vx.toDouble(), vy.toDouble()).toFloat() / 0.8f)
            (0.55f + 0.25f * centered + 0.20f * calm).coerceIn(0f, 1f)
        } else {
            // Smooth controlled approach rather than wild oscillation
            val controlledSpeed = 1f - (hypot(vx.toDouble(), vy.toDouble()).toFloat() / 2.2f).coerceIn(0f, 0.65f)
            (0.45f + 0.35f * controlledSpeed).coerceIn(0f, 0.9f)
        }
        stabilityAccumulator += score
    }

    fun computeTaskMotorAccuracyPercent(): Int {
        if (sampleCount == 0) return 80
        val base = (stabilityAccumulator / sampleCount) * 100f
        val boundaryPenalty = (boundaryHitsInTask * 2.5f).coerceAtMost(18f)
        return (base - boundaryPenalty).toInt().coerceIn(25, 100)
    }

    companion object {
        private const val MAX_TRAIL_POINTS = 18
    }
}
