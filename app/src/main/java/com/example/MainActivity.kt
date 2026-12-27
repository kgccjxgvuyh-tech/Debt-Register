package com.example

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LedgerRepository
import com.example.model.LedgerNotification
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.model.UiState
import com.example.ui.LedgerViewModel
import com.example.ui.MainTab
import com.example.ui.components.AddDebtDialog
import com.example.ui.components.DeletePersonDialog
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.ReversalDialog
import com.example.ui.components.UserTopHeaderBar
import com.example.ui.screens.AccountManagementScreen
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.BackupTableScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PeopleDirectoryScreen
import com.example.ui.screens.PersonDetailScreen
import com.example.ui.screens.SettingsAndAccountsScreen
import com.example.ui.screens.notificationStyleFor
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DebtLedgerTheme
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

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
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedPersonId by viewModel.selectedPersonId.collectAsStateWithLifecycle()
    val showAccountManagement by viewModel.showAccountManagement.collectAsStateWithLifecycle()
    val showNotifications by viewModel.showNotifications.collectAsStateWithLifecycle()
    val showBackupTable by viewModel.showBackupTable.collectAsStateWithLifecycle()
    val backupSnapshot by viewModel.backupSnapshot.collectAsStateWithLifecycle()
    val incomingPopupNotification by viewModel.incomingPopupNotification.collectAsStateWithLifecycle()
    val soundAlertEvent by viewModel.soundAlertEvent.collectAsStateWithLifecycle()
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
    var deleteTargetPerson by remember { mutableStateOf<Person?>(null) }

    val allPeople = (peopleState as? UiState.Success)?.data ?: emptyList()
    val allTransactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val allNotifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val unreadNotificationsCount = remember(allNotifications, currentUser.id) {
        allNotifications.count { !it.isReadBy(currentUser.id) }
    }
    val selectedPerson = remember(allPeople, selectedPersonId) {
        selectedPersonId?.let { id -> allPeople.firstOrNull { it.id == id } }
    }

    LaunchedEffect(soundAlertEvent) {
        if (soundAlertEvent <= 0) return@LaunchedEffect
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            try {
                toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 180)
                delay(240)
            } finally {
                toneGen.release()
            }
        } catch (_: Throwable) {
            // Device may mute notification stream or restrict ToneGenerator
        }
    }

    LaunchedEffect(incomingPopupNotification?.id) {
        if (incomingPopupNotification != null) {
            delay(4500)
            viewModel.dismissIncomingPopup()
        }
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
                    val selected = selectedTab == tab &&
                        selectedPerson == null &&
                        !showNotifications &&
                        !(showBackupTable && currentUser.canManageAccounts()) &&
                        !(showAccountManagement && currentUser.canManageAccounts())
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
                if (showNotifications) {
                    NotificationsScreen(
                        currentUser = currentUser,
                        notificationsState = notificationsState,
                        onBack = viewModel::closeNotifications,
                        onNotificationClick = viewModel::onNotificationClick,
                        onMarkAllRead = viewModel::markAllNotificationsRead,
                    )
                } else if (showBackupTable && currentUser.canManageAccounts()) {
                    BackupTableScreen(
                        currentUser = currentUser,
                        snapshotState = backupSnapshot,
                        onRefreshFromCloud = viewModel::refreshBackupSnapshot,
                        onBack = viewModel::closeBackupTable,
                        onMessage = viewModel::showMessage,
                    )
                } else if (showAccountManagement && currentUser.canManageAccounts()) {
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
                        onDeletePersonClick = {
                            if (currentUser.canManageAccounts()) {
                                deleteTargetPerson = selectedPerson
                            }
                        },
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
                        unreadNotificationsCount = unreadNotificationsCount,
                        onNotificationsClick = viewModel::openNotifications,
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
                                onOpenBackupTable = viewModel::openBackupTable,
                            )

                            MainTab.SETTINGS -> SettingsAndAccountsScreen(
                                currentUser = currentUser,
                                people = allPeople,
                                transactions = allTransactions,
                                onOpenAccountManagement = viewModel::openAccountManagement,
                                onOpenBackupTable = viewModel::openBackupTable,
                                onLogout = viewModel::logout,
                                onBackupResult = viewModel::showMessage,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = incomingPopupNotification != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                incomingPopupNotification?.let { notif ->
                    InAppNotificationBanner(
                        notification = notif,
                        onClick = { viewModel.onNotificationClick(notif) },
                        onDismiss = viewModel::dismissIncomingPopup,
                    )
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

    deleteTargetPerson?.let { personToDelete ->
        DeletePersonDialog(
            person = personToDelete,
            isLoading = actionLoading,
            onConfirm = {
                viewModel.deletePerson(personToDelete.id) {
                    deleteTargetPerson = null
                }
            },
            onDismiss = { deleteTargetPerson = null },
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

@Composable
private fun InAppNotificationBanner(
    notification: LedgerNotification,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val style = notificationStyleFor(notification.resolvedType())
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfacePure),
        border = BorderStroke(1.5.dp, style.tint.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("in_app_notification_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(style.container),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = style.typeLabel,
                    tint = style.tint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "إشعار جديد • ${style.typeLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = style.tint,
                    maxLines = 1,
                )
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_notification_banner_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "إغلاق الإشعار",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
