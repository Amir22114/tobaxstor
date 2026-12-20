package com.example.tobax.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.tobax.data.local.db.entity.CustomerEntity
import com.example.tobax.data.local.db.entity.CustomerWithLastPurchase
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.domain.model.RemovalOutcome
import kotlinx.coroutines.flow.Flow

/**
 * نسیه‌ی هر فاکتور = جمع فاکتور − کسرهای مرجوعی − پرداختی‌ها (هیچ‌وقت منفی نمی‌شود).
 * فاکتورهای ابطال‌شده حساب نمی‌شوند.
 */
private const val CUSTOMER_DEBT_QUERY = """
    SELECT COALESCE(SUM(MAX(0,
        s.totalAmount
        - COALESCE((SELECT SUM(r.debtReduction) FROM sale_returns r WHERE r.saleId = s.id), 0)
        - COALESCE((SELECT SUM(p.amount) FROM sale_payments p WHERE p.saleId = s.id), 0)
    )), 0)
    FROM sales s
    WHERE s.customerId = :customerId AND s.isCancelled = 0
"""

@Dao
abstract class CustomerDao {

    @Query(
        """
        SELECT c.*, s.lastSaleAt AS lastPurchaseAt
        FROM customers c
        LEFT JOIN (
            SELECT customerId, MAX(createdAt) AS lastSaleAt
            FROM sales
            WHERE customerId IS NOT NULL
            GROUP BY customerId
        ) s ON s.customerId = c.id
        WHERE c.isActive = 1
          AND (:query = ''
               OR c.name LIKE '%' || :query || '%'
               OR c.phone LIKE '%' || :query || '%')
        ORDER BY COALESCE(s.lastSaleAt, c.createdAt) DESC
        """
    )
    abstract fun observeCustomers(query: String): Flow<List<CustomerWithLastPurchase>>

    @Query("SELECT * FROM customers WHERE id = :id")
    abstract fun observeCustomer(id: String): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id")
    abstract suspend fun findById(id: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insert(customer: CustomerEntity)

    @Update(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun update(customer: CustomerEntity)

    @Query(CUSTOMER_DEBT_QUERY)
    abstract fun observeDebt(customerId: String): Flow<Long>

    @Query(CUSTOMER_DEBT_QUERY)
    abstract suspend fun getDebt(customerId: String): Long

    @Query("SELECT COUNT(*) FROM sales WHERE customerId = :customerId")
    abstract suspend fun saleCount(customerId: String): Int

    @Query("DELETE FROM customers WHERE id = :id")
    abstract suspend fun deleteById(id: String)

    /** شماره آزاد می‌شود تا بتوان مشتری جدید با همان شماره ثبت کرد. */
    @Query("UPDATE customers SET isActive = 0, phone = NULL, updatedAt = :now WHERE id = :id")
    abstract suspend fun archive(id: String, now: Long)

    /** بدهکار: ممنوع. دارای فاکتور: آرشیو. بدون سابقه: حذف واقعی. */
    @Transaction
    open suspend fun remove(id: String, now: Long): RemovalOutcome {
        findById(id) ?: throw BusinessException.NotFound("مشتری")
        val debt = getDebt(id)
        if (debt > 0) throw BusinessException.CustomerHasDebt(debt)
        return if (saleCount(id) > 0) {
            archive(id, now)
            RemovalOutcome.Archived
        } else {
            deleteById(id)
            RemovalOutcome.Deleted
        }
    }
}
