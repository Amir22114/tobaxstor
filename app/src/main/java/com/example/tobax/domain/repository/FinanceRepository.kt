package com.example.tobax.domain.repository

import kotlinx.coroutines.flow.Flow

enum class FinanceType { EXPENSE, INCOME }

enum class PayMethod(val label: String) {
    CASH("نقد"),
    CARD("کارت"),
    BANK("بانکی")
}

data class FinanceCategory(
    val id: Long,
    val name: String,
    val type: FinanceType,
    val isDefault: Boolean
)

data class FinanceEntry(
    val id: Long,
    val categoryId: Long,
    val type: FinanceType,
    val amount: Long,
    val dateMillis: Long,
    val note: String,
    val method: PayMethod
)

interface FinanceRepository {
    fun observeCategories(): Flow<List<FinanceCategory>>
    fun observeEntries(from: Long, to: Long): Flow<List<FinanceEntry>>
    suspend fun getEntry(id: Long): FinanceEntry?
    suspend fun saveEntry(entry: FinanceEntry): Result<Unit>
    suspend fun deleteEntry(id: Long)
    suspend fun addCategory(name: String, type: FinanceType): Result<Unit>
    suspend fun renameCategory(id: Long, name: String): Result<Unit>
    suspend fun deleteCategory(id: Long): Result<Unit>

    /** جمع فروش در بازه (برای مقایسه درآمد و هزینه) */
    suspend fun salesTotal(from: Long, to: Long): Long
}

/** منبع درآمد فروش؛ بعد از دیدن SaleEntity/SaleDao به دیتابیس وصل می‌شود. */
interface SalesIncomeProvider {
    suspend fun totalSales(from: Long, to: Long): Long
}