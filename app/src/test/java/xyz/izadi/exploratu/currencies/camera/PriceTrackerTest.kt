package xyz.izadi.exploratu.currencies.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceTrackerTest {

    private val tracker = PriceTracker()
    private var now = 0L

    private fun frame(vararg prices: Price, afterMs: Long = 100): List<TrackedPrice> {
        now += afterMs
        return tracker.update(prices.toList(), frameWidth = 480f, nowMs = now)
    }

    @Test
    fun aPriceShowsOnceItHasBeenReadTwice() {
        assertTrue(frame(Price(398.0, at(100f, 100f))).isEmpty())

        val shown = frame(Price(398.0, at(100f, 100f)))

        assertEquals(listOf(398.0), shown.map { it.amount })
    }

    @Test
    fun theSameValueInAnotherPlaceIsAnotherPrice() {
        val first = Price(168.0, at(100f, 100f))
        val second = Price(168.0, at(300f, 100f))
        frame(first, second)
        val shown = frame(first, second)

        assertEquals(2, shown.size)
        assertNotEquals(shown[0].id, shown[1].id)
        // each one stays at its own place
        assertTrue(shown.all { near(it.box.centerX, 100f) || near(it.box.centerX, 300f) })
    }

    @Test
    fun aSingleMisreadingDoesNotChangeTheShownValue() {
        val price = Price(398.0, at(100f, 100f))
        frame(price)
        frame(price)

        assertEquals(398.0, frame(Price(308.0, at(101f, 100f))).single().amount, 0.0)
        assertEquals(398.0, frame(price).single().amount, 0.0)
    }

    @Test
    fun aChangedValueHasToBeReadTwice() {
        val place = at(100f, 100f)
        frame(Price(398.0, place))
        frame(Price(398.0, place))

        assertEquals(398.0, frame(Price(298.0, place)).single().amount, 0.0)
        assertEquals(298.0, frame(Price(298.0, place)).single().amount, 0.0)
    }

    @Test
    fun aPriceStaysAWhileAfterItStopsBeingRead() {
        frame(Price(398.0, at(100f, 100f)))
        frame(Price(398.0, at(100f, 100f)))

        // a frame that misses it doesn't make it blink
        assertEquals(1, frame(afterMs = 500).size)
        assertTrue(frame(afterMs = 1100).isEmpty())
    }

    @Test
    fun aPriceThatMovesALittleIsFollowed() {
        frame(Price(398.0, at(100f, 100f)))
        val id = frame(Price(398.0, at(100f, 100f))).single().id

        val followed = frame(Price(398.0, at(106f, 100f))).single()

        assertEquals(id, followed.id)
        // halfway towards the new place
        assertTrue(near(followed.box.centerX, 103f))
    }

    @Test
    fun aPriceFarAwayIsANewOne() {
        frame(Price(398.0, at(100f, 100f)))
        val id = frame(Price(398.0, at(100f, 100f))).single().id

        // the old price is still shown next to the new one, which has only been read once
        val shown = frame(Price(398.0, at(400f, 100f)))

        assertEquals(listOf(id), shown.map { it.id })
    }

    private fun at(x: Float, y: Float) = Box(x - 20f, y - 10f, x + 20f, y + 10f)

    private fun near(actual: Float, expected: Float) = Math.abs(actual - expected) < 0.01f
}
