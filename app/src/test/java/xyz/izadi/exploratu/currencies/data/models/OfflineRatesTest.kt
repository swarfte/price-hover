package xyz.izadi.exploratu.currencies.data.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineRatesTest {

    private val rates = OfflineRates.defaultRates()

    @Test
    fun defaultRates_mopToCny() {
        assertEquals(80f, rates.convertFloat(100f, "MOP", "CNY"), 0.001f)
    }

    @Test
    fun defaultRates_mopToTwd() {
        assertEquals(400f, rates.convertFloat(100f, "MOP", "TWD"), 0.001f)
    }

    @Test
    fun defaultRates_cnyToTwd() {
        assertEquals(5f, rates.convertFloat(1f, "CNY", "TWD"), 0.0001f)
    }

    @Test
    fun defaultRates_twdToMop() {
        assertEquals(0.25f, rates.convertFloat(1f, "TWD", "MOP"), 0.00001f)
    }

    @Test
    fun userRates_replaceTheDefaults() {
        val custom = OfflineRates.toRates(cnyPerMop = 1f, twdPerMop = 5f)

        assertEquals(100f, custom.convertFloat(100f, "MOP", "CNY"), 0.001f)
        assertEquals(5f, custom.convertFloat(1f, "CNY", "TWD"), 0.0001f)
    }

    @Test
    fun currenciesWithoutUserRate_fallBack() {
        assertTrue(OfflineRates.isSupported("TWD"))
        assertFalse(OfflineRates.isSupported("EUR"))

        assertEquals("CNY", OfflineRates.supportedOrDefault("CNY", "MOP"))
        assertEquals("MOP", OfflineRates.supportedOrDefault("EUR", "MOP"))
        assertEquals("MOP", OfflineRates.supportedOrDefault(null, "MOP"))
    }
}
