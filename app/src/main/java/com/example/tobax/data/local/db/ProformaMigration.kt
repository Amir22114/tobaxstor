package com.example.tobax.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** نسخه ۵ به ۶: جدول‌های پیش‌فاکتور اضافه می‌شود */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `proformas` (" +
                    "`id` TEXT NOT NULL, " +
                    "`number` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`totalAmount` INTEGER NOT NULL, " +
                    "`customerId` TEXT, " +
                    "`customerName` TEXT, " +
                    "`isConverted` INTEGER NOT NULL DEFAULT 0, " +
                    "`convertedSaleId` TEXT, " +
                    "PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_proformas_number` ON `proformas` (`number`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_proformas_createdAt` ON `proformas` (`createdAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `proforma_items` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`proformaId` TEXT NOT NULL, " +
                    "`productId` TEXT NOT NULL, " +
                    "`productName` TEXT NOT NULL, " +
                    "`unitPrice` INTEGER NOT NULL, " +
                    "`purchasePrice` INTEGER NOT NULL, " +
                    "`quantity` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`proformaId`) REFERENCES `proformas`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_proforma_items_proformaId` ON `proforma_items` (`proformaId`)"
        )
    }
}
