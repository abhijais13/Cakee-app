package com.example.util

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.entity.CakeOrderEntity

object ReceiptPrintHelper {

    fun printReceipt(context: Context, order: CakeOrderEntity) {
        val webView = WebView(context)
        val html = buildReceiptHtml(order)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val printAdapter = webView.createPrintDocumentAdapter("PoonamCake_${order.barcodeId}")
                    printManager.print(
                        "Poonam Cake Bill - ${order.barcodeId}",
                        printAdapter,
                        PrintAttributes.Builder().build()
                    )
                }
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
    }

    fun shareReceiptText(context: Context, order: CakeOrderEntity) {
        val subtotal = order.basePrice * order.quantity
        val discountLine = if (order.discountAmount > 0.0) {
            "Discount: -${CurrencyUtils.formatRupees(order.discountAmount)}\n"
        } else {
            ""
        }
        val text = buildString {
            appendLine("🎂 *POONAM CAKE — BILL RECEIPT*")
            appendLine("Order / Barcode: ${order.barcodeId}")
            appendLine("Order Date: ${DateUtils.formatDisplayDate(order.orderDate)}")
            appendLine("Delivery: ${DateUtils.formatDisplayDate(order.deliveryDate)} at ${order.deliveryTime}")
            appendLine("--------------------------------")
            appendLine("Customer: ${order.customerName}")
            if (order.customerPhone.isNotBlank()) appendLine("Phone: ${order.customerPhone}")
            appendLine("Item: ${order.cakeName} (${order.flavour}, ${order.weight}) × ${order.quantity}")
            appendLine("Subtotal: ${CurrencyUtils.formatRupees(subtotal)}")
            append(discountLine)
            appendLine("*Final Total: ${CurrencyUtils.formatRupees(order.finalTotal)}*")
            appendLine("Payment: ${order.paymentStatus} | Status: ${order.orderStatus}")
            if (order.notes.isNotBlank()) appendLine("Note: ${order.notes}")
            appendLine("Thank you for celebrating with Poonam Cake!")
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Poonam Cake Receipt - ${order.barcodeId}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Poonam Cake Bill"))
    }

    private fun buildReceiptHtml(order: CakeOrderEntity): String {
        val subtotal = order.basePrice * order.quantity
        val discountInfo = if (order.discountAmount > 0.0) {
            "<tr><td>Discount (${if (order.discountType == "PERCENT") "${order.discountValue.toInt()}%" else "Flat ₹"})</td><td style='text-align:right;color:#b93848;'>- ${CurrencyUtils.formatRupees(order.discountAmount)}</td></tr>"
        } else {
            ""
        }
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <style>
                body { font-family: sans-serif; color: #2e1e19; padding: 24px; max-width: 480px; margin: auto; }
                .header { text-align: center; border-bottom: 2px dashed #d8c2ba; padding-bottom: 12px; margin-bottom: 16px; }
                .brand { font-size: 26px; font-weight: bold; color: #c2436b; margin: 0; }
                .sub { font-size: 12px; color: #6d5750; margin-top: 4px; }
                table { width: 100%; border-collapse: collapse; margin-top: 12px; }
                td { padding: 6px 0; font-size: 14px; }
                .total-row td { border-top: 2px solid #5c3a2e; font-size: 17px; font-weight: bold; padding-top: 10px; color: #5c3a2e; }
                .badge { display: inline-block; background: #ffd9e2; color: #4b0c23; padding: 4px 10px; border-radius: 12px; font-size: 12px; font-weight: bold; }
                .footer { text-align: center; margin-top: 22px; font-size: 12px; color: #6d5750; border-top: 1px dashed #d8c2ba; padding-top: 12px; }
              </style>
            </head>
            <body>
              <div class="header">
                <p class="brand">Poonam Cake</p>
                <div class="sub">Artisanal Cakes &amp; Bakery Studio • Invoice #${order.barcodeId}</div>
              </div>
              <table>
                <tr><td><strong>Customer:</strong></td><td style="text-align:right;">${escapeHtml(order.customerName)}</td></tr>
                <tr><td><strong>Phone:</strong></td><td style="text-align:right;">${escapeHtml(order.customerPhone)}</td></tr>
                <tr><td><strong>Order Date:</strong></td><td style="text-align:right;">${DateUtils.formatDisplayDate(order.orderDate)}</td></tr>
                <tr><td><strong>Delivery:</strong></td><td style="text-align:right;">${DateUtils.formatDisplayDate(order.deliveryDate)} at ${escapeHtml(order.deliveryTime)}</td></tr>
              </table>
              <hr style="border:none;border-top:1px dashed #d8c2ba;margin:14px 0;" />
              <table>
                <tr>
                  <td><strong>${escapeHtml(order.cakeName)}</strong><br/><span style="font-size:12px;color:#6d5750;">${escapeHtml(order.flavour)} • ${escapeHtml(order.weight)} × ${order.quantity}</span></td>
                  <td style="text-align:right;">${CurrencyUtils.formatRupees(subtotal)}</td>
                </tr>
                $discountInfo
                <tr class="total-row">
                  <td>Final Total</td>
                  <td style="text-align:right;">${CurrencyUtils.formatRupees(order.finalTotal)}</td>
                </tr>
              </table>
              <p style="margin-top:14px;"><span class="badge">Payment: ${escapeHtml(order.paymentStatus)}</span> <span class="badge">Order: ${escapeHtml(order.orderStatus)}</span></p>
              ${if (order.notes.isNotBlank()) "<p style='font-size:12px;color:#6d5750;'><strong>Cake Note:</strong> ${escapeHtml(order.notes)}</p>" else ""}
              <div class="footer">Thank you for celebrating with Poonam Cake!</div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun escapeHtml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
