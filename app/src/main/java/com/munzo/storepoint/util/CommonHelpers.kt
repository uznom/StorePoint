package com.munzo.storepoint.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared thread-safe timestamp formatting helpers used across backup, crash diagnostics,
 * and report export utilities.
 */
object TimestampFormatters {
    private val isoDateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    fun formatIsoDateTime(date: Date): String = synchronized(isoDateTimeFormat) {
        isoDateTimeFormat.format(date)
    }
}

/**
 * Shared barcode-scanner confirmation beep helper with safe deferred release.
 */
object ScannerAudioHelper {
    fun playScanBeep(tag: String = "ScannerAudio") {
        try {
            val toneG = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            toneG.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    toneG.release()
                } catch (e: Exception) {
                    Log.w(tag, "ToneGenerator release failed: ${e.message}")
                }
            }, 250)
        } catch (e: Exception) {
            Log.w(tag, "Tone generation failed: ${e.message}")
        }
    }
}

/**
 * Opens an external HTTP(S) URL safely and notifies the user if no browser can handle it.
 */
object ExternalLinkHelper {
    fun openExternalUrl(context: Context, url: String, tag: String = "ExternalLink") {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(tag, "No activity found to open URL ($url): ${e.message}")
            Toast.makeText(context, "No browser installed to open link.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.w(tag, "Failed to open URL ($url): ${e.message}")
            Toast.makeText(context, "Unable to open link on this device.", Toast.LENGTH_SHORT).show()
        }
    }
}
