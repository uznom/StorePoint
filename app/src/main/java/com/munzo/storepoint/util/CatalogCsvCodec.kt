package com.munzo.storepoint.util

import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import java.io.BufferedReader
import java.io.Reader
import java.io.StringReader
import java.io.StringWriter
import java.io.Writer
import java.util.Locale

data class CatalogCsvRow(
    val rowNumber: Int,
    val name: String,
    val barcode: String,
    val categoryName: String,
    val price: Double,
    val cost: Double,
    val stockCount: Int,
    val baseUom: String,
    val expirationDate: String?,
    val isQuickSellPinned: Boolean,
    val hasExplicitPrice: Boolean = true,
    val isBnpcEligible: Boolean? = null,
    val isVatExempt: Boolean? = null
)

data class CatalogCsvSkippedRow(
    val rowNumber: Int,
    val rawSnippet: String,
    val reason: String
)

data class CatalogCsvImportPreview(
    val rowsToInsert: List<CatalogCsvRow>,
    val rowsToUpdate: List<CatalogCsvRow>,
    val skippedRows: List<CatalogCsvSkippedRow>,
    val blankPriceCount: Int = 0
) {
    val validRows: List<CatalogCsvRow> get() = rowsToInsert + rowsToUpdate
    val totalProcessed: Int get() = rowsToInsert.size + rowsToUpdate.size + skippedRows.size
}

/**
 * RFC-4180 compliant offline streaming CSV exporter & importer for the StorePoint product catalog.
 * Handles quoted commas, escaped double quotes (`""`), embedded newlines, UTF-8 BOM, and flexible
 * header aliases while processing one record at a time without materializing the raw CSV matrix.
 */
object CatalogCsvCodec {

    private const val STREAM_BUFFER_CHARS = 8 * 1024

    private val EXPORT_HEADERS = listOf(
        "name",
        "barcode",
        "category",
        "price",
        "cost",
        "stock",
        "base_uom",
        "expiration_date",
        "quick_sell_pinned",
        "bnpc_eligible",
        "vat_exempt"
    )

    private val NAME_HEADERS = setOf("name", "productname", "product", "item", "itemname")
    private val SIZE_HEADERS = setOf(
        "size", "variant", "variantsize", "sizevariant", "packsize",
        "weight", "volume", "flavor", "option", "spec", "specification"
    )
    private val BARCODE_HEADERS = setOf("barcode", "sku", "ean", "upc", "code")
    private val CATEGORY_HEADERS = setOf("category", "categoryname", "group", "department")
    private val PRICE_HEADERS = setOf("price", "sellingprice", "retailprice", "unitprice")
    private val COST_HEADERS = setOf(
        "cost", "unitcost", "costprice", "purchasecost",
        "estwholesaleunitpricephp", "wholesaleunitpricephp",
        "wholesaleunitprice", "wholesaleprice", "estwholesaleprice"
    )
    private val STOCK_HEADERS = setOf("stock", "stockcount", "qty", "quantity", "inventory")
    private val UOM_HEADERS = setOf("baseuom", "uom", "unit", "unittype")
    private val EXPIRY_HEADERS = setOf("expirationdate", "expiry", "expirydate", "expdate")
    private val PINNED_HEADERS = setOf("quicksellpinned", "pinned", "quicksell", "favorite")
    private val BNPC_HEADERS = setOf("bnpceligible", "isbnpceligible", "bnpc", "bnpc5", "grocerybnpc")
    private val VAT_EXEMPT_HEADERS = setOf("vatexempt", "isvatexempt", "taxexempt", "novat")

    fun exportProductsToCsv(
        products: List<Product>,
        categories: List<Category>
    ): String {
        val writer = StringWriter((products.size * 96).coerceAtLeast(256))
        exportProductsToWriter(products, categories, writer)
        return writer.toString()
    }

    /**
     * Streams products as RFC-4180 CSV directly into [writer] without allocating per-row field
     * lists or a giant full-catalog intermediate buffer.
     */
    fun exportProductsToWriter(
        products: List<Product>,
        categories: List<Category>,
        writer: Writer
    ) {
        val categoryMap = categories.associateBy { it.id }
        for (i in EXPORT_HEADERS.indices) {
            if (i > 0) writer.append(',')
            writer.write(EXPORT_HEADERS[i])
        }
        writer.write("\r\n")

        for (p in products) {
            val catName = categoryMap[p.categoryId]?.name ?: "General"
            writeEscapedCsvField(writer, p.name); writer.append(',')
            writeEscapedCsvField(writer, p.barcode); writer.append(',')
            writeEscapedCsvField(writer, catName); writer.append(',')
            writer.write(String.format(Locale.US, "%.2f", p.price)); writer.append(',')
            writer.write(String.format(Locale.US, "%.2f", p.cost)); writer.append(',')
            writer.write(p.stockCount.toString()); writer.append(',')
            writeEscapedCsvField(writer, p.baseUom); writer.append(',')
            writeEscapedCsvField(writer, p.expirationDate.orEmpty()); writer.append(',')
            writer.write(if (p.isQuickSellPinned) "true" else "false"); writer.append(',')
            writer.write(if (p.isBnpcEligible) "true" else "false"); writer.append(',')
            writer.write(if (p.isVatExempt) "true" else "false")
            writer.write("\r\n")
        }
        writer.flush()
    }

    fun parseAndPreview(
        csvContent: String,
        existingProducts: List<Product>
    ): CatalogCsvImportPreview = parseAndPreview(StringReader(csvContent), existingProducts)

    /**
     * Streams RFC-4180 CSV records directly from [reader] one row at a time so importing
     * 10,000+ SKU catalogs avoids holding both raw string matrices and parsed rows in heap.
     */
    fun parseAndPreview(
        reader: Reader,
        existingProducts: List<Product>
    ): CatalogCsvImportPreview {
        val existingBarcodes = HashSet<String>(existingProducts.size)
        val existingNames = HashSet<String>(existingProducts.size)
        for (p in existingProducts) {
            val bc = p.barcode.trim().lowercase(Locale.US)
            if (bc.isNotEmpty()) existingBarcodes.add(bc)
            existingNames.add(p.name.trim().lowercase(Locale.US))
        }

        val toInsert = mutableListOf<CatalogCsvRow>()
        val toUpdate = mutableListOf<CatalogCsvRow>()
        val skipped = mutableListOf<CatalogCsvSkippedRow>()
        val seenNamesInFile = HashSet<String>()
        val seenBarcodesInFile = HashSet<String>()
        var blankPriceCount = 0

        var headerResolved = false
        var resolvedNameIdx = 0
        var resolvedSizeIdx = -1
        var resolvedBarcodeIdx = 1
        var resolvedCategoryIdx = 2
        var resolvedPriceIdx = 3
        var resolvedCostIdx = 4
        var resolvedStockIdx = 5
        var resolvedUomIdx = 6
        var resolvedExpiryIdx = 7
        var resolvedPinnedIdx = 8
        var resolvedBnpcIdx = 9
        var resolvedVatExemptIdx = 10
        var recordIndex = 0

        fun processDataRow(cols: List<String>, rowNum: Int) {
            if (cols.all { it.isBlank() }) return

            val rawName = cols.getOrNull(resolvedNameIdx)?.trim().orEmpty()
            val firstCol = cols.firstOrNull()?.trim().orEmpty()
            if (rawName.isBlank() && (firstCol.equals("total", ignoreCase = true) || firstCol.equals("grand total", ignoreCase = true))) {
                return
            }
            val sizeLabel = if (resolvedSizeIdx >= 0) cols.getOrNull(resolvedSizeIdx)?.trim().orEmpty() else ""
            val name = when {
                rawName.isBlank() -> ""
                sizeLabel.isBlank() -> rawName
                rawName.endsWith(sizeLabel, ignoreCase = true) -> rawName
                else -> "$rawName - $sizeLabel"
            }
            val barcode = if (resolvedBarcodeIdx >= 0) cols.getOrNull(resolvedBarcodeIdx)?.trim().orEmpty() else ""
            val category = (if (resolvedCategoryIdx >= 0) cols.getOrNull(resolvedCategoryIdx)?.trim().orEmpty() else "").ifBlank { "General" }
            val priceStr = if (resolvedPriceIdx >= 0) cols.getOrNull(resolvedPriceIdx)?.trim().orEmpty() else ""
            val costStr = if (resolvedCostIdx >= 0) cols.getOrNull(resolvedCostIdx)?.trim().orEmpty() else ""
            val stockStr = if (resolvedStockIdx >= 0) cols.getOrNull(resolvedStockIdx)?.trim().orEmpty() else ""
            val baseUom = (if (resolvedUomIdx >= 0) cols.getOrNull(resolvedUomIdx)?.trim().orEmpty() else "").ifBlank { "pc" }
            val expiry = if (resolvedExpiryIdx >= 0) cols.getOrNull(resolvedExpiryIdx)?.trim()?.takeIf { it.isNotEmpty() } else null
            val pinnedRaw = if (resolvedPinnedIdx >= 0) cols.getOrNull(resolvedPinnedIdx)?.trim().orEmpty() else ""
            val bnpcRaw = if (resolvedBnpcIdx >= 0) cols.getOrNull(resolvedBnpcIdx)?.trim().orEmpty() else ""
            val vatExemptRaw = if (resolvedVatExemptIdx >= 0) cols.getOrNull(resolvedVatExemptIdx)?.trim().orEmpty() else ""

            if (name.isBlank()) {
                skipped.add(CatalogCsvSkippedRow(rowNum, cols.joinToString(",").take(60), "Missing product name"))
                return
            }
            val cost = if (costStr.isBlank()) 0.0 else parseNumeric(costStr)
            if (cost == null || cost < 0.0) {
                skipped.add(CatalogCsvSkippedRow(rowNum, name, "Invalid cost '$costStr'"))
                return
            }
            val hasExplicitPrice = priceStr.isNotBlank() || (resolvedPriceIdx == -1 && costStr.isNotBlank())
            val price = when {
                priceStr.isNotBlank() -> parseNumeric(priceStr)
                resolvedPriceIdx == -1 && costStr.isNotBlank() -> cost
                else -> 0.0
            }
            if (price == null || price < 0.0) {
                skipped.add(CatalogCsvSkippedRow(rowNum, name, "Invalid price '$priceStr'"))
                return
            }
            if (!hasExplicitPrice) {
                blankPriceCount++
            }
            val stock = if (stockStr.isBlank()) 0 else parseNumeric(stockStr)?.let { kotlin.math.round(it).toInt() }
            if (stock == null || stock < 0) {
                skipped.add(CatalogCsvSkippedRow(rowNum, name, "Invalid stock '$stockStr'"))
                return
            }

            val isPinned = parseBooleanFlag(pinnedRaw) ?: false
            val isBnpcEligible = parseBooleanFlag(bnpcRaw)
            val isVatExempt = parseBooleanFlag(vatExemptRaw)

            val parsedRow = CatalogCsvRow(
                rowNumber = rowNum,
                name = name,
                barcode = barcode,
                categoryName = category,
                price = price,
                cost = cost,
                stockCount = stock,
                baseUom = baseUom,
                expirationDate = expiry,
                isQuickSellPinned = isPinned,
                hasExplicitPrice = hasExplicitPrice,
                isBnpcEligible = isBnpcEligible,
                isVatExempt = isVatExempt
            )

            val barcodeKey = barcode.lowercase(Locale.US)
            val nameKey = name.lowercase(Locale.US)
            val matchesExisting = (barcodeKey.isNotEmpty() && barcodeKey in existingBarcodes) ||
                (nameKey in existingNames) ||
                (barcodeKey.isNotEmpty() && barcodeKey in seenBarcodesInFile) ||
                (nameKey in seenNamesInFile)

            if (matchesExisting) {
                toUpdate.add(parsedRow)
            } else {
                toInsert.add(parsedRow)
            }
            seenNamesInFile.add(nameKey)
            if (barcodeKey.isNotEmpty()) seenBarcodesInFile.add(barcodeKey)
        }

        forEachRfc4180Record(reader) { cols ->
            val rowNum = recordIndex + 1
            recordIndex++
            if (!headerResolved) {
                headerResolved = true
                val headerRow = cols.map { normalizeHeader(it) }
                val nameIdx = headerRow.indexOfFirst { it in NAME_HEADERS }
                val sizeIdx = headerRow.indexOfFirst { it in SIZE_HEADERS }
                val barcodeIdx = headerRow.indexOfFirst { it in BARCODE_HEADERS }
                val categoryIdx = headerRow.indexOfFirst { it in CATEGORY_HEADERS }
                val priceIdx = headerRow.indexOfFirst { it in PRICE_HEADERS }
                val costIdx = headerRow.indexOfFirst { it in COST_HEADERS }
                val stockIdx = headerRow.indexOfFirst { it in STOCK_HEADERS }
                val uomIdx = headerRow.indexOfFirst { it in UOM_HEADERS }
                val expiryIdx = headerRow.indexOfFirst { it in EXPIRY_HEADERS }
                val pinnedIdx = headerRow.indexOfFirst { it in PINNED_HEADERS }
                val bnpcIdx = headerRow.indexOfFirst { it in BNPC_HEADERS }
                val vatExemptIdx = headerRow.indexOfFirst { it in VAT_EXEMPT_HEADERS }

                val hasHeader = nameIdx != -1 || priceIdx != -1 || costIdx != -1
                if (hasHeader) {
                    resolvedNameIdx = nameIdx
                    resolvedSizeIdx = sizeIdx
                    resolvedBarcodeIdx = barcodeIdx
                    resolvedCategoryIdx = categoryIdx
                    resolvedPriceIdx = priceIdx
                    resolvedCostIdx = costIdx
                    resolvedStockIdx = stockIdx
                    resolvedUomIdx = uomIdx
                    resolvedExpiryIdx = expiryIdx
                    resolvedPinnedIdx = pinnedIdx
                    resolvedBnpcIdx = bnpcIdx
                    resolvedVatExemptIdx = vatExemptIdx
                    return@forEachRfc4180Record
                }
            }
            processDataRow(cols, rowNum)
        }

        return CatalogCsvImportPreview(
            rowsToInsert = toInsert,
            rowsToUpdate = toUpdate,
            skippedRows = skipped,
            blankPriceCount = blankPriceCount
        )
    }

    internal fun escapeCsvField(value: String): String {
        val needsQuoting = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuoting) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }

    private fun writeEscapedCsvField(writer: Writer, value: String) {
        var needsQuoting = false
        for (i in value.indices) {
            val ch = value[i]
            if (ch == ',' || ch == '"' || ch == '\n' || ch == '\r') {
                needsQuoting = true
                break
            }
        }
        if (!needsQuoting) {
            writer.write(value)
            return
        }
        writer.write('"'.code)
        for (i in value.indices) {
            val ch = value[i]
            if (ch == '"') {
                writer.write("\"\"")
            } else {
                writer.write(ch.code)
            }
        }
        writer.write('"'.code)
    }

    internal fun parseRfc4180(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        forEachRfc4180Record(StringReader(input)) { cols ->
            rows.add(cols.toList())
        }
        return rows
    }

    /**
     * Streams RFC-4180 CSV records from [reader] using a fixed 8 KB character buffer and reusable
     * field/row scratch storage. Strips a leading UTF-8 BOM (`\uFEFF`) automatically.
     */
    internal fun forEachRfc4180Record(
        reader: Reader,
        onRecord: (List<String>) -> Unit
    ) {
        val buffered = if (reader is BufferedReader) reader else BufferedReader(reader, STREAM_BUFFER_CHARS)
        val buf = CharArray(STREAM_BUFFER_CHARS)
        val currentRow = ArrayList<String>(16)
        val field = StringBuilder(64)
        var inQuotes = false
        var pendingQuoteInQuoted = false
        var skipNextLf = false
        var isFirstChar = true

        while (true) {
            val readCount = buffered.read(buf)
            if (readCount == -1) break
            var i = 0
            while (i < readCount) {
                var ch = buf[i]
                i++

                if (isFirstChar) {
                    isFirstChar = false
                    if (ch == '\uFEFF') continue
                }

                if (skipNextLf) {
                    skipNextLf = false
                    if (ch == '\n') continue
                }

                if (pendingQuoteInQuoted) {
                    pendingQuoteInQuoted = false
                    if (ch == '"') {
                        // Escaped double quote ("") inside quoted field
                        field.append('"')
                        continue
                    } else {
                        // Previous quote closed the quoted field; fall through to process `ch` unquoted
                        inQuotes = false
                    }
                }

                if (inQuotes) {
                    if (ch == '"') {
                        pendingQuoteInQuoted = true
                    } else {
                        field.append(ch)
                    }
                } else {
                    when (ch) {
                        '"' -> inQuotes = true
                        ',' -> {
                            currentRow.add(field.toString())
                            field.setLength(0)
                        }
                        '\r' -> {
                            currentRow.add(field.toString())
                            field.setLength(0)
                            onRecord(currentRow)
                            currentRow.clear()
                            skipNextLf = true
                        }
                        '\n' -> {
                            currentRow.add(field.toString())
                            field.setLength(0)
                            onRecord(currentRow)
                            currentRow.clear()
                        }
                        else -> field.append(ch)
                    }
                }
            }
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            onRecord(currentRow)
            currentRow.clear()
        }
    }

    private fun normalizeHeader(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (i in raw.indices) {
            val ch = raw[i].lowercaseChar()
            if (ch in 'a'..'z' || ch in '0'..'9') {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseNumeric(raw: String): Double? {
        val cleaned = raw.replace("₱", "").replace("$", "").replace(",", "").trim()
        return cleaned.toDoubleOrNull()
    }

    private fun parseBooleanFlag(raw: String): Boolean? {
        if (raw.isBlank()) return null
        return when (raw.trim().lowercase(Locale.US)) {
            "true", "1", "yes", "y" -> true
            "false", "0", "no", "n" -> false
            else -> null
        }
    }
}
