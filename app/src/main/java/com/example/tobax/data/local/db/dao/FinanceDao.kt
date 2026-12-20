package com.example.tobax.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.tobax.data.local.db.entity.FinanceCategoryEntity
import com.example.tobax.data.local.db.entity.FinanceEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    @Query("SELECT * FROM finance_categories ORDER BY id")
    fun observeCategories(): Flow<List<FinanceCategoryEntity>>

    @Query("SELECT COUNT(*) FROM finance_categories")
    suspend fun categoryCount(): Int

    @Query("SELECT * FROM finance_categories WHERE id = :id")
    suspend fun getCategory(id: Long): FinanceCategoryEntity?

    @Query("SELECT COUNT(*) FROM finance_categories WHERE name = :name AND type = :type AND id != :excludeId")
    suspend fun countByName(name: String, type: String, excludeId: Long): Int

    @Query("SELECT COUNT(*) FROM finance_entries WHERE categoryId = :categoryId")
    suspend fun entryCountForCategory(categoryId: Long): Int

    @Insert
    suspend fun insertCategory(category: FinanceCategoryEntity): Long

    @Insert
    suspend fun insertCategories(categories: List<FinanceCategoryEntity>)

    @Update
    suspend fun updateCategory(category: FinanceCategoryEntity)

    @Query("DELETE FROM finance_categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("SELECT * FROM finance_entries WHERE dateMillis BETWEEN :from AND :to ORDER BY dateMillis DESC, id DESC")
    fun observeEntries(from: Long, to: Long): Flow<List<FinanceEntryEntity>>

    /** همه‌ی ثبت‌های مالی (هزینه و درآمد)؛ برای محاسبه‌ی سود و زیان روزانه */
    @Query("SELECT * FROM finance_entries ORDER BY dateMillis DESC, id DESC")
    fun observeAllEntries(): Flow<List<FinanceEntryEntity>>

    @Query("SELECT * FROM finance_entries WHERE id = :id")
    suspend fun getEntry(id: Long): FinanceEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: FinanceEntryEntity): Long

    @Query("DELETE FROM finance_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)

    /**
     * یک ردیف برای هر فاکتور فعال:
     * revenue = مبلغ کل فاکتور، cost = جمع (قیمت خرید × تعداد) اقلام آن.
     * فاکتورهای ابطال‌شده حساب نمی‌شوند.
     */
    @Query(
        """
        SELECT s.createdAt AS createdAt,
               s.totalAmount AS revenue,
               COALESCE(
                   (SELECT SUM(si.purchasePrice * si.quantity)
                    FROM sale_items si
                    WHERE si.saleId = s.id),
                   0
               ) AS cost
        FROM sales s
        WHERE s.isCancelled = 0
        """
    )
    fun observeSaleProfits(): Flow<List<SaleProfitRow>>
}