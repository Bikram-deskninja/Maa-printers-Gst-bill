package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BillingConstants
import com.example.data.GstCalculator
import com.example.data.LineItem
import com.example.data.RateInputMode
import com.example.data.SavedCustomerEntity
import com.example.ui.components.CustomerPickerDialog
import com.example.ui.components.StatePickerDialog
import com.example.ui.theme.CyanInk
import com.example.ui.theme.MagentaInk
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PressBlue
import com.example.ui.theme.PressBlueLight
import com.example.viewmodel.BillingUiState
import com.example.viewmodel.BillingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateInvoiceScreen(
    state: BillingUiState,
    viewModel: BillingViewModel,
    onOpenPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dispatchExpanded by remember { mutableStateOf(false) }
    var showStatePicker by remember { mutableStateOf(false) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showDatePickerFor by remember { mutableStateOf<String?>(null) } // "invoice" or "delivery"

    val draft = state.draft
    val calc = state.calculation
    val seller = state.seller

    if (showStatePicker) {
        StatePickerDialog(
            selectedCode = draft.buyerStateCode,
            onDismiss = { showStatePicker = false },
            onSelect = { st -> viewModel.setBuyerState(st.name, st.code) }
        )
    }

    if (showCustomerPicker) {
        CustomerPickerDialog(
            customers = state.savedCustomers,
            onDismiss = { showCustomerPicker = false },
            onSelect = { c -> viewModel.applyCustomer(c) },
            onDelete = { c -> viewModel.deleteCustomer(c) }
        )
    }

    if (showDatePickerFor != null) {
        val dpState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePickerFor = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = dpState.selectedDateMillis
                        if (millis != null) {
                            val formatted = GstCalculator.formatMillis(millis, seller.resolveDatePattern())
                            if (showDatePickerFor == "invoice") {
                                viewModel.updateDraft { it.copy(invoiceDate = formatted) }
                            } else {
                                viewModel.updateDraft { it.copy(deliveryNoteDate = formatted) }
                            }
                        }
                        showDatePickerFor = null
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerFor = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Live Summary Banner
            item(key = "hero_banner") {
                InvoiceHeroBanner(
                    businessName = seller.businessName,
                    invoiceNumber = draft.invoiceNumber,
                    grandTotal = calc.grandTotal,
                    isIntraState = calc.isIntraState,
                    isEditing = state.isEditingSavedInvoice,
                    onNewInvoice = { viewModel.startNewInvoice() }
                )
            }

            // 1. Invoice Header & Copy Type
            item(key = "header_card") {
                SectionCard(
                    title = "Invoice Details",
                    icon = Icons.Filled.ReceiptLong
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.invoiceNumber,
                            onValueChange = { v -> viewModel.updateDraft { it.copy(invoiceNumber = v) } },
                            label = { Text("Invoice No.") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_number_input")
                        )
                        OutlinedTextField(
                            value = draft.invoiceDate,
                            onValueChange = { v -> viewModel.updateDraft { it.copy(invoiceDate = v) } },
                            label = { Text("Dated") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { showDatePickerFor = "invoice" }) {
                                    Icon(
                                        Icons.Filled.CalendarToday,
                                        contentDescription = "Pick invoice date",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_date_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Copy Type",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BillingConstants.COPY_TYPES.forEach { copyLabel ->
                            val shortLabel = when {
                                copyLabel.contains("ORIGINAL") -> "Original"
                                copyLabel.contains("DUPLICATE") -> "Duplicate"
                                else -> "Triplicate"
                            }
                            FilterChip(
                                selected = draft.copyType == copyLabel,
                                onClick = { viewModel.updateDraft { it.copy(copyType = copyLabel) } },
                                label = { Text(shortLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    // Collapsible Optional Dispatch Details
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { dispatchExpanded = !dispatchExpanded }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Dispatch Details (Optional)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            if (dispatchExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (dispatchExpanded) "Collapse dispatch details" else "Expand dispatch details",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    AnimatedVisibility(visible = dispatchExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = draft.deliveryNote,
                                onValueChange = { v -> viewModel.updateDraft { it.copy(deliveryNote = v) } },
                                label = { Text("Delivery Note") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = draft.dispatchDocNo,
                                    onValueChange = { v -> viewModel.updateDraft { it.copy(dispatchDocNo = v) } },
                                    label = { Text("Dispatch Doc No.") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draft.deliveryNoteDate,
                                    onValueChange = { v -> viewModel.updateDraft { it.copy(deliveryNoteDate = v) } },
                                    label = { Text("Delivery Note Date") },
                                    singleLine = true,
                                    trailingIcon = {
                                        IconButton(onClick = { showDatePickerFor = "delivery" }) {
                                            Icon(
                                                Icons.Filled.CalendarToday,
                                                contentDescription = "Pick delivery note date",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = draft.dispatchedThrough,
                                    onValueChange = { v -> viewModel.updateDraft { it.copy(dispatchedThrough = v) } },
                                    label = { Text("Dispatched through") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draft.destination,
                                    onValueChange = { v -> viewModel.updateDraft { it.copy(destination = v) } },
                                    label = { Text("Destination") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Buyer (Bill To) Section
            item(key = "buyer_card") {
                SectionCard(
                    title = "Buyer (Bill to)",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { showCustomerPicker = true },
                                modifier = Modifier.testTag("load_customer_button")
                            ) {
                                Icon(
                                    Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Load (${state.savedCustomers.size})")
                            }
                            TextButton(
                                onClick = { viewModel.saveCurrentCustomer() },
                                modifier = Modifier.testTag("save_customer_button")
                            ) {
                                Icon(
                                    Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save")
                            }
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draft.buyerName,
                            onValueChange = { v -> viewModel.updateDraft { it.copy(buyerName = v) } },
                            label = { Text("Buyer Name *") },
                            placeholder = { Text("e.g. Shreya Life Sciences Pvt Ltd") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("buyer_name_input")
                        )
                        OutlinedTextField(
                            value = draft.buyerAddress,
                            onValueChange = { v -> viewModel.updateDraft { it.copy(buyerAddress = v) } },
                            label = { Text("Buyer Address") },
                            placeholder = { Text("Street, City, PIN") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("buyer_address_input")
                        )
                        OutlinedTextField(
                            value = draft.buyerGstin,
                            onValueChange = { v ->
                                viewModel.updateDraft { it.copy(buyerGstin = v.uppercase().take(15)) }
                            },
                            label = { Text("Buyer GSTIN") },
                            placeholder = { Text("15-digit GSTIN (optional)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("buyer_gstin_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1.7f)) {
                                OutlinedTextField(
                                    value = draft.buyerStateName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("State Name") },
                                    trailingIcon = { Icon(Icons.Filled.ExpandMore, contentDescription = null) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { showStatePicker = true }
                                        .testTag("buyer_state_button")
                                )
                            }
                            OutlinedTextField(
                                value = draft.buyerStateCode,
                                onValueChange = { code ->
                                    val clean = code.filter { it.isDigit() }.take(2)
                                    val matchedName = BillingConstants.stateNameForCode(clean)
                                    viewModel.updateDraft {
                                        it.copy(
                                            buyerStateCode = clean,
                                            buyerStateName = matchedName.ifEmpty { it.buyerStateName }
                                        )
                                    }
                                },
                                label = { Text("Code") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("buyer_state_code_input")
                            )
                        }
                        // Tax Type Auto Indicator
                        Surface(
                            color = if (calc.isIntraState) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.tertiaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = if (calc.isIntraState) {
                                    "Intra-state (Assam ${seller.stateCode}): Splits into OUTPUT CGST + OUTPUT SGST"
                                } else {
                                    "Inter-state (Code ${draft.buyerStateCode.ifBlank { "--" }} ≠ ${seller.stateCode}): Applies OUTPUT IGST"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (calc.isIntraState) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // 3. GST Rate Control Card
            item(key = "gst_controls") {
                SectionCard(title = "GST Rate Settings") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Per-item GST Rate",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Enable if line items use different tax slabs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.usePerItemGst,
                            onCheckedChange = { viewModel.setUsePerItemGst(it) },
                            modifier = Modifier.testTag("per_item_gst_switch")
                        )
                    }

                    if (!draft.usePerItemGst) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BillingConstants.GST_RATES.forEach { rate ->
                                val selected = draft.invoiceGstRate == rate
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setInvoiceGstRate(rate) },
                                    label = {
                                        Text(
                                            text = "${GstCalculator.formatPercent(rate)}%",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Line Items Header
            item(key = "items_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Line Items (${draft.items.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = { viewModel.addLineItem() },
                        modifier = Modifier.testTag("add_item_top_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Row")
                    }
                }
            }

            // Dynamic Line Item Cards
            itemsIndexed(draft.items, key = { _, item -> item.id }) { index, item ->
                val computed = calc.lineItems.getOrNull(index)
                LineItemCard(
                    slNo = index + 1,
                    item = item,
                    effectiveGstRate = if (draft.usePerItemGst) item.gstRate else draft.invoiceGstRate,
                    usePerItemGst = draft.usePerItemGst,
                    taxableAmount = computed?.taxableAmount ?: 0.0,
                    canDelete = draft.items.size > 1,
                    onDescriptionChange = { viewModel.updateItemDescription(item.id, it) },
                    onHsnChange = { viewModel.updateItemHsn(item.id, it) },
                    onQtyChange = { viewModel.updateItemQty(item.id, it) },
                    onPricePerPieceChange = { viewModel.updateItemPricePerPiece(item.id, it) },
                    onRateExclChange = { viewModel.updateItemRateExcl(item.id, it) },
                    onRateInclChange = { viewModel.updateItemRateIncl(item.id, it) },
                    onUnitChange = { viewModel.updateItemUnit(item.id, it) },
                    onGstRateChange = { viewModel.updateItemGstRate(item.id, it) },
                    onRemove = { viewModel.removeLineItem(item.id) }
                )
            }

            item(key = "add_item_button") {
                OutlinedButton(
                    onClick = { viewModel.addLineItem() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_line_item_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_add_item))
                }
            }

            // 5. Tax Calculation Summary Card
            item(key = "summary_card") {
                SectionCard(title = "Tax Summary") {
                    SummaryRow(
                        label = "Sub-total (Taxable Amount)",
                        value = "₹ ${GstCalculator.formatAmount(calc.taxableSubtotal)}"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (calc.isSingleGstRate) {
                        if (calc.isIntraState) {
                            val half = GstCalculator.formatPercent(calc.singleGstRate / 2.0)
                            SummaryRow(
                                label = "OUTPUT CGST @ $half%",
                                value = "₹ ${GstCalculator.formatAmount(calc.cgstTotal)}",
                                italicLabel = true
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            SummaryRow(
                                label = "OUTPUT SGST @ $half%",
                                value = "₹ ${GstCalculator.formatAmount(calc.sgstTotal)}",
                                italicLabel = true
                            )
                        } else {
                            val full = GstCalculator.formatPercent(calc.singleGstRate)
                            SummaryRow(
                                label = "OUTPUT IGST @ $full%",
                                value = "₹ ${GstCalculator.formatAmount(calc.igstTotal)}",
                                italicLabel = true
                            )
                        }
                    } else {
                        calc.taxSlabs.forEach { slab ->
                            if (calc.isIntraState) {
                                SummaryRow(
                                    label = "OUTPUT CGST @ ${GstCalculator.formatPercent(slab.cgstRate)}%",
                                    value = "₹ ${GstCalculator.formatAmount(slab.cgstAmount)}",
                                    italicLabel = true
                                )
                                SummaryRow(
                                    label = "OUTPUT SGST @ ${GstCalculator.formatPercent(slab.sgstRate)}%",
                                    value = "₹ ${GstCalculator.formatAmount(slab.sgstAmount)}",
                                    italicLabel = true
                                )
                            } else {
                                SummaryRow(
                                    label = "OUTPUT IGST @ ${GstCalculator.formatPercent(slab.igstRate)}%",
                                    value = "₹ ${GstCalculator.formatAmount(slab.igstAmount)}",
                                    italicLabel = true
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Round Off to nearest ₹1",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (kotlin.math.abs(calc.roundOff) >= 0.005) {
                                val sign = if (calc.roundOff > 0) "+" else "-"
                                Text(
                                    text = "$sign${GstCalculator.formatRate(kotlin.math.abs(calc.roundOff))}",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            Switch(
                                checked = draft.enableRoundOff,
                                onCheckedChange = { enabled ->
                                    viewModel.updateDraft { it.copy(enableRoundOff = enabled) }
                                }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Grand Total",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Qty: ${GstCalculator.formatQuantity(calc.totalQuantity)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "₹ ${GstCalculator.formatAmount(calc.grandTotal)}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Amount Chargeable (in words)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = calc.amountInWords,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom Quick Action Bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenPreview,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("preview_invoice_button")
                ) {
                    Icon(Icons.Filled.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preview")
                }
                Button(
                    onClick = { viewModel.saveCurrentInvoice(openPreviewAfter = true) },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("save_invoice_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.isEditingSavedInvoice) "Update & View" else "Save & View")
                }
            }
        }
    }
}

@Composable
private fun InvoiceHeroBanner(
    businessName: String,
    invoiceNumber: String,
    grandTotal: Double,
    isIntraState: Boolean,
    isEditing: Boolean,
    onNewInvoice: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(PressBlue, PressBlueLight)
                    )
                )
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mpp_logo),
                                contentDescription = stringResource(R.string.cd_company_logo),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = businessName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEditing) "Editing $invoiceNumber" else "Invoice $invoiceNumber",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNewInvoice,
                        modifier = Modifier.testTag("new_invoice_button")
                    ) {
                        Icon(
                            Icons.Filled.NoteAdd,
                            contentDescription = stringResource(R.string.action_new_invoice),
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "TOTAL PAYABLE",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "₹ ${GstCalculator.formatAmount(grandTotal)}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                    }

                    Surface(
                        color = if (isIntraState) CyanInk.copy(alpha = 0.9f) else MagentaInk.copy(alpha = 0.9f),
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = if (isIntraState) "CGST + SGST" else "IGST",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LineItemCard(
    slNo: Int,
    item: LineItem,
    effectiveGstRate: Double,
    usePerItemGst: Boolean,
    taxableAmount: Double,
    canDelete: Boolean,
    onDescriptionChange: (String) -> Unit,
    onHsnChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onPricePerPieceChange: (String) -> Unit,
    onRateExclChange: (String) -> Unit,
    onRateInclChange: (String) -> Unit,
    onUnitChange: (String) -> Unit,
    onGstRateChange: (Double) -> Unit,
    onRemove: () -> Unit
) {
    var unitMenuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = slNo.toString(),
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Taxable: ₹ ${GstCalculator.formatAmount(taxableAmount)}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRemove,
                    enabled = canDelete
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Remove item $slNo",
                        tint = if (canDelete) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    )
                }
            }

            OutlinedTextField(
                value = item.description,
                onValueChange = onDescriptionChange,
                label = { Text("Description of Goods / Service") },
                placeholder = { Text("e.g. Writing Pad, Flex Banner, Visiting Card") },
                singleLine = false,
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("item_desc_$slNo")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Quantity, Unit, optional HSN/SAC
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = item.quantityText,
                    onValueChange = onQtyChange,
                    label = { Text("Qty") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("item_qty_$slNo")
                )
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = item.unit,
                        onValueChange = onUnitChange,
                        label = { Text("per (Unit)") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { unitMenuOpen = true }) {
                                Icon(Icons.Filled.ExpandMore, contentDescription = "Pick unit")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = unitMenuOpen,
                        onDismissRequest = { unitMenuOpen = false }
                    ) {
                        BillingConstants.COMMON_UNITS.forEach { u ->
                            DropdownMenuItem(
                                text = { Text(u) },
                                onClick = {
                                    onUnitChange(u)
                                    unitMenuOpen = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = item.hsnSac,
                    onValueChange = onHsnChange,
                    label = { Text("HSN/SAC") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Dedicated Price per Piece input (auto-syncs with total line rates)
            OutlinedTextField(
                value = item.pricePerPieceText,
                onValueChange = onPricePerPieceChange,
                label = { Text("Price per piece (excl. Tax)") },
                prefix = { Text("₹ ") },
                singleLine = true,
                supportingText = {
                    val unitLabel = item.unit.ifBlank { "pc" }
                    if (item.inputMode == RateInputMode.PER_PIECE && item.pricePerPiece > 0) {
                        Text("Entered per $unitLabel • multiplies × ${GstCalculator.formatQuantity(item.quantity)}", color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text("Auto per $unitLabel (Total ÷ Qty)")
                    }
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("item_price_per_piece_$slNo")
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Dual Auto-Syncing Total Rates: Tax-Exclusive & Tax-Inclusive
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = item.rateExclText,
                    onValueChange = onRateExclChange,
                    label = { Text("Rate (excl. Tax)") },
                    prefix = { Text("₹ ") },
                    singleLine = true,
                    supportingText = {
                        if (item.inputMode == RateInputMode.EXCL && item.rateExcl > 0) {
                            Text("Entered", color = MaterialTheme.colorScheme.primary)
                        } else {
                            Text("Auto (Qty × Price)")
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("item_rate_excl_$slNo")
                )
                OutlinedTextField(
                    value = item.rateInclText,
                    onValueChange = onRateInclChange,
                    label = { Text("Rate (incl. Tax)") },
                    prefix = { Text("₹ ") },
                    singleLine = true,
                    supportingText = {
                        if (item.inputMode == RateInputMode.INCL && item.rateIncl > 0) {
                            Text("Entered", color = MaterialTheme.colorScheme.primary)
                        } else {
                            Text("Auto (+${GstCalculator.formatPercent(effectiveGstRate)}%)")
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("item_rate_incl_$slNo")
                )
            }

            if (usePerItemGst) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GST:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BillingConstants.GST_RATES.forEach { r ->
                        FilterChip(
                            selected = item.gstRate == r,
                            onClick = { onGstRateChange(r) },
                            label = {
                                Text(
                                    "${GstCalculator.formatPercent(r)}%",
                                    fontFamily = MonoFontFamily
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (trailing != null) trailing()
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    italicLabel: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = if (italicLabel) FontStyle.Italic else FontStyle.Normal,
            fontWeight = if (italicLabel) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}
