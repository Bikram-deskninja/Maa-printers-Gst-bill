package com.example

import com.example.data.GstCalculator
import com.example.data.InvoiceDraft
import com.example.data.LineItem
import com.example.data.RateInputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GstCalculatorTest {

    @Test
    fun indianRupeesInWords_matchesExactPromptExample() {
        assertEquals(
            "INR Three Thousand Seven Hundred Seventy Six Only",
            GstCalculator.numberToIndianRupeesWords(3776.0)
        )
        assertEquals(
            "INR Twelve Lakh Thirty Four Thousand Five Hundred Sixty Seven and Fifty Paise Only",
            GstCalculator.numberToIndianRupeesWords(1234567.50)
        )
        assertEquals(
            "INR Zero Only",
            GstCalculator.numberToIndianRupeesWords(0.0)
        )
    }

    @Test
    fun pricePerPieceMode_multipliesByQtyAndComputesGst() {
        val draft = InvoiceDraft(
            buyerStateCode = "18",
            buyerStateName = "Assam",
            invoiceGstRate = 18.0,
            enableRoundOff = false,
            items = listOf(
                LineItem(
                    description = "Writing Pad",
                    quantityText = "20",
                    pricePerPieceText = "160",
                    gstRate = 18.0,
                    inputMode = RateInputMode.PER_PIECE
                )
            )
        )
        val calc = GstCalculator.calculate(draft, sellerStateCode = "18")
        val item = calc.lineItems.first()
        assertEquals(160.0, item.pricePerPiece, 0.001)
        assertEquals(3200.0, item.rateExcl, 0.001)
        assertEquals(3776.0, item.rateIncl, 0.001)
        assertTrue(calc.isIntraState)
        assertEquals(3200.0, calc.taxableSubtotal, 0.001)
        assertEquals(288.0, calc.cgstTotal, 0.001)
        assertEquals(288.0, calc.sgstTotal, 0.001)
        assertEquals(3776.0, calc.grandTotal, 0.001)
        assertEquals("INR Three Thousand Seven Hundred Seventy Six Only", calc.amountInWords)
    }

    @Test
    fun exclMode_derivesPricePerPieceAndInclRate() {
        val draft = InvoiceDraft(
            buyerStateCode = "18",
            buyerStateName = "Assam",
            invoiceGstRate = 18.0,
            enableRoundOff = false,
            items = listOf(
                LineItem(
                    description = "Writing Pad",
                    quantityText = "20",
                    rateExclText = "3200",
                    gstRate = 18.0,
                    inputMode = RateInputMode.EXCL
                )
            )
        )
        val calc = GstCalculator.calculate(draft, sellerStateCode = "18")
        val item = calc.lineItems.first()
        assertEquals(160.0, item.pricePerPiece, 0.001)
        assertEquals(3200.0, item.rateExcl, 0.001)
        assertEquals(3776.0, item.rateIncl, 0.001)
    }

    @Test
    fun interStateInclMode_appliesFullIgstAndComputesUnitPrice() {
        val draft = InvoiceDraft(
            buyerStateCode = "19",
            buyerStateName = "West Bengal",
            invoiceGstRate = 18.0,
            enableRoundOff = false,
            items = listOf(
                LineItem(
                    description = "Flex Banner",
                    quantityText = "10",
                    rateInclText = "1180",
                    gstRate = 18.0,
                    inputMode = RateInputMode.INCL
                )
            )
        )
        val calc = GstCalculator.calculate(draft, sellerStateCode = "18")
        val item = calc.lineItems.first()
        assertFalse(calc.isIntraState)
        assertEquals(100.0, item.pricePerPiece, 0.001)
        assertEquals(1000.0, item.rateExcl, 0.001)
        assertEquals(1000.0, calc.taxableSubtotal, 0.001)
        assertEquals(0.0, calc.cgstTotal, 0.001)
        assertEquals(0.0, calc.sgstTotal, 0.001)
        assertEquals(180.0, calc.igstTotal, 0.001)
        assertEquals(1180.0, calc.grandTotal, 0.001)
    }

    @Test
    fun parseInvoiceSequence_handlesPrefixAndPadding() {
        val parsed = GstCalculator.parseInvoiceSequence("MPP/0111")
        assertEquals(Triple("MPP/", 111, 4), parsed)
    }
}
