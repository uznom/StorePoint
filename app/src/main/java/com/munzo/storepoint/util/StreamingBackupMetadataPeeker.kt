package com.munzo.storepoint.util

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.Reader

/**
 * Pure-Kotlin O(1)-memory streaming JSON metadata peeker for StorePoint backup files
 * (supports both plain `.json` and GZIP-compressed `.json.gz` files).
 *
 * Works identically on Android ART and pure JVM unit tests without loading the backup file
 * into a String or constructing an `org.json.JSONObject` DOM.
 */
internal object StreamingBackupMetadataPeeker {

    fun peek(
        file: File,
        fallbackDateTime: String
    ): DatabaseBackupManager.BackupMetadata? {
        if (!file.exists() || file.length() == 0L) return null
        return try {
            DatabaseBackupManager.openBackupInputStream(file).use { rawStream ->
                val reader = JsonStreamScanner(
                    BufferedReader(InputStreamReader(rawStream, Charsets.UTF_8), 16 * 1024)
                )
                parseRoot(reader, file, fallbackDateTime)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseRoot(
        scanner: JsonStreamScanner,
        file: File,
        fallbackDateTime: String
    ): DatabaseBackupManager.BackupMetadata? {
        scanner.skipWhitespace()
        if (scanner.peek() != '{'.code) return null
        scanner.readChar() // consume '{'

        var isEncrypted = false
        var dateTime = fallbackDateTime
        var checksum = ""
        var storeName: String? = null
        var prodCount = 0
        var txCount = 0
        var userCount = 0

        var first = true
        while (true) {
            scanner.skipWhitespace()
            val ch = scanner.peek()
            if (ch == '}'.code) {
                scanner.readChar()
                break
            }
            if (ch == -1) return null
            if (!first) {
                if (ch != ','.code) return null
                scanner.readChar()
                scanner.skipWhitespace()
            }
            first = false

            val key = scanner.readString() ?: return null
            scanner.skipWhitespace()
            if (scanner.readChar() != ':'.code) return null
            scanner.skipWhitespace()

            when (key) {
                "enc" -> {
                    val v = scanner.readPrimitiveToken()
                    if (v == "1") isEncrypted = true
                }
                "dateTime" -> {
                    val v = scanner.readStringOrSkip()
                    if (!v.isNullOrEmpty()) dateTime = v
                }
                "checksum" -> {
                    val v = scanner.readStringOrSkip()
                    if (v != null) checksum = v
                }
                "tables" -> {
                    if (scanner.peek() == '{'.code) {
                        val tablesMeta = parseTablesObject(scanner)
                        if (tablesMeta.storeName != null) storeName = tablesMeta.storeName
                        prodCount = tablesMeta.productsCount
                        txCount = tablesMeta.transactionsCount
                        userCount = tablesMeta.usersCount
                    } else {
                        scanner.skipValue()
                    }
                }
                else -> scanner.skipValue()
            }
        }

        val resolvedStoreName = storeName
            ?: if (isEncrypted) "Encrypted Vault Backup" else "StorePoint Store"

        return DatabaseBackupManager.BackupMetadata(
            dateTime = dateTime,
            storeName = resolvedStoreName,
            productsCount = prodCount,
            transactionsCount = txCount,
            usersCount = userCount,
            checksum = checksum,
            file = file,
            isEncrypted = isEncrypted
        )
    }

    private data class TablesMeta(
        val storeName: String? = null,
        val productsCount: Int = 0,
        val transactionsCount: Int = 0,
        val usersCount: Int = 0
    )

    private fun parseTablesObject(scanner: JsonStreamScanner): TablesMeta {
        scanner.readChar() // consume '{'
        var storeName: String? = null
        var prodCount = 0
        var txCount = 0
        var userCount = 0
        var first = true

        while (true) {
            scanner.skipWhitespace()
            val ch = scanner.peek()
            if (ch == '}'.code) {
                scanner.readChar()
                break
            }
            if (ch == -1) break
            if (!first) {
                if (ch != ','.code) break
                scanner.readChar()
                scanner.skipWhitespace()
            }
            first = false

            val key = scanner.readString() ?: break
            scanner.skipWhitespace()
            if (scanner.readChar() != ':'.code) break
            scanner.skipWhitespace()

            when (key) {
                "store_config" -> {
                    if (scanner.peek() == '{'.code) {
                        storeName = parseStoreConfigName(scanner) ?: storeName
                    } else {
                        scanner.skipValue()
                    }
                }
                "products" -> prodCount = countArrayElements(scanner)
                "transactions" -> txCount = countArrayElements(scanner)
                "users" -> userCount = countArrayElements(scanner)
                else -> scanner.skipValue()
            }
        }
        return TablesMeta(storeName, prodCount, txCount, userCount)
    }

    private fun parseStoreConfigName(scanner: JsonStreamScanner): String? {
        scanner.readChar() // consume '{'
        var found: String? = null
        var first = true
        while (true) {
            scanner.skipWhitespace()
            val ch = scanner.peek()
            if (ch == '}'.code) {
                scanner.readChar()
                break
            }
            if (ch == -1) break
            if (!first) {
                if (ch != ','.code) break
                scanner.readChar()
                scanner.skipWhitespace()
            }
            first = false

            val key = scanner.readString() ?: break
            scanner.skipWhitespace()
            if (scanner.readChar() != ':'.code) break
            scanner.skipWhitespace()

            if (key == "storeName") {
                found = scanner.readStringOrSkip()
            } else {
                scanner.skipValue()
            }
        }
        return found
    }

    private fun countArrayElements(scanner: JsonStreamScanner): Int {
        if (scanner.peek() != '['.code) {
            scanner.skipValue()
            return 0
        }
        scanner.readChar() // consume '['
        var count = 0
        var first = true
        while (true) {
            scanner.skipWhitespace()
            val ch = scanner.peek()
            if (ch == ']'.code) {
                scanner.readChar()
                break
            }
            if (ch == -1) break
            if (!first) {
                if (ch != ','.code) break
                scanner.readChar()
                scanner.skipWhitespace()
            }
            first = false
            scanner.skipValue()
            count++
        }
        return count
    }

    private class JsonStreamScanner(private val reader: Reader) {
        private var lookahead: Int = -2 // -2 = empty, -1 = EOF

        fun peek(): Int {
            if (lookahead == -2) {
                lookahead = reader.read()
            }
            return lookahead
        }

        fun readChar(): Int {
            val c = peek()
            lookahead = -2
            return c
        }

        fun skipWhitespace() {
            while (true) {
                val c = peek()
                if (c == ' '.code || c == '\t'.code || c == '\r'.code || c == '\n'.code || c == 0xFEFF) {
                    readChar()
                } else {
                    return
                }
            }
        }

        fun readStringOrSkip(): String? {
            return if (peek() == '"'.code) {
                readString()
            } else {
                skipValue()
                null
            }
        }

        fun readString(): String? {
            if (readChar() != '"'.code) return null
            val sb = StringBuilder(32)
            while (true) {
                val c = readChar()
                if (c == -1) return null
                if (c == '"'.code) return sb.toString()
                if (c == '\\'.code) {
                    val esc = readChar()
                    if (esc == -1) return null
                    when (esc) {
                        '"'.code -> sb.append('"')
                        '\\'.code -> sb.append('\\')
                        '/'.code -> sb.append('/')
                        'b'.code -> sb.append('\b')
                        'f'.code -> sb.append('\u000C')
                        'n'.code -> sb.append('\n')
                        'r'.code -> sb.append('\r')
                        't'.code -> sb.append('\t')
                        'u'.code -> {
                            var codePoint = 0
                            repeat(4) {
                                val h = readChar()
                                val digit = Character.digit(h, 16)
                                if (digit < 0) return null
                                codePoint = (codePoint shl 4) or digit
                            }
                            sb.append(codePoint.toChar())
                        }
                        else -> sb.append(esc.toChar())
                    }
                } else {
                    sb.append(c.toChar())
                }
            }
        }

        fun readPrimitiveToken(): String {
            val sb = StringBuilder(16)
            while (true) {
                val c = peek()
                if (c == -1 || c == ','.code || c == '}'.code || c == ']'.code ||
                    c == ' '.code || c == '\t'.code || c == '\r'.code || c == '\n'.code
                ) {
                    break
                }
                sb.append(readChar().toChar())
            }
            return sb.toString()
        }

        fun skipValue() {
            skipWhitespace()
            when (peek()) {
                '"'.code -> skipString()
                '{'.code -> skipCompound('{'.code, '}'.code)
                '['.code -> skipCompound('['.code, ']'.code)
                -1 -> Unit
                else -> readPrimitiveToken()
            }
        }

        private fun skipString() {
            readChar() // opening '"'
            while (true) {
                val c = readChar()
                if (c == -1 || c == '"'.code) return
                if (c == '\\'.code) {
                    val esc = readChar()
                    if (esc == -1) return
                    if (esc == 'u'.code) {
                        repeat(4) { if (readChar() == -1) return }
                    }
                }
            }
        }

        private fun skipCompound(openChar: Int, closeChar: Int) {
            readChar() // consume opener
            var depth = 1
            while (depth > 0) {
                val c = readChar()
                when (c) {
                    -1 -> return
                    '"'.code -> {
                        // inline string skip
                        while (true) {
                            val sc = readChar()
                            if (sc == -1 || sc == '"'.code) break
                            if (sc == '\\'.code) {
                                val esc = readChar()
                                if (esc == -1) return
                                if (esc == 'u'.code) repeat(4) { if (readChar() == -1) return }
                            }
                        }
                    }
                    openChar -> depth++
                    closeChar -> depth--
                }
            }
        }
    }
}
