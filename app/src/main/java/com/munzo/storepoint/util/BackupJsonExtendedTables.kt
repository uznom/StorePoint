package com.munzo.storepoint.util

import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase
import com.munzo.storepoint.data.AppDatabase
import org.json.JSONObject

/**
 * Streams and restores the 6 audit, reconciliation, BOM/production, inventory movement, and
 * offline print queue tables so full StorePoint disaster recovery leaves zero orphaned ledgers
 * with O(1) heap usage during export.
 */
internal object BackupJsonExtendedTables {

    private const val TAG = "BackupJsonExtended"

    fun streamBillOfMaterials(
        db: AppDatabase,
        writer: StreamingCanonicalJsonWriter,
        errors: MutableList<String>
    ) {
        streamCursorTable(db, "bill_of_materials", "SELECT * FROM bill_of_materials", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val rawIdx = c.getColumnIndexOrThrow("rawMaterialProductId")
            val targetIdx = c.getColumnIndexOrThrow("targetRetailProductId")
            val rawQtyIdx = c.getColumnIndexOrThrow("rawQuantityNeeded")
            val yieldIdx = c.getColumnIndexOrThrow("producedRetailYield")
            val wasteIdx = c.getColumnIndexOrThrow("wasteLossPercentage")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("rawMaterialProductId" to c.getInt(rawIdx))
                    add("targetRetailProductId" to c.getInt(targetIdx))
                    add("rawQuantityNeeded" to c.getDouble(rawQtyIdx))
                    add("producedRetailYield" to c.getDouble(yieldIdx))
                    add("wasteLossPercentage" to c.getDouble(wasteIdx))
                    add("notes" to c.getString(notesIdx))
                }
            }
        }
    }

    fun streamInventoryMovements(
        db: AppDatabase,
        writer: StreamingCanonicalJsonWriter,
        errors: MutableList<String>
    ) {
        streamCursorTable(db, "inventory_movements", "SELECT * FROM inventory_movements", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val prodIdx = c.getColumnIndexOrThrow("productId")
            val nameIdx = c.getColumnIndexOrThrow("productName")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val actorIdx = c.getColumnIndexOrThrow("actorUsername")
            val typeIdx = c.getColumnIndexOrThrow("movementType")
            val deltaIdx = c.getColumnIndexOrThrow("quantityDelta")
            val beforeIdx = c.getColumnIndexOrThrow("stockBefore")
            val afterIdx = c.getColumnIndexOrThrow("stockAfter")
            val refIdx = c.getColumnIndexOrThrow("reference")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("productId" to c.getInt(prodIdx))
                    add("productName" to c.getString(nameIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("actorUsername" to c.getString(actorIdx))
                    add("movementType" to c.getString(typeIdx))
                    add("quantityDelta" to c.getDouble(deltaIdx))
                    add("stockBefore" to c.getInt(beforeIdx))
                    add("stockAfter" to c.getInt(afterIdx))
                    add("reference" to c.getString(refIdx))
                    add("notes" to c.getString(notesIdx))
                }
            }
        }
    }

    fun streamPendingPrintJobs(
        db: AppDatabase,
        writer: StreamingCanonicalJsonWriter,
        errors: MutableList<String>
    ) {
        streamCursorTable(db, "pending_print_jobs", "SELECT * FROM pending_print_jobs", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val createdIdx = c.getColumnIndexOrThrow("createdAt")
            val typeIdx = c.getColumnIndexOrThrow("jobType")
            val labelIdx = c.getColumnIndexOrThrow("label")
            val payloadIdx = c.getColumnIndexOrThrow("payloadBase64")
            val errIdx = c.getColumnIndexOrThrow("lastError")
            val retryIdx = c.getColumnIndexOrThrow("retryCount")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("createdAt" to c.getLong(createdIdx))
                    add("jobType" to c.getString(typeIdx))
                    add("label" to c.getString(labelIdx))
                    add("payloadBase64" to c.getString(payloadIdx))
                    add("lastError" to c.getString(errIdx))
                    add("retryCount" to c.getInt(retryIdx))
                }
            }
        }
    }

    fun streamProductionRuns(
        db: AppDatabase,
        writer: StreamingCanonicalJsonWriter,
        errors: MutableList<String>
    ) {
        streamCursorTable(db, "production_runs", "SELECT * FROM production_runs", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val codeIdx = c.getColumnIndexOrThrow("productionCode")
            val rawIdIdx = c.getColumnIndexOrThrow("rawMaterialProductId")
            val rawNameIdx = c.getColumnIndexOrThrow("rawMaterialName")
            val rawQtyIdx = c.getColumnIndexOrThrow("rawMaterialQtyUsed")
            val rawCostIdx = c.getColumnIndexOrThrow("rawMaterialUnitCost")
            val targetIdIdx = c.getColumnIndexOrThrow("targetRetailProductId")
            val targetNameIdx = c.getColumnIndexOrThrow("targetRetailProductName")
            val targetQtyIdx = c.getColumnIndexOrThrow("targetRetailQtyProduced")
            val derivedIdx = c.getColumnIndexOrThrow("derivedRetailUnitCost")
            val priceIdx = c.getColumnIndexOrThrow("retailSellingPrice")
            val wasteIdx = c.getColumnIndexOrThrow("wasteLossQty")
            val opIdx = c.getColumnIndexOrThrow("operatorUsername")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("productionCode" to c.getString(codeIdx))
                    add("rawMaterialProductId" to c.getInt(rawIdIdx))
                    add("rawMaterialName" to c.getString(rawNameIdx))
                    add("rawMaterialQtyUsed" to c.getDouble(rawQtyIdx))
                    add("rawMaterialUnitCost" to c.getDouble(rawCostIdx))
                    add("targetRetailProductId" to c.getInt(targetIdIdx))
                    add("targetRetailProductName" to c.getString(targetNameIdx))
                    add("targetRetailQtyProduced" to c.getDouble(targetQtyIdx))
                    add("derivedRetailUnitCost" to c.getDouble(derivedIdx))
                    add("retailSellingPrice" to c.getDouble(priceIdx))
                    add("wasteLossQty" to c.getDouble(wasteIdx))
                    add("operatorUsername" to c.getString(opIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("notes" to c.getString(notesIdx))
                }
            }
        }
    }

    fun streamShiftReconciliations(
        db: AppDatabase,
        writer: StreamingCanonicalJsonWriter,
        errors: MutableList<String>
    ) {
        streamCursorTable(db, "shift_reconciliations", "SELECT * FROM shift_reconciliations", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val sessIdx = c.getColumnIndexOrThrow("sessionId")
            val userIdx = c.getColumnIndexOrThrow("cashierUsername")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val c1000Idx = c.getColumnIndexOrThrow("count1000")
            val c500Idx = c.getColumnIndexOrThrow("count500")
            val c200Idx = c.getColumnIndexOrThrow("count200")
            val c100Idx = c.getColumnIndexOrThrow("count100")
            val c50Idx = c.getColumnIndexOrThrow("count50")
            val c20Idx = c.getColumnIndexOrThrow("count20")
            val coinsIdx = c.getColumnIndexOrThrow("countCoins")
            val totCashIdx = c.getColumnIndexOrThrow("totalCountedCash")
            val expCashIdx = c.getColumnIndexOrThrow("expectedCash")
            val varCashIdx = c.getColumnIndexOrThrow("cashVariance")
            val cGcIdx = c.getColumnIndexOrThrow("countedGCash")
            val eGcIdx = c.getColumnIndexOrThrow("expectedGCash")
            val vGcIdx = c.getColumnIndexOrThrow("gcashVariance")
            val cmIdx = c.getColumnIndex("countedMaya")
            val emIdx = c.getColumnIndex("expectedMaya")
            val mvIdx = c.getColumnIndex("mayaVariance")
            val cSmIdx = c.getColumnIndexOrThrow("countedSmartLoad")
            val eSmIdx = c.getColumnIndexOrThrow("expectedSmartLoad")
            val vSmIdx = c.getColumnIndexOrThrow("smartLoadVariance")
            val cGlIdx = c.getColumnIndexOrThrow("countedGlobeLoad")
            val eGlIdx = c.getColumnIndexOrThrow("expectedGlobeLoad")
            val vGlIdx = c.getColumnIndexOrThrow("globeLoadVariance")
            val discIdx = c.getColumnIndexOrThrow("hasDiscrepancy")
            val ovrIdx = c.getColumnIndexOrThrow("managerOverrideApproved")
            val mgrIdx = c.getColumnIndexOrThrow("managerUsername")
            val reasonIdx = c.getColumnIndexOrThrow("discrepancyReason")
            val printIdx = c.getColumnIndexOrThrow("receiptPrinted")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("sessionId" to c.getInt(sessIdx))
                    add("cashierUsername" to c.getString(userIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("count1000" to c.getInt(c1000Idx))
                    add("count500" to c.getInt(c500Idx))
                    add("count200" to c.getInt(c200Idx))
                    add("count100" to c.getInt(c100Idx))
                    add("count50" to c.getInt(c50Idx))
                    add("count20" to c.getInt(c20Idx))
                    add("countCoins" to c.getDouble(coinsIdx))
                    add("totalCountedCash" to c.getDouble(totCashIdx))
                    add("expectedCash" to c.getDouble(expCashIdx))
                    add("cashVariance" to c.getDouble(varCashIdx))
                    add("countedGCash" to c.getDouble(cGcIdx))
                    add("expectedGCash" to c.getDouble(eGcIdx))
                    add("gcashVariance" to c.getDouble(vGcIdx))
                    add("countedMaya" to if (cmIdx >= 0) c.getDouble(cmIdx) else 0.0)
                    add("expectedMaya" to if (emIdx >= 0) c.getDouble(emIdx) else 0.0)
                    add("mayaVariance" to if (mvIdx >= 0) c.getDouble(mvIdx) else 0.0)
                    add("countedSmartLoad" to c.getDouble(cSmIdx))
                    add("expectedSmartLoad" to c.getDouble(eSmIdx))
                    add("smartLoadVariance" to c.getDouble(vSmIdx))
                    add("countedGlobeLoad" to c.getDouble(cGlIdx))
                    add("expectedGlobeLoad" to c.getDouble(eGlIdx))
                    add("globeLoadVariance" to c.getDouble(vGlIdx))
                    add("hasDiscrepancy" to (c.getInt(discIdx) == 1))
                    add("managerOverrideApproved" to (c.getInt(ovrIdx) == 1))
                    add("managerUsername" to c.getString(mgrIdx))
                    add("discrepancyReason" to c.getString(reasonIdx))
                    add("receiptPrinted" to (c.getInt(printIdx) == 1))
                }
            }
        }
    }

    fun streamWalletLedger(
        db: AppDatabase,
        writer: StreamingCanonicalJsonWriter,
        errors: MutableList<String>
    ) {
        streamCursorTable(db, "wallet_ledger", "SELECT * FROM wallet_ledger", writer, errors) { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val wtIdx = c.getColumnIndexOrThrow("walletType")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val actorIdx = c.getColumnIndexOrThrow("actorUsername")
            val typeIdx = c.getColumnIndexOrThrow("type")
            val deltaIdx = c.getColumnIndexOrThrow("delta")
            val balIdx = c.getColumnIndexOrThrow("balanceAfter")
            val refIdx = c.getColumnIndexOrThrow("reference")
            val notesIdx = c.getColumnIndexOrThrow("notes")
            var first = true
            while (c.moveToNext()) {
                writer.writeArraySeparator(first)
                first = false
                writer.writeSortedObject {
                    add("id" to c.getInt(idIdx))
                    add("walletType" to c.getString(wtIdx))
                    add("timestamp" to c.getLong(tsIdx))
                    add("actorUsername" to c.getString(actorIdx))
                    add("type" to c.getString(typeIdx))
                    add("delta" to c.getDouble(deltaIdx))
                    add("balanceAfter" to c.getDouble(balIdx))
                    add("reference" to c.getString(refIdx))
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
        writeRows: (android.database.Cursor) -> Unit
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

    fun restoreAll(sqlDb: SupportSQLiteDatabase, tables: JSONObject) {
        restoreWalletLedger(sqlDb, tables)
        restoreShiftReconciliations(sqlDb, tables)
        restoreBillOfMaterials(sqlDb, tables)
        restoreProductionRuns(sqlDb, tables)
        restoreInventoryMovements(sqlDb, tables)
        restorePendingPrintJobs(sqlDb, tables)
    }

    private fun restoreWalletLedger(sqlDb: SupportSQLiteDatabase, tables: JSONObject) {
        if (!tables.has("wallet_ledger")) return
        val arr = tables.getJSONArray("wallet_ledger")
        for (i in 0 until arr.length()) {
            val w = arr.getJSONObject(i)
            sqlDb.execSQL(
                "INSERT OR REPLACE INTO wallet_ledger (id, walletType, timestamp, actorUsername, type, delta, balanceAfter, reference, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    w.getInt("id"),
                    w.getString("walletType"),
                    w.getLong("timestamp"),
                    w.getString("actorUsername"),
                    w.getString("type"),
                    w.getDouble("delta"),
                    w.getDouble("balanceAfter"),
                    w.optString("reference", ""),
                    w.optString("notes", "")
                )
            )
        }
    }

    private fun restoreShiftReconciliations(sqlDb: SupportSQLiteDatabase, tables: JSONObject) {
        if (!tables.has("shift_reconciliations")) return
        val arr = tables.getJSONArray("shift_reconciliations")
        for (i in 0 until arr.length()) {
            val r = arr.getJSONObject(i)
            sqlDb.execSQL(
                """
                INSERT OR REPLACE INTO shift_reconciliations (
                    id, sessionId, cashierUsername, timestamp,
                    count1000, count500, count200, count100, count50, count20, countCoins,
                    totalCountedCash, expectedCash, cashVariance,
                    countedGCash, expectedGCash, gcashVariance,
                    countedMaya, expectedMaya, mayaVariance,
                    countedSmartLoad, expectedSmartLoad, smartLoadVariance,
                    countedGlobeLoad, expectedGlobeLoad, globeLoadVariance,
                    hasDiscrepancy, managerOverrideApproved, managerUsername, discrepancyReason, receiptPrinted
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf<Any?>(
                    r.getInt("id"),
                    r.getInt("sessionId"),
                    r.getString("cashierUsername"),
                    r.getLong("timestamp"),
                    r.optInt("count1000", 0),
                    r.optInt("count500", 0),
                    r.optInt("count200", 0),
                    r.optInt("count100", 0),
                    r.optInt("count50", 0),
                    r.optInt("count20", 0),
                    r.optDouble("countCoins", 0.0),
                    r.optDouble("totalCountedCash", 0.0),
                    r.optDouble("expectedCash", 0.0),
                    r.optDouble("cashVariance", 0.0),
                    r.optDouble("countedGCash", 0.0),
                    r.optDouble("expectedGCash", 0.0),
                    r.optDouble("gcashVariance", 0.0),
                    r.optDouble("countedMaya", 0.0),
                    r.optDouble("expectedMaya", 0.0),
                    r.optDouble("mayaVariance", 0.0),
                    r.optDouble("countedSmartLoad", 0.0),
                    r.optDouble("expectedSmartLoad", 0.0),
                    r.optDouble("smartLoadVariance", 0.0),
                    r.optDouble("countedGlobeLoad", 0.0),
                    r.optDouble("expectedGlobeLoad", 0.0),
                    r.optDouble("globeLoadVariance", 0.0),
                    if (r.optBoolean("hasDiscrepancy", false)) 1 else 0,
                    if (r.optBoolean("managerOverrideApproved", false)) 1 else 0,
                    r.optString("managerUsername", ""),
                    r.optString("discrepancyReason", ""),
                    if (r.optBoolean("receiptPrinted", false)) 1 else 0
                )
            )
        }
    }

    private fun restoreBillOfMaterials(sqlDb: SupportSQLiteDatabase, tables: JSONObject) {
        if (!tables.has("bill_of_materials")) return
        val arr = tables.getJSONArray("bill_of_materials")
        for (i in 0 until arr.length()) {
            val b = arr.getJSONObject(i)
            sqlDb.execSQL(
                "INSERT OR REPLACE INTO bill_of_materials (id, rawMaterialProductId, targetRetailProductId, rawQuantityNeeded, producedRetailYield, wasteLossPercentage, notes) VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    b.getInt("id"),
                    b.getInt("rawMaterialProductId"),
                    b.getInt("targetRetailProductId"),
                    b.getDouble("rawQuantityNeeded"),
                    b.getDouble("producedRetailYield"),
                    b.optDouble("wasteLossPercentage", 0.0),
                    b.optString("notes", "")
                )
            )
        }
    }

    private fun restoreProductionRuns(sqlDb: SupportSQLiteDatabase, tables: JSONObject) {
        if (!tables.has("production_runs")) return
        val arr = tables.getJSONArray("production_runs")
        for (i in 0 until arr.length()) {
            val p = arr.getJSONObject(i)
            sqlDb.execSQL(
                """
                INSERT OR REPLACE INTO production_runs (
                    id, productionCode, rawMaterialProductId, rawMaterialName,
                    rawMaterialQtyUsed, rawMaterialUnitCost, targetRetailProductId,
                    targetRetailProductName, targetRetailQtyProduced, derivedRetailUnitCost,
                    retailSellingPrice, wasteLossQty, operatorUsername, timestamp, notes
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf<Any?>(
                    p.getInt("id"),
                    p.getString("productionCode"),
                    p.getInt("rawMaterialProductId"),
                    p.getString("rawMaterialName"),
                    p.getDouble("rawMaterialQtyUsed"),
                    p.getDouble("rawMaterialUnitCost"),
                    p.getInt("targetRetailProductId"),
                    p.getString("targetRetailProductName"),
                    p.getDouble("targetRetailQtyProduced"),
                    p.getDouble("derivedRetailUnitCost"),
                    p.getDouble("retailSellingPrice"),
                    p.optDouble("wasteLossQty", 0.0),
                    p.getString("operatorUsername"),
                    p.getLong("timestamp"),
                    p.optString("notes", "")
                )
            )
        }
    }

    private fun restoreInventoryMovements(sqlDb: SupportSQLiteDatabase, tables: JSONObject) {
        if (!tables.has("inventory_movements")) return
        val arr = tables.getJSONArray("inventory_movements")
        for (i in 0 until arr.length()) {
            val m = arr.getJSONObject(i)
            sqlDb.execSQL(
                "INSERT OR REPLACE INTO inventory_movements (id, productId, productName, timestamp, actorUsername, movementType, quantityDelta, stockBefore, stockAfter, reference, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    m.getInt("id"),
                    m.getInt("productId"),
                    m.getString("productName"),
                    m.getLong("timestamp"),
                    m.getString("actorUsername"),
                    m.getString("movementType"),
                    m.getDouble("quantityDelta"),
                    m.getInt("stockBefore"),
                    m.getInt("stockAfter"),
                    m.optString("reference", ""),
                    m.optString("notes", "")
                )
            )
        }
    }

    private fun restorePendingPrintJobs(sqlDb: SupportSQLiteDatabase, tables: JSONObject) {
        if (!tables.has("pending_print_jobs")) return
        val arr = tables.getJSONArray("pending_print_jobs")
        for (i in 0 until arr.length()) {
            val j = arr.getJSONObject(i)
            sqlDb.execSQL(
                "INSERT OR REPLACE INTO pending_print_jobs (id, createdAt, jobType, label, payloadBase64, lastError, retryCount) VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    j.getInt("id"),
                    j.getLong("createdAt"),
                    j.getString("jobType"),
                    j.getString("label"),
                    j.getString("payloadBase64"),
                    j.optString("lastError", ""),
                    j.optInt("retryCount", 0)
                )
            )
        }
    }
}
