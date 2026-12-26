package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom

object PasscodeHasher {
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 10_000
    private val random = SecureRandom()

    fun generateSaltHex(): String {
        val bytes = ByteArray(SALT_BYTES)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPasscode(saltHex: String, passcode: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var current = "$saltHex:$passcode".toByteArray(Charsets.UTF_8)
        repeat(ITERATIONS) {
            digest.reset()
            current = digest.digest(current)
        }
        return current.joinToString("") { "%02x".format(it) }
    }

    fun verifyPasscode(saltHex: String, passcode: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.length != 64) return false
        val actual = hashPasscode(saltHex, passcode)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHashHex.lowercase().toByteArray(Charsets.UTF_8),
        )
    }
}
