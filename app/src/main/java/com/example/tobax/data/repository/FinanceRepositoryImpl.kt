package com.example.tobax.data.repository

import com.example.tobax.data.local.db.dao.FinanceDao
import com.example.tobax.data.local.db.entity.FinanceCategoryEntity
import com.example.tobax.data.local.db.entity.FinanceEntryEntity
import com.example.tobax.domain.repository.FinanceCategory
import com.example.tobax.domain.repository.FinanceEntry
import com.example.tobax.domain.repository.FinanceRepository
import com.example.tobax.domain.repository.FinanceType
import com.example.tobax.domain.repository.PayMethod
import com.example.tobax.domain.repository.SalesIncomeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FinanceRepositoryImpl @Inject constructor(
    private val dao: FinanceDao,
    private val sales: SalesIncomeProvider
) : FinanceRepository {

    private val seedMutex = Mutex()

    private suspend fun ensureDefaults() = seedMutex.withLock {
        if (dao.categoryCount() == 0) {
            val expense = DEFAULT_EXPENSE.map {
                FinanceCategoryEntity(name = it, type = FinanceType.EXPENSE.name, isDefault = true)
            }
            val income = DEFAULT_INCOME.map {
                FinanceCategoryEntity(name = it, type = FinanceType.INCOME.name, isDefault = true)
            }
            dao.insertCategories(expense + income)
        }
    }

    override fun observeCategories(): Flow<List<FinanceCategory>> = flow {
        ensureDefaults()
        emitAll(dao.observeCategories().map { list -> list.map { it.toDomain() } })
    }

    override fun observeEntries(from: Long, to: Long): Flow<List<FinanceEntry>> =
        dao.observeEntries(from, to).map { list -> list.map { it.toDomain() } }

    override suspend fun getEntry(id: Long): FinanceEntry? = dao.getEntry(id)?.toDomain()

    override suspend fun saveEntry(entry: FinanceEntry): Result<Unit> = runCatching {
        require(entry.amount > 0) { "مبلغ باید بیشتر از صفر باشد" }
        dao.upsertEntry(
            FinanceEntryEntity(
                id = entry.id,
                categoryId = entry.categoryId,
                type = entry.type.name,
                amount = entry.amount,
                dateMillis = entry.dateMillis,
                note = entry.note,
                paymentMethod = entry.method.name
            )
        )
        Unit
    }

    override suspend fun deleteEntry(id: Long) = dao.deleteEntry(id)

    override suspend fun addCategory(name: String, type: FinanceType): Result<Unit> = runCatching {
        val clean = name.trim()
        if (clean.isEmpty()) error("نام دسته را وارد کنید")
        if (dao.countByName(clean, type.name, 0L) > 0) error("این دسته قبلاً وجود دارد")
        dao.insertCategory(FinanceCategoryEntity(name = clean, type = type.name, isDefault = false))
        Unit
    }

    override suspend fun renameCategory(id: Long, name: String): Result<Unit> = runCatching {
        val clean = name.trim()
        if (clean.isEmpty()) error("نام دسته را وارد کنید")
        val old = dao.getCategory(id) ?: error("دسته پیدا نشد")
        if (dao.countByName(clean, old.type, id) > 0) error("این دسته قبلاً وجود دارد")
        dao.updateCategory(old.copy(name = clean))
    }

    override suspend fun deleteCategory(id: Long): Result<Unit> = runCatching {
        val c = dao.getCategory(id) ?: error("دسته پیدا نشد")
        if (c.isDefault) error("دسته‌های پیش‌فرض قابل حذف نیستند")
        if (dao.entryCountForCategory(id) > 0) error("این دسته در ثبت‌ها استفاده شده و حذف نمی‌شود")
        dao.deleteCategory(id)
    }

    override suspend fun salesTotal(from: Long, to: Long): Long = sales.totalSales(from, to)

    private fun FinanceCategoryEntity.toDomain() =
        FinanceCategory(id, name, FinanceType.valueOf(type), isDefault)

    private fun FinanceEntryEntity.toDomain() = FinanceEntry(
        id = id,
        categoryId = categoryId,
        type = FinanceType.valueOf(type),
        amount = amount,
        dateMillis = dateMillis,
        note = note,
        method = runCatching { PayMethod.valueOf(paymentMethod) }.getOrDefault(PayMethod.CASH)
    )

    private companion object {
        val DEFAULT_EXPENSE = listOf(
            "اجاره فروشگاه",
            "حقوق کارکنان",
            "آب، برق و گاز",
            "اینترنت",
            "حمل‌ونقل",
            "تبلیغات",
            "تعمیرات",
            "بسته‌بندی"
        )
        val DEFAULT_INCOME = listOf("درآمدهای متفرقه")
    }
}