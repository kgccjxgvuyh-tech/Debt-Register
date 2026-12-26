package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HowToReg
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.ArabicFormatters
import com.example.util.ReceiptPrinter

private val PaperIvory = Color(0xFFFBF9F3)
private val ReceiptGreenDark = Color(0xFF0E4D31)
private val ReceiptGold = Color(0xFFC59B27)
private val ReceiptGoldSoft = Color(0xFFF8F1DC)
private val ReceiptCrimson = Color(0xFF8B1E1E)
private val ReceiptDotGray = Color(0xFF9FB0A5)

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
        TransactionType.DEBT -> "وَصْلُ دَيْن"
        TransactionType.PAYMENT -> "وَصْلُ تَسْدِيدِ دَيْن"
        TransactionType.REVERSAL_DEBT -> "إِشْعَارُ تَصْحِيحِ دَيْن"
        TransactionType.REVERSAL_PAYMENT -> "إِشْعَارُ تَصْحِيحِ تَسْدِيد"
    }
    val personLabel = if (isPayment) "استلمنا من السيد:" else "اسم الشخص:"
    val amountLabel = when (txType) {
        TransactionType.DEBT -> "مبلغ الدين:"
        TransactionType.PAYMENT -> "مبلغ التسديد:"
        TransactionType.REVERSAL_DEBT, TransactionType.REVERSAL_PAYMENT -> "مبلغ التصحيح:"
    }
    val amountWords = ArabicFormatters.arabicNumberToWordsIqd(transaction.amount)
    val operatorFull = "${transaction.recordedByRole} ${transaction.recordedByName}".trim()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            color = SurfacePure,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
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

                // Ivory ticket sheet with ornate double green & gold frame and serrated bottom
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperIvory)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Main framed body
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawOrnateReceiptFrame()
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ReceiptBookEmblem(modifier = Modifier.size(width = 76.dp, height = 56.dp))

                                Text(
                                    text = "سجل الديون",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = AmiriFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                    ),
                                    color = ReceiptGreenDark,
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .padding(top = 2.dp, bottom = 10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(ReceiptGold.copy(alpha = 0.6f)),
                                    )
                                    Text(
                                        text = "لإدارة الديون بكل سهولة",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(ReceiptGold.copy(alpha = 0.6f)),
                                    )
                                }

                                // Ornate Cartouche Title
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth(0.88f)
                                        .padding(vertical = 2.dp),
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .matchParentSize(),
                                    ) {
                                        drawCartoucheFrame()
                                    }
                                    Text(
                                        text = receiptTitle,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 27.sp,
                                        ),
                                        color = ReceiptGreenDark,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                    )
                                }

                                // Delicate gold curve below title
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(8.dp),
                                ) {
                                    val path = Path().apply {
                                        moveTo(size.width * 0.1f, size.height * 0.35f)
                                        quadraticTo(size.width * 0.5f, size.height * 0.95f, size.width * 0.9f, size.height * 0.25f)
                                    }
                                    drawPath(
                                        path = path,
                                        color = ReceiptGold,
                                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
                                    )
                                }

                                if (isDuplicate) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = DebtRedSoft,
                                        modifier = Modifier.border(1.dp, DebtRed, RoundedCornerShape(8.dp)),
                                    ) {
                                        Text(
                                            text = "★ نسخة ثانية ★",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DebtRed,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Receipt number oval pill
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = ReceiptGoldSoft,
                                    modifier = Modifier.border(1.dp, ReceiptGold, RoundedCornerShape(20.dp)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "رقم الوصل:",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary,
                                        )
                                        Text(
                                            text = "◆",
                                            color = ReceiptGold,
                                            fontSize = 10.sp,
                                        )
                                        Text(
                                            text = ArabicFormatters.formatReceiptNumber(transaction.receiptNumber),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            color = TextPrimary,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // 7 Data rows matching the exact order and style of the reference receipt
                                ReceiptInfoRow(
                                    icon = Icons.Default.Person,
                                    label = personLabel,
                                    value = transaction.personName,
                                )
                                ReceiptInfoRow(
                                    icon = Icons.Default.Payments,
                                    label = amountLabel,
                                    value = ArabicFormatters.formatIqd(transaction.amount),
                                    valueColor = TextPrimary,
                                    boldValue = true,
                                )
                                ReceiptInfoRow(
                                    icon = Icons.Default.Create,
                                    label = "المبلغ كتابة:",
                                    value = amountWords,
                                    compactValue = true,
                                )
                                ReceiptInfoRow(
                                    icon = Icons.Default.AccountBalanceWallet,
                                    label = "الباقي عليه:",
                                    value = ArabicFormatters.formatIqd(transaction.balanceAfter),
                                    valueColor = if (transaction.balanceAfter > 0L) ReceiptCrimson else ReceiptGreenDark,
                                    boldValue = true,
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
                                    icon = Icons.Default.HowToReg,
                                    label = "سجّله:",
                                    value = operatorFull,
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Subtle gold ornament divider
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(ReceiptGold.copy(alpha = 0.5f)),
                                    )
                                    Text(
                                        text = "❖",
                                        color = ReceiptGold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(ReceiptGold.copy(alpha = 0.5f)),
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Bottom Signature (right in RTL) & Seal (left in RTL)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.Start,
                                    ) {
                                        Text(
                                            text = "التوقيع",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = TextPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(18.dp))
                                        HorizontalDivider(
                                            color = ReceiptDotGray,
                                            thickness = 1.dp,
                                            modifier = Modifier.fillMaxWidth(0.78f),
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(bottom = 2.dp),
                                    ) {
                                        Text(
                                            text = "❧ ❖ ❧",
                                            color = ReceiptGold,
                                            fontSize = 11.sp,
                                        )
                                        Text(
                                            text = "سجل الديون",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = AmiriFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = ReceiptGreenDark,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(72.dp)
                                                .height(1.2.dp)
                                                .background(ReceiptGold.copy(alpha = 0.7f)),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Dashed cut line with scissors icon on left
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(2.dp),
                            ) {
                                drawLine(
                                    color = ReceiptDotGray,
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ContentCut,
                                contentDescription = null,
                                tint = ReceiptGreenDark,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(16.dp),
                            )
                        }

                        // Thank-you stub footer
                        Text(
                            text = "◆  شكراً لتعاملكم معنا  ◆",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                        )

                        // Serrated bottom ticket edge
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        ) {
                            val step = 12.dp.toPx()
                            var x = 0f
                            val p = Path().apply { moveTo(0f, 0f) }
                            while (x < size.width) {
                                p.lineTo(x + step / 2f, size.height)
                                p.lineTo((x + step).coerceAtMost(size.width), 0f)
                                x += step
                            }
                            drawPath(p, color = Color(0xFFE3DFD3))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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
private fun ReceiptBookEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Gold swoop underneath book
        val swoop = Path().apply {
            moveTo(w * 0.14f, h * 0.72f)
            quadraticTo(w * 0.48f, h * 0.96f, w * 0.86f, h * 0.64f)
        }
        drawPath(
            path = swoop,
            color = ReceiptGold,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )

        // Small gold leaves at right side
        val leaf1 = Path().apply {
            moveTo(w * 0.76f, h * 0.64f)
            quadraticTo(w * 0.84f, h * 0.48f, w * 0.90f, h * 0.56f)
            quadraticTo(w * 0.83f, h * 0.66f, w * 0.76f, h * 0.64f)
        }
        drawPath(leaf1, color = ReceiptGold)

        // Angled closed emerald ledger book matching reference receipt icon
        rotate(degrees = -12f, pivot = Offset(w * 0.5f, h * 0.48f)) {
            val left = w * 0.27f
            val top = h * 0.13f
            val bw = w * 0.44f
            val bh = h * 0.64f

            // White/cream page thickness at bottom & right
            drawRoundRect(
                color = Color(0xFFF3EFE4),
                topLeft = Offset(left + 3.dp.toPx(), top + 4.dp.toPx()),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            // Front emerald cover
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFF0A472B), Color(0xFF166D45))),
                topLeft = Offset(left, top),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            // Gold bookmark band along spine
            drawRect(
                color = ReceiptGold,
                topLeft = Offset(left + bw * 0.13f, top),
                size = Size(bw * 0.12f, bh),
            )
            // Tiny gold header lines on cover
            for (i in 0..2) {
                val ly = top + bh * (0.28f + i * 0.14f)
                drawLine(
                    color = ReceiptGold.copy(alpha = 0.85f),
                    start = Offset(left + bw * 0.36f, ly),
                    end = Offset(left + bw * 0.82f, ly),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawOrnateReceiptFrame() {
    val w = size.width
    val h = size.height
    val outerInset = 2.dp.toPx()
    val innerInset = 7.dp.toPx()

    // Outer deep green border
    drawRect(
        color = ReceiptGreenDark,
        topLeft = Offset(outerInset, outerInset),
        size = Size(w - outerInset * 2, h - outerInset * 2),
        style = Stroke(width = 1.8.dp.toPx()),
    )
    // Inner green & gold double trim
    drawRect(
        color = ReceiptGold,
        topLeft = Offset(innerInset, innerInset),
        size = Size(w - innerInset * 2, h - innerInset * 2),
        style = Stroke(width = 1.1.dp.toPx()),
    )

    // Decorative corner botanical flourishes at all 4 corners
    val cornerSize = 18.dp.toPx()
    val corners = listOf(
        Triple(innerInset, innerInset, Pair(1f, 1f)),
        Triple(w - innerInset, innerInset, Pair(-1f, 1f)),
        Triple(innerInset, h - innerInset, Pair(1f, -1f)),
        Triple(w - innerInset, h - innerInset, Pair(-1f, -1f)),
    )
    for ((cx, cy, dir) in corners) {
        val sx = dir.first
        val sy = dir.second
        val flourish = Path().apply {
            moveTo(cx, cy + sy * cornerSize)
            quadraticTo(cx + sx * cornerSize * 0.35f, cy + sy * cornerSize * 0.35f, cx + sx * cornerSize, cy)
        }
        drawPath(
            path = flourish,
            color = ReceiptGreenDark,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(
            color = ReceiptGold,
            radius = 2.2.dp.toPx(),
            center = Offset(cx + sx * cornerSize * 0.42f, cy + sy * cornerSize * 0.42f),
        )
    }
}

private fun DrawScope.drawCartoucheFrame() {
    val w = size.width
    val h = size.height
    val notch = 10.dp.toPx()

    val cartouche = Path().apply {
        moveTo(notch, 0f)
        lineTo(w - notch, 0f)
        quadraticTo(w - notch * 0.4f, h * 0.2f, w, h * 0.5f)
        quadraticTo(w - notch * 0.4f, h * 0.8f, w - notch, h)
        lineTo(notch, h)
        quadraticTo(notch * 0.4f, h * 0.8f, 0f, h * 0.5f)
        quadraticTo(notch * 0.4f, h * 0.2f, notch, 0f)
        close()
    }
    drawPath(path = cartouche, color = Color(0xFFFFFFFF))
    drawPath(
        path = cartouche,
        color = ReceiptGreenDark,
        style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round),
    )

    val inset = 2.5.dp.toPx()
    val inner = Path().apply {
        moveTo(notch + inset, inset)
        lineTo(w - notch - inset, inset)
        quadraticTo(w - notch * 0.45f, h * 0.24f, w - inset * 1.4f, h * 0.5f)
        quadraticTo(w - notch * 0.45f, h * 0.76f, w - notch - inset, h - inset)
        lineTo(notch + inset, h - inset)
        quadraticTo(notch * 0.45f, h * 0.76f, inset * 1.4f, h * 0.5f)
        quadraticTo(notch * 0.45f, h * 0.24f, notch + inset, inset)
        close()
    }
    drawPath(
        path = inner,
        color = ReceiptGold,
        style = Stroke(width = 0.8.dp.toPx(), join = StrokeJoin.Round),
    )
}

@Composable
private fun ReceiptInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
    boldValue: Boolean = false,
    compactValue: Boolean = false,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ReceiptGreenDark,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                ),
                color = ReceiptGreenDark,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp),
            ) {
                drawLine(
                    color = ReceiptDotGray,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 5f), 0f),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = value,
                style = when {
                    boldValue -> MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                    )
                    compactValue -> MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                    else -> MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    )
                },
                color = valueColor,
                textAlign = TextAlign.End,
            )
        }
        HorizontalDivider(
            color = ReceiptGold.copy(alpha = 0.25f),
            thickness = 0.5.dp,
        )
    }
}
