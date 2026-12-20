package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_items")
data class StockItemEntity(
    @PrimaryKey val code: String,
    val name: String,
    val qty: Int,
    val dnNo: String = "",
    val lpoNo: String = "",
    val lastPhotoPath: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "RECEIVED" or "ISSUED"
    val dateLabel: String,
    val timestamp: Long = System.currentTimeMillis(),
    val itemCode: String,
    val itemName: String,
    val dnNo: String = "",
    val lpoNo: String = "",
    val qty: Int,
    val qtyBefore: Int,
    val qtyAfter: Int,
    val supplier: String = "",
    val vehicleNo: String = "",
    val driver: String = "",
    val issuedTo: String = "",
    val receiverName: String = "",
    val receiverMobile: String = "",
    val itemPhotoPath: String? = null,
    val proofPhotoPath: String? = null, // DN copy photo (receive) or face photo (issue)
    val signaturePath: String? = null
)

@Entity(tableName = "ai_edit_history")
data class AiEditHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val sourceLabel: String,
    val pinX: Float,
    val pinY: Float,
    val regionLabel: String,
    val voiceCommand: String,
    val responseSummary: String,
    val isSamplePreview: Boolean = true
)
