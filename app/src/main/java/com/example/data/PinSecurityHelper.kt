package com.example.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object PinSecurityHelper {
    private const val ITERATIONS = 10_000
    private const val SALT_BYTES = 16

    fun hashPin(pin: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val digest = deriveHash(pin, salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP) to
            Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return runCatching {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = deriveHash(pin, salt)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    private fun deriveHash(pin: String, salt: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        var state = md.digest(salt + pin.toByteArray(Charsets.UTF_8))
        repeat(ITERATIONS - 1) {
            md.reset()
            md.update(salt)
            state = md.digest(state)
        }
        return state
    }
}
