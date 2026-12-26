package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.ui.theme.DebtRed
import com.example.ui.theme.DebtRedSoft
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenSoft
import com.example.ui.theme.ReversalAmber
import com.example.ui.theme.ReversalAmberSoft
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.ArabicFormatters
import com.example.util.ReceiptPrinter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogScreen(
    transactionsState: UiState<List<LedgerTransaction>>,
    people: List<Person>,
    currentUser: StaffAccount,
    selectedPersonFilterId: String?,
    fromMillis: Long?,
    toMillis: Long?,
    onPersonFilterChange: (String?) -> Unit,
    onDateRangeChange: (Long?, Long?) -> Unit,
    onPrintReceiptClick: (LedgerTransaction) -> Unit,
    onReversalClick: (LedgerTransaction) -> Unit,
    onBackupExported: (String) -> Unit,
    onOpenBackupTable: () -> Unit = {},
) {
    val context = LocalContext.current
    var personMenuOpen by remember { mutableStateOf(false) }
    var pickingFromDate by remember { mutableStateOf(false) }
    var pickingToDate by remember { mutableStateOf(false) }

    val allTransactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val backupJson = ReceiptPrinter.buildJsonBackup(
                    people = people,
                    transactions = allTransactions,
                    exportedBy = "${currentUser.roleLabel}: ${currentUser.displayName}",
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(backupJson.toByteArray(Charsets.UTF_8))
                }
                onBackupExported("تم تصدير النسخة الاحتياطية بنجاح")
            } catch (e: Exception) {
                onBackupExported("تعذر حفظ النسخة الاحتياطية: ${e.localizedMessage}")
            }
        }
    }

    val reversedIds = remember(allTransactions) {
        allTransactions.mapNotNull { it.reversedTxId }.toSet()
    }

    val filtered = remember(allTransactions, selectedPersonFilterId, fromMillis, toMillis) {
        allTransactions.filter { tx ->
            val matchesPerson = selectedPersonFilterId == null || tx.personId == selectedPersonFilterId
            val txTime = tx.createdAt?.toDate()?.time
            val matchesFrom = fromMillis == null || (txTime != null && txTime >= startOfDay(fromMillis))
            val matchesTo = toMillis == null || (txTime != null && txTime <= endOfDay(toMillis))
            matchesPerson && matchesFrom && matchesTo
        }
    }

    val selectedPersonName = people.firstOrNull { it.id == selectedPersonFilterId }?.name ?: "كل الأشخاص"

    if (pickingFromDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = fromMillis)
        DatePickerDialog(
            onDismissRequest = { pickingFromDate = false },
            confirmButton = {
                TextButton(onClick = {
                    onDateRangeChange(state.selectedDateMillis, toMillis)
                    pickingFromDate = false
                }) { Text("موافق") }
            },
            dismissButton = {
                TextButton(onClick = { pickingFromDate = false }) { Text("إلغاء") }
            },
        ) {
            DatePicker(state = state)
        }
    }

    if (pickingToDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = toMillis)
        DatePickerDialog(
            onDismissRequest = { pickingToDate = false },
            confirmButton = {
                TextButton(onClick = {
                    onDateRangeChange(fromMillis, state.selectedDateMillis)
                    pickingToDate = false
                }) { Text("موافق") }
            },
            dismissButton = {
                TextButton(onClick = { pickingToDate = false }) { Text("إلغاء") }
            },
        ) {
            DatePicker(state = state)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "سجل التدقيق",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldDeep,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "سجل غير قابل للحذف أو التعديل مدى الحياة",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportLauncher.launch("debt_ledger_backup_$stamp.json")
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("export_backup_button"),
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصدير نسخة احتياطية", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (currentUser.canManageAccounts()) {
                OutlinedButton(
                    onClick = onOpenBackupTable,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EmeraldMintBg,
                        contentColor = EmeraldDeep,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("audit_open_backup_table_button"),
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "جدول الاحتياط (PDF / طباعة / Excel)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            // Filters row: by person & date range
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1.1f)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfacePure,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, SurfaceDivider, RoundedCornerShape(12.dp))
                            .clickable { personMenuOpen = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = selectedPersonName,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "اختيار الشخص")
                        }
                    }

                    DropdownMenu(
                        expanded = personMenuOpen,
                        onDismissRequest = { personMenuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("كل الأشخاص") },
                            onClick = {
                                onPersonFilterChange(null)
                                personMenuOpen = false
                            },
                        )
                        people.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.name) },
                                onClick = {
                                    onPersonFilterChange(p.id)
                                    personMenuOpen = false
                                },
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (fromMillis != null) EmeraldMintBg else SurfacePure,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .border(1.dp, SurfaceDivider, RoundedCornerShape(12.dp))
                        .clickable { pickingFromDate = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = fromMillis?.let { formatMillisDate(it) } ?: "من تاريخ",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (toMillis != null) EmeraldMintBg else SurfacePure,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .border(1.dp, SurfaceDivider, RoundedCornerShape(12.dp))
                        .clickable { pickingToDate = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = toMillis?.let { formatMillisDate(it) } ?: "إلى تاريخ",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }

            if (selectedPersonFilterId != null || fromMillis != null || toMillis != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "العمليات المطابقة: ${filtered.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    TextButton(onClick = {
                        onPersonFilterChange(null)
                        onDateRangeChange(null, null)
                    }) {
                        Text("إعادة ضبط الفلترة")
                    }
                }
            }
        }

        when (transactionsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            }

            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(transactionsState.message, color = DebtRed, textAlign = TextAlign.Center)
                }
            }

            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "لا توجد عمليات مطابقة في سجل التدقيق",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.id }) { tx ->
                            AuditLogEntryCard(
                                tx = tx,
                                alreadyReversed = reversedIds.contains(tx.id),
                                canReverse = currentUser.canReverseTransactions(),
                                onPrint = { onPrintReceiptClick(tx) },
                                onReverse = { onReversalClick(tx) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogEntryCard(
    tx: LedgerTransaction,
    alreadyReversed: Boolean,
    canReverse: Boolean,
    onPrint: () -> Unit,
    onReverse: () -> Unit,
) {
    val txType = tx.resolvedType()
    val badgeBg = when (txType) {
        TransactionType.DEBT -> DebtRedSoft
        TransactionType.PAYMENT -> PaidGreenSoft
        else -> ReversalAmberSoft
    }
    val accent = when (txType) {
        TransactionType.DEBT -> DebtRed
        TransactionType.PAYMENT -> PaidGreen
        else -> ReversalAmber
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfacePure),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SurfaceDivider, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = "${txType.arabicLabel} • وصل #${ArabicFormatters.formatReceiptNumber(tx.receiptNumber)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = ArabicFormatters.formatIqd(tx.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent,
                )
            }

            Text(
                text = "الشخص: ${tx.personName}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Text(
                text = "التاريخ والوقت: ${ArabicFormatters.formatDateTime(tx.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Text(
                text = "المسجّل: ${tx.recordedByRole} ${tx.recordedByName}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            if (!tx.reversalReason.isNullOrBlank()) {
                Text(
                    text = "سبب التصحيح: ${tx.reversalReason}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ReversalAmber,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPrint,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (tx.printCount >= 1L) "إعادة طباعة (نسخة ثانية)" else "طباعة الوصل",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                if (canReverse && (txType == TransactionType.DEBT || txType == TransactionType.PAYMENT) && !alreadyReversed) {
                    OutlinedButton(
                        onClick = onReverse,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ReversalAmber.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ReversalAmber),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تصحيح عكسي", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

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

private fun formatMillisDate(millis: Long): String =
    SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
