package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StorePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var password: String
        get() = prefs.getString(KEY_PASSWORD, DEFAULT_PASSWORD) ?: DEFAULT_PASSWORD
        set(value) { prefs.edit().putString(KEY_PASSWORD, value).apply() }

    var lowStockLimit: Int
        get() = prefs.getInt(KEY_LOW_LIMIT, DEFAULT_LOW_LIMIT)
        set(value) { prefs.edit().putInt(KEY_LOW_LIMIT, value.coerceIn(1, 50)).apply() }

    var whatsAppAlertNumber: String
        get() = prefs.getString(KEY_WHATSAPP, DEFAULT_WHATSAPP) ?: DEFAULT_WHATSAPP
        set(value) { prefs.edit().putString(KEY_WHATSAPP, value.filter { it.isDigit() }).apply() }

    var lockUntilMillis: Long
        get() = prefs.getLong(KEY_LOCK_UNTIL, 0L)
        set(value) { prefs.edit().putLong(KEY_LOCK_UNTIL, value).apply() }

    var wrongAttempts: Int
        get() = prefs.getInt(KEY_WRONG_ATTEMPTS, 0)
        set(value) { prefs.edit().putInt(KEY_WRONG_ATTEMPTS, value).apply() }

    companion object {
        private const val PREFS_NAME = "prsa_store_prefs"
        private const val KEY_PASSWORD = "prsa_password"
        private const val KEY_LOW_LIMIT = "prsa_low_limit"
        private const val KEY_WHATSAPP = "prsa_whatsapp"
        private const val KEY_LOCK_UNTIL = "prsa_lock_until"
        private const val KEY_WRONG_ATTEMPTS = "prsa_wrong_attempts"

        const val DEFAULT_PASSWORD = "Depa@1310"
        const val DEFAULT_LOW_LIMIT = 5
        const val DEFAULT_WHATSAPP = "971561997446"
        const val LOCKOUT_DURATION_MS = 5 * 60 * 1000L
    }
}

sealed interface StoreOperationResult {
    data class Success(val message: String, val qtyAfter: Int = 0) : StoreOperationResult
    data class Failure(val reason: String) : StoreOperationResult
}

class StoreRepository(
    private val dao: PrsaDao,
    val preferences: StorePreferences
) {
    val stockItems: Flow<List<StockItemEntity>> = dao.observeStockItems()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val aiHistory: Flow<List<AiEditHistoryEntity>> = dao.observeAiEditHistory()

    suspend fun seedInitialStockIfEmpty() {
        if (dao.getStockCount() == 0) {
            dao.insertStockItemsIfAbsent(
                listOf(
                    StockItemEntity(
                        code = "PRF0183865",
                        name = "Elica Hob - RATIO 302 PLUS BL - Black",
                        qty = 6,
                        dnNo = "56,079",
                        lpoNo = "25464"
                    ),
                    StockItemEntity(
                        code = "GH6063 MB",
                        name = "Elica Hob - Box Label",
                        qty = 6,
                        dnNo = "56,079",
                        lpoNo = "25464"
                    ),
                    StockItemEntity(
                        code = "PRF0120979",
                        name = "Elica Hood - PANDORA BL/F/90 - Black",
                        qty = 6,
                        dnNo = "",
                        lpoNo = "25464"
                    )
                )
            )
        }
    }

    suspend fun addNewItem(
        code: String,
        name: String,
        openingQty: Int,
        dnNo: String = "",
        lpoNo: String = ""
    ): StoreOperationResult {
        val cleanCode = code.trim().uppercase()
        val cleanName = name.trim()
        if (cleanCode.isBlank()) return StoreOperationResult.Failure("Enter an item code.")
        if (cleanName.isBlank()) return StoreOperationResult.Failure("Enter a material name.")
        if (openingQty < 0) return StoreOperationResult.Failure("Opening qty cannot be negative.")
        if (dao.getStockItemByCode(cleanCode) != null) {
            return StoreOperationResult.Failure("Item code $cleanCode already exists.")
        }
        dao.upsertStockItem(
            StockItemEntity(
                code = cleanCode,
                name = cleanName,
                qty = openingQty,
                dnNo = dnNo.trim(),
                lpoNo = lpoNo.trim()
            )
        )
        return StoreOperationResult.Success("Added $cleanCode ($openingQty Nos)", openingQty)
    }

    suspend fun recordReceiving(
        itemCode: String,
        materialName: String,
        dnNo: String,
        lpoNo: String,
        supplier: String,
        qtyReceived: Int,
        qtyAccepted: Int,
        vehicleNo: String,
        driver: String,
        itemPhotoPath: String?,
        dnPhotoPath: String?,
        signaturePath: String?
    ): StoreOperationResult {
        val code = itemCode.trim()
        if (code.isBlank()) return StoreOperationResult.Failure("Enter item code from photo.")
        if (dnNo.isBlank()) return StoreOperationResult.Failure("Enter DN number.")
        if (lpoNo.isBlank()) return StoreOperationResult.Failure("Enter LPO number.")
        if (supplier.isBlank()) return StoreOperationResult.Failure("Enter supplier name.")
        if (qtyReceived <= 0) return StoreOperationResult.Failure("Enter valid qty received.")
        val accepted = if (qtyAccepted > 0) qtyAccepted else qtyReceived
        if (dnPhotoPath.isNullOrBlank()) return StoreOperationResult.Failure("Capture DN copy photo proof.")
        if (signaturePath.isNullOrBlank()) return StoreOperationResult.Failure("Add your signature before saving.")

        val existing = dao.getStockItemByCode(code)
        val before = existing?.qty ?: 0
        val after = before + accepted
        val finalName = existing?.name?.ifBlank { materialName.trim() } ?: materialName.trim().ifBlank { code }

        dao.upsertStockItem(
            StockItemEntity(
                code = code,
                name = finalName,
                qty = after,
                dnNo = dnNo.trim(),
                lpoNo = lpoNo.trim(),
                lastPhotoPath = itemPhotoPath ?: existing?.lastPhotoPath
            )
        )
        dao.insertTransaction(
            TransactionEntity(
                type = "RECEIVED",
                dateLabel = currentDateLabel(),
                itemCode = code,
                itemName = finalName,
                dnNo = dnNo.trim(),
                lpoNo = lpoNo.trim(),
                qty = accepted,
                qtyBefore = before,
                qtyAfter = after,
                supplier = supplier.trim(),
                vehicleNo = vehicleNo.trim(),
                driver = driver.trim(),
                itemPhotoPath = itemPhotoPath,
                proofPhotoPath = dnPhotoPath,
                signaturePath = signaturePath
            )
        )
        return StoreOperationResult.Success(
            "Received saved: $code | DN $dnNo | +$accepted Nos ($before -> $after)",
            after
        )
    }

    suspend fun recordIssue(
        itemCode: String,
        qtyOut: Int,
        issuedTo: String,
        receiverName: String,
        receiverMobile: String,
        itemPhotoPath: String?,
        facePhotoPath: String?,
        signaturePath: String?
    ): StoreOperationResult {
        val code = itemCode.trim()
        if (code.isBlank()) return StoreOperationResult.Failure("Select or enter an item code.")
        if (qtyOut <= 0) return StoreOperationResult.Failure("Enter valid qty OUT.")
        if (receiverName.isBlank()) return StoreOperationResult.Failure("Enter receiver name.")
        if (facePhotoPath.isNullOrBlank()) return StoreOperationResult.Failure("Capture receiver face photo.")
        if (signaturePath.isNullOrBlank()) return StoreOperationResult.Failure("Receiver signature is required.")

        val existing = dao.getStockItemByCode(code)
            ?: return StoreOperationResult.Failure("Item $code not found in current stock.")
        if (existing.qty < qtyOut) {
            return StoreOperationResult.Failure("Not enough stock for $code (available: ${existing.qty}).")
        }

        val before = existing.qty
        val after = before - qtyOut
        dao.updateStockItem(
            existing.copy(
                qty = after,
                lastPhotoPath = itemPhotoPath ?: existing.lastPhotoPath,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.insertTransaction(
            TransactionEntity(
                type = "ISSUED",
                dateLabel = currentDateLabel(),
                itemCode = existing.code,
                itemName = existing.name,
                dnNo = existing.dnNo,
                lpoNo = existing.lpoNo,
                qty = qtyOut,
                qtyBefore = before,
                qtyAfter = after,
                issuedTo = issuedTo.trim(),
                receiverName = receiverName.trim(),
                receiverMobile = receiverMobile.trim(),
                itemPhotoPath = itemPhotoPath,
                proofPhotoPath = facePhotoPath,
                signaturePath = signaturePath
            )
        )
        return StoreOperationResult.Success(
            "Issued saved: $code | -$qtyOut Nos to $receiverName ($before -> $after)",
            after
        )
    }

    suspend fun saveAiHistoryEntry(entry: AiEditHistoryEntity) {
        dao.insertAiEditHistory(entry)
    }

    fun buildLowStockWhatsAppMessage(lowItems: List<StockItemEntity>): String {
        val header = "PRSA STORE LOW STOCK ALERT (< ${preferences.lowStockLimit} Nos)"
        val lines = lowItems.joinToString("\n") { item ->
            "${item.code} - ${item.name} - Qty: ${item.qty} Nos | DN: ${item.dnNo.ifBlank { "-" }} | LPO: ${item.lpoNo.ifBlank { "-" }}"
        }
        return "$header\n$lines\nPlease order soon."
    }

    private fun currentDateLabel(): String {
        return SimpleDateFormat("dd/MM/yyyy", Locale.UK).format(Date())
    }
}
