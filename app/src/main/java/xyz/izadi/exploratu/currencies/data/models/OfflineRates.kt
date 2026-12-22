package xyz.izadi.exploratu.currencies.data.models

import java.util.Date

/**
 * Exchange rates are entered by the user instead of being downloaded. Every rate is
 * expressed as the amount of that currency which 1 [BASE_CODE] buys, so the defaults
 * give the ratio 1 : 0.8 : 4 (MOP : CNY : TWD).
 */
object OfflineRates {
    const val BASE_CODE = "MOP"
    val supportedCodes = listOf("MOP", "CNY", "TWD")

    const val DEFAULT_CNY_PER_MOP = 0.8f
    const val DEFAULT_TWD_PER_MOP = 4f

    fun isSupported(code: String?) = code in supportedCodes

    // A stored or detected currency without a user rate falls back to [fallback]
    fun supportedOrDefault(code: String?, fallback: String) =
        code?.takeIf(::isSupported) ?: fallback

    fun toRates(cnyPerMop: Float, twdPerMop: Float) = Rates(
        date = Date(),
        rates = Exchanges(MOP = 1f, CNY = cnyPerMop, TWD = twdPerMop)
    )

    fun defaultRates() = toRates(DEFAULT_CNY_PER_MOP, DEFAULT_TWD_PER_MOP)
}
