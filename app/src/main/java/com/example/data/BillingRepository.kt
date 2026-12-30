package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BillingRepository(
    private val invoiceDao: InvoiceDao,
    private val customerDao: CustomerDao,
    private val settingsDao: SettingsDao
) {
    val invoicesFlow: Flow<List<SavedInvoiceEntity>> = invoiceDao.observeAll()
    val customersFlow: Flow<List<SavedCustomerEntity>> = customerDao.observeAll()
    val sellerProfileFlow: Flow<SellerProfile> = settingsDao.observe()
        .map { it?.toProfile() ?: SellerProfile() }

    suspend fun ensureDefaults() = withContext(Dispatchers.IO) {
        if (settingsDao.getOnce() == null) {
            settingsDao.upsert(SellerProfile().toEntity())
        }
    }

    suspend fun getSellerProfile(): SellerProfile = withContext(Dispatchers.IO) {
        settingsDao.getOnce()?.toProfile() ?: SellerProfile().also {
            settingsDao.upsert(it.toEntity())
        }
    }

    suspend fun saveSellerProfile(profile: SellerProfile) = withContext(Dispatchers.IO) {
        settingsDao.upsert(profile.toEntity())
    }

    /**
     * Saves an invoice draft. If it's a brand-new invoice (savedId == null),
     * increments the stored invoice sequence counter automatically.
     * Returns Pair(savedRowId, updatedSellerProfile).
     */
    suspend fun saveInvoice(draft: InvoiceDraft, profile: SellerProfile): Pair<Long, SellerProfile> =
        withContext(Dispatchers.IO) {
            val calc = GstCalculator.calculate(draft, profile.stateCode)
            val now = System.currentTimeMillis()
            val entity = SavedInvoiceEntity(
                id = draft.savedId ?: 0L,
                invoiceNumber = draft.invoiceNumber.trim(),
                invoiceDate = draft.invoiceDate.trim(),
                copyType = draft.copyType,
                deliveryNote = draft.deliveryNote.trim(),
                dispatchDocNo = draft.dispatchDocNo.trim(),
                deliveryNoteDate = draft.deliveryNoteDate.trim(),
                dispatchedThrough = draft.dispatchedThrough.trim(),
                destination = draft.destination.trim(),
                buyerName = draft.buyerName.trim(),
                buyerAddress = draft.buyerAddress.trim(),
                buyerGstin = draft.buyerGstin.trim().uppercase(),
                buyerStateName = draft.buyerStateName.trim(),
                buyerStateCode = draft.buyerStateCode.trim(),
                invoiceGstRate = draft.invoiceGstRate,
                usePerItemGst = draft.usePerItemGst,
                enableRoundOff = draft.enableRoundOff,
                itemsJson = encodeItems(draft.items),
                taxableSubtotal = calc.taxableSubtotal,
                totalTax = calc.totalTax,
                grandTotal = calc.grandTotal,
                isIntraState = calc.isIntraState,
                updatedAt = now
            )
            val savedId = invoiceDao.upsert(entity)

            var updatedProfile = profile
            if (draft.savedId == null) {
                val parsed = GstCalculator.parseInvoiceSequence(draft.invoiceNumber)
                if (parsed != null) {
                    val (prefix, seq, pad) = parsed
                    val nextSeq = if (prefix == profile.invoicePrefix) {
                        maxOf(profile.nextInvoiceSeq, seq) + 1
                    } else {
                        seq + 1
                    }
                    updatedProfile = profile.copy(
                        invoicePrefix = prefix,
                        nextInvoiceSeq = nextSeq,
                        seqPadding = maxOf(pad, 3)
                    )
                } else {
                    updatedProfile = profile.copy(nextInvoiceSeq = profile.nextInvoiceSeq + 1)
                }
                settingsDao.upsert(updatedProfile.toEntity())
            }
            savedId to updatedProfile
        }

    suspend fun deleteInvoice(id: Long) = withContext(Dispatchers.IO) {
        invoiceDao.deleteById(id)
    }

    suspend fun saveCustomer(
        name: String,
        address: String,
        gstin: String,
        stateName: String,
        stateCode: String
    ): Long = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val existing = customerDao.findByName(cleanName)
        val entity = SavedCustomerEntity(
            id = existing?.id ?: 0L,
            name = cleanName,
            address = address.trim(),
            gstin = gstin.trim().uppercase(),
            stateName = stateName.trim(),
            stateCode = stateCode.trim(),
            updatedAt = System.currentTimeMillis()
        )
        customerDao.upsert(entity)
    }

    suspend fun deleteCustomer(id: Long) = withContext(Dispatchers.IO) {
        customerDao.deleteById(id)
    }

    fun entityToDraft(entity: SavedInvoiceEntity): InvoiceDraft {
        return InvoiceDraft(
            savedId = entity.id,
            invoiceNumber = entity.invoiceNumber,
            invoiceDate = entity.invoiceDate,
            copyType = entity.copyType,
            deliveryNote = entity.deliveryNote,
            dispatchDocNo = entity.dispatchDocNo,
            deliveryNoteDate = entity.deliveryNoteDate,
            dispatchedThrough = entity.dispatchedThrough,
            destination = entity.destination,
            buyerName = entity.buyerName,
            buyerAddress = entity.buyerAddress,
            buyerGstin = entity.buyerGstin,
            buyerStateName = entity.buyerStateName,
            buyerStateCode = entity.buyerStateCode,
            invoiceGstRate = entity.invoiceGstRate,
            usePerItemGst = entity.usePerItemGst,
            enableRoundOff = entity.enableRoundOff,
            items = decodeItems(entity.itemsJson).ifEmpty { listOf(LineItem(gstRate = entity.invoiceGstRate)) },
            updatedAt = entity.updatedAt
        )
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val profile = getSellerProfile()
        val invoices = invoiceDao.getAllOnce()
        val customers = customerDao.getAllOnce()

        val root = JSONObject().apply {
            put("app", "MPP GST Billing")
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())
            put("seller", JSONObject().apply {
                put("businessName", profile.businessName)
                put("address", profile.address)
                put("gstin", profile.gstin)
                put("stateName", profile.stateName)
                put("stateCode", profile.stateCode)
                put("email", profile.email)
                put("phone", profile.phone)
                put("pan", profile.pan)
                put("accountHolder", profile.accountHolder)
                put("bankName", profile.bankName)
                put("accountNumber", profile.accountNumber)
                put("ifscCode", profile.ifscCode)
                put("branch", profile.branch)
                put("signatoryTitle", profile.signatoryTitle)
                put("signatorySubtitle", profile.signatorySubtitle)
                put("jurisdictionFooter", profile.jurisdictionFooter)
                put("disclaimerFooter", profile.disclaimerFooter)
                put("declarationText", profile.declarationText)
                put("invoicePrefix", profile.invoicePrefix)
                put("nextInvoiceSeq", profile.nextInvoiceSeq)
                put("seqPadding", profile.seqPadding)
                put("defaultGstRate", profile.defaultGstRate)
                put("dateFormatStyle", profile.dateFormatStyle)
                put("showLogoOnInvoice", profile.showLogoOnInvoice)
            })
            put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("name", c.name)
                        put("address", c.address)
                        put("gstin", c.gstin)
                        put("stateName", c.stateName)
                        put("stateCode", c.stateCode)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })
            put("invoices", JSONArray().apply {
                invoices.forEach { inv ->
                    put(JSONObject().apply {
                        put("invoiceNumber", inv.invoiceNumber)
                        put("invoiceDate", inv.invoiceDate)
                        put("copyType", inv.copyType)
                        put("deliveryNote", inv.deliveryNote)
                        put("dispatchDocNo", inv.dispatchDocNo)
                        put("deliveryNoteDate", inv.deliveryNoteDate)
                        put("dispatchedThrough", inv.dispatchedThrough)
                        put("destination", inv.destination)
                        put("buyerName", inv.buyerName)
                        put("buyerAddress", inv.buyerAddress)
                        put("buyerGstin", inv.buyerGstin)
                        put("buyerStateName", inv.buyerStateName)
                        put("buyerStateCode", inv.buyerStateCode)
                        put("invoiceGstRate", inv.invoiceGstRate)
                        put("usePerItemGst", inv.usePerItemGst)
                        put("enableRoundOff", inv.enableRoundOff)
                        put("items", JSONArray(inv.itemsJson))
                        put("taxableSubtotal", inv.taxableSubtotal)
                        put("totalTax", inv.totalTax)
                        put("grandTotal", inv.grandTotal)
                        put("isIntraState", inv.isIntraState)
                        put("updatedAt", inv.updatedAt)
                    })
                }
            })
        }
        root.toString(2)
    }

    data class ImportResult(val invoicesImported: Int, val customersImported: Int)

    suspend fun importBackupJson(rawJson: String): ImportResult = withContext(Dispatchers.IO) {
        val root = JSONObject(rawJson)
        val defaults = SellerProfile()
        val sellerObj = root.optJSONObject("seller")
        if (sellerObj != null) {
            val restored = SellerProfile(
                businessName = sellerObj.optString("businessName", defaults.businessName),
                address = sellerObj.optString("address", defaults.address),
                gstin = sellerObj.optString("gstin", defaults.gstin),
                stateName = sellerObj.optString("stateName", defaults.stateName),
                stateCode = sellerObj.optString("stateCode", defaults.stateCode),
                email = sellerObj.optString("email", defaults.email),
                phone = sellerObj.optString("phone", defaults.phone),
                pan = sellerObj.optString("pan", defaults.pan),
                accountHolder = sellerObj.optString("accountHolder", defaults.accountHolder),
                bankName = sellerObj.optString("bankName", defaults.bankName),
                accountNumber = sellerObj.optString("accountNumber", defaults.accountNumber),
                ifscCode = sellerObj.optString("ifscCode", defaults.ifscCode),
                branch = sellerObj.optString("branch", defaults.branch),
                signatoryTitle = sellerObj.optString("signatoryTitle", defaults.signatoryTitle),
                signatorySubtitle = sellerObj.optString("signatorySubtitle", defaults.signatorySubtitle),
                jurisdictionFooter = sellerObj.optString("jurisdictionFooter", defaults.jurisdictionFooter),
                disclaimerFooter = sellerObj.optString("disclaimerFooter", defaults.disclaimerFooter),
                declarationText = sellerObj.optString("declarationText", defaults.declarationText),
                invoicePrefix = sellerObj.optString("invoicePrefix", defaults.invoicePrefix),
                nextInvoiceSeq = sellerObj.optInt("nextInvoiceSeq", defaults.nextInvoiceSeq),
                seqPadding = sellerObj.optInt("seqPadding", defaults.seqPadding),
                defaultGstRate = sellerObj.optDouble("defaultGstRate", defaults.defaultGstRate),
                dateFormatStyle = sellerObj.optString("dateFormatStyle", defaults.dateFormatStyle),
                showLogoOnInvoice = sellerObj.optBoolean("showLogoOnInvoice", defaults.showLogoOnInvoice)
            )
            settingsDao.upsert(restored.toEntity())
        }

        val currentProfile = getSellerProfile()
        var customersCount = 0
        val custArr = root.optJSONArray("customers")
        if (custArr != null) {
            for (i in 0 until custArr.length()) {
                val obj = custArr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val existing = customerDao.findByName(name)
                customerDao.upsert(
                    SavedCustomerEntity(
                        id = existing?.id ?: 0L,
                        name = name,
                        address = obj.optString("address"),
                        gstin = obj.optString("gstin"),
                        stateName = obj.optString("stateName", currentProfile.stateName),
                        stateCode = obj.optString("stateCode", currentProfile.stateCode),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                customersCount++
            }
        }

        var invoicesCount = 0
        val invArr = root.optJSONArray("invoices")
        if (invArr != null) {
            val existingByNo = invoiceDao.getAllOnce().associateBy { it.invoiceNumber }
            for (i in 0 until invArr.length()) {
                val obj = invArr.optJSONObject(i) ?: continue
                val invNo = obj.optString("invoiceNumber").trim()
                if (invNo.isEmpty()) continue
                val itemsJsonStr = obj.optJSONArray("items")?.toString()
                    ?: obj.optString("itemsJson", "[]")
                val existing = existingByNo[invNo]
                val draft = InvoiceDraft(
                    savedId = existing?.id,
                    invoiceNumber = invNo,
                    invoiceDate = obj.optString("invoiceDate", GstCalculator.todayFormatted()),
                    copyType = obj.optString("copyType", BillingConstants.COPY_TYPES.first()),
                    deliveryNote = obj.optString("deliveryNote"),
                    dispatchDocNo = obj.optString("dispatchDocNo"),
                    deliveryNoteDate = obj.optString("deliveryNoteDate"),
                    dispatchedThrough = obj.optString("dispatchedThrough"),
                    destination = obj.optString("destination"),
                    buyerName = obj.optString("buyerName"),
                    buyerAddress = obj.optString("buyerAddress"),
                    buyerGstin = obj.optString("buyerGstin"),
                    buyerStateName = obj.optString("buyerStateName", currentProfile.stateName),
                    buyerStateCode = obj.optString("buyerStateCode", currentProfile.stateCode),
                    invoiceGstRate = obj.optDouble("invoiceGstRate", 18.0),
                    usePerItemGst = obj.optBoolean("usePerItemGst", false),
                    enableRoundOff = obj.optBoolean("enableRoundOff", true),
                    items = decodeItems(itemsJsonStr)
                )
                val calc = GstCalculator.calculate(draft, currentProfile.stateCode)
                invoiceDao.upsert(
                    SavedInvoiceEntity(
                        id = existing?.id ?: 0L,
                        invoiceNumber = draft.invoiceNumber,
                        invoiceDate = draft.invoiceDate,
                        copyType = draft.copyType,
                        deliveryNote = draft.deliveryNote,
                        dispatchDocNo = draft.dispatchDocNo,
                        deliveryNoteDate = draft.deliveryNoteDate,
                        dispatchedThrough = draft.dispatchedThrough,
                        destination = draft.destination,
                        buyerName = draft.buyerName,
                        buyerAddress = draft.buyerAddress,
                        buyerGstin = draft.buyerGstin,
                        buyerStateName = draft.buyerStateName,
                        buyerStateCode = draft.buyerStateCode,
                        invoiceGstRate = draft.invoiceGstRate,
                        usePerItemGst = draft.usePerItemGst,
                        enableRoundOff = draft.enableRoundOff,
                        itemsJson = itemsJsonStr,
                        taxableSubtotal = obj.optDouble("taxableSubtotal", calc.taxableSubtotal),
                        totalTax = obj.optDouble("totalTax", calc.totalTax),
                        grandTotal = obj.optDouble("grandTotal", calc.grandTotal),
                        isIntraState = obj.optBoolean("isIntraState", calc.isIntraState),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                invoicesCount++
            }
        }
        ImportResult(invoicesImported = invoicesCount, customersImported = customersCount)
    }

    companion object {
        fun encodeItems(items: List<LineItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(JSONObject().apply {
                    put("id", item.id)
                    put("description", item.description)
                    put("hsnSac", item.hsnSac)
                    put("quantityText", item.quantityText)
                    put("pricePerPieceText", item.pricePerPieceText)
                    put("rateExclText", item.rateExclText)
                    put("rateInclText", item.rateInclText)
                    put("unit", item.unit)
                    put("gstRate", item.gstRate)
                    put("inputMode", item.inputMode.name)
                })
            }
            return arr.toString()
        }

        fun decodeItems(json: String): List<LineItem> {
            return try {
                val arr = JSONArray(json)
                val list = mutableListOf<LineItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val qtyText = obj.optString("quantityText", "1")
                    val qty = qtyText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0
                    val gstRate = obj.optDouble("gstRate", 18.0)
                    val hasPricePerPiece = obj.has("pricePerPieceText")
                    if (hasPricePerPiece) {
                        val mode = when (obj.optString("inputMode")) {
                            RateInputMode.INCL.name -> RateInputMode.INCL
                            RateInputMode.EXCL.name -> RateInputMode.EXCL
                            else -> RateInputMode.PER_PIECE
                        }
                        list.add(
                            LineItem(
                                id = obj.optString("id").ifEmpty { java.util.UUID.randomUUID().toString() },
                                description = obj.optString("description"),
                                hsnSac = obj.optString("hsnSac"),
                                quantityText = qtyText,
                                pricePerPieceText = obj.optString("pricePerPieceText"),
                                rateExclText = obj.optString("rateExclText"),
                                rateInclText = obj.optString("rateInclText"),
                                unit = obj.optString("unit", "pcs"),
                                gstRate = gstRate,
                                inputMode = mode
                            )
                        )
                    } else {
                        // Legacy record migration: old rateExclText was unit price per piece
                        val oldUnitExcl = obj.optString("rateExclText").toDoubleOrNull() ?: 0.0
                        val lineExcl = GstCalculator.round2(oldUnitExcl * qty)
                        val lineIncl = GstCalculator.exclToIncl(lineExcl, gstRate)
                        list.add(
                            LineItem(
                                id = obj.optString("id").ifEmpty { java.util.UUID.randomUUID().toString() },
                                description = obj.optString("description"),
                                hsnSac = obj.optString("hsnSac"),
                                quantityText = qtyText,
                                pricePerPieceText = obj.optString("rateExclText"),
                                rateExclText = if (lineExcl > 0.0) GstCalculator.formatPlainNumber(lineExcl) else "",
                                rateInclText = if (lineIncl > 0.0) GstCalculator.formatPlainNumber(lineIncl) else "",
                                unit = obj.optString("unit", "pcs"),
                                gstRate = gstRate,
                                inputMode = RateInputMode.PER_PIECE
                            )
                        )
                    }
                }
                list
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
