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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.LedgerRepository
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
import com.example.ui.theme.PaidGreenSoft
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class PendingAccountSave(
    val account: StaffAccount,
    val requestedUsername: String?,
    val newPasscode: String?,
    val onSavedClearPasscode: () -> Unit,
)

@Composable
fun AccountManagementScreen(
    currentUser: StaffAccount,
    staffAccountsState: UiState<List<StaffAccount>>,
    actionLoading: Boolean,
    onBack: () -> Unit,
    onSaveAccount: (
        target: StaffAccount,
        newUsername: String?,
        newPasscode: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
) {
    BackHandler(onBack = onBack)

    if (!currentUser.canManageAccounts()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val accounts = (staffAccountsState as? UiState.Success)?.data ?: emptyList()

    var pendingSave by remember { mutableStateOf<PendingAccountSave?>(null) }
    var alertWarningMessage by remember { mutableStateOf<String?>(null) }
    var lastSuccessMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar with Back button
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
                    modifier = Modifier.testTag("accounts_back_button"),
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
                    text = "إدارة الحسابات",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDeep,
                )
                Text(
                    text = "صلاحية خاصة بـ ${currentUser.roleLabel}: ${currentUser.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(EmeraldSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = EmeraldDeep,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "الحسابات الأربعة المخوّلة فقط",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldDeep,
                        )
                        Text(
                            text = "• أسماء المدير العام (غسان) والمدير التنفيذي (عبدالله) ثابتة ولا تتغير، مع إمكانية تغيير رموز الدخول لجميع الحسابات.\n• عند تغيير اسم الإداري، تبقى العمليات القديمة باسم من سجّلها وقتها وتظهر العمليات الجديدة بالاسم الجديد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                    }
                }
            }

            if (!lastSuccessMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PaidGreenSoft,
                        border = BorderStroke(1.dp, PaidGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("accounts_success_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = PaidGreen,
                            )
                            Text(
                                text = lastSuccessMessage!!,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PaidGreen,
                            )
                        }
                    }
                }
            }

            when (staffAccountsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = EmeraldPrimary)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DebtRedSoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = staffAccountsState.message,
                                color = DebtRed,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    items(accounts, key = { it.id }) { account ->
                        InlineAccountEditorCard(
                            account = account,
                            allAccounts = accounts,
                            isSelf = account.id == currentUser.id,
                            actionLoading = actionLoading,
                            onRequestSave = { requestedUsername, newPasscode, clearPasscode ->
                                lastSuccessMessage = null
                                val validation = LedgerRepository.AccountUpdateValidator.validate(
                                    targetAccount = account,
                                    allAccounts = accounts,
                                    requestedUsername = requestedUsername,
                                    requestedPasscode = newPasscode,
                                )
                                validation.onSuccess {
                                    pendingSave = PendingAccountSave(
                                        account = account,
                                        requestedUsername = requestedUsername,
                                        newPasscode = newPasscode,
                                        onSavedClearPasscode = clearPasscode,
                                    )
                                }.onFailure { err ->
                                    alertWarningMessage = err.message ?: "يرجى التحقق من البيانات المدخلة"
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    pendingSave?.let { req ->
        val trimmedNewName = req.requestedUsername?.trim()?.replace(Regex("\\s+"), " ")
        val nameWillChange = !req.account.isNameFixed() &&
            !trimmedNewName.isNullOrEmpty() &&
            trimmedNewName != req.account.username.trim()
        val passcodeWillChange = !req.newPasscode.isNullOrBlank()

        AlertDialog(
            onDismissRequest = { if (!actionLoading) pendingSave = null },
            containerColor = SurfacePure,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "تأكيد الحفظ",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDeep,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "هل أنت متأكد من حفظ التعديلات على حساب (${req.account.roleLabel}: ${req.account.displayName})؟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                    if (nameWillChange) {
                        Text(
                            text = "• اسم المستخدم الجديد: $trimmedNewName",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldDeep,
                        )
                    }
                    if (passcodeWillChange) {
                        Text(
                            text = "• سيتم تعيين رمز الدخول الجديد فوراً وإلغاء الرمز القديم.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldDeep,
                        )
                    }
                    if (req.account.id == currentUser.id) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldMintBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "ستبقى مسجلاً للدخول في حسابك بعد تحديث الرمز.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAccount(
                            req.account,
                            req.requestedUsername,
                            req.newPasscode,
                            {
                                req.onSavedClearPasscode()
                                pendingSave = null
                                lastSuccessMessage = "تم الحفظ بنجاح"
                            },
                            { errorMsg ->
                                pendingSave = null
                                alertWarningMessage = errorMsg
                            },
                        )
                    },
                    enabled = !actionLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_save_account_button"),
                ) {
                    if (actionLoading) {
                        CircularProgressIndicator(color = SurfacePure, modifier = Modifier.size(18.dp))
                    } else {
                        Text("تأكيد الحفظ", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingSave = null },
                    enabled = !actionLoading,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
        )
    }

    alertWarningMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { alertWarningMessage = null },
            containerColor = SurfacePure,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = DebtRed,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = {
                Text(
                    text = "تنبيه",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = DebtRed,
                )
            },
            text = {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
            },
            confirmButton = {
                Button(
                    onClick = { alertWarningMessage = null },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("حسناً", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun InlineAccountEditorCard(
    account: StaffAccount,
    allAccounts: List<StaffAccount>,
    isSelf: Boolean,
    actionLoading: Boolean,
    onRequestSave: (
        requestedUsername: String?,
        newPasscode: String?,
        clearPasscode: () -> Unit,
    ) -> Unit,
) {
    val isNameFixed = account.isNameFixed()
    var usernameInput by remember(account.id, account.username) {
        mutableStateOf(account.username)
    }
    var newPasscodeInput by remember(account.id) { mutableStateOf("") }
    var showPasscode by remember(account.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfacePure),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isNameFixed) 1.2.dp else 1.dp,
                color = if (isNameFixed) GoldBorder else SurfaceDivider,
                shape = RoundedCornerShape(18.dp),
            )
            .testTag("account_card_${account.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.roleLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldDeep,
                    )
                    Text(
                        text = "الاسم الحالي: ${account.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isSelf) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSoft,
                        ) {
                            Text(
                                text = "حسابك الحالي",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldDeep,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isNameFixed) GoldSoft else EmeraldMintBg,
                    ) {
                        Text(
                            text = if (isNameFixed) "اسم ثابت" else "اسم قابل للتعديل",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (isNameFixed) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldMintBg,
                    border = BorderStroke(1.dp, SurfaceDivider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "اسم المستخدم",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            Text(
                                text = account.username,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldDeep,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "الاسم ثابت ولا يتغير",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "ثابت",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary,
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = usernameInput,
                    onValueChange = { usernameInput = it },
                    label = { Text("اسم المستخدم") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = SurfaceDivider,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_username_${account.id}"),
                )
            }

            OutlinedTextField(
                value = newPasscodeInput,
                onValueChange = { newPasscodeInput = it },
                label = { Text("رمز دخول جديد") },
                placeholder = { Text("أدخل الرمز الجديد (4 خانات فأكثر)") },
                singleLine = true,
                visualTransformation = if (showPasscode) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(
                        onClick = { showPasscode = !showPasscode },
                        modifier = Modifier.testTag("toggle_passcode_${account.id}"),
                    ) {
                        Icon(
                            imageVector = if (showPasscode) {
                                Icons.Default.VisibilityOff
                            } else {
                                Icons.Default.Visibility
                            },
                            contentDescription = if (showPasscode) "إخفاء الرمز" else "إظهار الرمز",
                            tint = TextSecondary,
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = SurfaceDivider,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_passcode_${account.id}"),
            )

            // Instant non-blocking duplicate indicator if admin typed another user's name
            val liveValidationError = remember(usernameInput, newPasscodeInput, account, allAccounts) {
                if (!isNameFixed && usernameInput.trim().length >= 2) {
                    val norm = com.example.util.ArabicFormatters.normalizeArabicName(usernameInput)
                    val dup = allAccounts.firstOrNull { other ->
                        other.id != account.id &&
                            (com.example.util.ArabicFormatters.normalizeArabicName(other.username) == norm ||
                                com.example.util.ArabicFormatters.normalizeArabicName(other.displayName) == norm)
                    }
                    if (dup != null) "تنبيه: اسم المستخدم مستخدم بالفعل لحساب آخر" else null
                } else {
                    null
                }
            }
            if (liveValidationError != null) {
                Text(
                    text = liveValidationError,
                    color = DebtRed,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            Button(
                onClick = {
                    onRequestSave(
                        if (isNameFixed) null else usernameInput,
                        newPasscodeInput.ifBlank { null },
                        { newPasscodeInput = "" },
                    )
                },
                enabled = !actionLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_account_${account.id}"),
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "حفظ",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
