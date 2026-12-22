package xyz.izadi.exploratu.currencies.camera

import kotlin.math.max

/**
 * Moves points of the camera frame onto the overlay.
 *
 * The preview scales the frame up until it covers the whole view and cuts off what sticks
 * out, so prices have to be placed the same way or their labels drift away from them.
 * Zooming in only shows the middle of the frame, while the prices keep being read from
 * the whole of it, so the zoom is undone here as well.
 */
class FillCenterTransform(
    frameWidth: Float,
    frameHeight: Float,
    viewWidth: Float,
    viewHeight: Float,
    zoomRatio: Float = 1f
) {
    // the part of the frame that is on screen: the middle 1 / zoom of it
    private val zoom = zoomRatio.coerceAtLeast(1f)
    private val shownLeft = frameWidth * (1f - 1f / zoom) / 2f
    private val shownTop = frameHeight * (1f - 1f / zoom) / 2f
    private val shownWidth = frameWidth / zoom
    private val shownHeight = frameHeight / zoom

    private val scale = max(viewWidth / shownWidth, viewHeight / shownHeight)
    private val offsetX = (viewWidth - shownWidth * scale) / 2f
    private val offsetY = (viewHeight - shownHeight * scale) / 2f

    fun box(box: Box) = Box(
        left = (box.left - shownLeft) * scale + offsetX,
        top = (box.top - shownTop) * scale + offsetY,
        right = (box.right - shownLeft) * scale + offsetX,
        bottom = (box.bottom - shownTop) * scale + offsetY
    )
}
