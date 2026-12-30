package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BillingConstants
import com.example.data.BillingRepository
import com.example.data.GstCalculator
import com.example.data.InvoiceCalculation
import com.example.data.InvoiceDraft
import com.example.data.LineItem
import com.example.data.RateInputMode
import com.example.data.SavedCustomerEntity
import com.example.data.SavedInvoiceEntity
import com.example.data.SellerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    CREATE,
    PREVIEW,
    HISTORY,
    SETTINGS
}

data class BillingUiState(
    val activeTab: AppTab = AppTab.CREATE,
    val draft: InvoiceDraft = InvoiceDraft(),
    val seller: SellerProfile = SellerProfile(),
    val calculation: InvoiceCalculation = GstCalculator.calculate(InvoiceDraft(), "18"),
    val savedInvoices: List<SavedInvoiceEntity> = emptyList(),
    val savedCustomers: List<SavedCustomerEntity> = emptyList(),
    val historySearchQuery: String = "",
    val snackbarMessage: String? = null,
    val isEditingSavedInvoice: Boolean = false
) {
    val filteredInvoices: List<SavedInvoiceEntity>
        get() {
            val q = historySearchQuery.trim()
            if (q.isEmpty()) return savedInvoices
            return savedInvoices.filter {
                it.invoiceNumber.contains(q, ignoreCase = true) ||
                    it.buyerName.contains(q, ignoreCase = true) ||
                    it.invoiceDate.contains(q, ignoreCase = true) ||
                    it.buyerGstin.contains(q, ignoreCase = true)
            }
        }
}

class BillingViewModel(
    application: Application,
    private val repository: BillingRepository
) : AndroidViewModel(application) {

    private val _activeTab = MutableStateFlow(AppTab.CREATE)
    private val _draft = MutableStateFlow(InvoiceDraft())
    private val _historyQuery = MutableStateFlow("")
    private val _snackbar = MutableStateFlow<String?>(null)
    private val _initializedDraft = MutableStateFlow(false)

    val uiState: StateFlow<BillingUiState> = combine(
        _activeTab,
        _draft,
        repository.sellerProfileFlow,
        repository.invoicesFlow,
        repository.customersFlow,
        _historyQuery,
        _snackbar
    ) { values ->
        val tab = values[0] as AppTab
        val draft = values[1] as InvoiceDraft
        val seller = values[2] as SellerProfile
        @Suppress("UNCHECKED_CAST")
        val invoices = values[3] as List<SavedInvoiceEntity>
        @Suppress("UNCHECKED_CAST")
        val customers = values[4] as List<SavedCustomerEntity>
        val query = values[5] as String
        val snack = values[6] as String?

        BillingUiState(
            activeTab = tab,
            draft = draft,
            seller = seller,
            calculation = GstCalculator.calculate(draft, seller.stateCode),
            savedInvoices = invoices,
            savedCustomers = customers,
            historySearchQuery = query,
            snackbarMessage = snack,
            isEditingSavedInvoice = draft.savedId != null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BillingUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaults()
            val profile = repository.getSellerProfile()
            if (!_initializedDraft.value) {
                _initializedDraft.value = true
                _draft.value = createBlankDraft(profile)
            }
        }
    }

    private fun createBlankDraft(profile: SellerProfile): InvoiceDraft {
        return InvoiceDraft(
            savedId = null,
            invoiceNumber = profile.formattedNextInvoiceNo(),
            invoiceDate = GstCalculator.todayFormatted(profile.resolveDatePattern()),
            copyType = BillingConstants.COPY_TYPES.first(),
            buyerStateName = profile.stateName,
            buyerStateCode = profile.stateCode,
            invoiceGstRate = profile.defaultGstRate,
            usePerItemGst = false,
            enableRoundOff = true,
            items = listOf(LineItem(gstRate = profile.defaultGstRate))
        )
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun clearSnackbar() {
        _snackbar.value = null
    }

    fun showMessage(msg: String) {
        _snackbar.value = msg
    }

    fun updateHistoryQuery(query: String) {
        _historyQuery.value = query
    }

    fun updateDraft(transform: (InvoiceDraft) -> InvoiceDraft) {
        _draft.update { transform(it).copy(updatedAt = System.currentTimeMillis()) }
    }

    fun startNewInvoice() {
        viewModelScope.launch {
            val profile = repository.getSellerProfile()
            _draft.value = createBlankDraft(profile)
            _activeTab.value = AppTab.CREATE
            _snackbar.value = "New invoice ${profile.formattedNextInvoiceNo()} ready"
        }
    }

    fun setInvoiceGstRate(rate: Double) {
        _draft.update { d ->
            val updatedItems = d.items.map { item ->
                recalcItemForRate(item, rate)
            }
            d.copy(invoiceGstRate = rate, items = updatedItems)
        }
    }

    fun setUsePerItemGst(enabled: Boolean) {
        _draft.update { d ->
            val updatedItems = if (!enabled) {
                d.items.map { recalcItemForRate(it, d.invoiceGstRate) }
            } else {
                d.items.map { it.copy(gstRate = d.invoiceGstRate) }
            }
            d.copy(usePerItemGst = enabled, items = updatedItems)
        }
    }

    private fun recalcItemForRate(item: LineItem, gstRate: Double): LineItem {
        val qty = item.quantity
        return when (item.inputMode) {
            RateInputMode.PER_PIECE -> {
                val unitPrice = item.pricePerPiece
                val excl = GstCalculator.round2(unitPrice * qty)
                val incl = GstCalculator.exclToIncl(excl, gstRate)
                item.copy(
                    gstRate = gstRate,
                    rateExclText = if (excl > 0) GstCalculator.formatPlainNumber(excl) else "",
                    rateInclText = if (incl > 0) GstCalculator.formatPlainNumber(incl) else ""
                )
            }
            RateInputMode.INCL -> {
                val incl = item.rateIncl
                val excl = if (incl > 0) GstCalculator.inclToExcl(incl, gstRate) else 0.0
                val unitPrice = if (qty > 0 && excl > 0) GstCalculator.round2(excl / qty) else 0.0
                item.copy(
                    gstRate = gstRate,
                    rateExclText = if (excl > 0) GstCalculator.formatPlainNumber(excl) else "",
                    pricePerPieceText = if (unitPrice > 0) GstCalculator.formatPlainNumber(unitPrice) else ""
                )
            }
            RateInputMode.EXCL -> {
                val excl = item.rateExcl
                val incl = if (excl > 0) GstCalculator.exclToIncl(excl, gstRate) else 0.0
                val unitPrice = if (qty > 0 && excl > 0) GstCalculator.round2(excl / qty) else 0.0
                item.copy(
                    gstRate = gstRate,
                    rateInclText = if (incl > 0) GstCalculator.formatPlainNumber(incl) else "",
                    pricePerPieceText = if (unitPrice > 0) GstCalculator.formatPlainNumber(unitPrice) else ""
                )
            }
        }
    }

    fun addLineItem() {
        _draft.update { d ->
            d.copy(items = d.items + LineItem(gstRate = d.invoiceGstRate))
        }
    }

    fun removeLineItem(itemId: String) {
        _draft.update { d ->
            if (d.items.size <= 1) {
                d.copy(items = listOf(LineItem(gstRate = d.invoiceGstRate)))
            } else {
                d.copy(items = d.items.filterNot { it.id == itemId })
            }
        }
    }

    fun updateItemDescription(itemId: String, value: String) {
        updateItem(itemId) { it.copy(description = value) }
    }

    fun updateItemHsn(itemId: String, value: String) {
        updateItem(itemId) { it.copy(hsnSac = value) }
    }

    fun updateItemQty(itemId: String, value: String) {
        if (value.isNotEmpty() && !value.matches(Regex("^\\d*\\.?\\d*$"))) return
        _draft.update { d ->
            d.copy(items = d.items.map { item ->
                if (item.id != itemId) item else {
                    val effectiveGst = if (d.usePerItemGst) item.gstRate else d.invoiceGstRate
                    val qty = value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    when (item.inputMode) {
                        RateInputMode.PER_PIECE -> {
                            val unitPrice = item.pricePerPiece
                            val excl = GstCalculator.round2(unitPrice * qty)
                            val incl = GstCalculator.exclToIncl(excl, effectiveGst)
                            item.copy(
                                quantityText = value,
                                rateExclText = if (excl > 0) GstCalculator.formatPlainNumber(excl) else "",
                                rateInclText = if (incl > 0) GstCalculator.formatPlainNumber(incl) else ""
                            )
                        }
                        RateInputMode.EXCL -> {
                            val excl = item.rateExcl
                            val unitPrice = if (qty > 0 && excl > 0) GstCalculator.round2(excl / qty) else 0.0
                            item.copy(
                                quantityText = value,
                                pricePerPieceText = if (unitPrice > 0) GstCalculator.formatPlainNumber(unitPrice) else ""
                            )
                        }
                        RateInputMode.INCL -> {
                            val excl = if (item.rateIncl > 0) GstCalculator.inclToExcl(item.rateIncl, effectiveGst) else item.rateExcl
                            val unitPrice = if (qty > 0 && excl > 0) GstCalculator.round2(excl / qty) else 0.0
                            item.copy(
                                quantityText = value,
                                pricePerPieceText = if (unitPrice > 0) GstCalculator.formatPlainNumber(unitPrice) else ""
                            )
                        }
                    }
                }
            })
        }
    }

    fun updateItemUnit(itemId: String, unit: String) {
        updateItem(itemId) { it.copy(unit = unit) }
    }

    fun updateItemPricePerPiece(itemId: String, value: String) {
        if (value.isNotEmpty() && !value.matches(Regex("^\\d*\\.?\\d*$"))) return
        _draft.update { d ->
            d.copy(items = d.items.map { item ->
                if (item.id != itemId) item else {
                    val effectiveGst = if (d.usePerItemGst) item.gstRate else d.invoiceGstRate
                    val unitPrice = value.toDoubleOrNull() ?: 0.0
                    val excl = GstCalculator.round2(unitPrice * item.quantity)
                    val incl = GstCalculator.exclToIncl(excl, effectiveGst)
                    item.copy(
                        pricePerPieceText = value,
                        rateExclText = if (value.isBlank() || excl == 0.0) "" else GstCalculator.formatPlainNumber(excl),
                        rateInclText = if (value.isBlank() || incl == 0.0) "" else GstCalculator.formatPlainNumber(incl),
                        inputMode = RateInputMode.PER_PIECE
                    )
                }
            })
        }
    }

    fun updateItemRateExcl(itemId: String, value: String) {
        if (value.isNotEmpty() && !value.matches(Regex("^\\d*\\.?\\d*$"))) return
        _draft.update { d ->
            d.copy(items = d.items.map { item ->
                if (item.id != itemId) item else {
                    val effectiveGst = if (d.usePerItemGst) item.gstRate else d.invoiceGstRate
                    val excl = value.toDoubleOrNull() ?: 0.0
                    val incl = GstCalculator.exclToIncl(excl, effectiveGst)
                    val unitPrice = if (item.quantity > 0 && excl > 0) GstCalculator.round2(excl / item.quantity) else 0.0
                    item.copy(
                        pricePerPieceText = if (value.isBlank() || unitPrice == 0.0) "" else GstCalculator.formatPlainNumber(unitPrice),
                        rateExclText = value,
                        rateInclText = if (value.isBlank() || incl == 0.0) "" else GstCalculator.formatPlainNumber(incl),
                        inputMode = RateInputMode.EXCL
                    )
                }
            })
        }
    }

    fun updateItemRateIncl(itemId: String, value: String) {
        if (value.isNotEmpty() && !value.matches(Regex("^\\d*\\.?\\d*$"))) return
        _draft.update { d ->
            d.copy(items = d.items.map { item ->
                if (item.id != itemId) item else {
                    val effectiveGst = if (d.usePerItemGst) item.gstRate else d.invoiceGstRate
                    val incl = value.toDoubleOrNull() ?: 0.0
                    val excl = GstCalculator.inclToExcl(incl, effectiveGst)
                    val unitPrice = if (item.quantity > 0 && excl > 0) GstCalculator.round2(excl / item.quantity) else 0.0
                    item.copy(
                        pricePerPieceText = if (value.isBlank() || unitPrice == 0.0) "" else GstCalculator.formatPlainNumber(unitPrice),
                        rateInclText = value,
                        rateExclText = if (value.isBlank() || excl == 0.0) "" else GstCalculator.formatPlainNumber(excl),
                        inputMode = RateInputMode.INCL
                    )
                }
            })
        }
    }

    fun updateItemGstRate(itemId: String, rate: Double) {
        updateItem(itemId) { recalcItemForRate(it, rate) }
    }

    private fun updateItem(itemId: String, transform: (LineItem) -> LineItem) {
        _draft.update { d ->
            d.copy(items = d.items.map { if (it.id == itemId) transform(it) else it })
        }
    }

    fun setBuyerState(name: String, code: String) {
        _draft.update { it.copy(buyerStateName = name, buyerStateCode = code) }
    }

    fun applyCustomer(customer: SavedCustomerEntity) {
        _draft.update {
            it.copy(
                buyerName = customer.name,
                buyerAddress = customer.address,
                buyerGstin = customer.gstin,
                buyerStateName = customer.stateName,
                buyerStateCode = customer.stateCode
            )
        }
        _snackbar.value = "Loaded buyer: ${customer.name}"
    }

    fun saveCurrentCustomer() {
        val d = _draft.value
        if (d.buyerName.isBlank()) {
            _snackbar.value = "Enter buyer name first"
            return
        }
        viewModelScope.launch {
            repository.saveCustomer(
                name = d.buyerName,
                address = d.buyerAddress,
                gstin = d.buyerGstin,
                stateName = d.buyerStateName,
                stateCode = d.buyerStateCode
            )
            _snackbar.value = "Saved customer: ${d.buyerName.trim()}"
        }
    }

    fun deleteCustomer(customer: SavedCustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer.id)
            _snackbar.value = "Removed customer: ${customer.name}"
        }
    }

    fun saveCurrentInvoice(openPreviewAfter: Boolean = false) {
        val currentDraft = _draft.value
        if (currentDraft.invoiceNumber.isBlank()) {
            _snackbar.value = "Invoice No. cannot be empty"
            return
        }
        if (currentDraft.buyerName.isBlank()) {
            _snackbar.value = "Please enter Buyer Name before saving"
            return
        }
        val wasNew = currentDraft.savedId == null
        viewModelScope.launch {
            val profile = repository.getSellerProfile()
            val (savedId, updatedProfile) = repository.saveInvoice(currentDraft, profile)
            _draft.update { it.copy(savedId = savedId) }
            if (openPreviewAfter) {
                _activeTab.value = AppTab.PREVIEW
            }
            _snackbar.value = if (wasNew) {
                "Saved ${currentDraft.invoiceNumber} • Next: ${updatedProfile.formattedNextInvoiceNo()}"
            } else {
                "Updated invoice ${currentDraft.invoiceNumber}"
            }
        }
    }

    fun getDraftForEntity(entity: SavedInvoiceEntity): InvoiceDraft = repository.entityToDraft(entity)

    fun loadInvoiceForEdit(entity: SavedInvoiceEntity) {
        _draft.value = repository.entityToDraft(entity)
        _activeTab.value = AppTab.CREATE
        _snackbar.value = "Editing ${entity.invoiceNumber}"
    }

    fun loadInvoiceForPreview(entity: SavedInvoiceEntity) {
        _draft.value = repository.entityToDraft(entity)
        _activeTab.value = AppTab.PREVIEW
    }

    fun duplicateInvoice(entity: SavedInvoiceEntity) {
        viewModelScope.launch {
            val profile = repository.getSellerProfile()
            val copy = repository.entityToDraft(entity).copy(
                savedId = null,
                invoiceNumber = profile.formattedNextInvoiceNo(),
                invoiceDate = GstCalculator.todayFormatted(profile.resolveDatePattern()),
                items = repository.entityToDraft(entity).items.map {
                    it.copy(id = java.util.UUID.randomUUID().toString())
                },
                updatedAt = System.currentTimeMillis()
            )
            _draft.value = copy
            _activeTab.value = AppTab.CREATE
            _snackbar.value = "Duplicated as ${copy.invoiceNumber}"
        }
    }

    fun deleteInvoice(entity: SavedInvoiceEntity) {
        viewModelScope.launch {
            repository.deleteInvoice(entity.id)
            if (_draft.value.savedId == entity.id) {
                _draft.update { it.copy(savedId = null) }
            }
            _snackbar.value = "Deleted invoice ${entity.invoiceNumber}"
        }
    }

    fun saveSellerSettings(profile: SellerProfile) {
        viewModelScope.launch {
            repository.saveSellerProfile(profile)
            _snackbar.value = "Seller settings saved"
        }
    }

    fun resetSellerSettings() {
        viewModelScope.launch {
            val defaults = SellerProfile()
            repository.saveSellerProfile(defaults)
            _snackbar.value = "Restored default MAA Printing details"
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            try {
                val res = repository.importBackupJson(rawJson)
                _snackbar.value = "Imported ${res.invoicesImported} invoices & ${res.customersImported} customers"
            } catch (e: Exception) {
                _snackbar.value = "Invalid backup file: ${e.message ?: "parse error"}"
            }
        }
    }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = AppDatabase.getInstance(app)
            val repo = BillingRepository(db.invoiceDao(), db.customerDao(), db.settingsDao())
            return BillingViewModel(app, repo) as T
        }
    }
}
