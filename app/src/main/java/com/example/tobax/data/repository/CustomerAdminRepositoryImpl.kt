package com.example.tobax.data.repository

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import com.example.tobax.data.local.db.dao.CustomerDao
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.domain.model.RemovalOutcome
import com.example.tobax.domain.repository.CustomerAdminRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerAdminRepositoryImpl @Inject constructor(
    private val dao: CustomerDao
) : CustomerAdminRepository {

    override fun observeDebt(customerId: String): Flow<Long> = dao.observeDebt(customerId)

    override suspend fun updateCustomer(id: String, name: String, phone: String?): Result<Unit> {
        if (name.isBlank()) {
            return Result.failure(BusinessException.InvalidInput("نام مشتری نباید خالی باشد"))
        }
        val existing = dao.findById(id)
        if (existing == null || !existing.isActive) {
            return Result.failure(BusinessException.NotFound("مشتری"))
        }
        val updated = existing.copy(
            name = name.trim(),
            phone = phone?.trim()?.takeIf { it.isNotEmpty() },
            updatedAt = System.currentTimeMillis()
        )
        return try {
            dao.update(updated)
            Result.success(Unit)
        } catch (e: SQLiteConstraintException) {
            Result.failure(BusinessException.DuplicatePhone())
        } catch (e: SQLiteException) {
            Result.failure(BusinessException.Storage())
        }
    }

    override suspend fun removeCustomer(id: String): Result<RemovalOutcome> =
        try {
            Result.success(dao.remove(id, System.currentTimeMillis()))
        } catch (e: BusinessException) {
            Result.failure(e)
        } catch (e: SQLiteException) {
            Result.failure(BusinessException.Storage())
        }
}
