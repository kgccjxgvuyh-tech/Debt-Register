package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.StaffAccount
import com.example.model.StaffRoleType
import com.example.model.UiState
import com.example.ui.components.LedgerBookEmblem
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DebtRed
import com.example.ui.theme.DebtRedSoft
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LoginScreen(
    staffAccountsState: UiState<List<StaffAccount>>,
    isLoading: Boolean,
    errorMessage: String?,
    onLogin: (username: String, passcode: String) -> Unit,
    onInitializeAccounts: (Map<StaffRoleType, String>) -> Unit,
    onClearError: () -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var passcode by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val needsFirstTimeActivation =
        staffAccountsState is UiState.Success && staffAccountsState.data.isEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        EmeraldSoft.copy(alpha = 0.7f),
                        BackgroundLight,
                        SurfacePure,
                    )
                )
            )
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                LedgerBookEmblem(size = 94.dp)

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.login_brand_title),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = EmeraldDeep,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(28.dp))

                if (needsFirstTimeActivation) {
                    FirstTimeSetupCard(
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        onInitializeAccounts = onInitializeAccounts,
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.username_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    if (errorMessage != null) onClearError()
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.username_hint),
                                        color = TextSecondary.copy(alpha = 0.7f),
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = SurfacePure,
                                    unfocusedContainerColor = SurfacePure,
                                    focusedBorderColor = EmeraldPrimary,
                                    unfocusedBorderColor = SurfaceDivider,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("username_input"),
                            )
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.passcode_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                            OutlinedTextField(
                                value = passcode,
                                onValueChange = {
                                    passcode = it
                                    if (errorMessage != null) onClearError()
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.passcode_hint),
                                        color = TextSecondary.copy(alpha = 0.7f),
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) {
                                                Icons.Default.Visibility
                                            } else {
                                                Icons.Default.VisibilityOff
                                            },
                                            contentDescription = if (passwordVisible) "إخفاء الرمز" else "إظهار الرمز",
                                            tint = TextSecondary,
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (!isLoading) onLogin(username, passcode)
                                    }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = SurfacePure,
                                    unfocusedContainerColor = SurfacePure,
                                    focusedBorderColor = EmeraldPrimary,
                                    unfocusedBorderColor = SurfaceDivider,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("passcode_input"),
                            )
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DebtRedSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = DebtRed,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        if (staffAccountsState is UiState.Error) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DebtRedSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = staffAccountsState.message,
                                    color = DebtRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = { onLogin(username, passcode) },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = SurfacePure,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("login_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = SurfacePure,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp),
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.login_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.data_saved_safely),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.app_version_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun FirstTimeSetupCard(
    isLoading: Boolean,
    errorMessage: String?,
    onInitializeAccounts: (Map<StaffRoleType, String>) -> Unit,
) {
    val passcodes = remember {
        mutableStateMapOf(
            StaffRoleType.GENERAL_MANAGER to "",
            StaffRoleType.EXECUTIVE_MANAGER to "",
            StaffRoleType.ADMIN_FIRST to "",
            StaffRoleType.ADMIN_SECOND to "",
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfacePure),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, GoldBorder, RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GoldSoft,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "التشغيل الأول: عيّن رموز الدخول للأربعة المخولين فقط (تُحفظ مشفرة في السحابة وتُستخدم في كل الهواتف)",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldDeep,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(10.dp),
                )
            }

            StaffRoleType.entries.forEach { role ->
                OutlinedTextField(
                    value = passcodes[role].orEmpty(),
                    onValueChange = { passcodes[role] = it },
                    label = {
                        Text("${role.defaultRoleLabel}: ${role.defaultDisplayName}")
                    },
                    placeholder = { Text("4 أرقام أو أحرف على الأقل") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_passcode_${role.docId}"),
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = DebtRed,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Button(
                onClick = { onInitializeAccounts(passcodes.toMap()) },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("activate_accounts_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = SurfacePure,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = "حفظ وتفعيل الحسابات الأربعة",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = SurfacePure,
                    )
                }
            }
        }
    }
}
