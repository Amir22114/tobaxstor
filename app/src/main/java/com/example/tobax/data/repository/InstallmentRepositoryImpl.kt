package com.example.tobax.data.repository

import com.example.tobax.data.local.db.dao.InstallmentDao
import com.example.tobax.data.local.db.entity.InstallmentItemEntity
import com.example.tobax.data.local.db.entity.InstallmentPlanEntity
import com.example.tobax.domain.model.InstallmentItem
import com.example.tobax.domain.model.InstallmentPlan
import com.example.tobax.domain.repository.InstallmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class InstallmentRepositoryImpl @Inject constructor(
    private val installmentDao: InstallmentDao
) : InstallmentRepository {

    override fun observePlans(): Flow<List<InstallmentPlan>> {
        return installmentDao.observePlans().map { plans ->
            plans.map { plan ->
                val items = installmentDao.getItemsForPlan(plan.id).map { it.toDomain() }
                plan.toDomain(items)
            }
        }
    }

    override suspend fun getPlan(id: Long): InstallmentPlan? {
        val plan = installmentDao.getPlan(id) ?: return null
        val items = installmentDao.getItemsForPlan(id).map { it.toDomain() }
        return plan.toDomain(items)
    }

    override fun observeItemsForPlan(planId: Long): Flow<List<InstallmentItem>> {
        return installmentDao.observeItemsForPlan(planId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun savePlanWithItems(plan: InstallmentPlan, items: List<InstallmentItem>): Result<Unit> = runCatching {
        val planId = if (plan.id == 0L) {
            installmentDao.insertPlan(plan.toEntity())
        } else {
            installmentDao.updatePlan(plan.toEntity())
            plan.id
        }
        // اگر ویرایش است، اقساط قبلی را پاک کرده یا آپدیت می‌کنیم؛ ساده‌تر حذف و درج مجدد یا آپدیت است
        installmentDao.deleteItemsForPlan(planId)
        val itemEntities = items.map { it.toEntity(planId) }
        installmentDao.insertItems(itemEntities)
    }

    override suspend fun deletePlan(id: Long) {
        installmentDao.deletePlan(id)
    }

    override suspend fun updateItemPaid(itemId: Long, isPaid: Boolean, paidDateMillis: Long?) {
        installmentDao.updateItemPaid(itemId, isPaid, paidDateMillis)
    }

    private fun InstallmentPlanEntity.toDomain(items: List<InstallmentItem>) = InstallmentPlan(
        id = id,
        title = title,
        totalAmount = totalAmount,
        numberOfInstallments = numberOfInstallments,
        startDateMillis = startDateMillis,
        note = note,
        type = if (type == "STORE") com.example.tobax.domain.model.InstallmentType.STORE else com.example.tobax.domain.model.InstallmentType.CUSTOMER,
        items = items
    )

    private fun InstallmentPlan.toEntity() = InstallmentPlanEntity(
        id = id,
        title = title,
        totalAmount = totalAmount,
        numberOfInstallments = numberOfInstallments,
        startDateMillis = startDateMillis,
        note = note,
        type = if (type == com.example.tobax.domain.model.InstallmentType.STORE) "STORE" else "CUSTOMER"
    )

    private fun InstallmentItemEntity.toDomain() = InstallmentItem(
        id = id,
        planId = planId,
        installmentNumber = installmentNumber,
        amount = amount,
        dueDateMillis = dueDateMillis,
        isPaid = isPaid,
        paidDateMillis = paidDateMillis
    )

    private fun InstallmentItem.toEntity(assignedPlanId: Long) = InstallmentItemEntity(
        id = id,
        planId = assignedPlanId,
        installmentNumber = installmentNumber,
        amount = amount,
        dueDateMillis = dueDateMillis,
        isPaid = isPaid,
        paidDateMillis = paidDateMillis
    )
}
