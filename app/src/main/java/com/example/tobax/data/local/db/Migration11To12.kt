package com.example.tobax.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * نسخه ۱۱ ← ۱۲: ستون‌های فاکتور خرید (شماره، عکس، توضیحات) و ستون‌های پرداخت به تأمین‌کننده
 * (روش پرداخت، چک، فاکتور، توضیحات). هر ستون فقط وقتی اضافه می‌شود که از قبل وجود نداشته باشد،
 * پس اگر MIGRATION_10_11 هم آن‌ها را ساخته باشد مشکلی پیش نمی‌آید. داده‌های قبلی دست نمی‌خورند.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.addColumnIfMissing("purchases", "invoiceNumber", "TEXT NOT NULL DEFAULT ''")
        db.addColumnIfMissing("purchases", "imagePath", "TEXT")
        db.addColumnIfMissing("purchases", "note", "TEXT NOT NULL DEFAULT ''")

        db.addColumnIfMissing("supplier_payments", "method", "TEXT NOT NULL DEFAULT 'CASH'")
        db.addColumnIfMissing("supplier_payments", "chequeId", "INTEGER")
        db.addColumnIfMissing("supplier_payments", "purchaseId", "TEXT")
        db.addColumnIfMissing("supplier_payments", "note", "TEXT NOT NULL DEFAULT ''")
    }
}

private fun SupportSQLiteDatabase.hasColumn(table: String, column: String): Boolean {
    query("PRAGMA table_info(`$table`)").use { cursor ->
        val nameIndex = cursor.getColumnIndex("name")
        while (cursor.moveToNext()) {
            if (cursor.getString(nameIndex) == column) return true
        }
    }
    return false
}

private fun SupportSQLiteDatabase.addColumnIfMissing(table: String, column: String, definition: String) {
    if (!hasColumn(table, column)) {
        execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $definition")
    }
}
