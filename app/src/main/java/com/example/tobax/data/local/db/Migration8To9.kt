package com.example.tobax.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `installment_plans` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'CUSTOMER'")
    }
}
