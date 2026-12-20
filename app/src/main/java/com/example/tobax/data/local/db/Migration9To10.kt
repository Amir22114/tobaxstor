package com.example.tobax.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** نسخه ۹ ← ۱۰: تأمین‌کنندگان، فاکتورهای خرید و پرداخت‌ها. داده‌های قبلی دست نمی‌خورند. */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `suppliers` (" +
                    "`id` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`phone` TEXT, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`isActive` INTEGER NOT NULL DEFAULT 1, " +
                    "PRIMARY KEY(`id`))"
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `purchases` (" +
                    "`id` TEXT NOT NULL, " +
                    "`supplierId` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`totalAmount` INTEGER NOT NULL, " +
                    "`paidAmount` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`supplierId`) REFERENCES `suppliers`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_purchases_supplierId` ON `purchases` (`supplierId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_purchases_createdAt` ON `purchases` (`createdAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `purchase_items` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`purchaseId` TEXT NOT NULL, " +
                    "`productId` TEXT NOT NULL, " +
                    "`productName` TEXT NOT NULL, " +
                    "`unitPrice` INTEGER NOT NULL, " +
                    "`quantity` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`purchaseId`) REFERENCES `purchases`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_purchase_items_purchaseId` ON `purchase_items` (`purchaseId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_purchase_items_productId` ON `purchase_items` (`productId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `supplier_payments` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`supplierId` TEXT NOT NULL, " +
                    "`amount` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`supplierId`) REFERENCES `suppliers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_supplier_payments_supplierId` ON `supplier_payments` (`supplierId`)")
    }
}

/**
 * نسخه ۱۰ ← ۱۱: ستون‌های فاکتور خرید (شماره، عکس، توضیحات) و ستون‌های پرداخت به تأمین‌کننده
 * (روش پرداخت، چک، فاکتور، توضیحات). هر ستون فقط وقتی اضافه می‌شود که از قبل وجود نداشته باشد.
 * داده‌های قبلی دست نمی‌خورند.
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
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
