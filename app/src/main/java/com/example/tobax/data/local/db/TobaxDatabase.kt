package com.example.tobax.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.tobax.data.local.db.dao.CustomerDao
import com.example.tobax.data.local.db.dao.ChequeDao
import com.example.tobax.data.local.db.dao.FinanceDao
import com.example.tobax.data.local.db.dao.InstallmentDao
import com.example.tobax.data.local.db.dao.ProductDao
import com.example.tobax.data.local.db.dao.ProformaDao
import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.dao.SupplierDao
import com.example.tobax.data.local.db.entity.CustomerEntity
import com.example.tobax.data.local.db.entity.ChequeEntity
import com.example.tobax.data.local.db.entity.FinanceCategoryEntity
import com.example.tobax.data.local.db.entity.FinanceEntryEntity
import com.example.tobax.data.local.db.entity.InstallmentItemEntity
import com.example.tobax.data.local.db.entity.InstallmentPlanEntity
import com.example.tobax.data.local.db.entity.ProductEntity
import com.example.tobax.data.local.db.entity.ProformaEntity
import com.example.tobax.data.local.db.entity.ProformaItemEntity
import com.example.tobax.data.local.db.entity.PurchaseEntity
import com.example.tobax.data.local.db.entity.PurchaseItemEntity
import com.example.tobax.data.local.db.entity.SaleEntity
import com.example.tobax.data.local.db.entity.SaleItemEntity
import com.example.tobax.data.local.db.entity.SalePaymentEntity
import com.example.tobax.data.local.db.entity.SaleReturnEntity
import com.example.tobax.data.local.db.entity.SaleReturnItemEntity
import com.example.tobax.data.local.db.entity.SupplierEntity
import com.example.tobax.data.local.db.entity.SupplierPaymentEntity

@Database(
    entities = [
        ProductEntity::class,
        CustomerEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        SalePaymentEntity::class,
        SaleReturnEntity::class,
        SaleReturnItemEntity::class,
        FinanceCategoryEntity::class,
        FinanceEntryEntity::class,
        ProformaEntity::class,
        ProformaItemEntity::class,
        ChequeEntity::class,
        InstallmentPlanEntity::class,
        InstallmentItemEntity::class,
        SupplierEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        SupplierPaymentEntity::class
    ],
    version = 11,
    exportSchema = true
)
abstract class TobaxDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun saleDao(): SaleDao
    abstract fun financeDao(): FinanceDao
    abstract fun proformaDao(): ProformaDao
    abstract fun chequeDao(): ChequeDao
    abstract fun installmentDao(): InstallmentDao
    abstract fun supplierDao(): SupplierDao
}