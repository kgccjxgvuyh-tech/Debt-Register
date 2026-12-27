package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.model.TransactionType
import com.example.ui.components.PersonInitialsAvatar
import com.example.ui.theme.DebtRed
import com.example.ui.theme.DebtRedSoft
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBright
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

private enum class PersonTxFilter(val label: String) {
    ALL("الكل"),
    DEBTS("الديون"),
    PAYMENTS("التسديدات"),
}

@Composable
fun PersonDetailScreen(
    person: Person,
    allTransactions: List<LedgerTransaction>,
    currentUser: StaffAccount,
    onBack: () -> Unit,
    onRecordPaymentClick: () -> Unit,
    onPrintReceiptClick: (LedgerTransaction) -> Unit,
    onReversalClick: (LedgerTransaction) -> Unit,
    onDeletePersonClick: () -> Unit = {},
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var txFilter by remember { mutableStateOf(PersonTxFilter.ALL) }

    val personTransactions = remember(allTransactions, person.id) {
        allTransactions
            .filter { it.personId == person.id }
            .sortedBy { it.receiptNumber }
    }
    val reversedIds = remember(personTransactions) {
        personTransactions.mapNotNull { it.reversedTxId }.toSet()
    }

    val filteredTransactions = remember(personTransactions, txFilter) {
        when (txFilter) {
            PersonTxFilter.ALL -> personTransactions.reversed() // newest first in UI
            PersonTxFilter.DEBTS -> personTransactions.filter {
                it.resolvedType() == TransactionType.DEBT || it.resolvedType() == TransactionType.REVERSAL_DEBT
            }.reversed()
            PersonTxFilter.PAYMENTS -> personTransactions.filter {
                it.resolvedType() == TransactionType.PAYMENT || it.resolvedType() == TransactionType.REVERSAL_PAYMENT
            }.reversed()
        }
    }

    val progressRatio = remember(person.totalDebt, person.totalPaid) {
        if (person.totalDebt <= 0L) 1f
        else (person.totalPaid.toFloat() / person.totalDebt.toFloat()).coerceIn(0f, 1f)
    }
    val progressPercent = (progressRatio * 100).toInt()
    val isSettled = person.remaining <= 0L

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Person Bar matching mockup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = SurfacePure,
                    shadowElevation = 2.dp,
                    modifier = Modifier.border(1.dp, SurfaceDivider, CircleShape),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("person_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "رجوع",
                            tint = EmeraldDeep,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "صفحة الشخص",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSettled) PaidGreenSoft else EmeraldSoft,
                        ) {
                            Text(
                                text = if (isSettled) "مسدد بالكامل" else "حساب نشط",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSettled) PaidGreen else EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            PersonInitialsAvatar(name = person.name, seed = person.id, size = 44.dp)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Rich Emerald Hero Summary Card matching mockup
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(listOf(EmeraldBright, EmeraldDeep))
                        )
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "مجموع الدين",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SurfacePure.copy(alpha = 0.9f),
                                )
                            }
                            Text(
                                text = ArabicFormatters.formatIqd(person.totalDebt),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = SurfacePure,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = GoldBright,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "المسدد",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SurfacePure.copy(alpha = 0.85f),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = ArabicFormatters.formatIqd(person.totalPaid),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = SurfacePure,
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = GoldBright,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "الباقي",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SurfacePure.copy(alpha = 0.85f),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = ArabicFormatters.formatIqd(person.remaining),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (person.remaining > 0L) GoldBright else SurfacePure,
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progressRatio },
                            color = GoldBright,
                            trackColor = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "تم سداد $progressPercent% من إجمالي الدين",
                                style = MaterialTheme.typography.labelSmall,
                                color = SurfacePure.copy(alpha = 0.85f),
                            )
                            Text(
                                text = "آخر تحديث: ${ArabicFormatters.formatDate(person.lastActivityAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SurfacePure.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Transaction History Header + Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "سجل العمليات (${personTransactions.size})",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PersonTxFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = txFilter == filter,
                                onClick = { txFilter = filter },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = SurfacePure,
                                    containerColor = SurfacePure,
                                ),
                            )
                        }
                    }
                }
            }

            items(filteredTransactions, key = { it.id }) { tx ->
                PersonTransactionCard(
                    tx = tx,
                    alreadyReversed = reversedIds.contains(tx.id),
                    canReverse = currentUser.canReverseTransactions(),
                    onPrintReceipt = { onPrintReceiptClick(tx) },
                    onReverse = { onReversalClick(tx) },
                )
            }

            if (currentUser.canManageAccounts()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onDeletePersonClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DebtRed,
                            contentColor = SurfacePure,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("person_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = "حذف الشخص",
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "حذف الشخص",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        // Bottom Dual Large Buttons matching mockup
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onRecordPaymentClick,
                enabled = person.remaining > 0L,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = SurfacePure,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("person_record_payment_button"),
            ) {
                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (person.remaining > 0L) "تسجيل تسديد" else "مسدّد بالكامل",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            OutlinedButton(
                onClick = {
                    ReceiptPrinter.printPersonStatement(
                        context = context,
                        person = person,
                        transactions = personTransactions,
                        printedBy = "${currentUser.roleLabel}: ${currentUser.displayName}",
                    )
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, EmeraldPrimary),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SurfacePure,
                    contentColor = EmeraldDeep,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("person_print_statement_button"),
            ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "طباعة كشف حساب",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun PersonTransactionCard(
    tx: LedgerTransaction,
    alreadyReversed: Boolean,
    canReverse: Boolean,
    onPrintReceipt: () -> Unit,
    onReverse: () -> Unit,
) {
    val txType = tx.resolvedType()
    val isDebt = txType == TransactionType.DEBT
    val isPayment = txType == TransactionType.PAYMENT
    val iconBg = when {
        isDebt -> DebtRedSoft
        isPayment -> PaidGreenSoft
        else -> ReversalAmberSoft
    }
    val accent = when {
        isDebt -> DebtRed
        isPayment -> PaidGreen
        else -> ReversalAmber
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfacePure),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SurfaceDivider, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            isDebt -> Icons.Default.ArrowDownward
                            isPayment -> Icons.Default.CheckCircle
                            else -> Icons.Default.Restore
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${txType.arabicLabel}: ${ArabicFormatters.formatIqd(tx.amount)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        ),
                        color = accent,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = ArabicFormatters.formatDateTime(tx.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "سجّله: ${tx.recordedByRole} ${tx.recordedByName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = iconBg,
                ) {
                    Text(
                        text = "#${ArabicFormatters.formatReceiptNumber(tx.receiptNumber)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (!tx.reversalReason.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ReversalAmberSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "سبب التصحيح: ${tx.reversalReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPrintReceipt,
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

                if (canReverse && (isDebt || isPayment) && !alreadyReversed) {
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
