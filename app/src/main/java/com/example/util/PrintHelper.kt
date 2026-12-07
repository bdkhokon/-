package com.example.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.Product
import com.example.data.Sale

object PrintHelper {
  private fun escapeHtml(input: String): String =
    input
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .replace("'", "&#39;")

  fun printHtml(context: Context, jobName: String, bodyHtml: String) {
    val fullHtml =
      """
      <!DOCTYPE html>
      <html lang="bn">
      <head>
      <meta charset="UTF-8">
      <style>
      body{font-family:sans-serif;color:#000;background:#fff;margin:16px}
      .rc{width:280px;margin:0 auto;font-size:14px}
      .rr{display:flex;justify-content:space-between;gap:8px;margin:4px 0}
      hr{border:0;border-top:1px dashed #000;margin:8px 0}
      .lbs{display:flex;flex-wrap:wrap;gap:8px}
      .lb{width:190px;border:1px dashed #666;padding:6px;text-align:center;font-size:12px;break-inside:avoid}
      </style>
      </head>
      <body>$bodyHtml</body>
      </html>
      """
        .trimIndent()

    val webView = WebView(context)
    webView.webViewClient =
      object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
          val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
          val printAdapter = webView.createPrintDocumentAdapter(jobName)
          printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
        }
      }
    webView.loadDataWithBaseURL(null, fullHtml, "text/html", "UTF-8", null)
  }

  fun printSaleReceipt(context: Context, shopName: String, sale: Sale) {
    val itemsHtml =
      sale.parsedItems().joinToString("") { item ->
        """<div class="rr"><span>${escapeHtml(item.name)} × ${toBengaliDigits(item.quantity)}</span><span>${escapeHtml(formatTaka(item.quantity * item.price))}</span></div>"""
      }
    val customerRow =
      if (sale.customerName.isNotBlank()) {
        """<div>কাস্টমার: ${escapeHtml(sale.customerName)}</div>"""
      } else {
        ""
      }
    val dueRow =
      if (sale.paid < sale.total) {
        """<div class="rr"><span>বাকি</span><span>${escapeHtml(formatTaka(sale.total - sale.paid))}</span></div>"""
      } else {
        ""
      }
    val html =
      """
      <div class="rc">
        <h3 style="text-align:center;margin:0 0 4px">${escapeHtml(shopName)}</h3>
        <div style="text-align:center;margin-bottom:6px">${escapeHtml(formatBengaliDateTime(sale.createdAt))}</div>
        $customerRow
        <hr>
        $itemsHtml
        <hr>
        <div class="rr"><b>মোট</b><b>${escapeHtml(formatTaka(sale.total))}</b></div>
        <div class="rr"><span>পরিশোধ</span><span>${escapeHtml(formatTaka(sale.paid))}</span></div>
        $dueRow
        <hr>
        <div style="text-align:center">ধন্যবাদ, আবার আসবেন!</div>
      </div>
      """
        .trimIndent()
    printHtml(context, "$shopName - রসিদ", html)
  }

  fun printProductLabels(
    context: Context,
    shopName: String,
    items: List<Pair<Product, Int>>,
  ) {
    val blocks = StringBuilder()
    items.forEach { (product, copies) ->
      val safeCopies = copies.coerceIn(1, 200)
      val block =
        """<div class="lb"><b>${escapeHtml(shopName)}</b><div>${escapeHtml(product.name)}</div>${Code128Encoder.toSvg(product.barcode)}<div>${escapeHtml(product.barcode)}</div><b>${escapeHtml(formatTaka(product.sellPrice))}</b></div>"""
      repeat(safeCopies) { blocks.append(block) }
    }
    printHtml(context, "$shopName - বারকোড লেবেল", """<div class="lbs">$blocks</div>""")
  }

  fun printSalesReport(
    context: Context,
    shopName: String,
    todaySalesCount: Int,
    todaySalesTotal: Double,
    totalSales: Double,
    totalProfit: Double,
    totalDue: Double,
    products: List<Product>,
  ) {
    val stockRows =
      products.joinToString("") { p ->
        """<div class="rr"><span>${escapeHtml(p.name)}</span><span>${toBengaliDigits(p.stock)} পিস</span></div>"""
      }
    val html =
      """
      <div class="rc" style="width:100%;max-width:600px">
        <h2 style="margin:0 0 4px">${escapeHtml(shopName)} - বিক্রির রিপোর্ট</h2>
        <div>${escapeHtml(currentBengaliDate())}</div>
        <hr>
        <div class="rr"><b>আজকের বিক্রি (${toBengaliDigits(todaySalesCount)} বার)</b><b>${escapeHtml(formatTaka(todaySalesTotal))}</b></div>
        <div class="rr"><span>সর্বমোট বিক্রি</span><span>${escapeHtml(formatTaka(totalSales))}</span></div>
        <div class="rr"><span>আনুমানিক লাভ</span><span>${escapeHtml(formatTaka(totalProfit))}</span></div>
        <div class="rr"><span>মোট বাকি</span><span>${escapeHtml(formatTaka(totalDue))}</span></div>
        <hr>
        <b>স্টক তালিকা</b>
        $stockRows
      </div>
      """
        .trimIndent()
    printHtml(context, "$shopName - বিক্রির রিপোর্ট", html)
  }
}
