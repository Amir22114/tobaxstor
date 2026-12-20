package com.example.tobax.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** نسخه ۶ ← ۷: عکس اختیاری کالا. کالاهای قبلی بدون عکس (null) می‌مانند. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `products` ADD COLUMN `imageUri` TEXT")
    }
}