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
            TransactionType.DEBT -> "وَصْلُ دَيْن"
            TransactionType.PAYMENT -> "وَصْلُ تَسْدِيدِ دَيْن"
            TransactionType.REVERSAL_DEBT -> "إِشْعَارُ تَصْحِيحِ دَيْن"
            TransactionType.REVERSAL_PAYMENT -> "إِشْعَارُ تَصْحِيحِ تَسْدِيد"
        }
        val personRowLabel = if (isPayment) "استلمنا من السيد:" else "اسم الشخص:"
        val amountRowLabel = when (txType) {
            TransactionType.DEBT -> "مبلغ الدين:"
            TransactionType.PAYMENT -> "مبلغ التسديد:"
            TransactionType.REVERSAL_DEBT, TransactionType.REVERSAL_PAYMENT -> "مبلغ التصحيح:"
        }
        val amountWords = ArabicFormatters.arabicNumberToWordsIqd(tx.amount)
        val receiptNo = ArabicFormatters.formatReceiptNumber(tx.receiptNumber)
        val dateStr = ArabicFormatters.formatDate(tx.createdAt)
        val timeStr = ArabicFormatters.formatTime(tx.createdAt)
        val operatorFull = "${tx.recordedByRole} ${tx.recordedByName}".trim()
        val remainingClass = if (tx.balanceAfter > 0L) "val val-remaining" else "val val-paid"

        val iconUser = """<svg class="ri" viewBox="0 0 24 24"><path fill="#0E4D31" d="M12 12a4 4 0 1 0-4-4 4 4 0 0 0 4 4Zm0 2c-3.33 0-8 1.67-8 5v2h16v-2c0-3.33-4.67-5-8-5Z"/></svg>"""
        val iconCash = """<svg class="ri" viewBox="0 0 24 24"><path fill="#0E4D31" d="M3 6h18v12H3V6Zm2 2v8h14V8H5Zm7 1.5A2.5 2.5 0 1 1 9.5 12 2.5 2.5 0 0 1 12 9.5Z"/></svg>"""
        val iconPen = """<svg class="ri" viewBox="0 0 24 24"><path fill="#0E4D31" d="m14.06 9.02.92.92L5.92 19H5v-.92l9.06-9.06M17.66 3c-.25 0-.51.1-.7.29l-1.83 1.83 3.75 3.75 1.83-1.83a1 1 0 0 0 0-1.41l-2.34-2.34c-.2-.2-.45-.29-.71-.29Z"/></svg>"""
        val iconWallet = """<svg class="ri" viewBox="0 0 24 24"><path fill="#0E4D31" d="M21 7H5a2 2 0 0 1 0-4h14v2H5v1h16a1 1 0 0 1 1 1v12a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a3 3 0 0 1 3-3h14v2H5a1 1 0 0 0-1 1v14h16V7Zm-4 5a1.5 1.5 0 1 0 1.5 1.5A1.5 1.5 0 0 0 17 12Z"/></svg>"""
        val iconCal = """<svg class="ri" viewBox="0 0 24 24"><path fill="#0E4D31" d="M7 2v2H5a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-2V2h-2v2H9V2H7Zm12 7H5V8h14v1Z"/></svg>"""
        val iconClock = """<svg class="ri" viewBox="0 0 24 24"><path fill="#0E4D31" d="M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2Zm1 11h-4V7h2v4h2v2Z"/></svg>"""
        val iconStaff = """<svg class="ri" viewBox="0 0 24 24"><path fill="#0E4D31" d="M10 12a4 4 0 1 0-4-4 4 4 0 0 0 4 4Zm0 2c-2.67 0-8 1.34-8 4v2h10v-2c0-1.1.45-2.06 1.24-2.85A11.4 11.4 0 0 0 10 14Zm10.3-1.4-4.24 4.24-2.12-2.12-1.41 1.41 3.53 3.54 5.66-5.66-1.42-1.41Z"/></svg>"""

        val bookSvg = """
          <svg width="64" height="48" viewBox="0 0 90 66" xmlns="http://www.w3.org/2000/svg">
            <path d="M12 46 Q45 64 78 40" fill="none" stroke="#C59B27" stroke-width="2.4" stroke-linecap="round"/>
            <path d="M68 42 Q76 28 84 36 Q75 45 68 42Z" fill="#C59B27"/>
            <g transform="rotate(-12 45 30)">
              <rect x="27" y="10" width="38" height="42" rx="4" fill="#F3EFE4" stroke="#C59B27" stroke-width="1"/>
              <rect x="24" y="7" width="38" height="42" rx="4" fill="#0E4D31"/>
              <rect x="29" y="7" width="5" height="42" fill="#C59B27"/>
              <line x1="38" y1="18" x2="55" y2="18" stroke="#D9B24C" stroke-width="2" stroke-linecap="round"/>
              <line x1="38" y1="24" x2="55" y2="24" stroke="#D9B24C" stroke-width="2" stroke-linecap="round"/>
              <line x1="38" y1="30" x2="51" y2="30" stroke="#D9B24C" stroke-width="2" stroke-linecap="round"/>
            </g>
          </svg>
        """.trimIndent()

        val duplicateBanner = if (isDuplicate) {
            """<div class="duplicate-stamp">★ نسخة ثانية ★</div>"""
        } else {
            ""
        }
        val reasonRow = if (!tx.reversalReason.isNullOrBlank()) {
            """
            <div class="row">
              $iconPen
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
              background: #FBF9F3;
            }
            .sheet {
              background: #FBF9F3;
              padding: 4px;
            }
            .outer-frame {
              border: 1.8px solid #0E4D31;
              padding: 3.5px;
              background: #FBF9F3;
            }
            .inner-frame {
              border: 1.1px solid #C59B27;
              padding: 10px 10px 12px;
              position: relative;
            }
            .corner {
              position: absolute;
              width: 14px;
              height: 14px;
              border-color: #0E4D31;
            }
            .c-tr { top: 2px; right: 2px; border-top: 2px solid #0E4D31; border-right: 2px solid #0E4D31; border-top-right-radius: 6px; }
            .c-tl { top: 2px; left: 2px; border-top: 2px solid #0E4D31; border-left: 2px solid #0E4D31; border-top-left-radius: 6px; }
            .c-br { bottom: 2px; right: 2px; border-bottom: 2px solid #0E4D31; border-right: 2px solid #0E4D31; border-bottom-right-radius: 6px; }
            .c-bl { bottom: 2px; left: 2px; border-bottom: 2px solid #0E4D31; border-left: 2px solid #0E4D31; border-bottom-left-radius: 6px; }
            .header {
              text-align: center;
              margin-bottom: 6px;
            }
            .app-name {
              font-family: 'Amiri', 'Traditional Arabic', Georgia, serif;
              font-size: 21px;
              font-weight: 800;
              color: #0E4D31;
              margin: 0;
              line-height: 1.2;
            }
            .sub-wrap {
              display: flex;
              align-items: center;
              justify-content: center;
              gap: 6px;
              margin: 3px auto 8px;
              width: 82%;
            }
            .sub-line {
              flex: 1;
              height: 1px;
              background: #C59B27;
              opacity: 0.65;
            }
            .app-sub {
              font-size: 10px;
              color: #13241B;
              white-space: nowrap;
            }
            .cartouche {
              display: inline-block;
              background: #FFFFFF;
              border: 1.6px solid #0E4D31;
              box-shadow: inset 0 0 0 2px #FFFFFF, inset 0 0 0 3px #C59B27;
              border-radius: 18px 4px 18px 4px;
              padding: 6px 22px;
              font-family: 'Amiri', 'Traditional Arabic', Georgia, serif;
              font-size: 22px;
              font-weight: 800;
              color: #0E4D31;
              margin: 2px 0;
            }
            .gold-arc {
              width: 48%;
              height: 2px;
              margin: 4px auto 6px;
              background: linear-gradient(90deg, transparent, #C59B27, transparent);
            }
            .duplicate-stamp {
              margin: 4px auto;
              display: inline-block;
              border: 1.4px dashed #B91C1C;
              color: #B91C1C;
              background: #FEF2F2;
              font-size: 11px;
              font-weight: 800;
              padding: 2px 10px;
              border-radius: 8px;
            }
            .receipt-no {
              margin: 4px auto 12px;
              text-align: center;
              font-size: 12px;
              font-weight: 700;
            }
            .receipt-no span {
              display: inline-block;
              border: 1px solid #C59B27;
              padding: 3px 16px;
              border-radius: 20px;
              background: #F8F1DC;
              color: #13241B;
            }
            .receipt-no b {
              color: #C59B27;
              margin: 0 5px;
              font-size: 10px;
            }
            .row {
              display: flex;
              align-items: center;
              padding: 5px 0;
              border-bottom: 1px solid rgba(197, 155, 39, 0.25);
              font-size: 11.5px;
            }
            .ri {
              width: 14px;
              height: 14px;
              margin-left: 5px;
              flex-shrink: 0;
            }
            .label {
              font-weight: 700;
              color: #0E4D31;
              white-space: nowrap;
            }
            .dots {
              flex: 1;
              border-bottom: 1px dotted #9FB0A5;
              margin: 0 5px;
              height: 8px;
            }
            .val {
              font-weight: 700;
              color: #13241B;
              text-align: left;
            }
            .val-amount {
              font-size: 13px;
              font-weight: 800;
            }
            .val-remaining {
              font-size: 13px;
              font-weight: 800;
              color: #8B1E1E;
            }
            .val-paid {
              font-size: 13px;
              font-weight: 800;
              color: #0E4D31;
            }
            .mid-ornament {
              display: flex;
              align-items: center;
              gap: 6px;
              margin: 10px 0 8px;
            }
            .mid-ornament span {
              flex: 1;
              height: 1px;
              background: rgba(197, 155, 39, 0.55);
            }
            .mid-ornament b {
              color: #C59B27;
              font-size: 11px;
            }
            .sig-area {
              margin-top: 6px;
              display: flex;
              justify-content: space-between;
              align-items: flex-end;
              font-size: 11px;
            }
            .sig-col {
              width: 58%;
              font-weight: 700;
              color: #13241B;
            }
            .sig-line {
              margin-top: 16px;
              border-bottom: 1px dotted #9FB0A5;
              width: 90%;
            }
            .seal {
              text-align: center;
              color: #0E4D31;
              font-family: 'Amiri', 'Traditional Arabic', Georgia, serif;
              font-weight: 800;
              font-size: 12px;
            }
            .seal-top {
              color: #C59B27;
              font-size: 10px;
              letter-spacing: 1px;
            }
            .seal-line {
              margin-top: 2px;
              height: 1.5px;
              background: #C59B27;
              width: 64px;
            }
            .cut-row {
              margin-top: 8px;
              display: flex;
              align-items: center;
              gap: 4px;
            }
            .cut-dash {
              flex: 1;
              border-top: 1.2px dashed #9FB0A5;
            }
            .cut-scissors {
              color: #0E4D31;
              font-size: 13px;
            }
            .thank-you {
              text-align: center;
              font-size: 10px;
              color: #5A6E63;
              padding: 4px 0 2px;
            }
          </style>
        </head>
        <body>
          <div class="sheet">
            <div class="outer-frame">
              <div class="inner-frame">
                <div class="corner c-tr"></div>
                <div class="corner c-tl"></div>
                <div class="corner c-br"></div>
                <div class="corner c-bl"></div>

                <div class="header">
                  $bookSvg
                  <div class="app-name">سجل الديون</div>
                  <div class="sub-wrap">
                    <span class="sub-line"></span>
                    <span class="app-sub">لإدارة الديون بكل سهولة</span>
                    <span class="sub-line"></span>
                  </div>
                  <div class="cartouche">$title</div>
                  <div class="gold-arc"></div>
                  $duplicateBanner
                </div>

                <div class="receipt-no">
                  <span>رقم الوصل: <b>◆</b> ${escapeHtml(receiptNo)}</span>
                </div>

                <div class="row">
                  $iconUser
                  <span class="label">$personRowLabel</span>
                  <span class="dots"></span>
                  <span class="val">${escapeHtml(tx.personName)}</span>
                </div>

                <div class="row">
                  $iconCash
                  <span class="label">$amountRowLabel</span>
                  <span class="dots"></span>
                  <span class="val val-amount">${escapeHtml(ArabicFormatters.formatIqd(tx.amount))}</span>
                </div>

                <div class="row">
                  $iconPen
                  <span class="label">المبلغ كتابة:</span>
                  <span class="dots"></span>
                  <span class="val" style="font-size:10.5px;">${escapeHtml(amountWords)}</span>
                </div>

                <div class="row">
                  $iconWallet
                  <span class="label">الباقي عليه:</span>
                  <span class="dots"></span>
                  <span class="$remainingClass">${escapeHtml(ArabicFormatters.formatIqd(tx.balanceAfter))}</span>
                </div>

                $reasonRow

                <div class="row">
                  $iconCal
                  <span class="label">التاريخ:</span>
                  <span class="dots"></span>
                  <span class="val">$dateStr</span>
                </div>

                <div class="row">
                  $iconClock
                  <span class="label">الوقت:</span>
                  <span class="dots"></span>
                  <span class="val">$timeStr</span>
                </div>

                <div class="row">
                  $iconStaff
                  <span class="label">سجّله:</span>
                  <span class="dots"></span>
                  <span class="val">${escapeHtml(operatorFull)}</span>
                </div>

                <div class="mid-ornament"><span></span><b>❖</b><span></span></div>

                <div class="sig-area">
                  <div class="sig-col">
                    التوقيع
                    <div class="sig-line"></div>
                  </div>
                  <div class="seal">
                    <div class="seal-top">❧ ❖ ❧</div>
                    <div>سجل الديون</div>
                    <div class="seal-line"></div>
                  </div>
                </div>
              </div>
            </div>

            <div class="cut-row">
              <div class="cut-dash"></div>
              <span class="cut-scissors">✂</span>
            </div>
            <div class="thank-you">◆ شكراً لتعاملكم معنا ◆</div>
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
