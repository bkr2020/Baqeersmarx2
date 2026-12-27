package com.example.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores per-user salted PBKDF2-SHA256 hashes of the App Password and 4-digit Transaction PIN.
 * Plaintext secrets are never persisted or logged.
 */
class SecurityLockStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val random = SecureRandom()

    fun hasAppPassword(uid: String): Boolean =
        !prefs.getString(keyPwdHash(uid), null).isNullOrBlank()

    fun hasTransactionPin(uid: String): Boolean =
        !prefs.getString(keyPinHash(uid), null).isNullOrBlank()

    fun isSetupComplete(uid: String): Boolean =
        hasAppPassword(uid) && hasTransactionPin(uid)

    fun saveAppPassword(uid: String, password: String) {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val hash = pbkdf2(password, salt)
        prefs.edit()
            .putString(keyPwdSalt(uid), encode(salt))
            .putString(keyPwdHash(uid), encode(hash))
            .putInt(keyPwdFails(uid), 0)
            .putLong(keyPwdLockUntil(uid), 0L)
            .apply()
    }

    fun saveTransactionPin(uid: String, pin: String) {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val hash = pbkdf2(pin, salt)
        prefs.edit()
            .putString(keyPinSalt(uid), encode(salt))
            .putString(keyPinHash(uid), encode(hash))
            .putInt(keyPinFails(uid), 0)
            .putLong(keyPinLockUntil(uid), 0L)
            .apply()
    }

    fun remainingLockoutSeconds(uid: String, isPin: Boolean): Long {
        val until = prefs.getLong(if (isPin) keyPinLockUntil(uid) else keyPwdLockUntil(uid), 0L)
        val diffMs = until - System.currentTimeMillis()
        return if (diffMs > 0L) (diffMs + 999L) / 1000L else 0L
    }

    fun verifyAppPassword(uid: String, candidate: String): Boolean {
        if (remainingLockoutSeconds(uid, isPin = false) > 0L) return false
        val saltB64 = prefs.getString(keyPwdSalt(uid), null) ?: return false
        val hashB64 = prefs.getString(keyPwdHash(uid), null) ?: return false
        val match = verifyHash(candidate, saltB64, hashB64)
        recordAttempt(uid, isPin = false, success = match)
        return match
    }

    fun verifyTransactionPin(uid: String, candidate: String): Boolean {
        if (remainingLockoutSeconds(uid, isPin = true) > 0L) return false
        val saltB64 = prefs.getString(keyPinSalt(uid), null) ?: return false
        val hashB64 = prefs.getString(keyPinHash(uid), null) ?: return false
        val match = verifyHash(candidate, saltB64, hashB64)
        recordAttempt(uid, isPin = true, success = match)
        return match
    }

    fun clearForUser(uid: String) {
        prefs.edit()
            .remove(keyPwdSalt(uid))
            .remove(keyPwdHash(uid))
            .remove(keyPwdFails(uid))
            .remove(keyPwdLockUntil(uid))
            .remove(keyPinSalt(uid))
            .remove(keyPinHash(uid))
            .remove(keyPinFails(uid))
            .remove(keyPinLockUntil(uid))
            .apply()
    }

    private fun recordAttempt(uid: String, isPin: Boolean, success: Boolean) {
        val failsKey = if (isPin) keyPinFails(uid) else keyPwdFails(uid)
        val lockKey = if (isPin) keyPinLockUntil(uid) else keyPwdLockUntil(uid)
        if (success) {
            prefs.edit().putInt(failsKey, 0).putLong(lockKey, 0L).apply()
        } else {
            val fails = prefs.getInt(failsKey, 0) + 1
            val editor = prefs.edit().putInt(failsKey, fails)
            if (fails >= MAX_FAILED_ATTEMPTS) {
                editor.putLong(lockKey, System.currentTimeMillis() + LOCKOUT_MS)
                editor.putInt(failsKey, 0)
            }
            editor.apply()
        }
    }

    private fun verifyHash(secret: String, saltB64: String, expectedHashB64: String): Boolean {
        return try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashB64, Base64.NO_WRAP)
            val actual = pbkdf2(secret, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun pbkdf2(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun keyPwdSalt(uid: String) = "pwd_salt_$uid"
    private fun keyPwdHash(uid: String) = "pwd_hash_$uid"
    private fun keyPwdFails(uid: String) = "pwd_fails_$uid"
    private fun keyPwdLockUntil(uid: String) = "pwd_lock_$uid"

    private fun keyPinSalt(uid: String) = "pin_salt_$uid"
    private fun keyPinHash(uid: String) = "pin_hash_$uid"
    private fun keyPinFails(uid: String) = "pin_fails_$uid"
    private fun keyPinLockUntil(uid: String) = "pin_lock_$uid"

    companion object {
        private const val PREFS_NAME = "baqeer_security_locks"
        private const val SALT_BYTES = 16
        private const val ITERATIONS = 120_000
        private const val KEY_BITS = 256
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_MS = 30_000L
    }
}
