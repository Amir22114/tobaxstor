package com.example.tobax.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.tobax.data.local.db.entity.InstallmentItemEntity
import com.example.tobax.data.local.db.entity.InstallmentPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InstallmentDao {

    @Query("SELECT * FROM installment_plans ORDER BY startDateMillis DESC")
    fun observePlans(): Flow<List<InstallmentPlanEntity>>

    @Query("SELECT * FROM installment_plans WHERE id = :id")
    suspend fun getPlan(id: Long): InstallmentPlanEntity?

    @Query("SELECT * FROM installment_items WHERE planId = :planId ORDER BY installmentNumber ASC")
    fun observeItemsForPlan(planId: Long): Flow<List<InstallmentItemEntity>>

    @Query("SELECT * FROM installment_items WHERE planId = :planId ORDER BY installmentNumber ASC")
    suspend fun getItemsForPlan(planId: Long): List<InstallmentItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: InstallmentPlanEntity): Long

    @Update
    suspend fun updatePlan(plan: InstallmentPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InstallmentItemEntity>)

    @Query("DELETE FROM installment_plans WHERE id = :id")
    suspend fun deletePlan(id: Long)

    @Query("DELETE FROM installment_items WHERE planId = :planId")
    suspend fun deleteItemsForPlan(planId: Long)

    @Transaction
    suspend fun updateItemPaid(itemId: Long, isPaid: Boolean, paidDateMillis: Long?) {
        updateItemPaidInternal(itemId, isPaid, paidDateMillis)
        touchPlanByItemId(itemId)
    }

    @Query("UPDATE installment_items SET isPaid = :isPaid, paidDateMillis = :paidDateMillis WHERE id = :itemId")
    suspend fun updateItemPaidInternal(itemId: Long, isPaid: Boolean, paidDateMillis: Long?)

    @Query("UPDATE installment_plans SET startDateMillis = startDateMillis WHERE id = (SELECT planId FROM installment_items WHERE id = :itemId)")
    suspend fun touchPlanByItemId(itemId: Long)
}
