package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.model.UiState
import com.example.ui.theme.DebtRed
import com.example.ui.theme.DebtRedSoft
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.BackupOperationFilter
import com.example.util.BackupTableExporter
import com.example.util.BackupTableRow
import com.example.util.PrintPaperSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupTableScreen(
    currentUser: StaffAccount,
    snapshotState: UiState<Pair<List<Person>, List<LedgerTransaction>>>,
    onRefreshFromCloud: () -> Unit,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    if (!currentUser.canManageAccounts()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPersonId by remember { mutableStateOf<String?>(null) }
    var operationFilter by remember { mutableStateOf(BackupOperationFilter.ALL) }
    var fromMillis by remember { mutableStateOf<Long?>(null) }
    var toMillis by remember { mutableStateOf<Long?>(null) }
    var personMenuOpen by remember { mutableStateOf(false) }
    var pickingFromDate by remember { mutableStateOf(false) }
    var pickingToDate by remember { mutableStateOf(false) }
    var showPaperPickerDialog by remember { mutableStateOf(false) }
    var busyExporting by remember { mutableStateOf(false) }

    val snapshotData = (snapshotState as? UiState.Success)?.data
    val people = snapshotData?.first ?: emptyList()
    val transactions = snapshotData?.second ?: emptyList()

    val report = remember(people, transactions, selectedPersonId, operationFilter, fromMillis, toMillis) {
        BackupTableExporter.buildReport(
            people = people,
            transactions = transactions,
            selectedPersonId = selectedPersonId,
            operationFilter = operationFilter,
            fromMillis = fromMillis,
            toMillis = toMillis,
        )
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busyExporting = true
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            BackupTableExporter.writePdf(report, out)
                        } ?: error("تعذر فتح الملف للحفظ")
                    }
                }
                busyExporting = false
                res.onSuccess {
                    onMessage("تم حفظ ملف PDF بنجاح")
                }.onFailure { err ->
                    onMessage("تعذر حفظ PDF: ${err.localizedMessage}")
                }
            }
        }
    }

    val excelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busyExporting = true
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            BackupTableExporter.writeXlsx(report, out)
                        } ?: error("تعذر فتح الملف للحفظ")
                    }
                }
                busyExporting = false
                res.onSuccess {
                    onMessage("تم حفظ ملف Excel بنجاح")
                }.onFailure { err ->
                    onMessage("تعذر حفظ Excel: ${err.localizedMessage}")
                }
            }
        }
    }

    if (pickingFromDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = fromMillis)
        DatePickerDialog(
            onDismissRequest = { pickingFromDate = false },
            confirmButton = {
                TextButton(onClick = {
                    fromMillis = state.selectedDateMillis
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
                    toMillis = state.selectedDateMillis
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

    if (showPaperPickerDialog) {
        AlertDialog(
            onDismissRequest = { showPaperPickerDialog = false },
            containerColor = SurfacePure,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "اختر حجم الورق للطباعة",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDeep,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "سيتم تنسيق الجدول وإخفاء الأزرار تلقائياً في نسخة الطباعة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Button(
                        onClick = {
                            showPaperPickerDialog = false
                            BackupTableExporter.printBackupTable(context, report, PrintPaperSize.A4)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("print_paper_a4_button"),
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("طابعة ورق A4 (بالعرض)", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            showPaperPickerDialog = false
                            BackupTableExporter.printBackupTable(context, report, PrintPaperSize.THERMAL_80MM)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("print_paper_80mm_button"),
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("طابعة حرارية 80 ملم", fontWeight = FontWeight.Bold, color = EmeraldDeep)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showPaperPickerDialog = false },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
        )
    }

    val horizontalScrollState = rememberScrollState()
    val selectedPersonName = people.firstOrNull { it.id == selectedPersonId }?.name ?: "كل الأشخاص"

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = SurfacePure,
                shadowElevation = 2.dp,
                modifier = Modifier.border(1.dp, SurfaceDivider, CircleShape),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("backup_table_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "رجوع",
                        tint = EmeraldDeep,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "جدول الاحتياط",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDeep,
                )
                Text(
                    text = "سجل الديون • ${report.generatedAtText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = CircleShape,
                color = SurfacePure,
                shadowElevation = 2.dp,
                modifier = Modifier.border(1.dp, SurfaceDivider, CircleShape),
            ) {
                IconButton(
                    onClick = onRefreshFromCloud,
                    modifier = Modifier.testTag("backup_table_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "تحديث البيانات من قاعدة البيانات",
                        tint = EmeraldDeep,
                    )
                }
            }
        }

        when (snapshotState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                        Text("جاري جلب أحدث البيانات من السحابة...", color = TextSecondary)
                    }
                }
            }

            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DebtRedSoft),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(snapshotState.message, color = DebtRed, textAlign = TextAlign.Center)
                            Button(
                                onClick = onRefreshFromCloud,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }
            }

            is UiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Summary Card
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EmeraldMintBg),
                            border = BorderStroke(1.2.dp, GoldBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BackupSummaryTile(
                                        label = "مجموع الديون",
                                        value = BackupTableExporter.formatDinars(report.totalDebt),
                                        valueColor = DebtRed,
                                        modifier = Modifier.weight(1f),
                                    )
                                    BackupSummaryTile(
                                        label = "مجموع التسديد",
                                        value = BackupTableExporter.formatDinars(report.totalPaid),
                                        valueColor = PaidGreen,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BackupSummaryTile(
                                        label = "مجموع الباقي الكلي",
                                        value = BackupTableExporter.formatDinars(report.totalRemaining),
                                        valueColor = EmeraldDeep,
                                        modifier = Modifier.weight(1f),
                                    )
                                    BackupSummaryTile(
                                        label = "عدد الأشخاص",
                                        value = "${report.peopleCount}",
                                        valueColor = EmeraldPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Text(
                                    text = "تاريخ ووقت إنشاء الجدول: ${report.generatedAtText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    // Filters Card
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfacePure),
                            border = BorderStroke(1.dp, SurfaceDivider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "تصفية الجدول قبل الحفظ أو الطباعة",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldDeep,
                                )

                                // Person dropdown + Date filters
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(modifier = Modifier.weight(1.2f)) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selectedPersonId != null) EmeraldMintBg else SurfacePure,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .border(1.dp, SurfaceDivider, RoundedCornerShape(12.dp))
                                                .clickable { personMenuOpen = true }
                                                .testTag("backup_filter_person_button"),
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
                                                    overflow = TextOverflow.Ellipsis,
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
                                                    selectedPersonId = null
                                                    personMenuOpen = false
                                                },
                                            )
                                            people.forEach { p ->
                                                DropdownMenuItem(
                                                    text = { Text(p.name) },
                                                    onClick = {
                                                        selectedPersonId = p.id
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
                                            .weight(0.9f)
                                            .height(48.dp)
                                            .border(1.dp, SurfaceDivider, RoundedCornerShape(12.dp))
                                            .clickable { pickingFromDate = true },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp), tint = EmeraldPrimary)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = fromMillis?.let { formatDateShort(it) } ?: "من تاريخ",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (toMillis != null) EmeraldMintBg else SurfacePure,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .height(48.dp)
                                            .border(1.dp, SurfaceDivider, RoundedCornerShape(12.dp))
                                            .clickable { pickingToDate = true },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp), tint = EmeraldPrimary)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = toMillis?.let { formatDateShort(it) } ?: "إلى تاريخ",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }

                                // Operation type chips + Reset "الكل"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    BackupOperationFilter.entries.forEach { op ->
                                        val selected = operationFilter == op
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) EmeraldDeep else EmeraldMintBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) EmeraldDeep else SurfaceDivider,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { operationFilter = op },
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = op.label,
                                                    color = if (selected) SurfacePure else EmeraldDeep,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (selectedPersonId != null || operationFilter != BackupOperationFilter.ALL || fromMillis != null || toMillis != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "عدد السجلات المطابقة: ${report.rows.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                        TextButton(
                                            onClick = {
                                                selectedPersonId = null
                                                operationFilter = BackupOperationFilter.ALL
                                                fromMillis = null
                                                toMillis = null
                                            },
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text("عرض الكل")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3 Export / Print Buttons
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    pdfLauncher.launch(BackupTableExporter.defaultPdfFileName(report))
                                },
                                enabled = !busyExporting,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("backup_save_pdf_button"),
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حفظ PDF", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }

                            Button(
                                onClick = { showPaperPickerDialog = true },
                                enabled = !busyExporting,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("backup_print_button"),
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("طباعة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }

                            OutlinedButton(
                                onClick = {
                                    excelLauncher.launch(BackupTableExporter.defaultExcelFileName(report))
                                },
                                enabled = !busyExporting,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.3.dp, EmeraldPrimary),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("backup_save_excel_button"),
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "حفظ Excel",
                                    color = EmeraldDeep,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }

                    // Table Header (scrolls horizontally synced with all rows)
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(horizontalScrollState)
                                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                .background(EmeraldDeep)
                        ) {
                            BackupTableHeaderRow()
                        }
                    }

                    if (report.rows.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
                                color = SurfacePure,
                                border = BorderStroke(1.dp, SurfaceDivider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "لا توجد عمليات مطابقة للتصفية المحددة",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(report.rows, key = { _, r -> "${r.serial}_${r.dateText}_${r.timeText}_${r.personId}" }) { idx, row ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(horizontalScrollState)
                                    .background(if (idx % 2 == 0) SurfacePure else EmeraldMintBg)
                                    .border(0.5.dp, SurfaceDivider)
                            ) {
                                BackupTableDataRow(row = row)
                            }
                        }

                        // Totals Footer Row
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(horizontalScrollState)
                                    .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                                    .background(EmeraldSoft)
                                    .border(1.2.dp, EmeraldDeep, RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                            ) {
                                BackupTableTotalsRow(
                                    count = report.rows.size,
                                    peopleCount = report.peopleCount,
                                    totalDebt = report.totalDebt,
                                    totalPaid = report.totalPaid,
                                    totalRemaining = report.totalRemaining,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupSummaryTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfacePure,
        border = BorderStroke(1.dp, SurfaceDivider),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val COL_WIDTHS: List<Dp> = listOf(
    52.dp,   // التسلسل
    130.dp,  // اسم الشخص
    86.dp,   // نوع العملية
    125.dp,  // مبلغ الدين
    125.dp,  // مبلغ التسديد
    135.dp,  // الباقي بعد العملية
    95.dp,   // التاريخ
    92.dp,   // الوقت
    170.dp,  // سجّله
)

@Composable
private fun BackupTableHeaderRow() {
    val titles = listOf(
        "التسلسل",
        "اسم الشخص",
        "نوع العملية",
        "مبلغ الدين",
        "مبلغ التسديد",
        "الباقي بعد العملية",
        "التاريخ",
        "الوقت",
        "سجّله",
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        titles.forEachIndexed { idx, title ->
            Box(
                modifier = Modifier
                    .width(COL_WIDTHS[idx])
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    color = SurfacePure,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun BackupTableDataRow(row: BackupTableRow) {
    val opColor = when {
        row.isDebt -> DebtRed
        row.isPayment -> PaidGreen
        else -> TextPrimary
    }
    val cells = listOf(
        row.serial.toString() to TextPrimary,
        row.personName to TextPrimary,
        row.operationLabel to opColor,
        row.debtAmountText to if (row.debtNumeric != 0L) DebtRed else TextSecondary,
        row.paymentAmountText to if (row.paymentNumeric != 0L) PaidGreen else TextSecondary,
        row.remainingAfterText to if (row.remainingAfterNumeric > 0L) DebtRed else PaidGreen,
        row.dateText to TextSecondary,
        row.timeText to TextSecondary,
        row.recordedByText to TextPrimary,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        cells.forEachIndexed { idx, (value, color) ->
            Box(
                modifier = Modifier
                    .width(COL_WIDTHS[idx])
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = value,
                    color = color,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (idx in setOf(1, 2, 3, 4, 5)) FontWeight.Bold else FontWeight.Normal,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BackupTableTotalsRow(
    count: Int,
    peopleCount: Int,
    totalDebt: Long,
    totalPaid: Long,
    totalRemaining: Long,
) {
    val cells = listOf(
        "∑" to EmeraldDeep,
        "المجاميع النهائية" to EmeraldDeep,
        "$count عملية" to EmeraldDeep,
        BackupTableExporter.formatDinars(totalDebt) to DebtRed,
        BackupTableExporter.formatDinars(totalPaid) to PaidGreen,
        BackupTableExporter.formatDinars(totalRemaining) to EmeraldDeep,
        "—" to EmeraldDeep,
        "—" to EmeraldDeep,
        "عدد الأشخاص: $peopleCount" to EmeraldDeep,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        cells.forEachIndexed { idx, (value, color) ->
            Box(
                modifier = Modifier
                    .width(COL_WIDTHS[idx])
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = value,
                    color = color,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

private fun formatDateShort(millis: Long): String =
    SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
