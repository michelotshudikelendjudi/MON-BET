package com.example.data

import android.os.Build
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class PasswordStrength {
    WEAK,
    MEDIUM,
    STRONG
}

object PinSecurityHelper {
    private const val PIN_ITERATIONS = 10_000
    private const val PASSWORD_ITERATIONS = 120_000
    private const val PASSWORD_KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val ALG_PBKDF2_SHA256 = "pbkdf2_sha256"
    private const val ALG_PBKDF2_SHA1 = "pbkdf2_sha1"

    fun hashPin(pin: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val digest = derivePinHash(pin, salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP) to
            Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return runCatching {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = derivePinHash(pin, salt)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    fun meetsPasswordPolicy(password: String): Boolean {
        if (password.length < 8) return false
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        return hasLetter && hasDigit
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.WEAK
        var score = 0
        if (password.length >= 8) score += 1
        if (password.length >= 12) score += 1
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score += 1
        if (password.any { it.isDigit() }) score += 1
        if (password.any { !it.isLetterOrDigit() }) score += 1

        return when {
            score >= 4 && password.length >= 8 -> PasswordStrength.STRONG
            score >= 2 && password.length >= 8 -> PasswordStrength.MEDIUM
            else -> PasswordStrength.WEAK
        }
    }

    /**
     * Hashes a user password with a unique 16-byte random salt using PBKDF2
     * (120,000 iterations). Encoded as "algorithm:iterations:saltB64:hashB64".
     * Wipes the input CharArray after derivation.
     */
    fun hashPassword(passwordChars: CharArray): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val alg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ALG_PBKDF2_SHA256 else ALG_PBKDF2_SHA1
        val derived = derivePasswordBytes(passwordChars, salt, alg, PASSWORD_ITERATIONS)
        Arrays.fill(passwordChars, '\u0000')
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$alg:$PASSWORD_ITERATIONS:$saltB64:$hashB64"
    }

    fun verifyPassword(passwordChars: CharArray, encodedCredential: String): Boolean {
        return try {
            val parts = encodedCredential.split(":")
            if (parts.size != 4) return false
            val alg = parts[0]
            val iterations = parts[1].toIntOrNull() ?: return false
            if (iterations < 10_000) return false
            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expected = Base64.decode(parts[3], Base64.NO_WRAP)
            val actual = derivePasswordBytes(passwordChars, salt, alg, iterations)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        } finally {
            Arrays.fill(passwordChars, '\u0000')
        }
    }

    fun maskPhoneNumber(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length <= 4) return "••••"
        return "••••" + digits.takeLast(4)
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        var state = md.digest(salt + pin.toByteArray(Charsets.UTF_8))
        repeat(PIN_ITERATIONS - 1) {
            md.reset()
            md.update(salt)
            state = md.digest(state)
        }
        return state
    }

    private fun derivePasswordBytes(
        passwordChars: CharArray,
        salt: ByteArray,
        alg: String,
        iterations: Int
    ): ByteArray {
        val jceAlg = if (alg == ALG_PBKDF2_SHA256) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        val spec = PBEKeySpec(passwordChars, salt, iterations, PASSWORD_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(jceAlg).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
