package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PrsaDao {
    @Query("SELECT * FROM stock_items ORDER BY code ASC")
    fun observeStockItems(): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_items WHERE code = :code LIMIT 1")
    suspend fun getStockItemByCode(code: String): StockItemEntity?

    @Query("SELECT COUNT(*) FROM stock_items")
    suspend fun getStockCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStockItem(item: StockItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStockItemsIfAbsent(items: List<StockItemEntity>)

    @Update
    suspend fun updateStockItem(item: StockItemEntity)

    @Query("DELETE FROM stock_items WHERE code = :code")
    suspend fun deleteStockItem(code: String)

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Query("SELECT * FROM ai_edit_history ORDER BY timestamp DESC LIMIT 20")
    fun observeAiEditHistory(): Flow<List<AiEditHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiEditHistory(entry: AiEditHistoryEntity)
}
