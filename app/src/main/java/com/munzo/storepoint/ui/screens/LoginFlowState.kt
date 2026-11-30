package com.munzo.storepoint.ui.screens

import com.munzo.storepoint.data.User

/**
 * Stages of StorePoint's 2-Stage Staff Sign-In flow.
 */
enum class LoginStage {
    /** Stage 1: Manual username identification. */
    USERNAME,

    /** Stage 2: 4-digit PIN entry + "Try another way" (badge scan / fingerprint). */
    PIN
}

/**
 * Outcome of validating a staff username in Stage 1 before advancing to Stage 2.
 */
sealed class LoginAccountLookupResult {
    data object BlankUsername : LoginAccountLookupResult()
    data class NotFound(val enteredUsername: String) : LoginAccountLookupResult()
    data class PinResetRequired(val user: User) : LoginAccountLookupResult()
    data class Ready(
        val username: String,
        val role: String,
        val biometricEnrolled: Boolean
    ) : LoginAccountLookupResult()
}

/**
 * Pure-Kotlin helper that resolves a Stage 1 username against the store's staff roster.
 * Extracted so Stage 1 validation and canonical username resolution are unit-testable.
 */
object LoginStageResolver {
    fun resolve(rawUsername: String, users: List<User>): LoginAccountLookupResult {
        val trimmed = rawUsername.trim()
        if (trimmed.isEmpty()) return LoginAccountLookupResult.BlankUsername

        val match = users.firstOrNull { it.username.equals(trimmed, ignoreCase = true) }
            ?: return LoginAccountLookupResult.NotFound(trimmed)

        if (match.pinResetRequired) {
            return LoginAccountLookupResult.PinResetRequired(match)
        }

        return LoginAccountLookupResult.Ready(
            username = match.username,
            role = match.role,
            biometricEnrolled = match.biometricEnrolled
        )
    }
}
