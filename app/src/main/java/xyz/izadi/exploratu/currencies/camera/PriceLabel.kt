package xyz.izadi.exploratu.currencies.camera

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** The text of a label: the converted amount on its own */
object PriceLabel {
    // up to two decimals, no trailing zeros, and commas between thousands
    private val format = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))

    /** e.g. text(398.0, 0.25f) gives "99.5" */
    fun text(amount: Double, rate: Float): String {
        val converted = BigDecimal(amount.toString())
            .multiply(BigDecimal(rate.toString()))
            .setScale(2, RoundingMode.HALF_UP)
        return format.format(converted)
    }
}
