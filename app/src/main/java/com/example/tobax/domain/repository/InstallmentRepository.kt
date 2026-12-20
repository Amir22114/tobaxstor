package com.example.tobax.domain.repository

import com.example.tobax.domain.model.InstallmentItem
import com.example.tobax.domain.model.InstallmentPlan
import kotlinx.coroutines.flow.Flow

interface InstallmentRepository {
    fun observePlans(): Flow<List<InstallmentPlan>>
    suspend fun getPlan(id: Long): InstallmentPlan?
    fun observeItemsForPlan(planId: Long): Flow<List<InstallmentItem>>
    suspend fun savePlanWithItems(plan: InstallmentPlan, items: List<InstallmentItem>): Result<Unit>
    suspend fun deletePlan(id: Long)
    suspend fun updateItemPaid(itemId: Long, isPaid: Boolean, paidDateMillis: Long?)
}
