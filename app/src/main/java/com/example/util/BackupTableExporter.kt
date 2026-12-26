package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.TransactionType
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class BackupOperationFilter(val label: String) {
    ALL("كل العمليات"),
    DEBTS_ONLY("الديون فقط"),
    PAYMENTS_ONLY("التسديد فقط"),
}

enum class PrintPaperSize(val label: String) {
    A4("ورق A4"),
    THERMAL_80MM("طابعة حرارية 80 ملم"),
}

data class BackupTableRow(
    val serial: Int,
    val personId: String,
    val personName: String,
    val operationLabel: String,
    val isDebt: Boolean,
    val isPayment: Boolean,
    val debtAmountText: String,
    val paymentAmountText: String,
    val remainingAfterText: String,
    val dateText: String,
    val timeText: String,
    val recordedByText: String,
    val debtNumeric: Long,
    val paymentNumeric: Long,
    val remainingAfterNumeric: Long,
)

data class BackupTableReport(
    val rows: List<BackupTableRow>,
    val totalDebt: Long,
    val totalPaid: Long,
    val totalRemaining: Long,
    val peopleCount: Int,
    val generatedAtText: String,
    val fileDateStamp: String,
    val filterSummaryText: String,
)

object BackupTableExporter {

    fun formatDinars(amount: Long): String =
        "${ArabicFormatters.formatPlainNumber(amount)} دينار"

    fun buildReport(
        people: List<Person>,
        transactions: List<LedgerTransaction>,
        selectedPersonId: String?,
        operationFilter: BackupOperationFilter,
        fromMillis: Long?,
        toMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
    ): BackupTableReport {
        val sortedOldestFirst = transactions.sortedWith(
            compareBy<LedgerTransaction> { it.createdAt?.toDate()?.time ?: 0L }
                .thenBy { it.receiptNumber }
        )

        val filtered = sortedOldestFirst.filter { tx ->
            val matchesPerson = selectedPersonId == null || tx.personId == selectedPersonId
            val type = tx.resolvedType()
            val matchesOp = when (operationFilter) {
                BackupOperationFilter.ALL -> true
                BackupOperationFilter.DEBTS_ONLY ->
                    type == TransactionType.DEBT || type == TransactionType.REVERSAL_DEBT
                BackupOperationFilter.PAYMENTS_ONLY ->
                    type == TransactionType.PAYMENT || type == TransactionType.REVERSAL_PAYMENT
            }
            val txTime = tx.createdAt?.toDate()?.time
            val matchesFrom = fromMillis == null || (txTime != null && txTime >= startOfDay(fromMillis))
            val matchesTo = toMillis == null || (txTime != null && txTime <= endOfDay(toMillis))
            matchesPerson && matchesOp && matchesFrom && matchesTo
        }

        val rows = filtered.mapIndexed { index, tx ->
            val type = tx.resolvedType()
            val isDebt = type == TransactionType.DEBT
            val isPayment = type == TransactionType.PAYMENT
            val opLabel = when (type) {
                TransactionType.DEBT -> "دين"
                TransactionType.PAYMENT -> "تسديد"
                TransactionType.REVERSAL_DEBT -> "تصحيح دين"
                TransactionType.REVERSAL_PAYMENT -> "تصحيح تسديد"
            }
            val debtNum = when (type) {
                TransactionType.DEBT -> tx.amount
                TransactionType.REVERSAL_DEBT -> -tx.amount
                else -> 0L
            }
            val payNum = when (type) {
                TransactionType.PAYMENT -> tx.amount
                TransactionType.REVERSAL_PAYMENT -> -tx.amount
                else -> 0L
            }
            val debtTxt = when (type) {
                TransactionType.DEBT -> formatDinars(tx.amount)
                TransactionType.REVERSAL_DEBT -> "-${formatDinars(tx.amount)}"
                else -> "—"
            }
            val payTxt = when (type) {
                TransactionType.PAYMENT -> formatDinars(tx.amount)
                TransactionType.REVERSAL_PAYMENT -> "-${formatDinars(tx.amount)}"
                else -> "—"
            }
            val recorder = buildString {
                append(tx.recordedByName.ifBlank { "—" })
                if (tx.recordedByRole.isNotBlank()) {
                    append(" (${tx.recordedByRole})")
                }
            }
            BackupTableRow(
                serial = index + 1,
                personId = tx.personId,
                personName = tx.personName,
                operationLabel = opLabel,
                isDebt = isDebt || type == TransactionType.REVERSAL_DEBT,
                isPayment = isPayment || type == TransactionType.REVERSAL_PAYMENT,
                debtAmountText = debtTxt,
                paymentAmountText = payTxt,
                remainingAfterText = formatDinars(tx.balanceAfter),
                dateText = ArabicFormatters.formatDate(tx.createdAt),
                timeText = ArabicFormatters.formatTime(tx.createdAt),
                recordedByText = recorder,
                debtNumeric = debtNum,
                paymentNumeric = payNum,
                remainingAfterNumeric = tx.balanceAfter,
            )
        }

        val totalDebt = rows.sumOf { it.debtNumeric }
        val totalPaid = rows.sumOf { it.paymentNumeric }

        val isUnfiltered = selectedPersonId == null &&
            operationFilter == BackupOperationFilter.ALL &&
            fromMillis == null &&
            toMillis == null

        val peopleCount: Int
        val totalRemaining: Long
        if (isUnfiltered) {
            peopleCount = people.size
            totalRemaining = people.sumOf { it.remaining }
        } else if (selectedPersonId != null) {
            val matchedPerson = people.firstOrNull { it.id == selectedPersonId }
            peopleCount = if (matchedPerson != null || rows.isNotEmpty()) 1 else 0
            totalRemaining = matchedPerson?.remaining ?: rows.lastOrNull()?.remainingAfterNumeric ?: 0L
        } else {
            val distinctIds = rows.map { it.personId }.toSet()
            peopleCount = distinctIds.size
            totalRemaining = people.filter { it.id in distinctIds }.sumOf { it.remaining }
        }

        val nowDate = Date(nowMillis)
        val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(nowDate)
        val time24 = SimpleDateFormat("h:mm", Locale.US).format(nowDate)
        val amPm = if (SimpleDateFormat("a", Locale.US).format(nowDate).equals("AM", ignoreCase = true)) {
            "صباحاً"
        } else {
            "مساءً"
        }
        val generatedAtText = "$dateStr • $time24 $amPm"
        val fileDateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(nowDate)

        val personLabel = selectedPersonId?.let { id ->
            people.firstOrNull { it.id == id }?.name
        } ?: "كل الأشخاص"
        val rangeLabel = when {
            fromMillis != null && toMillis != null ->
                "من ${formatDateOnly(fromMillis)} إلى ${formatDateOnly(toMillis)}"
            fromMillis != null -> "من ${formatDateOnly(fromMillis)}"
            toMillis != null -> "حتى ${formatDateOnly(toMillis)}"
            else -> "الكل"
        }
        val filterSummaryText = "الشخص: $personLabel • النوع: ${operationFilter.label} • الفترة: $rangeLabel"

        return BackupTableReport(
            rows = rows,
            totalDebt = totalDebt,
            totalPaid = totalPaid,
            totalRemaining = totalRemaining,
            peopleCount = peopleCount,
            generatedAtText = generatedAtText,
            fileDateStamp = fileDateStamp,
            filterSummaryText = filterSummaryText,
        )
    }

    fun defaultPdfFileName(report: BackupTableReport): String =
        "سجل-الديون-${report.fileDateStamp}.pdf"

    fun defaultExcelFileName(report: BackupTableReport): String =
        "سجل-الديون-${report.fileDateStamp}.xlsx"

    // =========================================================================
    // 1. MULTI-PAGE VECTOR PDF WITH SHAPED RTL ARABIC (PdfDocument + StaticLayout)
    // =========================================================================

    fun writePdf(report: BackupTableReport, outputStream: OutputStream) {
        val pageWidth = 842
        val pageHeight = 595
        val marginX = 24f
        val marginTop = 22f
        val footerAreaHeight = 28f
        val contentWidth = pageWidth - marginX * 2f // 794f

        // Columns ordered right-to-left (index 0 drawn at rightmost edge)
        val colWidths = floatArrayOf(
            34f,   // التسلسل
            110f,  // اسم الشخص
            58f,   // نوع العملية
            88f,   // مبلغ الدين
            88f,   // مبلغ التسديد
            94f,   // الباقي بعد العملية
            66f,   // التاريخ
            64f,   // الوقت
            192f,  // سجّله
        )
        val headers = listOf(
            "ت",
            "اسم الشخص",
            "العملية",
            "مبلغ الدين",
            "مبلغ التسديد",
            "الباقي بعد العملية",
            "التاريخ",
            "الوقت",
            "سجّله",
        )

        val headerRowHeight = 26f
        val dataRowHeight = 24f
        val totalsRowHeight = 26f
        val firstPageTopBlockHeight = 108f

        // Plan page slices first so every page shows exact "صفحة X من Y"
        val pages = mutableListOf<List<BackupTableRow>>()
        val remainingRows = report.rows.toMutableList()
        var isFirst = true
        while (remainingRows.isNotEmpty() || isFirst) {
            val startY = marginTop + (if (isFirst) firstPageTopBlockHeight else 0f) + headerRowHeight
            val usableBottom = pageHeight - footerAreaHeight
            val maxRowsHere = ((usableBottom - startY) / dataRowHeight).toInt().coerceAtLeast(1)
            val slice = if (remainingRows.isEmpty()) {
                emptyList()
            } else {
                val count = minOf(maxRowsHere, remainingRows.size)
                remainingRows.subList(0, count).toList().also {
                    repeat(count) { remainingRows.removeAt(0) }
                }
            }
            pages.add(slice)
            isFirst = false
            if (remainingRows.isEmpty()) break
        }

        // Check if totals row fits on last page; if not, append a trailing page for totals
        val lastPageStartY = marginTop + (if (pages.size == 1) firstPageTopBlockHeight else 0f) +
            headerRowHeight + pages.last().size * dataRowHeight
        val totalsNeedsExtraPage = (lastPageStartY + totalsRowHeight) > (pageHeight - footerAreaHeight)
        if (totalsNeedsExtraPage) {
            pages.add(emptyList())
        }
        val totalPages = pages.size

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A5C36")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F7444")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A6E63")
            textSize = 8.8f
        }
        val summaryLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A6E63")
            textSize = 8.2f
        }
        val summaryValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A5C36")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#13241B")
            textSize = 8.1f
        }
        val boldCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#13241B")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val debtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9383A")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val paidPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F7A46")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A5C36")
            textSize = 8.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val fillDarkGreen = Paint().apply { color = Color.parseColor("#0A5C36"); style = Paint.Style.FILL }
        val fillMint = Paint().apply { color = Color.parseColor("#F2FAF5"); style = Paint.Style.FILL }
        val fillEmeraldSoft = Paint().apply { color = Color.parseColor("#E7F5ED"); style = Paint.Style.FILL }
        val fillWhite = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
        val strokeGrid = Paint().apply { color = Color.parseColor("#D4E4DA"); style = Paint.Style.STROKE; strokeWidth = 0.7f }
        val strokeGold = Paint().apply { color = Color.parseColor("#C59B27"); style = Paint.Style.STROKE; strokeWidth = 1.0f }
        val strokeGreen = Paint().apply { color = Color.parseColor("#0A5C36"); style = Paint.Style.STROKE; strokeWidth = 1.2f }

        val pdf = PdfDocument()
        try {
            pages.forEachIndexed { pageIdx, pageRows ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIdx + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas

                var cursorY = marginTop
                if (pageIdx == 0) {
                    // Header block
                    drawRtlStaticText(
                        canvas,
                        "سجل الديون",
                        marginX,
                        cursorY,
                        contentWidth,
                        titlePaint,
                        Layout.Alignment.ALIGN_CENTER,
                    )
                    cursorY += 20f
                    drawRtlStaticText(
                        canvas,
                        "جدول الاحتياط • تاريخ الإنشاء: ${report.generatedAtText}",
                        marginX,
                        cursorY,
                        contentWidth,
                        subtitlePaint,
                        Layout.Alignment.ALIGN_CENTER,
                    )
                    cursorY += 16f
                    drawRtlStaticText(
                        canvas,
                        report.filterSummaryText,
                        marginX,
                        cursorY,
                        contentWidth,
                        metaPaint,
                        Layout.Alignment.ALIGN_CENTER,
                    )
                    cursorY += 14f

                    // Summary box (4 equal cells)
                    val boxRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + 46f)
                    canvas.drawRoundRect(boxRect, 8f, 8f, fillMint)
                    canvas.drawRoundRect(boxRect, 8f, 8f, strokeGold)

                    val summaryItems = listOf(
                        "مجموع الديون" to formatDinars(report.totalDebt),
                        "مجموع التسديد" to formatDinars(report.totalPaid),
                        "مجموع الباقي الكلي" to formatDinars(report.totalRemaining),
                        "عدد الأشخاص" to report.peopleCount.toString(),
                    )
                    val cellW = contentWidth / 4f
                    summaryItems.forEachIndexed { i, (lbl, valTxt) ->
                        val cellLeft = pageWidth - marginX - (i + 1) * cellW
                        if (i > 0) {
                            canvas.drawLine(cellLeft + cellW, cursorY + 6f, cellLeft + cellW, cursorY + 40f, strokeGrid)
                        }
                        drawRtlStaticText(
                            canvas,
                            lbl,
                            cellLeft + 4f,
                            cursorY + 6f,
                            cellW - 8f,
                            summaryLabelPaint,
                            Layout.Alignment.ALIGN_CENTER,
                        )
                        val vPaint = when (i) {
                            0 -> TextPaint(summaryValPaint).apply { color = Color.parseColor("#D9383A") }
                            1 -> TextPaint(summaryValPaint).apply { color = Color.parseColor("#0F7A46") }
                            else -> summaryValPaint
                        }
                        drawRtlStaticText(
                            canvas,
                            valTxt,
                            cellLeft + 4f,
                            cursorY + 21f,
                            cellW - 8f,
                            vPaint,
                            Layout.Alignment.ALIGN_CENTER,
                        )
                    }
                    cursorY += 58f
                }

                // Draw repeating green table header
                drawTableRow(
                    canvas = canvas,
                    pageWidth = pageWidth,
                    marginX = marginX,
                    topY = cursorY,
                    rowHeight = headerRowHeight,
                    colWidths = colWidths,
                    values = headers,
                    bgPaint = fillDarkGreen,
                    borderPaint = strokeGreen,
                    cellPaints = List(headers.size) { headerCellPaint },
                )
                cursorY += headerRowHeight

                // Draw rows on this page
                pageRows.forEachIndexed { rIdx, row ->
                    val bg = if (rIdx % 2 == 0) fillWhite else fillMint
                    val opPaint = when {
                        row.isDebt -> debtPaint
                        row.isPayment -> paidPaint
                        else -> normalCellPaint
                    }
                    val cellPaints = listOf(
                        boldCellPaint,
                        boldCellPaint,
                        opPaint,
                        if (row.debtNumeric != 0L) debtPaint else normalCellPaint,
                        if (row.paymentNumeric != 0L) paidPaint else normalCellPaint,
                        if (row.remainingAfterNumeric > 0L) debtPaint else paidPaint,
                        normalCellPaint,
                        normalCellPaint,
                        normalCellPaint,
                    )
                    drawTableRow(
                        canvas = canvas,
                        pageWidth = pageWidth,
                        marginX = marginX,
                        topY = cursorY,
                        rowHeight = dataRowHeight,
                        colWidths = colWidths,
                        values = listOf(
                            row.serial.toString(),
                            row.personName,
                            row.operationLabel,
                            row.debtAmountText,
                            row.paymentAmountText,
                            row.remainingAfterText,
                            row.dateText,
                            row.timeText,
                            row.recordedByText,
                        ),
                        bgPaint = bg,
                        borderPaint = strokeGrid,
                        cellPaints = cellPaints,
                    )
                    cursorY += dataRowHeight
                }

                // Totals footer on very last page
                if (pageIdx == pages.lastIndex) {
                    val debtTotalPaint = TextPaint(totalsPaint).apply { color = Color.parseColor("#D9383A") }
                    val paidTotalPaint = TextPaint(totalsPaint).apply { color = Color.parseColor("#0F7A46") }
                    drawTableRow(
                        canvas = canvas,
                        pageWidth = pageWidth,
                        marginX = marginX,
                        topY = cursorY,
                        rowHeight = totalsRowHeight,
                        colWidths = colWidths,
                        values = listOf(
                            "∑",
                            "المجاميع النهائية",
                            "${report.rows.size} عملية",
                            formatDinars(report.totalDebt),
                            formatDinars(report.totalPaid),
                            formatDinars(report.totalRemaining),
                            "—",
                            "—",
                            "عدد الأشخاص: ${report.peopleCount}",
                        ),
                        bgPaint = fillEmeraldSoft,
                        borderPaint = strokeGreen,
                        cellPaints = listOf(
                            totalsPaint,
                            totalsPaint,
                            totalsPaint,
                            debtTotalPaint,
                            paidTotalPaint,
                            totalsPaint,
                            totalsPaint,
                            totalsPaint,
                            totalsPaint,
                        ),
                    )
                }

                // Page footer
                val footerY = pageHeight - 20f
                drawRtlStaticText(
                    canvas,
                    "سجل الديون • جدول الاحتياط",
                    pageWidth - marginX - 240f,
                    footerY,
                    240f,
                    metaPaint,
                    Layout.Alignment.ALIGN_NORMAL,
                )
                drawRtlStaticText(
                    canvas,
                    "صفحة ${pageIdx + 1} من $totalPages",
                    marginX,
                    footerY,
                    180f,
                    metaPaint,
                    Layout.Alignment.ALIGN_OPPOSITE,
                )

                pdf.finishPage(page)
            }

            pdf.writeTo(outputStream)
            outputStream.flush()
        } finally {
            pdf.close()
        }
    }

    private fun drawTableRow(
        canvas: Canvas,
        pageWidth: Int,
        marginX: Float,
        topY: Float,
        rowHeight: Float,
        colWidths: FloatArray,
        values: List<String>,
        bgPaint: Paint,
        borderPaint: Paint,
        cellPaints: List<TextPaint>,
    ) {
        var rightEdge = pageWidth - marginX
        values.forEachIndexed { idx, txt ->
            val w = colWidths[idx]
            val leftEdge = rightEdge - w
            val rect = RectF(leftEdge, topY, rightEdge, topY + rowHeight)
            canvas.drawRect(rect, bgPaint)
            canvas.drawRect(rect, borderPaint)

            val padX = 3f
            val innerW = (w - padX * 2f).coerceAtLeast(8f).toInt()
            val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, cellPaints[idx], innerW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .setMaxLines(2)
                .build()
            val textTop = topY + ((rowHeight - layout.height) / 2f).coerceAtLeast(2f)
            canvas.save()
            canvas.clipRect(leftEdge + 1f, topY + 1f, rightEdge - 1f, topY + rowHeight - 1f)
            canvas.translate(leftEdge + padX, textTop)
            layout.draw(canvas)
            canvas.restore()

            rightEdge = leftEdge
        }
    }

    private fun drawRtlStaticText(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Float,
        paint: TextPaint,
        alignment: Layout.Alignment,
    ) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(10))
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }

    // =========================================================================
    // 2. PRINT (A4 LANDSCAPE & 80MM THERMAL) VIA WEBVIEW + PRINTMANAGER
    // =========================================================================

    private tailrec fun Context?.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun printBackupTable(
        context: Context,
        report: BackupTableReport,
        paperSize: PrintPaperSize,
    ) {
        val activity = context.findActivity() ?: return
        val html = buildPrintHtml(report, paperSize)
        val jobName = "سجل_الديون_احتياط_${report.fileDateStamp}"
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
                val attrs = when (paperSize) {
                    PrintPaperSize.A4 -> PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
                        .setMinMargins(PrintAttributes.Margins(394, 394, 394, 394))
                        .build()
                    PrintPaperSize.THERMAL_80MM -> PrintAttributes.Builder()
                        .setMediaSize(
                            PrintAttributes.MediaSize(
                                "THERMAL_80MM",
                                "80mm Thermal Roll",
                                3150,
                                11693
                            )
                        )
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                }
                printManager.print(jobName, adapter, attrs)
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun buildPrintHtml(report: BackupTableReport, paperSize: PrintPaperSize): String {
        val isThermal = paperSize == PrintPaperSize.THERMAL_80MM
        val pageRule = if (isThermal) {
            "@page { size: 80mm auto; margin: 2mm; }"
        } else {
            """
            @page {
              size: A4 landscape;
              margin: 10mm 10mm 14mm 10mm;
              @bottom-left {
                content: "صفحة " counter(page) " من " counter(pages);
                font-size: 9pt;
                color: #5A6E63;
              }
              @bottom-right {
                content: "سجل الديون • جدول الاحتياط";
                font-size: 9pt;
                color: #5A6E63;
              }
            }
            """.trimIndent()
        }

        val rowsHtml = if (isThermal) {
            report.rows.joinToString("\n") { row ->
                val opClass = when {
                    row.isDebt -> "debt"
                    row.isPayment -> "paid"
                    else -> ""
                }
                """
                <tr class="${if (row.serial % 2 == 0) "alt" else ""}">
                  <td>${row.serial}</td>
                  <td><strong>${escapeHtml(row.personName)}</strong><br/><small>${escapeHtml(row.dateText)} • ${escapeHtml(row.timeText)}<br/>${escapeHtml(row.recordedByText)}</small></td>
                  <td class="$opClass">${escapeHtml(row.operationLabel)}</td>
                  <td class="debt">${escapeHtml(row.debtAmountText)}</td>
                  <td class="paid">${escapeHtml(row.paymentAmountText)}</td>
                  <td><strong>${escapeHtml(row.remainingAfterText)}</strong></td>
                </tr>
                """.trimIndent()
            }
        } else {
            report.rows.joinToString("\n") { row ->
                val opClass = when {
                    row.isDebt -> "debt"
                    row.isPayment -> "paid"
                    else -> ""
                }
                """
                <tr class="${if (row.serial % 2 == 0) "alt" else ""}">
                  <td>${row.serial}</td>
                  <td><strong>${escapeHtml(row.personName)}</strong></td>
                  <td class="$opClass"><strong>${escapeHtml(row.operationLabel)}</strong></td>
                  <td class="debt">${escapeHtml(row.debtAmountText)}</td>
                  <td class="paid">${escapeHtml(row.paymentAmountText)}</td>
                  <td><strong>${escapeHtml(row.remainingAfterText)}</strong></td>
                  <td>${escapeHtml(row.dateText)}</td>
                  <td>${escapeHtml(row.timeText)}</td>
                  <td>${escapeHtml(row.recordedByText)}</td>
                </tr>
                """.trimIndent()
            }
        }

        val tableHeadersHtml = if (isThermal) {
            """
            <tr>
              <th>ت</th>
              <th>الشخص / التفاصيل</th>
              <th>النوع</th>
              <th>الدين</th>
              <th>التسديد</th>
              <th>الباقي</th>
            </tr>
            """.trimIndent()
        } else {
            """
            <tr>
              <th>التسلسل</th>
              <th>اسم الشخص</th>
              <th>نوع العملية</th>
              <th>مبلغ الدين</th>
              <th>مبلغ التسديد</th>
              <th>الباقي بعد العملية</th>
              <th>التاريخ</th>
              <th>الوقت</th>
              <th>سجّله</th>
            </tr>
            """.trimIndent()
        }

        val totalsRowHtml = if (isThermal) {
            """
            <tr class="totals-row">
              <td>∑</td>
              <td>المجاميع النهائية (${report.peopleCount} شخص)</td>
              <td>${report.rows.size}</td>
              <td class="debt">${escapeHtml(formatDinars(report.totalDebt))}</td>
              <td class="paid">${escapeHtml(formatDinars(report.totalPaid))}</td>
              <td>${escapeHtml(formatDinars(report.totalRemaining))}</td>
            </tr>
            """.trimIndent()
        } else {
            """
            <tr class="totals-row">
              <td>∑</td>
              <td>المجاميع النهائية</td>
              <td>${report.rows.size} عملية</td>
              <td class="debt">${escapeHtml(formatDinars(report.totalDebt))}</td>
              <td class="paid">${escapeHtml(formatDinars(report.totalPaid))}</td>
              <td>${escapeHtml(formatDinars(report.totalRemaining))}</td>
              <td>—</td>
              <td>—</td>
              <td>عدد الأشخاص: ${report.peopleCount}</td>
            </tr>
            """.trimIndent()
        }

        return """
        <!DOCTYPE html>
        <html lang="ar" dir="rtl">
        <head>
          <meta charset="UTF-8" />
          <style>
            $pageRule
            * { box-sizing: border-box; }
            body {
              margin: 0;
              padding: ${if (isThermal) "3px" else "0"};
              ${if (isThermal) "width: 76mm;" else ""}
              font-family: 'Segoe UI', Tahoma, Arial, sans-serif;
              color: #13241B;
              background: #FFFFFF;
            }
            .hdr { text-align: center; margin-bottom: ${if (isThermal) "6px" else "10px"}; }
            .hdr h1 { margin: 0; color: #0A5C36; font-size: ${if (isThermal) "15px" else "20px"}; }
            .hdr h2 { margin: 2px 0; color: #0F7444; font-size: ${if (isThermal) "12px" else "14px"}; }
            .hdr .meta { font-size: ${if (isThermal) "9px" else "10.5px"}; color: #5A6E63; }
            .summary {
              display: grid;
              grid-template-columns: repeat(${if (isThermal) "2" else "4"}, 1fr);
              gap: 6px;
              background: #F2FAF5;
              border: 1.2px solid #C59B27;
              border-radius: 8px;
              padding: ${if (isThermal) "6px" else "8px 12px"};
              margin-bottom: 10px;
              text-align: center;
            }
            .s-lbl { font-size: ${if (isThermal) "9px" else "10px"}; color: #5A6E63; }
            .s-val { font-size: ${if (isThermal) "11px" else "13px"}; font-weight: 800; color: #0A5C36; margin-top: 2px; }
            table { width: 100%; border-collapse: collapse; font-size: ${if (isThermal) "8.5px" else "10.5px"}; }
            thead { display: table-header-group; }
            tr { page-break-inside: avoid; }
            th {
              background: #0A5C36;
              color: #FFFFFF;
              padding: ${if (isThermal) "4px 2px" else "7px 5px"};
              border: 1px solid #0A5C36;
              text-align: center;
              font-weight: 700;
            }
            td {
              padding: ${if (isThermal) "4px 2px" else "6px 5px"};
              border: 1px solid #D4E4DA;
              text-align: center;
              vertical-align: middle;
            }
            tr.alt td { background: #F2FAF5; }
            tr.totals-row td {
              background: #E7F5ED !important;
              border-top: 2px solid #0A5C36;
              font-weight: 800;
              color: #0A5C36;
            }
            .debt { color: #D9383A !important; font-weight: 700; }
            .paid { color: #0F7A46 !important; font-weight: 700; }
          </style>
        </head>
        <body>
          <div class="hdr">
            <h1>سجل الديون</h1>
            <h2>جدول الاحتياط</h2>
            <div class="meta">تاريخ الإنشاء: ${escapeHtml(report.generatedAtText)} • ${escapeHtml(report.filterSummaryText)}</div>
          </div>
          <div class="summary">
            <div><div class="s-lbl">مجموع الديون</div><div class="s-val debt">${escapeHtml(formatDinars(report.totalDebt))}</div></div>
            <div><div class="s-lbl">مجموع التسديد</div><div class="s-val paid">${escapeHtml(formatDinars(report.totalPaid))}</div></div>
            <div><div class="s-lbl">مجموع الباقي الكلي</div><div class="s-val">${escapeHtml(formatDinars(report.totalRemaining))}</div></div>
            <div><div class="s-lbl">عدد الأشخاص</div><div class="s-val">${report.peopleCount}</div></div>
          </div>
          <table>
            <thead>$tableHeadersHtml</thead>
            <tbody>
              $rowsHtml
              $totalsRowHtml
            </tbody>
          </table>
        </body>
        </html>
        """.trimIndent()
    }

    // =========================================================================
    // 3. NATIVE RTL STYLED EXCEL (.XLSX) VIA ZIPOUTPUTSTREAM (ZERO LIBRARIES)
    // =========================================================================

    fun writeXlsx(report: BackupTableReport, outputStream: OutputStream) {
        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(
                zip,
                "[Content_Types].xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                </Types>
                """.trimIndent()
            )
            writeZipEntry(
                zip,
                "_rels/.rels",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
                """.trimIndent()
            )
            writeZipEntry(
                zip,
                "xl/workbook.xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="جدول الاحتياط" sheetId="1" r:id="rId1"/>
                  </sheets>
                </workbook>
                """.trimIndent()
            )
            writeZipEntry(
                zip,
                "xl/_rels/workbook.xml.rels",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                </Relationships>
                """.trimIndent()
            )
            writeZipEntry(
                zip,
                "xl/styles.xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <fonts count="6">
                    <font><sz val="11"/><color rgb="FF13241B"/><name val="Arial"/></font>
                    <font><b/><sz val="14"/><color rgb="FF0A5C36"/><name val="Arial"/></font>
                    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Arial"/></font>
                    <font><b/><sz val="11"/><color rgb="FFD9383A"/><name val="Arial"/></font>
                    <font><b/><sz val="11"/><color rgb="FF0F7A46"/><name val="Arial"/></font>
                    <font><b/><sz val="11"/><color rgb="FF0A5C36"/><name val="Arial"/></font>
                  </fonts>
                  <fills count="5">
                    <fill><patternFill patternType="none"/></fill>
                    <fill><patternFill patternType="gray125"/></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FF0A5C36"/></patternFill></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FFF2FAF5"/></patternFill></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FFE7F5ED"/></patternFill></fill>
                  </fills>
                  <borders count="2">
                    <border><left/><right/><top/><bottom/><diagonal/></border>
                    <border>
                      <left style="thin"><color rgb="FFD4E4DA"/></left>
                      <right style="thin"><color rgb="FFD4E4DA"/></right>
                      <top style="thin"><color rgb="FFD4E4DA"/></top>
                      <bottom style="thin"><color rgb="FFD4E4DA"/></bottom>
                      <diagonal/>
                    </border>
                  </borders>
                  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                  <cellXfs count="9">
                    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
                    <xf numFmtId="0" fontId="1" fillId="0" borderId="0"><alignment horizontal="right" vertical="center"/></xf>
                    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" applyFill="1" applyFont="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
                    <xf numFmtId="0" fontId="0" fillId="3" borderId="1" applyFill="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
                    <xf numFmtId="0" fontId="3" fillId="0" borderId="1" applyFont="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
                    <xf numFmtId="0" fontId="4" fillId="0" borderId="1" applyFont="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
                    <xf numFmtId="0" fontId="5" fillId="4" borderId="1" applyFill="1" applyFont="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
                    <xf numFmtId="0" fontId="3" fillId="3" borderId="1" applyFill="1" applyFont="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
                    <xf numFmtId="0" fontId="4" fillId="3" borderId="1" applyFill="1" applyFont="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
                  </cellXfs>
                </styleSheet>
                """.trimIndent()
            )
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildSheetXml(report))
        }
        outputStream.flush()
    }

    private fun buildSheetXml(report: BackupTableReport): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView workbookViewId="0" rightToLeft="1"/></sheetViews>""")
        sb.append("""<cols>""")
        val widths = listOf(9, 24, 14, 20, 20, 22, 14, 14, 28)
        widths.forEachIndexed { i, w ->
            sb.append("""<col min="${i + 1}" max="${i + 1}" width="$w" customWidth="1"/>""")
        }
        sb.append("""</cols><sheetData>""")

        var r = 1
        sb.append(xlsxRow(r++, listOf("سجل الديون — جدول الاحتياط" to 1)))
        sb.append(xlsxRow(r++, listOf("تاريخ الإنشاء: ${report.generatedAtText} • ${report.filterSummaryText}" to 1)))
        sb.append(
            xlsxRow(
                r++,
                listOf(
                    "مجموع الديون" to 6,
                    formatDinars(report.totalDebt) to 4,
                    "مجموع التسديد" to 6,
                    formatDinars(report.totalPaid) to 5,
                    "الباقي الكلي" to 6,
                    formatDinars(report.totalRemaining) to 6,
                    "عدد الأشخاص" to 6,
                    report.peopleCount.toString() to 6,
                )
            )
        )
        r++ // Blank spacer row

        val headerTitles = listOf(
            "التسلسل",
            "اسم الشخص",
            "نوع العملية",
            "مبلغ الدين",
            "مبلغ التسديد",
            "الباقي على الشخص بعد العملية",
            "التاريخ",
            "الوقت",
            "سجّله",
        )
        sb.append(xlsxRow(r++, headerTitles.map { it to 2 }))

        report.rows.forEachIndexed { idx, row ->
            val alt = idx % 2 == 1
            val baseStyle = if (alt) 3 else 0
            val debtStyle = if (row.debtNumeric != 0L) (if (alt) 7 else 4) else baseStyle
            val payStyle = if (row.paymentNumeric != 0L) (if (alt) 8 else 5) else baseStyle
            val opStyle = when {
                row.isDebt -> if (alt) 7 else 4
                row.isPayment -> if (alt) 8 else 5
                else -> baseStyle
            }
            sb.append(
                xlsxRow(
                    r++,
                    listOf(
                        row.serial.toString() to baseStyle,
                        row.personName to baseStyle,
                        row.operationLabel to opStyle,
                        row.debtAmountText to debtStyle,
                        row.paymentAmountText to payStyle,
                        row.remainingAfterText to baseStyle,
                        row.dateText to baseStyle,
                        row.timeText to baseStyle,
                        row.recordedByText to baseStyle,
                    )
                )
            )
        }

        sb.append(
            xlsxRow(
                r,
                listOf(
                    "∑" to 6,
                    "المجاميع النهائية" to 6,
                    "${report.rows.size} عملية" to 6,
                    formatDinars(report.totalDebt) to 4,
                    formatDinars(report.totalPaid) to 5,
                    formatDinars(report.totalRemaining) to 6,
                    "—" to 6,
                    "—" to 6,
                    "عدد الأشخاص: ${report.peopleCount}" to 6,
                )
            )
        )

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun xlsxRow(rowNum: Int, cells: List<Pair<String, Int>>): String {
        val sb = StringBuilder("""<row r="$rowNum">""")
        cells.forEachIndexed { colIdx, (value, style) ->
            val colRef = colLetter(colIdx) + rowNum
            sb.append("""<c r="$colRef" s="$style" t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>""")
        }
        sb.append("</row>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String = ('A' + index).toString()

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun escapeHtml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun endOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    private fun formatDateOnly(millis: Long): String =
        SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
}
