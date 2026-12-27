package com.example

import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.TransactionType
import com.example.util.BackupOperationFilter
import com.example.util.BackupTableExporter
import com.example.util.PrintPaperSize
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Date
import java.util.zip.ZipInputStream

class BackupTableExporterTest {

    private val t1 = Timestamp(Date(1735171200000L)) // earlier
    private val t2 = Timestamp(Date(1735257600000L)) // later

    private val people = listOf(
        Person(id = "p1", name = "أحمد محمد", totalDebt = 1_000_000L, totalPaid = 400_000L, remaining = 600_000L),
        Person(id = "p2", name = "علي حسن", totalDebt = 500_000L, totalPaid = 500_000L, remaining = 0L),
    )

    private val txs = listOf(
        LedgerTransaction(
            id = "tx2",
            receiptNumber = 2L,
            personId = "p1",
            personName = "أحمد محمد",
            type = TransactionType.PAYMENT.name,
            amount = 400_000L,
            balanceAfter = 600_000L,
            recordedByName = "عبدالله",
            recordedByRole = "المدير التنفيذي",
            createdAt = t2,
        ),
        LedgerTransaction(
            id = "tx1",
            receiptNumber = 1L,
            personId = "p1",
            personName = "أحمد محمد",
            type = TransactionType.DEBT.name,
            amount = 1_000_000L,
            balanceAfter = 1_000_000L,
            recordedByName = "غسان",
            recordedByRole = "المدير العام",
            createdAt = t1,
        ),
    )

    @Test
    fun `buildReport sorts oldest to newest and computes totals accurately`() {
        val report = BackupTableExporter.buildReport(
            people = people,
            transactions = txs,
            selectedPersonId = null,
            operationFilter = BackupOperationFilter.ALL,
            fromMillis = null,
            toMillis = null,
            nowMillis = 1735257600000L,
        )

        assertEquals(2, report.rows.size)
        assertEquals(1, report.rows[0].serial)
        assertEquals("دين", report.rows[0].operationLabel)
        assertEquals(2, report.rows[1].serial)
        assertEquals("تسديد", report.rows[1].operationLabel)
        assertEquals(1_000_000L, report.totalDebt)
        assertEquals(400_000L, report.totalPaid)
        assertEquals(600_000L, report.totalRemaining)
        assertEquals(2, report.peopleCount)
        assertTrue(BackupTableExporter.defaultPdfFileName(report).startsWith("سجل-الديون-"))
        assertTrue(BackupTableExporter.defaultExcelFileName(report).endsWith(".xlsx"))
    }

    @Test
    fun `buildReport supports operation type and person filters`() {
        val onlyPayments = BackupTableExporter.buildReport(
            people = people,
            transactions = txs,
            selectedPersonId = "p1",
            operationFilter = BackupOperationFilter.PAYMENTS_ONLY,
            fromMillis = null,
            toMillis = null,
        )
        assertEquals(1, onlyPayments.rows.size)
        assertEquals(0L, onlyPayments.totalDebt)
        assertEquals(400_000L, onlyPayments.totalPaid)
        assertEquals(1, onlyPayments.peopleCount)
    }

    @Test
    fun `buildPrintHtml contains Arabic header, totals row, and paper size rule`() {
        val report = BackupTableExporter.buildReport(people, txs, null, BackupOperationFilter.ALL, null, null)
        val a4 = BackupTableExporter.buildPrintHtml(report, PrintPaperSize.A4)
        assertTrue(a4.contains("A4 landscape"))
        assertTrue(a4.contains("سجل الديون"))
        assertTrue(a4.contains("جدول الاحتياط"))
        assertTrue(a4.contains("المجاميع النهائية"))
        assertTrue(a4.contains("#0A5C36"))

        val thermal = BackupTableExporter.buildPrintHtml(report, PrintPaperSize.THERMAL_80MM)
        assertTrue(thermal.contains("80mm auto"))
    }

    @Test
    fun `writeXlsx creates valid RTL xlsx archive with totals`() {
        val report = BackupTableExporter.buildReport(people, txs, null, BackupOperationFilter.ALL, null, null)
        val baos = ByteArrayOutputStream()
        BackupTableExporter.writeXlsx(report, baos)

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
            }
        }
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        val sheet = entries["xl/worksheets/sheet1.xml"].orEmpty()
        assertTrue(sheet.contains("rightToLeft=\"1\""))
        assertTrue(sheet.contains("المجاميع النهائية"))
    }
}
