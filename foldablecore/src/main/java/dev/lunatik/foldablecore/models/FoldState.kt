package dev.lunatik.foldablecore.models

import android.graphics.Rect

/**
 * Snapshot of the foldable device state at a given moment.
 */
data class FoldState(

    /** Current physical posture of the device. */
    val posture: FoldPosture = FoldPosture.UNKNOWN,

    /** Active fold region in window coordinates, or an empty [Rect] when no division is active. */
    val foldRect: Rect = Rect(0, 0, 0, 0),

    /** Current hinge angle in radians. */
    val hingeAngle: Double = -1.0,

    /** Orientation of the active fold line, or [HingeOrientation.UNKNOWN] when no division is active. */
    val hingeOrientation: HingeOrientation = HingeOrientation.UNKNOWN,

    /** Whether the folding feature creates a logical separation on screen. */
    val isSeparating: Boolean = false

) {

    companion object {

        /** Default state for non-foldable devices or when no fold information is available. */
        val flatFallback: FoldState = FoldState(
            posture = FoldPosture.FLAT,
            foldRect = Rect(0, 0, 0, 0),
            hingeAngle = Math.PI,
            hingeOrientation = HingeOrientation.UNKNOWN,
            isSeparating = false
        )

        /** Initial state before the first real posture or sensor reading is received. */
        val unknown: FoldState = FoldState(
            posture = FoldPosture.UNKNOWN,
            foldRect = Rect(0, 0, 0, 0),
            hingeAngle = -1.0,
            hingeOrientation = HingeOrientation.UNKNOWN,
            isSeparating = false
        )
    }

}