package dev.lunatik.foldablecore.models

/**
 * Physical posture of a foldable device.
 */
enum class FoldPosture(val rawValue: String) {
    FLAT("flat"),
    CLOSED("closed"),
    BOOK("book"),
    TABLE_TOP("tableTop"),
    UNKNOWN("unknown")
}