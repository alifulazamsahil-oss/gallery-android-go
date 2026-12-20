package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Prototype local PIN security manager using salted SHA-256 hashing.
 * Production Android builds should wrap keys via Android Keystore / EncryptedSharedPreferences.
 */
class SecurityManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasPin(): Boolean {
        val hash = prefs.getString(KEY_PIN_HASH, null)
        val salt = prefs.getString(KEY_PIN_SALT, null)
        return !hash.isNullOrBlank() && !salt.isNullOrBlank()
    }

    fun isSetupSkipped(): Boolean = prefs.getBoolean(KEY_SETUP_SKIPPED, false)

    fun shouldShowFirstLaunchSetup(): Boolean = !hasPin() && !isSetupSkipped()

    fun markSetupSkipped() {
        prefs.edit().putBoolean(KEY_SETUP_SKIPPED, true).apply()
    }

    fun setPin(pin: String) {
        require(pin.length in 4..24) { "PIN or password must be 4 to 24 characters" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putBoolean(KEY_SETUP_SKIPPED, false)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val expectedHashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return runCatching {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(expectedHashB64, Base64.NO_WRAP)
            val actualHash = hashPin(pin, salt)
            MessageDigest.isEqual(actualHash, expectedHash)
        }.getOrDefault(false)
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_SETUP_SKIPPED, false)
            .apply()
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.toByteArray(Charsets.UTF_8))
        // Lightweight iterated stretch for prototype brute-force resistance
        var result = digest.digest()
        repeat(1024) {
            digest.reset()
            digest.update(result)
            digest.update(salt)
            result = digest.digest()
        }
        return result
    }

    private companion object {
        const val PREFS_NAME = "gallery_private_security"
        const val KEY_PIN_HASH = "pin_hash_sha256"
        const val KEY_PIN_SALT = "pin_salt"
        const val KEY_SETUP_SKIPPED = "setup_skipped"
    }
}
