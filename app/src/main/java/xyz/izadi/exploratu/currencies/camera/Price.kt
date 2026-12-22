package xyz.izadi.exploratu.currencies.camera

/** Axis-aligned rectangle, in the coordinates of the camera frame */
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val centerX get() = (left + right) / 2f
    val centerY get() = (top + bottom) / 2f
    val width get() = right - left
    val height get() = bottom - top
}

/** A price read from one camera frame */
data class Price(val amount: Double, val box: Box)

/** A price that has been seen steadily enough to show; [id] stays the same for as long as it is tracked */
data class TrackedPrice(val id: Int, val amount: Double, val box: Box)
