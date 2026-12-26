package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StaffRoleType(
    val docId: String,
    val defaultDisplayName: String,
    val defaultUsername: String,
    val defaultRoleLabel: String,
    val canManageAccounts: Boolean,
    val canReverseTransactions: Boolean,
    val isNameFixed: Boolean,
) {
    GENERAL_MANAGER(
        docId = "general_manager",
        defaultDisplayName = "غسان",
        defaultUsername = "غسان",
        defaultRoleLabel = "المدير العام",
        canManageAccounts = true,
        canReverseTransactions = true,
        isNameFixed = true,
    ),
    EXECUTIVE_MANAGER(
        docId = "executive_manager",
        defaultDisplayName = "عبدالله",
        defaultUsername = "عبدالله",
        defaultRoleLabel = "المدير التنفيذي",
        canManageAccounts = true,
        canReverseTransactions = true,
        isNameFixed = true,
    ),
    ADMIN_FIRST(
        docId = "admin_first",
        defaultDisplayName = "إداري أول",
        defaultUsername = "إداري أول",
        defaultRoleLabel = "إداري أول",
        canManageAccounts = false,
        canReverseTransactions = false,
        isNameFixed = false,
    ),
    ADMIN_SECOND(
        docId = "admin_second",
        defaultDisplayName = "إداري ثانٍ",
        defaultUsername = "إداري ثانٍ",
        defaultRoleLabel = "إداري ثانٍ",
        canManageAccounts = false,
        canReverseTransactions = false,
        isNameFixed = false,
    );

    companion object {
        fun fromRaw(raw: String): StaffRoleType =
            entries.firstOrNull { it.name == raw } ?: ADMIN_FIRST
    }
}

@Keep
@IgnoreExtraProperties
data class StaffAccount(
    @DocumentId val id: String = "",
    val username: String = "",
    val displayName: String = "",
    val roleLabel: String = "",
    val roleType: String = StaffRoleType.ADMIN_FIRST.name,
    val passcodeSalt: String = "",
    val passcodeHash: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedRole(): StaffRoleType = StaffRoleType.fromRaw(roleType)
    fun canManageAccounts(): Boolean = resolvedRole().canManageAccounts
    fun canReverseTransactions(): Boolean = resolvedRole().canReverseTransactions
    fun isNameFixed(): Boolean = resolvedRole().isNameFixed
}

@Keep
@IgnoreExtraProperties
data class Person(
    @DocumentId val id: String = "",
    val name: String = "",
    val normalizedName: String = "",
    val totalDebt: Long = 0L,
    val totalPaid: Long = 0L,
    val remaining: Long = 0L,
    @ServerTimestamp val lastActivityAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val createdByAccountId: String = "",
    val createdByName: String = "",
    val createdByRole: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class TransactionType(val arabicLabel: String) {
    DEBT("دين"),
    PAYMENT("تسديد"),
    REVERSAL_DEBT("تصحيح عكسي (خصم دين)"),
    REVERSAL_PAYMENT("تصحيح عكسي (إلغاء تسديد)");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: DEBT
    }
}

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val receiptNumber: Long = 0L,
    val personId: String = "",
    val personName: String = "",
    val type: String = TransactionType.DEBT.name,
    val amount: Long = 0L,
    val balanceAfter: Long = 0L,
    val totalDebtAfter: Long = 0L,
    val totalPaidAfter: Long = 0L,
    val recordedByAccountId: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    val reversedTxId: String? = null,
    val reversalReason: String? = null,
    val printCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val lastPrintedAt: Timestamp? = null,
) {
    fun resolvedType(): TransactionType = TransactionType.fromRaw(type)
}

enum class NotificationType {
    DEBT,
    PAYMENT,
    NEW_PERSON,
    DELETE,
    EDIT;

    companion object {
        fun fromRaw(raw: String): NotificationType =
            entries.firstOrNull { it.name == raw } ?: DEBT
    }
}

@Keep
@IgnoreExtraProperties
data class LedgerNotification(
    @DocumentId val id: String = "",
    val type: String = NotificationType.DEBT.name,
    val message: String = "",
    val personId: String = "",
    val personName: String = "",
    val amount: Long = 0L,
    val remainingAfter: Long = 0L,
    val recordedByAccountId: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    val readByAccountIds: List<String> = emptyList(),
    val sortSeq: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun resolvedType(): NotificationType = NotificationType.fromRaw(type)
    fun isReadBy(accountId: String): Boolean = accountId in readByAccountIds
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
