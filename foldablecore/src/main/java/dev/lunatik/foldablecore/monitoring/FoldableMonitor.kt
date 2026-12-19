package dev.lunatik.foldablecore.monitoring

import android.app.Activity
import android.content.Context
import android.graphics.Rect
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import androidx.window.layout.FoldingFeature
import dev.lunatik.foldablecore.models.FoldPosture
import dev.lunatik.foldablecore.models.FoldState
import dev.lunatik.foldablecore.models.HingeOrientation
import dev.lunatik.foldablecore.models.MonitoringDelay
import dev.lunatik.foldablecore.providers.FoldStateProvider
import dev.lunatik.foldablecore.providers.HingeAngleProvider

/**
 * Monitors the physical posture, fold geometry, and hinge angle of foldable Android devices
 * using Jetpack WindowManager and the hardware hinge angle sensor when available.
 */
class FoldableMonitor(initialState: FoldState = FoldState.unknown) {

    private val lock: Any = Any()
    private var currentState: FoldState = initialState
    private var onStateChange: ((FoldState) -> Unit)? = null
    private var isMonitoring: Boolean = false

    private var foldStateProvider: FoldStateProvider? = null
    private var hingeAngleProvider: HingeAngleProvider? = null
    private var hasHingeSensor: Boolean = false
    private var lastFoldingFeature: FoldingFeature? = null
    private var lastSensorAngleRadians: Double? = null

    /** Returns the most recent known fold state. */
    fun getCurrentState(): FoldState {
        var state: FoldState = FoldState.unknown

        synchronized(lock) {
            state = currentState
        }

        return state
    }

    /** Returns whether the device exposes a hardware hinge angle sensor. */
    fun isHingeAngleSensorAvailable(context: Context): Boolean {
        var available: Boolean = false

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val manager: SensorManager? = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            available = manager?.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE) != null
        }

        return available
    }

    /**
     * Starts observing fold state changes for the given [activity].
     *
     * @param activity Active host activity used by Jetpack WindowManager.
     * @param delay Update rate for the hinge angle sensor. Default is [MonitoringDelay.UI].
     * @param angleThresholdDegrees Minimum change in degrees required to emit a new sensor reading.
     * @param onChange Callback invoked whenever the unified [FoldState] changes.
     */
    fun startMonitoring(
        activity: Activity,
        delay: MonitoringDelay = MonitoringDelay.UI,
        angleThresholdDegrees: Float = 0.0f,
        onChange: (FoldState) -> Unit
    ) {
        var shouldStart: Boolean = false

        synchronized(lock) {
            onStateChange = onChange
            shouldStart = !isMonitoring
            if(shouldStart) {
                isMonitoring = true
            }
        }

        if(shouldStart) {
            val stateProvider: FoldStateProvider = FoldStateProvider(activity)
            val angleProvider: HingeAngleProvider = HingeAngleProvider(activity)
            val sensorAvailable: Boolean = angleProvider.isAvailable()

            synchronized(lock) {
                foldStateProvider = stateProvider
                hingeAngleProvider = angleProvider
                hasHingeSensor = sensorAvailable
                lastFoldingFeature = null
                lastSensorAngleRadians = null
            }

            if(sensorAvailable) {
                angleProvider.start(delay, angleThresholdDegrees) { angleRadians: Double ->
                    var feature: FoldingFeature? = null

                    synchronized(lock) {
                        lastSensorAngleRadians = angleRadians
                        feature = lastFoldingFeature
                    }

                    val newState: FoldState = buildState(feature, angleRadians, true)
                    notifyIfChanged(newState)
                }
            }

            stateProvider.start { foldingFeature: FoldingFeature? ->
                var sensorAngle: Double? = null
                var waitingForSensor: Boolean = false

                synchronized(lock) {
                    lastFoldingFeature = foldingFeature
                    sensorAngle = lastSensorAngleRadians
                    waitingForSensor = hasHingeSensor && lastSensorAngleRadians == null
                }

                if(!waitingForSensor || foldingFeature != null) {
                    val newState: FoldState = buildState(foldingFeature, sensorAngle, sensorAvailable)
                    notifyIfChanged(newState)
                }
            }
        }
    }

    /** Stops all active monitoring providers and clears the active handler. */
    fun stopMonitoring() {
        var stateProviderToStop: FoldStateProvider? = null
        var angleProviderToStop: HingeAngleProvider? = null

        synchronized(lock) {
            isMonitoring = false
            onStateChange = null
            stateProviderToStop = foldStateProvider
            angleProviderToStop = hingeAngleProvider
            foldStateProvider = null
            hingeAngleProvider = null
            hasHingeSensor = false
            lastFoldingFeature = null
            lastSensorAngleRadians = null
        }

        stateProviderToStop?.stop()
        angleProviderToStop?.stop()
    }

    /** Updates the monitor with a newly detected fold state. */
    fun updateState(newState: FoldState) {
        notifyIfChanged(newState)
    }

    internal fun notifyIfChanged(newState: FoldState) {
        var callback: ((FoldState) -> Unit)? = null

        synchronized(lock) {
            if(currentState != newState) {
                currentState = newState
                callback = onStateChange
            }
        }

        callback?.invoke(newState)
    }

    private fun buildState(
        foldingFeature: FoldingFeature?,
        sensorAngleRadians: Double?,
        sensorAvailable: Boolean
    ): FoldState {
        var result: FoldState = FoldState.flatFallback

        if(foldingFeature != null) {
            val isClosed: Boolean = sensorAngleRadians == 0.0
            val isActiveDivision: Boolean = !isClosed && foldingFeature.state == FoldingFeature.State.HALF_OPENED
            val foldRect: Rect = if(isActiveDivision) {
                Rect(foldingFeature.bounds)
            }
            else {
                Rect(0, 0, 0, 0)
            }

            val orientation: HingeOrientation = if(isActiveDivision) {
                resolveOrientation(foldingFeature.orientation)
            }
            else {
                HingeOrientation.UNKNOWN
            }

            val posture: FoldPosture = if(isClosed) {
                FoldPosture.CLOSED
            }
            else {
                resolvePosture(foldingFeature.state, orientation)
            }

            val hingeAngle: Double = sensorAngleRadians ?: resolveEstimatedAngle(foldingFeature.state)

            result = FoldState(
                posture = posture,
                foldRect = foldRect,
                hingeAngle = hingeAngle,
                hingeOrientation = orientation,
                isSeparating = !isClosed && foldingFeature.isSeparating
            )
        }
        else if(sensorAvailable && sensorAngleRadians != null) {
            val posture: FoldPosture = if(sensorAngleRadians == 0.0) {
                FoldPosture.CLOSED
            }
            else {
                FoldPosture.UNKNOWN
            }

            result = FoldState(
                posture = posture,
                foldRect = Rect(0, 0, 0, 0),
                hingeAngle = sensorAngleRadians,
                hingeOrientation = HingeOrientation.UNKNOWN,
                isSeparating = false
            )
        }

        return result
    }

    private fun resolveOrientation(orientation: FoldingFeature.Orientation): HingeOrientation {
        var result: HingeOrientation = HingeOrientation.UNKNOWN

        if(orientation == FoldingFeature.Orientation.VERTICAL) {
            result = HingeOrientation.VERTICAL
        }
        else if(orientation == FoldingFeature.Orientation.HORIZONTAL) {
            result = HingeOrientation.HORIZONTAL
        }

        return result
    }

    private fun resolvePosture(state: FoldingFeature.State, orientation: HingeOrientation): FoldPosture {
        var posture: FoldPosture = FoldPosture.UNKNOWN

        if(state == FoldingFeature.State.FLAT) {
            posture = FoldPosture.FLAT
        }
        else if(state == FoldingFeature.State.HALF_OPENED) {
            if(orientation == HingeOrientation.VERTICAL) {
                posture = FoldPosture.BOOK
            }
            else if(orientation == HingeOrientation.HORIZONTAL) {
                posture = FoldPosture.TABLE_TOP
            }
        }

        return posture
    }

    private fun resolveEstimatedAngle(state: FoldingFeature.State): Double {
        var angle: Double = -1.0

        if(state == FoldingFeature.State.FLAT) {
            angle = Math.PI
        }
        else if(state == FoldingFeature.State.HALF_OPENED) {
            angle = Math.PI / 2.0
        }

        return angle
    }
}