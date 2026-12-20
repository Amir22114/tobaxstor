package com.example.tobax.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `finance_categories` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`isDefault` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `finance_entries` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`categoryId` INTEGER NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`amount` INTEGER NOT NULL, " +
                    "`dateMillis` INTEGER NOT NULL, " +
                    "`note` TEXT NOT NULL, " +
                    "`paymentMethod` TEXT NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_entries_dateMillis` ON `finance_entries` (`dateMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_entries_categoryId` ON `finance_entries` (`categoryId`)")
    }
}