package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class RateInputMode {
    PER_PIECE,
    EXCL,
    INCL
}

enum class DateFormatStyle(val label: String, val pattern: String) {
    LONG("DD-MMMM-YY", "dd-MMMM-yy"),
    SHORT("DD-MMM-YY", "dd-MMM-yy")
}

data class SellerProfile(
    val businessName: String = "MAA PRINTING AND PUBLICATION",
    val address: String = "Swahid Bakori, Mazgaon, Tezpur - 784001",
    val gstin: String = "18BXBPR0111C1Z4",
    val stateName: String = "Assam",
    val stateCode: String = "18",
    val email: String = "maaprintingandpublication@gmail.com",
    val phone: String = "+91 91270 87062",
    val pan: String = "BXBPR0111C",
    val accountHolder: String = "TAPAN RABHA",
    val bankName: String = "CANARA BANK",
    val accountNumber: String = "125009550298",
    val ifscCode: String = "CNRB0003483",
    val branch: String = "TEZPUR BRANCH",
    val signatoryTitle: String = "for MAA PRINTING AND PUBLICATION",
    val signatorySubtitle: String = "Authorised Signatory",
    val jurisdictionFooter: String = "SUBJECT TO TEZPUR JURISDICTION",
    val disclaimerFooter: String = "This is a Computer Generated Invoice",
    val declarationText: String = "We declare that this invoice shows the actual price of the goods described and that all particulars are true and correct.",
    val invoicePrefix: String = "MPP/",
    val nextInvoiceSeq: Int = 111,
    val seqPadding: Int = 4,
    val defaultGstRate: Double = 18.0,
    val dateFormatStyle: String = DateFormatStyle.SHORT.name,
    val showLogoOnInvoice: Boolean = true
) {
    fun formattedNextInvoiceNo(): String {
        val padded = nextInvoiceSeq.toString().padStart(seqPadding.coerceAtLeast(1), '0')
        return "$invoicePrefix$padded"
    }

    fun resolveDatePattern(): String {
        return DateFormatStyle.entries.firstOrNull { it.name == dateFormatStyle }?.pattern
            ?: DateFormatStyle.SHORT.pattern
    }
}

data class LineItem(
    val id: String = UUID.randomUUID().toString(),
    val description: String = "",
    val hsnSac: String = "",
    val quantityText: String = "1",
    val pricePerPieceText: String = "",
    val rateExclText: String = "",
    val rateInclText: String = "",
    val unit: String = "pcs",
    val gstRate: Double = 18.0,
    val inputMode: RateInputMode = RateInputMode.PER_PIECE
) {
    val quantity: Double get() = quantityText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val pricePerPiece: Double get() = pricePerPieceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val rateExcl: Double get() = rateExclText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val rateIncl: Double get() = rateInclText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
}

data class TaxSlabSummary(
    val gstRate: Double,
    val taxableAmount: Double,
    val cgstRate: Double,
    val cgstAmount: Double,
    val sgstRate: Double,
    val sgstAmount: Double,
    val igstRate: Double,
    val igstAmount: Double
)

data class ComputedLineItem(
    val item: LineItem,
    val slNo: Int,
    val quantity: Double,
    val pricePerPiece: Double,
    val rateExcl: Double,
    val rateIncl: Double,
    val taxableAmount: Double,
    val gstRate: Double,
    val taxAmount: Double,
    val totalWithTax: Double
)

data class InvoiceCalculation(
    val lineItems: List<ComputedLineItem>,
    val totalQuantity: Double,
    val taxableSubtotal: Double,
    val isIntraState: Boolean,
    val sellerStateCode: String,
    val buyerStateCode: String,
    val cgstTotal: Double,
    val sgstTotal: Double,
    val igstTotal: Double,
    val totalTax: Double,
    val rawGrandTotal: Double,
    val roundOff: Double,
    val grandTotal: Double,
    val amountInWords: String,
    val taxSlabs: List<TaxSlabSummary>,
    val isSingleGstRate: Boolean,
    val singleGstRate: Double
)

data class InvoiceDraft(
    val savedId: Long? = null,
    val invoiceNumber: String = "MPP/0111",
    val invoiceDate: String = GstCalculator.todayFormatted(DateFormatStyle.SHORT.pattern),
    val copyType: String = BillingConstants.COPY_TYPES.first(),
    val deliveryNote: String = "",
    val dispatchDocNo: String = "",
    val deliveryNoteDate: String = "",
    val dispatchedThrough: String = "",
    val destination: String = "",
    val buyerName: String = "",
    val buyerAddress: String = "",
    val buyerGstin: String = "",
    val buyerStateName: String = "Assam",
    val buyerStateCode: String = "18",
    val invoiceGstRate: Double = 18.0,
    val usePerItemGst: Boolean = false,
    val enableRoundOff: Boolean = true,
    val items: List<LineItem> = listOf(LineItem(gstRate = 18.0)),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_invoices")
data class SavedInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String,
    val invoiceDate: String,
    val copyType: String,
    val deliveryNote: String,
    val dispatchDocNo: String,
    val deliveryNoteDate: String,
    val dispatchedThrough: String,
    val destination: String,
    val buyerName: String,
    val buyerAddress: String,
    val buyerGstin: String,
    val buyerStateName: String,
    val buyerStateCode: String,
    val invoiceGstRate: Double,
    val usePerItemGst: Boolean,
    val enableRoundOff: Boolean,
    val itemsJson: String,
    val taxableSubtotal: Double,
    val totalTax: Double,
    val grandTotal: Double,
    val isIntraState: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "saved_customers")
data class SavedCustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val address: String,
    val gstin: String,
    val stateName: String,
    val stateCode: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "seller_settings")
data class SellerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String,
    val address: String,
    val gstin: String,
    val stateName: String,
    val stateCode: String,
    val email: String,
    val phone: String,
    val pan: String,
    val accountHolder: String,
    val bankName: String,
    val accountNumber: String,
    val ifscCode: String,
    val branch: String,
    val signatoryTitle: String,
    val signatorySubtitle: String,
    val jurisdictionFooter: String,
    val disclaimerFooter: String,
    val declarationText: String,
    val invoicePrefix: String,
    val nextInvoiceSeq: Int,
    val seqPadding: Int,
    val defaultGstRate: Double,
    val dateFormatStyle: String,
    val showLogoOnInvoice: Boolean
)

fun SellerSettingsEntity.toProfile(): SellerProfile = SellerProfile(
    businessName = businessName,
    address = address,
    gstin = gstin,
    stateName = stateName,
    stateCode = stateCode,
    email = email,
    phone = phone,
    pan = pan,
    accountHolder = accountHolder,
    bankName = bankName,
    accountNumber = accountNumber,
    ifscCode = ifscCode,
    branch = branch,
    signatoryTitle = signatoryTitle,
    signatorySubtitle = signatorySubtitle,
    jurisdictionFooter = jurisdictionFooter,
    disclaimerFooter = disclaimerFooter,
    declarationText = declarationText,
    invoicePrefix = invoicePrefix,
    nextInvoiceSeq = nextInvoiceSeq,
    seqPadding = seqPadding,
    defaultGstRate = defaultGstRate,
    dateFormatStyle = dateFormatStyle,
    showLogoOnInvoice = showLogoOnInvoice
)

fun SellerProfile.toEntity(): SellerSettingsEntity = SellerSettingsEntity(
    id = 1,
    businessName = businessName,
    address = address,
    gstin = gstin,
    stateName = stateName,
    stateCode = stateCode,
    email = email,
    phone = phone,
    pan = pan,
    accountHolder = accountHolder,
    bankName = bankName,
    accountNumber = accountNumber,
    ifscCode = ifscCode,
    branch = branch,
    signatoryTitle = signatoryTitle,
    signatorySubtitle = signatorySubtitle,
    jurisdictionFooter = jurisdictionFooter,
    disclaimerFooter = disclaimerFooter,
    declarationText = declarationText,
    invoicePrefix = invoicePrefix,
    nextInvoiceSeq = nextInvoiceSeq,
    seqPadding = seqPadding,
    defaultGstRate = defaultGstRate,
    dateFormatStyle = dateFormatStyle,
    showLogoOnInvoice = showLogoOnInvoice
)
