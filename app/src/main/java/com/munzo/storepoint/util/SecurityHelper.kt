package com.munzo.storepoint.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityHelper {

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES_LENGTH = 16

    /** Canonical PIN length for all credentials. Always 4. */
    const val PIN_LENGTH = 4

    data class VerificationResult(
        val isMatch: Boolean,
        val needsUpgrade: Boolean
    )

    /**
     * Validates whether a candidate PIN conforms to the strict 4-digit numeric standard.
     */
    fun isValidPin(pin: String): Boolean {
        return pin.length == PIN_LENGTH && pin.all { it.isDigit() }
    }

    /**
     * Strict 4-digit validation. Kept as an alias so existing call sites that used
     * the lenient gate keep compiling while behaving strictly.
     */
    fun isValidPinLenient(pin: String): Boolean {
        return isValidPin(pin)
    }

    /**
     * Rejects trivially guessable PINs.
     *
     * A 4-digit PIN has a 10,000-combination keyspace, so sequential, repeated,
     * and keyboard-walk patterns are refused outright at creation time.
     * Existing stored credentials are never re-validated against this policy —
     * only newly chosen PINs are.
     */
    fun isWeakPin(pin: String): Boolean {
        if (!isValidPin(pin)) return true
        if (pin.toSet().size == 1) return true // 0000, 1111, ...
        if (isAscendingRun(pin) || isDescendingRun(pin)) return true // 0123, 1234, 4321
        if (pin == "1212" || pin == "2121") return true // alternating
        if (pin == "1000" || pin == "0001" || pin == "1010") return true // trivial variation
        if (pin == "2580" || pin == "0852") return true // center column walk
        return false
    }

    /** Human-readable guidance shown beneath the PIN entry on the reset/setup screens. */
    fun pinPolicyHint(): String =
        "Must be exactly $PIN_LENGTH digits. Avoid repeats (0000), runs (1234), " +
            "and patterns (2580, 1212)."

    private fun isAscendingRun(pin: String): Boolean =
        pin.zipWithNext().all { (a, b) -> b - a == 1 }

    private fun isDescendingRun(pin: String): Boolean =
        pin.zipWithNext().all { (a, b) -> a - b == 1 }

    /**
     * Generates a salted PBKDF2-HMAC-SHA256 hash for a 4-digit numeric PIN.
     */
    fun hashPin(pin: String): String = hashPassword(pin)

    /**
     * Verifies candidate PIN against stored PBKDF2 hash or legacy hash.
     */
    fun verifyPin(pin: String, storedHash: String): VerificationResult = verifyPassword(pin, storedHash)

    /**
     * Strict 4-digit verification. Kept as an alias so existing call sites keep
     * compiling while behaving strictly — only exactly 4 digits verify.
     */
    fun verifyPinLenient(pin: String, storedHash: String): VerificationResult {
        if (!isValidPin(pin)) return VerificationResult(isMatch = false, needsUpgrade = false)
        return verifyPin(pin, storedHash)
    }

    /**
     * Generates a salted PBKDF2-HMAC-SHA256 hash using a cryptographically secure random salt.
     * Format: pbkdf2$120000$<saltHex>$<hashHex>
     */
    fun hashPassword(password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES_LENGTH)
        random.nextBytes(salt)

        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val skf = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val hash = skf.generateSecret(spec).encoded

        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val hashHex = hash.joinToString("") { "%02x".format(it) }

        return "pbkdf2$${ITERATIONS}$${saltHex}$${hashHex}"
    }

    /**
     * Verifies a candidate plaintext password against a stored hash.
     * Supports:
     * 1) Modern salted PBKDF2 format ("pbkdf2$...")
     * 2) Legacy SHA-256 (64-char hex)
     * 3) Legacy plaintext
     *
     * Returns true if valid, along with needsUpgrade = true if the hash should be migrated to modern PBKDF2.
     */
    fun verifyPassword(password: String, storedHash: String): VerificationResult {
        if (storedHash.isBlank()) return VerificationResult(isMatch = false, needsUpgrade = false)

        if (storedHash.startsWith("pbkdf2$")) {
            val parts = storedHash.split("$")
            if (parts.size == 4) {
                try {
                    val iterations = parts[1].toIntOrNull()
                        ?: return VerificationResult(isMatch = false, needsUpgrade = false)
                    if (iterations !in 10_000..500_000) {
                        return VerificationResult(isMatch = false, needsUpgrade = false)
                    }
                    val saltHex = parts[2]
                    val expectedHashHex = parts[3]

                    val salt = hexToByteArray(saltHex)
                        ?: return VerificationResult(isMatch = false, needsUpgrade = false)
                    if (salt.isEmpty() || expectedHashHex.length != (KEY_LENGTH_BITS / 4)) {
                        return VerificationResult(isMatch = false, needsUpgrade = false)
                    }
                    val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
                    val skf = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
                    val computedHash = skf.generateSecret(spec).encoded
                    val computedHashHex = computedHash.joinToString("") { "%02x".format(it) }

                    val isMatch = MessageDigest.isEqual(
                        computedHashHex.toByteArray(Charsets.UTF_8),
                        expectedHashHex.lowercase().toByteArray(Charsets.UTF_8)
                    )
                    val needsUpgrade = isMatch && (iterations < ITERATIONS)
                    return VerificationResult(isMatch = isMatch, needsUpgrade = needsUpgrade)
                } catch (e: Exception) {
                    return VerificationResult(isMatch = false, needsUpgrade = false)
                }
            }
            return VerificationResult(isMatch = false, needsUpgrade = false)
        }

        // Legacy SHA-256 check (64 hex characters)
        if (storedHash.length == 64 && storedHash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            val sha256Candidate = MessageDigest.getInstance("SHA-256")
                .digest(password.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            val isShaMatch = MessageDigest.isEqual(
                sha256Candidate.lowercase().toByteArray(Charsets.UTF_8),
                storedHash.lowercase().toByteArray(Charsets.UTF_8)
            )
            if (isShaMatch) {
                return VerificationResult(isMatch = true, needsUpgrade = true)
            }
        }

        // Legacy plaintext fallback check
        if (MessageDigest.isEqual(password.toByteArray(Charsets.UTF_8), storedHash.toByteArray(Charsets.UTF_8))) {
            return VerificationResult(isMatch = true, needsUpgrade = true)
        }

        return VerificationResult(isMatch = false, needsUpgrade = false)
    }

    private fun hexToByteArray(hex: String): ByteArray? {
        val len = hex.length
        if (len == 0 || len % 2 != 0) return null
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            val hi = Character.digit(hex[i], 16)
            val lo = Character.digit(hex[i + 1], 16)
            if (hi == -1 || lo == -1) return null
            data[i / 2] = ((hi shl 4) + lo).toByte()
            i += 2
        }
        return data
    }
}
