package com.example.tobax.di

import android.content.Context
import androidx.room.Room
import com.example.tobax.data.local.db.MIGRATION_1_2
import com.example.tobax.data.local.db.MIGRATION_2_3
import com.example.tobax.data.local.db.MIGRATION_3_4
import com.example.tobax.data.local.db.MIGRATION_4_5
import com.example.tobax.data.local.db.MIGRATION_5_6
import com.example.tobax.data.local.db.MIGRATION_6_7
import com.example.tobax.data.local.db.MIGRATION_7_8
import com.example.tobax.data.local.db.MIGRATION_8_9
import com.example.tobax.data.local.db.MIGRATION_10_11
import com.example.tobax.data.local.db.MIGRATION_9_10
import com.example.tobax.data.local.db.TobaxDatabase
import com.example.tobax.data.local.db.dao.CustomerDao
import com.example.tobax.data.local.db.dao.ChequeDao
import com.example.tobax.data.local.db.dao.FinanceDao
import com.example.tobax.data.local.db.dao.InstallmentDao
import com.example.tobax.data.local.db.dao.ProductDao
import com.example.tobax.data.local.db.dao.ProformaDao
import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.dao.SupplierDao
import com.example.tobax.data.repository.CustomerAdminRepositoryImpl
import com.example.tobax.data.repository.FinanceRepositoryImpl
import com.example.tobax.data.repository.ProductRepositoryImpl
import com.example.tobax.data.repository.SaleAdjustmentRepositoryImpl
import com.example.tobax.data.repository.SalesIncomeProviderImpl
import com.example.tobax.domain.repository.CustomerAdminRepository
import com.example.tobax.domain.repository.FinanceRepository
import com.example.tobax.domain.repository.ProductRepository
import com.example.tobax.domain.repository.SaleAdjustmentRepository
import com.example.tobax.domain.repository.SalesIncomeProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TobaxDatabase =
        Room.databaseBuilder(context, TobaxDatabase::class.java, "tobax.db")
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11
            )
            .build()

    @Provides
    fun provideProductDao(database: TobaxDatabase): ProductDao = database.productDao()

    @Provides
    fun provideCustomerDao(database: TobaxDatabase): CustomerDao = database.customerDao()

    @Provides
    fun provideSaleDao(database: TobaxDatabase): SaleDao = database.saleDao()

    @Provides
    fun provideFinanceDao(database: TobaxDatabase): FinanceDao = database.financeDao()

    @Provides
    fun provideProformaDao(database: TobaxDatabase): ProformaDao = database.proformaDao()

    @Provides
    fun provideChequeDao(database: TobaxDatabase): ChequeDao = database.chequeDao()

    @Provides
    fun provideInstallmentDao(database: TobaxDatabase): InstallmentDao = database.installmentDao()

    @Provides
    fun provideSupplierDao(database: TobaxDatabase): SupplierDao = database.supplierDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ProductModule {

    @Binds
    @Singleton
    abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository

    @Binds
    @Singleton
    abstract fun bindSaleAdjustmentRepository(impl: SaleAdjustmentRepositoryImpl): SaleAdjustmentRepository

    @Binds
    @Singleton
    abstract fun bindCustomerAdminRepository(impl: CustomerAdminRepositoryImpl): CustomerAdminRepository

    @Binds
    @Singleton
    abstract fun bindFinanceRepository(impl: FinanceRepositoryImpl): FinanceRepository

    @Binds
    @Singleton
    abstract fun bindSalesIncomeProvider(impl: SalesIncomeProviderImpl): SalesIncomeProvider
}