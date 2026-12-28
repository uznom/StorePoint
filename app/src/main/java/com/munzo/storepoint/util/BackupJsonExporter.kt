package com.munzo.storepoint.util

import android.database.Cursor
import android.util.Log
import com.munzo.storepoint.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.OutputStream

/**
 * Serializes all StorePoint Room tables into the canonical versioned JSON backup envelope
 * using a single-pass O(1)-RAM streaming writer with simultaneous SHA-256 hashing.
 */
internal object BackupJsonExporter {

    private const val TAG = "BackupJsonExporter"

    suspend fun export(db: AppDatabase, formattedDate: String): String = withContext(Dispatchers.IO) {
        val out = ByteArrayOutputStream(32 * 1024)
        exportToStream(db = db, formattedDate = formattedDate, outputStream = out)
        out.toString(Charsets.UTF_8.name())
    }

    /**
     * Streams the entire canonical backup directly from SQLite cursors into [outputStream]
     * without allocating an in-memory `JSONObject` DOM or full-database `String`.
     *
     * Table keys are emitted in strict lexicographical order so the inline SHA-256 digest
     * matches [BackupIntegrityCodec.computeCanonicalChecksum] bit-for-bit.
     */
    suspend fun exportToStream(
        db: AppDatabase,
        formattedDate: String,
        outputStream: OutputStream
    ) = withContext(Dispatchers.IO) {
        val writer = StreamingCanonicalJsonWriter(outputStream)
        val exportErrors = mutableListOf<String>()

        writer.beginEnvelope(
            timestamp = System.currentTimeMillis(),
            formattedDate = formattedDate
        )
        writer.beginTablesObjectAndStartHash()

        // Tables MUST be emitted in strict alphabetical order to match SHA-256-CANONICAL.
        BackupJsonExtendedTables.streamBillOfMaterials(db, writer, exportErrors)
        streamCashierSessions(db, writer, exportErrors)
        streamCategories(db, writer, exportErrors)
        streamCustomerAccounts(db, writer, exportErrors)
        streamCustomerCreditLedger(db, writer, exportErrors)
        streamDrawerTransactions(db, writer, exportErrors)
        BackupJsonExtendedTables.streamInventoryMovements(db, writer, exportErrors)
        streamParkedTransactionItems(db, writer, exportErrors)
        streamParkedTransactions(db, writer, exportErrors)
        streamPaymentSchedules(db, writer, exportErrors)
        BackupJsonExtendedTables.streamPendingPrintJobs(db, writer, exportErrors)
        streamProductVariants(db, writer, exportErrors)
        BackupJsonExtendedTables.streamProductionRuns(db, writer, exportErrors)
        streamProducts(db, writer, exportErrors)
        streamPurchaseOrderItems(db, writer, exportErrors)
        streamPurchaseOrders(db, writer, exportErrors)
        streamReturnItems(db, writer, exportErrors)
        streamReturnTransactions(db, writer, exportErrors)
        BackupJsonExtendedTables.streamShiftReconciliations(db, writer, exportErrors)
        streamStoreConfig(db, writer)
        streamSuppliers(db, writer, exportErrors)
        streamTransactionItems(db, writer, exportErrors)
        streamTransactions(db, writer, exportErrors)
        streamUsers(db, writer, exportErrors)
        BackupJsonExtendedTables.streamWalletLedger(db, writer, exportErrors)

        val checksum = writer.endTablesObjectAndFinishHash()
        writer.finishEnvelope(exportErrors = exportErrors, checksum = checksum)
    }

    private suspend fun streamStoreConfig(db: AppDatabase, writer: StreamingCanonicalJsonWriter) {
        val cfg = db.storeConfigDao.getStoreConfigSync() ?: return
        writer.writeTableKey("store_config")
        writer.writeSortedObject {
            add("id" to cfg.id)
            add("storeName" to cfg.storeName)
            add("currencySymbol" to cfg.currencySymbol)
            add("taxPercentage" to cfg.taxPercentage)
            add("setupCompleted" to cfg.setupCompleted)
            add("gcashBalance" to cfg.gcashBalance)
            add("mayaBalance" to cfg.mayaBalance)
            add("hasGCash" to cfg.hasGCash)
            add("hasMaya" to cfg.hasMaya)
            add("hasLoad" to cfg.hasLoad)
            add("smartLoadBalance" to cfg.smartLoadBalance)
            add("globeLoadBalance" to cfg.globeLoadBalance)
            add("loadServiceFee" to cfg.loadServiceFee)
            add("gcashServiceFee" to cfg.gcashServiceFee)
            add("mayaServiceFee" to cfg.mayaServiceFee)
            add("mayaBankFee" to cfg.mayaBankFee)
            add("countryCode" to cfg.countryCode)
            add("taxLabel" to cfg.taxLabel)
            add("isTaxInclusive" to cfg.isTaxInclusive)
        }
    }

    private fun streamUsers(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "users", "SELECT * FROM user_accounts", writer, errors) { c ->
            val userIdx = c.getColumnIndexOrThrow("username")
            val pinIdx = c.getColumnIndexOrThrow("pinHash")
            val roleIdx = c.getColumnIndexOrThrow("role")
            val barcodeIdx = c.getColumnIndexOrThrow("barcodeId")
            val bioIdx = c.getColumnIndex("biometricEnrolled")
            val resetIdx = c.getColumnIndex("pinResetRequired")
            var first = true
            while (c.moveToNext()) {
                val pinHash = c.getString(pinIdx)
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("username" to c.getString(userIdx))
                    add("pinHash" to pinHash)
                    add("passwordHash" to pinHash)
                    add("role" to c.getString(roleIdx))
                    add("barcodeId" to c.getString(barcodeIdx))
                    add("biometricEnrolled" to (bioIdx != -1 && c.getInt(bioIdx) == 1))
                    add("pinResetRequired" to (resetIdx != -1 && c.getInt(resetIdx) == 1))
                }
            }
        }
    }

    private fun streamCategories(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "categories", "SELECT * FROM categories ORDER BY id ASC", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val nameIdx = c.getColumnIndexOrThrow("name")
            val colorIdx = c.getColumnIndex("colorAccent")
            val iconIdx = c.getColumnIndex("iconBadge")
            val archIdx = c.getColumnIndex("isArchived")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("name" to c.getString(nameIdx))
                    add("colorAccent" to if (colorIdx != -1) c.getString(colorIdx) else "")
                    add("iconBadge" to if (iconIdx != -1) c.getString(iconIdx) else "")
                    add("isArchived" to (archIdx != -1 && c.getInt(archIdx) == 1))
                }
            }
        }
    }

    private fun streamProducts(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "products", "SELECT * FROM products ORDER BY id ASC", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val nameIdx = c.getColumnIndexOrThrow("name")
            val catIdx = c.getColumnIndexOrThrow("categoryId")
            val priceIdx = c.getColumnIndexOrThrow("price")
            val stockIdx = c.getColumnIndexOrThrow("stockCount")
            val barcodeIdx = c.getColumnIndexOrThrow("barcode")
            val expIdx = c.getColumnIndex("expirationDate")
            val costIdx = c.getColumnIndex("cost")
            val has10Idx = c.getColumnIndex("hasStick10s")
            val p10Idx = c.getColumnIndex("priceStick10s")
            val has20Idx = c.getColumnIndex("hasStick20s")
            val p20Idx = c.getColumnIndex("priceStick20s")
            val hasReamIdx = c.getColumnIndex("hasReam")
            val pReamIdx = c.getColumnIndex("priceReam")
            val hasCaseIdx = c.getColumnIndex("hasMasterCase")
            val pCaseIdx = c.getColumnIndex("priceMasterCase")
            val hasCustIdx = c.getColumnIndex("hasCustomUom")
            val custNameIdx = c.getColumnIndex("customUomName")
            val custMultIdx = c.getColumnIndex("customUomMultiplier")
            val custPriceIdx = c.getColumnIndex("customUomPrice")
            val b10Idx = c.getColumnIndex("barcode10s")
            val b20Idx = c.getColumnIndex("barcode20s")
            val bReamIdx = c.getColumnIndex("barcodeReam")
            val bCaseIdx = c.getColumnIndex("barcodeMasterCase")
            val bCustIdx = c.getColumnIndex("barcodeCustomUom")
            val baseUomIdx = c.getColumnIndex("baseUom")
            val trackIdx = c.getColumnIndex("trackInventory")
            val archIdx = c.getColumnIndex("isArchived")
            val pinIdx = c.getColumnIndex("isQuickSellPinned")
            val bnpcIdx = c.getColumnIndex("isBnpcEligible")
            val vatExIdx = c.getColumnIndex("isVatExempt")

            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("name" to c.getString(nameIdx))
                    add("categoryId" to c.getInt(catIdx))
                    add("price" to c.getDouble(priceIdx))
                    add("stockCount" to c.getInt(stockIdx))
                    add("barcode" to c.getString(barcodeIdx))
                    add("expirationDate" to if (expIdx != -1 && !c.isNull(expIdx)) c.getString(expIdx) else "")
                    add("cost" to if (costIdx != -1) c.getDouble(costIdx) else 0.0)
                    add("hasStick10s" to (has10Idx != -1 && c.getInt(has10Idx) == 1))
                    add("priceStick10s" to if (p10Idx != -1) c.getDouble(p10Idx) else 0.0)
                    add("hasStick20s" to (has20Idx != -1 && c.getInt(has20Idx) == 1))
                    add("priceStick20s" to if (p20Idx != -1) c.getDouble(p20Idx) else 0.0)
                    add("hasReam" to (hasReamIdx != -1 && c.getInt(hasReamIdx) == 1))
                    add("priceReam" to if (pReamIdx != -1) c.getDouble(pReamIdx) else 0.0)
                    add("hasMasterCase" to (hasCaseIdx != -1 && c.getInt(hasCaseIdx) == 1))
                    add("priceMasterCase" to if (pCaseIdx != -1) c.getDouble(pCaseIdx) else 0.0)
                    add("hasCustomUom" to (hasCustIdx != -1 && c.getInt(hasCustIdx) == 1))
                    add("customUomName" to if (custNameIdx != -1) c.getString(custNameIdx) else "Pack")
                    add("customUomMultiplier" to if (custMultIdx != -1) c.getInt(custMultIdx) else 1)
                    add("customUomPrice" to if (custPriceIdx != -1) c.getDouble(custPriceIdx) else 0.0)
                    add("barcode10s" to if (b10Idx != -1) c.getString(b10Idx) else "")
                    add("barcode20s" to if (b20Idx != -1) c.getString(b20Idx) else "")
                    add("barcodeReam" to if (bReamIdx != -1) c.getString(bReamIdx) else "")
                    add("barcodeMasterCase" to if (bCaseIdx != -1) c.getString(bCaseIdx) else "")
                    add("barcodeCustomUom" to if (bCustIdx != -1) c.getString(bCustIdx) else "")
                    add("baseUom" to if (baseUomIdx != -1) c.getString(baseUomIdx) else "pc")
                    add("trackInventory" to (trackIdx == -1 || c.getInt(trackIdx) == 1))
                    add("isArchived" to (archIdx != -1 && c.getInt(archIdx) == 1))
                    add("isQuickSellPinned" to (pinIdx != -1 && c.getInt(pinIdx) == 1))
                    add("isBnpcEligible" to (bnpcIdx != -1 && c.getInt(bnpcIdx) == 1))
                    add("isVatExempt" to (vatExIdx != -1 && c.getInt(vatExIdx) == 1))
                }
            }
        }
    }

    private fun streamCashierSessions(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "cashier_sessions", "SELECT * FROM cashier_sessions", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val userIdx = c.getColumnIndexOrThrow("cashierUsername")
            val startIdx = c.getColumnIndexOrThrow("startTime")
            val endIdx = c.getColumnIndexOrThrow("endTime")
            val startCashIdx = c.getColumnIndexOrThrow("startingCash")
            val endCashIdx = c.getColumnIndexOrThrow("endingCash")
            val statusIdx = c.getColumnIndexOrThrow("status")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("cashierUsername" to c.getString(userIdx))
                    add("startTime" to c.getLong(startIdx))
                    if (!c.isNull(endIdx)) add("endTime" to c.getLong(endIdx))
                    add("startingCash" to c.getDouble(startCashIdx))
                    if (!c.isNull(endCashIdx)) add("endingCash" to c.getDouble(endCashIdx))
                    add("status" to c.getString(statusIdx))
                }
            }
        }
    }

    private fun streamTransactions(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "transactions", "SELECT * FROM transactions", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val userIdx = c.getColumnIndexOrThrow("cashierUsername")
            val subIdx = c.getColumnIndexOrThrow("subtotal")
            val taxIdx = c.getColumnIndexOrThrow("taxAmount")
            val totIdx = c.getColumnIndexOrThrow("totalAmount")
            val pmIdx = c.getColumnIndexOrThrow("paymentMethod")
            val paidIdx = c.getColumnIndexOrThrow("cashPaid")
            val chgIdx = c.getColumnIndexOrThrow("changeAmount")
            val statusIdx = c.getColumnIndex("status")
            val custIdx = c.getColumnIndex("customerName")
            val discTypeIdx = c.getColumnIndex("discountType")
            val discAmtIdx = c.getColumnIndex("discountAmount")
            val vatExemptIdx = c.getColumnIndex("vatExemptSales")
            val scNameIdx = c.getColumnIndex("seniorPwdName")
            val scIdIdx = c.getColumnIndex("seniorPwdId")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("cashierUsername" to c.getString(userIdx))
                    add("subtotal" to c.getDouble(subIdx))
                    add("taxAmount" to c.getDouble(taxIdx))
                    add("totalAmount" to c.getDouble(totIdx))
                    add("paymentMethod" to c.getString(pmIdx))
                    add("cashPaid" to c.getDouble(paidIdx))
                    add("changeAmount" to c.getDouble(chgIdx))
                    add("status" to if (statusIdx != -1) c.getString(statusIdx) else "COMPLETED")
                    add("customerName" to if (custIdx != -1) c.getString(custIdx) else "")
                    add("discountType" to if (discTypeIdx != -1) c.getString(discTypeIdx) else "NONE")
                    add("discountAmount" to if (discAmtIdx != -1) c.getDouble(discAmtIdx) else 0.0)
                    add("vatExemptSales" to if (vatExemptIdx != -1) c.getDouble(vatExemptIdx) else 0.0)
                    add("seniorPwdName" to if (scNameIdx != -1) c.getString(scNameIdx) else "")
                    add("seniorPwdId" to if (scIdIdx != -1) c.getString(scIdIdx) else "")
                }
            }
        }
    }

    private fun streamTransactionItems(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "transaction_items", "SELECT * FROM transaction_items", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val txIdx = c.getColumnIndexOrThrow("transactionId")
            val prodIdx = c.getColumnIndexOrThrow("productId")
            val nameIdx = c.getColumnIndexOrThrow("productName")
            val priceIdx = c.getColumnIndexOrThrow("price")
            val qtyIdx = c.getColumnIndexOrThrow("quantity")
            val costIdx = c.getColumnIndexOrThrow("cost")
            val uomIdx = c.getColumnIndex("uomName")
            val discIdx = c.getColumnIndex("discountAmount")
            val varIdx = c.getColumnIndex("variantId")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("transactionId" to c.getInt(txIdx))
                    add("productId" to c.getInt(prodIdx))
                    add("productName" to c.getString(nameIdx))
                    add("price" to c.getDouble(priceIdx))
                    add("quantity" to c.getInt(qtyIdx))
                    add("cost" to c.getDouble(costIdx))
                    add("uomName" to if (uomIdx != -1) c.getString(uomIdx) else "pc")
                    add("discountAmount" to if (discIdx != -1) c.getDouble(discIdx) else 0.0)
                    if (varIdx != -1 && !c.isNull(varIdx)) add("variantId" to c.getInt(varIdx))
                }
            }
        }
    }

    private fun streamDrawerTransactions(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "drawer_transactions", "SELECT * FROM drawer_transactions", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val sessIdx = c.getColumnIndexOrThrow("sessionId")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val userIdx = c.getColumnIndexOrThrow("cashierUsername")
            val amtIdx = c.getColumnIndexOrThrow("amount")
            val typeIdx = c.getColumnIndexOrThrow("type")
            val reasonIdx = c.getColumnIndexOrThrow("reason")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("sessionId" to c.getInt(sessIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("cashierUsername" to c.getString(userIdx))
                    add("amount" to c.getDouble(amtIdx))
                    add("type" to c.getString(typeIdx))
                    add("reason" to c.getString(reasonIdx))
                }
            }
        }
    }

    private fun streamPaymentSchedules(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "payment_schedules", "SELECT * FROM payment_schedules", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val titleIdx = c.getColumnIndexOrThrow("title")
            val amtIdx = c.getColumnIndexOrThrow("amount")
            val dueIdx = c.getColumnIndexOrThrow("dueDate")
            val catIdx = c.getColumnIndexOrThrow("category")
            val prioIdx = c.getColumnIndexOrThrow("priority")
            val paidIdx = c.getColumnIndexOrThrow("isPaid")
            val pmIdx = c.getColumnIndexOrThrow("paymentMethod")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("title" to c.getString(titleIdx))
                    add("amount" to c.getDouble(amtIdx))
                    add("dueDate" to c.getString(dueIdx))
                    add("category" to c.getString(catIdx))
                    add("priority" to c.getString(prioIdx))
                    add("isPaid" to (c.getInt(paidIdx) == 1))
                    add("paymentMethod" to c.getString(pmIdx))
                }
            }
        }
    }

    private fun streamProductVariants(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "product_variants", "SELECT * FROM product_variants", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val prodIdx = c.getColumnIndexOrThrow("productId")
            val nameIdx = c.getColumnIndexOrThrow("variantName")
            val uomIdx = c.getColumnIndexOrThrow("uomName")
            val multIdx = c.getColumnIndexOrThrow("multiplier")
            val priceIdx = c.getColumnIndexOrThrow("price")
            val costIdx = c.getColumnIndexOrThrow("cost")
            val bcIdx = c.getColumnIndexOrThrow("barcode")
            val defIdx = c.getColumnIndexOrThrow("isDefault")
            val stockIdx = c.getColumnIndex("stockCount")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("productId" to c.getInt(prodIdx))
                    add("variantName" to c.getString(nameIdx))
                    add("uomName" to c.getString(uomIdx))
                    add("multiplier" to c.getInt(multIdx))
                    add("price" to c.getDouble(priceIdx))
                    add("cost" to c.getDouble(costIdx))
                    add("barcode" to c.getString(bcIdx))
                    add("isDefault" to (c.getInt(defIdx) == 1))
                    add("stockCount" to if (stockIdx != -1) c.getInt(stockIdx) else 0)
                }
            }
        }
    }

    private fun streamReturnTransactions(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "return_transactions", "SELECT * FROM return_transactions", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val origIdx = c.getColumnIndexOrThrow("originalTransactionId")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val userIdx = c.getColumnIndexOrThrow("cashierUsername")
            val amtIdx = c.getColumnIndexOrThrow("totalRefundAmount")
            val methodIdx = c.getColumnIndexOrThrow("refundMethod")
            val reasonIdx = c.getColumnIndexOrThrow("returnReason")
            val custIdx = c.getColumnIndexOrThrow("customerName")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("originalTransactionId" to c.getInt(origIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("cashierUsername" to c.getString(userIdx))
                    add("totalRefundAmount" to c.getDouble(amtIdx))
                    add("refundMethod" to c.getString(methodIdx))
                    add("returnReason" to c.getString(reasonIdx))
                    add("customerName" to c.getString(custIdx))
                    add("notes" to c.getString(notesIdx))
                }
            }
        }
    }

    private fun streamReturnItems(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "return_items", "SELECT * FROM return_items", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val retIdx = c.getColumnIndexOrThrow("returnTransactionId")
            val prodIdx = c.getColumnIndexOrThrow("productId")
            val nameIdx = c.getColumnIndexOrThrow("productName")
            val qtyIdx = c.getColumnIndexOrThrow("quantity")
            val priceIdx = c.getColumnIndexOrThrow("unitPrice")
            val refIdx = c.getColumnIndexOrThrow("refundAmount")
            val uomIdx = c.getColumnIndexOrThrow("uomName")
            val restockIdx = c.getColumnIndexOrThrow("restockToInventory")
            val varIdx = c.getColumnIndex("variantId")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("returnTransactionId" to c.getInt(retIdx))
                    add("productId" to c.getInt(prodIdx))
                    add("productName" to c.getString(nameIdx))
                    add("quantity" to c.getInt(qtyIdx))
                    add("unitPrice" to c.getDouble(priceIdx))
                    add("refundAmount" to c.getDouble(refIdx))
                    add("uomName" to c.getString(uomIdx))
                    add("restockToInventory" to (c.getInt(restockIdx) == 1))
                    if (varIdx != -1 && !c.isNull(varIdx)) add("variantId" to c.getInt(varIdx))
                }
            }
        }
    }

    private fun streamSuppliers(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "suppliers", "SELECT * FROM suppliers", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val nameIdx = c.getColumnIndexOrThrow("name")
            val contactIdx = c.getColumnIndexOrThrow("contactPerson")
            val phoneIdx = c.getColumnIndexOrThrow("phone")
            val emailIdx = c.getColumnIndexOrThrow("email")
            val addrIdx = c.getColumnIndexOrThrow("address")
            val delivIdx = c.getColumnIndexOrThrow("deliverySchedule")
            val termsIdx = c.getColumnIndexOrThrow("paymentTerms")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("name" to c.getString(nameIdx))
                    add("contactPerson" to c.getString(contactIdx))
                    add("phone" to c.getString(phoneIdx))
                    add("email" to c.getString(emailIdx))
                    add("address" to c.getString(addrIdx))
                    add("deliverySchedule" to c.getString(delivIdx))
                    add("paymentTerms" to c.getString(termsIdx))
                    add("notes" to c.getString(notesIdx))
                }
            }
        }
    }

    private fun streamPurchaseOrders(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "purchase_orders", "SELECT * FROM purchase_orders", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val poIdx = c.getColumnIndexOrThrow("poNumber")
            val supIdIdx = c.getColumnIndexOrThrow("supplierId")
            val supNameIdx = c.getColumnIndexOrThrow("supplierName")
            val ordIdx = c.getColumnIndexOrThrow("orderDate")
            val expIdx = c.getColumnIndexOrThrow("expectedDeliveryDate")
            val recIdx = c.getColumnIndexOrThrow("receivedDate")
            val costIdx = c.getColumnIndexOrThrow("totalCost")
            val statusIdx = c.getColumnIndexOrThrow("status")
            val payIdx = c.getColumnIndexOrThrow("paymentStatus")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("poNumber" to c.getString(poIdx))
                    add("supplierId" to c.getInt(supIdIdx))
                    add("supplierName" to c.getString(supNameIdx))
                    add("orderDate" to c.getLong(ordIdx))
                    if (!c.isNull(expIdx)) add("expectedDeliveryDate" to c.getLong(expIdx))
                    if (!c.isNull(recIdx)) add("receivedDate" to c.getLong(recIdx))
                    add("totalCost" to c.getDouble(costIdx))
                    add("status" to c.getString(statusIdx))
                    add("paymentStatus" to c.getString(payIdx))
                    add("notes" to c.getString(notesIdx))
                }
            }
        }
    }

    private fun streamPurchaseOrderItems(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "purchase_order_items", "SELECT * FROM purchase_order_items", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val poIdx = c.getColumnIndexOrThrow("purchaseOrderId")
            val prodIdx = c.getColumnIndexOrThrow("productId")
            val nameIdx = c.getColumnIndexOrThrow("productName")
            val ordIdx = c.getColumnIndexOrThrow("quantityOrdered")
            val recIdx = c.getColumnIndexOrThrow("quantityReceived")
            val unitIdx = c.getColumnIndexOrThrow("unitCost")
            val totIdx = c.getColumnIndexOrThrow("totalCost")
            val uomIdx = c.getColumnIndexOrThrow("uomName")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("purchaseOrderId" to c.getInt(poIdx))
                    add("productId" to c.getInt(prodIdx))
                    add("productName" to c.getString(nameIdx))
                    add("quantityOrdered" to c.getInt(ordIdx))
                    add("quantityReceived" to c.getInt(recIdx))
                    add("unitCost" to c.getDouble(unitIdx))
                    add("totalCost" to c.getDouble(totIdx))
                    add("uomName" to c.getString(uomIdx))
                }
            }
        }
    }

    private fun streamParkedTransactions(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "parked_transactions", "SELECT * FROM parked_transactions", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val noteIdx = c.getColumnIndexOrThrow("note")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("note" to c.getString(noteIdx))
                }
            }
        }
    }

    private fun streamParkedTransactionItems(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "parked_transaction_items", "SELECT * FROM parked_transaction_items", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val ptIdx = c.getColumnIndexOrThrow("parkedTransactionId")
            val prodIdx = c.getColumnIndexOrThrow("productId")
            val nameIdx = c.getColumnIndexOrThrow("productName")
            val priceIdx = c.getColumnIndexOrThrow("price")
            val qtyIdx = c.getColumnIndexOrThrow("quantity")
            val uomIdx = c.getColumnIndex("uomName")
            val multIdx = c.getColumnIndex("uomMultiplier")
            val discIdx = c.getColumnIndex("discountAmount")
            val varIdx = c.getColumnIndex("variantId")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("parkedTransactionId" to c.getInt(ptIdx))
                    add("productId" to c.getInt(prodIdx))
                    add("productName" to c.getString(nameIdx))
                    add("price" to c.getDouble(priceIdx))
                    add("quantity" to c.getInt(qtyIdx))
                    add("uomName" to if (uomIdx != -1) c.getString(uomIdx) else "Base Unit")
                    add("uomMultiplier" to if (multIdx != -1) c.getInt(multIdx) else 1)
                    add("discountAmount" to if (discIdx != -1) c.getDouble(discIdx) else 0.0)
                    if (varIdx != -1 && !c.isNull(varIdx)) add("variantId" to c.getInt(varIdx))
                }
            }
        }
    }

    private fun streamCustomerAccounts(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "customer_accounts", "SELECT * FROM customer_accounts", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val nameIdx = c.getColumnIndexOrThrow("name")
            val phoneIdx = c.getColumnIndexOrThrow("phone")
            val addrIdx = c.getColumnIndexOrThrow("address")
            val limitIdx = c.getColumnIndexOrThrow("creditLimit")
            val balIdx = c.getColumnIndexOrThrow("currentBalance")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            val activeIdx = c.getColumnIndexOrThrow("isActive")
            val createdIdx = c.getColumnIndexOrThrow("createdAt")
            val updatedIdx = c.getColumnIndexOrThrow("updatedAt")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("name" to c.getString(nameIdx))
                    add("phone" to c.getString(phoneIdx))
                    add("address" to c.getString(addrIdx))
                    add("creditLimit" to c.getDouble(limitIdx))
                    add("currentBalance" to c.getDouble(balIdx))
                    add("notes" to c.getString(notesIdx))
                    add("isActive" to (c.getInt(activeIdx) == 1))
                    add("createdAt" to c.getLong(createdIdx))
                    add("updatedAt" to c.getLong(updatedIdx))
                }
            }
        }
    }

    private fun streamCustomerCreditLedger(db: AppDatabase, writer: StreamingCanonicalJsonWriter, errors: MutableList<String>) {
        streamCursorTable(db, "customer_credit_ledger", "SELECT * FROM customer_credit_ledger", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val custIdx = c.getColumnIndexOrThrow("customerId")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val actorIdx = c.getColumnIndexOrThrow("actorUsername")
            val typeIdx = c.getColumnIndexOrThrow("type")
            val amtIdx = c.getColumnIndexOrThrow("amount")
            val balIdx = c.getColumnIndexOrThrow("balanceAfter")
            val pmIdx = c.getColumnIndexOrThrow("paymentMethod")
            val txIdx = c.getColumnIndexOrThrow("transactionId")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("customerId" to c.getInt(custIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("actorUsername" to c.getString(actorIdx))
                    add("type" to c.getString(typeIdx))
                    add("amount" to c.getDouble(amtIdx))
                    add("balanceAfter" to c.getDouble(balIdx))
                    add("paymentMethod" to c.getString(pmIdx))
                    if (!c.isNull(txIdx)) add("transactionId" to c.getInt(txIdx))
                    add("notes" to c.getString(notesIdx))
                }
            }
        }
    }

    private inline fun streamCursorTable(
        db: AppDatabase,
        tableName: String,
        sql: String,
        writer: StreamingCanonicalJsonWriter,
        errors: MutableList<String>,
        writeRows: (Cursor) -> Unit
    ) {
        try {
            db.query(sql, null).use { cursor ->
                writer.writeTableKey(tableName)
                writer.beginArray()
                try {
                    writeRows(cursor)
                } finally {
                    writer.endArray()
                }
            }
        } catch (e: Exception) {
            errors.add("$tableName: ${e.localizedMessage}")
            Log.w(TAG, "Error exporting $tableName: ${e.message}", e)
        }
    }
}
