package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LedgerRepository
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.model.UiState
import com.example.ui.LedgerViewModel
import com.example.ui.MainTab
import com.example.ui.components.AddDebtDialog
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.ReversalDialog
import com.example.ui.components.UserTopHeaderBar
import com.example.ui.screens.AccountManagementScreen
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PeopleDirectoryScreen
import com.example.ui.screens.PersonDetailScreen
import com.example.ui.screens.SettingsAndAccountsScreen
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DebtLedgerTheme
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextSecondary
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DebtLedgerTheme {
                DebtLedgerApp()
            }
        }
    }
}

@Composable
fun DebtLedgerApp() {
    val viewModel: LedgerViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LedgerViewModel(LedgerRepository(db))
            }
        }
    )

    val currentUser by viewModel.syncedCurrentUser.collectAsStateWithLifecycle()
    val staffAccountsState by viewModel.staffAccountsState.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val user = currentUser
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            LoginScreen(
                staffAccountsState = staffAccountsState,
                isLoading = authLoading,
                errorMessage = authError,
                onLogin = viewModel::login,
                onInitializeAccounts = viewModel::initializeAccounts,
                onClearError = viewModel::clearAuthError,
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    } else {
        AuthenticatedWorkspace(
            viewModel = viewModel,
            currentUser = user,
            snackbarHostState = snackbarHostState,
        )
    }
}

@Composable
private fun AuthenticatedWorkspace(
    viewModel: LedgerViewModel,
    currentUser: StaffAccount,
    snackbarHostState: SnackbarHostState,
) {
    val peopleState by viewModel.peopleState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val staffAccountsState by viewModel.staffAccountsState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedPersonId by viewModel.selectedPersonId.collectAsStateWithLifecycle()
    val showAccountManagement by viewModel.showAccountManagement.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val peopleFilter by viewModel.peopleFilter.collectAsStateWithLifecycle()
    val auditPersonFilterId by viewModel.auditPersonFilterId.collectAsStateWithLifecycle()
    val auditFromMillis by viewModel.auditFromMillis.collectAsStateWithLifecycle()
    val auditToMillis by viewModel.auditToMillis.collectAsStateWithLifecycle()
    val actionLoading by viewModel.actionLoading.collectAsStateWithLifecycle()
    val receiptModal by viewModel.receiptModal.collectAsStateWithLifecycle()

    var showAddDebtDialog by remember { mutableStateOf(false) }
    var paymentTargetPerson by remember { mutableStateOf<Person?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var reversalTargetTx by remember { mutableStateOf<LedgerTransaction?>(null) }

    val allPeople = (peopleState as? UiState.Success)?.data ?: emptyList()
    val allTransactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val selectedPerson = remember(allPeople, selectedPersonId) {
        selectedPersonId?.let { id -> allPeople.firstOrNull { it.id == id } }
    }

    Scaffold(
        containerColor = BackgroundLight,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = SurfacePure,
                tonalElevation = 4.dp,
            ) {
                val items = listOf(
                    Triple(MainTab.HOME, "الرئيسية", Pair(Icons.Filled.Home, Icons.Outlined.Home)),
                    Triple(MainTab.PEOPLE, "الأشخاص", Pair(Icons.Filled.Group, Icons.Outlined.Group)),
                    Triple(MainTab.AUDIT, "السجلات", Pair(Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong)),
                    Triple(MainTab.SETTINGS, "الإعدادات", Pair(Icons.Filled.Settings, Icons.Outlined.Settings)),
                )
                items.forEach { (tab, label, icons) ->
                    val selected = selectedTab == tab && selectedPerson == null && !(showAccountManagement && currentUser.canManageAccounts())
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldDeep,
                            selectedTextColor = EmeraldDeep,
                            indicatorColor = EmeraldSoft,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                        ),
                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
            ) {
                if (showAccountManagement && currentUser.canManageAccounts()) {
                    AccountManagementScreen(
                        currentUser = currentUser,
                        staffAccountsState = staffAccountsState,
                        actionLoading = actionLoading,
                        onBack = viewModel::closeAccountManagement,
                        onSaveAccount = viewModel::updateStaffAccount,
                    )
                } else if (selectedPerson != null) {
                    PersonDetailScreen(
                        person = selectedPerson,
                        allTransactions = allTransactions,
                        currentUser = currentUser,
                        onBack = viewModel::closePerson,
                        onRecordPaymentClick = {
                            paymentTargetPerson = selectedPerson
                            showPaymentDialog = true
                        },
                        onPrintReceiptClick = viewModel::openReceiptPreview,
                        onReversalClick = { tx -> reversalTargetTx = tx },
                    )
                } else {
                    UserTopHeaderBar(
                        operator = currentUser,
                        onLogoutClick = viewModel::logout,
                        onAccountManagementClick = if (currentUser.canManageAccounts()) {
                            viewModel::openAccountManagement
                        } else {
                            null
                        },
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedTab) {
                            MainTab.HOME -> HomeScreen(
                                peopleState = peopleState,
                                searchQuery = searchQuery,
                                peopleFilter = peopleFilter,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onFilterChange = viewModel::setPeopleFilter,
                                onPersonClick = { person -> viewModel.openPerson(person.id) },
                                onAddDebtClick = { showAddDebtDialog = true },
                                onRecordPaymentClick = {
                                    paymentTargetPerson = null
                                    showPaymentDialog = true
                                },
                                onViewAllPeopleClick = { viewModel.selectTab(MainTab.PEOPLE) },
                            )

                            MainTab.PEOPLE -> PeopleDirectoryScreen(
                                peopleState = peopleState,
                                searchQuery = searchQuery,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onPersonClick = { person -> viewModel.openPerson(person.id) },
                                onAddDebtClick = { showAddDebtDialog = true },
                            )

                            MainTab.AUDIT -> AuditLogScreen(
                                transactionsState = transactionsState,
                                people = allPeople,
                                currentUser = currentUser,
                                selectedPersonFilterId = auditPersonFilterId,
                                fromMillis = auditFromMillis,
                                toMillis = auditToMillis,
                                onPersonFilterChange = viewModel::setAuditPersonFilter,
                                onDateRangeChange = viewModel::setAuditDateRange,
                                onPrintReceiptClick = viewModel::openReceiptPreview,
                                onReversalClick = { tx -> reversalTargetTx = tx },
                                onBackupExported = viewModel::showMessage,
                            )

                            MainTab.SETTINGS -> SettingsAndAccountsScreen(
                                currentUser = currentUser,
                                people = allPeople,
                                transactions = allTransactions,
                                onOpenAccountManagement = viewModel::openAccountManagement,
                                onLogout = viewModel::logout,
                                onBackupResult = viewModel::showMessage,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDebtDialog) {
        AddDebtDialog(
            people = allPeople,
            isLoading = actionLoading,
            onConfirm = { name, amount ->
                viewModel.addDebt(name, amount) {
                    showAddDebtDialog = false
                }
            },
            onDismiss = { showAddDebtDialog = false },
        )
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            peopleWithBalance = allPeople.filter { it.remaining > 0L },
            preselectedPerson = paymentTargetPerson,
            isLoading = actionLoading,
            onConfirm = { personId, amount ->
                viewModel.recordPayment(personId, amount) {
                    showPaymentDialog = false
                    paymentTargetPerson = null
                }
            },
            onDismiss = {
                showPaymentDialog = false
                paymentTargetPerson = null
            },
        )
    }

    reversalTargetTx?.let { tx ->
        ReversalDialog(
            transaction = tx,
            isLoading = actionLoading,
            onConfirm = { reason ->
                viewModel.recordReversal(tx, reason) {
                    reversalTargetTx = null
                }
            },
            onDismiss = { reversalTargetTx = null },
        )
    }

    receiptModal?.let { modal ->
        ReceiptPreviewDialog(
            transaction = modal.transaction,
            isDuplicate = modal.isDuplicate,
            onPrintConfirmed = { viewModel.markReceiptPrinted(modal.transaction) },
            onDismiss = viewModel::dismissReceiptPreview,
        )
    }
}
