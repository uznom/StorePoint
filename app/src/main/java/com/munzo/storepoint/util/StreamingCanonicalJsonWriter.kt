package com.munzo.storepoint.util

import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.BufferedWriter
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.security.MessageDigest

/**
 * Low-RAM streaming canonical JSON writer that tees UTF-8 bytes directly into an optional
 * SHA-256 [MessageDigest] while writing to the destination [OutputStream].
 *
 * Output inside the `"tables"` object is emitted in strict alphabetical key order with the exact
 * same number normalization and string quoting as [BackupIntegrityCodec.computeCanonicalChecksum],
 * producing a bit-for-bit identical `SHA-256-CANONICAL` digest in a single streaming pass with
 * O(1) heap usage.
 */
internal class StreamingCanonicalJsonWriter(outputStream: OutputStream) {

    private class DigestTeeOutputStream(
        private val delegate: OutputStream
    ) : OutputStream() {
        var digest: MessageDigest? = null

        override fun write(b: Int) {
            delegate.write(b)
            digest?.update(b.toByte())
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            delegate.write(b, off, len)
            digest?.update(b, off, len)
        }

        override fun flush() {
            delegate.flush()
        }
    }

    private val bufferedOut = BufferedOutputStream(outputStream, 16 * 1024)
    private val tee = DigestTeeOutputStream(bufferedOut)
    private val writer = BufferedWriter(OutputStreamWriter(tee, Charsets.UTF_8), 16 * 1024)

    // Reusable per-row field buffer to guarantee sorted keys with near-zero GC churn.
    private val rowFields = ArrayList<Pair<String, Any?>>(36)
    private var hasTableEntry = false

    fun beginEnvelope(timestamp: Long, formattedDate: String) {
        writer.write("{\"backupVersion\":1,\"timestamp\":")
        writer.write(timestamp.toString())
        writer.write(",\"dateTime\":")
        writer.write(JSONObject.quote(formattedDate))
        writer.write(",\"appName\":\"StorePoint POS\",\"tables\":")
    }

    fun beginTablesObjectAndStartHash() {
        writer.flush()
        tee.digest = MessageDigest.getInstance("SHA-256")
        writer.append('{')
        hasTableEntry = false
    }

    fun endTablesObjectAndFinishHash(): String {
        writer.append('}')
        writer.flush()
        val digestBytes = requireNotNull(tee.digest) { "SHA-256 digest was not started" }.digest()
        tee.digest = null
        return digestBytes.joinToString("") { "%02x".format(it) }
    }

    fun writeTableKey(tableName: String) {
        if (hasTableEntry) {
            writer.append(',')
        } else {
            hasTableEntry = true
        }
        writer.write(JSONObject.quote(tableName))
        writer.append(':')
    }

    fun beginArray() {
        writer.append('[')
    }

    fun writeArraySeparator(isFirst: Boolean) {
        if (!isFirst) writer.append(',')
    }

    fun endArray() {
        writer.append(']')
    }

    /**
     * Builds a single JSON object whose keys are sorted lexicographically before streaming so
     * output matches [BackupIntegrityCodec.computeCanonicalChecksum] regardless of field order.
     */
    inline fun writeSortedObject(build: MutableList<Pair<String, Any?>>.() -> Unit) {
        rowFields.clear()
        rowFields.build()
        flushSortedRowObject()
    }

    fun flushSortedRowObject() {
        rowFields.sortBy { it.first }
        writer.append('{')
        for (i in 0 until rowFields.size) {
            if (i > 0) writer.append(',')
            val (k, v) = rowFields[i]
            writer.write(JSONObject.quote(k))
            writer.append(':')
            writeScalar(v)
        }
        writer.append('}')
    }

    fun finishEnvelope(exportErrors: List<String>, checksum: String) {
        if (exportErrors.isNotEmpty()) {
            writer.write(",\"exportErrors\":[")
            for (i in exportErrors.indices) {
                if (i > 0) writer.append(',')
                writer.write(JSONObject.quote(exportErrors[i]))
            }
            writer.append(']')
        }
        writer.write(",\"checksumAlgorithm\":")
        writer.write(JSONObject.quote(BackupIntegrityCodec.CHECKSUM_ALGO_CANONICAL))
        writer.write(",\"checksum\":")
        writer.write(JSONObject.quote(checksum))
        writer.append('}')
        writer.flush()
        bufferedOut.flush()
    }

    private fun writeScalar(value: Any?) {
        when (value) {
            null, JSONObject.NULL -> writer.write("null")
            is String -> writer.write(JSONObject.quote(value))
            is Boolean -> writer.write(if (value) "true" else "false")
            is Int, is Long, is Short, is Byte -> writer.write(value.toString())
            is Number -> {
                val d = value.toDouble()
                if (!d.isFinite()) {
                    writer.write("0")
                } else if (d == d.toLong().toDouble()) {
                    writer.write(d.toLong().toString())
                } else {
                    writer.write(d.toString())
                }
            }
            else -> writer.write(JSONObject.quote(value.toString()))
        }
    }
}
