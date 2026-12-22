package xyz.izadi.exploratu.currencies.camera

/**
 * One price on the overlay. It remembers where the price was read last and where it is
 * being shown right now, which lets it glide from one to the other instead of jumping.
 */
class OcrGraphic(initialAmount: Double, initialBox: Box) {

    var amount: Double = initialAmount
        private set

    private var fromBox = initialBox
    private var toBox = initialBox
    private var moveStartedAtMs = System.currentTimeMillis()

    fun moveTo(newAmount: Double, newBox: Box) {
        val now = System.currentTimeMillis()
        fromBox = currentBox(now)
        toBox = newBox
        moveStartedAtMs = now
        amount = newAmount
    }

    /** Where the price is at [nowMs], on its way from the last place to the new one */
    fun currentBox(nowMs: Long): Box {
        val progress = ((nowMs - moveStartedAtMs).toFloat() / MOVE_DURATION_MS).coerceIn(0f, 1f)
        return Box(
            left = fromBox.left + (toBox.left - fromBox.left) * progress,
            top = fromBox.top + (toBox.top - fromBox.top) * progress,
            right = fromBox.right + (toBox.right - fromBox.right) * progress,
            bottom = fromBox.bottom + (toBox.bottom - fromBox.bottom) * progress
        )
    }

    fun isMovingAt(nowMs: Long) = nowMs - moveStartedAtMs < MOVE_DURATION_MS

    private companion object {
        // about the time between two looks at the camera, so that labels follow instead of stepping
        const val MOVE_DURATION_MS = 400L
    }
}
