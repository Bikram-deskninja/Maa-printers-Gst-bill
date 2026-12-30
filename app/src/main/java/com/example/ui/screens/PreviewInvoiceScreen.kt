package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BillingConstants
import com.example.pdf.InvoicePdfRenderer
import com.example.pdf.InvoicePrintHelper
import com.example.ui.components.InvoicePaperView
import com.example.viewmodel.BillingUiState
import com.example.viewmodel.BillingViewModel

@Composable
fun PreviewInvoiceScreen(
    state: BillingUiState,
    viewModel: BillingViewModel,
    onEditInvoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var zoomed by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    InvoicePdfRenderer.renderToStream(
                        context = context,
                        draft = state.draft,
                        seller = state.seller,
                        calc = state.calculation,
                        outputStream = out
                    )
                }
                viewModel.showMessage("PDF saved successfully")
            } catch (e: Exception) {
                viewModel.showMessage("Could not save PDF: ${e.message ?: "error"}")
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Toolbar: Copy Type switcher + Zoom toggle
        Surface(
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "A4 Preview • ${state.draft.invoiceNumber}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEditInvoice) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit invoice")
                        }
                        IconButton(
                            onClick = { zoomed = !zoomed },
                            modifier = Modifier.testTag("toggle_zoom_button")
                        ) {
                            Icon(
                                if (zoomed) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
                                contentDescription = if (zoomed) "Fit to screen" else "Zoom in"
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BillingConstants.COPY_TYPES.forEach { copyLabel ->
                        val short = when {
                            copyLabel.contains("ORIGINAL") -> "Original"
                            copyLabel.contains("DUPLICATE") -> "Duplicate"
                            else -> "Triplicate"
                        }
                        FilterChip(
                            selected = state.draft.copyType == copyLabel,
                            onClick = { viewModel.updateDraft { it.copy(copyType = copyLabel) } },
                            label = { Text(short) }
                        )
                    }
                }
            }
        }

        // Paper Sheet Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            InvoicePaperView(
                draft = state.draft,
                seller = state.seller,
                calc = state.calculation,
                modifier = if (zoomed) Modifier.width(680.dp) else Modifier.width(380.dp)
            )
        }

        // Bottom Action Bar: Print / Save PDF / Share / Save
        Surface(
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            InvoicePrintHelper.printInvoice(
                                context = context,
                                draft = state.draft,
                                seller = state.seller,
                                calc = state.calculation
                            )
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("print_pdf_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_print_pdf), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val ok = InvoicePrintHelper.shareInvoicePdf(
                                context = context,
                                draft = state.draft,
                                seller = state.seller,
                                calc = state.calculation
                            )
                            if (!ok) {
                                viewModel.showMessage("Unable to share PDF on this device")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_pdf_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            savePdfLauncher.launch(InvoicePrintHelper.safeFileName(state.draft.invoiceNumber))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("download_pdf_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_save_pdf))
                    }
                    OutlinedButton(
                        onClick = { viewModel.saveCurrentInvoice(openPreviewAfter = false) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_save_record_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.isEditingSavedInvoice) "Update Record" else "Save Record")
                    }
                }
            }
        }
    }
}
