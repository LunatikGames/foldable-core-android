package dev.lunatik.foldablecore.providers

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import dev.lunatik.foldablecore.models.MonitoringDelay
import kotlin.math.abs

/**
 * Internal provider that observes the hardware hinge angle sensor when available.
 */
internal class HingeAngleProvider(context: Context) : SensorEventListener {

    private val sensorManager: SensorManager? = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val hingeSensor: Sensor? = resolveHingeSensor()

    private var sensitivityThresholdDegrees: Float = 0.0f
    private var lastReportedAngleDegrees: Float = -1.0f
    private var onAngleChanged: ((Double) -> Unit)? = null

    fun isAvailable(): Boolean {
        val available: Boolean = hingeSensor != null

        return available
    }

    fun start(delay: MonitoringDelay, thresholdDegrees: Float, callback: (Double) -> Unit) {
        val safeThreshold: Float = if(thresholdDegrees < 0.0f) {
            0.0f
        }
        else {
            thresholdDegrees
        }

        sensitivityThresholdDegrees = safeThreshold
        lastReportedAngleDegrees = -1.0f
        onAngleChanged = callback

        if(sensorManager != null && hingeSensor != null) {
            sensorManager.registerListener(this, hingeSensor, delay.value)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        onAngleChanged = null
        lastReportedAngleDegrees = -1.0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if(event != null && event.sensor.type == Sensor.TYPE_HINGE_ANGLE) {
            val currentAngleDegrees: Float = event.values[0]
            val shouldReport: Boolean = lastReportedAngleDegrees == -1.0f ||
                    abs(currentAngleDegrees - lastReportedAngleDegrees) >= sensitivityThresholdDegrees

            if(shouldReport) {
                lastReportedAngleDegrees = currentAngleDegrees
                val angleRadians: Double = Math.toRadians(currentAngleDegrees.toDouble())
                onAngleChanged?.invoke(angleRadians)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for hinge angle updates.
    }

    private fun resolveHingeSensor(): Sensor? {
        var sensor: Sensor? = null

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        }

        return sensor
    }
}