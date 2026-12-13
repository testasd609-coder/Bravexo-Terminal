package com.example.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic password hashing & input validation for Bravexo Terminal accounts.
 * Uses PBKDF2WithHmacSHA256 with a unique 16-byte random salt per account and
 * constant-time digest comparison.
 */
object BravexoAuthSecurity {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    private val USERNAME_REGEX = Regex("^[a-zA-Z0-9._-]{3,32}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,24}$")

    private val secureRandom = SecureRandom()

    data class PasswordHashResult(
        val hashBase64: String,
        val saltBase64: String
    )

    fun hashPassword(password: CharArray): PasswordHashResult {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = deriveKey(password, salt)
        return PasswordHashResult(
            hashBase64 = Base64.encodeToString(derived, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        )
    }

    fun verifyPassword(password: CharArray, expectedHashBase64: String, saltBase64: String): Boolean {
        if (expectedHashBase64.isBlank() || saltBase64.isBlank()) return false
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = deriveKey(password, salt)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun isValidUsername(raw: String): Boolean = USERNAME_REGEX.matches(raw.trim())

    fun isValidEmail(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.length in 5..120 && EMAIL_REGEX.matches(trimmed)
    }

    fun isValidPassword(raw: String): Boolean = raw.length in 8..128
}
