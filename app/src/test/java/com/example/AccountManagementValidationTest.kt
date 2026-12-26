package com.example

import com.example.data.LedgerRepository
import com.example.model.StaffAccount
import com.example.model.StaffRoleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountManagementValidationTest {

    private val allAccounts = listOf(
        StaffAccount(
            id = "general_manager",
            username = "غسان",
            displayName = "غسان",
            roleLabel = "المدير العام",
            roleType = StaffRoleType.GENERAL_MANAGER.name,
        ),
        StaffAccount(
            id = "executive_manager",
            username = "عبدالله",
            displayName = "عبدالله",
            roleLabel = "المدير التنفيذي",
            roleType = StaffRoleType.EXECUTIVE_MANAGER.name,
        ),
        StaffAccount(
            id = "admin_first",
            username = "إداري أول",
            displayName = "إداري أول",
            roleLabel = "إداري أول",
            roleType = StaffRoleType.ADMIN_FIRST.name,
        ),
        StaffAccount(
            id = "admin_second",
            username = "إداري ثانٍ",
            displayName = "إداري ثانٍ",
            roleLabel = "إداري ثانٍ",
            roleType = StaffRoleType.ADMIN_SECOND.name,
        ),
    )

    @Test
    fun `managers cannot change names but can change passcodes`() {
        val ghassan = allAccounts[0]
        val renameAttempt = LedgerRepository.AccountUpdateValidator.validate(
            targetAccount = ghassan,
            allAccounts = allAccounts,
            requestedUsername = "اسم جديد",
            requestedPasscode = "9999",
        )
        assertTrue(renameAttempt.isFailure)

        val emptyPassAttempt = LedgerRepository.AccountUpdateValidator.validate(
            targetAccount = ghassan,
            allAccounts = allAccounts,
            requestedUsername = null,
            requestedPasscode = "",
        )
        assertTrue(emptyPassAttempt.isFailure)

        val validPassUpdate = LedgerRepository.AccountUpdateValidator.validate(
            targetAccount = ghassan,
            allAccounts = allAccounts,
            requestedUsername = null,
            requestedPasscode = "8877",
        )
        assertTrue(validPassUpdate.isSuccess)
        assertNull(validPassUpdate.getOrThrow().effectiveUsername)
        assertEquals("8877", validPassUpdate.getOrThrow().newPasscode)
    }

    @Test
    fun `admins can change usernames and passcodes when unique`() {
        val admin1 = allAccounts[2]
        val res = LedgerRepository.AccountUpdateValidator.validate(
            targetAccount = admin1,
            allAccounts = allAccounts,
            requestedUsername = "علي حسين",
            requestedPasscode = "5544",
        )
        assertTrue(res.isSuccess)
        assertEquals("علي حسين", res.getOrThrow().effectiveUsername)
        assertEquals("5544", res.getOrThrow().newPasscode)
    }

    @Test
    fun `duplicate normalized username across accounts is rejected`() {
        val admin1 = allAccounts[2]
        val dupWithManager = LedgerRepository.AccountUpdateValidator.validate(
            targetAccount = admin1,
            allAccounts = allAccounts,
            requestedUsername = "غسان",
            requestedPasscode = null,
        )
        assertTrue(dupWithManager.isFailure)
        assertTrue(dupWithManager.exceptionOrNull()?.message?.contains("مستخدم بالفعل") == true)

        val dupWithOtherAdmin = LedgerRepository.AccountUpdateValidator.validate(
            targetAccount = admin1,
            allAccounts = allAccounts,
            requestedUsername = "اداري ثانٍ",
            requestedPasscode = null,
        )
        assertTrue(dupWithOtherAdmin.isFailure)
    }
}
