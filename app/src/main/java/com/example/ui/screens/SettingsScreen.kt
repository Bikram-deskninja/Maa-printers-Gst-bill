package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateFormatStyle
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.BillingUiState
import com.example.viewmodel.BillingViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: BillingUiState,
    viewModel: BillingViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editable by remember(state.seller) { mutableStateOf(state.seller) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.seller) {
        editable = state.seller
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.showMessage("JSON backup exported")
                } catch (e: Exception) {
                    viewModel.showMessage("Backup export failed: ${e.message ?: "error"}")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
                viewModel.importBackupJson(json)
            } catch (e: Exception) {
                viewModel.showMessage("Backup import failed: ${e.message ?: "error"}")
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Seller Details?") },
            text = { Text("This restores default MAA Printing and Publication business, bank, and footer details. Your saved invoices remain safe.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetSellerSettings()
                    showResetConfirm = false
                }) { Text("Reset Defaults") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Branded Business Banner Card
            item(key = "banner") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mpp_banner),
                        contentDescription = stringResource(R.string.cd_business_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.large)
                    )
                }
            }

            // Export / Import JSON Backup
            item(key = "backup_card") {
                SectionCard(title = "Offline Backup (JSON)", icon = Icons.Filled.Backup) {
                    Text(
                        text = "Export all invoices, saved customers, and seller settings as a single JSON file to transfer between phone and PC.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                exportBackupLauncher.launch("mpp_gst_backup.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_backup_button")
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_backup_button")
                        ) {
                            Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }

            // Invoice Numbering & Format
            item(key = "counter_card") {
                SectionCard(title = "Invoice Numbering & Format", icon = Icons.Filled.Numbers) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = editable.invoicePrefix,
                            onValueChange = { editable = editable.copy(invoicePrefix = it) },
                            label = { Text("Prefix") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editable.nextInvoiceSeq.toString(),
                            onValueChange = { v ->
                                val parsed = v.filter { it.isDigit() }.toIntOrNull() ?: 1
                                editable = editable.copy(nextInvoiceSeq = parsed)
                            },
                            label = { Text("Next No.") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Next generated: ${editable.formattedNextInvoiceNo()}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Date Format",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFormatStyle.entries.forEach { style ->
                            FilterChip(
                                selected = editable.dateFormatStyle == style.name,
                                onClick = { editable = editable.copy(dateFormatStyle = style.name) },
                                label = { Text(style.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Show logo on printed invoice",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = editable.showLogoOnInvoice,
                            onCheckedChange = { editable = editable.copy(showLogoOnInvoice = it) }
                        )
                    }
                }
            }

            // Seller Details
            item(key = "seller_card") {
                SectionCard(title = "Seller Details", icon = Icons.Filled.Business) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editable.businessName,
                            onValueChange = { editable = editable.copy(businessName = it) },
                            label = { Text("Business Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editable.address,
                            onValueChange = { editable = editable.copy(address = it) },
                            label = { Text("Address") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = editable.gstin,
                                onValueChange = { editable = editable.copy(gstin = it.uppercase()) },
                                label = { Text("GSTIN") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = editable.pan,
                                onValueChange = { editable = editable.copy(pan = it.uppercase()) },
                                label = { Text("PAN") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = editable.stateName,
                                onValueChange = { editable = editable.copy(stateName = it) },
                                label = { Text("State Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1.5f)
                            )
                            OutlinedTextField(
                                value = editable.stateCode,
                                onValueChange = { v -> editable = editable.copy(stateCode = v.filter { it.isDigit() }.take(2)) },
                                label = { Text("Code") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        OutlinedTextField(
                            value = editable.email,
                            onValueChange = { editable = editable.copy(email = it) },
                            label = { Text("Email") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editable.phone,
                            onValueChange = { editable = editable.copy(phone = it) },
                            label = { Text("Phone (optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Bank Details
            item(key = "bank_card") {
                SectionCard(title = "Company's Bank Details", icon = Icons.Filled.AccountBalance) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editable.accountHolder,
                            onValueChange = { editable = editable.copy(accountHolder = it) },
                            label = { Text("A/C Holder") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editable.bankName,
                            onValueChange = { editable = editable.copy(bankName = it) },
                            label = { Text(stringResource(R.string.label_bank_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editable.accountNumber,
                            onValueChange = { editable = editable.copy(accountNumber = it) },
                            label = { Text("A/C No.") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = editable.ifscCode,
                                onValueChange = { editable = editable.copy(ifscCode = it.uppercase()) },
                                label = { Text("IFS Code") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = editable.branch,
                                onValueChange = { editable = editable.copy(branch = it) },
                                label = { Text("Branch") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Declaration & Footer Text
            item(key = "footer_card") {
                SectionCard(title = "Signatory & Footer", icon = Icons.Filled.Gavel) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editable.signatoryTitle,
                            onValueChange = { editable = editable.copy(signatoryTitle = it) },
                            label = { Text("Signatory Heading") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editable.signatorySubtitle,
                            onValueChange = { editable = editable.copy(signatorySubtitle = it) },
                            label = { Text("Signatory Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editable.jurisdictionFooter,
                            onValueChange = { editable = editable.copy(jurisdictionFooter = it) },
                            label = { Text("Jurisdiction Footer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editable.disclaimerFooter,
                            onValueChange = { editable = editable.copy(disclaimerFooter = it) },
                            label = { Text("Disclaimer Footer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editable.declarationText,
                            onValueChange = { editable = editable.copy(declarationText = it) },
                            label = { Text("Declaration Text") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Save / Reset Settings Buttons
            item(key = "settings_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset")
                    }
                    Button(
                        onClick = { viewModel.saveSellerSettings(editable) },
                        modifier = Modifier
                            .weight(1.6f)
                            .height(48.dp)
                            .testTag("save_settings_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Settings")
                    }
                }
            }

            // Saved Customers Quick List
            item(key = "saved_customers_card") {
                SectionCard(
                    title = "Saved Customers (${state.savedCustomers.size})",
                    icon = Icons.Filled.People
                ) {
                    if (state.savedCustomers.isEmpty()) {
                        Text(
                            text = "No repeat buyers saved yet. Use \"Save\" inside the Buyer section when creating an invoice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.savedCustomers.forEachIndexed { idx, cust ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${cust.stateName} (${cust.stateCode})" +
                                            if (cust.gstin.isNotBlank()) " • ${cust.gstin}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteCustomer(cust) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete ${cust.name}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            if (idx < state.savedCustomers.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
