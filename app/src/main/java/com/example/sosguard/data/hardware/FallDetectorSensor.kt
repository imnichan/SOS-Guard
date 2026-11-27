package com.example.sosguard.data.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

@Singleton
class FallDetectorSensor @Inject constructor(
    @ApplicationContext context: Context
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _fallEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val fallEvents: SharedFlow<Unit> = _fallEvents.asSharedFlow()

    private val _gForceState = MutableStateFlow(1.0f)
    val gForceState: StateFlow<Float> = _gForceState.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private var impactDetected = false
    private var impactTimestamp = 0L
    private val impactThreshold = 2.5f
    private val immobilityThresholdMin = 0.7f
    private val immobilityThresholdMax = 1.3f
    private val immobilityWindowMs = 1500L

    fun startListening() {
        if (accelerometer != null && !_isListening.value) {
            sensorManager.registerListener(
                this,
                accelerometer,
                SensorManager.SENSOR_DELAY_UI
            )
            _isListening.value = true
            impactDetected = false
        }
    }

    fun stopListening() {
        if (_isListening.value) {
            sensorManager.unregisterListener(this)
            _isListening.value = false
            impactDetected = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val gForce = sqrt((x * x + y * y + z * z).toDouble()).toFloat() / SensorManager.GRAVITY_EARTH
        _gForceState.value = gForce

        val currentTime = System.currentTimeMillis()

        if (gForce > impactThreshold) {
            impactDetected = true
            impactTimestamp = currentTime
        } else if (impactDetected) {
            val elapsedTime = currentTime - impactTimestamp
            if (elapsedTime in 300..immobilityWindowMs) {
                if (gForce !in immobilityThresholdMin..immobilityThresholdMax) {
                    impactDetected = false
                }
            } else if (elapsedTime > immobilityWindowMs) {
                impactDetected = false
                _fallEvents.tryEmit(Unit)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }

    fun simulateFall() {
        _fallEvents.tryEmit(Unit)
    }
}
