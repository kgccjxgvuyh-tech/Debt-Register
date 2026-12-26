package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.ui.theme.DebtRed
import com.example.ui.theme.DebtRedSoft
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.ReversalAmber
import com.example.ui.theme.ReversalAmberSoft
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.ArabicFormatters

@Composable
fun AddDebtDialog(
    people: List<Person>,
    initialPersonName: String = "",
    isLoading: Boolean,
    onConfirm: (personName: String, amount: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var personName by remember { mutableStateOf(initialPersonName) }
    var amountText by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val parsedAmount = ArabicFormatters.parseAmount(amountText)
    val matchingSuggestions = remember(personName, people) {
        val q = ArabicFormatters.normalizeArabicName(personName)
        if (q.isEmpty()) people.take(5)
        else people.filter { it.normalizedName.contains(q) }.take(5)
    }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = SurfacePure,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "إضافة دين جديد",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = EmeraldDeep,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = {
                        personName = it
                        localError = null
                    },
                    label = { Text("اسم الشخص") },
                    placeholder = { Text("مثال: أحمد محمد") },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, tint = EmeraldPrimary)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_person_name_input"),
                )

                if (matchingSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        matchingSuggestions.forEach { p ->
                            FilterChip(
                                selected = personName.trim() == p.name,
                                onClick = {
                                    personName = p.name
                                    localError = null
                                },
                                label = { Text(p.name) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        localError = null
                    },
                    label = { Text("مبلغ الدين (د.ع)") },
                    placeholder = { Text("مثال: 1000000") },
                    leadingIcon = {
                        Icon(Icons.Default.Payments, contentDescription = null, tint = EmeraldPrimary)
                    },
                    suffix = { Text("د.ع", color = EmeraldDeep, fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_amount_input"),
                )

                if (parsedAmount != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldMintBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = ArabicFormatters.formatIqd(parsedAmount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldDeep,
                            )
                            Text(
                                text = ArabicFormatters.arabicNumberToWordsIqd(parsedAmount),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        color = DebtRed,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanedName = personName.trim()
                    if (cleanedName.isEmpty()) {
                        localError = "يرجى إدخال اسم الشخص"
                        return@Button
                    }
                    if (parsedAmount == null || parsedAmount <= 0L) {
                        localError = "يرجى إدخال مبلغ دين صحيح أكبر من صفر"
                        return@Button
                    }
                    onConfirm(cleanedName, parsedAmount)
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_add_debt_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = SurfacePure,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("حفظ الدين", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.height(48.dp),
            ) {
                Text("إلغاء", color = TextSecondary)
            }
        },
    )
}

@Composable
fun RecordPaymentDialog(
    peopleWithBalance: List<Person>,
    preselectedPerson: Person?,
    isLoading: Boolean,
    onConfirm: (personId: String, amount: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedPerson by remember {
        mutableStateOf(preselectedPerson ?: peopleWithBalance.firstOrNull())
    }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val parsedAmount = ArabicFormatters.parseAmount(amountText)

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = SurfacePure,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "تسجيل تسديد",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = EmeraldDeep,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (preselectedPerson != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldMintBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = preselectedPerson.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Text(
                                text = "الباقي عليه: ${ArabicFormatters.formatIqd(preselectedPerson.remaining)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DebtRed,
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedPerson?.name ?: "اختر الشخص",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("الشخص") },
                            trailingIcon = {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dropdownExpanded = true },
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { dropdownExpanded = true }
                        )
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                        ) {
                            peopleWithBalance.forEach { person ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(person.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                "الباقي: ${ArabicFormatters.formatIqd(person.remaining)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DebtRed,
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedPerson = person
                                        dropdownExpanded = false
                                        localError = null
                                    },
                                )
                            }
                        }
                    }
                }

                selectedPerson?.let { person ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "أقصى مبلغ للتسديد: ${ArabicFormatters.formatIqd(person.remaining)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        FilterChip(
                            selected = parsedAmount == person.remaining,
                            onClick = {
                                amountText = person.remaining.toString()
                                localError = null
                            },
                            label = { Text("سداد كامل") },
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        localError = null
                    },
                    label = { Text("مبلغ التسديد (د.ع)") },
                    placeholder = { Text("مثال: 500000") },
                    leadingIcon = {
                        Icon(Icons.Default.Payments, contentDescription = null, tint = EmeraldPrimary)
                    },
                    suffix = { Text("د.ع", color = EmeraldDeep, fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input"),
                )

                if (parsedAmount != null) {
                    val remainingAfter = (selectedPerson?.remaining ?: 0L) - parsedAmount
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (remainingAfter < 0L) DebtRedSoft else GoldSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = ArabicFormatters.arabicNumberToWordsIqd(parsedAmount),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (remainingAfter < 0L) {
                                    "تجاوز المبلغ المتبقي!"
                                } else {
                                    "الباقي بعد التسديد: ${ArabicFormatters.formatIqd(remainingAfter)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (remainingAfter < 0L) DebtRed else EmeraldDeep,
                            )
                        }
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        color = DebtRed,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val person = selectedPerson
                    if (person == null) {
                        localError = "يرجى اختيار الشخص"
                        return@Button
                    }
                    if (parsedAmount == null || parsedAmount <= 0L) {
                        localError = "يرجى إدخال مبلغ تسديد صحيح"
                        return@Button
                    }
                    if (parsedAmount > person.remaining) {
                        localError = "لا يسمح أن يتجاوز مبلغ التسديد المتبقي (${ArabicFormatters.formatIqd(person.remaining)})"
                        return@Button
                    }
                    onConfirm(person.id, parsedAmount)
                },
                enabled = !isLoading && selectedPerson != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_payment_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = SurfacePure,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("حفظ التسديد", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.height(48.dp),
            ) {
                Text("إلغاء", color = TextSecondary)
            }
        },
    )
}

@Composable
fun ReversalDialog(
    transaction: LedgerTransaction,
    isLoading: Boolean,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = SurfacePure,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = ReversalAmber)
                Text(
                    text = "عملية تصحيح عكسية",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ReversalAmberSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "لن تُحذف العملية الأصلية رقم (${ArabicFormatters.formatReceiptNumber(transaction.receiptNumber)})؛ بل ستُضاف عملية عكسية جديدة بمبلغ ${ArabicFormatters.formatIqd(transaction.amount)} لحفظ سجل التدقيق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it
                        localError = null
                    },
                    label = { Text("سبب التصحيح العكسي") },
                    placeholder = { Text("مثال: إدخال مبلغ خاطئ") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (!localError.isNullOrBlank()) {
                    Text(localError!!, color = DebtRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = reason.trim()
                    if (trimmed.length < 3) {
                        localError = "يرجى كتابة سبب واضح للتصحيح (3 أحرف على الأقل)"
                        return@Button
                    }
                    onConfirm(trimmed)
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ReversalAmber),
                modifier = Modifier.height(48.dp),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = SurfacePure, modifier = Modifier.size(20.dp))
                } else {
                    Text("تنفيذ التصحيح العكسي", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.height(48.dp),
            ) {
                Text("إلغاء", color = TextSecondary)
            }
        },
    )
}
