package xyz.izadi.exploratu.currencies.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelPlacerTest {

    private val viewWidth = 400f
    private val viewHeight = 800f
    private val gap = 6f
    private val margin = 2f
    private val label = LabelSize(width = 60f, height = 20f)

    @Test
    fun aLabelSitsRightAboveItsPrice() {
        val price = Box(90f, 100f, 110f, 110f)

        val placement = place(price to label).single()

        assertTrue(placement.isAbove)
        assertEquals(Box(70f, 74f, 130f, 94f), placement.box)
    }

    @Test
    fun aLabelStaysInsideTheView() {
        val atTheLeftEdge = Box(0f, 100f, 20f, 110f)

        val placement = place(atTheLeftEdge to label).single()

        assertEquals(0f, placement.box.left, 0f)
        assertEquals(60f, placement.box.right, 0f)
    }

    @Test
    fun aLabelGoesUnderItsPriceWhenAboveIsOffTheView() {
        val atTheTop = Box(90f, 5f, 110f, 15f)

        val placement = place(atTheTop to label).single()

        assertFalse(placement.isAbove)
        assertEquals(Box(70f, 21f, 130f, 41f), placement.box)
    }

    @Test
    fun aLabelDoesNotHideAnotherPrice() {
        // the place right above the lower price is taken by the upper one
        val upper = Box(90f, 60f, 110f, 70f)
        val lower = Box(90f, 90f, 110f, 100f)

        val placements = place(upper to label, lower to label)

        assertTrue(placements[0].isAbove)
        assertFalse(placements[1].isAbove)
        assertEquals(Box(70f, 106f, 130f, 126f), placements[1].box)
    }

    @Test
    fun labelsDoNotPileUpOnEachOther() {
        // the place above the lower price would run into the label of the upper one
        val lower = Box(90f, 100f, 110f, 110f)
        val upper = Box(130f, 90f, 150f, 100f)

        val placements = place(lower to label, upper to label)

        assertEquals(Box(70f, 116f, 130f, 136f), placements[0].box)
        assertEquals(Box(110f, 64f, 170f, 84f), placements[1].box)
    }

    @Test
    fun aLabelSlidesSidewaysWhenBothSidesAreTaken() {
        val first = Box(90f, 100f, 110f, 110f)
        val second = Box(130f, 100f, 150f, 110f)
        // right under the second price there is another one
        val underSecond = Box(130f, 135f, 150f, 145f)

        val placements = place(first to label, second to label, underSecond to label)

        assertEquals(Box(70f, 74f, 130f, 94f), placements[0].box)
        // still on the line above its price, just clear of the first label
        assertTrue(placements[1].isAbove)
        assertEquals(Box(132f, 74f, 192f, 94f), placements[1].box)
    }

    @Test
    fun placementsComeBackInTheOrderThePricesWentIn() {
        val lower = Box(190f, 300f, 210f, 310f)
        val upper = Box(90f, 100f, 110f, 110f)

        val placements = place(lower to label, upper to label)

        assertEquals(300f - 6f - 20f, placements[0].box.top, 0f)
        assertEquals(100f - 6f - 20f, placements[1].box.top, 0f)
    }

    @Test
    fun onlyPricesThatAreOnTheViewGetALabel() {
        val inside = Box(90f, 100f, 110f, 110f)
        val cutByTheEdge = Box(390f, 100f, 410f, 110f)
        val beyondTheRight = Box(400f, 100f, 420f, 110f)
        val aboveTheView = Box(90f, -20f, 110f, -10f)

        assertTrue(LabelPlacer.isOnScreen(inside, viewWidth, viewHeight))
        assertTrue(LabelPlacer.isOnScreen(cutByTheEdge, viewWidth, viewHeight))
        assertFalse(LabelPlacer.isOnScreen(beyondTheRight, viewWidth, viewHeight))
        assertFalse(LabelPlacer.isOnScreen(aboveTheView, viewWidth, viewHeight))
    }

    private fun place(vararg prices: Pair<Box, LabelSize>) = LabelPlacer.place(
        prices.toList(), viewWidth, viewHeight, gap, margin, spacing = 2f, pointerRoom = 10f
    )
}
