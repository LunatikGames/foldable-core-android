# FoldableCore

A lightweight, headless Kotlin library for monitoring foldable device state (posture, hinge angle, fold region, orientation, and separation) on Android.

## Requirements

- Android 7.0+ (`minSdk 24`, `compileSdk 37`)
- Android 11+ (API 30) for hardware `Sensor.TYPE_HINGE_ANGLE` support
- Jetpack WindowManager (`androidx.window:window`) and `kotlinx-coroutines`
- On earlier OS versions or devices without a hinge sensor, `FoldableCore` falls back to `FoldingFeature` angle estimates or `FoldState.flatFallback`.

## Installation

Include the `:foldablecore` module (or the compiled `.aar` from `./gradlew :foldablecore:assembleRelease`) in your app's `build.gradle.kts`:

```kotlin
dependencies {
    implementation(project(":foldablecore"))
}
```

## Usage

Tie `FoldableMonitor` to your `Activity` lifecycle and listen for unified `FoldState` updates:

```kotlin
import androidx.appcompat.app.AppCompatActivity
import dev.lunatik.foldablecore.models.FoldState
import dev.lunatik.foldablecore.models.MonitoringDelay
import dev.lunatik.foldablecore.monitoring.FoldableMonitor

class MainActivity : AppCompatActivity() {

    private val foldableMonitor: FoldableMonitor = FoldableMonitor()

    override fun onStart() {
        super.onStart()

        foldableMonitor.startMonitoring(
            activity = this,
            delay = MonitoringDelay.UI,
            angleThresholdDegrees = 0.0f
        ) { newState: FoldState ->
            val posture: String = newState.posture.rawValue
            val angleDegrees: Double = Math.toDegrees(newState.hingeAngle)
        }
    }

    override fun onStop() {
        super.onStop()
        foldableMonitor.stopMonitoring()
    }
}
```

## State Behavior

`FoldState` reflects only **active** folding features reported by Jetpack WindowManager (`FoldingFeature`), combined with the live angle from `Sensor.TYPE_HINGE_ANGLE` when available:

| Device state | `posture` | `hingeOrientation` | `foldRect` | `isSeparating` |
| --- | --- | --- | --- | --- |
| Fully open | `FLAT` | `UNKNOWN` | Empty `Rect` | From `FoldingFeature` |
| Closed (`0.0°`) | `CLOSED` | `UNKNOWN` | Empty `Rect` | `false` |
| Partially open (vertical fold) | `BOOK` | `VERTICAL` | Active feature bounds | From `FoldingFeature` |
| Partially open (horizontal fold) | `TABLE_TOP` | `HORIZONTAL` | Active feature bounds | From `FoldingFeature` |
| No `FoldingFeature`, sensor `> 0.0°` | `UNKNOWN` | `UNKNOWN` | Empty `Rect` | `false` |
| No `FoldingFeature`, no sensor | `FLAT` (`flatFallback`) | `UNKNOWN` | Empty `Rect` | `false` |

Because `foldRect` and `hingeOrientation` only represent active divisions, they remain empty and `UNKNOWN` whenever the device is flat or closed. No arbitrary degree cutoffs are hardcoded: `CLOSED` is reported strictly at `0.0°`.

## License

See [LICENSE](LICENSE) for details.