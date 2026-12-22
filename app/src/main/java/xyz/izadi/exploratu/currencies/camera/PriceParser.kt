package xyz.izadi.exploratu.currencies.camera

/** Turns a piece of recognized text into the price it shows, if it shows one */
object PriceParser {
    // a number glued to a unit (500ml, 750g, 10%) is a size or a share, not a price
    private val unitNumber =
        Regex("^\\D*\\d+(ml|cl|dl|l|g|kg|mg|mm|cm|m|%|w|mah)(?![a-z])", RegexOption.IGNORE_CASE)
    // whatever sits in front of the number ($, NT$, Rp.)
    private val prefix = Regex("^[^0-9]+")
    private val decimalNumber = Regex("\\d+([.,])\\d{1,4}")

    fun amount(text: String): Double? {
        if (unitNumber.containsMatchIn(text)) return null

        // remove irrelevant chars
        val onlyNumbers = text.replace(prefix, "")
        // select numbers with decimals
        var value = decimalNumber.find(onlyNumbers)?.value
        if (value != null) {
            value = value.replace(',', '.')
            val valueParts = value.split(".")
            // if more than two decimals --> is not decimal, is 1.000s
            if (valueParts.size > 1 && valueParts[1].length > 2) {
                value = valueParts[0] + valueParts[1]
            }
        } else {
            value = onlyNumbers
        }
        val amount = value.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
        // a lone digit is a count and a long digit run is a barcode: neither is a price
        val digits = value.count { it.isDigit() }
        return amount.takeIf { digits in 2..7 }
    }
}
