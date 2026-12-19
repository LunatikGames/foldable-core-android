package dev.lunatik.foldablecore.models

import android.hardware.SensorManager

/**
 * Update rate for the hardware hinge angle sensor.
 */
enum class MonitoringDelay(val value: Int) {
    FASTEST(SensorManager.SENSOR_DELAY_FASTEST),
    GAME(SensorManager.SENSOR_DELAY_GAME),
    UI(SensorManager.SENSOR_DELAY_UI),
    NORMAL(SensorManager.SENSOR_DELAY_NORMAL)
}