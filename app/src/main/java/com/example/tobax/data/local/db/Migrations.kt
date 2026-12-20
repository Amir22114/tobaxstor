package com.example.tobax.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** نسخه ۱ ← ۲: جدول‌های فروش اضافه می‌شوند و کالاهای ثبت‌شده دست نمی‌خورند. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sales` (" +
                    "`id` TEXT NOT NULL, " +
                    "`invoiceNumber` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`totalAmount` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_sales_invoiceNumber` ON `sales` (`invoiceNumber`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sales_createdAt` ON `sales` (`createdAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sale_items` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`saleId` TEXT NOT NULL, " +
                    "`productId` TEXT NOT NULL, " +
                    "`productName` TEXT NOT NULL, " +
                    "`unitPrice` INTEGER NOT NULL, " +
                    "`purchasePrice` INTEGER NOT NULL, " +
                    "`quantity` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`saleId`) REFERENCES `sales`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                    "FOREIGN KEY(`productId`) REFERENCES `products`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_items_saleId` ON `sale_items` (`saleId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_items_productId` ON `sale_items` (`productId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sale_payments` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`saleId` TEXT NOT NULL, " +
                    "`method` TEXT NOT NULL, " +
                    "`amount` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`saleId`) REFERENCES `sales`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_sale_payments_saleId` ON `sale_payments` (`saleId`)"
        )
    }
}

/** نسخه ۲ ← ۳: جدول مشتریان و ستون مشتری در فروش؛ فروش‌های قبلی «عمومی» (null) می‌مانند. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `customers` (" +
                    "`id` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`phone` TEXT, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_customers_phone` ON `customers` (`phone`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_name` ON `customers` (`name`)")

        db.execSQL("ALTER TABLE `sales` ADD COLUMN `customerId` TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sales_customerId` ON `sales` (`customerId`)")
    }
}

/**
 * نسخه ۳ ← ۴: آرشیو کالا و مشتری، ابطال فاکتور، و جدول‌های مرجوعی.
 * داده‌های قبلی دست نمی‌خورند: همه‌ی کالاها و مشتری‌ها فعال و همه‌ی فاکتورها ابطال‌نشده می‌مانند.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `products` ADD COLUMN `isActive` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `customers` ADD COLUMN `isActive` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `sales` ADD COLUMN `isCancelled` INTEGER NOT NULL DEFAULT 0")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sale_returns` (" +
                    "`id` TEXT NOT NULL, " +
                    "`saleId` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`totalAmount` INTEGER NOT NULL, " +
                    "`debtReduction` INTEGER NOT NULL, " +
                    "`cashRefund` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`saleId`) REFERENCES `sales`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_returns_saleId` ON `sale_returns` (`saleId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_returns_createdAt` ON `sale_returns` (`createdAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sale_return_items` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`returnId` TEXT NOT NULL, " +
                    "`productId` TEXT NOT NULL, " +
                    "`productName` TEXT NOT NULL, " +
                    "`unitPrice` INTEGER NOT NULL, " +
                    "`purchasePrice` INTEGER NOT NULL, " +
                    "`quantity` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`returnId`) REFERENCES `sale_returns`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                    "FOREIGN KEY(`productId`) REFERENCES `products`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_return_items_returnId` ON `sale_return_items` (`returnId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_return_items_productId` ON `sale_return_items` (`productId`)")
    }
}
