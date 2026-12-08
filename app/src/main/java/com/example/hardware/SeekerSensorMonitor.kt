package com.example.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

/**
 * Monitors Seeker & Android IMU + environmental sensors:
 * - TYPE_ACCELEROMETER: Shake-to-Cancel when vector magnitude exceeds 24.0 m/s^2
 * - TYPE_GRAVITY + TYPE_PROXIMITY: Flip-to-Mute privacy shield when face down
 * - TYPE_LIGHT: High-contrast outdoor sunlight theme when lux > 25,000
 */
class SeekerSensorMonitor(
    context: Context,
    private val onShakeDetected: () -> Unit,
    private val onFlipMuteChanged: (Boolean) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _sunlightHighContrast = MutableStateFlow(false)
    val sunlightHighContrast: StateFlow<Boolean> = _sunlightHighContrast.asStateFlow()

    private val _isPrivacyFlipped = MutableStateFlow(false)
    val isPrivacyFlipped: StateFlow<Boolean> = _isPrivacyFlipped.asStateFlow()

    private val _lastAccelMagnitude = MutableStateFlow(9.8f)
    val lastAccelMagnitude: StateFlow<Float> = _lastAccelMagnitude.asStateFlow()

    var shakeWindowActive: Boolean = false
    private var lastShakeTimestamp: Long = 0L
    private var gravityZ: Float = 9.8f
    private var isProximityNear: Boolean = false

    fun start() {
        accelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gravitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        proximitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        lightSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val magnitude = sqrt(ax * ax + ay * ay + az * az)
                _lastAccelMagnitude.value = magnitude

                val now = System.currentTimeMillis()
                if (shakeWindowActive && magnitude > 24.0f && (now - lastShakeTimestamp > 1_200L)) {
                    lastShakeTimestamp = now
                    onShakeDetected()
                }
            }

            Sensor.TYPE_GRAVITY -> {
                gravityZ = event.values[2]
                evaluateFlipState()
            }

            Sensor.TYPE_PROXIMITY -> {
                val maxRange = proximitySensor?.maximumRange ?: 5f
                isProximityNear = event.values[0] < (maxRange * 0.5f)
                evaluateFlipState()
            }

            Sensor.TYPE_LIGHT -> {
                val lux = event.values[0]
                _sunlightHighContrast.value = lux > 25_000f
            }
        }
    }

    private fun evaluateFlipState() {
        val faceDown = gravityZ < -8.0f && isProximityNear
        if (_isPrivacyFlipped.value != faceDown) {
            _isPrivacyFlipped.value = faceDown
            onFlipMuteChanged(faceDown)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
