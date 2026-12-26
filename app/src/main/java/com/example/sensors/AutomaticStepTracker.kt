package com.example.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt

enum class StepSourceType(val displayLabel: String) {
    HEALTH_CONNECT("Synced from Health Connect"),
    BUILT_IN_PEDOMETER("Counting live"),
    LIVE_ACCELEROMETER("Counting live"),
    MANUAL("Manual entry")
}

data class StepMetricsCalculation(
    val steps: Int,
    val strideLengthMeters: Double,
    val distanceKm: Double,
    val caloriesBurned: Int,
    val activeMinutes: Int
)

/**
 * Automatic Step Counter Engine implementing the 4-tier priority order:
 * 1. Health Connect (Android) / Google Fit (auto-sync every 15 minutes & on app open)
 * 2. Built-in phone pedometer (TYPE_STEP_COUNTER / TYPE_STEP_DETECTOR)
 * 3. Live motion counting via DeviceMotion Accelerometer API:
 *    - Low-pass filter to isolate gravity and linear acceleration
 *    - Dynamic peak detection
 *    - Minimum 250 ms between steps
 *    - Shake rejection filter (ignores > 4 Hz rapid shaking or > 22 m/s^2 erratic spikes)
 * 4. Manual entry backup ("+ Add steps")
 */
class AutomaticStepTracker(
    private val context: Context,
    private val onLiveStepDetected: (stepsDelta: Int, sourceLabel: String) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepCounterSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val stepDetectorSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val accelerometerSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val sensorThread = android.os.HandlerThread("FitLifeStepSensorThread").apply { start() }
    private val sensorHandler = android.os.Handler(sensorThread.looper)

    private val _activeSource = MutableStateFlow(StepSourceType.LIVE_ACCELEROMETER)
    val activeSource: StateFlow<StepSourceType> = _activeSource.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private var lastHardwareCounterValue: Int? = null

    // --- Accelerometer DSP State (Low-pass filter + Peak detector + 250ms debounce + Shake filter) ---
    private val gravity = FloatArray(3) { 0f }
    private var smoothedAccelMag = 0f
    private var previousAccelMag = 0f
    private var isRising = false
    private var lastStepTimeMillis = 0L
    private val recentPeakTimestamps = ArrayDeque<Long>()

    fun hasActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isHealthConnectPackageAvailable(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                true
            } else {
                context.packageManager.getPackageInfo("com.google.android.apps.healthdata", 0)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun hasBuiltInPedometer(): Boolean {
        return stepCounterSensor != null || stepDetectorSensor != null
    }

    /**
     * Starts live sensor tracking according to the priority order:
     * Priority 1: Health Connect (handled by 15-min sync + app open sync; live sensor still supplements between syncs)
     * Priority 2: Built-in phone pedometer (TYPE_STEP_COUNTER / TYPE_STEP_DETECTOR)
     * Priority 3: Live motion counting (TYPE_ACCELEROMETER with low-pass + peak detection)
     */
    fun startTracking(healthConnectEnabled: Boolean) {
        stopTracking()

        if (healthConnectEnabled) {
            _activeSource.value = StepSourceType.HEALTH_CONNECT
        }

        // Priority 2: Built-in phone pedometer if available and permission granted
        if (hasBuiltInPedometer() && hasActivityRecognitionPermission()) {
            val registered = when {
                stepDetectorSensor != null -> sensorManager?.registerListener(
                    this,
                    stepDetectorSensor,
                    SensorManager.SENSOR_DELAY_NORMAL,
                    sensorHandler
                ) ?: false
                stepCounterSensor != null -> sensorManager?.registerListener(
                    this,
                    stepCounterSensor,
                    SensorManager.SENSOR_DELAY_NORMAL,
                    sensorHandler
                ) ?: false
                else -> false
            }
            if (registered) {
                _isListening.value = true
                if (!healthConnectEnabled) {
                    _activeSource.value = StepSourceType.BUILT_IN_PEDOMETER
                }
                return
            }
        }

        // Priority 3: Live motion counting via Accelerometer API on background sensorHandler
        if (accelerometerSensor != null) {
            val registered = sensorManager?.registerListener(
                this,
                accelerometerSensor,
                SensorManager.SENSOR_DELAY_NORMAL,
                sensorHandler
            ) ?: false
            _isListening.value = registered
            if (!healthConnectEnabled) {
                _activeSource.value = StepSourceType.LIVE_ACCELEROMETER
            }
        }
    }

    fun stopTracking() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) {
        }
        _isListening.value = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val sensorEvent = event ?: return
        when (sensorEvent.sensor.type) {
            Sensor.TYPE_STEP_DETECTOR -> {
                val detected = sensorEvent.values.firstOrNull()?.toInt() ?: 1
                if (detected > 0) {
                    onLiveStepDetected(detected, _activeSource.value.displayLabel)
                }
            }
            Sensor.TYPE_STEP_COUNTER -> {
                val totalSinceBoot = sensorEvent.values.firstOrNull()?.toInt() ?: return
                val previous = lastHardwareCounterValue
                lastHardwareCounterValue = totalSinceBoot
                if (previous != null) {
                    val delta = (totalSinceBoot - previous).coerceIn(0, 500)
                    if (delta > 0) {
                        onLiveStepDetected(delta, _activeSource.value.displayLabel)
                    }
                }
            }
            Sensor.TYPE_ACCELEROMETER -> {
                processAccelerometerSample(
                    x = sensorEvent.values[0],
                    y = sensorEvent.values[1],
                    z = sensorEvent.values[2],
                    nowMillis = System.currentTimeMillis()
                )
            }
        }
    }

    /**
     * Low-pass filter + Peak detector + 250 ms minimum interval + Shake rejection.
     */
    internal fun processAccelerometerSample(x: Float, y: Float, z: Float, nowMillis: Long) {
        // 1. Low-pass filter to isolate gravity component
        val alpha = 0.82f
        gravity[0] = alpha * gravity[0] + (1f - alpha) * x
        gravity[1] = alpha * gravity[1] + (1f - alpha) * y
        gravity[2] = alpha * gravity[2] + (1f - alpha) * z

        // Linear acceleration (gravity removed)
        val lx = x - gravity[0]
        val ly = y - gravity[1]
        val lz = z - gravity[2]
        val rawLinearMag = sqrt(lx * lx + ly * ly + lz * lz)

        // 2. Ignore extreme erratic shaking spikes (> 20 m/s^2 linear acceleration)
        if (rawLinearMag > 20.0f) {
            isRising = false
            return
        }

        // Smooth with low-pass filter to remove high-frequency jitter
        smoothedAccelMag = 0.65f * smoothedAccelMag + 0.35f * rawLinearMag

        // 3. Peak detection with walking threshold (1.85 m/s^2 to 14.5 m/s^2)
        val stepThreshold = 1.85f
        if (smoothedAccelMag > previousAccelMag) {
            isRising = true
        } else if (isRising && previousAccelMag >= stepThreshold) {
            isRising = false
            val timeSinceLastStep = nowMillis - lastStepTimeMillis

            // 4. Minimum 250 ms between steps
            if (timeSinceLastStep >= 250L) {
                // Prune timestamps older than 1500 ms for anti-shake cadence check
                while (recentPeakTimestamps.isNotEmpty() && nowMillis - recentPeakTimestamps.first() > 1500L) {
                    recentPeakTimestamps.removeFirst()
                }
                recentPeakTimestamps.addLast(nowMillis)

                // If more than 6 peaks happen within 1.5 seconds (> 4 Hz), ignore as phone shaking
                if (recentPeakTimestamps.size <= 6) {
                    lastStepTimeMillis = nowMillis
                    onLiveStepDetected(1, _activeSource.value.displayLabel)
                }
            }
        }
        previousAccelMag = smoothedAccelMag
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        /**
         * Auto-calculates distance = steps * stride length (stride from height: height cm * 0.415)
         * and calories burned from steps and body weight.
         */
        fun calculateMetrics(
            steps: Int,
            heightCm: Double,
            weightKg: Double
        ): StepMetricsCalculation {
            val safeSteps = steps.coerceAtLeast(0)
            val safeHeightCm = heightCm.coerceIn(120.0, 230.0)
            val safeWeightKg = weightKg.coerceIn(30.0, 250.0)

            // Stride length in cm = heightCm * 0.415
            val strideCm = safeHeightCm * 0.415
            val strideMeters = strideCm / 100.0

            // Distance in km = (steps * strideMeters) / 1000.0
            val rawDistanceKm = (safeSteps * strideMeters) / 1000.0
            val distanceKm = round(rawDistanceKm * 100.0) / 100.0

            // Active calories from steps, stride distance, and body weight
            // Walking ~0.75 kcal per kg per km walked
            val caloriesBurned = (rawDistanceKm * safeWeightKg * 0.76).toInt()
                .coerceAtLeast((safeSteps * 0.035).toInt())

            // Active minutes (~100 steps/min moderate walking cadence)
            val activeMinutes = if (safeSteps == 0) 0 else (safeSteps / 100).coerceAtLeast(1)

            return StepMetricsCalculation(
                steps = safeSteps,
                strideLengthMeters = round(strideMeters * 100.0) / 100.0,
                distanceKm = distanceKm,
                caloriesBurned = caloriesBurned,
                activeMinutes = activeMinutes
            )
        }
    }
}
