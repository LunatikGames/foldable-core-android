package dev.lunatik.foldablecore.models

/**
 * Orientation of the active fold line on screen.
 * Returns [UNKNOWN] when there is no active division (such as when the device is fully open or closed).
 */
enum class HingeOrientation(val rawValue: String) {
    HORIZONTAL("horizontal"),
    VERTICAL("vertical"),
    UNKNOWN("unknown")
}