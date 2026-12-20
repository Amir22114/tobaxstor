package com.example.tobax.domain.repository

import com.example.tobax.domain.model.RemovalOutcome
import kotlinx.coroutines.flow.Flow

interface CustomerAdminRepository {

    /** جمع نسیه‌ی تسویه‌نشده‌ی مشتری (فاکتورهای ابطال‌شده حساب نمی‌شوند). */
    fun observeDebt(customerId: String): Flow<Long>

    suspend fun updateCustomer(id: String, name: String, phone: String?): Result<Unit>

    /** مشتری بدهکار حذف نمی‌شود؛ دارای فاکتور آرشیو می‌شود؛ بدون سابقه حذف می‌شود. */
    suspend fun removeCustomer(id: String): Result<RemovalOutcome>
}
