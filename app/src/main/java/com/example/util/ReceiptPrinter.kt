package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.TransactionType
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReceiptPrinter {

    private tailrec fun Context?.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun escapeHtml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    fun printTransactionReceipt(
        context: Context,
        tx: LedgerTransaction,
        isDuplicate: Boolean,
        onPrintStarted: () -> Unit = {},
    ) {
        val html = build80mmReceiptHtml(tx, isDuplicate)
        val jobName = "وصل_${ArabicFormatters.formatReceiptNumber(tx.receiptNumber)}"
        printHtml80mm(context, jobName, html, onPrintStarted)
    }

    fun printPersonStatement(
        context: Context,
        person: Person,
        transactions: List<LedgerTransaction>,
        printedBy: String,
    ) {
        val html = buildStatementHtml(person, transactions, printedBy)
        val jobName = "كشف_حساب_${person.name}"
        printHtml80mm(context, jobName, html) {}
    }

    private fun printHtml80mm(
        context: Context,
        jobName: String,
        html: String,
        onPrintStarted: () -> Unit,
    ) {
        val activity = context.findActivity() ?: return
        val webView = WebView(activity)
        webView.settings.allowFileAccess = false
        webView.settings.javaScriptEnabled = false
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean = true

            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    ?: return
                val adapter = webView.createPrintDocumentAdapter(jobName)
                // 80mm width ≈ 3150 mils (80 / 25.4 * 1000)
                val media80mm = PrintAttributes.MediaSize(
                    "THERMAL_80MM",
                    "80mm Thermal Roll",
                    3150,
                    11693
                )
                val attrs = PrintAttributes.Builder()
                    .setMediaSize(media80mm)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(jobName, adapter, attrs)
                onPrintStarted()
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun build80mmReceiptHtml(tx: LedgerTransaction, isDuplicate: Boolean): String {
        val txType = tx.resolvedType()
        val isPayment = txType == TransactionType.PAYMENT
        val title = when (txType) {
            TransactionType.DEBT -> "وَصلُ دَيْن"
            TransactionType.PAYMENT -> "وَصلُ تَسْدِيدِ دَيْن"
            TransactionType.REVERSAL_DEBT -> "إشْعَارُ تَصْحِيحِ دَيْن"
            TransactionType.REVERSAL_PAYMENT -> "إشْعَارُ تَصْحِيحِ تَسْدِيد"
        }
        val personRowLabel = if (isPayment) "استلمنا من السيد:" else "اسم الشخص:"
        val amountRowLabel = when (txType) {
            TransactionType.DEBT -> "مبلغ الدين:"
            TransactionType.PAYMENT -> "مبلغ التسديد:"
            TransactionType.REVERSAL_DEBT, TransactionType.REVERSAL_PAYMENT -> "مبلغ التصحيح:"
        }
        val balanceRowLabel = if (isPayment) "الباقي عليه بعد التسديد:" else "مجموع الباقي عليه:"
        val amountWords = ArabicFormatters.arabicNumberToWordsIqd(tx.amount)
        val receiptNo = ArabicFormatters.formatReceiptNumber(tx.receiptNumber)
        val dateStr = ArabicFormatters.formatDate(tx.createdAt)
        val timeStr = ArabicFormatters.formatTime(tx.createdAt)
        val operatorFull = "${tx.recordedByRole} ${tx.recordedByName}".trim()
        val duplicateBanner = if (isDuplicate) {
            """<div class="duplicate-stamp">★ نسخة ثانية ★</div>"""
        } else {
            ""
        }
        val reasonRow = if (!tx.reversalReason.isNullOrBlank()) {
            """
            <div class="row">
              <span class="label">سبب التصحيح:</span>
              <span class="dots"></span>
              <span class="val">${escapeHtml(tx.reversalReason)}</span>
            </div>
            """.trimIndent()
        } else {
            ""
        }

        return """
        <!DOCTYPE html>
        <html lang="ar" dir="rtl">
        <head>
          <meta charset="UTF-8" />
          <style>
            @page { size: 80mm auto; margin: 2mm; }
            * { box-sizing: border-box; }
            body {
              margin: 0;
              padding: 4px;
              width: 76mm;
              font-family: 'Segoe UI', Tahoma, Arial, sans-serif;
              color: #13241B;
              background: #FFFFFF;
            }
            .outer-frame {
              border: 2.5px solid #0A5C36;
              padding: 4px;
              background: #FFFFFF;
            }
            .inner-frame {
              border: 1.5px solid #C59B27;
              padding: 10px 9px;
              position: relative;
            }
            .header {
              text-align: center;
              margin-bottom: 8px;
            }
            .app-name {
              font-size: 18px;
              font-weight: 800;
              color: #0A5C36;
              margin: 0;
            }
            .app-sub {
              font-size: 10px;
              color: #5A6E63;
              margin: 2px 0 6px;
            }
            .title-box {
              display: inline-block;
              border: 1.5px solid #C59B27;
              background: #F4FAF6;
              color: #0A5C36;
              font-size: 17px;
              font-weight: 800;
              padding: 4px 18px;
              border-radius: 16px;
              margin: 4px 0;
            }
            .duplicate-stamp {
              margin: 6px auto 2px;
              display: inline-block;
              border: 1.5px dashed #B91C1C;
              color: #B91C1C;
              background: #FEF2F2;
              font-size: 12px;
              font-weight: 800;
              padding: 2px 12px;
              border-radius: 8px;
            }
            .receipt-no {
              margin: 6px auto 10px;
              text-align: center;
              font-size: 12px;
              font-weight: 700;
              color: #13241B;
            }
            .receipt-no span {
              border: 1px solid #C59B27;
              padding: 2px 10px;
              border-radius: 12px;
              background: #FDF8E7;
            }
            .row {
              display: flex;
              align-items: baseline;
              margin: 7px 0;
              font-size: 12px;
            }
            .label {
              font-weight: 700;
              color: #0A5C36;
              white-space: nowrap;
            }
            .dots {
              flex: 1;
              border-bottom: 1px dotted #9FB3A7;
              margin: 0 5px;
            }
            .val {
              font-weight: 700;
              color: #13241B;
              text-align: left;
            }
            .val-amount {
              font-size: 14px;
              font-weight: 800;
              color: #0A5C36;
            }
            .words-box {
              background: #F4F7F5;
              border: 1px solid #D8E6DE;
              border-radius: 6px;
              padding: 5px 8px;
              margin: 6px 0;
              font-size: 11px;
              font-weight: 700;
              color: #13241B;
              text-align: center;
            }
            .sig-area {
              margin-top: 14px;
              display: flex;
              justify-content: space-between;
              align-items: flex-end;
              font-size: 11px;
            }
            .sig-line {
              width: 55%;
              text-align: center;
              border-bottom: 1px dashed #64748B;
              padding-bottom: 16px;
              font-weight: 700;
              color: #5A6E63;
            }
            .seal {
              border: 1.5px solid #0A5C36;
              color: #0A5C36;
              border-radius: 10px;
              padding: 4px 8px;
              font-size: 10px;
              font-weight: 800;
            }
            .cut-line {
              margin-top: 10px;
              padding-top: 6px;
              border-top: 1px dashed #94A3B8;
              text-align: center;
              font-size: 10px;
              color: #5A6E63;
            }
          </style>
        </head>
        <body>
          <div class="outer-frame">
            <div class="inner-frame">
              <div class="header">
                <div class="app-name">Debt Register</div>
                <div class="app-sub">لإدارة الديون بكل سهولة وتنظيم</div>
                <div class="title-box">$title</div>
                $duplicateBanner
              </div>
              <div class="receipt-no"><span>رقم الوصل: $receiptNo</span></div>

              <div class="row">
                <span class="label">$personRowLabel</span>
                <span class="dots"></span>
                <span class="val">${escapeHtml(tx.personName)}</span>
              </div>

              <div class="row">
                <span class="label">$amountRowLabel</span>
                <span class="dots"></span>
                <span class="val val-amount">${escapeHtml(ArabicFormatters.formatIqd(tx.amount))}</span>
              </div>

              <div class="words-box">
                المبلغ كتابة: ${escapeHtml(amountWords)}
              </div>

              <div class="row">
                <span class="label">$balanceRowLabel</span>
                <span class="dots"></span>
                <span class="val">${escapeHtml(ArabicFormatters.formatIqd(tx.balanceAfter))}</span>
              </div>

              $reasonRow

              <div class="row">
                <span class="label">التاريخ:</span>
                <span class="dots"></span>
                <span class="val">$dateStr</span>
              </div>

              <div class="row">
                <span class="label">الوقت:</span>
                <span class="dots"></span>
                <span class="val">$timeStr</span>
              </div>

              <div class="row">
                <span class="label">سجّله:</span>
                <span class="dots"></span>
                <span class="val">${escapeHtml(operatorFull)}</span>
              </div>

              <div class="sig-area">
                <div class="sig-line">التوقيع</div>
                <div class="seal">Debt Register</div>
              </div>

              <div class="cut-line">✂ ─── شكراً لتعاملكم معنا ───</div>
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun buildStatementHtml(
        person: Person,
        transactions: List<LedgerTransaction>,
        printedBy: String,
    ): String {
        val sortedTx = transactions.sortedBy { it.receiptNumber }
        val rows = sortedTx.joinToString("\n") { tx ->
            val tLabel = tx.resolvedType().arabicLabel
            val dt = "${ArabicFormatters.formatDate(tx.createdAt)} ${ArabicFormatters.formatTime(tx.createdAt)}"
            """
            <tr>
              <td>${ArabicFormatters.formatReceiptNumber(tx.receiptNumber)}</td>
              <td>${escapeHtml(tLabel)}</td>
              <td>${escapeHtml(ArabicFormatters.formatIqd(tx.amount))}</td>
              <td>${escapeHtml(ArabicFormatters.formatIqd(tx.balanceAfter))}</td>
              <td>$dt<br/><small>${escapeHtml(tx.recordedByName)}</small></td>
            </tr>
            """.trimIndent()
        }
        val printDate = SimpleDateFormat("yyyy/MM/dd h:mm a", Locale.US).format(Date())

        return """
        <!DOCTYPE html>
        <html lang="ar" dir="rtl">
        <head>
          <meta charset="UTF-8" />
          <style>
            @page { size: 80mm auto; margin: 2mm; }
            body {
              margin: 0;
              padding: 4px;
              width: 76mm;
              font-family: 'Segoe UI', Tahoma, Arial, sans-serif;
              color: #13241B;
            }
            .outer { border: 2px solid #0A5C36; padding: 3px; }
            .inner { border: 1px solid #C59B27; padding: 8px; }
            h2 { text-align: center; color: #0A5C36; margin: 2px 0; font-size: 16px; }
            .sub { text-align: center; color: #5A6E63; font-size: 10px; margin-bottom: 8px; }
            .summary {
              background: #F2FAF5;
              border: 1px solid #C59B27;
              border-radius: 6px;
              padding: 6px;
              font-size: 11px;
              margin-bottom: 8px;
            }
            .summary div { display: flex; justify-content: space-between; margin: 3px 0; }
            table { width: 100%; border-collapse: collapse; font-size: 9.5px; }
            th { background: #0A5C36; color: #FFFFFF; padding: 4px 2px; text-align: right; }
            td { border-bottom: 1px solid #DCE7E0; padding: 4px 2px; vertical-align: top; }
            .footer { margin-top: 8px; text-align: center; font-size: 9px; color: #5A6E63; }
          </style>
        </head>
        <body>
          <div class="outer">
            <div class="inner">
              <h2>كشف حساب: ${escapeHtml(person.name)}</h2>
              <div class="sub">Debt Register • طُبع بواسطة: ${escapeHtml(printedBy)}</div>
              <div class="summary">
                <div><strong>مجموع الديون:</strong><span>${escapeHtml(ArabicFormatters.formatIqd(person.totalDebt))}</span></div>
                <div><strong>مجموع المسدد:</strong><span>${escapeHtml(ArabicFormatters.formatIqd(person.totalPaid))}</span></div>
                <div><strong>الباقي عليه:</strong><span>${escapeHtml(ArabicFormatters.formatIqd(person.remaining))}</span></div>
              </div>
              <table>
                <thead>
                  <tr>
                    <th>رقم</th>
                    <th>النوع</th>
                    <th>المبلغ</th>
                    <th>الباقي</th>
                    <th>التاريخ</th>
                  </tr>
                </thead>
                <tbody>
                  $rows
                </tbody>
              </table>
              <div class="footer">تاريخ الطباعة: $printDate</div>
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun buildJsonBackup(
        people: List<Person>,
        transactions: List<LedgerTransaction>,
        exportedBy: String,
    ): String {
        val root = JSONObject()
        root.put("app", "Debt Register")
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
        root.put("exportedBy", exportedBy)

        val peopleArray = JSONArray()
        for (p in people) {
            peopleArray.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("totalDebtIqd", p.totalDebt)
                    put("totalPaidIqd", p.totalPaid)
                    put("remainingIqd", p.remaining)
                    put("createdBy", "${p.createdByRole} ${p.createdByName}")
                }
            )
        }
        root.put("people", peopleArray)

        val txArray = JSONArray()
        for (tx in transactions.sortedBy { it.receiptNumber }) {
            txArray.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("receiptNumber", ArabicFormatters.formatReceiptNumber(tx.receiptNumber))
                    put("personId", tx.personId)
                    put("personName", tx.personName)
                    put("type", tx.type)
                    put("typeArabic", tx.resolvedType().arabicLabel)
                    put("amountIqd", tx.amount)
                    put("amountWords", ArabicFormatters.arabicNumberToWordsIqd(tx.amount))
                    put("balanceAfterIqd", tx.balanceAfter)
                    put("recordedByName", tx.recordedByName)
                    put("recordedByRole", tx.recordedByRole)
                    put("printCount", tx.printCount)
                    put("date", ArabicFormatters.formatDate(tx.createdAt))
                    put("time", ArabicFormatters.formatTime(tx.createdAt))
                    if (!tx.reversedTxId.isNullOrBlank()) put("reversedTxId", tx.reversedTxId)
                    if (!tx.reversalReason.isNullOrBlank()) put("reversalReason", tx.reversalReason)
                }
            )
        }
        root.put("transactions", txArray)
        return root.toString(2)
    }
}
