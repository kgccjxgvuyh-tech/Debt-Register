package com.example.data

import android.content.Context
import com.example.R
import com.example.model.LedgerNotification
import com.example.model.LedgerTransaction
import com.example.model.NotificationType
import com.example.model.Person
import com.example.model.StaffAccount
import com.example.model.StaffRoleType
import com.example.model.TransactionType
import com.example.util.ArabicFormatters
import com.example.util.PasscodeHasher
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LedgerRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val staffCollection = db.collection("staff_accounts")
    private val peopleCollection = db.collection("people")
    private val transactionsCollection = db.collection("transactions")
    private val notificationsCollection = db.collection("notifications")
    private val counterDoc = db.collection("counters").document("receipt_seq")

    fun observeStaffAccounts(): Flow<List<StaffAccount>> =
        staffCollection.snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StaffAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { account ->
                    StaffRoleType.entries.indexOf(account.resolvedRole())
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "staff_accounts")
                throw error
            }

    fun observePeople(): Flow<List<Person>> =
        peopleCollection
            .orderBy("lastActivityAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Person::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "people")
                throw error
            }

    fun observeTransactions(): Flow<List<LedgerTransaction>> =
        transactionsCollection
            .orderBy("receiptNumber", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LedgerTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "transactions")
                throw error
            }

    fun observeNotifications(): Flow<List<LedgerNotification>> =
        notificationsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LedgerNotification::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareByDescending<LedgerNotification> { it.createdAt?.seconds ?: 0L }
                        .thenByDescending { it.createdAt?.nanoseconds ?: 0 }
                        .thenByDescending { it.sortSeq }
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "notifications")
                throw error
            }

    /**
     * One-time initialization of the 4 fixed operator accounts using user-chosen passcodes.
     */
    suspend fun initializeStaffAccounts(passcodesByRole: Map<StaffRoleType, String>): Result<Unit> =
        try {
            val existing = staffCollection.get().await()
            if (!existing.isEmpty) {
                return Result.failure(IllegalStateException("تم تفعيل الحسابات مسبقاً"))
            }
            val batch = db.batch()
            for (role in StaffRoleType.entries) {
                val rawPasscode = passcodesByRole[role]?.trim().orEmpty()
                require(rawPasscode.length >= 4) {
                    "يجب أن يكون رمز ${role.defaultRoleLabel} 4 أحرف أو أرقام على الأقل"
                }
                val salt = PasscodeHasher.generateSaltHex()
                val hash = PasscodeHasher.hashPasscode(salt, rawPasscode)
                val payload = mapOf(
                    "username" to role.defaultUsername,
                    "displayName" to role.defaultDisplayName,
                    "roleLabel" to role.defaultRoleLabel,
                    "roleType" to role.name,
                    "passcodeSalt" to salt,
                    "passcodeHash" to hash,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(staffCollection.document(role.docId), payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "staff_accounts")
            Result.failure(e)
        }

    suspend fun authenticate(usernameInput: String, passcodeInput: String): Result<StaffAccount> =
        try {
            val cleanedUser = usernameInput.trim()
            val cleanedPass = passcodeInput.trim()
            require(cleanedUser.isNotBlank() && cleanedPass.isNotBlank()) {
                "يرجى إدخال اسم المستخدم والرمز"
            }

            val snapshot = staffCollection.get().await()
            val accounts = snapshot.toObjects(
                StaffAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            if (accounts.isEmpty()) {
                return Result.failure(IllegalStateException("الحسابات غير مفعلة بعد"))
            }

            val normalizedInput = ArabicFormatters.normalizeArabicName(cleanedUser)
            val matched = accounts.firstOrNull { account ->
                ArabicFormatters.normalizeArabicName(account.username) == normalizedInput ||
                    ArabicFormatters.normalizeArabicName(account.displayName) == normalizedInput
            } ?: return Result.failure(IllegalArgumentException("اسم المستخدم أو الرمز غير صحيح"))

            if (!matched.active) {
                return Result.failure(IllegalStateException("هذا الحساب معطّل من قبل الإدارة"))
            }

            val ok = PasscodeHasher.verifyPasscode(
                saltHex = matched.passcodeSalt,
                passcode = cleanedPass,
                expectedHashHex = matched.passcodeHash
            )
            if (!ok) {
                return Result.failure(IllegalArgumentException("اسم المستخدم أو الرمز غير صحيح"))
            }
            Result.success(matched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "staff_accounts")
            Result.failure(e)
        }

    suspend fun updateStaffAccount(
        operator: StaffAccount,
        targetAccount: StaffAccount,
        newUsername: String?,
        newPasscode: String?,
    ): Result<Unit> =
        try {
            check(operator.canManageAccounts()) { "ليست لديك صلاحية إدارة الحسابات" }

            val latestAccounts = staffCollection.get().await().toObjects(
                StaffAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val freshTarget = latestAccounts.firstOrNull { it.id == targetAccount.id } ?: targetAccount

            val validated = AccountUpdateValidator.validate(
                targetAccount = freshTarget,
                allAccounts = latestAccounts,
                requestedUsername = newUsername,
                requestedPasscode = newPasscode,
            ).getOrThrow()

            val updates = mutableMapOf<String, Any>(
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!freshTarget.isNameFixed() && validated.effectiveUsername != null) {
                updates["username"] = validated.effectiveUsername
                updates["displayName"] = validated.effectiveUsername
            }
            if (validated.newPasscode != null) {
                val newSalt = PasscodeHasher.generateSaltHex()
                val newHash = PasscodeHasher.hashPasscode(newSalt, validated.newPasscode)
                updates["passcodeSalt"] = newSalt
                updates["passcodeHash"] = newHash
            }

            staffCollection.document(freshTarget.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "staff_accounts/${targetAccount.id}", operator.id)
            Result.failure(e)
        }

    object AccountUpdateValidator {
        data class ValidatedAccountUpdate(
            val effectiveUsername: String?,
            val newPasscode: String?,
        )

        fun validate(
            targetAccount: StaffAccount,
            allAccounts: List<StaffAccount>,
            requestedUsername: String?,
            requestedPasscode: String?,
        ): Result<ValidatedAccountUpdate> {
            val passTrimmed = requestedPasscode?.trim().orEmpty()
            if (passTrimmed.isNotEmpty() && passTrimmed.length < 4) {
                return Result.failure(IllegalArgumentException("رمز الدخول الجديد يجب أن لا يقل عن 4 خانات"))
            }

            if (targetAccount.isNameFixed()) {
                val rawReqName = requestedUsername?.trim()?.replace(Regex("\\s+"), " ")
                if (!rawReqName.isNullOrEmpty() &&
                    ArabicFormatters.normalizeArabicName(rawReqName) !=
                    ArabicFormatters.normalizeArabicName(targetAccount.username)
                ) {
                    return Result.failure(
                        IllegalArgumentException("أسماء غسان وعبدالله ثابتة ولا يمكن تغييرها")
                    )
                }
                if (passTrimmed.isEmpty()) {
                    return Result.failure(
                        IllegalArgumentException("يرجى إدخال رمز دخول جديد للحفظ")
                    )
                }
                return Result.success(
                    ValidatedAccountUpdate(
                        effectiveUsername = null,
                        newPasscode = passTrimmed,
                    )
                )
            }

            val cleanedName = (requestedUsername ?: targetAccount.username)
                .trim()
                .replace(Regex("\\s+"), " ")
            if (cleanedName.length !in 2..60) {
                return Result.failure(
                    IllegalArgumentException("اسم المستخدم يجب أن يكون بين 2 و 60 حرفاً")
                )
            }

            val normalizedCandidate = ArabicFormatters.normalizeArabicName(cleanedName)
            val duplicate = allAccounts.firstOrNull { other ->
                other.id != targetAccount.id &&
                    (ArabicFormatters.normalizeArabicName(other.username) == normalizedCandidate ||
                        ArabicFormatters.normalizeArabicName(other.displayName) == normalizedCandidate)
            }
            if (duplicate != null) {
                return Result.failure(
                    IllegalArgumentException(
                        "اسم المستخدم «$cleanedName» مستخدم بالفعل لحساب آخر، يرجى اختيار اسم مختلف"
                    )
                )
            }

            val nameChanged = cleanedName != targetAccount.username.trim() ||
                cleanedName != targetAccount.displayName.trim()
            if (!nameChanged && passTrimmed.isEmpty()) {
                return Result.failure(
                    IllegalArgumentException("يرجى تعديل اسم المستخدم أو إدخال رمز دخول جديد للحفظ")
                )
            }

            return Result.success(
                ValidatedAccountUpdate(
                    effectiveUsername = if (nameChanged) cleanedName else null,
                    newPasscode = passTrimmed.ifEmpty { null },
                )
            )
        }
    }

    suspend fun addDebt(
        personName: String,
        amount: Long,
        operator: StaffAccount,
    ): Result<LedgerTransaction> =
        try {
            val cleanedName = personName.trim().replace(Regex("\\s+"), " ")
            require(cleanedName.length in 1..100) { "يرجى إدخال اسم الشخص بشكل صحيح" }
            require(amount > 0L) { "يجب أن يكون مبلغ الدين أكبر من صفر" }

            val normalized = ArabicFormatters.normalizeArabicName(cleanedName)
            // Check if a person with this normalized name already exists
            val existingMatch = peopleCollection
                .whereEqualTo("normalizedName", normalized)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()

            val personDocRef = if (existingMatch != null) {
                existingMatch.reference
            } else {
                val safePersonId = "p_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                peopleCollection.document(safePersonId)
            }
            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val txDocRef = transactionsCollection.document(txId)

            val createdTx = db.runTransaction { transaction ->
                val counterSnap = transaction.get(counterDoc)
                val receiptNum = (counterSnap.getLong("nextNumber") ?: 1L).coerceAtLeast(1L)

                val personSnap = transaction.get(personDocRef)
                val currentDebt = personSnap.getLong("totalDebt") ?: 0L
                val currentPaid = personSnap.getLong("totalPaid") ?: 0L
                val resolvedPersonName = personSnap.getString("name") ?: cleanedName

                val newTotalDebt = currentDebt + amount
                val newRemaining = newTotalDebt - currentPaid

                if (!counterSnap.exists()) {
                    transaction.set(
                        counterDoc,
                        mapOf(
                            "nextNumber" to receiptNum + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    transaction.update(
                        counterDoc,
                        mapOf(
                            "nextNumber" to receiptNum + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                if (!personSnap.exists()) {
                    transaction.set(
                        personDocRef,
                        mapOf(
                            "name" to resolvedPersonName,
                            "normalizedName" to normalized,
                            "totalDebt" to newTotalDebt,
                            "totalPaid" to currentPaid,
                            "remaining" to newRemaining,
                            "lastActivityAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "createdByAccountId" to operator.id,
                            "createdByName" to operator.displayName,
                            "createdByRole" to operator.roleLabel,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    transaction.update(
                        personDocRef,
                        mapOf(
                            "totalDebt" to newTotalDebt,
                            "totalPaid" to currentPaid,
                            "remaining" to newRemaining,
                            "lastActivityAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                val txPayload = mapOf(
                    "receiptNumber" to receiptNum,
                    "personId" to personDocRef.id,
                    "personName" to resolvedPersonName,
                    "type" to TransactionType.DEBT.name,
                    "amount" to amount,
                    "balanceAfter" to newRemaining,
                    "totalDebtAfter" to newTotalDebt,
                    "totalPaidAfter" to currentPaid,
                    "recordedByAccountId" to operator.id,
                    "recordedByName" to operator.displayName,
                    "recordedByRole" to operator.roleLabel,
                    "printCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                transaction.set(txDocRef, txPayload)

                if (!personSnap.exists()) {
                    val newPersonNotifRef = notificationsCollection.document(
                        "nt_${UUID.randomUUID().toString().replace("-", "").take(18)}"
                    )
                    transaction.set(
                        newPersonNotifRef,
                        mapOf(
                            "type" to NotificationType.NEW_PERSON.name,
                            "message" to NotificationMessageBuilder.forNewPerson(resolvedPersonName, operator),
                            "personId" to personDocRef.id,
                            "personName" to resolvedPersonName,
                            "amount" to 0L,
                            "remainingAfter" to newRemaining,
                            "recordedByAccountId" to operator.id,
                            "recordedByName" to operator.displayName,
                            "recordedByRole" to operator.roleLabel,
                            "readByAccountIds" to emptyList<String>(),
                            "sortSeq" to (receiptNum * 2L),
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                val debtNotifRef = notificationsCollection.document(
                    "nt_${UUID.randomUUID().toString().replace("-", "").take(18)}"
                )
                transaction.set(
                    debtNotifRef,
                    mapOf(
                        "type" to NotificationType.DEBT.name,
                        "message" to NotificationMessageBuilder.forDebt(resolvedPersonName, amount, newRemaining, operator),
                        "personId" to personDocRef.id,
                        "personName" to resolvedPersonName,
                        "amount" to amount,
                        "remainingAfter" to newRemaining,
                        "recordedByAccountId" to operator.id,
                        "recordedByName" to operator.displayName,
                        "recordedByRole" to operator.roleLabel,
                        "readByAccountIds" to emptyList<String>(),
                        "sortSeq" to (receiptNum * 2L + 1L),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                LedgerTransaction(
                    id = txId,
                    receiptNumber = receiptNum,
                    personId = personDocRef.id,
                    personName = resolvedPersonName,
                    type = TransactionType.DEBT.name,
                    amount = amount,
                    balanceAfter = newRemaining,
                    totalDebtAfter = newTotalDebt,
                    totalPaidAfter = currentPaid,
                    recordedByAccountId = operator.id,
                    recordedByName = operator.displayName,
                    recordedByRole = operator.roleLabel,
                    printCount = 0L,
                    createdAt = Timestamp.now(),
                )
            }.await()

            Result.success(createdTx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions", operator.id)
            Result.failure(e)
        }

    suspend fun recordPayment(
        personId: String,
        amount: Long,
        operator: StaffAccount,
    ): Result<LedgerTransaction> =
        try {
            require(personId.isNotBlank()) { "يرجى اختيار الشخص أولاً" }
            require(amount > 0L) { "يجب أن يكون مبلغ التسديد أكبر من صفر" }

            val personDocRef = peopleCollection.document(personId)
            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val txDocRef = transactionsCollection.document(txId)

            val createdTx = db.runTransaction { transaction ->
                val counterSnap = transaction.get(counterDoc)
                val receiptNum = (counterSnap.getLong("nextNumber") ?: 1L).coerceAtLeast(1L)

                val personSnap = transaction.get(personDocRef)
                if (!personSnap.exists()) {
                    throw IllegalStateException("الشخص غير موجود في السجل")
                }

                val personName = personSnap.getString("name") ?: ""
                val currentDebt = personSnap.getLong("totalDebt") ?: 0L
                val currentPaid = personSnap.getLong("totalPaid") ?: 0L
                val remaining = currentDebt - currentPaid

                if (remaining <= 0L) {
                    throw IllegalArgumentException("هذا الشخص مسدّد بالكامل ولا يوجد عليه باقٍ")
                }
                if (amount > remaining) {
                    throw IllegalArgumentException(
                        "لا يسمح أن يتجاوز مبلغ التسديد المتبقي (${ArabicFormatters.formatIqd(remaining)})"
                    )
                }

                val newTotalPaid = currentPaid + amount
                val newRemaining = currentDebt - newTotalPaid

                if (!counterSnap.exists()) {
                    transaction.set(
                        counterDoc,
                        mapOf(
                            "nextNumber" to receiptNum + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    transaction.update(
                        counterDoc,
                        mapOf(
                            "nextNumber" to receiptNum + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                transaction.update(
                    personDocRef,
                    mapOf(
                        "totalDebt" to currentDebt,
                        "totalPaid" to newTotalPaid,
                        "remaining" to newRemaining,
                        "lastActivityAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                val txPayload = mapOf(
                    "receiptNumber" to receiptNum,
                    "personId" to personId,
                    "personName" to personName,
                    "type" to TransactionType.PAYMENT.name,
                    "amount" to amount,
                    "balanceAfter" to newRemaining,
                    "totalDebtAfter" to currentDebt,
                    "totalPaidAfter" to newTotalPaid,
                    "recordedByAccountId" to operator.id,
                    "recordedByName" to operator.displayName,
                    "recordedByRole" to operator.roleLabel,
                    "printCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                transaction.set(txDocRef, txPayload)

                val payNotifRef = notificationsCollection.document(
                    "nt_${UUID.randomUUID().toString().replace("-", "").take(18)}"
                )
                transaction.set(
                    payNotifRef,
                    mapOf(
                        "type" to NotificationType.PAYMENT.name,
                        "message" to NotificationMessageBuilder.forPayment(personName, amount, newRemaining, operator),
                        "personId" to personId,
                        "personName" to personName,
                        "amount" to amount,
                        "remainingAfter" to newRemaining,
                        "recordedByAccountId" to operator.id,
                        "recordedByName" to operator.displayName,
                        "recordedByRole" to operator.roleLabel,
                        "readByAccountIds" to emptyList<String>(),
                        "sortSeq" to (receiptNum * 2L + 1L),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                LedgerTransaction(
                    id = txId,
                    receiptNumber = receiptNum,
                    personId = personId,
                    personName = personName,
                    type = TransactionType.PAYMENT.name,
                    amount = amount,
                    balanceAfter = newRemaining,
                    totalDebtAfter = currentDebt,
                    totalPaidAfter = newTotalPaid,
                    recordedByAccountId = operator.id,
                    recordedByName = operator.displayName,
                    recordedByRole = operator.roleLabel,
                    printCount = 0L,
                    createdAt = Timestamp.now(),
                )
            }.await()

            Result.success(createdTx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions", operator.id)
            Result.failure(e)
        }

    /**
     * Audit-safe correction: creates a brand-new reversal transaction without deleting or altering the original entry.
     */
    suspend fun recordReversal(
        originalTx: LedgerTransaction,
        reason: String,
        operator: StaffAccount,
    ): Result<LedgerTransaction> =
        try {
            check(operator.canReverseTransactions()) { "عملية التصحيح العكسي متاحة للإدارة العليا فقط" }
            val cleanedReason = reason.trim()
            require(cleanedReason.length in 3..200) { "يرجى كتابة سبب التصحيح (3 إلى 200 حرف)" }
            val origType = originalTx.resolvedType()
            require(origType == TransactionType.DEBT || origType == TransactionType.PAYMENT) {
                "لا يمكن عكس عملية تصحيح سابقة"
            }

            // Prevent double-reversing the same transaction
            val existingReversals = transactionsCollection
                .whereEqualTo("reversedTxId", originalTx.id)
                .limit(1)
                .get()
                .await()
            if (!existingReversals.isEmpty) {
                return Result.failure(IllegalStateException("تم تنفيذ تصحيح عكسي لهذه العملية مسبقاً"))
            }

            val personDocRef = peopleCollection.document(originalTx.personId)
            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val txDocRef = transactionsCollection.document(txId)

            val createdTx = db.runTransaction { transaction ->
                val counterSnap = transaction.get(counterDoc)
                val receiptNum = (counterSnap.getLong("nextNumber") ?: 1L).coerceAtLeast(1L)

                val personSnap = transaction.get(personDocRef)
                if (!personSnap.exists()) {
                    throw IllegalStateException("الشخص غير موجود")
                }

                val currentDebt = personSnap.getLong("totalDebt") ?: 0L
                val currentPaid = personSnap.getLong("totalPaid") ?: 0L

                val reversalType: TransactionType
                val newDebt: Long
                val newPaid: Long

                if (origType == TransactionType.DEBT) {
                    reversalType = TransactionType.REVERSAL_DEBT
                    newDebt = currentDebt - originalTx.amount
                    newPaid = currentPaid
                    if (newDebt < newPaid) {
                        throw IllegalStateException(
                            "لا يمكن عكس هذا الدين لأن مجموع التسديدات (${ArabicFormatters.formatIqd(newPaid)}) سيتجاوز الدين المتبقي"
                        )
                    }
                } else {
                    reversalType = TransactionType.REVERSAL_PAYMENT
                    newDebt = currentDebt
                    newPaid = (currentPaid - originalTx.amount).coerceAtLeast(0L)
                }

                val newRemaining = newDebt - newPaid

                if (!counterSnap.exists()) {
                    transaction.set(
                        counterDoc,
                        mapOf(
                            "nextNumber" to receiptNum + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    transaction.update(
                        counterDoc,
                        mapOf(
                            "nextNumber" to receiptNum + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                transaction.update(
                    personDocRef,
                    mapOf(
                        "totalDebt" to newDebt,
                        "totalPaid" to newPaid,
                        "remaining" to newRemaining,
                        "lastActivityAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                val txPayload = mapOf(
                    "receiptNumber" to receiptNum,
                    "personId" to originalTx.personId,
                    "personName" to originalTx.personName,
                    "type" to reversalType.name,
                    "amount" to originalTx.amount,
                    "balanceAfter" to newRemaining,
                    "totalDebtAfter" to newDebt,
                    "totalPaidAfter" to newPaid,
                    "recordedByAccountId" to operator.id,
                    "recordedByName" to operator.displayName,
                    "recordedByRole" to operator.roleLabel,
                    "reversedTxId" to originalTx.id,
                    "reversalReason" to cleanedReason,
                    "printCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>

                transaction.set(txDocRef, txPayload)

                val deleteNotifRef = notificationsCollection.document(
                    "nt_${UUID.randomUUID().toString().replace("-", "").take(18)}"
                )
                transaction.set(
                    deleteNotifRef,
                    mapOf(
                        "type" to NotificationType.DELETE.name,
                        "message" to NotificationMessageBuilder.forReversalDelete(
                            originalType = origType,
                            personName = originalTx.personName,
                            amount = originalTx.amount,
                            remainingAfter = newRemaining,
                            operator = operator,
                        ),
                        "personId" to originalTx.personId,
                        "personName" to originalTx.personName,
                        "amount" to originalTx.amount,
                        "remainingAfter" to newRemaining,
                        "recordedByAccountId" to operator.id,
                        "recordedByName" to operator.displayName,
                        "recordedByRole" to operator.roleLabel,
                        "readByAccountIds" to emptyList<String>(),
                        "sortSeq" to (receiptNum * 2L + 1L),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                LedgerTransaction(
                    id = txId,
                    receiptNumber = receiptNum,
                    personId = originalTx.personId,
                    personName = originalTx.personName,
                    type = reversalType.name,
                    amount = originalTx.amount,
                    balanceAfter = newRemaining,
                    totalDebtAfter = newDebt,
                    totalPaidAfter = newPaid,
                    recordedByAccountId = operator.id,
                    recordedByName = operator.displayName,
                    recordedByRole = operator.roleLabel,
                    reversedTxId = originalTx.id,
                    reversalReason = cleanedReason,
                    printCount = 0L,
                    createdAt = Timestamp.now(),
                )
            }.await()

            Result.success(createdTx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions", operator.id)
            Result.failure(e)
        }

    suspend fun markNotificationRead(notificationId: String, accountId: String): Result<Unit> =
        try {
            require(notificationId.isNotBlank() && accountId.isNotBlank())
            notificationsCollection.document(notificationId)
                .update("readByAccountIds", FieldValue.arrayUnion(accountId))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId", accountId)
            Result.failure(e)
        }

    suspend fun markAllNotificationsRead(notificationIds: List<String>, accountId: String): Result<Unit> =
        try {
            require(accountId.isNotBlank())
            notificationIds.distinct().filter { it.isNotBlank() }.chunked(450).forEach { chunk ->
                val batch = db.batch()
                for (id in chunk) {
                    batch.update(
                        notificationsCollection.document(id),
                        "readByAccountIds",
                        FieldValue.arrayUnion(accountId),
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications", accountId)
            Result.failure(e)
        }

    object NotificationMessageBuilder {
        private fun recorderTag(operator: StaffAccount): String =
            "${operator.displayName} (${operator.roleLabel})"

        private fun amountDinars(amount: Long): String =
            "${ArabicFormatters.formatPlainNumber(amount)} دينار"

        private fun remainingDinars(remaining: Long): String =
            if (remaining <= 0L) "صفر" else "${ArabicFormatters.formatPlainNumber(remaining)} دينار"

        fun forNewPerson(personName: String, operator: StaffAccount): String =
            "تمت إضافة شخص جديد: $personName، سجّله ${recorderTag(operator)}."

        fun forDebt(
            personName: String,
            amount: Long,
            remainingAfter: Long,
            operator: StaffAccount,
        ): String =
            "تمت إضافة دين جديد على $personName بمبلغ ${amountDinars(amount)}، والباقي عليه ${remainingDinars(remainingAfter)}، سجّله ${recorderTag(operator)}."

        fun forPayment(
            personName: String,
            amount: Long,
            remainingAfter: Long,
            operator: StaffAccount,
        ): String = if (remainingAfter <= 0L) {
            "تم سداد دين $personName بالكامل، والباقي عليه صفر، سجّله ${recorderTag(operator)}."
        } else {
            "تم تسديد مبلغ ${amountDinars(amount)} من $personName، والباقي عليه ${remainingDinars(remainingAfter)}، سجّله ${recorderTag(operator)}."
        }

        fun forReversalDelete(
            originalType: TransactionType,
            personName: String,
            amount: Long,
            remainingAfter: Long,
            operator: StaffAccount,
        ): String {
            val opKind = if (originalType == TransactionType.DEBT) "دين" else "تسديد"
            return "تم حذف عملية $opKind على $personName بمبلغ ${amountDinars(amount)}، والباقي عليه ${remainingDinars(remainingAfter)}، حذفها ${recorderTag(operator)}."
        }

        fun forPersonDeleted(
            personName: String,
            remainingAmount: Long,
            operator: StaffAccount,
        ): String {
            val remText = amountDinars(remainingAmount.coerceAtLeast(0L))
            return "تم حذف الشخص $personName من سجل الديون، وكان الباقي عليه $remText، حذفه ${recorderTag(operator)}."
        }
    }

    suspend fun markReceiptPrinted(txId: String, operatorId: String): Result<Unit> =
        try {
            require(txId.isNotBlank()) { "معرف الوصل مطلوب" }
            val docRef = transactionsCollection.document(txId)
            docRef.update(
                mapOf(
                    "printCount" to FieldValue.increment(1L),
                    "lastPrintedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "transactions/$txId", operatorId)
            Result.failure(e)
        }

    suspend fun fetchLatestLedgerSnapshot(): Result<Pair<List<Person>, List<LedgerTransaction>>> =
        try {
            val peopleSnap = try {
                peopleCollection.orderBy("lastActivityAt", Query.Direction.DESCENDING)
                    .get(Source.SERVER).await()
            } catch (_: Exception) {
                peopleCollection.orderBy("lastActivityAt", Query.Direction.DESCENDING)
                    .get().await()
            }
            val txSnap = try {
                transactionsCollection.orderBy("receiptNumber", Query.Direction.ASCENDING)
                    .get(Source.SERVER).await()
            } catch (_: Exception) {
                transactionsCollection.orderBy("receiptNumber", Query.Direction.ASCENDING)
                    .get().await()
            }
            val peopleList = peopleSnap.toObjects(
                Person::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val txList = txSnap.toObjects(
                LedgerTransaction::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedWith(
                compareBy<LedgerTransaction> { it.createdAt?.toDate()?.time ?: 0L }
                    .thenBy { it.receiptNumber }
            )
            Result.success(peopleList to txList)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "transactions")
            Result.failure(e)
        }

    suspend fun deletePerson(
        personId: String,
        operator: StaffAccount,
    ): Result<Unit> =
        try {
            check(operator.canManageAccounts()) { "خاصية حذف الشخص متاحة للمدراء فقط" }
            require(personId.isNotBlank()) { "معرف الشخص مطلوب" }

            val personDocRef = peopleCollection.document(personId)
            val personSnap = personDocRef.get().await()
            if (!personSnap.exists()) {
                return Result.failure(IllegalStateException("الشخص غير موجود في السجل"))
            }

            val personName = personSnap.getString("name").orEmpty().ifBlank { "—" }
            val totalDebt = personSnap.getLong("totalDebt") ?: 0L
            val totalPaid = personSnap.getLong("totalPaid") ?: 0L
            val remaining = (personSnap.getLong("remaining") ?: (totalDebt - totalPaid)).coerceAtLeast(0L)

            val txQuerySnap = transactionsCollection
                .whereEqualTo("personId", personId)
                .get()
                .await()
            val txRefs = txQuerySnap.documents.map { it.reference }

            val notifRef = notificationsCollection.document(
                "nt_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            )
            val notifPayload = mapOf(
                "type" to NotificationType.DELETE.name,
                "message" to NotificationMessageBuilder.forPersonDeleted(
                    personName = personName,
                    remainingAmount = remaining,
                    operator = operator,
                ),
                "personId" to personId,
                "personName" to personName,
                "amount" to totalDebt.coerceAtLeast(0L),
                "remainingAfter" to remaining,
                "recordedByAccountId" to operator.id,
                "recordedByName" to operator.displayName,
                "recordedByRole" to operator.roleLabel,
                "readByAccountIds" to emptyList<String>(),
                "sortSeq" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
            )

            // First batch deletes person doc + notification + up to 498 transactions
            // so Firestore rules !existsAfter(/people/{personId}) holds for every batch.
            val firstBatch = db.batch()
            val firstChunk = txRefs.take(498)
            firstChunk.forEach { firstBatch.delete(it) }
            firstBatch.delete(personDocRef)
            firstBatch.set(notifRef, notifPayload)
            firstBatch.commit().await()

            if (txRefs.size > 498) {
                txRefs.drop(498).chunked(500).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it) }
                    batch.commit().await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "people/$personId", operator.id)
            Result.failure(e)
        }
}
