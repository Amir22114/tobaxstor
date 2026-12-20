package com.example.tobax.domain.repository

import com.example.tobax.domain.model.AccountSnapshot
import kotlinx.coroutines.flow.Flow

interface AccountRepository {
    /** آخرین اطلاعات ذخیره‌شده‌ی کاربر فعلی؛ null یعنی هنوز چیزی دریافت نشده. */
    val snapshot: Flow<AccountSnapshot?>

    /** اطلاعات را از سرور می‌گیرد و کش را به‌روز می‌کند. */
    suspend fun refresh(): Result<Unit>

    suspend fun clearCache()
}