package com.example.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object GstCalculator {

    private val ONES = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )

    private val TENS = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    fun round2(value: Double): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun formatAmount(value: Double): String {
        val rounded = round2(value)
        val symbols = DecimalFormatSymbols(Locale.ENGLISH)
        return DecimalFormat("#,##,##0.00", symbols).format(rounded)
    }

    fun formatRate(value: Double): String {
        if (value == 0.0) return "0.00"
        val rounded = round2(value)
        val symbols = DecimalFormatSymbols(Locale.ENGLISH)
        return DecimalFormat("0.00", symbols).format(rounded)
    }

    fun formatPlainNumber(value: Double): String {
        if (value == 0.0) return ""
        val bd = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        return if (bd.scale() <= 0) bd.toPlainString()
        else BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    fun formatQuantity(value: Double): String {
        val bd = BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros()
        return bd.toPlainString()
    }

    fun formatPercent(value: Double): String {
        val bd = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        return bd.toPlainString()
    }

    fun exclToIncl(excl: Double, gstRate: Double): Double {
        if (excl <= 0.0) return 0.0
        return round2(excl * (1.0 + gstRate / 100.0))
    }

    fun inclToExcl(incl: Double, gstRate: Double): Double {
        if (incl <= 0.0) return 0.0
        val divisor = 1.0 + gstRate / 100.0
        return round2(incl / divisor)
    }

    fun calculate(draft: InvoiceDraft, sellerStateCode: String): InvoiceCalculation {
        val normalizedSellerCode = sellerStateCode.trim().ifEmpty { "18" }.padStart(2, '0')
        val rawBuyerCode = draft.buyerStateCode.trim()
        val normalizedBuyerCode = if (rawBuyerCode.isEmpty()) normalizedSellerCode else rawBuyerCode.padStart(2, '0')
        val isIntraState = normalizedBuyerCode == normalizedSellerCode

        val computedItems = draft.items.mapIndexed { idx, item ->
            val effectiveGst = if (draft.usePerItemGst) item.gstRate else draft.invoiceGstRate
            val qty = item.quantity
            val pricePerPiece: Double
            val rateExcl: Double
            val rateIncl: Double
            when (item.inputMode) {
                RateInputMode.PER_PIECE -> {
                    pricePerPiece = item.pricePerPiece
                    rateExcl = round2(pricePerPiece * qty)
                    rateIncl = if (rateExcl > 0.0) exclToIncl(rateExcl, effectiveGst) else 0.0
                }
                RateInputMode.INCL -> {
                    rateIncl = item.rateIncl
                    rateExcl = if (rateIncl > 0.0) inclToExcl(rateIncl, effectiveGst) else item.rateExcl
                    pricePerPiece = if (qty > 0.0) round2(rateExcl / qty) else 0.0
                }
                RateInputMode.EXCL -> {
                    rateExcl = item.rateExcl
                    rateIncl = if (rateExcl > 0.0) exclToIncl(rateExcl, effectiveGst) else item.rateIncl
                    pricePerPiece = if (qty > 0.0) round2(rateExcl / qty) else 0.0
                }
            }
            val taxable = round2(rateExcl)
            val taxAmt = round2(taxable * (effectiveGst / 100.0))
            val totalWithTax = round2(taxable + taxAmt)
            ComputedLineItem(
                item = item,
                slNo = idx + 1,
                quantity = qty,
                pricePerPiece = round2(pricePerPiece),
                rateExcl = round2(rateExcl),
                rateIncl = round2(rateIncl),
                taxableAmount = taxable,
                gstRate = effectiveGst,
                taxAmount = taxAmt,
                totalWithTax = totalWithTax
            )
        }

        val totalQty = computedItems.sumOf { it.quantity }
        val taxableSubtotal = round2(computedItems.sumOf { it.taxableAmount })

        // Group by GST rate slab for accurate tax reporting
        val slabs = computedItems
            .groupBy { it.gstRate }
            .toSortedMap()
            .map { (rate, group) ->
                val slabTaxable = round2(group.sumOf { it.taxableAmount })
                if (isIntraState) {
                    val halfRate = rate / 2.0
                    val cgst = round2(slabTaxable * (halfRate / 100.0))
                    val sgst = round2(slabTaxable * (halfRate / 100.0))
                    TaxSlabSummary(
                        gstRate = rate,
                        taxableAmount = slabTaxable,
                        cgstRate = halfRate,
                        cgstAmount = cgst,
                        sgstRate = halfRate,
                        sgstAmount = sgst,
                        igstRate = 0.0,
                        igstAmount = 0.0
                    )
                } else {
                    val igst = round2(slabTaxable * (rate / 100.0))
                    TaxSlabSummary(
                        gstRate = rate,
                        taxableAmount = slabTaxable,
                        cgstRate = 0.0,
                        cgstAmount = 0.0,
                        sgstRate = 0.0,
                        sgstAmount = 0.0,
                        igstRate = rate,
                        igstAmount = igst
                    )
                }
            }

        val cgstTotal = round2(slabs.sumOf { it.cgstAmount })
        val sgstTotal = round2(slabs.sumOf { it.sgstAmount })
        val igstTotal = round2(slabs.sumOf { it.igstAmount })
        val totalTax = round2(cgstTotal + sgstTotal + igstTotal)
        val rawGrandTotal = round2(taxableSubtotal + totalTax)

        val roundOff = if (draft.enableRoundOff) {
            val roundedWhole = BigDecimal.valueOf(rawGrandTotal).setScale(0, RoundingMode.HALF_UP).toDouble()
            round2(roundedWhole - rawGrandTotal)
        } else {
            0.0
        }
        val grandTotal = round2(rawGrandTotal + roundOff)

        val nonZeroSlabs = slabs.filter { it.taxableAmount > 0.0 || it.gstRate > 0.0 }
        val distinctRates = (if (nonZeroSlabs.isEmpty()) slabs else nonZeroSlabs).map { it.gstRate }.distinct()
        val isSingleRate = distinctRates.size <= 1
        val singleRate = distinctRates.firstOrNull() ?: draft.invoiceGstRate

        return InvoiceCalculation(
            lineItems = computedItems,
            totalQuantity = totalQty,
            taxableSubtotal = taxableSubtotal,
            isIntraState = isIntraState,
            sellerStateCode = normalizedSellerCode,
            buyerStateCode = normalizedBuyerCode,
            cgstTotal = cgstTotal,
            sgstTotal = sgstTotal,
            igstTotal = igstTotal,
            totalTax = totalTax,
            rawGrandTotal = rawGrandTotal,
            roundOff = roundOff,
            grandTotal = grandTotal,
            amountInWords = numberToIndianRupeesWords(grandTotal),
            taxSlabs = slabs,
            isSingleGstRate = isSingleRate,
            singleGstRate = singleRate
        )
    }

    fun numberToIndianRupeesWords(amount: Double): String {
        if (amount.isNaN() || amount.isInfinite() || abs(amount) < 0.005) {
            return "INR Zero Only"
        }
        val absAmount = BigDecimal.valueOf(abs(amount)).setScale(2, RoundingMode.HALF_UP)
        val rupees = absAmount.toLong()
        val paise = absAmount.remainder(BigDecimal.ONE)
            .movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()

        val parts = mutableListOf<String>()
        if (rupees > 0L) {
            parts.add(convertIndianWhole(rupees))
        } else {
            parts.add("Zero")
        }

        return if (paise > 0) {
            "INR ${parts.joinToString(" ")} and ${convertBelowThousand(paise)} Paise Only"
        } else {
            "INR ${parts.joinToString(" ")} Only"
        }
    }

    private fun convertIndianWhole(n: Long): String {
        if (n == 0L) return "Zero"
        var remaining = n
        val segments = mutableListOf<String>()

        val crore = remaining / 10_000_000L
        if (crore > 0L) {
            segments.add("${convertIndianWhole(crore)} Crore")
            remaining %= 10_000_000L
        }

        val lakh = remaining / 100_000L
        if (lakh > 0L) {
            segments.add("${convertBelowThousand(lakh.toInt())} Lakh")
            remaining %= 100_000L
        }

        val thousand = remaining / 1_000L
        if (thousand > 0L) {
            segments.add("${convertBelowThousand(thousand.toInt())} Thousand")
            remaining %= 1_000L
        }

        if (remaining > 0L) {
            segments.add(convertBelowThousand(remaining.toInt()))
        }

        return segments.joinToString(" ").replace(Regex("\\s+"), " ").trim()
    }

    private fun convertBelowThousand(num: Int): String {
        val parts = mutableListOf<String>()
        val hundreds = num / 100
        val remainder = num % 100
        if (hundreds > 0) {
            parts.add("${ONES[hundreds]} Hundred")
        }
        if (remainder > 0) {
            if (remainder < 20) {
                parts.add(ONES[remainder])
            } else {
                val tenWord = TENS[remainder / 10]
                val oneWord = ONES[remainder % 10]
                parts.add(if (oneWord.isEmpty()) tenWord else "$tenWord $oneWord")
            }
        }
        return parts.joinToString(" ")
    }

    fun todayFormatted(pattern: String = DateFormatStyle.SHORT.pattern): String {
        return SimpleDateFormat(pattern, Locale.ENGLISH).format(Date())
    }

    fun formatMillis(millis: Long, pattern: String = DateFormatStyle.SHORT.pattern): String {
        return SimpleDateFormat(pattern, Locale.ENGLISH).format(Date(millis))
    }

    /**
     * Parses trailing numeric segment of an invoice number like "MPP/0111" -> ("MPP/", 111, 4)
     */
    fun parseInvoiceSequence(invoiceNumber: String): Triple<String, Int, Int>? {
        val match = Regex("^(.*?)(\\d+)$").find(invoiceNumber.trim()) ?: return null
        val prefix = match.groupValues[1]
        val digits = match.groupValues[2]
        val number = digits.toIntOrNull() ?: return null
        return Triple(prefix, number, digits.length)
    }
}
