package dev.lunatik.foldablecore.sample

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import dev.lunatik.foldablecore.models.FoldState
import dev.lunatik.foldablecore.models.MonitoringDelay
import dev.lunatik.foldablecore.monitoring.FoldableMonitor
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val foldableMonitor: FoldableMonitor = FoldableMonitor()
    private lateinit var stateTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container: LinearLayout = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.gravity = Gravity.CENTER
        container.setPadding(48, 48, 48, 48)

        stateTextView = TextView(this)
        stateTextView.textSize = 18f
        container.addView(stateTextView)

        setContentView(container)
        renderState(foldableMonitor.getCurrentState())
    }

    override fun onStart() {
        super.onStart()

        foldableMonitor.startMonitoring(
            activity = this,
            delay = MonitoringDelay.GAME,
            angleThresholdDegrees = 0.5f
        ) { newState: FoldState ->
            renderState(newState)
        }
    }

    override fun onStop() {
        super.onStop()
        foldableMonitor.stopMonitoring()
    }

    private fun renderState(state: FoldState) {
        val angleDegrees: Double = Math.toDegrees(state.hingeAngle)
        val formattedAngle: String = String.format(Locale.US, "%.1f° (%.2f rad)", angleDegrees, state.hingeAngle)

        val text: String = """
            Posture: ${state.posture.rawValue}
            Orientation: ${state.hingeOrientation.rawValue}
            Hinge Angle: $formattedAngle
            Fold Rect: ${state.foldRect.toShortString()}
            Separating: ${state.isSeparating}
        """.trimIndent()

        stateTextView.text = text
    }
}