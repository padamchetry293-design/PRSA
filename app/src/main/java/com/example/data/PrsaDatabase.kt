package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StockItemEntity::class,
        TransactionEntity::class,
        AiEditHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PrsaDatabase : RoomDatabase() {
    abstract fun prsaDao(): PrsaDao

    companion object {
        @Volatile
        private var instance: PrsaDatabase? = null

        fun getInstance(context: Context): PrsaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PrsaDatabase::class.java,
                    "prsa_store.db"
                ).build().also { instance = it }
            }
        }
    }
}
