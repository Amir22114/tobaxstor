package com.example.tobax.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cheques` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`amount` INTEGER NOT NULL, " +
                    "`chequeNumber` TEXT NOT NULL, " +
                    "`bankName` TEXT NOT NULL, " +
                    "`branch` TEXT NOT NULL, " +
                    "`accountNumber` TEXT NOT NULL, " +
                    "`issueDateMillis` INTEGER NOT NULL, " +
                    "`dueDateMillis` INTEGER NOT NULL, " +
                    "`personName` TEXT NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`note` TEXT NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cheques_type` ON `cheques` (`type`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cheques_dueDateMillis` ON `cheques` (`dueDateMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cheques_status` ON `cheques` (`status`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `installment_plans` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`totalAmount` INTEGER NOT NULL, " +
                    "`numberOfInstallments` INTEGER NOT NULL, " +
                    "`startDateMillis` INTEGER NOT NULL, " +
                    "`note` TEXT NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_installment_plans_startDateMillis` ON `installment_plans` (`startDateMillis`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `installment_items` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`planId` INTEGER NOT NULL, " +
                    "`installmentNumber` INTEGER NOT NULL, " +
                    "`amount` INTEGER NOT NULL, " +
                    "`dueDateMillis` INTEGER NOT NULL, " +
                    "`isPaid` INTEGER NOT NULL, " +
                    "`paidDateMillis` INTEGER, " +
                    "FOREIGN KEY(`planId`) REFERENCES `installment_plans`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_installment_items_planId` ON `installment_items` (`planId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_installment_items_dueDateMillis` ON `installment_items` (`dueDateMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_installment_items_isPaid` ON `installment_items` (`isPaid`)")
    }
}
