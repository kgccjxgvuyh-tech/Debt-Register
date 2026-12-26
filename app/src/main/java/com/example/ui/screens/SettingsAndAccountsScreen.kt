package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.model.UiState
import com.example.ui.theme.DebtRed
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenSoft
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.ReceiptPrinter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsAndAccountsScreen(
    currentUser: StaffAccount,
    staffAccountsState: UiState<List<StaffAccount>>,
    people: List<Person>,
    transactions: List<LedgerTransaction>,
    actionLoading: Boolean,
    onUpdateAccount: (
        target: StaffAccount,
        newUsername: String,
        newDisplayName: String,
        newPasscode: String?,
        active: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onLogout: () -> Unit,
    onBackupResult: (String) -> Unit,
) {
    val context = LocalContext.current
    var editingAccount by remember { mutableStateOf<StaffAccount?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = ReceiptPrinter.buildJsonBackup(
                    people = people,
                    transactions = transactions,
                    exportedBy = "${currentUser.roleLabel}: ${currentUser.displayName}",
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                onBackupResult("تم تصدير النسخة الاحتياطية بنجاح")
            } catch (e: Exception) {
                onBackupResult("تعذر تصدير النسخة الاحتياطية: ${e.localizedMessage}")
            }
        }
    }

    val accounts = (staffAccountsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "الحساب والإعدادات",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = EmeraldDeep,
            )
        }

        // Current User Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfacePure),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SurfaceDivider, RoundedCornerShape(18.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                        Column {
                            Text(
                                text = currentUser.displayName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Text(
                                text = currentUser.roleLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldPrimary,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldMintBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (currentUser.canManageAccounts()) {
                                "الصلاحيات: صلاحيات كاملة (إضافة دين، تسديد، سجل التدقيق، طباعة الوصولات، تصحيح عكسي، وإدارة الحسابات الأربعة)"
                            } else {
                                "الصلاحيات: إضافة دين، تسجيل تسديد، البحث، عرض السجل، طباعة الوصولات وكشف الحساب (دون إدارة الحسابات أو الحذف)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportLauncher.launch("debt_ledger_backup_$stamp.json")
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نسخة احتياطية", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = onLogout,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DebtRed),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تسجيل الخروج", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Manager-only Account Management Section
        if (currentUser.canManageAccounts()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = EmeraldDeep)
                    Text(
                        text = "إدارة الحسابات الأربعة المخولة",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldDeep,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldBorder, RoundedCornerShape(12.dp)),
                ) {
                    Text(
                        text = "يسمح البرنامج بدخول هذه الحسابات الأربعة فقط، ولا يمكن إضافة حسابات أخرى.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            items(accounts, key = { it.id }) { account ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfacePure),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SurfaceDivider, RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${account.roleLabel}: ${account.displayName}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Text(
                                text = "اسم الدخول: ${account.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (account.active) PaidGreenSoft else EmeraldSoft,
                                modifier = Modifier.padding(top = 4.dp),
                            ) {
                                Text(
                                    text = if (account.active) "حساب مفعّل" else "حساب معطّل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (account.active) PaidGreen else DebtRed,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { editingAccount = account },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("edit_account_${account.id}"),
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تعديل")
                        }
                    }
                }
            }
        }
    }

    editingAccount?.let { target ->
        EditStaffAccountDialog(
            account = target,
            isSelf = target.id == currentUser.id,
            isLoading = actionLoading,
            onConfirm = { newUsername, newDisplayName, newPasscode, active ->
                onUpdateAccount(
                    target,
                    newUsername,
                    newDisplayName,
                    newPasscode,
                    active,
                ) {
                    editingAccount = null
                }
            },
            onDismiss = { if (!actionLoading) editingAccount = null },
        )
    }
}

@Composable
private fun EditStaffAccountDialog(
    account: StaffAccount,
    isSelf: Boolean,
    isLoading: Boolean,
    onConfirm: (username: String, displayName: String, newPasscode: String?, active: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var username by remember { mutableStateOf(account.username) }
    var displayName by remember { mutableStateOf(account.displayName) }
    var newPasscode by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(account.active) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfacePure,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "تعديل حساب: ${account.roleLabel}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = EmeraldDeep,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errorText = null },
                    label = { Text("اسم المستخدم للدخول") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorText = null },
                    label = { Text("الاسم الظاهر في الوصولات") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newPasscode,
                    onValueChange = { newPasscode = it; errorText = null },
                    label = { Text("الرمز الجديد (اختياري)") },
                    placeholder = { Text("اتركه فارغاً للإبقاء على الرمز الحالي") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isSelf) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("تفعيل الحساب للدخول", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
                if (!errorText.isNullOrBlank()) {
                    Text(errorText!!, color = DebtRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (username.trim().length < 2 || displayName.trim().length < 2) {
                        errorText = "الاسم يجب أن يكون حرفين على الأقل"
                        return@Button
                    }
                    if (newPasscode.isNotBlank() && newPasscode.trim().length < 4) {
                        errorText = "الرمز الجديد يجب أن لا يقل عن 4 خانات"
                        return@Button
                    }
                    onConfirm(username, displayName, newPasscode.ifBlank { null }, active)
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.height(48.dp),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = SurfacePure, modifier = Modifier.size(18.dp))
                } else {
                    Text("حفظ التعديلات", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading, modifier = Modifier.height(48.dp)) {
                Text("إلغاء", color = TextSecondary)
            }
        },
    )
}
