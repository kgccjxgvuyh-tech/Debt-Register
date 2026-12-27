package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LedgerRepository
import com.example.model.LedgerNotification
import com.example.model.LedgerTransaction
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.model.StaffRoleType
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab {
    HOME,
    PEOPLE,
    AUDIT,
    SETTINGS,
}

enum class PeopleFilter {
    ALL,
    WITH_BALANCE,
    SETTLED,
}

data class ReceiptModalState(
    val transaction: LedgerTransaction,
    val isDuplicate: Boolean,
)

class LedgerViewModel(
    private val repository: LedgerRepository,
) : ViewModel() {

    private val _currentUser = MutableStateFlow<StaffAccount?>(null)
    val currentUser: StateFlow<StaffAccount?> = _currentUser.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _actionLoading = MutableStateFlow(false)
    val actionLoading: StateFlow<Boolean> = _actionLoading.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _receiptModal = MutableStateFlow<ReceiptModalState?>(null)
    val receiptModal: StateFlow<ReceiptModalState?> = _receiptModal.asStateFlow()

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _selectedPersonId = MutableStateFlow<String?>(null)
    val selectedPersonId: StateFlow<String?> = _selectedPersonId.asStateFlow()

    private val _showAccountManagement = MutableStateFlow(false)
    val showAccountManagement: StateFlow<Boolean> = _showAccountManagement.asStateFlow()

    private val _showNotifications = MutableStateFlow(false)
    val showNotifications: StateFlow<Boolean> = _showNotifications.asStateFlow()

    private val _showBackupTable = MutableStateFlow(false)
    val showBackupTable: StateFlow<Boolean> = _showBackupTable.asStateFlow()

    private val _backupSnapshot = MutableStateFlow<UiState<Pair<List<Person>, List<LedgerTransaction>>>>(UiState.Loading)
    val backupSnapshot: StateFlow<UiState<Pair<List<Person>, List<LedgerTransaction>>>> = _backupSnapshot.asStateFlow()

    private val _incomingPopupNotification = MutableStateFlow<LedgerNotification?>(null)
    val incomingPopupNotification: StateFlow<LedgerNotification?> = _incomingPopupNotification.asStateFlow()

    private val _soundAlertEvent = MutableStateFlow(0)
    val soundAlertEvent: StateFlow<Int> = _soundAlertEvent.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _peopleFilter = MutableStateFlow(PeopleFilter.ALL)
    val peopleFilter: StateFlow<PeopleFilter> = _peopleFilter.asStateFlow()

    private val _auditPersonFilterId = MutableStateFlow<String?>(null)
    val auditPersonFilterId: StateFlow<String?> = _auditPersonFilterId.asStateFlow()

    private val _auditFromMillis = MutableStateFlow<Long?>(null)
    val auditFromMillis: StateFlow<Long?> = _auditFromMillis.asStateFlow()

    private val _auditToMillis = MutableStateFlow<Long?>(null)
    val auditToMillis: StateFlow<Long?> = _auditToMillis.asStateFlow()

    val staffAccountsState: StateFlow<UiState<List<StaffAccount>>> =
        repository.observeStaffAccounts()
            .map<List<StaffAccount>, UiState<List<StaffAccount>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(firestoreError?.localizedMessage ?: error.localizedMessage ?: "تعذر الاتصال بالسحابة"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val peopleState: StateFlow<UiState<List<Person>>> =
        repository.observePeople()
            .map<List<Person>, UiState<List<Person>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(firestoreError?.localizedMessage ?: error.localizedMessage ?: "تعذر تحميل قائمة الأشخاص"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        repository.observeTransactions()
            .map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(firestoreError?.localizedMessage ?: error.localizedMessage ?: "تعذر تحميل السجل"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val notificationsState: StateFlow<UiState<List<LedgerNotification>>> =
        repository.observeNotifications()
            .map<List<LedgerNotification>, UiState<List<LedgerNotification>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(firestoreError?.localizedMessage ?: error.localizedMessage ?: "تعذر تحميل الإشعارات"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    // Keep current user synced if manager updates displayName/active state live
    val syncedCurrentUser: StateFlow<StaffAccount?> = combine(
        _currentUser,
        staffAccountsState,
    ) { loggedIn, staffState ->
        if (loggedIn == null) return@combine null
        if (staffState is UiState.Success) {
            val fresh = staffState.data.firstOrNull { it.id == loggedIn.id }
            if (fresh != null && !fresh.active) null else (fresh ?: loggedIn)
        } else {
            loggedIn
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null,
    )

    init {
        viewModelScope.launch {
            var activeUserId: String? = null
            var baselineLoaded = false
            val seenIds = HashSet<String>()

            combine(syncedCurrentUser, notificationsState) { user, state ->
                user to state
            }.collect { (user, state) ->
                if (user == null) {
                    activeUserId = null
                    baselineLoaded = false
                    seenIds.clear()
                    _incomingPopupNotification.value = null
                    return@collect
                }

                if (user.id != activeUserId) {
                    activeUserId = user.id
                    baselineLoaded = false
                    seenIds.clear()
                    _incomingPopupNotification.value = null
                }

                if (state is UiState.Success) {
                    val items = state.data
                    if (!baselineLoaded) {
                        seenIds.addAll(items.map { it.id })
                        baselineLoaded = true
                    } else {
                        val newlyArrived = items.filter { it.id !in seenIds }
                        if (newlyArrived.isNotEmpty()) {
                            seenIds.addAll(newlyArrived.map { it.id })
                            val unreadNew = newlyArrived.filter { !it.isReadBy(user.id) }
                            unreadNew.firstOrNull()?.let { latest ->
                                _incomingPopupNotification.value = latest
                                _soundAlertEvent.value += 1
                            }
                        }
                    }
                }
            }
        }
    }

    fun initializeAccounts(passcodes: Map<StaffRoleType, String>) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = repository.initializeStaffAccounts(passcodes)
            _authLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "تم تفعيل حسابات الإدارة الأربعة بنجاح، يمكنك تسجيل الدخول الآن"
            }.onFailure { err ->
                _authError.value = err.message ?: "تعذر تفعيل الحسابات"
            }
        }
    }

    fun login(username: String, passcode: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val result = repository.authenticate(username, passcode)
            _authLoading.value = false
            result.onSuccess { account ->
                _currentUser.value = account
                _selectedTab.value = MainTab.HOME
                _selectedPersonId.value = null
                _showAccountManagement.value = false
                _showNotifications.value = false
                _showBackupTable.value = false
            }.onFailure { err ->
                _authError.value = err.message ?: "فشل تسجيل الدخول"
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _selectedPersonId.value = null
        _showAccountManagement.value = false
        _showNotifications.value = false
        _showBackupTable.value = false
        _incomingPopupNotification.value = null
        _selectedTab.value = MainTab.HOME
        _authError.value = null
        _receiptModal.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showMessage(message: String) {
        _feedbackMessage.value = message
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        _selectedPersonId.value = null
        _showAccountManagement.value = false
        _showNotifications.value = false
        _showBackupTable.value = false
    }

    fun openPerson(personId: String) {
        _showAccountManagement.value = false
        _showNotifications.value = false
        _showBackupTable.value = false
        _selectedPersonId.value = personId
    }

    fun closePerson() {
        _selectedPersonId.value = null
    }

    fun openAccountManagement() {
        if (syncedCurrentUser.value?.canManageAccounts() == true) {
            _selectedPersonId.value = null
            _showNotifications.value = false
            _showBackupTable.value = false
            _showAccountManagement.value = true
        }
    }

    fun closeAccountManagement() {
        _showAccountManagement.value = false
    }

    fun openBackupTable() {
        if (syncedCurrentUser.value?.canManageAccounts() == true) {
            _selectedPersonId.value = null
            _showAccountManagement.value = false
            _showNotifications.value = false
            _showBackupTable.value = true
            refreshBackupSnapshot()
        }
    }

    fun closeBackupTable() {
        _showBackupTable.value = false
    }

    fun refreshBackupSnapshot() {
        if (syncedCurrentUser.value?.canManageAccounts() != true) return
        viewModelScope.launch {
            _backupSnapshot.value = UiState.Loading
            val res = repository.fetchLatestLedgerSnapshot()
            res.onSuccess { pair ->
                _backupSnapshot.value = UiState.Success(pair)
            }.onFailure { err ->
                _backupSnapshot.value = UiState.Error(err.localizedMessage ?: "تعذر جلب البيانات من السحابة")
            }
        }
    }

    fun openNotifications() {
        _showAccountManagement.value = false
        _showBackupTable.value = false
        _selectedPersonId.value = null
        _showNotifications.value = true
    }

    fun closeNotifications() {
        _showNotifications.value = false
    }

    fun dismissIncomingPopup() {
        _incomingPopupNotification.value = null
    }

    fun onNotificationClick(notification: LedgerNotification) {
        val user = syncedCurrentUser.value ?: return
        _incomingPopupNotification.value = null
        _showNotifications.value = false
        if (!notification.isReadBy(user.id)) {
            viewModelScope.launch {
                repository.markNotificationRead(notification.id, user.id)
            }
        }
        val personExists = (peopleState.value as? UiState.Success)?.data
            ?.any { it.id == notification.personId } == true
        if (notification.personId.isNotBlank() && personExists) {
            openPerson(notification.personId)
        }
    }

    fun markAllNotificationsRead() {
        val user = syncedCurrentUser.value ?: return
        val items = (notificationsState.value as? UiState.Success)?.data ?: return
        val unreadIds = items.filter { !it.isReadBy(user.id) }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(unreadIds, user.id)
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setPeopleFilter(filter: PeopleFilter) {
        _peopleFilter.value = filter
    }

    fun setAuditPersonFilter(personId: String?) {
        _auditPersonFilterId.value = personId
    }

    fun setAuditDateRange(fromMillis: Long?, toMillis: Long?) {
        _auditFromMillis.value = fromMillis
        _auditToMillis.value = toMillis
    }

    fun addDebt(personName: String, amount: Long, onDone: () -> Unit) {
        val operator = syncedCurrentUser.value ?: return
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.addDebt(personName, amount, operator)
            _actionLoading.value = false
            res.onSuccess { tx ->
                onDone()
                _receiptModal.value = ReceiptModalState(tx, isDuplicate = false)
                _feedbackMessage.value = "تم تسجيل الدين وحفظه في السجل السحابي"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر حفظ الدين"
            }
        }
    }

    fun recordPayment(personId: String, amount: Long, onDone: () -> Unit) {
        val operator = syncedCurrentUser.value ?: return
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.recordPayment(personId, amount, operator)
            _actionLoading.value = false
            res.onSuccess { tx ->
                onDone()
                _receiptModal.value = ReceiptModalState(tx, isDuplicate = false)
                _feedbackMessage.value = "تم تسجيل التسديد بنجاح"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر تسجيل التسديد"
            }
        }
    }

    fun recordReversal(originalTx: LedgerTransaction, reason: String, onDone: () -> Unit) {
        val operator = syncedCurrentUser.value ?: return
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.recordReversal(originalTx, reason, operator)
            _actionLoading.value = false
            res.onSuccess { tx ->
                onDone()
                _receiptModal.value = ReceiptModalState(tx, isDuplicate = false)
                _feedbackMessage.value = "تم تسجيل العملية العكسية في سجل التدقيق"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر تنفيذ العملية العكسية"
            }
        }
    }

    fun openReceiptPreview(tx: LedgerTransaction) {
        _receiptModal.value = ReceiptModalState(
            transaction = tx,
            isDuplicate = tx.printCount >= 1L,
        )
    }

    fun dismissReceiptPreview() {
        _receiptModal.value = null
    }

    fun markReceiptPrinted(tx: LedgerTransaction) {
        val operator = syncedCurrentUser.value ?: return
        viewModelScope.launch {
            repository.markReceiptPrinted(tx.id, operator.id)
            _receiptModal.value?.let { current ->
                if (current.transaction.id == tx.id) {
                    _receiptModal.value = current.copy(
                        transaction = current.transaction.copy(printCount = current.transaction.printCount + 1L),
                        isDuplicate = true,
                    )
                }
            }
        }
    }

    fun updateStaffAccount(
        targetAccount: StaffAccount,
        newUsername: String?,
        newPasscode: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val operator = syncedCurrentUser.value ?: return
        if (!operator.canManageAccounts()) {
            onError("ليست لديك صلاحية إدارة الحسابات")
            return
        }
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.updateStaffAccount(
                operator = operator,
                targetAccount = targetAccount,
                newUsername = newUsername,
                newPasscode = newPasscode,
            )
            _actionLoading.value = false
            res.onSuccess {
                onSuccess()
                _feedbackMessage.value = "تم الحفظ بنجاح"
            }.onFailure { err ->
                val msg = err.message ?: "تعذر حفظ التعديلات"
                onError(msg)
                _feedbackMessage.value = msg
            }
        }
    }

    fun deletePerson(
        personId: String,
        onDone: () -> Unit,
    ) {
        val operator = syncedCurrentUser.value ?: return
        if (!operator.canManageAccounts()) {
            _feedbackMessage.value = "خاصية حذف الشخص متاحة للمدراء فقط"
            return
        }
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.deletePerson(personId, operator)
            _actionLoading.value = false
            res.onSuccess {
                // Keep backup snapshot immediately in sync if loaded earlier
                val currentSnap = _backupSnapshot.value
                if (currentSnap is UiState.Success) {
                    _backupSnapshot.value = UiState.Success(
                        currentSnap.data.first.filterNot { it.id == personId } to
                            currentSnap.data.second.filterNot { it.personId == personId }
                    )
                }
                _selectedPersonId.value = null
                _showAccountManagement.value = false
                _showNotifications.value = false
                _showBackupTable.value = false
                _selectedTab.value = MainTab.HOME
                onDone()
                _feedbackMessage.value = "تم حذف الشخص بنجاح"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر حذف الشخص"
            }
        }
    }
}
