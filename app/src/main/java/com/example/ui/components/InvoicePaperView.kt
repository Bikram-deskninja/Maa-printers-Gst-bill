package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GstCalculator
import com.example.data.InvoiceCalculation
import com.example.data.InvoiceDraft
import com.example.data.SellerProfile
import com.example.ui.theme.InvoiceInk
import com.example.ui.theme.InvoicePaper

/**
 * Crisp, authentic Tally-style A4 portrait Tax Invoice sheet rendered inside Compose.
 * Always renders black ink on pure white paper regardless of app dark/light theme.
 */
@Composable
fun InvoicePaperView(
    draft: InvoiceDraft,
    seller: SellerProfile,
    calc: InvoiceCalculation,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(595f / 842f),
        color = InvoicePaper,
        shadowElevation = 6.dp,
        border = BorderStroke(0.5.dp, Color(0xFFCBD5E1))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(InvoicePaper)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Top Header above outer border
            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp)) {
                Text(
                    text = "TAX INVOICE",
                    color = InvoiceInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
                Text(
                    text = draft.copyType,
                    color = InvoiceInk,
                    fontSize = 6.2.sp,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            // Main Outer Border Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(0.9.dp, InvoiceInk)
            ) {
                // ============================================
                // 1. TOP 2-COLUMN GRID (Seller/Buyer + Meta)
                // ============================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Left column: Seller + Buyer
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        // Seller Box
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 5.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            if (seller.showLogoOnInvoice) {
                                Image(
                                    painter = painterResource(id = R.drawable.mpp_logo),
                                    contentDescription = stringResource(R.string.cd_company_logo),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .padding(end = 4.dp, top = 1.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = seller.businessName,
                                    color = InvoiceInk,
                                    fontSize = 7.4.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 9.sp
                                )
                                Text(
                                    text = seller.address,
                                    color = InvoiceInk,
                                    fontSize = 6.4.sp,
                                    lineHeight = 8.sp
                                )
                                if (seller.gstin.isNotBlank()) {
                                    Text(
                                        text = "GSTIN : ${seller.gstin}",
                                        color = InvoiceInk,
                                        fontSize = 6.4.sp,
                                        lineHeight = 8.sp
                                    )
                                }
                                Text(
                                    text = "State Name : ${seller.stateName}, Code : ${seller.stateCode}",
                                    color = InvoiceInk,
                                    fontSize = 6.4.sp,
                                    lineHeight = 8.sp
                                )
                                if (seller.email.isNotBlank()) {
                                    Text(
                                        text = "Email : ${seller.email}",
                                        color = InvoiceInk,
                                        fontSize = 6.0.sp,
                                        lineHeight = 7.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (seller.phone.isNotBlank()) {
                                    Text(
                                        text = "Ph : ${seller.phone}",
                                        color = InvoiceInk,
                                        fontSize = 6.1.sp,
                                        lineHeight = 7.5.sp
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.6.dp, color = InvoiceInk)

                        // Buyer Box
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 5.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Buyer (Bill to)",
                                color = InvoiceInk,
                                fontSize = 6.1.sp,
                                lineHeight = 7.5.sp
                            )
                            Text(
                                text = draft.buyerName.ifBlank { "—" },
                                color = InvoiceInk,
                                fontSize = 7.4.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 9.sp
                            )
                            if (draft.buyerAddress.isNotBlank()) {
                                Text(
                                    text = draft.buyerAddress,
                                    color = InvoiceInk,
                                    fontSize = 6.4.sp,
                                    lineHeight = 8.sp
                                )
                            }
                            if (draft.buyerGstin.isNotBlank()) {
                                Text(
                                    text = "GSTIN : ${draft.buyerGstin.uppercase()}",
                                    color = InvoiceInk,
                                    fontSize = 6.4.sp,
                                    lineHeight = 8.sp
                                )
                            }
                            Text(
                                text = "State Name : ${draft.buyerStateName}, Code : ${draft.buyerStateCode}",
                                color = InvoiceInk,
                                fontSize = 6.4.sp,
                                lineHeight = 8.sp
                            )
                        }
                    }

                    VerticalDivider(thickness = 0.8.dp, color = InvoiceInk)

                    // Right column: Invoice / Dispatch Meta Grid
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        MetaGridRow("Invoice No.", draft.invoiceNumber, "Dated", draft.invoiceDate)
                        MetaGridRow("Delivery Note", draft.deliveryNote, "", "")
                        MetaGridRow("Dispatch Doc No.", draft.dispatchDocNo, "Delivery Note Date", draft.deliveryNoteDate)
                        MetaGridRow("Dispatched through", draft.dispatchedThrough, "Destination", draft.destination)
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                HorizontalDivider(thickness = 0.85.dp, color = InvoiceInk)

                // ============================================
                // 2. ITEM TABLE HEADER
                // ============================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderCell("Sl\nNo.", 0.048f)
                    TableVDivider()
                    HeaderCell("Description of Goods", 0.342f)
                    TableVDivider()
                    HeaderCell("Quantity", 0.085f)
                    TableVDivider()
                    HeaderCell("Price /\npc", 0.105f)
                    TableVDivider()
                    HeaderCell("Rate\n(incl. of Tax)", 0.115f)
                    TableVDivider()
                    HeaderCell("Rate", 0.110f)
                    TableVDivider()
                    HeaderCell("per", 0.055f)
                    TableVDivider()
                    HeaderCell("Amount", 0.140f)
                }

                HorizontalDivider(thickness = 0.85.dp, color = InvoiceInk)

                // ============================================
                // 3. FULL-HEIGHT ITEM TABLE BODY
                // ============================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    // Column 1: Sl No.
                    Column(
                        modifier = Modifier.weight(0.048f).fillMaxHeight().padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        calc.lineItems.forEach { item ->
                            Text(
                                text = item.slNo.toString(),
                                color = InvoiceInk,
                                fontSize = 6.2.sp,
                                lineHeight = 9.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    TableVDivider()

                    // Column 2: Description of Goods + OUTPUT GST labels
                    Column(
                        modifier = Modifier.weight(0.342f).fillMaxHeight().padding(horizontal = 3.dp, vertical = 4.dp)
                    ) {
                        calc.lineItems.forEach { line ->
                            Text(
                                text = line.item.description.ifBlank { "Item ${line.slNo}" },
                                color = InvoiceInk,
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 8.5.sp
                            )
                            if (line.item.hsnSac.isNotBlank()) {
                                Text(
                                    text = "HSN/SAC: ${line.item.hsnSac}",
                                    color = InvoiceInk,
                                    fontSize = 5.3.sp,
                                    lineHeight = 7.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        // Placeholder row height for subtotal hairline alignment
                        Text(text = " ", fontSize = 6.3.sp, lineHeight = 8.5.sp)
                        if (calc.isSingleGstRate) {
                            if (calc.isIntraState) {
                                val half = GstCalculator.formatPercent(calc.singleGstRate / 2.0)
                                TaxLabelText("OUTPUT CGST @ $half%")
                                TaxLabelText("OUTPUT SGST @ $half%")
                            } else {
                                TaxLabelText("OUTPUT IGST @ ${GstCalculator.formatPercent(calc.singleGstRate)}%")
                            }
                        } else {
                            calc.taxSlabs.forEach { slab ->
                                if (calc.isIntraState) {
                                    TaxLabelText("OUTPUT CGST @ ${GstCalculator.formatPercent(slab.cgstRate)}%")
                                    TaxLabelText("OUTPUT SGST @ ${GstCalculator.formatPercent(slab.sgstRate)}%")
                                } else {
                                    TaxLabelText("OUTPUT IGST @ ${GstCalculator.formatPercent(slab.igstRate)}%")
                                }
                            }
                        }
                        if (kotlin.math.abs(calc.roundOff) >= 0.005) {
                            Text(
                                text = "Round Off",
                                color = InvoiceInk,
                                fontSize = 6.0.sp,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    TableVDivider()

                    // Column 3: Quantity
                    Column(
                        modifier = Modifier.weight(0.085f).fillMaxHeight().padding(horizontal = 2.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        calc.lineItems.forEach { line ->
                            Text(
                                text = GstCalculator.formatQuantity(line.quantity),
                                color = InvoiceInk,
                                fontSize = 6.2.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 9.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    TableVDivider()

                    // Column 4: Price per piece
                    Column(
                        modifier = Modifier.weight(0.105f).fillMaxHeight().padding(horizontal = 2.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        calc.lineItems.forEach { line ->
                            Text(
                                text = GstCalculator.formatRate(line.pricePerPiece),
                                color = InvoiceInk,
                                fontSize = 6.1.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 9.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    TableVDivider()

                    // Column 5: Rate (incl. of Tax)
                    Column(
                        modifier = Modifier.weight(0.115f).fillMaxHeight().padding(horizontal = 2.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        calc.lineItems.forEach { line ->
                            Text(
                                text = GstCalculator.formatRate(line.rateIncl),
                                color = InvoiceInk,
                                fontSize = 6.1.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 9.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    TableVDivider()

                    // Column 6: Rate (excl. of Tax)
                    Column(
                        modifier = Modifier.weight(0.110f).fillMaxHeight().padding(horizontal = 2.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        calc.lineItems.forEach { line ->
                            Text(
                                text = GstCalculator.formatRate(line.rateExcl),
                                color = InvoiceInk,
                                fontSize = 6.1.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 9.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    TableVDivider()

                    // Column 7: per (unit)
                    Column(
                        modifier = Modifier.weight(0.055f).fillMaxHeight().padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        calc.lineItems.forEach { line ->
                            Text(
                                text = line.item.unit,
                                color = InvoiceInk,
                                fontSize = 5.7.sp,
                                lineHeight = 9.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    TableVDivider()

                    // Column 7: Amount
                    Column(
                        modifier = Modifier.weight(0.140f).fillMaxHeight().padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        calc.lineItems.forEach { line ->
                            Text(
                                text = GstCalculator.formatRate(line.taxableAmount),
                                color = InvoiceInk,
                                fontSize = 6.3.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 9.sp,
                                modifier = Modifier.padding(end = 2.dp, bottom = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        HorizontalDivider(thickness = 0.6.dp, color = InvoiceInk)
                        Text(
                            text = GstCalculator.formatRate(calc.taxableSubtotal),
                            color = InvoiceInk,
                            fontSize = 6.3.sp,
                            lineHeight = 8.5.sp,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        if (calc.isSingleGstRate) {
                            if (calc.isIntraState) {
                                AmountValueText(GstCalculator.formatRate(calc.cgstTotal))
                                AmountValueText(GstCalculator.formatRate(calc.sgstTotal))
                            } else {
                                AmountValueText(GstCalculator.formatRate(calc.igstTotal))
                            }
                        } else {
                            calc.taxSlabs.forEach { slab ->
                                if (calc.isIntraState) {
                                    AmountValueText(GstCalculator.formatRate(slab.cgstAmount))
                                    AmountValueText(GstCalculator.formatRate(slab.sgstAmount))
                                } else {
                                    AmountValueText(GstCalculator.formatRate(slab.igstAmount))
                                }
                            }
                        }
                        if (kotlin.math.abs(calc.roundOff) >= 0.005) {
                            val sign = if (calc.roundOff > 0) "+" else "-"
                            Text(
                                text = "$sign${GstCalculator.formatRate(kotlin.math.abs(calc.roundOff))}",
                                color = InvoiceInk,
                                fontSize = 6.0.sp,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                // ============================================
                // 4. BOTTOM TOTAL ROW
                // ============================================
                HorizontalDivider(thickness = 0.85.dp, color = InvoiceInk)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.weight(0.048f))
                    TableVDivider()
                    Text(
                        text = "Total",
                        color = InvoiceInk,
                        fontSize = 6.8.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.342f).padding(end = 4.dp)
                    )
                    TableVDivider()
                    Text(
                        text = GstCalculator.formatQuantity(calc.totalQuantity),
                        color = InvoiceInk,
                        fontSize = 6.6.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.085f).padding(end = 2.dp)
                    )
                    TableVDivider()
                    Spacer(modifier = Modifier.weight(0.105f))
                    TableVDivider()
                    Spacer(modifier = Modifier.weight(0.115f))
                    TableVDivider()
                    Spacer(modifier = Modifier.weight(0.110f))
                    TableVDivider()
                    Spacer(modifier = Modifier.weight(0.055f))
                    TableVDivider()
                    Text(
                        text = "₹ ${GstCalculator.formatAmount(calc.grandTotal)}",
                        color = InvoiceInk,
                        fontSize = 7.2.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.weight(0.140f).padding(end = 2.dp)
                    )
                }

                // ============================================
                // 5. AMOUNT IN WORDS, PAN, DECLARATION & BANK
                // ============================================
                HorizontalDivider(thickness = 0.85.dp, color = InvoiceInk)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(0.56f)) {
                            Text(
                                text = "Amount Chargeable (in words)",
                                color = InvoiceInk,
                                fontSize = 6.0.sp,
                                lineHeight = 7.5.sp
                            )
                            Text(
                                text = calc.amountInWords,
                                color = InvoiceInk,
                                fontSize = 6.8.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 8.5.sp
                            )
                        }
                        Text(
                            text = "E.&O.E",
                            color = InvoiceInk,
                            fontSize = 6.0.sp,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.44f)
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left: PAN + Declaration
                        Column(modifier = Modifier.weight(0.55f).padding(end = 6.dp)) {
                            Row {
                                Text(
                                    text = "Company's PAN",
                                    color = InvoiceInk,
                                    fontSize = 6.1.sp,
                                    modifier = Modifier.width(56.dp)
                                )
                                Text(
                                    text = ": ${seller.pan}",
                                    color = InvoiceInk,
                                    fontSize = 6.3.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Declaration",
                                color = InvoiceInk,
                                fontSize = 6.1.sp,
                                textDecoration = TextDecoration.Underline,
                                lineHeight = 7.5.sp
                            )
                            Text(
                                text = seller.declarationText,
                                color = InvoiceInk,
                                fontSize = 5.9.sp,
                                lineHeight = 7.5.sp
                            )
                        }

                        // Right: Company's Bank Details ("Bank Name" spelled correctly)
                        Column(modifier = Modifier.weight(0.45f)) {
                            Text(
                                text = "Company's Bank Details",
                                color = InvoiceInk,
                                fontSize = 6.1.sp,
                                lineHeight = 7.5.sp
                            )
                            BankDetailRow("A/C Holder", seller.accountHolder)
                            BankDetailRow("Bank Name", seller.bankName)
                            BankDetailRow("A/C No.", seller.accountNumber)
                            BankDetailRow("IFS Code", seller.ifscCode)
                            BankDetailRow("Branch", seller.branch)
                        }
                    }
                }

                // ============================================
                // 6. SIGNATURE BOXES
                // ============================================
                HorizontalDivider(thickness = 0.85.dp, color = InvoiceInk)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Customer's Seal and Signature",
                            color = InvoiceInk,
                            fontSize = 6.1.sp,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                    }
                    VerticalDivider(thickness = 0.6.dp, color = InvoiceInk)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = seller.signatoryTitle,
                            color = InvoiceInk,
                            fontSize = 6.3.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                        Text(
                            text = seller.signatorySubtitle,
                            color = InvoiceInk,
                            fontSize = 6.1.sp,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            }

            // Footer below outer border
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = seller.jurisdictionFooter,
                color = InvoiceInk,
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = seller.disclaimerFooter,
                color = InvoiceInk,
                fontSize = 6.0.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MetaGridRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(21.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 3.dp, vertical = 1.5.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if (leftLabel.isNotEmpty()) {
                    Text(
                        text = leftLabel,
                        color = InvoiceInk,
                        fontSize = 5.7.sp,
                        lineHeight = 6.8.sp,
                        maxLines = 1
                    )
                }
                if (leftValue.isNotEmpty()) {
                    Text(
                        text = leftValue,
                        color = InvoiceInk,
                        fontSize = 6.3.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 7.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            VerticalDivider(thickness = 0.6.dp, color = InvoiceInk)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 3.dp, vertical = 1.5.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if (rightLabel.isNotEmpty()) {
                    Text(
                        text = rightLabel,
                        color = InvoiceInk,
                        fontSize = 5.7.sp,
                        lineHeight = 6.8.sp,
                        maxLines = 1
                    )
                }
                if (rightValue.isNotEmpty()) {
                    Text(
                        text = rightValue,
                        color = InvoiceInk,
                        fontSize = 6.3.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 7.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.6.dp, color = InvoiceInk)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderCell(text: String, weight: Float) {
    Box(
        modifier = Modifier
            .weight(weight)
            .padding(vertical = 3.dp, horizontal = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = InvoiceInk,
            fontSize = 5.9.sp,
            lineHeight = 7.2.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TableVDivider() {
    VerticalDivider(
        modifier = Modifier.fillMaxHeight(),
        thickness = 0.6.dp,
        color = InvoiceInk
    )
}

@Composable
private fun TaxLabelText(text: String) {
    Text(
        text = text,
        color = InvoiceInk,
        fontSize = 6.3.sp,
        fontWeight = FontWeight.Bold,
        fontStyle = FontStyle.Italic,
        textAlign = TextAlign.End,
        lineHeight = 8.5.sp,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AmountValueText(text: String) {
    Text(
        text = text,
        color = InvoiceInk,
        fontSize = 6.3.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 8.5.sp,
        modifier = Modifier.padding(end = 2.dp)
    )
}

@Composable
private fun BankDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = InvoiceInk,
            fontSize = 5.8.sp,
            lineHeight = 7.2.sp,
            modifier = Modifier.width(34.dp)
        )
        Text(
            text = ": $value",
            color = InvoiceInk,
            fontSize = 5.9.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 7.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
