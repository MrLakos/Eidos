package com.example.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.sqrt

data class RawTiltSample(
    val x: Float = 0f,         // -1..1 (negative = tilt left, positive = tilt right)
    val y: Float = 0f,         // -1..1 (negative = tilt forward/up, positive = tilt back/down)
    val angleXDeg: Float = 0f,
    val angleYDeg: Float = 0f,
    val hasReceivedData: Boolean = false
)

/**
 * Hardware motion sensor controller using Android SensorManager.
 * Prefers TYPE_GRAVITY for clean tilt isolation, falling back to TYPE_ACCELEROMETER.
 * Remaps axes cleanly across screen rotations and stops automatically in background.
 */
class SensorController(private val context: Context) : SensorEventListener {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val motionSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isSensorAvailable: Boolean = motionSensor != null

    val sensorName: String = motionSensor?.name ?: "Нет датчика движения"

    private var isListening = false

    // Internal gravity low-pass for accelerometer fallback
    private var gravX = 0f
    private var gravY = 0f
    private var gravZ = SensorManager.GRAVITY_EARTH
    private var initialized = false

    private val _rawTilt = MutableStateFlow(RawTiltSample())
    val rawTilt: StateFlow<RawTiltSample> = _rawTilt.asStateFlow()

    fun start() {
        if (isListening || motionSensor == null || sensorManager == null) return
        initialized = false
        val registered = sensorManager.registerListener(
            this,
            motionSensor,
            SensorManager.SENSOR_DELAY_GAME
        )
        isListening = registered
    }

    fun stop() {
        if (!isListening || sensorManager == null) return
        sensorManager.unregisterListener(this)
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        val rawX = event.values[0]
        val rawY = event.values[1]
        val rawZ = event.values[2]

        val gx: Float
        val gy: Float
        val gz: Float

        if (event.sensor.type == Sensor.TYPE_GRAVITY) {
            gx = rawX
            gy = rawY
            gz = rawZ
        } else {
            if (!initialized) {
                gravX = rawX
                gravY = rawY
                gravZ = rawZ
                initialized = true
            } else {
                val alpha = 0.8f
                gravX = alpha * gravX + (1f - alpha) * rawX
                gravY = alpha * gravY + (1f - alpha) * rawY
                gravZ = alpha * gravZ + (1f - alpha) * rawZ
            }
            gx = gravX
            gy = gravY
            gz = gravZ
        }

        // Remap for current display rotation so left/right/forward/back remain intuitive
        val rotation = getDisplayRotation()
        val (rx, ry) = when (rotation) {
            Surface.ROTATION_90 -> -gy to gx
            Surface.ROTATION_180 -> -gx to -gy
            Surface.ROTATION_270 -> gy to -gx
            else -> gx to gy
        }

        // In portrait: tilting phone RIGHT gives negative sensor X -> invert so positive X moves ball right.
        // Tilting top edge AWAY (forward/up) decreases sensor Y -> positive Y moves ball down toward user.
        val screenX = -rx
        val screenY = ry

        val normFactor = SensorManager.GRAVITY_EARTH * 0.58f // ~35 degrees = full normalized tilt 1.0
        val normX = (screenX / normFactor).coerceIn(-1.5f, 1.5f)
        val normY = (screenY / normFactor).coerceIn(-1.5f, 1.5f)

        val denomX = sqrt((ry * ry + gz * gz).toDouble()).coerceAtLeast(0.01)
        val denomY = sqrt((rx * rx + gz * gz).toDouble()).coerceAtLeast(0.01)
        val angleXDeg = Math.toDegrees(atan2(screenX.toDouble(), denomX)).toFloat()
        val angleYDeg = Math.toDegrees(atan2(screenY.toDouble(), denomY)).toFloat()

        _rawTilt.value = RawTiltSample(
            x = normX,
            y = normY,
            angleXDeg = angleXDeg,
            angleYDeg = angleYDeg,
            hasReceivedData = true
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op: handled smoothly via Calibration filter & dead zone
    }

    @Suppress("DEPRECATION")
    private fun getDisplayRotation(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.rotation ?: Surface.ROTATION_0
            } else {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
            }
        } catch (_: Throwable) {
            Surface.ROTATION_0
        }
    }
}
