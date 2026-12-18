package com.plainsuite.plaintimer.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FaceDownSensorEngine(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val motionSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val proximitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val hasProximitySensor: Boolean = proximitySensor != null

    private val lock = Any()
    private val debouncer = FaceDownDebouncer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _orientationState = MutableStateFlow(FaceDownState.Unknown)
    val orientationState: StateFlow<FaceDownState> = _orientationState.asStateFlow()

    private var latestX = 0f
    private var latestY = 0f
    private var latestZ = 9.8f
    private var hasAccelSample = false
    private var isProximityNear = false
    private var isRegistered = false
    private var evaluationJob: Job? = null

    fun startMonitoring() {
        synchronized(lock) {
            if (isRegistered) return
            debouncer.reset()
            _orientationState.value = FaceDownState.Unknown
            hasAccelSample = false
            isProximityNear = false

            motionSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
            proximitySensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
            isRegistered = true

            // Periodic evaluation ensures the 1.2s debounce triggers promptly even if the stationary
            // accelerometer emits sparse events while resting flat on a desk.
            evaluationJob = scope.launch {
                while (isActive) {
                    evaluateIfReady()
                    delay(100L)
                }
            }
        }
    }

    fun stopMonitoring() {
        synchronized(lock) {
            if (!isRegistered) return
            sensorManager.unregisterListener(this)
            evaluationJob?.cancel()
            evaluationJob = null
            isRegistered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        synchronized(lock) {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GRAVITY -> {
                    latestX = event.values[0]
                    latestY = event.values[1]
                    latestZ = event.values[2]
                    hasAccelSample = true
                    evaluateCurrentSampleLocked()
                }

                Sensor.TYPE_PROXIMITY -> {
                    val maxRange = event.sensor.maximumRange
                    isProximityNear = event.values[0] < maxRange && event.values[0] < 5.0f
                    if (hasAccelSample) {
                        evaluateCurrentSampleLocked()
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun evaluateIfReady() {
        synchronized(lock) {
            if (hasAccelSample) {
                evaluateCurrentSampleLocked()
            }
        }
    }

    private fun evaluateCurrentSampleLocked() {
        val raw = FaceDownClassifier.classify(
            accelX = latestX,
            accelY = latestY,
            accelZ = latestZ,
            hasProximitySensor = hasProximitySensor,
            isProximityNear = isProximityNear,
        )
        val updated = debouncer.onSample(raw, SystemClock.elapsedRealtime())
        if (_orientationState.value != updated) {
            _orientationState.value = updated
        }
    }
}
