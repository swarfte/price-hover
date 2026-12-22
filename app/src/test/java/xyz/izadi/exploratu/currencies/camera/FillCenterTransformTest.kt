package xyz.izadi.exploratu.currencies.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class FillCenterTransformTest {

    // a portrait frame of 480x640 shown in a taller view: the sides are cut off
    private val transform = FillCenterTransform(
        frameWidth = 480f, frameHeight = 640f, viewWidth = 1240f, viewHeight = 1700f
    )

    @Test
    fun theMiddleOfTheFrameStaysInTheMiddle() {
        val middle = transform.box(Box(239f, 319f, 241f, 321f))

        assertEquals(620f, middle.centerX, 0.01f)
        assertEquals(850f, middle.centerY, 0.01f)
    }

    @Test
    fun theFrameIsScaledUpEvenlyAndCutOnTheSides() {
        val wholeFrame = transform.box(Box(0f, 0f, 480f, 640f))

        // as tall as the view, wider than the view and centered
        assertEquals(0f, wholeFrame.top, 0.01f)
        assertEquals(1700f, wholeFrame.bottom, 0.01f)
        assertEquals(620f, wholeFrame.centerX, 0.01f)
        assertEquals(-17.5f, wholeFrame.left, 0.01f)
    }

    @Test
    fun aFrameAndViewOfTheSameShapeAreOnlyScaled() {
        val sameShape = FillCenterTransform(480f, 640f, 960f, 1280f)

        assertEquals(Box(200f, 300f, 300f, 500f), sameShape.box(Box(100f, 150f, 150f, 250f)))
    }

    @Test
    fun zoomingInEnlargesTheMiddleOfTheFrame() {
        val zoomed = FillCenterTransform(480f, 640f, 960f, 1280f, zoomRatio = 2f)

        // the middle of the frame stays in the middle, with twice the scale around it
        assertEquals(Box(400f, 560f, 560f, 720f), zoomed.box(Box(220f, 300f, 260f, 340f)))
        // what is halfway to the edge has moved off the view
        assertEquals(-480f, zoomed.box(Box(0f, 0f, 10f, 10f)).left, 0.01f)
    }
}
