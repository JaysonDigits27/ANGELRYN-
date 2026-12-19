package com.example.auth

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

const val MAX_FAILED_LOGIN_ATTEMPTS = 5
const val LOGIN_LOCKOUT_DURATION_MS = 30_000L
const val PBKDF2_ITERATIONS = 120_000
private const val SALT_BYTES = 16
private const val KEY_BITS = 256

data class SecretHash(
    val hashHex: String,
    val saltHex: String
)

enum class SecurityMethod(val label: String) {
    NONE("Not Set"),
    PIN("PIN"),
    PASSWORD("Password"),
    BOTH("PIN & Password");

    fun hasPin(): Boolean = this == PIN || this == BOTH
    fun hasPassword(): Boolean = this == PASSWORD || this == BOTH

    companion object {
        fun fromRaw(raw: String?): SecurityMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class PasswordStrengthLevel(val label: String, val score: Int) {
    EMPTY("Enter a password", 0),
    WEAK("Weak", 1),
    FAIR("Fair", 2),
    GOOD("Good", 3),
    STRONG("Strong", 4)
}

data class PasswordStrengthResult(
    val level: PasswordStrengthLevel,
    val isAcceptable: Boolean,
    val feedback: List<String>
)

data class FailureUpdate(
    val failedAttempts: Int,
    val lockoutUntilMs: Long,
    val lockedOutNow: Boolean,
    val remainingAttempts: Int
)

/**
 * Pure Kotlin/JCA cryptographic helpers for PIN and password hashing.
 * Uses PBKDF2WithHmacSHA256 with a random 128-bit salt and constant-time verification.
 * Pure hex encoding keeps it compatible with Android API 24+ and JVM unit tests.
 */
object SecurityCrypto {

    private val random = SecureRandom()

    fun generateSaltHex(): String {
        val bytes = ByteArray(SALT_BYTES)
        random.nextBytes(bytes)
        return bytesToHex(bytes)
    }

    fun hashSecret(secret: String, saltHex: String = generateSaltHex()): SecretHash {
        require(secret.isNotEmpty()) { "Secret cannot be empty." }
        val salt = hexToBytes(saltHex)
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretHash(
            hashHex = bytesToHex(derived),
            saltHex = saltHex
        )
    }

    fun verifySecret(candidate: String, storedHashHex: String, storedSaltHex: String): Boolean {
        if (candidate.isEmpty() || storedHashHex.isBlank() || storedSaltHex.isBlank()) return false
        return try {
            val expected = hexToBytes(storedHashHex)
            val actualHex = hashSecret(candidate, storedSaltHex).hashHex
            val actual = hexToBytes(actualHex)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun validatePin(pin: String): String? {
        if (pin.length !in 4..6) return "PIN must be 4 to 6 digits."
        if (!pin.all { it.isDigit() }) return "PIN must contain numbers only."
        val allSame = pin.all { it == pin[0] }
        if (allSame) return "Choose a stronger PIN (avoid repeating the same digit)."
        val sequential = "0123456789"
        val reverseSeq = "9876543210"
        if (sequential.contains(pin) || reverseSeq.contains(pin)) {
            return "Avoid simple sequential PINs like 1234 or 4321."
        }
        return null
    }

    fun evaluatePasswordStrength(password: String): PasswordStrengthResult {
        if (password.isEmpty()) {
            return PasswordStrengthResult(
                level = PasswordStrengthLevel.EMPTY,
                isAcceptable = false,
                feedback = listOf("Use at least 8 characters.")
            )
        }
        val missing = mutableListOf<String>()
        var points = 0
        if (password.length >= 8) points++ else missing.add("At least 8 characters")
        if (password.length >= 12) points++
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }
        if (hasUpper && hasLower) points++ else missing.add("Mix uppercase and lowercase letters")
        if (hasDigit) points++ else missing.add("Include at least one number")
        if (hasSymbol) points++ else missing.add("Add a symbol for extra strength")

        val level = when {
            password.length < 6 -> PasswordStrengthLevel.WEAK
            points <= 1 -> PasswordStrengthLevel.WEAK
            points == 2 -> PasswordStrengthLevel.FAIR
            points in 3..4 -> PasswordStrengthLevel.GOOD
            else -> PasswordStrengthLevel.STRONG
        }
        val acceptable = password.length >= 8 && (hasUpper || hasLower) && (hasDigit || hasSymbol)
        return PasswordStrengthResult(
            level = level,
            isAcceptable = acceptable,
            feedback = missing.take(3)
        )
    }

    fun computeFailureState(currentFailures: Int, nowMs: Long = System.currentTimeMillis()): FailureUpdate {
        val next = currentFailures + 1
        return if (next >= MAX_FAILED_LOGIN_ATTEMPTS) {
            FailureUpdate(
                failedAttempts = 0,
                lockoutUntilMs = nowMs + LOGIN_LOCKOUT_DURATION_MS,
                lockedOutNow = true,
                remainingAttempts = 0
            )
        } else {
            FailureUpdate(
                failedAttempts = next,
                lockoutUntilMs = 0L,
                lockedOutNow = false,
                remainingAttempts = (MAX_FAILED_LOGIN_ATTEMPTS - next).coerceAtLeast(0)
            )
        }
    }

    fun normalizeUsername(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_').take(30)

    fun validateUsername(raw: String): String? {
        val clean = normalizeUsername(raw)
        if (clean.length < 3) return "Username must be at least 3 characters."
        if (clean.length > 30) return "Username must be 30 characters or fewer."
        if (!clean.matches(Regex("^[a-z0-9_]+$"))) return "Use only letters, numbers, and underscores."
        return null
    }

    internal fun bytesToHex(bytes: ByteArray): String {
        val chars = CharArray(bytes.size * 2)
        val hex = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = hex[v ushr 4]
            chars[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(chars)
    }

    internal fun hexToBytes(hex: String): ByteArray {
        val len = hex.length
        require(len % 2 == 0) { "Invalid hex string length." }
        val out = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            val hi = Character.digit(hex[i], 16)
            val lo = Character.digit(hex[i + 1], 16)
            require(hi >= 0 && lo >= 0) { "Invalid hex character." }
            out[i / 2] = ((hi shl 4) or lo).toByte()
            i += 2
        }
        return out
    }
}
