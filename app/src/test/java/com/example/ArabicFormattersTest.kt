package com.example

import com.example.util.ArabicFormatters
import com.example.util.PasscodeHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicFormattersTest {

    @Test
    fun `arabic tafqeet formats millions and thousands accurately`() {
        assertEquals(
            "مليون دينار عراقي فقط لا غير",
            ArabicFormatters.arabicNumberToWordsIqd(1_000_000L)
        )
        assertEquals(
            "ثلاثة ملايين دينار عراقي فقط لا غير",
            ArabicFormatters.arabicNumberToWordsIqd(3_000_000L)
        )
        assertEquals(
            "مليون ومئتان وخمسون ألف دينار عراقي فقط لا غير",
            ArabicFormatters.arabicNumberToWordsIqd(1_250_000L)
        )
        assertEquals(
            "سبعمئة وخمسون ألف دينار عراقي فقط لا غير",
            ArabicFormatters.arabicNumberToWordsIqd(750_000L)
        )
        assertEquals(
            "ألفان دينار عراقي فقط لا غير",
            ArabicFormatters.arabicNumberToWordsIqd(2_000L)
        )
    }

    @Test
    fun `arabic name normalization collapses alef hamza variants`() {
        assertEquals(
            ArabicFormatters.normalizeArabicName("أحمد   محمد"),
            ArabicFormatters.normalizeArabicName("احمد محمد")
        )
    }

    @Test
    fun `passcode hashing verifies matching passcodes and rejects mismatches`() {
        val salt = PasscodeHasher.generateSaltHex()
        val hash = PasscodeHasher.hashPasscode(salt, "123456")
        assertTrue(PasscodeHasher.verifyPasscode(salt, "123456", hash))
        assertFalse(PasscodeHasher.verifyPasscode(salt, "654321", hash))
    }
}
