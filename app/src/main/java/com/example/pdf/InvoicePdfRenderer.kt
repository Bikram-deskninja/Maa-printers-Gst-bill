package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.R
import com.example.data.GstCalculator
import com.example.data.InvoiceCalculation
import com.example.data.InvoiceDraft
import com.example.data.SellerProfile
import java.io.OutputStream
import kotlin.math.max

/**
 * Generates a crisp, black-and-white Tally-style A4 Portrait (595 x 842 pt)
 * Indian GST Tax Invoice PDF matching the exact bordered grid specification.
 */
object InvoicePdfRenderer {

    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842

    private const val MARGIN_X = 24f
    private const val MARGIN_TOP = 28f
    private const val MARGIN_BOTTOM = 30f
    private const val TABLE_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    // Column fractions totaling 1.0f
    private val COL_FRACTIONS = floatArrayOf(
        0.048f, // 0: Sl No.
        0.342f, // 1: Description of Goods
        0.085f, // 2: Quantity
        0.105f, // 3: Price / pc
        0.115f, // 4: Rate (incl. of Tax)
        0.110f, // 5: Rate (excl. of Tax)
        0.055f, // 6: per
        0.140f  // 7: Amount
    )

    fun renderToStream(
        context: Context,
        draft: InvoiceDraft,
        seller: SellerProfile,
        calc: InvoiceCalculation,
        outputStream: OutputStream
    ) {
        val pdf = createDocument(context, draft, seller, calc)
        try {
            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    fun createDocument(
        context: Context,
        draft: InvoiceDraft,
        seller: SellerProfile,
        calc: InvoiceCalculation
    ): PdfDocument {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        drawInvoicePage(context, canvas, draft, seller, calc)
        doc.finishPage(page)
        return doc
    }

    private fun drawInvoicePage(
        context: Context,
        canvas: Canvas,
        draft: InvoiceDraft,
        seller: SellerProfile,
        calc: InvoiceCalculation
    ) {
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        val thinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }
        val regularPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val smallBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val italicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        val boldItalicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.3f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val footerBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        // Top Title row above outer box
        val titleY = MARGIN_TOP + 10f
        canvas.drawText("TAX INVOICE", PAGE_WIDTH / 2f, titleY, titlePaint)
        val copyPaint = TextPaint(italicPaint).apply {
            textAlign = Paint.Align.RIGHT
            textSize = 7.5f
        }
        canvas.drawText(draft.copyType, MARGIN_X + TABLE_WIDTH, titleY, copyPaint)

        val boxTop = titleY + 6f
        val footerReserve = 30f
        val boxBottom = PAGE_HEIGHT - MARGIN_BOTTOM - footerReserve
        val boxLeft = MARGIN_X
        val boxRight = MARGIN_X + TABLE_WIDTH

        // Outer border
        canvas.drawRect(boxLeft, boxTop, boxRight, boxBottom, borderPaint)

        // ============================================================
        // 1. TOP 2-COLUMN SECTION: Seller/Buyer (left) & Meta (right)
        // ============================================================
        val midX = boxLeft + TABLE_WIDTH * 0.50f
        val rightColW = boxRight - midX
        val metaSplitX = midX + rightColW * 0.50f
        val pad = 5f

        // Compute left Seller height
        val logoSize = if (seller.showLogoOnInvoice) 36f else 0f
        val sellerTextW = (midX - boxLeft) - (pad * 2f) - (if (seller.showLogoOnInvoice) logoSize + 6f else 0f)
        val sellerLines = buildString {
            append(seller.address)
            if (seller.gstin.isNotBlank()) append("\nGSTIN : ${seller.gstin}")
            append("\nState Name : ${seller.stateName}, Code : ${seller.stateCode}")
            if (seller.email.isNotBlank()) append("\nEmail : ${seller.email}")
            if (seller.phone.isNotBlank()) append("\nPh : ${seller.phone}")
        }
        val sellerNameLayout = makeLayout(seller.businessName, boldPaint.apply { textSize = 9.0f }, sellerTextW.toInt())
        val sellerDetailsLayout = makeLayout(sellerLines, regularPaint.apply { textSize = 7.9f }, sellerTextW.toInt())
        val sellerContentH = max(
            sellerNameLayout.height + sellerDetailsLayout.height + 4f,
            logoSize
        )
        val sellerBoxH = max(86f, sellerContentH + pad * 2.2f)

        // Compute left Buyer height
        val buyerTitle = "Buyer (Bill to)"
        val buyerNameText = draft.buyerName.ifBlank { "-" }
        val buyerLines = buildString {
            if (draft.buyerAddress.isNotBlank()) append(draft.buyerAddress)
            if (draft.buyerGstin.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append("GSTIN : ${draft.buyerGstin.uppercase()}")
            }
            if (draft.buyerStateName.isNotBlank() || draft.buyerStateCode.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append("State Name : ${draft.buyerStateName}, Code : ${draft.buyerStateCode}")
            }
        }
        val buyerTextW = (midX - boxLeft - pad * 2f).toInt()
        val buyerNameLayout = makeLayout(buyerNameText, boldPaint.apply { textSize = 8.8f }, buyerTextW)
        val buyerDetailsLayout = makeLayout(buyerLines, regularPaint.apply { textSize = 7.9f }, buyerTextW)
        val buyerBoxH = max(78f, 13f + buyerNameLayout.height + buyerDetailsLayout.height + pad * 2.4f)

        val metaRowH = 26f
        val topSectionBottom = boxTop + max(sellerBoxH + buyerBoxH, metaRowH * 4f + 44f)
        val sellerBottomY = boxTop + sellerBoxH

        // Draw Seller Box
        canvas.drawLine(midX, boxTop, midX, topSectionBottom, borderPaint)
        canvas.drawLine(boxLeft, sellerBottomY, midX, sellerBottomY, thinBorderPaint)

        var sy = boxTop + pad
        if (seller.showLogoOnInvoice) {
            val logoBmp = loadLogoBitmap(context)
            if (logoBmp != null) {
                val dest = RectF(boxLeft + pad, boxTop + pad + 2f, boxLeft + pad + logoSize, boxTop + pad + 2f + logoSize)
                canvas.drawBitmap(logoBmp, null, dest, null)
            }
        }
        val sellerTextX = boxLeft + pad + (if (seller.showLogoOnInvoice) logoSize + 6f else 0f)
        drawLayout(canvas, sellerNameLayout, sellerTextX, sy)
        sy += sellerNameLayout.height + 2f
        drawLayout(canvas, sellerDetailsLayout, sellerTextX, sy)

        // Draw Buyer Box
        var by = sellerBottomY + pad
        canvas.drawText(buyerTitle, boxLeft + pad, by + 7.5f, smallPaint)
        by += 11f
        drawLayout(canvas, buyerNameLayout, boxLeft + pad, by)
        by += buyerNameLayout.height + 2f
        drawLayout(canvas, buyerDetailsLayout, boxLeft + pad, by)

        // Draw Right Meta Grid (4 rows matching Tally screenshot)
        val metaCells = listOf(
            Pair("Invoice No." to draft.invoiceNumber, "Dated" to draft.invoiceDate),
            Pair("Delivery Note" to draft.deliveryNote, "" to ""),
            Pair("Dispatch Doc No." to draft.dispatchDocNo, "Delivery Note Date" to draft.deliveryNoteDate),
            Pair("Dispatched through" to draft.dispatchedThrough, "Destination" to draft.destination)
        )
        var my = boxTop
        metaCells.forEach { (leftCell, rightCell) ->
            val rowBottom = my + metaRowH
            canvas.drawLine(midX, rowBottom, boxRight, rowBottom, thinBorderPaint)
            canvas.drawLine(metaSplitX, my, metaSplitX, rowBottom, thinBorderPaint)

            if (leftCell.first.isNotEmpty()) {
                canvas.drawText(leftCell.first, midX + pad, my + 8.5f, smallPaint)
                if (leftCell.second.isNotEmpty()) {
                    canvas.drawText(
                        leftCell.second.take(24),
                        midX + pad,
                        my + 19.5f,
                        smallBoldPaint.apply { textSize = 8.1f }
                    )
                }
            }
            if (rightCell.first.isNotEmpty()) {
                canvas.drawText(rightCell.first, metaSplitX + pad, my + 8.5f, smallPaint)
                if (rightCell.second.isNotEmpty()) {
                    canvas.drawText(
                        rightCell.second.take(24),
                        metaSplitX + pad,
                        my + 19.5f,
                        smallBoldPaint.apply { textSize = 8.1f }
                    )
                }
            }
            my = rowBottom
        }

        // Divider below top section
        canvas.drawLine(boxLeft, topSectionBottom, boxRight, topSectionBottom, borderPaint)

        // ============================================================
        // 2. SIGNATURE + BANK/DECLARATION FIXED HEIGHTS AT BOTTOM
        // ============================================================
        val sigBoxH = 66f
        val sigTop = boxBottom - sigBoxH
        val bankDeclH = 98f
        val bankDeclTop = sigTop - bankDeclH
        val totalRowH = 22f
        val totalRowTop = bankDeclTop - totalRowH

        // ============================================================
        // 3. ITEM TABLE (full-height with vertical column dividers)
        // ============================================================
        val tableHeaderH = 26f
        val tableBodyTop = topSectionBottom + tableHeaderH
        val tableBodyBottom = totalRowTop

        val colXs = FloatArray(COL_FRACTIONS.size + 1)
        colXs[0] = boxLeft
        for (i in COL_FRACTIONS.indices) {
            colXs[i + 1] = colXs[i] + TABLE_WIDTH * COL_FRACTIONS[i]
        }

        // Draw table header bottom border
        canvas.drawLine(boxLeft, tableBodyTop, boxRight, tableBodyTop, borderPaint)
        // Draw vertical column dividers spanning header -> body -> total row
        for (i in 1 until colXs.size - 1) {
            canvas.drawLine(colXs[i], topSectionBottom, colXs[i], bankDeclTop, thinBorderPaint)
        }
        // Horizontal line above Total row
        canvas.drawLine(boxLeft, totalRowTop, boxRight, totalRowTop, borderPaint)
        canvas.drawLine(boxLeft, bankDeclTop, boxRight, bankDeclTop, borderPaint)

        // Header labels
        val headerPaint = TextPaint(smallPaint).apply {
            textSize = 7.6f
            textAlign = Paint.Align.CENTER
        }
        val headers = listOf(
            "Sl\nNo.",
            "Description of Goods",
            "Quantity",
            "Price /\npc",
            "Rate\n(incl. of Tax)",
            "Rate",
            "per",
            "Amount"
        )
        headers.forEachIndexed { idx, label ->
            val colLeft = colXs[idx]
            val colW = colXs[idx + 1] - colLeft
            val cx = colLeft + colW / 2f
            val lines = label.split("\n")
            if (lines.size == 1) {
                canvas.drawText(lines[0], cx, topSectionBottom + 15.5f, headerPaint)
            } else {
                canvas.drawText(lines[0], cx, topSectionBottom + 10.5f, headerPaint)
                canvas.drawText(lines[1], cx, topSectionBottom + 20.5f, headerPaint)
            }
        }

        // Draw Line Items inside body
        var iy = tableBodyTop + 6f
        val taxAreaReserve = calculateTaxRowsHeight(calc) + 22f
        val maxItemsY = tableBodyBottom - taxAreaReserve

        val rightBoldPaint = TextPaint(boldPaint).apply {
            textSize = 8.1f
            textAlign = Paint.Align.RIGHT
        }
        val centerBoldPaint = TextPaint(boldPaint).apply {
            textSize = 8.1f
            textAlign = Paint.Align.CENTER
        }
        val rightRegularPaint = TextPaint(regularPaint).apply {
            textSize = 7.9f
            textAlign = Paint.Align.RIGHT
        }
        val descPaint = TextPaint(boldPaint).apply { textSize = 8.2f }
        val hsnPaint = TextPaint(smallPaint).apply { textSize = 6.9f }

        calc.lineItems.forEach { line ->
            if (iy >= maxItemsY) return@forEach
            val descColW = (colXs[2] - colXs[1] - 8f).toInt().coerceAtLeast(40)
            val descText = line.item.description.ifBlank { "Item ${line.slNo}" }
            val descLayout = makeLayout(descText, descPaint, descColW)
            val hsnText = line.item.hsnSac.trim()
            val hsnExtra = if (hsnText.isNotEmpty()) 9f else 0f

            // Sl No.
            canvas.drawText(
                line.slNo.toString(),
                (colXs[0] + colXs[1]) / 2f,
                iy + 8.5f,
                TextPaint(regularPaint).apply { textAlign = Paint.Align.CENTER; textSize = 7.9f }
            )
            // Description
            drawLayout(canvas, descLayout, colXs[1] + 4f, iy)
            if (hsnText.isNotEmpty()) {
                canvas.drawText("HSN/SAC: $hsnText", colXs[1] + 4f, iy + descLayout.height + 7.5f, hsnPaint)
            }
            // Qty
            canvas.drawText(
                GstCalculator.formatQuantity(line.quantity),
                colXs[3] - 4f,
                iy + 8.5f,
                rightBoldPaint
            )
            // Price per piece
            canvas.drawText(
                GstCalculator.formatRate(line.pricePerPiece),
                colXs[4] - 4f,
                iy + 8.5f,
                rightBoldPaint
            )
            // Rate incl.
            canvas.drawText(
                GstCalculator.formatRate(line.rateIncl),
                colXs[5] - 4f,
                iy + 8.5f,
                rightBoldPaint
            )
            // Rate excl.
            canvas.drawText(
                GstCalculator.formatRate(line.rateExcl),
                colXs[6] - 4f,
                iy + 8.5f,
                rightBoldPaint
            )
            // Unit (per)
            canvas.drawText(
                line.item.unit,
                (colXs[6] + colXs[7]) / 2f,
                iy + 8.5f,
                TextPaint(regularPaint).apply { textAlign = Paint.Align.CENTER; textSize = 7.4f }
            )
            // Amount (Taxable)
            canvas.drawText(
                GstCalculator.formatRate(line.taxableAmount),
                colXs[8] - 4f,
                iy + 8.5f,
                rightBoldPaint
            )

            iy += max(16f, descLayout.height + hsnExtra + 7f)
        }

        // Draw Subtotal + Output CGST/SGST (or IGST) aligned in Description & Amount columns
        val taxStartY = max(iy + 16f, minOf(tableBodyTop + 78f, maxItemsY))
        // Hairline across Amount column before subtotal (matches Tally reference)
        canvas.drawLine(colXs[7], taxStartY - 10f, boxRight, taxStartY - 10f, thinBorderPaint)

        var ty = taxStartY
        // Taxable Subtotal
        canvas.drawText(
            GstCalculator.formatRate(calc.taxableSubtotal),
            colXs[8] - 4f,
            ty,
            rightRegularPaint
        )
        ty += 12f

        val taxLabelPaint = TextPaint(boldItalicPaint).apply {
            textSize = 8.1f
            textAlign = Paint.Align.RIGHT
        }

        if (calc.isSingleGstRate) {
            if (calc.isIntraState) {
                val half = GstCalculator.formatPercent(calc.singleGstRate / 2.0)
                canvas.drawText("OUTPUT CGST @ $half%", colXs[2] - 4f, ty, taxLabelPaint)
                canvas.drawText(GstCalculator.formatRate(calc.cgstTotal), colXs[8] - 4f, ty, rightBoldPaint)
                ty += 12f
                canvas.drawText("OUTPUT SGST @ $half%", colXs[2] - 4f, ty, taxLabelPaint)
                canvas.drawText(GstCalculator.formatRate(calc.sgstTotal), colXs[8] - 4f, ty, rightBoldPaint)
                ty += 12f
            } else {
                val full = GstCalculator.formatPercent(calc.singleGstRate)
                canvas.drawText("OUTPUT IGST @ $full%", colXs[2] - 4f, ty, taxLabelPaint)
                canvas.drawText(GstCalculator.formatRate(calc.igstTotal), colXs[8] - 4f, ty, rightBoldPaint)
                ty += 12f
            }
        } else {
            calc.taxSlabs.forEach { slab ->
                if (calc.isIntraState) {
                    val half = GstCalculator.formatPercent(slab.cgstRate)
                    canvas.drawText("OUTPUT CGST @ $half%", colXs[2] - 4f, ty, taxLabelPaint)
                    canvas.drawText(GstCalculator.formatRate(slab.cgstAmount), colXs[8] - 4f, ty, rightBoldPaint)
                    ty += 11.5f
                    canvas.drawText("OUTPUT SGST @ $half%", colXs[2] - 4f, ty, taxLabelPaint)
                    canvas.drawText(GstCalculator.formatRate(slab.sgstAmount), colXs[8] - 4f, ty, rightBoldPaint)
                    ty += 11.5f
                } else {
                    val full = GstCalculator.formatPercent(slab.igstRate)
                    canvas.drawText("OUTPUT IGST @ $full%", colXs[2] - 4f, ty, taxLabelPaint)
                    canvas.drawText(GstCalculator.formatRate(slab.igstAmount), colXs[8] - 4f, ty, rightBoldPaint)
                    ty += 11.5f
                }
            }
        }

        if (kotlin.math.abs(calc.roundOff) >= 0.005) {
            val sign = if (calc.roundOff > 0) "+" else "-"
            canvas.drawText("Round Off", colXs[2] - 4f, ty, TextPaint(italicPaint).apply {
                textAlign = Paint.Align.RIGHT
                textSize = 7.7f
            })
            canvas.drawText(
                "$sign${GstCalculator.formatRate(kotlin.math.abs(calc.roundOff))}",
                colXs[8] - 4f,
                ty,
                rightRegularPaint
            )
        }

        // Bottom Total Row
        val totalTextY = totalRowTop + 14.5f
        canvas.drawText(
            "Total",
            colXs[2] - 6f,
            totalTextY,
            TextPaint(regularPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 8.4f }
        )
        canvas.drawText(
            GstCalculator.formatQuantity(calc.totalQuantity),
            colXs[3] - 4f,
            totalTextY,
            rightBoldPaint.apply { textSize = 8.5f }
        )
        canvas.drawText(
            "₹ ${GstCalculator.formatAmount(calc.grandTotal)}",
            colXs[8] - 4f,
            totalTextY,
            rightBoldPaint.apply { textSize = 9.3f }
        )

        // ============================================================
        // 4. AMOUNT IN WORDS, PAN, DECLARATION & BANK DETAILS
        // ============================================================
        val bankLeftX = boxLeft + TABLE_WIDTH * 0.56f
        canvas.drawText(
            "E.&O.E",
            boxRight - pad,
            bankDeclTop + 9.5f,
            TextPaint(italicPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 7.5f }
        )
        canvas.drawText("Amount Chargeable (in words)", boxLeft + pad, bankDeclTop + 10.5f, smallPaint)
        val wordsW = (bankLeftX - boxLeft - pad * 2f).toInt()
        val wordsLayout = makeLayout(calc.amountInWords, boldPaint.apply { textSize = 8.4f }, wordsW)
        drawLayout(canvas, wordsLayout, boxLeft + pad, bankDeclTop + 13.5f)

        val panY = max(bankDeclTop + 34f, bankDeclTop + 16f + wordsLayout.height + 6f)
        canvas.drawText("Company's PAN", boxLeft + pad, panY, smallPaint)
        canvas.drawText(":  ${seller.pan}", boxLeft + 92f, panY, smallBoldPaint.apply { textSize = 8.1f })

        val declLabelY = panY + 13f
        val declTitlePaint = TextPaint(smallPaint).apply { isUnderlineText = true; textSize = 7.6f }
        canvas.drawText("Declaration", boxLeft + pad, declLabelY, declTitlePaint)
        val declLayout = makeLayout(seller.declarationText, smallPaint.apply { textSize = 7.4f }, wordsW)
        drawLayout(canvas, declLayout, boxLeft + pad, declLabelY + 3f)

        // Right-aligned Company's Bank Details (with spelling fixed: "Bank Name")
        var bky = bankDeclTop + 22f
        canvas.drawText("Company's Bank Details", bankLeftX, bky, smallPaint.apply { textSize = 7.8f })
        bky += 11f
        val bankRows = listOf(
            "A/C Holder" to seller.accountHolder,
            "Bank Name" to seller.bankName,
            "A/C No." to seller.accountNumber,
            "IFS Code" to seller.ifscCode,
            "Branch" to seller.branch
        )
        bankRows.forEach { (label, value) ->
            canvas.drawText(label, bankLeftX, bky, smallPaint.apply { textSize = 7.6f })
            canvas.drawText(": $value", bankLeftX + 50f, bky, smallBoldPaint.apply { textSize = 7.8f })
            bky += 10.2f
        }

        // ============================================================
        // 5. SIGNATURE BOXES
        // ============================================================
        canvas.drawLine(boxLeft, sigTop, boxRight, sigTop, borderPaint)
        val sigSplitX = boxLeft + TABLE_WIDTH * 0.50f
        canvas.drawLine(sigSplitX, sigTop, sigSplitX, boxBottom, thinBorderPaint)

        canvas.drawText("Customer's Seal and Signature", boxLeft + pad, sigTop + 11f, smallPaint.apply { textSize = 7.8f })
        canvas.drawText(
            seller.signatoryTitle,
            boxRight - pad,
            sigTop + 11f,
            TextPaint(smallBoldPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 8.0f }
        )
        canvas.drawText(
            seller.signatorySubtitle,
            boxRight - pad,
            boxBottom - 6f,
            TextPaint(smallPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 7.8f }
        )

        // ============================================================
        // 6. CENTERED FOOTER BELOW OUTER BOX
        // ============================================================
        canvas.drawText(seller.jurisdictionFooter, PAGE_WIDTH / 2f, boxBottom + 12f, footerBoldPaint)
        canvas.drawText(seller.disclaimerFooter, PAGE_WIDTH / 2f, boxBottom + 23f, footerPaint)
    }

    private fun calculateTaxRowsHeight(calc: InvoiceCalculation): Float {
        val rows = if (calc.isSingleGstRate) {
            if (calc.isIntraState) 3 else 2
        } else {
            1 + calc.taxSlabs.size * (if (calc.isIntraState) 2 else 1)
        }
        val roundRow = if (kotlin.math.abs(calc.roundOff) >= 0.005) 1 else 0
        return (rows + roundRow) * 12f + 10f
    }

    private fun makeLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        val safeW = width.coerceAtLeast(10)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1.2f, 1.0f)
            .setIncludePad(false)
            .build()
    }

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun loadLogoBitmap(context: Context): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeResource(context.resources, R.drawable.mpp_logo, opts)
        } catch (_: Exception) {
            null
        }
    }
}
