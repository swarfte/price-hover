package xyz.izadi.exploratu.currencies.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class PriceLabelTest {

    @Test
    fun amountsOnly() {
        assertEquals("99.5", PriceLabel.text(398.0, 0.25f))
        assertEquals("43.25", PriceLabel.text(173.0, 0.25f))
        assertEquals("42", PriceLabel.text(168.0, 0.25f))
        assertEquals("119.2", PriceLabel.text(149.0, 0.8f))
    }

    @Test
    fun thousandsHaveCommas() {
        assertEquals("3,086.25", PriceLabel.text(12345.0, 0.25f))
    }

    @Test
    fun amountsAreRoundedUpToTwoDecimals() {
        assertEquals("1.01", PriceLabel.text(2.01, 0.5f))
    }
}
