package com.example

import com.example.data.LedgerRepository.NotificationMessageBuilder
import com.example.model.LedgerNotification
import com.example.model.NotificationType
import com.example.model.StaffAccount
import com.example.model.StaffRoleType
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationMessageBuilderTest {

    private val manager = StaffAccount(
        id = "general_manager",
        username = "غسان",
        displayName = "غسان",
        roleLabel = "المدير العام",
        roleType = StaffRoleType.GENERAL_MANAGER.name,
    )

    private val staff = StaffAccount(
        id = "admin_first",
        username = "أحمد",
        displayName = "أحمد",
        roleLabel = "إداري أول",
        roleType = StaffRoleType.ADMIN_FIRST.name,
    )

    @Test
    fun `forNewPerson formats clear Arabic notification with recorder name and role`() {
        val msg = NotificationMessageBuilder.forNewPerson("علي حسن", staff)
        assertEquals(
            "تمت إضافة شخص جديد: علي حسن، سجّله أحمد (إداري أول).",
            msg
        )
    }

    @Test
    fun `forDebt formats amount and remaining balance in dinars`() {
        val msg = NotificationMessageBuilder.forDebt("حسين كريم", 500_000L, 800_000L, manager)
        assertEquals(
            "تمت إضافة دين جديد على حسين كريم بمبلغ 500,000 دينار، والباقي عليه 800,000 دينار، سجّله غسان (المدير العام).",
            msg
        )
    }

    @Test
    fun `forPayment formats partial and full zero settlement properly`() {
        val partial = NotificationMessageBuilder.forPayment("حسين كريم", 200_000L, 600_000L, staff)
        assertEquals(
            "تم تسديد مبلغ 200,000 دينار من حسين كريم، والباقي عليه 600,000 دينار، سجّله أحمد (إداري أول).",
            partial
        )

        val full = NotificationMessageBuilder.forPayment("حسين كريم", 600_000L, 0L, manager)
        assertEquals(
            "تم سداد دين حسين كريم بالكامل، والباقي عليه صفر، سجّله غسان (المدير العام).",
            full
        )
    }

    @Test
    fun `forReversalDelete describes operation type, amount, remaining and operator`() {
        val debtDel = NotificationMessageBuilder.forReversalDelete(
            originalType = TransactionType.DEBT,
            personName = "محمود كاظم",
            amount = 250_000L,
            remainingAfter = 0L,
            operator = manager,
        )
        assertEquals(
            "تم حذف عملية دين على محمود كاظم بمبلغ 250,000 دينار، والباقي عليه صفر، حذفها غسان (المدير العام).",
            debtDel
        )
    }

    @Test
    fun `per-user read tracking only marks specified accountId as read`() {
        val notif = LedgerNotification(
            id = "nt_1",
            type = NotificationType.DEBT.name,
            readByAccountIds = listOf("general_manager"),
        )
        assertTrue(notif.isReadBy("general_manager"))
        assertFalse(notif.isReadBy("executive_manager"))
        assertFalse(notif.isReadBy("admin_first"))
        assertFalse(notif.isReadBy("admin_second"))
    }

    @Test
    fun `forPersonDeleted formats exact Arabic deletion notice with remaining balance and manager role`() {
        val withDebt = NotificationMessageBuilder.forPersonDeleted(
            personName = "سالم جاسم",
            remainingAmount = 750_000L,
            operator = manager,
        )
        assertEquals(
            "تم حذف الشخص سالم جاسم من سجل الديون، وكان الباقي عليه 750,000 دينار، حذفه غسان (المدير العام).",
            withDebt
        )

        val settled = NotificationMessageBuilder.forPersonDeleted(
            personName = "سالم جاسم",
            remainingAmount = 0L,
            operator = manager,
        )
        assertEquals(
            "تم حذف الشخص سالم جاسم من سجل الديون، وكان الباقي عليه 0 دينار، حذفه غسان (المدير العام).",
            settled
        )
    }
}
