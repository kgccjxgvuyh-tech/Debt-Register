package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.LedgerTransaction
import com.example.model.TransactionType
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DebtRed
import com.example.ui.theme.DebtRedSoft
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.ArabicFormatters
import com.example.util.ReceiptPrinter

@Composable
fun ReceiptPreviewDialog(
    transaction: LedgerTransaction,
    isDuplicate: Boolean,
    onPrintConfirmed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val txType = transaction.resolvedType()
    val isPayment = txType == TransactionType.PAYMENT
    val receiptTitle = when (txType) {
        TransactionType.DEBT -> "وَصلُ دَيْن"
        TransactionType.PAYMENT -> "وَصلُ تَسْدِيدِ دَيْن"
        TransactionType.REVERSAL_DEBT -> "إشْعَارُ تَصْحِيحِ دَيْن"
        TransactionType.REVERSAL_PAYMENT -> "إشْعَارُ تَصْحِيحِ تَسْدِيد"
    }
    val personLabel = if (isPayment) "استلمنا من السيد:" else "اسم الشخص:"
    val amountLabel = when (txType) {
        TransactionType.DEBT -> "مبلغ الدين:"
        TransactionType.PAYMENT -> "مبلغ التسديد:"
        TransactionType.REVERSAL_DEBT, TransactionType.REVERSAL_PAYMENT -> "مبلغ التصحيح:"
    }
    val balanceLabel = if (isPayment) "الباقي عليه بعد التسديد:" else "مجموع الباقي عليه:"
    val amountWords = ArabicFormatters.arabicNumberToWordsIqd(transaction.amount)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = SurfacePure,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "معاينة وصل حراري (80 ملم)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            tint = TextSecondary,
                        )
                    }
                }

                // Double Green + Gold Frame matching the mockup receipts
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.5.dp, EmeraldDeep, RoundedCornerShape(10.dp))
                        .padding(4.dp)
                        .border(1.5.dp, GoldRoyal, RoundedCornerShape(8.dp))
                        .background(SurfacePure, RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        LedgerBookEmblem(size = 44.dp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "برنامج الديون",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = EmeraldDeep,
                        )
                        Text(
                            text = "لإدارة الديون بكل سهولة وتنظيم",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Ornate framed calligraphy title
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = EmeraldMintBg,
                            modifier = Modifier.border(1.5.dp, GoldRoyal, RoundedCornerShape(22.dp)),
                        ) {
                            Text(
                                text = receiptTitle,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                ),
                                color = EmeraldDeep,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                            )
                        }

                        if (isDuplicate) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = DebtRedSoft,
                                modifier = Modifier.border(1.dp, DebtRed, RoundedCornerShape(8.dp)),
                            ) {
                                Text(
                                    text = "★ نسخة ثانية ★",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DebtRed,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GoldSoft,
                            modifier = Modifier.border(1.dp, GoldBorder, RoundedCornerShape(14.dp)),
                        ) {
                            Text(
                                text = "رقم الوصل: ${ArabicFormatters.formatReceiptNumber(transaction.receiptNumber)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        ReceiptInfoRow(
                            icon = Icons.Default.Person,
                            label = personLabel,
                            value = transaction.personName,
                        )
                        ReceiptInfoRow(
                            icon = Icons.Default.Payments,
                            label = amountLabel,
                            value = ArabicFormatters.formatIqd(transaction.amount),
                            highlightValue = true,
                        )

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldMintBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .border(1.dp, EmeraldSoft, RoundedCornerShape(8.dp)),
                        ) {
                            Text(
                                text = "المبلغ كتابة: $amountWords",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            )
                        }

                        ReceiptInfoRow(
                            icon = Icons.Default.AccountBalanceWallet,
                            label = balanceLabel,
                            value = ArabicFormatters.formatIqd(transaction.balanceAfter),
                        )

                        if (!transaction.reversalReason.isNullOrBlank()) {
                            ReceiptInfoRow(
                                icon = Icons.Default.Edit,
                                label = "سبب التصحيح:",
                                value = transaction.reversalReason,
                            )
                        }

                        ReceiptInfoRow(
                            icon = Icons.Default.CalendarToday,
                            label = "التاريخ:",
                            value = ArabicFormatters.formatDate(transaction.createdAt),
                        )
                        ReceiptInfoRow(
                            icon = Icons.Default.Schedule,
                            label = "الوقت:",
                            value = ArabicFormatters.formatTime(transaction.createdAt),
                        )
                        ReceiptInfoRow(
                            icon = Icons.Default.Edit,
                            label = "سجّله:",
                            value = "${transaction.recordedByRole} ${transaction.recordedByName}",
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "التوقيع",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                HorizontalDivider(
                                    color = TextSecondary.copy(alpha = 0.5f),
                                    thickness = 1.dp,
                                    modifier = Modifier.fillMaxWidth(0.8f),
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldSoft,
                                modifier = Modifier.border(1.5.dp, EmeraldDeep, RoundedCornerShape(10.dp)),
                            ) {
                                Text(
                                    text = "برنامج الديون",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldDeep,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = GoldBorder, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCut,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "شكراً لتعاملكم معنا",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            ReceiptPrinter.printTransactionReceipt(
                                context = context,
                                tx = transaction,
                                isDuplicate = isDuplicate,
                                onPrintStarted = onPrintConfirmed,
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("print_receipt_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "طباعة الوصل",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Text("إغلاق")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    highlightValue: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = EmeraldDeep,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = EmeraldDeep,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Color(0xFFD5E2DA)),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            style = if (highlightValue) {
                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            } else {
                MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
            },
            color = if (highlightValue) EmeraldDeep else TextPrimary,
        )
    }
}
