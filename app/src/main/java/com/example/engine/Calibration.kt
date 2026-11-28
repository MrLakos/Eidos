package com.example.engine

import kotlin.math.abs
import kotlin.math.sign

data class CalibratedControl(
    val x: Float = 0f,           // -1..1 processed tilt input
    val y: Float = 0f,           // -1..1 processed tilt input
    val rawOffsetX: Float = 0f,  // pre-deadzone offset for visual gauge
    val rawOffsetY: Float = 0f,
    val neutralX: Float = 0f,
    val neutralY: Float = 0.35f
)

/**
 * Handles neutral tilt calibration, dead zone suppression, exponential low-pass smoothing,
 * and sensitivity scaling so the ball never jitters from micro-tremor.
 */
class Calibration(
    initialNeutralX: Float = 0f,
    initialNeutralY: Float = 0.35f
) {
    var neutralX: Float = initialNeutralX
        private set
    var neutralY: Float = initialNeutralY
        private set

    private var filteredX: Float = 0f
    private var filteredY: Float = 0f

    private val deadZone: Float = 0.055f

    fun captureNeutral(raw: RawTiltSample) {
        neutralX = raw.x
        neutralY = raw.y
        filteredX = 0f
        filteredY = 0f
    }

    fun resetNeutral() {
        neutralX = 0f
        neutralY = 0.35f
        filteredX = 0f
        filteredY = 0f
    }

    fun resetFilter() {
        filteredX = 0f
        filteredY = 0f
    }

    fun process(
        raw: RawTiltSample,
        sensitivity: Float,
        smoothing: Float
    ): CalibratedControl {
        val deltaX = raw.x - neutralX
        val deltaY = raw.y - neutralY

        val dzX = applyDeadZone(deltaX, deadZone)
        val dzY = applyDeadZone(deltaY, deadZone)

        // Exponential smoothing (higher smoothing setting -> gentler filter -> lower alpha)
        // smoothing UI slider: 0.08 (snappy) .. 0.55 (silky smooth)
        val alpha = (1f - smoothing.coerceIn(0.08f, 0.55f)).coerceIn(0.12f, 0.92f) * 0.45f
        filteredX += (dzX - filteredX) * alpha
        filteredY += (dzY - filteredY) * alpha

        val scaledX = (filteredX * sensitivity).coerceIn(-1.25f, 1.25f)
        val scaledY = (filteredY * sensitivity).coerceIn(-1.25f, 1.25f)

        return CalibratedControl(
            x = scaledX,
            y = scaledY,
            rawOffsetX = deltaX.coerceIn(-1f, 1f),
            rawOffsetY = deltaY.coerceIn(-1f, 1f),
            neutralX = neutralX,
            neutralY = neutralY
        )
    }

    private fun applyDeadZone(value: Float, zone: Float): Float {
        val magnitude = abs(value)
        if (magnitude <= zone) return 0f
        val rescaled = (magnitude - zone) / (1f - zone)
        return sign(value) * rescaled
    }
}
