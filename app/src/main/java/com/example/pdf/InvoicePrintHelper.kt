package com.example.pdf

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.InvoiceCalculation
import com.example.data.InvoiceDraft
import com.example.data.SellerProfile
import java.io.File
import java.io.FileOutputStream

object InvoicePrintHelper {

    fun safeFileName(invoiceNumber: String): String {
        val cleaned = invoiceNumber.trim()
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .ifEmpty { "invoice" }
        return "TaxInvoice_$cleaned.pdf"
    }

    fun printInvoice(
        context: Context,
        draft: InvoiceDraft,
        seller: SellerProfile,
        calc: InvoiceCalculation
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "${seller.businessName} - ${draft.invoiceNumber}"
        val fileName = safeFileName(draft.invoiceNumber)

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(fileName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Destination unavailable")
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        InvoicePdfRenderer.renderToStream(context, draft, seller, calc, out)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message ?: "PDF generation failed")
                }
            }
        }

        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
            .build()

        printManager.print(jobName, adapter, attributes)
    }

    fun shareInvoicePdf(
        context: Context,
        draft: InvoiceDraft,
        seller: SellerProfile,
        calc: InvoiceCalculation
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
            val pdfFile = File(dir, safeFileName(draft.invoiceNumber))
            FileOutputStream(pdfFile).use { out ->
                InvoicePdfRenderer.renderToStream(context, draft, seller, calc, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Tax Invoice ${draft.invoiceNumber} - ${seller.businessName}")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Please find attached Tax Invoice ${draft.invoiceNumber} dated ${draft.invoiceDate} from ${seller.businessName}."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Tax Invoice PDF")
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
