package xyz.izadi.exploratu.currencies.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceParserTest {

    @Test
    fun plainPrices() {
        assertEquals(398.0, PriceParser.amount("398")!!, 0.0)
        assertEquals(16.8, PriceParser.amount("16.8")!!, 0.0)
        assertEquals(9.9, PriceParser.amount("9.9")!!, 0.0)
    }

    @Test
    fun thousandsAreReadAsWholeAmounts() {
        assertEquals(1680.0, PriceParser.amount("1,680")!!, 0.0)
        assertEquals(1680.0, PriceParser.amount("1.680")!!, 0.0)
        assertEquals(12345.0, PriceParser.amount("12.345")!!, 0.0)
    }

    @Test
    fun currencySignsInFrontAreIgnored() {
        assertEquals(398.0, PriceParser.amount("$398")!!, 0.0)
        assertEquals(398.0, PriceParser.amount("NT$398")!!, 0.0)
        assertEquals(1680.0, PriceParser.amount("MOP$1,680")!!, 0.0)
        assertEquals(398.0, PriceParser.amount("Rp. 398")!!, 0.0)
    }

    @Test
    fun sizesAndSharesAreNotPrices() {
        assertNull(PriceParser.amount("500ml"))
        assertNull(PriceParser.amount("750g"))
        assertNull(PriceParser.amount("10%"))
    }

    @Test
    fun loneDigitsAndBarcodesAreNotPrices() {
        assertNull(PriceParser.amount("5"))
        assertNull(PriceParser.amount("9"))
        assertNull(PriceParser.amount("4710123456789"))
    }

    @Test
    fun textWithoutAProperNumberIsNotAPrice() {
        assertNull(PriceParser.amount("39B"))
        assertNull(PriceParser.amount("abc"))
        assertNull(PriceParser.amount(""))
        assertNull(PriceParser.amount("0"))
    }
}
