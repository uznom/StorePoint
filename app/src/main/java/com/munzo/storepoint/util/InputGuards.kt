package com.munzo.storepoint.util

import android.os.SystemClock

/**
 * Prevents accidental duplicate barcode scans from rapid hardware HID bursts or continuous
 * CameraX ML Kit frames.
 *
 * Suppresses repeated scans of the **same** normalized barcode within [cooldownMs] while
 * allowing **distinct** barcodes to scan immediately with zero latency.
 */
class BarcodeScanCooldownGuard(
    val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val clock: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var lastNormalizedBarcode: String? = null
    private var lastAcceptedAtMs: Long = Long.MIN_VALUE

    @Synchronized
    fun shouldProcess(rawBarcode: String): Boolean {
        val normalized = rawBarcode.trim().lowercase()
        if (normalized.isEmpty()) return false
        val now = clock()
        val elapsed = if (lastAcceptedAtMs == Long.MIN_VALUE) Long.MAX_VALUE else now - lastAcceptedAtMs
        if (normalized == lastNormalizedBarcode && elapsed in 0 until cooldownMs) {
            return false
        }
        lastNormalizedBarcode = normalized
        lastAcceptedAtMs = now
        return true
    }

    @Synchronized
    fun reset() {
        lastNormalizedBarcode = null
        lastAcceptedAtMs = Long.MIN_VALUE
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS = 1_200L
    }
}

/**
 * Prevents accidental double-taps on high-stakes actions (checkout, shift open/close,
 * returns/refunds, wallet reloads, PO receive, print retries, and saves).
 */
class ActionTapGuard(
    val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val clock: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var lastAcceptedAtMs: Long = Long.MIN_VALUE

    @Synchronized
    fun tryAcquire(): Boolean {
        val now = clock()
        val elapsed = if (lastAcceptedAtMs == Long.MIN_VALUE) Long.MAX_VALUE else now - lastAcceptedAtMs
        if (elapsed in 0 until cooldownMs) {
            return false
        }
        lastAcceptedAtMs = now
        return true
    }

    inline fun runGuarded(action: () -> Unit): Boolean {
        if (!tryAcquire()) return false
        action()
        return true
    }

    @Synchronized
    fun reset() {
        lastAcceptedAtMs = Long.MIN_VALUE
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS = 600L
    }
}
