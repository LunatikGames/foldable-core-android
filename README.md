# FoldableCore

A lightweight, headless Kotlin library for monitoring foldable device state (posture, hinge angle, fold region, orientation, and separation) on Android.

## Requirements

- Android 7.0+ (`minSdk 24`, `compileSdk 37`)
- Android 11+ (API 30) for hardware `Sensor.TYPE_HINGE_ANGLE` support
- Jetpack WindowManager (`androidx.window:window`) and `kotlinx-coroutines`
- On earlier OS versions or devices without a hinge sensor, `FoldableCore` falls back to `FoldingFeature` angle estimates or `FoldState.flatFallback`.

## Installation

Add `FoldableCore` via JitPack in your `build.gradle.kts` (or include the `:foldablecore` module / compiled `.aar` from `./gradlew :foldablecore:assembleRelease`):

```kotlin
dependencies {
    implementation("com.github.LunatikGames:foldable-core-android:v0.2.0")
}
```

## Usage

Tie `FoldableMonitor` to your `Activity` lifecycle and listen for `FoldState` updates:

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
            val angleDegrees: Double? = if (newState.hingeAngle >= 0.0) {
                Math.toDegrees(newState.hingeAngle)
            } else {
                null
            }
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
| Fully open | `FLAT` (`"flat"`) | `UNKNOWN` | Empty `Rect` | From `FoldingFeature` |
| Closed (`0.0°`) | `CLOSED` (`"closed"`) | `UNKNOWN` | Empty `Rect` | `false` |
| Partially open (vertical fold) | `BOOK` (`"book"`) | `VERTICAL` | Active feature bounds | From `FoldingFeature` |
| Partially open (horizontal fold) | `TABLE_TOP` (`"table_top"`) | `HORIZONTAL` | Active feature bounds | From `FoldingFeature` |
| No `FoldingFeature`, sensor `> 0.0°` | `UNKNOWN` (`"unknown"`) | `UNKNOWN` | Empty `Rect` | `false` |
| No `FoldingFeature`, no sensor | `FLAT` (`flatFallback`) | `UNKNOWN` | Empty `Rect` | `false` |
| Initial / unknown | `UNKNOWN` (`"unknown"`) | `UNKNOWN` | Empty `Rect` | `false` |

Because `foldRect` and `hingeOrientation` only represent active divisions, they remain empty and `UNKNOWN` whenever the device is flat or closed. No arbitrary degree cutoffs are hardcoded: `CLOSED` is reported strictly at `0.0°`. When the hinge angle is unavailable, `hingeAngle` defaults to `-1.0` so it is not confused with `0.0` (closed).

## License

See [LICENSE](LICENSE) for details.
