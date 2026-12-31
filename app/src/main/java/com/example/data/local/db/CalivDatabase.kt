package com.example.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [HistoryEntity::class, CurrencyRateEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CalivDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun currencyDao(): CurrencyDao
}
