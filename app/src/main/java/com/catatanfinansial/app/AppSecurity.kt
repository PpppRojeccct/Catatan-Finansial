package com.catatanfinansial.app

import android.content.Context
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object AppSecurity {

    private const val PREFS = "catatan_finansial_security"

    private const val PIN_SALT = "pin_salt"
    private const val PIN_HASH = "pin_hash"

    private const val RECOVERY_SALT = "recovery_salt"
    private const val RECOVERY_HASH = "recovery_hash"

    private const val FAILED_ATTEMPTS = "failed_attempts"
    private const val LOCK_UNTIL = "lock_until"

    private const val ITERATIONS = 210000
    private const val KEY_LENGTH = 256

    private const val MAX_ATTEMPTS = 5

    private val random = SecureRandom()

    sealed class VerificationResult {
        object Success : VerificationResult()
        object Invalid : VerificationResult()

        data class Locked(
            val remainingMillis: Long
        ) : VerificationResult()
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

    fun isPinRegistered(context: Context): Boolean {

        val prefs = preferences(context)

        return prefs.contains(PIN_HASH)
    }

    fun isRecoveryRegistered(context: Context): Boolean {

        val prefs = preferences(context)

        return prefs.contains(RECOVERY_HASH)
    }

    private fun generateSalt(): ByteArray {

        return ByteArray(16).also {
            random.nextBytes(it)
        }
    }

    private fun generateHash(
        value: String,
        salt: ByteArray
    ): ByteArray {

        val spec = PBEKeySpec(
            value.toCharArray(),
            salt,
            ITERATIONS,
            KEY_LENGTH
        )

        return try {

            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded

        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(
        data: ByteArray
    ): String {

        return Base64.encodeToString(
            data,
            Base64.NO_WRAP
        )
    }

    private fun decode(
        data: String
    ): ByteArray {

        return Base64.decode(
            data,
            Base64.NO_WRAP
        )
    }

    private fun constantTimeEquals(
        first: ByteArray,
        second: ByteArray
    ): Boolean {

        if (first.size != second.size) {
            return false
        }

        var difference = 0

        for (i in first.indices) {
            difference = difference or
                (first[i].toInt() xor second[i].toInt())
        }

        return difference == 0
    }

    private fun createRecoveryCode(): String {

        val bytes = ByteArray(20)

        random.nextBytes(bytes)

        return bytes.joinToString("") {
            "%02X".format(it)
        }
    }

    private fun normalizeRecoveryCode(
        code: String
    ): String {

        return code
            .replace("-", "")
            .replace(" ", "")
            .uppercase()
    }

    fun registerPin(
        context: Context,
        pin: String
    ): String? {

        if (!pin.matches(Regex("\\d{6}"))) {
            return null
        }

        val prefs = preferences(context)

        if (prefs.contains(PIN_HASH)) {
            return null
        }

        val pinSalt = generateSalt()
        val pinHash = generateHash(pin, pinSalt)

        val recoveryCode = createRecoveryCode()

        val recoverySalt = generateSalt()

        val recoveryHash = generateHash(
            recoveryCode,
            recoverySalt
        )

        val saved = prefs.edit()
            .putString(PIN_SALT, encode(pinSalt))
            .putString(PIN_HASH, encode(pinHash))
            .putString(RECOVERY_SALT, encode(recoverySalt))
            .putString(RECOVERY_HASH, encode(recoveryHash))
            .putInt(FAILED_ATTEMPTS, 0)
            .putLong(LOCK_UNTIL, 0L)
            .commit()

        return if (saved) recoveryCode else null
    }

    fun verifyPin(
        context: Context,
        pin: String
    ): VerificationResult {

        if (!pin.matches(Regex("\\d{6}"))) {
            return VerificationResult.Invalid
        }

        val prefs = preferences(context)

        val lockUntil = prefs.getLong(
            LOCK_UNTIL,
            0L
        )

        val currentTime = System.currentTimeMillis()

        if (currentTime < lockUntil) {

            return VerificationResult.Locked(
                lockUntil - currentTime
            )
        }

        val saltString = prefs.getString(
            PIN_SALT,
            null
        ) ?: return VerificationResult.Invalid

        val hashString = prefs.getString(
            PIN_HASH,
            null
        ) ?: return VerificationResult.Invalid

        val salt = decode(saltString)
        val savedHash = decode(hashString)

        val enteredHash = generateHash(
            pin,
            salt
        )

        return if (
            constantTimeEquals(
                enteredHash,
                savedHash
            )
        ) {

            prefs.edit()
                .putInt(FAILED_ATTEMPTS, 0)
                .putLong(LOCK_UNTIL, 0L)
                .apply()

            VerificationResult.Success

        } else {

            val attempts = prefs.getInt(
                FAILED_ATTEMPTS,
                0
            ) + 1

            val editor = prefs.edit()
                .putInt(FAILED_ATTEMPTS, attempts)

            if (attempts >= MAX_ATTEMPTS) {

                val lockMinutes = minOf(
                    24L,
                    1L shl minOf(attempts - MAX_ATTEMPTS, 10)
                )

                editor.putLong(
                    LOCK_UNTIL,
                    currentTime + lockMinutes * 60_000L
                )
            }

            editor.apply()

            val newLockUntil = prefs.getLong(
                LOCK_UNTIL,
                0L
            )

            if (currentTime < newLockUntil) {

                VerificationResult.Locked(
                    newLockUntil - currentTime
                )

            } else {

                VerificationResult.Invalid
            }
        }
    }

    fun resetPinWithRecovery(
        context: Context,
        recoveryCode: String,
        newPin: String
    ): String? {

        if (!newPin.matches(Regex("\\d{6}"))) {
            return null
        }

        val prefs = preferences(context)

        val saltString = prefs.getString(
            RECOVERY_SALT,
            null
        ) ?: return null

        val hashString = prefs.getString(
            RECOVERY_HASH,
            null
        ) ?: return null

        val salt = decode(saltString)
        val savedHash = decode(hashString)

        val normalizedCode = normalizeRecoveryCode(
            recoveryCode
        )

        if (!normalizedCode.matches(Regex("[0-9A-F]{40}"))) {
            return null
        }

        val enteredHash = generateHash(
            normalizedCode,
            salt
        )

        if (!constantTimeEquals(enteredHash, savedHash)) {
            return null
        }

        val newSalt = generateSalt()

        val newHash = generateHash(
            newPin,
            newSalt
        )

        val newRecoveryCode = createRecoveryCode()

        val newRecoverySalt = generateSalt()

        val newRecoveryHash = generateHash(
            newRecoveryCode,
            newRecoverySalt
        )

        val saved = prefs.edit()
            .putString(PIN_SALT, encode(newSalt))
            .putString(PIN_HASH, encode(newHash))
            .putString(RECOVERY_SALT, encode(newRecoverySalt))
            .putString(RECOVERY_HASH, encode(newRecoveryHash))
            .putInt(FAILED_ATTEMPTS, 0)
            .putLong(LOCK_UNTIL, 0L)
            .commit()

        return if (saved) newRecoveryCode else null
    }

    fun getRemainingLockTime(
        context: Context
    ): Long {

        val lockUntil = preferences(context)
            .getLong(LOCK_UNTIL, 0L)

        return maxOf(
            0L,
            lockUntil - System.currentTimeMillis()
        )
    }
}
